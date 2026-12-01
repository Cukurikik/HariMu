package com.harimu.app.core.ai

import com.harimu.app.core.network.HarimuHttp
import com.harimu.app.core.network.HttpProfile
import java.time.LocalDate
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Satu titik riwayat kurs harian (tanggal ISO + kurs referensi). */
data class RateHistoryPoint(val date: String, val rate: Double)

/**
 * Jendela tanggal riwayat (B-01): `days` hari kalender ke belakang dari
 * `today` (inklusif kedua ujung). ECB hanya menerbitkan di hari kerja,
 * jadi deret 7 hari berisi ~5 titik dan 30 hari ~22 titik.
 */
fun rateHistoryWindow(days: Int, today: LocalDate): Pair<String, String> {
    require(days > 0) { "Rentang riwayat harus lebih dari nol hari" }
    val end = today
    val start = today.minusDays(days.toLong())
    return start.toString() to end.toString()
}

/**
 * Adapter time-series Frankfurter v2 (B-01) — riwayat kurs CORE-13.
 * Tanpa kunci; gratis termasuk komersial (docs Frankfurter).
 *
 * Endpoint terverifikasi live 2026-12-01:
 * `GET https://api.frankfurter.dev/v2/rates?from=2026-11-20&to=2026-11-30
 * &base=EUR&quotes=USD&providers=ecb` → 200, array
 * `[{date, base, quote, rate}]` (11 baris, termasuk akhir pekan pada
 * mode blended; ECB-only hanya hari kerja).
 *
 * Sengaja memakai `providers=ecb`: v2 default mem-blend semua provider
 * (nilainya sedikit berbeda dari v1), sedangkan CORE-13 selama ini memakai
 * kurs ECB (v1 `latest`) — dengan ECB-only, kurs hari ini dan riwayatnya
 * berasal dari sumber yang sama sehingga tidak tercampur.
 */
class HttpFrankfurterHistoryApi(private val baseUrl: String = DEFAULT_BASE_URL) {

    suspend fun history(base: String, target: String, from: String, to: String): List<RateHistoryPoint> =
        FrankfurterHistoryJson.parse(historyRaw(base, target, from, to))

    /** Body mentah time-series (untuk [com.harimu.app.core.network.ApiCache] yang menyimpan respons mentah). */
    suspend fun historyRaw(base: String, target: String, from: String, to: String): String {
        val baseCode = base.trim().uppercase()
        val targetCode = target.trim().uppercase()
        require(baseCode != targetCode) { "Mata uang dasar dan tujuan harus berbeda" }
        val url = HarimuHttp.url(baseUrl, "v2", "rates").newBuilder()
            .addQueryParameter("from", from)
            .addQueryParameter("to", to)
            .addQueryParameter("base", baseCode)
            .addQueryParameter("quotes", targetCode)
            .addQueryParameter("providers", PROVIDER_ECB)
            .build().toString()
        return HarimuHttp.getText(url, SERVICE, HttpProfile.TEXT)
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://api.frankfurter.dev"
        const val SERVICE = "Frankfurter"
        const val PROVIDER_ID = "frankfurter-direct"
        const val PROVIDER_ECB = "ecb"
    }
}

/** Pemetaan JSON time-series Frankfurter v2; dipisah agar bisa diuji tanpa jaringan. */
object FrankfurterHistoryJson {

    fun parse(body: String): List<RateHistoryPoint> {
        val rows = HarimuHttp.decode<List<RateHistoryRowDto>>(body, HttpFrankfurterHistoryApi.SERVICE)
        val points = rows
            .filter { it.rate != null && it.rate.isFinite() && it.rate > 0.0 }
            .map { RateHistoryPoint(date = it.date, rate = it.rate!!) }
            .sortedBy { it.date }
        check(points.isNotEmpty()) { "Frankfurter tidak mengembalikan riwayat kurs untuk pasangan ini" }
        return points
    }
}

@Serializable
private data class RateHistoryRowDto(
    @SerialName("date") val date: String = "",
    @SerialName("base") val base: String? = null,
    @SerialName("quote") val quote: String? = null,
    @SerialName("rate") val rate: Double? = null
)
