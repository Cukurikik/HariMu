package com.harimu.app.core.nusantara

import com.harimu.app.core.network.ApiCache
import com.harimu.app.core.network.CacheTtlClass
import com.harimu.app.core.network.HarimuHttp
import com.harimu.app.core.network.HttpProfile
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Data source Al-Qur'an via Quran Cloud (E-06, C-06) — langkah ketiga rantai
 * NUS-10 (quran-api-id → jsDelivr → Quran Cloud → firebaseio), hanya
 * darurat bila dua langkah sebelumnya gagal.
 *
 * Endpoint terverifikasi live 2026-12-01 (200):
 * - Daftar: `GET https://api.alquran.cloud/v1/surah`
 *   → `{"code": 200, "status": "OK", "data": [{"number": 1, "name": "…",
 *   "englishName": "Al-Faatiha", "englishNameTranslation": "The Opening",
 *   "revelationType": "Meccan", "numberOfAyahs": 7}]}`
 * - Rincian 3 edisi sekaligus (satu request):
 *   `GET https://api.alquran.cloud/v1/surah/{n}/editions/quran-uthmani,id.indonesian,en.sahih`
 *   → `{"code": 200, "data": [{edition: {identifier: "quran-uthmani"},
 *   ayahs: [...]}, {identifier: "id.indonesian"}, {identifier: "en.sahih"}]}`
 *
 * Batasan yang didokumentasikan (bukan ditebak):
 * - API ini DIAM-DIAM mengganti edisi yang tidak dikenal: meminta
 *   `en.abdelhaleem` (tidak ada di katalog) mengembalikan edisi
 *   `quran-uthmani-quran-academy` (teks Arab!) tanpa error — diverifikasi
 *   live 2026-12-01. Karena itu adapter MEMERIKSA `identifier` setiap
 *   edisi yang kembali dan gagal bila tidak cocok dengan yang diminta.
 * - Edisi Inggris yang dipakai adalah `en.sahih` (Saheeh International),
 *   bukan Abdel Haleem — yang terakhir tidak tersedia di Quran Cloud.
 * - Seperti fallback jsDelivr, jalur ini tidak menyediakan transliterasi
 *   latin maupun audio ayat — `latin`/`audioUrl` kosong.
 * - Ayat pertama edisi `quran-uthmani` diawali BOM (U+FEFF) — dilucuti.
 * - Nama/arti surah diambil dari tabel statis [SURAH_META] (sama seperti
 *   fallback jsDelivr), bukan dari respons — agar konsisten di semua jalur.
 */
interface QuranCloudApi {
    suspend fun surahs(): List<QuranSurah>
    suspend fun surah(number: Int): QuranSurahDetail
}

class HttpQuranCloudApi(private val cache: ApiCache? = null, private val baseUrl: String = DEFAULT_BASE_URL) :
    QuranCloudApi {

    override suspend fun surahs(): List<QuranSurah> {
        val body = fetchCached("surahs") { HarimuHttp.getText("$baseUrl/v1/surah", SERVICE, HttpProfile.TEXT) }
        val dto = HarimuHttp.decode<QuranCloudListDto>(body, SERVICE)
        if (dto.code != 200 || dto.data.isNullOrEmpty()) {
            throw IllegalStateException("Quran Cloud tidak mengembalikan daftar surah")
        }
        return dto.data.mapNotNull { item ->
            val number = item.number ?: return@mapNotNull null
            val meta = SURAH_META[number]
            QuranSurah(
                number = number,
                name = meta?.transliterationId ?: item.englishName.orEmpty(),
                translationId = meta?.translationId.orEmpty(),
                translationEn = meta?.translationEn ?: item.englishNameTranslation.orEmpty(),
                verseCount = item.numberOfAyahs ?: 0,
                revelationId = meta?.revelationId.orEmpty()
            )
        }.sortedBy { it.number }
    }

    override suspend fun surah(number: Int): QuranSurahDetail {
        require(number in 1..114) { "Nomor surah harus 1–114" }
        val url = "$baseUrl/v1/surah/$number/editions/$EDITIONS"
        val body = fetchCached("surah-$number") { HarimuHttp.getText(url, SERVICE, HttpProfile.TEXT) }
        return QuranCloudJson.parseSurah(body, number)
    }

    private suspend fun fetchCached(keySuffix: String, fetchRaw: suspend () -> String): String {
        val cache = this.cache ?: return fetchRaw()
        return cache.getOrFetch(
            key = cache.key("NUS-10", "quran-cloud", keySuffix),
            functionId = "NUS-10",
            providerId = PROVIDER_ID,
            ttl = CacheTtlClass.STATIC,
            parse = { it },
            fetchRaw = fetchRaw
        ).value
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://api.alquran.cloud"
        const val SERVICE = "Quran Cloud"
        const val PROVIDER_ID = "quran-cloud"
        const val EDITIONS = "quran-uthmani,id.indonesian,en.sahih"
        val SURAH_META: Map<Int, QuranSurahMeta> = QuranFallbackApi.SURAH_META
    }
}

