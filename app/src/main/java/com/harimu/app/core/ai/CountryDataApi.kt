package com.harimu.app.core.ai

import com.harimu.app.core.network.ApiErrorKind
import com.harimu.app.core.network.HarimuHttp
import com.harimu.app.core.network.HarimuHttpException
import com.harimu.app.core.network.HttpProfile
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonPrimitive

/**
 * Data negara — G2-H (S-10, A-15).
 *
 * Provider: World Bank API (tanpa kunci). Data CC BY 4.0 — pemakaian
 * komersial diizinkan dengan atribusi (sumber resmi:
 * `datacatalog.worldbank.org/public-licenses` +
 * `data.worldbank.org/summary-terms-of-use`; bukti + batasan lengkap di
 * `backend/ai-gateway/src/providers/country.ts` dan laporan G2-H).
 * REST Countries DITOLAK — v1–v4 dimatikan, v5 butuh kunci (F3-A-15);
 * metadata negara (ibu kota, kawasan, tingkat pendapatan) diambil dari
 * endpoint `/v2/country` Bank Dunia sendiri, jadi REST Countries tidak
 * diperlukan sama sekali.
 *
 * Setiap hasil WAJIB membawa atribusi "Sumber: World Bank, World
 * Development Indicators (CC BY 4.0)" — syarat lisensi; tool TIDAK
 * pernah mengklaim dukungan World Bank.
 */

/** Kode negara default — Indonesia. */
const val COUNTRY_DEFAULT_CODE = "ID"

/** Jumlah observasi terbaru per indikator (sama dengan gateway). */
const val COUNTRY_MAX_YEARS = 5

/** Panjang maksimum grafik batang teks (karakter blok). */
const val COUNTRY_CHART_MAX_WIDTH = 20

/**
 * Enam indikator World Development Indicators yang ditawarkan tool —
 * kode WDI + label ID/EN + satuan. Semua dataset Bank Dunia sendiri
 * (CC BY 4.0); indikator pihak ketiga TIDAK dipakai.
 */
data class CountryIndicatorDef(
    val code: String,
    val nameId: String,
    val nameEn: String,
    val unitId: String,
    val unitEn: String
)

val COUNTRY_INDICATORS = listOf(
    CountryIndicatorDef("SP.POP.TOTL", "Populasi", "Population", "jiwa", "people"),
    CountryIndicatorDef("NY.GDP.MKTP.CD", "PDB", "GDP", "US$ saat ini", "current US$"),
    CountryIndicatorDef("NY.GDP.PCAP.CD", "PDB per kapita", "GDP per capita", "US$ saat ini", "current US$"),
    CountryIndicatorDef("SP.DYN.LE00.IN", "Harapan hidup", "Life expectancy", "tahun", "years"),
    CountryIndicatorDef("SP.URB.TOTL.IN.ZS", "Populasi perkotaan", "Urban population", "% dari total", "% of total"),
    CountryIndicatorDef("SL.UEM.TOTL.ZS", "Pengangguran", "Unemployment", "% angkatan kerja", "% of labor force")
)

/** Pilihan dropdown indikator di tool: "all" + keenam kode WDI. */
val COUNTRY_INDICATOR_OPTIONS = listOf("all") + COUNTRY_INDICATORS.map { it.code }

/**
 * Kontrak data negara — bentuk hasil ternormalisasi yang sama dipakai
 * gateway (`GatewayCountryDataApi`) maupun langsung
 * (`HttpDirectWorldBankApi`) agar tool tidak perlu membedakan sumber.
 */
interface CountryDataApi {
    suspend fun fetch(country: String, indicators: List<String>): AiCountryDataResult
}

/** Adapter gateway: `POST /v1/country-data` lewat [AiClient]. */
class GatewayCountryDataApi(private val client: AiClient) : CountryDataApi {
    override suspend fun fetch(country: String, indicators: List<String>): AiCountryDataResult =
        client.countryData(country, indicators)
}

/**
 * Adapter langsung ke World Bank API (tanpa kunci) — fallback bila
 * gateway tidak terjangkau (pola `HttpDirectItunesApi`, G2-G).
 * Throttle klien: `api.worldbank.org` maks 60/menit (`NetworkPolicy`) —
 * batas sopan sisi klien; provider TIDAK mendokumentasikan batas laju.
 */
