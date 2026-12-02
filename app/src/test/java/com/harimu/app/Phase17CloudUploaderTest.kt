package com.harimu.app

import com.harimu.app.core.cloud.CloudConfig
import com.harimu.app.core.cloud.CloudProvider
import com.harimu.app.core.cloud.CloudUploader
import java.io.File
import java.util.ArrayDeque
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Test CloudUploader (Fase 17, temuan Fase 16):
 *
 * - L-06: parse JSON respons provider memakai decoder, bukan regex —
 *   tahan terhadap urutan field, spasi, dan escape di dalam nilai.
 * - L-07: `escapeJson` (hanya \\, \", \n) diganti `Json.encodeToString`
 *   — nilai dengan \r, \t, dan karakter kontrol lain tetap valid JSON.
 * - L-08: uji koneksi S3 menghapus objek probe setelah PUT berhasil.
 *
 * Tanpa server: klien OkHttp palsu lewat interceptor yang mengembalikan
 * respons kalengan dan merekam request — tanpa dependency baru.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class Phase17CloudUploaderTest {

    private val json = Json { ignoreUnknownKeys = true }

    /** Interceptor skrip: tiap request dijawab respons kalengan berikutnya; semua request direkam. */
    private class ScriptedClient(
        private val script: ArrayDeque<Pair<Int, String>>,
        val recorded: MutableList<Request> = mutableListOf()
    ) {
        val client: OkHttpClient = OkHttpClient.Builder()
            .addInterceptor(
                Interceptor { chain ->
                    val request = chain.request()
                    recorded.add(request)
                    val (code, body) = script.removeFirst()
                    Response.Builder()
                        .request(request)
                        .protocol(Protocol.HTTP_1_1)
                        .code(code)
                        .message("test")
                        .body(body.toResponseBody("application/json".toMediaType()))
                        .build()
                }
            )
            .build()
    }

    private fun s3Config() = CloudConfig(
        provider = CloudProvider.S3_R2,
        endpoint = "https://s3.example.test",
        bucket = "bkt",
        accessKeyId = "AKID",
        secretAccessKey = "secret"
    )

    private fun driveConfig() = CloudConfig(
        provider = CloudProvider.GOOGLE_DRIVE,
        driveClientId = "cid",
        driveAccessToken = "tok"
    )

    private fun dropboxConfig() = CloudConfig(
        provider = CloudProvider.DROPBOX,
        dropboxAppKey = "key",
        dropboxAccessToken = "tok"
    )

    private fun restConfig() = CloudConfig(
        provider = CloudProvider.CUSTOM_REST,
        customUrl = "https://rest.example.test/upload"
    )

    private fun tempFile(name: String): File = File.createTempFile("harimu17-", "-$name").apply { writeText("isi") }

    @Test
    fun driveUploadParsesReorderedResponseWithSpaces() = runBlocking {
        val scripted = ScriptedClient(
            ArrayDeque(listOf(200 to """{ "webViewLink" : "https://drive.example.test/view/abc" , "id" : "abc" }"""))
        )
        val uploader = CloudUploader(client = scripted.client)
        val outcome = uploader.upload(tempFile("d.txt"), "d.txt", "text/plain", driveConfig())
        assertEquals("https://drive.example.test/view/abc", outcome.remoteUrl)
    }

    @Test
    fun dropboxUploadParsesEscapedPathDisplay() = runBlocking {
        val scripted = ScriptedClient(
            ArrayDeque(listOf(200 to """{"path_display": "/Harimu/a\"b.txt"}"""))
        )
        val uploader = CloudUploader(client = scripted.client)
        val outcome = uploader.upload(tempFile("x.txt"), "x.txt", "text/plain", dropboxConfig())
        // Regex lama berhenti di kutip yang di-escape dan menghasilkan
        // "/Harimu/a\" — decoder menghasilkan nilai yang benar.
        assertEquals("dropbox:/Harimu/a\"b.txt", outcome.remoteUrl)
    }

    @Test
    fun dropboxArgHeaderEscapesControlChars() = runBlocking {
        val scripted = ScriptedClient(ArrayDeque(listOf(200 to """{"path_display": "/Harimu/f.txt"}""")))
        val uploader = CloudUploader(client = scripted.client)
        val weirdName = "a\"b\\c\rd\te.txt"
        uploader.upload(tempFile("w.txt"), weirdName, "text/plain", dropboxConfig())
        val header = scripted.recorded.single().header("Dropbox-API-Arg")
        assertTrue("Header Dropbox-API-Arg harus ada", header != null)
        val parsed = json.parseToJsonElement(header!!).jsonObject
        // Prefiks default CloudConfig.pathPrefix adalah "harimu/" (huruf
        // kecil) — uploader memakai prefiks itu apa adanya, BUKAN fallback
        // "Harimu" (fallback hanya bila prefiks kosong). Ekspektasi lama
        // "/Harimu/..." salah secara faktual; yang diuji di sini adalah
        // escaping-nya, bukan prefiksnya.
        assertEquals(
            "/harimu/$weirdName",
            parsed["path"]?.jsonPrimitive?.content
        )
    }

    @Test
    fun customRestUploadPicksFirstLinkField() = runBlocking {
        val scripted = ScriptedClient(
            ArrayDeque(
                listOf(
                    200 to """{"location": "https://rest.example.test/loc", "url": "https://rest.example.test/u"}"""
                )
            )
        )
        val uploader = CloudUploader(client = scripted.client)
        val outcome = uploader.upload(tempFile("r.txt"), "r.txt", "text/plain", restConfig())
        assertEquals("https://rest.example.test/u", outcome.remoteUrl)
    }

    @Test
    fun exchangeParsesTokensWithDecoder() = runBlocking {
        val scripted = ScriptedClient(
            ArrayDeque(listOf(200 to """{"refresh_token": "ref", "expires_in": 7200, "access_token": "tok"}"""))
        )
        val uploader = CloudUploader(client = scripted.client)
        val tokens = uploader.exchangeCode(
            provider = CloudProvider.GOOGLE_DRIVE,
            code = "code",
            codeVerifier = "verifier",
            clientId = "cid"
        )
        assertEquals("tok", tokens.accessToken)
        assertEquals("ref", tokens.refreshToken)
        assertEquals(7200L, tokens.expiresInSec)
    }

    @Test
    fun s3ProbeDeletesTestObjectAfterPut() = runBlocking {
        val scripted = ScriptedClient(ArrayDeque(listOf(200 to "", 200 to "")))
        val uploader = CloudUploader(client = scripted.client)
        val outcome = uploader.testConnectionDetailed(s3Config())
        assertTrue(outcome.summary.startsWith("S3/R2 OK"))
        assertEquals(2, scripted.recorded.size)
        assertEquals("PUT", scripted.recorded[0].method)
        assertEquals("DELETE", scripted.recorded[1].method)
        assertEquals(
            "DELETE harus ke objek probe yang sama dengan PUT",
            scripted.recorded[0].url,
            scripted.recorded[1].url
        )
        assertTrue(scripted.recorded[0].url.toString().contains("_harimu_test_"))
    }

    @Test
    fun s3ProbeStillSucceedsWhenDeleteFails() = runBlocking {
        val scripted = ScriptedClient(ArrayDeque(listOf(200 to "", 403 to "")))
        val uploader = CloudUploader(client = scripted.client)
        val outcome = uploader.testConnectionDetailed(s3Config())
        assertTrue(outcome.summary.startsWith("S3/R2 OK"))
        assertEquals(2, scripted.recorded.size)
        assertEquals("DELETE", scripted.recorded[1].method)
    }
}
