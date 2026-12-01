package com.harimu.app.core.area

import com.harimu.app.core.network.ApiErrorKind
import com.harimu.app.core.network.HarimuHttp
import com.harimu.app.core.network.HarimuHttpException
import com.harimu.app.core.network.HttpProfile
import kotlinx.serialization.Serializable
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl

/** Satu baris alamat: desa/kelurahan lengkap dengan kecamatan, kabupaten/kota, provinsi, dan kode pos. */
data class AreaEntry(
    val negara: String,
    val provinsi: String,
    val kabkota: String,
    val kecamatan: String,
    val desakel: String,
    val kodepos: String
)

enum class AreaErrorKind { EMPTY_QUERY, TOO_SHORT, HTTP, INVALID_RESPONSE, NETWORK }

class AreaLookupException(val kind: AreaErrorKind, val httpCode: Int = 0, cause: Throwable? = null) :
    Exception(kind.name, cause)

/** Pesan siap tampil untuk setiap jenis kegagalan (tanpa pernah mengarang wilayah). */
fun AreaLookupException.userMessage(isEnglish: Boolean): String = when (kind) {
    AreaErrorKind.EMPTY_QUERY -> if (isEnglish) {
        "Enter an area, district, city, or postal code first, for example Soreang."
    } else {
        "Masukkan nama desa, kecamatan, kota, atau kode pos terlebih dahulu, misalnya Soreang."
    }
    AreaErrorKind.TOO_SHORT -> if (isEnglish) {
        "Use at least 2 characters so the search can match an area."
    } else {
        "Gunakan minimal 2 huruf agar pencarian bisa menemukan wilayah."
    }
    AreaErrorKind.HTTP -> if (isEnglish) {
        "The address service answered HTTP $httpCode. Try again in a moment."
    } else {
        "Layanan alamat menjawab HTTP $httpCode. Coba lagi beberapa saat."
    }
    AreaErrorKind.INVALID_RESPONSE -> if (isEnglish) {
        "The address service returned an unreadable response."
    } else {
        "Layanan alamat mengembalikan respons yang tidak bisa dibaca."
    }
    AreaErrorKind.NETWORK -> if (isEnglish) {
        "No internet connection to alamat.thecloudalert.com. Check your network and retry."
    } else {
        "Tidak ada koneksi ke alamat.thecloudalert.com. Periksa jaringan lalu coba lagi."
    }
}

/**
 * Petakan exception terpadu ke [AreaLookupException] (C-03 §3). Exception
 * asli dipertahankan sebagai `cause` agar klasifikasinya tidak hilang.
 */
fun HarimuHttpException.toAreaLookupException(): AreaLookupException = when (kind) {
    ApiErrorKind.HTTP -> AreaLookupException(AreaErrorKind.HTTP, httpCode = httpCode, cause = this)
    ApiErrorKind.RATE_LIMITED -> AreaLookupException(
        AreaErrorKind.HTTP,
        httpCode = httpCode.ifBlank(429),
        cause = this
    )
    ApiErrorKind.NOT_FOUND -> AreaLookupException(
        AreaErrorKind.HTTP,
        httpCode = httpCode.ifBlank(404),
        cause = this
    )
    ApiErrorKind.UNAUTHORIZED -> AreaLookupException(
        AreaErrorKind.HTTP,
        httpCode = httpCode.ifBlank(401),
        cause = this
    )
    ApiErrorKind.INVALID_RESPONSE,
    ApiErrorKind.PAYLOAD_TOO_LARGE,
    ApiErrorKind.NOT_CONFIGURED -> AreaLookupException(AreaErrorKind.INVALID_RESPONSE, cause = this)
    ApiErrorKind.NO_NETWORK,
    ApiErrorKind.TIMEOUT,
    ApiErrorKind.PROVIDER_DOWN -> AreaLookupException(AreaErrorKind.NETWORK, cause = this)
}

private fun Int.ifBlank(default: Int): Int = if (this == 0) default else this

/**
 * Data source pencarian alamat Indonesia (Indonesian Address Provider API — `alamat.thecloudalert.com`,
 * tanpa autentikasi). Dokumentasi: https://alamat.thecloudalert.com
 *
 * Transport memakai [HarimuHttp] (F-3): profil `TEXT`, retry terpadu,
 * pre-check konektivitas, dan `Json` bersama. Interface tidak berubah.
 */
interface AreaLookupApi {
    suspend fun search(keyword: String): List<AreaEntry>
}

class HttpAreaLookupApi(baseUrl: String = DEFAULT_BASE_URL) : AreaLookupApi {

    private val rootUrl = baseUrl.trimEnd('/')

    override suspend fun search(keyword: String): List<AreaEntry> = AreaLookupJson.parseSearch(get(keyword.trim()))

    private suspend fun get(keyword: String): String {
        val url = searchUrl(rootUrl, keyword)
        return try {
            HarimuHttp.getText(url.toString(), SERVICE, HttpProfile.TEXT)
        } catch (error: HarimuHttpException) {
            throw error.toAreaLookupException()
        }
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://alamat.thecloudalert.com"
        internal const val SERVICE = "alamat.thecloudalert.com"

        /** Bangun URL `api/cari/index/?keyword=…` dengan keyword yang sudah di-encode. */
        internal fun searchUrl(baseUrl: String, keyword: String): HttpUrl =
            "${baseUrl.trimEnd('/')}/".toHttpUrl().newBuilder()
                .addPathSegments("api/cari/index/")
                .addQueryParameter("keyword", keyword)
                .build()
    }
}

/** Pemetaan JSON mentah ke model domain; dipisah agar bisa diuji tanpa jaringan. */
object AreaLookupJson {

    fun parseSearch(body: String): List<AreaEntry> {
        val response = try {
            HarimuHttp.decode<SearchResponse>(body, HttpAreaLookupApi.SERVICE)
        } catch (error: HarimuHttpException) {
            throw error.toAreaLookupException()
        }
        if (response.status != 200) throw AreaLookupException(AreaErrorKind.INVALID_RESPONSE)
        return response.result.mapNotNull { dto ->
            val entry = AreaEntry(
                negara = dto.negara.trim(),
                provinsi = dto.provinsi.trim(),
                kabkota = dto.kabkota.trim(),
                kecamatan = dto.kecamatan.trim(),
                desakel = dto.desakel.trim(),
                kodepos = dto.kodepos.trim()
            )
            if (entry.desakel.isBlank() && entry.kecamatan.isBlank() && entry.kodepos.isBlank()) null else entry
        }
    }
}

@Serializable
private data class SearchResponse(
    val status: Int = 0,
    val message: String = "",
    val result: List<AreaDto> = emptyList()
)

@Serializable
private data class AreaDto(
    val negara: String = "",
    val provinsi: String = "",
    val kabkota: String = "",
    val kecamatan: String = "",
    val desakel: String = "",
    val kodepos: String = ""
)
