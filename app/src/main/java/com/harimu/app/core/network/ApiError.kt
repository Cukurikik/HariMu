package com.harimu.app.core.network

import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlinx.serialization.SerializationException

/**
 * Jenis kegagalan HTTP terpadu (C-03). Klasifikasi, bukan pengganti pesan:
 * pesan existing yang sudah teruji dipertahankan sebagai isi pesan di
 * exception layanan (`NusantaraException`, `PrayerTimesException`,
 * `AreaLookupException`, `AiException.userMessage`); enum ini memberi
 * tahu *jenis* kegagalannya agar retry/fallback/UI dapat membedakannya.
 */
enum class ApiErrorKind {
    /** Perangkat offline (pre-check atau IOException). */
    NO_NETWORK,

    /** Timeout — dipisah dari NO_NETWORK agar dapat dibedakan. */
    TIMEOUT,

    /** Provider menjawab error HTTP (4xx/5xx) yang bukan kategori khusus. */
    HTTP,

    /** Host mati: DNS gagal, atau pola deployment tidak ditemukan. */
    PROVIDER_DOWN,

    /** HTTP 429 / kuota habis. */
    RATE_LIMITED,

    /** HTTP 404 / kata/kota tidak ada. */
    NOT_FOUND,

    /** Parse gagal / payload error / HTTP 200 berisi error. */
    INVALID_RESPONSE,

    /** Melewati batas ukuran respons (C-01 §5). */
    PAYLOAD_TOO_LARGE,

    /** HTTP 401. */
    UNAUTHORIZED,

    /** Gateway belum diatur / provider belum dikonfigurasi. */
    NOT_CONFIGURED
}

/**
 * Exception terpadu lapisan HTTP bersama. [service] adalah nama layanan
 * yang ditampilkan ke pengguna (mis. "BMKG", "api.myquran.com").
 * [httpCode] diisi bila kegagalan berasal dari respons HTTP.
 */
class HarimuHttpException(
    val kind: ApiErrorKind,
    val service: String,
    val httpCode: Int = 0,
    val retryAfterSeconds: Long = 0,
    cause: Throwable? = null
) : Exception(kind.name, cause)

/** Pesan siap tampil untuk setiap jenis kegagalan terpadu. */
fun HarimuHttpException.userMessage(isEnglish: Boolean): String = when (kind) {
    ApiErrorKind.NO_NETWORK -> if (isEnglish) {
        "No internet connection to $service. Check your network and retry."
    } else {
        "Tidak ada koneksi ke $service. Periksa jaringan lalu coba lagi."
    }
    ApiErrorKind.TIMEOUT -> if (isEnglish) {
        "The connection to $service timed out. Check your network and retry."
    } else {
        "Koneksi ke $service kehabisan waktu. Periksa jaringan lalu coba lagi."
    }
    ApiErrorKind.HTTP -> if (isEnglish) {
        "The $service service answered HTTP $httpCode. Try again in a moment."
    } else {
        "Layanan $service menjawab HTTP $httpCode. Coba lagi beberapa saat."
    }
    ApiErrorKind.PROVIDER_DOWN -> if (isEnglish) {
        "The $service provider cannot be reached right now. Try again later or try another source."
    } else {
        "Provider $service tidak dapat dihubungi saat ini. Coba lagi nanti atau coba sumber lain."
    }
    ApiErrorKind.RATE_LIMITED -> if (isEnglish) {
        "Too many requests to $service. Wait ${retryAfterSeconds.coerceAtLeast(1)}s and retry."
    } else {
        "Terlalu banyak permintaan ke $service. Tunggu ${retryAfterSeconds.coerceAtLeast(1)} detik lalu coba lagi."
    }
    ApiErrorKind.NOT_FOUND -> if (isEnglish) {
        "Nothing was found at $service. Try another keyword."
    } else {
        "Tidak ada yang ditemukan di $service. Coba kata kunci lain."
    }
    ApiErrorKind.INVALID_RESPONSE -> if (isEnglish) {
        "The $service service returned an unreadable response."
    } else {
        "Layanan $service mengembalikan respons yang tidak bisa dibaca."
    }
    ApiErrorKind.PAYLOAD_TOO_LARGE -> if (isEnglish) {
        "The $service response was too large to read."
    } else {
        "Respons $service terlalu besar untuk dibaca."
    }
    ApiErrorKind.UNAUTHORIZED -> if (isEnglish) {
        "Access to $service was rejected. Reconnect the service."
    } else {
        "Akses ke $service ditolak. Hubungkan ulang layanannya."
    }
    ApiErrorKind.NOT_CONFIGURED -> if (isEnglish) {
        "The $service service is not configured yet."
    } else {
        "Layanan $service belum dikonfigurasi."
    }
}

/** Kind yang boleh memicu langkah fallback berikut (C-06 §2). */
fun ApiErrorKind.isFallbackable(): Boolean = when (this) {
    ApiErrorKind.TIMEOUT,
    ApiErrorKind.HTTP,
    ApiErrorKind.PROVIDER_DOWN,
    ApiErrorKind.RATE_LIMITED,
    ApiErrorKind.INVALID_RESPONSE -> true
    ApiErrorKind.NO_NETWORK,
    ApiErrorKind.NOT_FOUND,
    ApiErrorKind.PAYLOAD_TOO_LARGE,
    ApiErrorKind.UNAUTHORIZED,
    ApiErrorKind.NOT_CONFIGURED -> false
}

/** Petakan status HTTP menjadi exception terpadu. 5xx dipetakan ke [ApiErrorKind.HTTP]. */
fun mapHttpStatus(code: Int, service: String, retryAfterSeconds: Long = 0): HarimuHttpException = when (code) {
    401 -> HarimuHttpException(ApiErrorKind.UNAUTHORIZED, service, httpCode = code)
    404 -> HarimuHttpException(ApiErrorKind.NOT_FOUND, service, httpCode = code)
    429 -> HarimuHttpException(
        ApiErrorKind.RATE_LIMITED,
        service,
        httpCode = code,
        retryAfterSeconds = retryAfterSeconds
    )
    in 500..599 -> HarimuHttpException(ApiErrorKind.HTTP, service, httpCode = code)
    else -> HarimuHttpException(ApiErrorKind.HTTP, service, httpCode = code)
}

/** Petakan [IOException] menjadi exception terpadu. */
fun mapIoException(error: IOException, service: String): HarimuHttpException = when (error) {
    is SocketTimeoutException -> HarimuHttpException(ApiErrorKind.TIMEOUT, service, cause = error)
    is UnknownHostException -> HarimuHttpException(ApiErrorKind.PROVIDER_DOWN, service, cause = error)
    else -> HarimuHttpException(ApiErrorKind.NO_NETWORK, service, cause = error)
}

/**
 * Petakan sembarang [Throwable] menjadi exception terpadu. Hanya [Exception]
 * yang dipetakan; [Error] (mis. `OutOfMemoryError`) tidak pernah dibungkus
 * menjadi `INVALID_RESPONSE` (R-22) — pemanggil harus membiarkannya lolos.
 */
fun mapThrowable(error: Throwable, service: String): HarimuHttpException = when (error) {
    is HarimuHttpException -> error
    is IOException -> mapIoException(error, service)
    is SerializationException -> HarimuHttpException(ApiErrorKind.INVALID_RESPONSE, service, cause = error)
    is Exception -> HarimuHttpException(ApiErrorKind.INVALID_RESPONSE, service, cause = error)
    else -> throw error
}
