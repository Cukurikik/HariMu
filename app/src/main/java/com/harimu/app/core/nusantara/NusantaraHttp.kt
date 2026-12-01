package com.harimu.app.core.nusantara

import com.harimu.app.core.network.ApiErrorKind
import com.harimu.app.core.network.HarimuHttp
import com.harimu.app.core.network.HarimuHttpException
import com.harimu.app.core.network.HttpProfile
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl

enum class NusantaraErrorKind { EMPTY_INPUT, HTTP, INVALID_RESPONSE, NETWORK }

class NusantaraException(
    val kind: NusantaraErrorKind,
    /** Nama layanan yang ditampilkan ke pengguna, mis. "BMKG" atau "emsifa". */
    val service: String,
    val httpCode: Int = 0,
    cause: Throwable? = null
) : Exception(kind.name, cause)

/** Pesan siap tampil untuk setiap kegagalan layanan data publik Indonesia. */
fun NusantaraException.userMessage(isEnglish: Boolean): String = when (kind) {
    NusantaraErrorKind.EMPTY_INPUT -> if (isEnglish) {
        "Enter a value first."
    } else {
        "Masukkan nilai terlebih dahulu."
    }
    NusantaraErrorKind.HTTP -> if (isEnglish) {
        "The $service service answered HTTP $httpCode. Try again in a moment."
    } else {
        "Layanan $service menjawab HTTP $httpCode. Coba lagi beberapa saat."
    }
    NusantaraErrorKind.INVALID_RESPONSE -> if (isEnglish) {
        "The $service service returned an unreadable response."
    } else {
        "Layanan $service mengembalikan respons yang tidak bisa dibaca."
    }
    NusantaraErrorKind.NETWORK -> if (isEnglish) {
        "No internet connection to $service. Check your network and retry."
    } else {
        "Tidak ada koneksi ke $service. Periksa jaringan lalu coba lagi."
    }
}

/**
 * Petakan exception terpadu [HarimuHttpException] ke [NusantaraException]
 * (C-03 §3: enum lama menjadi alias/konversi ke enum terpadu). Exception
 * asli dipertahankan sebagai `cause` agar klasifikasinya tidak hilang.
 */
fun HarimuHttpException.toNusantaraException(): NusantaraException = when (kind) {
    ApiErrorKind.HTTP -> NusantaraException(NusantaraErrorKind.HTTP, service, httpCode = httpCode, cause = this)
    ApiErrorKind.RATE_LIMITED -> NusantaraException(
        NusantaraErrorKind.HTTP,
        service,
        httpCode = httpCode.ifBlank(429),
        cause = this
    )
    ApiErrorKind.NOT_FOUND -> NusantaraException(
        NusantaraErrorKind.HTTP,
        service,
        httpCode = httpCode.ifBlank(404),
        cause = this
    )
    ApiErrorKind.UNAUTHORIZED -> NusantaraException(
        NusantaraErrorKind.HTTP,
        service,
        httpCode = httpCode.ifBlank(401),
        cause = this
    )
    ApiErrorKind.INVALID_RESPONSE,
    ApiErrorKind.PAYLOAD_TOO_LARGE,
    ApiErrorKind.NOT_CONFIGURED -> NusantaraException(
        NusantaraErrorKind.INVALID_RESPONSE,
        service,
        cause = this
    )
    ApiErrorKind.NO_NETWORK,
    ApiErrorKind.TIMEOUT,
    ApiErrorKind.PROVIDER_DOWN -> NusantaraException(NusantaraErrorKind.NETWORK, service, cause = this)
}

private fun Int.ifBlank(default: Int): Int = if (this == 0) default else this

/**
 * Klien HTTP bersama untuk seluruh data publik Indonesia (tanpa kunci API).
 *
 * Fasad tipis di atas [HarimuHttp] (F-2): transport, retry, pre-check,
 * throttle, dan `Json` berasal dari lapisan bersama; bentuk `run`/`getText`
 * dan pesan error tidak berubah agar 12 repository dan tes regresi tidak
 * perlu diubah.
 */
object NusantaraHttp {

    fun url(baseUrl: String, vararg segments: String): HttpUrl = HarimuHttp.url(baseUrl, *segments)

    suspend fun getText(url: String, service: String): String = try {
        HarimuHttp.getText(url, service, HttpProfile.TEXT)
    } catch (error: HarimuHttpException) {
        throw error.toNusantaraException()
    }

    /** Bungkus panggilan jaringan menjadi `Result` dengan pemetaan error yang seragam. */
    suspend fun <T> run(service: String, block: suspend () -> T): Result<T> {
        val result = HarimuHttp.run(service, block)
        return result.fold(
            onSuccess = { Result.success(it) },
            onFailure = { error ->
                val converted = when (error) {
                    is HarimuHttpException -> error.toNusantaraException()
                    is NusantaraException -> error
                    is IOException -> NusantaraException(NusantaraErrorKind.NETWORK, service, cause = error)
                    else -> NusantaraException(NusantaraErrorKind.INVALID_RESPONSE, service, cause = error)
                }
                Result.failure(converted)
            }
        )
    }
}

/** Instance `Json` bersama (C-01 §6); dipertahankan sebagai alias agar parser lama tetap jalan. */
internal val nusantaraJson: Json get() = HarimuHttp.json

internal inline fun <reified T> decodeNusantara(body: String, service: String): T = try {
    HarimuHttp.decode<T>(body, service)
} catch (error: HarimuHttpException) {
    throw error.toNusantaraException()
} catch (cancelled: CancellationException) {
    throw cancelled
}
