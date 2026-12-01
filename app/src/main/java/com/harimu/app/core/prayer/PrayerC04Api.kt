package com.harimu.app.core.prayer

import com.harimu.app.core.network.HarimuHttp
import com.harimu.app.core.network.HarimuHttpException
import com.harimu.app.core.network.HttpProfile
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Satu hari dalam berkas bulanan C04. */
data class C04Day(
    val date: LocalDate,
    val imsak: String,
    val subuh: String,
    val terbit: String,
    val dhuha: String,
    val dzuhur: String,
    val ashar: String,
    val maghrib: String,
    val isya: String
)

/**
 * Data source arsip bulanan jadwal sholat (E-13): satu berkas per kota/bulan.
 */
interface PrayerC04Api {
    suspend fun monthlySchedule(slug: String, year: Int, month: Int): List<C04Day>

    /** URL mentah satu berkas bulanan — dipakai repository untuk cache teks respons (F-6). */
    fun monthlyUrl(slug: String, year: Int, month: Int): String
}

/**
 * Data source fallback jadwal sholat (E-13/R-14, C-06): arsip bulanan
 * lakuapik/jadwalsholatorg — `raw.githubusercontent.com/lakuapik/
 * jadwalsholatorg/master/adzan/{slug}/{tahun}/{bulan}.json`.
 *
 * Penyimpangan kontrak yang didokumentasikan (C-06 §1 menyebut statically):
 * URL statically mengembalikan 301 ke `http://` (cleartext) yang diblokir
 * konfigurasi keamanan jaringan aplikasi — dipakai URL GitHub raw langsung
 * (konten repo yang sama, diverifikasi 200 live 2026-12-01). Id provider
 * tetap `c04-statically` agar health/override stabil.
 *
 * Batas jujur (diverifikasi live 2026-12-01):
 * - Berkas bulanan; bulan berjalan bisa belum ada (mis. `2026/12.json`
 *   masih 404 pada 2026-12-01) — dalam hal itu dipakai berkas bulan lalu
 *   dengan penanda eksplisit "data bulan lalu" (P-07), bukan disajikan
 *   sebagai jadwal bulan berjalan.
 * - Slug kota adalah nama tanpa spasi/huruf non-alfabet, tanpa awalan
 *   "kota"/"kabupaten" (mis. "KOTA JAKARTA" → "jakarta"). Tidak semua kota
 *   MyQuran ada di repo ini ("jakarta" polos 404 — hanya jakarta barat/
 *   pusat/selatan/timur/utara); bila slug 404, fallback gagal dan error
 *   MyQuran asli yang ditampilkan.
 * - Nama kolom berbeda dari MyQuran: imsyak/shubuh/ashr/magrib.
 */
class HttpPrayerC04Api(private val baseUrl: String = DEFAULT_BASE_URL) : PrayerC04Api {

    override suspend fun monthlySchedule(slug: String, year: Int, month: Int): List<C04Day> {
        val body = try {
            HarimuHttp.getText(monthlyUrl(slug, year, month), SERVICE, HttpProfile.TEXT)
        } catch (error: HarimuHttpException) {
            throw error.toPrayerTimesException()
        }
        return PrayerC04Json.parseMonthly(body)
    }

    override fun monthlyUrl(slug: String, year: Int, month: Int): String {
        val monthPart = "%02d".format(month)
        return HarimuHttp.url(baseUrl, "adzan", slug, year.toString(), "$monthPart.json").toString()
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://raw.githubusercontent.com/lakuapik/jadwalsholatorg/master"
        const val SERVICE = "c04-statically"
        const val PROVIDER_ID = "c04-statically"
    }
}

/** Pemetaan JSON bulanan C04; dipisah agar bisa diuji tanpa jaringan. */
object PrayerC04Json {

    fun parseMonthly(body: String): List<C04Day> {
        val days = try {
            HarimuHttp.decode<List<C04DayDto>>(body, HttpPrayerC04Api.SERVICE)
        } catch (error: HarimuHttpException) {
            throw error.toPrayerTimesException()
        }
        return days.mapNotNull { dto ->
            val date = runCatching { LocalDate.parse(dto.date.trim()) }.getOrNull() ?: return@mapNotNull null
            val schedule = C04Day(
                date = date,
                imsak = dto.imsak.trim(),
                subuh = dto.subuh.trim(),
                terbit = dto.terbit.trim(),
                dhuha = dto.dhuha.trim(),
                dzuhur = dto.dzuhur.trim(),
                ashar = dto.ashar.trim(),
                maghrib = dto.maghrib.trim(),
                isya = dto.isya.trim()
            )
            if (schedule.subuh.isBlank() && schedule.maghrib.isBlank()) null else schedule
        }
    }
}

/**
 * Turunkan slug C04 dari nama kota MyQuran ("KOTA JAKARTA" → "jakarta",
 * "KAB. BENGKAYANG" → "bengkayang", "Yogyakarta" → "yogyakarta").
 * Awalan hanya dibuang bila merupakan kata sendiri — "Kabanjahe" tetap
 * "kabanjahe", bukan "anjahe".
 */
fun toC04Slug(cityName: String): String {
    val words = cityName.lowercase().split(Regex("[^a-z]+")).filter { it.isNotBlank() }
    val withoutPrefix = when (words.firstOrNull()) {
        "kota", "kabupaten", "kab" -> words.drop(1)
        else -> words
    }
    return withoutPrefix.joinToString("").ifBlank { words.joinToString("") }
}

/**
 * Pilih entri untuk [date] dari berkas satu bulan: tanggal persis bila ada;
 * bila berkasnya bulan lain (fallback bulan lalu), hari yang sama di bulan
 * berkas itu (1 Des → 1 Nov); bila tidak ada juga, hari terakhir berkas.
 */
internal fun pickC04Day(days: List<C04Day>, date: LocalDate): C04Day? {
    if (days.isEmpty()) return null
    days.firstOrNull { it.date == date }?.let { return it }
    val fileMonth = YearMonth.from(days.first().date)
    val dayInFileMonth = minOf(date.dayOfMonth, fileMonth.lengthOfMonth())
    val wanted = LocalDate.of(fileMonth.year, fileMonth.month, dayInFileMonth)
    days.firstOrNull { it.date == wanted }?.let { return it }
    return days.maxByOrNull { it.date }
}

@Serializable
private data class C04DayDto(
    @SerialName("tanggal") val date: String = "",
    @SerialName("imsyak") val imsak: String = "",
    @SerialName("shubuh") val subuh: String = "",
    val terbit: String = "",
    val dhuha: String = "",
    val dzuhur: String = "",
    @SerialName("ashr") val ashar: String = "",
    @SerialName("magrib") val maghrib: String = "",
    val isya: String = ""
)
