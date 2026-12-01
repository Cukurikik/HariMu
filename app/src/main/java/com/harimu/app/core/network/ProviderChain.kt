package com.harimu.app.core.network

import com.harimu.app.core.ai.AiException
import kotlinx.coroutines.CancellationException

/**
 * Satu langkah rantai fallback per fungsi (C-06, ADR-06-05). Rantai adalah
 * data per fungsi — bukan registry global, bukan seleksi otomatis. Urutan
 * langkah adalah kontrak (perubahan butuh ADR baru + persetujuan Agent 0).
 */
data class FallbackStep<T>(
    /** Id stabil provider, mis. "frankfurter-direct". */
    val providerId: String,
    val displayName: String,
    /** Mengembalikan nilai domain; melempar exception terpadu bila gagal. */
    val fetch: suspend () -> T
)

/** Hasil rantai: nilai + provider yang akhirnya berhasil + jejak percobaan. */
data class ChainOutcome<T>(
    val value: T,
    val providerId: String,
    val attemptedProviderIds: List<String>,
    /** True bila yang berhasil bukan langkah kanonik pertama. */
    val fromFallback: Boolean
)

/**
 * Eksekutor rantai fallback berurutan (C-06 §2) — meniru `chainProvider`
 * sisi server: coba langkah pertama; bila gagal dengan kind yang dapat
 * di-fallback, coba langkah berikut; berhenti di sukses pertama atau bila
 * kind tidak dapat di-fallback. Setiap percobaan dicatat ke
 * [ProviderHealthRecorder] (pasif, C-11).
 *
 * Pengecualian: untuk rantai gateway → langsung (E-01/E-03), `NOT_CONFIGURED`
 * (gateway belum diatur) JUGA dapat di-fallback — sesuai tabel C-03 dan
 * arsitektur §6.3 ("pengguna tanpa gateway tetap mendapat 4 tool berfungsi").
 * Untuk rantai langsung → langsung, C-06 §2 berlaku ketat.
 */
object ProviderChain {

    suspend fun <T> run(
        functionId: String,
        steps: List<FallbackStep<T>>,
        health: ProviderHealthRecorder? = null,
        allowNotConfiguredFallback: Boolean = false
    ): Result<ChainOutcome<T>> {
        require(steps.isNotEmpty()) { "Rantai fallback butuh minimal satu langkah" }
        val attempted = mutableListOf<String>()
        var lastFailure: Throwable? = null
        var offlineFailure: Throwable? = null
        for (step in steps) {
            attempted.add(step.providerId)
            try {
                val value = step.fetch()
                health?.recordSuccess(step.providerId, functionId)
                return Result.success(
                    ChainOutcome(
                        value = value,
                        providerId = step.providerId,
                        attemptedProviderIds = attempted.toList(),
                        fromFallback = attempted.size > 1
                    )
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Error) {
                // F1: Error (mis. OutOfMemoryError) bukan kegagalan provider —
                // jangan dipetakan jadi INVALID_RESPONSE (fallbackable) dan
                // jangan dicatat ke kesehatan; biarkan merambat.
                throw error
            } catch (failure: Exception) {
                val kind = kindOf(failure)
                // F-11: penolakan consent pengguna BUKAN kegagalan provider —
                // jangan dicatat ke kesehatan (dulu tercatat sebagai kegagalan
                // gateway). Fallback tetap jalan (INVALID_RESPONSE).
                if (!isConsentRejection(failure)) {
                    health?.recordFailure(step.providerId, functionId, kind)
                }
                if (kind == ApiErrorKind.NO_NETWORK) {
                    offlineFailure = failure
                } else {
                    lastFailure = failure
                }
                val canFallback = kind.isFallbackable() ||
                    (allowNotConfiguredFallback && kind == ApiErrorKind.NOT_CONFIGURED)
                if (!canFallback) {
                    return Result.failure(failure)
                }
                // Lanjut ke langkah berikut.
            }
        }
        // Semua langkah gagal: offline menjelaskan segalanya bila pernah
        // terjadi; bila tidak, kegagalan terakhir yang paling relevan.
        val failure = offlineFailure ?: lastFailure
            ?: IllegalStateException("Rantai $functionId gagal tanpa exception")
        return Result.failure(failure)
    }

    /**
     * Petakan sembarang throwable ke [ApiErrorKind] untuk keputusan fallback.
     * [HarimuHttpException] diutamakan (termasuk yang dibungkus sebagai cause
     * oleh exception layanan, mis. `NusantaraException`); [AiException]
     * dipetakan dari kodenya; sisanya `INVALID_RESPONSE`.
     */
    fun kindOf(failure: Throwable): ApiErrorKind {
        var current: Throwable? = failure
        var depth = 0
        while (current != null && depth < 3) {
            when (current) {
                is HarimuHttpException -> return current.kind
                is AiException -> return aiKindOf(current)
            }
            current = current.cause
            depth++
        }
        return ApiErrorKind.INVALID_RESPONSE
    }

    private fun aiKindOf(error: AiException): ApiErrorKind = when (error.code) {
        "ai_not_configured" -> ApiErrorKind.NOT_CONFIGURED
        "quota_exceeded", "rate_limited" -> ApiErrorKind.RATE_LIMITED
        "unauthorized" -> ApiErrorKind.UNAUTHORIZED
        "not_found" -> ApiErrorKind.NOT_FOUND
        "payload_too_large" -> ApiErrorKind.PAYLOAD_TOO_LARGE
        // Gateway tidak dapat dihubungi (setelah retry) — provider langsung
        // mungkin masih hidup, jadi ini dapat di-fallback.
        "network_error" -> ApiErrorKind.PROVIDER_DOWN
        else -> ApiErrorKind.INVALID_RESPONSE
    }

    /** True bila kegagalan adalah penolakan consent unggah (bukan kegagalan provider). */
    fun isConsentRejection(failure: Throwable): Boolean {
        var current: Throwable? = failure
        var depth = 0
        while (current != null && depth < 3) {
            if (current is AiException && current.code == "upload_consent_required") return true
            current = current.cause
            depth++
        }
        return false
    }

    /**
     * Filter langkah rantai ke provider override (F-11/G-04, C-12
     * `api_provider_override_{function}`): override kosong → semua langkah;
     * override cocok dengan satu providerId → hanya langkah itu (paksa);
     * override tidak cocok dengan langkah mana pun → semua langkah
     * (override tak dikenal diabaikan, bukan error).
     */
    fun <T> applyOverride(steps: List<FallbackStep<T>>, overrideProviderId: String): List<FallbackStep<T>> {
        val wanted = overrideProviderId.trim()
        if (wanted.isEmpty()) return steps
        val forced = steps.filter { it.providerId == wanted }
        return forced.ifEmpty { steps }
    }
}
