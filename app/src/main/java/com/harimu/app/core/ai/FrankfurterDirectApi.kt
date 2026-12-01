package com.harimu.app.core.ai

import com.harimu.app.core.network.HarimuHttp
import com.harimu.app.core.network.HttpProfile
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Adapter kurs langsung Frankfurter (E-01, C-06) — fallback kanonik CORE-13
 * bila gateway tidak terkonfigurasi atau mati. Tanpa kunci; data ECB
 * (kurs referensi harian, bukan kuotasi langsung).
 *
 * Endpoint terverifikasi Fase 2 (200, EUR→USD 1,0894, 2026-12-01):
 * `GET https://api.frankfurter.dev/v1/latest?base={base}&symbols={targets}`
 */
class HttpFrankfurterDirectApi(private val baseUrl: String = DEFAULT_BASE_URL) {

    suspend fun exchangeRates(base: String, targets: List<String>): AiRatesResult {
        val baseCode = base.trim().uppercase()
        val symbols = targets.map { it.trim().uppercase() }
            .filter { it.isNotBlank() && it != baseCode }
            .distinct()
        require(symbols.isNotEmpty()) { "Pilih minimal satu mata uang tujuan yang berbeda" }
        val url = HarimuHttp.url(baseUrl, "v1", "latest").newBuilder()
            .addQueryParameter("base", baseCode)
            .addQueryParameter("symbols", symbols.joinToString(","))
            .build().toString()
        val body = HarimuHttp.getText(url, SERVICE, HttpProfile.TEXT)
        return FrankfurterDirectJson.parse(body, baseCode)
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://api.frankfurter.dev"
        const val SERVICE = "Frankfurter"
        const val PROVIDER_ID = "frankfurter-direct"
    }
}

/** Pemetaan JSON Frankfurter; dipisah agar bisa diuji tanpa jaringan. */
object FrankfurterDirectJson {

    fun parse(body: String, baseCode: String): AiRatesResult {
        val dto = HarimuHttp.decode<FrankfurterDirectDto>(body, HttpFrankfurterDirectApi.SERVICE)
        return AiRatesResult(
            base = dto.base ?: baseCode,
            date = dto.date.orEmpty(),
            rates = dto.rates.orEmpty(),
            source = "Frankfurter langsung (api.frankfurter.dev)",
            mock = false,
            quotaRemaining = null
        )
    }
}

@Serializable
private data class FrankfurterDirectDto(
    @SerialName("base") val base: String? = null,
    @SerialName("date") val date: String? = null,
    @SerialName("rates") val rates: Map<String, Double>? = null
)