class HttpDirectWorldBankApi(private val baseUrl: String = DEFAULT_BASE_URL) : CountryDataApi {

    override suspend fun fetch(country: String, indicators: List<String>): AiCountryDataResult {
        val code = country.trim().uppercase(Locale.ROOT)
        require(CODE_REGEX.matches(code)) { "Kode negara harus 2 huruf (ISO 3166-1 alpha-2), contoh: ID" }
        val codes = indicators.distinct()
        require(codes.isNotEmpty() && codes.size <= COUNTRY_INDICATORS.size) {
            "Indikator harus berisi 1..${COUNTRY_INDICATORS.size} kode WDI"
        }
        val known = COUNTRY_INDICATORS.map { it.code }.toSet()
        require(codes.all { it in known }) { "Ada indikator yang tidak didukung" }

        val metaBody = HarimuHttp.getText(
            url = "$baseUrl/country/$code?format=json",
            service = SERVICE,
            profile = HttpProfile.TEXT
        )
        val meta = DirectWorldBankJson.parseCountryMeta(metaBody, code)
        val fetched = codes.map { indicator ->
            val body = HarimuHttp.getText(
                url = "$baseUrl/country/$code/indicator/$indicator?format=json&per_page=$COUNTRY_MAX_YEARS",
                service = SERVICE,
                profile = HttpProfile.TEXT
            )
            DirectWorldBankJson.parseIndicator(body, indicator)
        }
        return AiCountryDataResult(
            country = meta,
            indicators = fetched,
            mock = false,
            quotaRemaining = null
        )
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://api.worldbank.org/v2"
        const val SERVICE = "World Bank"
        const val PROVIDER_ID = "worldbank-direct"
        val CODE_REGEX = Regex("^[A-Z]{2}$")
    }
}

/**
 * Parser respons mentah World Bank API → bentuk ternormalisasi.
 * Respons berbentuk amplop `[meta, baris]`: meta berisi `page`/`total`,
 * baris berisi array observasi (atau null bila kosong). Bila elemen
 * pertama membawa `message`, itu error API (mis. kode negara tidak
 * dikenal) — dipetakan ke NOT_FOUND, bukan INVALID_RESPONSE.
 * Dekode memakai `JsonElement` (bukan DTO `@Serializable`): elemen
 * kedua amplop adalah array baris, bukan objek — DTO daftar akan gagal
 * mendekodekannya.
 */
object DirectWorldBankJson {

    fun parseCountryMeta(body: String, code: String): AiCountryMeta {
        val rows = unwrapRows(body, "metadata negara")
        val first = rows.firstOrNull()
            ?: throw HarimuHttpException(ApiErrorKind.NOT_FOUND, HttpDirectWorldBankApi.SERVICE)
        return AiCountryMeta(
            code = first.string("iso2Code")?.uppercase(Locale.ROOT) ?: code,
            name = first.string("name").orEmpty(),
            iso3 = first.string("id").orEmpty(),
            region = first.obj("region")?.string("value").orEmpty(),
            incomeLevel = first.obj("incomeLevel")?.string("value").orEmpty(),
            capital = first.string("capitalCity").orEmpty(),
            longitude = first.string("longitude")?.toDoubleOrNull(),
            latitude = first.string("latitude")?.toDoubleOrNull()
        )
    }

    fun parseIndicator(body: String, indicator: String): AiCountryIndicator {
        val rows = unwrapRows(body, "indikator $indicator")
        val values = rows.mapNotNull { row ->
            val year = row.string("date")?.toIntOrNull() ?: return@mapNotNull null
            AiCountryIndicatorValue(year = year, value = row.double("value"))
        }.sortedByDescending { it.year }.take(COUNTRY_MAX_YEARS)
        return AiCountryIndicator(
            code = indicator,
            name = rows.firstOrNull()?.obj("indicator")?.string("value")
                ?: COUNTRY_INDICATORS.firstOrNull { it.code == indicator }?.nameEn
                ?: indicator,
            unit = "",
            values = values
        )
    }

