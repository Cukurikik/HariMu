package com.harimu.app.core.cloud

import com.harimu.app.core.network.HarimuHttpClientFactory
import com.harimu.app.core.network.HttpProfile
import java.io.File
import java.io.IOException
import java.net.URLEncoder
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * Klien unggah cloud (CORE-09): S3/R2 (SigV4 PUT), Google Drive (multipart + token OAuth),
 * Dropbox (`/2/files/upload`), dan REST kustom (multipart).
 *
 * Batas jujur:
 * - S3 memakai **path-style** `endpoint/bucket/key` (didukung R2 dan S3); virtual-host style,
 *   multipart upload >5 GB, dan presigned URL tidak diimplementasikan.
 * - Google Drive memakai `uploadType=multipart` (satu permintaan) — berkas sangat besar sebaiknya
 *   memakai resumable yang belum ada.
 * - REST kustom mengirim **satu** berkas per permintaan; header diambil dari JSON `customHeadersJson`.
 *
 * Transport memakai factory bersama [HarimuHttpClientFactory] (F-8b, profil
 * `UPLOAD`: connect 30 / read 120 / write 180 — nilai existing dipertahankan).
 * Logika SigV4/OAuth/resumable tidak disentuh.
 */
open class CloudUploader(
    private val client: OkHttpClient = HarimuHttpClientFactory.create(HttpProfile.UPLOAD),
    private val driveApiBase: String = "https://www.googleapis.com",
    private val dropboxApiBase: String = "https://api.dropboxapi.com",
    private val tokenEndpointProvider: (CloudProvider) -> String = { OAuthPkce.tokenEndpoint(it) }
) {

    data class ConnectionTestOutcome(val summary: String, val updatedConfig: CloudConfig)

    private val json = Json { ignoreUnknownKeys = true }

    /** Uji koneksi tanpa mengunggah data pengguna; memperbarui token OAuth kedaluwarsa bila perlu. */
    suspend fun testConnection(config: CloudConfig): String = testConnectionDetailed(config).summary

    suspend fun testConnectionDetailed(
        config: CloudConfig,
        persistConfig: (suspend (CloudConfig) -> Unit)? = null
    ): ConnectionTestOutcome = withContext(Dispatchers.IO) {
        val validationErr = config.validationError(isEnglish = false)
        if (validationErr != null) {
            throw CloudException(validationErr, retryable = false)
        }
        var active = refreshTokenIfNeeded(config)
        if (active != config) {
            persistConfig?.invoke(active)
        }
        when (active.provider) {
            CloudProvider.S3_R2 -> {
                // Tanda tangani PUT kosong ke objek uji; server menjawab 200/403 tanpa menyimpan isi.
                val key = "${active.pathPrefix.trimEnd('/')}/_harimu_test_${System.currentTimeMillis()}.txt"
                val url = buildS3Url(active, key)
                val headers = SigV4.signPut(
                    url = url,
                    region = active.region.ifBlank { "auto" },
                    accessKeyId = active.accessKeyId,
                    secretAccessKey = active.secretAccessKey,
                    payload = ByteArray(0)
                )
                val request = Request.Builder()
                    .url(url)
                    .put(ByteArray(0).toRequestBody("text/plain".toMediaType()))
                    .header("Authorization", headers.authorization)
                    .header("x-amz-content-sha256", headers.contentSha256)
                    .header("x-amz-date", headers.amzDate)
                    .build()
                execute(request) { response ->
                    if (!response.isSuccessful) {
                        throw CloudException(
                            "S3/R2 menolak kredensial (HTTP ${response.code}). Periksa bucket, region, dan kunci.",
                            retryable = response.code >= 500 || response.code == 429
                        )
                    }
                }
                // L-08: hapus objek probe setelah PUT berhasil — sebelumnya
                // berkas `_harimu_test_*.txt` tertinggal di bucket pengguna
                // setiap kali uji koneksi. Best-effort: kegagalan hapus
                // tidak menggagalkan uji koneksi yang sudah lolos.
                runCatching {
                    val deleteHeaders = SigV4.signDelete(
                        url = url,
                        region = active.region.ifBlank { "auto" },
                        accessKeyId = active.accessKeyId,
                        secretAccessKey = active.secretAccessKey
                    )
                    val deleteRequest = Request.Builder()
                        .url(url)
                        .delete()
                        .header("Authorization", deleteHeaders.authorization)
                        .header("x-amz-content-sha256", deleteHeaders.contentSha256)
                        .header("x-amz-date", deleteHeaders.amzDate)
                        .build()
                    execute(deleteRequest) { }
                }
                ConnectionTestOutcome(
                    summary = "S3/R2 OK (HTTP 200, uji tulis ${active.bucket.ifBlank { "bucket" }})",
                    updatedConfig = active
                )
            }
            CloudProvider.GOOGLE_DRIVE -> {
                fun buildDriveProbe(token: String) = Request.Builder()
                    .url("$driveApiBase/drive/v3/about?fields=user")
                    .header("Authorization", "Bearer $token")
                    .get()
                    .build()
                var code = 0
                execute(buildDriveProbe(active.driveAccessToken)) { code = it.code }
                if (code == 401 && active.driveRefreshToken.isNotBlank()) {
                    active = refreshTokenIfNeeded(active, force = true)
                    persistConfig?.invoke(active)
                    execute(buildDriveProbe(active.driveAccessToken)) { code = it.code }
                }
                if (code !in 200..299) {
                    throw CloudException(
                        "Google Drive menolak token (HTTP $code)",
                        retryable = code >= 500 || code == 429
                    )
                }
                ConnectionTestOutcome("Google Drive OK", active)
            }
            CloudProvider.DROPBOX -> {
                fun buildDropboxProbe(token: String) = Request.Builder()
                    .url("$dropboxApiBase/2/users/get_current_account")
                    .header("Authorization", "Bearer $token")
                    .post(ByteArray(0).toRequestBody("application/json".toMediaType()))
                    .build()
                var code = 0
                execute(buildDropboxProbe(active.dropboxAccessToken)) { code = it.code }
                if (code == 401 && active.dropboxRefreshToken.isNotBlank()) {
                    active = refreshTokenIfNeeded(active, force = true)
                    persistConfig?.invoke(active)
                    execute(buildDropboxProbe(active.dropboxAccessToken)) { code = it.code }
                }
                if (code !in 200..299) {
                    throw CloudException(
                        "Dropbox menolak token (HTTP $code)",
                        retryable = code >= 500 || code == 429
                    )
                }
                ConnectionTestOutcome("Dropbox OK", active)
            }
            CloudProvider.CUSTOM_REST -> {
                val requestBuilder = Request.Builder()
                    .url(active.customUrl.trim())
                    .header("Accept", "application/json")
                    .get()
                applyCustomHeaders(requestBuilder, active.customHeadersJson)
                var statusCode = 0
                execute(requestBuilder.build()) { response ->
                    if (!response.isSuccessful) {
                        throw CloudException(
                            "REST kustom menolak koneksi (HTTP ${response.code})",
                            retryable = response.code >= 500 || response.code == 429
                        )
                    }
                    statusCode = response.code
                }
                ConnectionTestOutcome("REST kustom OK (HTTP $statusCode)", active)
            }
        }
    }

    open suspend fun upload(file: File, displayName: String, mimeType: String, config: CloudConfig): UploadOutcome =
        withContext(Dispatchers.IO) {
            require(file.exists()) { "Berkas tidak ditemukan: ${file.name}" }
            require(config.isConfigured()) { "Koneksi cloud belum dikonfigurasi" }
            when (config.provider) {
                CloudProvider.S3_R2 -> uploadS3(file, displayName, mimeType, config)
                CloudProvider.GOOGLE_DRIVE -> uploadDrive(file, displayName, mimeType, config)
                CloudProvider.DROPBOX -> uploadDropbox(file, displayName, mimeType, config)
                CloudProvider.CUSTOM_REST -> uploadCustomRest(file, displayName, mimeType, config)
            }
        }

    private suspend fun uploadS3(
        file: File,
        displayName: String,
        mimeType: String,
        config: CloudConfig
    ): UploadOutcome {
        val key = objectKey(config.pathPrefix, displayName)
        val url = buildS3Url(config, key)
        // F5: hash dihitung streaming (buffer 8 KB) + body streaming —
        // berkas besar tidak pernah dimuat utuh ke memori.
        val payloadHash = file.inputStream().use { SigV4.sha256Hex(it) }
        val signed = SigV4.signPutHashed(
            url = url,
            region = config.region.ifBlank { "auto" },
            accessKeyId = config.accessKeyId,
            secretAccessKey = config.secretAccessKey,
            payloadHash = payloadHash,
            extraHeaders = mapOf("content-type" to mimeType)
        )
        val request = Request.Builder()
            .url(url)
            .put(file.asRequestBody(mimeType.toMediaType()))
            .header("Authorization", signed.authorization)
            .header("x-amz-content-sha256", signed.contentSha256)
            .header("x-amz-date", signed.amzDate)
            .header("Content-Type", mimeType)
            .build()
        execute(request) { response ->
            if (!response.isSuccessful) {
                val retryable = response.code >= 500 || response.code == 429
                throw CloudException(
                    "Unggah S3 gagal (HTTP ${response.code})",
                    retryable,
                    retryAfterSec = retryAfterSeconds(response)
                )
            }
        }
        return UploadOutcome(url, file.length(), CloudProvider.S3_R2)
    }

    private suspend fun uploadDrive(
        file: File,
        displayName: String,
        mimeType: String,
        config: CloudConfig
    ): UploadOutcome {
        require(config.driveAccessToken.isNotBlank()) {
            "Access token Google Drive kosong; sambungkan ulang di Pengaturan"
        }
        val metadata = buildString {
            append("{\"name\":").append(json.encodeToString(displayName))
            if (config.driveFolderId.isNotBlank()) {
                append(",\"parents\":[").append(json.encodeToString(config.driveFolderId)).append("]")
            }
            append('}')
        }
        val boundary = "harimu-${System.currentTimeMillis()}"
        val bodyBuilder = MultipartBody.Builder(boundary).setType("multipart/related".toMediaType())
        bodyBuilder.addPart(metadata.toRequestBody("application/json; charset=UTF-8".toMediaType()))
        bodyBuilder.addPart(file.asRequestBody(mimeType.toMediaType()))
        val request = Request.Builder()
            .url("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=id,name,webViewLink")
            .header("Authorization", "Bearer ${config.driveAccessToken}")
            .post(bodyBuilder.build())
            .build()
        var remoteId = ""
        var webLink = ""
        execute(request) { response ->
            val text = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw CloudException(
                    "Unggah Drive gagal (HTTP ${response.code}): ${text.take(200)}",
                    response.code >= 500 || response.code == 429,
                    retryAfterSec = retryAfterSeconds(response)
                )
            }
            // L-06: parse JSON dengan decoder, bukan regex — regex gagal
            // pada nilai yang mengandung escape (mis. nama berkas dengan
            // tanda kutip) dan rapuh terhadap urutan field / spasi.
            val parsed = runCatching { json.decodeFromString<DriveUploadResponse>(text) }.getOrNull()
            remoteId = parsed?.id.orEmpty()
            webLink = parsed?.webViewLink.orEmpty()
        }
        return UploadOutcome(
            remoteUrl = webLink.ifBlank { "https://drive.google.com/file/d/$remoteId/view" },
            bytes = file.length(),
            provider = CloudProvider.GOOGLE_DRIVE
        )
    }

    private suspend fun uploadDropbox(
        file: File,
        displayName: String,
        mimeType: String,
        config: CloudConfig
    ): UploadOutcome {
        require(config.dropboxAccessToken.isNotBlank()) {
            "Access token Dropbox kosong; sambungkan ulang di Pengaturan"
        }
        val path = "/${config.pathPrefix.trim('/').ifBlank { "Harimu" }}/$displayName"
        val arg = """{"path":${json.encodeToString(path)},"mode":"add","autorename":true,"mute":false}"""
        val request = Request.Builder()
            .url("https://content.dropboxapi.com/2/files/upload")
            .header("Authorization", "Bearer ${config.dropboxAccessToken}")
            .header("Dropbox-API-Arg", arg)
            .header("Content-Type", "application/octet-stream")
            .post(file.asRequestBody(mimeType.toMediaType()))
            .build()
        var link = ""
        execute(request) { response ->
            val text = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw CloudException(
                    "Unggah Dropbox gagal (HTTP ${response.code}): ${text.take(200)}",
                    response.code >= 500 || response.code == 429,
                    retryAfterSec = retryAfterSeconds(response)
                )
            }
            // L-06: lihat uploadDrive — decoder, bukan regex.
            link = runCatching { json.decodeFromString<DropboxUploadResponse>(text) }
                .getOrNull()?.pathDisplay.orEmpty()
        }
        return UploadOutcome("dropbox:$link", file.length(), CloudProvider.DROPBOX)
    }

    private suspend fun uploadCustomRest(
        file: File,
        displayName: String,
        mimeType: String,
        config: CloudConfig
    ): UploadOutcome {
        val builder = MultipartBody.Builder().setType(MultipartBody.FORM)
        builder.addFormDataPart(
            config.customFieldName.ifBlank {
                "file"
            },
            displayName,
            file.asRequestBody(mimeType.toMediaType())
        )
        val requestBuilder = Request.Builder().url(config.customUrl.trim())
        applyCustomHeaders(requestBuilder, config.customHeadersJson)
        val method = config.customMethod.uppercase()
        val body = builder.build()
        when (method) {
            "PUT" -> requestBuilder.put(body)
            "PATCH" -> requestBuilder.patch(body)
            else -> requestBuilder.post(body)
        }
        var bodyText = ""
        execute(requestBuilder.build()) { response ->
            bodyText = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw CloudException(
                    "REST kustom gagal (HTTP ${response.code}): ${bodyText.take(200)}",
                    response.code >= 500 || response.code == 429,
                    retryAfterSec = retryAfterSeconds(response)
                )
            }
        }
        // L-06: lihat uploadDrive — decoder, bukan regex.
        val parsed = runCatching { json.decodeFromString<RestUploadResponse>(bodyText) }.getOrNull()
        val link = listOfNotNull(parsed?.url, parsed?.link, parsed?.location, parsed?.path)
            .firstOrNull { it.isNotBlank() }
        return UploadOutcome(link ?: config.customUrl, file.length(), CloudProvider.CUSTOM_REST)
    }

    // --------------------------------------------------------------- OAuth token

    /** Perbarui access token memakai refresh token. Mengembalikan config baru (tanpa menyimpan). */
    open suspend fun refreshTokenIfNeeded(config: CloudConfig, force: Boolean = false): CloudConfig =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            when (config.provider) {
                CloudProvider.GOOGLE_DRIVE -> {
                    val expired =
                        force || config.driveAccessToken.isBlank() || config.driveTokenExpiresAt <= now + 60_000
                    if (!expired ||
                        config.driveRefreshToken.isBlank() ||
                        config.driveClientId.isBlank()
                    ) {
                        return@withContext config
                    }
                    val form = formBody(
                        mapOf(
                            "client_id" to config.driveClientId,
                            "refresh_token" to config.driveRefreshToken,
                            "grant_type" to "refresh_token"
                        )
                    )
                    val request = Request.Builder()
                        .url(tokenEndpointProvider(CloudProvider.GOOGLE_DRIVE))
                        .post(form)
                        .build()
                    val tokens = exchange(request, "Google Drive")
                    config.copy(
                        driveAccessToken = tokens.accessToken,
                        driveTokenExpiresAt = now + tokens.expiresInSec * 1000
                    )
                }
                CloudProvider.DROPBOX -> {
                    val expired =
                        force || config.dropboxAccessToken.isBlank() || config.dropboxTokenExpiresAt <= now + 60_000
                    if (!expired ||
                        config.dropboxRefreshToken.isBlank() ||
                        config.dropboxAppKey.isBlank()
                    ) {
                        return@withContext config
                    }
                    val form = formBody(
                        mapOf(
                            "grant_type" to "refresh_token",
                            "refresh_token" to config.dropboxRefreshToken,
                            "client_id" to config.dropboxAppKey
                        )
                    )
                    val request = Request.Builder()
                        .url(tokenEndpointProvider(CloudProvider.DROPBOX))
                        .post(form)
                        .build()
                    val tokens = exchange(request, "Dropbox")
                    config.copy(
                        dropboxAccessToken = tokens.accessToken,
                        dropboxTokenExpiresAt = now + tokens.expiresInSec * 1000
                    )
                }
                else -> config
            }
        }

    /** Tukar authorization code dengan token (dipakai UI setelah deep link OAuth). */
    suspend fun exchangeCode(
        provider: CloudProvider,
        code: String,
        codeVerifier: String,
        clientId: String,
        redirectUri: String = OAuthPkce.REDIRECT_URI
    ): OAuthTokens = withContext(Dispatchers.IO) {
        val form = formBody(
            mapOf(
                "code" to code,
                "grant_type" to "authorization_code",
                "client_id" to clientId,
                "redirect_uri" to redirectUri,
                "code_verifier" to codeVerifier
            )
        )
        val request = Request.Builder().url(tokenEndpointProvider(provider)).post(form).build()
        exchange(request, provider.label(false))
    }

    data class OAuthTokens(val accessToken: String, val refreshToken: String, val expiresInSec: Long)

    private suspend fun exchange(request: Request, label: String): OAuthTokens {
        var text = ""
        // L-08: jalur ini juga cancellation-aware (dulu blocking execute()).
        execute(request) { response ->
            text = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw CloudException(
                    "Otorisasi $label gagal (HTTP ${response.code}): ${text.take(200)}",
                    retryable = response.code >= 500 || response.code == 429,
                    retryAfterSec = retryAfterSeconds(response)
                )
            }
        }
        // L-06: lihat uploadDrive — decoder, bukan regex.
        // Model wire OAuthTokenResponse memakai snake_case (format JSON
        // provider); jangan tertukar dengan OAuthTokens (camelCase) yang
        // dipakai pemanggil refreshTokenIfNeeded.
        val tokens = runCatching { json.decodeFromString<OAuthTokenResponse>(text) }.getOrNull()
        val access = tokens?.access_token.orEmpty()
        if (access.isBlank()) throw CloudException("Provider tidak mengembalikan access_token")
        return OAuthTokens(access, tokens?.refresh_token.orEmpty(), tokens?.expires_in ?: 3600L)
    }

    /**
     * Panggilan HTTP dengan pembatalan (F4): coroutine cancel →
     * `call.cancel()`, mengikuti pola `AiClient.blockingCall`. Bila
     * panggilan dibatalkan dari luar, OkHttp melempar `IOException`
     * ("Canceled") — disampaikan sebagai `CancellationException` agar
     * antrean tidak menandai tugas FAILED (F2).
     */
    /**
     * Eksekusi HTTP sinkron yang cancellation-aware (F4).
     *
     * Pola invokeOnCompletion biasa TIDAK cukup di sini: handler itu hanya
     * dipanggil saat job SELESAI, sementara coroutine terblokir di
     * call.execute() sehingga job tidak pernah selesai — call.cancel()
     * tidak pernah terpanggil (dibuktikan test F4: CancellationException
     * merambat, tapi cancelSeen tetap false). Overload
     * invokeOnCompletion(onCancelling = true) yang menyelesaikan ini adalah
     * InternalCoroutinesApi (compile error di proyek ini), jadi dipakai pola
     * publik resmi: suspendCancellableCoroutine + invokeOnCancellation,
     * yang memanggil call.cancel() segera saat coroutine dibatalkan.
     */
    private suspend fun execute(request: Request, block: (okhttp3.Response) -> Unit) {
        val call = client.newCall(request)
        suspendCancellableCoroutine<Unit> { cont ->
            cont.invokeOnCancellation { runCatching { call.cancel() } }
            try {
                call.execute().use(block)
                // resume(Unit) tidak dipakai: CancellableContinuation punya
                // member resume(value, onCancellation) sehingga resolver
                // memilihnya dan menuntut argumen kedua; resumeWith jelas.
                cont.resumeWith(Result.success(Unit))
            } catch (e: IOException) {
                // Bila dibatalkan saat execute() terblokir, call.cancel()
                // membuat execute() melempar IOException — jangan resume,
                // coroutine melempar CancellationException di titik suspensi.
                if (cont.isActive) cont.resumeWithException(e)
            }
        }
    }

    /** Baca header `Retry-After` (detik, clamp 1–30, mengikuti C-04) dari respons error (F7). */
    private fun retryAfterSeconds(response: okhttp3.Response): Long =
        response.header("Retry-After")?.trim()?.toLongOrNull()?.coerceIn(1, 30) ?: 0

    private fun buildS3Url(config: CloudConfig, key: String): String {
        val base = config.endpoint.trimEnd('/')
        require(base.startsWith("http")) { "Endpoint S3/R2 harus diawali https://" }
        val bucket = config.bucket.trim('/')
        val encodedKey = key.split('/').joinToString("/") { URLEncoder.encode(it, "UTF-8").replace("+", "%20") }
        return "$base/$bucket/$encodedKey"
    }

    private fun objectKey(prefix: String, displayName: String): String {
        val cleanPrefix = prefix.trim('/')
        return if (cleanPrefix.isBlank()) displayName else "$cleanPrefix/$displayName"
    }

    private fun formBody(values: Map<String, String>): okhttp3.RequestBody {
        val encoded = values.entries.joinToString("&") { (key, value) ->
            "${URLEncoder.encode(key, "UTF-8")}=${URLEncoder.encode(value, "UTF-8")}"
        }
        return encoded.toRequestBody("application/x-www-form-urlencoded".toMediaType())
    }

    private fun applyCustomHeaders(requestBuilder: Request.Builder, rawHeadersJson: String) {
        if (rawHeadersJson.isBlank()) return
        val parsed = runCatching { json.parseToJsonElement(rawHeadersJson) as? JsonObject }.getOrNull() ?: return
        parsed.forEach { (key, value) ->
            if (key.equals("content-type", true) || key.equals("host", true)) return@forEach
            val primitive = value as? kotlinx.serialization.json.JsonPrimitive ?: return@forEach
            if (primitive.isString) {
                requestBuilder.header(key, primitive.content)
            }
        }
    }
}

/**
 * Respons JSON kecil dari provider cloud (L-06, Fase 17): di-decode dengan
 * kotlinx.serialization, bukan regex — tahan terhadap urutan field, spasi,
 * dan escape di dalam nilai.
 */
@Serializable
private data class DriveUploadResponse(val id: String = "", val webViewLink: String = "")

@Serializable
private data class DropboxUploadResponse(@kotlinx.serialization.SerialName("path_display") val pathDisplay: String = "")

@Serializable
private data class RestUploadResponse(
    val url: String? = null,
    val link: String? = null,
    val location: String? = null,
    val path: String? = null
)

@Serializable
private data class OAuthTokenResponse(
    val access_token: String = "",
    val refresh_token: String = "",
    val expires_in: Long = 3600L
)