/** Pemetaan JSON Quran Cloud; dipisah agar bisa diuji tanpa jaringan. */
object QuranCloudJson {

    fun parseSurah(body: String, number: Int): QuranSurahDetail {
        val dto = HarimuHttp.decode<QuranCloudEditionsDto>(body, HttpQuranCloudApi.SERVICE)
        if (dto.code != 200 || dto.data.isNullOrEmpty()) {
            throw IllegalStateException("Quran Cloud tidak mengembalikan surah $number")
        }
        val byId = dto.data.associateBy { it.edition?.identifier }
        val arabic = byId["quran-uthmani"]
            ?: throw IllegalStateException("Quran Cloud mengembalikan edisi yang salah (bukan quran-uthmani)")
        val indonesian = byId["id.indonesian"]
            ?: throw IllegalStateException("Quran Cloud mengembalikan edisi yang salah (bukan id.indonesian)")
        val english = byId["en.sahih"]
            ?: throw IllegalStateException("Quran Cloud mengembalikan edisi yang salah (bukan en.sahih)")
        val arabicByVerse = arabic.ayahs.orEmpty().associateBy { it.numberInSurah }
        val indonesianByVerse = indonesian.ayahs.orEmpty().associateBy { it.numberInSurah }
        val englishByVerse = english.ayahs.orEmpty().associateBy { it.numberInSurah }
        val meta = HttpQuranCloudApi.SURAH_META[number]
        val verses = arabicByVerse.keys.filterNotNull().sorted().mapNotNull { verseNumber ->
            val ayah = arabicByVerse[verseNumber] ?: return@mapNotNull null
            val arabicText = ayah.text.orEmpty().trim().trimStart('\uFEFF')
            if (arabicText.isBlank()) return@mapNotNull null
            QuranVerse(
                number = verseNumber,
                arabic = arabicText,
                latin = "",
                translationId = indonesianByVerse[verseNumber]?.text.orEmpty().trim(),
                translationEn = englishByVerse[verseNumber]?.text.orEmpty().trim(),
                audioUrl = ""
            )
        }
        if (verses.isEmpty()) {
            throw IllegalStateException("Quran Cloud tidak mengembalikan ayat surah $number")
        }
        val surah = QuranSurah(
            number = number,
            name = meta?.transliterationId ?: "Surah $number",
            translationId = meta?.translationId.orEmpty(),
            translationEn = meta?.translationEn.orEmpty(),
            verseCount = verses.size,
            revelationId = meta?.revelationId.orEmpty()
        )
        return QuranSurahDetail(surah = surah, verses = verses)
    }
}

@Serializable
private data class QuranCloudListDto(
    @SerialName("code") val code: Int? = null,
    @SerialName("status") val status: String? = null,
    @SerialName("data") val data: List<QuranCloudSurahDto>? = null
)

@Serializable
private data class QuranCloudSurahDto(
    @SerialName("number") val number: Int? = null,
    @SerialName("name") val name: String? = null,
    @SerialName("englishName") val englishName: String? = null,
    @SerialName("englishNameTranslation") val englishNameTranslation: String? = null,
    @SerialName("revelationType") val revelationType: String? = null,
    @SerialName("numberOfAyahs") val numberOfAyahs: Int? = null
)

@Serializable
private data class QuranCloudEditionsDto(
    @SerialName("code") val code: Int? = null,
    @SerialName("status") val status: String? = null,
    @SerialName("data") val data: List<QuranCloudEditionDto>? = null
)

@Serializable
private data class QuranCloudEditionDto(
    @SerialName("edition") val edition: QuranCloudEditionInfoDto? = null,
    @SerialName("ayahs") val ayahs: List<QuranCloudAyahDto>? = null
)

@Serializable
private data class QuranCloudEditionInfoDto(@SerialName("identifier") val identifier: String? = null)

@Serializable
private data class QuranCloudAyahDto(
    @SerialName("number") val number: Int? = null,
    @SerialName("text") val text: String? = null,
    @SerialName("numberInSurah") val numberInSurah: Int? = null
)