    private fun unwrapRows(body: String, what: String): List<JsonObject> {
        val envelope = HarimuHttp.decode<List<JsonElement>>(body, HttpDirectWorldBankApi.SERVICE)
        val first = envelope.firstOrNull() as? JsonObject
        val message = first?.get("message") as? JsonArray
        if (message != null) {
            val detail = message.firstOrNull() as? JsonObject
            throw HarimuHttpException(
                ApiErrorKind.NOT_FOUND,
                HttpDirectWorldBankApi.SERVICE,
                cause = IllegalStateException(detail?.string("value") ?: detail?.string("key") ?: what)
            )
        }
        if (envelope.size < 2) {
            throw HarimuHttpException(ApiErrorKind.INVALID_RESPONSE, HttpDirectWorldBankApi.SERVICE)
        }
        return when (val rows = envelope[1]) {
            is JsonArray -> rows.mapNotNull { it as? JsonObject }
            is JsonNull -> emptyList()
            else -> throw HarimuHttpException(ApiErrorKind.INVALID_RESPONSE, HttpDirectWorldBankApi.SERVICE)
        }
    }

    private fun JsonObject.string(key: String): String? = this[key]?.jsonPrimitive?.contentOrNull

    private fun JsonObject.double(key: String): Double? = this[key]?.jsonPrimitive?.doubleOrNull

    private fun JsonObject.obj(key: String): JsonObject? = this[key] as? JsonObject
}

/**
 * Format nilai indikator + grafik batang teks — murni JVM, tanpa
 * dependensi Android, supaya dapat diuji tanpa Robolectric.
 *
 * Format memakai locale pengguna (ID: pemisah ribuan ".", desimal ",";
 * EN: pemisah ribuan ",", desimal "."). PDB memakai bentuk ringkas
 * (triliun/miliar) supaya angka 13 digit tetap terbaca; persen dan tahun
 * memakai 1 desimal; PDB per kapita dibulatkan ke dolar.
 */
object CountryDataFormatter {

    fun formatValue(code: String, value: Double, isEnglish: Boolean): String {
        val locale = if (isEnglish) Locale.US else Locale("id", "ID")
        return when (code) {
            "NY.GDP.MKTP.CD" -> formatMoney(value, isEnglish)
            "NY.GDP.PCAP.CD" -> "US$" + grouping(value, 0, locale)
            "SP.DYN.LE00.IN" -> oneDecimal(value, locale) + if (isEnglish) " years" else " tahun"
            "SP.URB.TOTL.IN.ZS", "SL.UEM.TOTL.ZS" -> oneDecimal(value, locale) + "%"
            else -> grouping(value, 0, locale)
        }
    }

    fun formatMoney(value: Double, isEnglish: Boolean): String {
        val locale = if (isEnglish) Locale.US else Locale("id", "ID")
        val trillion = if (isEnglish) " trillion" else " triliun"
        val billion = if (isEnglish) " billion" else " miliar"
        return when {
            value >= 1e12 -> "US$" + oneDecimal(value / 1e12, locale) + trillion
            value >= 1e9 -> "US$" + oneDecimal(value / 1e9, locale) + billion
            else -> "US$" + grouping(value, 0, locale)
        }
    }

    fun grouping(value: Double, fractionDigits: Int, locale: Locale): String {
        val format = NumberFormat.getInstance(locale)
        format.maximumFractionDigits = fractionDigits
        format.minimumFractionDigits = fractionDigits
        format.isGroupingUsed = true
        return format.format(value)
    }

    fun oneDecimal(value: Double, locale: Locale): String = grouping(value, 1, locale)

    /**
     * Grafik batang teks dari deret tahunan (tahun menaik). Nilai null
     * dilewati; bila semua null/kosong, kembalikan baris kosong.
     * Panjang batang diskalakan ke nilai maksimum (maks
     * [COUNTRY_CHART_MAX_WIDTH] blok), minimal 1 blok bila nilai > 0.
     */
    fun barChart(points: List<AiCountryIndicatorValue>, format: (Double) -> String): List<String> {
        val known = points.filter { it.value != null }.sortedBy { it.year }
        if (known.isEmpty()) return emptyList()
        val max = known.maxOf { it.value!! }
        if (max <= 0) return emptyList()
        return known.map { point ->
            val value = point.value!!
            val width = ((value / max) * COUNTRY_CHART_MAX_WIDTH).roundToInt().coerceIn(1, COUNTRY_CHART_MAX_WIDTH)
            "${point.year} | ${"█".repeat(width)} ${format(value)}"
        }
    }
}
