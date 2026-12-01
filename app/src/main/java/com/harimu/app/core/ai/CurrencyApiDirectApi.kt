package com.harimu.app.core.ai

import com.harimu.app.core.network.HarimuHttp
import com.harimu.app.core.network.HttpProfile
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Adapter kurs langsung Currency-api / fawazahmed0 (E-02, C-06) — langkah
 * ketiga rantai CORE-13 (gateway → Frankfurter → Currency-api), hanya
 * darurat bila dua langkah sebelumnya gagal.
 *
 * Endpoint terverifikasi live 2026-12-01 (200, `date: 2026-11-30`):
 * `GET https://cdn.jsdelivr.net/npm/@fawazahmed0/currency-api@latest/v1/currencies/{base}.json`
 * → `{"date": "2026-11-30", "usd": {"idr": 16500.0, ...}}`. Satu berkas
 * per mata uang dasar; kurs = nilai mata uang tujuan di dalam berkas
 * mata uang dasar (1 USD = X IDR diambil dari berkas `usd.json`).
 * Kunci mata uang dasar bersifat dinamis, jadi respons didekode sebagai
 * [JsonObject], bukan DTO ber-field tetap.
 *
 * Batasan yang didokumentasikan (bukan ditebak):
 * - Tag `@latest` bergerak (data harian); tidak ada pin versi tanggal
 *   yang stabil dari provider ini — `date` di respons ditampilkan ke
 *   pengguna agar ketahuan bila CDN menyajikan data basi.
 * - CDN kadang flaky (VWL Fase 2) — retry + timeout sudah ditangani
 *   pabrik HTTP bersama ([RetryPolicy] di interceptor, maks 2 percobaan
 *   ulang + backoff); adapter tidak mengulang sendiri. Profil
 *   [HttpProfile.TEXT_SLOW] dipakai untuk CDN.
 * - Berkas berisi SEMUA mata uang (~7,5 KB); hanya kurs yang diminta
 *   yang dipakai. Bila kurs tujuan tidak ada di berkas, lempar
 *   [IllegalStateException] agar rantai berhenti dengan jujur (tidak
 *   ada langkah keempat).
 */
class HttpCurrencyApiDirectApi(private val baseUrl: String = DEFAULT_BASE_URL) {

    suspend fun exchangeRates(base: String, targets: List<String>): AiRatesResult {
        val baseCode = base.trim().lowercase()
        val wanted = targets.map { it.trim().lowercase() }
            .filter { it.isNotBlank() && it != baseCode }
            .distinct()
        require(wanted.isNotEmpty()) { "Pilih minimal satu mata uang tujuan yang berbeda" }
        val url = HarimuHttp.url(
            baseUrl,
            "@fawazahmed0",
            "currency-api@latest",
            "v1",
            "currencies",
            "$baseCode.json"
        ).toString()
        val body = HarimuHttp.getText(url, SERVICE, HttpProfile.TEXT_SLOW)
        return CurrencyApiDirectJson.parse(body, baseCode, wanted)
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://cdn.jsdelivr.net/npm"
        const val SERVICE = "Currency-api"
        const val PROVIDER_ID = "currency-api-direct"
    }
}

/** Pemetaan JSON Currency-api → [AiRatesResult]. */
object CurrencyApiDirectJson {

    fun parse(body: String, baseCode: String, wanted: List<String>): AiRatesResult {
        val root = HarimuHttp.decode<JsonObject>(body, HttpCurrencyApiDirectApi.SERVICE)
        val date = root["date"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val ratesObject = root.entries.firstOrNull { it.key != "date" }?.value?.jsonObject
            ?: throw IllegalStateException(
                "Currency-api tidak mengembalikan kurs untuk ${baseCode.uppercase()}"
            )
        val rates = ratesObject.entries.mapNotNull { (key, value) ->
            value.jsonPrimitive.doubleOrNull?.let { key.uppercase() to it }
        }.toMap()
        val picked = wanted.mapNotNull { target ->
            rates[target.uppercase()]?.let { target.uppercase() to it }
        }.toMap()
        val missing = wanted.filter { it.uppercase() !in picked }
        if (missing.isNotEmpty()) {
            throw IllegalStateException(
                "Currency-api tidak punya kurs ${baseCode.uppercase()} → " +
                    missing.joinToString(", ") { it.uppercase() }
            )
        }
        return AiRatesResult(
            base = baseCode.uppercase(),
            date = date,
            rates = picked,
            source = "Currency-api langsung (cdn.jsdelivr.net)",
            mock = false,
            quotaRemaining = null
        )
    }
}
