package com.harimu.app.core.nusantara

import com.harimu.app.core.network.ApiCache
import com.harimu.app.core.network.CacheTtlClass
import com.harimu.app.core.network.HarimuHttp
import com.harimu.app.core.network.HttpProfile
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Metadata statis satu surah untuk fallback daftar (nama + arti + pewahyuan). */
data class QuranSurahMeta(
    val transliterationId: String,
    val translationId: String,
    val translationEn: String,
    val revelationId: String
)

/**
 * Satu edisi terjemahan dari katalog Quran-api / fawazahmed0 (B-03).
 * [id] adalah kunci di `editions.json` (garis bawah, mis.
 * `ind_indonesianislam`); [fileName] adalah nama berkas edisi (tanda hubung,
 * mis. `ind-indonesianislam.json`). [language] dinormalisasi ke kode
 * ("id"/"en") dari nama bahasa penuh di indeks ("Indonesian"/"English").
 */
data class QuranTranslationEdition(val id: String, val fileName: String, val author: String, val language: String)

/**
 * Adapter fallback Al-Qur'an via Quran-api / fawazahmed0 (E-05, C-06) —
 * fallback kanonik NUS-10 bila quran-api-id mati. File edisi statis via
 * jsDelivr (pin `@1`), tanpa kunci.
 *
 * Bentuk respons terverifikasi live 2026-12-01 (ketiga file 200):
 * `{"quran": [{"chapter": 1, "verse": 1, "text": "…"}, …]}` — 6.236 ayat
 * per edisi. Nama file memakai tanda hubung (`ind-indonesianislam.json`,
 * bukan garis bawah).
 *
 * Batasan yang didokumentasikan (bukan ditebak):
 * - Edisi fallback tidak menyediakan transliterasi latin maupun audio ayat —
 *   `latin`/`audioUrl` kosong pada jalur fallback.
 * - Satu edisi penuh (~1,4–2,0 MB) diunduh per bahasa dan di-cache STATIC
 *   30 hari; pemuatan fallback pertama lebih lambat daripada kanonik.
 * - Daftar surah memakai tabel nama statis di bawah (data nyata yang
 *   disalin dari respons kanonik quran-api-id `/surah`, 2026-12-01);
 *   jumlah ayat dihitung dari file edisi, bukan dari tabel.
 */
class QuranFallbackApi(private val cache: ApiCache? = null) {

    suspend fun surahs(): List<QuranSurah> {
        val arabic = editionVerses(ARABIC_EDITION)
        val counts = arabic.groupingBy { it.chapter ?: 0 }.eachCount()
        return (1..114).mapNotNull { number ->
            val meta = SURAH_META[number] ?: return@mapNotNull null
            QuranSurah(
                number = number,
                name = meta.transliterationId,
                translationId = meta.translationId,
                translationEn = meta.translationEn,
                verseCount = counts[number] ?: 0,
                revelationId = meta.revelationId
            )
        }.sortedBy { it.number }
    }

    suspend fun surah(number: Int): QuranSurahDetail {
        require(number in 1..114) { "Nomor surah harus 1–114" }
        val arabic = editionVerses(ARABIC_EDITION).filter { it.chapter == number }
        if (arabic.isEmpty()) {
            throw IllegalStateException("Surah $number tidak ditemukan di edisi fallback")
        }
        val indonesian = editionVerses(INDONESIAN_EDITION)
            .filter { it.chapter == number }
            .associateBy { it.verse }
        val english = editionVerses(ENGLISH_EDITION)
            .filter { it.chapter == number }
            .associateBy { it.verse }
        return buildDetail(number, arabic, indonesian, english)
    }

    /**
     * Rincian surah dengan edisi terjemahan pilihan (B-03): teks Arab selalu
     * dari edisi Arab; slot bahasa edisi yang dipilih diganti dengan edisi
     * itu, slot bahasa satunya tetap memakai edisi bawaan (Kemenag untuk ID,
     * Abdel Haleem untuk EN). Seperti jalur fallback lain, tidak ada
     * transliterasi latin maupun audio.
     */
    suspend fun surahWithEdition(number: Int, edition: QuranTranslationEdition): QuranSurahDetail {
        require(number in 1..114) { "Nomor surah harus 1–114" }
        val arabic = editionVerses(ARABIC_EDITION).filter { it.chapter == number }
        if (arabic.isEmpty()) {
            throw IllegalStateException("Surah $number tidak ditemukan di edisi fallback")
        }
        val chosen = editionVerses(edition.fileName)
            .filter { it.chapter == number }
            .associateBy { it.verse }
        val (indonesian, english) = if (edition.language == "id") {
            val englishDefault = editionVerses(ENGLISH_EDITION)
                .filter { it.chapter == number }
                .associateBy { it.verse }
            chosen to englishDefault
        } else {
            val indonesianDefault = editionVerses(INDONESIAN_EDITION)
                .filter { it.chapter == number }
                .associateBy { it.verse }
            indonesianDefault to chosen
        }
        return buildDetail(number, arabic, indonesian, english)
    }

    /**
     * Daftar edisi terjemahan kurasi (B-03) dari indeks `editions.json`
     * (di-cache STATIC): 6 edisi Indonesia + 8 edisi Inggris populer.
     * Indeksnya ada di root repo (`.../quran-api@1/editions.json`), BUKAN
     * di bawah `editions/` — diverifikasi live 2026-12-01 (200, 492 edisi).
     */
    suspend fun translationEditions(): List<QuranTranslationEdition> {
        val body = if (cache != null) {
            val outcome = cache.getOrFetch(
                key = cache.key("NUS-10", "editions-index"),
                functionId = "NUS-10",
                providerId = PROVIDER_ID,
                ttl = CacheTtlClass.STATIC,
                parse = { it },
                fetchRaw = { HarimuHttp.getText(EDITIONS_INDEX_URL, SERVICE, HttpProfile.TEXT_SLOW) }
            )
            outcome.value
        } else {
            HarimuHttp.getText(EDITIONS_INDEX_URL, SERVICE, HttpProfile.TEXT_SLOW)
        }
        return QuranEditionsJson.parse(body)
    }

    private fun buildDetail(
        number: Int,
        arabic: List<QuranEditionVerseDto>,
        indonesian: Map<Int?, QuranEditionVerseDto>,
        english: Map<Int?, QuranEditionVerseDto>
    ): QuranSurahDetail {
        val meta = SURAH_META[number]
        val verses = arabic.sortedBy { it.verse ?: 0 }.map { verse ->
            QuranVerse(
                number = verse.verse ?: 0,
                arabic = verse.text.orEmpty().trim(),
                latin = "",
                translationId = indonesian[verse.verse]?.text.orEmpty().trim(),
                translationEn = english[verse.verse]?.text.orEmpty().trim(),
                audioUrl = ""
            )
        }.filter { it.arabic.isNotBlank() }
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

    /** Satu file edisi penuh; di-cache STATIC bila [cache] tersedia. */
    private suspend fun editionVerses(fileName: String): List<QuranEditionVerseDto> {
        val url = "$EDITIONS_BASE/$fileName"
        val body = if (cache != null) {
            val outcome = cache.getOrFetch(
                key = cache.key("NUS-10", "edition", fileName),
                functionId = "NUS-10",
                providerId = PROVIDER_ID,
                ttl = CacheTtlClass.STATIC,
                parse = { it },
                fetchRaw = { HarimuHttp.getText(url, SERVICE, HttpProfile.TEXT_SLOW) }
            )
            outcome.value
        } else {
            HarimuHttp.getText(url, SERVICE, HttpProfile.TEXT_SLOW)
        }
        return HarimuHttp.decode<QuranEditionDto>(body, SERVICE).quran.orEmpty()
    }

    companion object {
        const val SERVICE = "Quran-api (jsDelivr)"
        const val PROVIDER_ID = "quran-api-jsdelivr"
        const val EDITIONS_BASE = "https://cdn.jsdelivr.net/gh/fawazahmed0/quran-api@1/editions"
        const val EDITIONS_INDEX_URL = "https://cdn.jsdelivr.net/gh/fawazahmed0/quran-api@1/editions.json"
        const val ARABIC_EDITION = "ara-quranuthmanihaf.json"
        const val INDONESIAN_EDITION = "ind-indonesianislam.json"
        const val ENGLISH_EDITION = "eng-abdelhaleem.json"

        /**
         * Edisi kurasi untuk pemilih terjemahan (B-03): semua 6 edisi
         * Indonesia + 8 edisi Inggris populer (dari 52 yang ada).
         * Kunci = kunci `editions.json` (garis bawah).
         */
        val CURATED_EDITION_IDS = listOf(
            "ind_indonesianislam",
            "ind_jalaladdinalmah",
            "ind_kingfahdcomplex",
            "ind_muhammadquraish",
            "ind_thesabiqcompany",
            "ind_unknown",
            "eng_abdelhaleem",
            "eng_abdullahyusufal",
            "eng_mohammedmarmadu",
            "eng_mustafakhattabg",
            "eng_muhammadtaqiudd",
            "eng_muhammadasad",
            "eng_ahmedali",
            "eng_maududi"
        )

        /**
         * Nama + arti + pewahyuan 114 surah — data nyata dari respons
         * kanonik `quran-api-id.vercel.app/surah` (2026-12-01).
         */
        val SURAH_META: Map<Int, QuranSurahMeta> = mapOf(
            1 to QuranSurahMeta("Al-Fatihah", "Pembukaan", "The Opening", "Makkiyyah"),
            2 to QuranSurahMeta("Al-Baqarah", "Sapi", "The Cow", "Madaniyyah"),
            3 to QuranSurahMeta("Ali 'Imran", "Keluarga Imran", "The Family of Imraan", "Madaniyyah"),
            4 to QuranSurahMeta("An-Nisa'", "Wanita", "The Women", "Madaniyyah"),
            5 to QuranSurahMeta("Al-Ma'idah", "Hidangan", "The Table", "Madaniyyah"),
            6 to QuranSurahMeta("Al-An'am", "Binatang Ternak", "The Cattle", "Makkiyyah"),
            7 to QuranSurahMeta("Al-A'raf", "Tempat Tertinggi", "The Heights", "Makkiyyah"),
            8 to QuranSurahMeta("Al-Anfal", "Rampasan Perang", "The Spoils of War", "Madaniyyah"),
            9 to QuranSurahMeta("At-Taubah", "Pengampunan", "The Repentance", "Madaniyyah"),
            10 to QuranSurahMeta("Yunus", "Yunus", "Jonas", "Makkiyyah"),
            11 to QuranSurahMeta("Hud", "Hud", "Hud", "Makkiyyah"),
            12 to QuranSurahMeta("Yusuf", "Yusuf", "Joseph", "Makkiyyah"),
            13 to QuranSurahMeta("Ar-Ra'd", "Guruh", "The Thunder", "Madaniyyah"),
            14 to QuranSurahMeta("Ibrahim", "Ibrahim", "Abraham", "Makkiyyah"),
            15 to QuranSurahMeta("Al-Hijr", "Hijr", "The Rock", "Makkiyyah"),
            16 to QuranSurahMeta("An-Nahl", "Lebah", "The Bee", "Makkiyyah"),
            17 to QuranSurahMeta("Al-Isra'", "Memperjalankan Malam Hari", "The Night Journey", "Makkiyyah"),
            18 to QuranSurahMeta("Al-Kahf", "Goa", "The Cave", "Makkiyyah"),
            19 to QuranSurahMeta("Maryam", "Maryam", "Mary", "Makkiyyah"),
            20 to QuranSurahMeta("Taha", "Taha", "Taa-Haa", "Makkiyyah"),
            21 to QuranSurahMeta("Al-Anbiya'", "Para Nabi", "The Prophets", "Makkiyyah"),
            22 to QuranSurahMeta("Al-Hajj", "Haji", "The Pilgrimage", "Madaniyyah"),
            23 to QuranSurahMeta("Al-Mu'minun", "Orang-Orang Mukmin", "The Believers", "Makkiyyah"),
            24 to QuranSurahMeta("An-Nur", "Cahaya", "The Light", "Madaniyyah"),
            25 to QuranSurahMeta("Al-Furqan", "Pembeda", "The Criterion", "Makkiyyah"),
            26 to QuranSurahMeta("Asy-Syu'ara'", "Para Penyair", "The Poets", "Makkiyyah"),
            27 to QuranSurahMeta("An-Naml", "Semut-semut", "The Ant", "Makkiyyah"),
            28 to QuranSurahMeta("Al-Qasas", "Kisah-Kisah", "The Stories", "Makkiyyah"),
            29 to QuranSurahMeta("Al-'Ankabut", "Laba-Laba", "The Spider", "Makkiyyah"),
            30 to QuranSurahMeta("Ar-Rum", "Romawi", "The Romans", "Makkiyyah"),
            31 to QuranSurahMeta("Luqman", "Luqman", "Luqman", "Makkiyyah"),
            32 to QuranSurahMeta("As-Sajdah", "Sajdah", "The Prostration", "Makkiyyah"),
            33 to QuranSurahMeta("Al-Ahzab", "Golongan Yang Bersekutu", "The Clans", "Madaniyyah"),
            34 to QuranSurahMeta("Saba'", "Saba'", "Sheba", "Makkiyyah"),
            35 to QuranSurahMeta("Fatir", "Maha Pencipta", "The Originator", "Makkiyyah"),
            36 to QuranSurahMeta("Yasin", "Yasin", "Yaseen", "Makkiyyah"),
            37 to QuranSurahMeta("As-Saffat", "Barisan-Barisan", "Those drawn up in Ranks", "Makkiyyah"),
            38 to QuranSurahMeta("Sad", "Sad", "The letter Saad", "Makkiyyah"),
            39 to QuranSurahMeta("Az-Zumar", "Rombongan", "The Groups", "Makkiyyah"),
            40 to QuranSurahMeta("Gafir", "Maha Pengampun", "The Forgiver", "Makkiyyah"),
            41 to QuranSurahMeta("Fussilat", "Yang Dijelaskan", "Explained in detail", "Makkiyyah"),
            42 to QuranSurahMeta("Asy-Syura", "Musyawarah", "Consultation", "Makkiyyah"),
            43 to QuranSurahMeta("Az-Zukhruf", "Perhiasan", "Ornaments of gold", "Makkiyyah"),
            44 to QuranSurahMeta("Ad-Dukhan", "Kabut", "The Smoke", "Makkiyyah"),
            45 to QuranSurahMeta("Al-Jasiyah", "Berlutut", "Crouching", "Makkiyyah"),
            46 to QuranSurahMeta("Al-Ahqaf", "Bukit Pasir", "The Dunes", "Makkiyyah"),
            47 to QuranSurahMeta("Muhammad", "Muhammad", "Muhammad", "Madaniyyah"),
            48 to QuranSurahMeta("Al-Fath", "Kemenangan", "The Victory", "Madaniyyah"),
            49 to QuranSurahMeta("Al-Hujurat", "Kamar-Kamar", "The Inner Apartments", "Madaniyyah"),
            50 to QuranSurahMeta("Qaf", "Qaf", "The letter Qaaf", "Makkiyyah"),
            51 to QuranSurahMeta("Az-Zariyat", "Angin yang Menerbangkan", "The Winnowing Winds", "Makkiyyah"),
            52 to QuranSurahMeta("At-Tur", "Bukit Tursina", "The Mount", "Makkiyyah"),
            53 to QuranSurahMeta("An-Najm", "Bintang", "The Star", "Makkiyyah"),
            54 to QuranSurahMeta("Al-Qamar", "Bulan", "The Moon", "Makkiyyah"),
            55 to QuranSurahMeta("Ar-Rahman", "Maha Pengasih", "The Beneficent", "Madaniyyah"),
            56 to QuranSurahMeta("Al-Waqi'ah", "Hari Kiamat", "The Inevitable", "Makkiyyah"),
            57 to QuranSurahMeta("Al-Hadid", "Besi", "The Iron", "Madaniyyah"),
            58 to QuranSurahMeta("Al-Mujadalah", "Gugatan", "The Pleading Woman", "Madaniyyah"),
            59 to QuranSurahMeta("Al-Hasyr", "Pengusiran", "The Exile", "Madaniyyah"),
            60 to QuranSurahMeta("Al-Mumtahanah", "Wanita Yang Diuji", "She that is to be examined", "Madaniyyah"),
            61 to QuranSurahMeta("As-Saff", "Barisan", "The Ranks", "Madaniyyah"),
            62 to QuranSurahMeta("Al-Jumu'ah", "Jumat", "Friday", "Madaniyyah"),
            63 to QuranSurahMeta("Al-Munafiqun", "Orang-Orang Munafik", "The Hypocrites", "Madaniyyah"),
            64 to QuranSurahMeta("At-Tagabun", "Pengungkapan Kesalahan", "Mutual Disillusion", "Madaniyyah"),
            65 to QuranSurahMeta("At-Talaq", "Talak", "Divorce", "Madaniyyah"),
            66 to QuranSurahMeta("At-Tahrim", "Pengharaman", "The Prohibition", "Madaniyyah"),
            67 to QuranSurahMeta("Al-Mulk", "Kerajaan", "The Sovereignty", "Makkiyyah"),
            68 to QuranSurahMeta("Al-Qalam", "Pena", "The Pen", "Makkiyyah"),
            69 to QuranSurahMeta("Al-Haqqah", "Hari Kiamat", "The Reality", "Makkiyyah"),
            70 to QuranSurahMeta("Al-Ma'arij", "Tempat Naik", "The Ascending Stairways", "Makkiyyah"),
            71 to QuranSurahMeta("Nuh", "Nuh", "Noah", "Makkiyyah"),
            72 to QuranSurahMeta("Al-Jinn", "Jin", "The Jinn", "Makkiyyah"),
            73 to QuranSurahMeta("Al-Muzzammil", "Orang Yang Berselimut", "The Enshrouded One", "Makkiyyah"),
            74 to QuranSurahMeta("Al-Muddassir", "Orang Yang Berkemul", "The Cloaked One", "Makkiyyah"),
            75 to QuranSurahMeta("Al-Qiyamah", "Hari Kiamat", "The Resurrection", "Makkiyyah"),
            76 to QuranSurahMeta("Al-Insan", "Manusia", "Man", "Madaniyyah"),
            77 to QuranSurahMeta("Al-Mursalat", "Malaikat Yang Diutus", "The Emissaries", "Makkiyyah"),
            78 to QuranSurahMeta("An-Naba'", "Berita Besar", "The Announcement", "Makkiyyah"),
            79 to QuranSurahMeta("An-Nazi'at", "Malaikat Yang Mencabut", "Those who drag forth", "Makkiyyah"),
            80 to QuranSurahMeta("'Abasa", "Bermuka Masam", "He frowned", "Makkiyyah"),
            81 to QuranSurahMeta("At-Takwir", "Penggulungan", "The Overthrowing", "Makkiyyah"),
            82 to QuranSurahMeta("Al-Infitar", "Terbelah", "The Cleaving", "Makkiyyah"),
            83 to QuranSurahMeta("Al-Mutaffifin", "Orang-Orang Curang", "Defrauding", "Makkiyyah"),
            84 to QuranSurahMeta("Al-Insyiqaq", "Terbelah", "The Splitting Open", "Makkiyyah"),
            85 to QuranSurahMeta("Al-Buruj", "Gugusan Bintang", "The Constellations", "Makkiyyah"),
            86 to QuranSurahMeta("At-Tariq", "Yang Datang Di Malam Hari", "The Morning Star", "Makkiyyah"),
            87 to QuranSurahMeta("Al-A'la", "Maha Tinggi", "The Most High", "Makkiyyah"),
            88 to QuranSurahMeta("Al-Gasyiyah", "Hari Kiamat", "The Overwhelming", "Makkiyyah"),
            89 to QuranSurahMeta("Al-Fajr", "Fajar", "The Dawn", "Makkiyyah"),
            90 to QuranSurahMeta("Al-Balad", "Negeri", "The City", "Makkiyyah"),
            91 to QuranSurahMeta("Asy-Syams", "Matahari", "The Sun", "Makkiyyah"),
            92 to QuranSurahMeta("Al-Lail", "Malam", "The Night", "Makkiyyah"),
            93 to QuranSurahMeta("Ad-Duha", "Duha", "The Morning Hours", "Makkiyyah"),
            94 to QuranSurahMeta("Asy-Syarh", "Lapang", "The Consolation", "Makkiyyah"),
            95 to QuranSurahMeta("At-Tin", "Buah Tin", "The Fig", "Makkiyyah"),
            96 to QuranSurahMeta("Al-'Alaq", "Segumpal Darah", "The Clot", "Makkiyyah"),
            97 to QuranSurahMeta("Al-Qadr", "Kemuliaan", "The Power, Fate", "Makkiyyah"),
            98 to QuranSurahMeta("Al-Bayyinah", "Bukti Nyata", "The Evidence", "Madaniyyah"),
            99 to QuranSurahMeta("Az-Zalzalah", "Guncangan", "The Earthquake", "Madaniyyah"),
            100 to QuranSurahMeta("Al-'Adiyat", "Kuda Yang Berlari Kencang", "The Chargers", "Makkiyyah"),
            101 to QuranSurahMeta("Al-Qari'ah", "Hari Kiamat", "The Calamity", "Makkiyyah"),
            102 to QuranSurahMeta("At-Takasur", "Bermegah-Megahan", "Competition", "Makkiyyah"),
            103 to QuranSurahMeta("Al-'Asr", "Asar", "The Declining Day, Epoch", "Makkiyyah"),
            104 to QuranSurahMeta("Al-Humazah", "Pengumpat", "The Traducer", "Makkiyyah"),
            105 to QuranSurahMeta("Al-Fil", "Gajah", "The Elephant", "Makkiyyah"),
            106 to QuranSurahMeta("Quraisy", "Quraisy", "Quraysh", "Makkiyyah"),
            107 to QuranSurahMeta("Al-Ma'un", "Barang Yang Berguna", "Almsgiving", "Makkiyyah"),
            108 to QuranSurahMeta("Al-Kausar", "Pemberian Yang Banyak", "Abundance", "Makkiyyah"),
            109 to QuranSurahMeta("Al-Kafirun", "Orang-Orang kafir", "The Disbelievers", "Makkiyyah"),
            110 to QuranSurahMeta("An-Nasr", "Pertolongan", "Divine Support", "Madaniyyah"),
            111 to QuranSurahMeta("Al-Lahab", "Api Yang Bergejolak", "The Palm Fibre", "Makkiyyah"),
            112 to QuranSurahMeta("Al-Ikhlas", "Ikhlas", "Sincerity", "Makkiyyah"),
            113 to QuranSurahMeta("Al-Falaq", "Subuh", "The Dawn", "Makkiyyah"),
            114 to QuranSurahMeta("An-Nas", "Manusia", "Mankind", "Makkiyyah")
        )
    }
}

/** Pemetaan indeks edisi Quran-api → daftar kurasi; dipisah agar bisa diuji tanpa jaringan. */
object QuranEditionsJson {

    fun parse(body: String): List<QuranTranslationEdition> {
        val index = HarimuHttp.decode<Map<String, QuranEditionIndexDto>>(
            body,
            QuranFallbackApi.SERVICE
        )
        return QuranFallbackApi.CURATED_EDITION_IDS.mapNotNull { id ->
            val dto = index[id] ?: return@mapNotNull null
            val language = when (dto.language?.trim()) {
                "Indonesian" -> "id"
                "English" -> "en"
                else -> return@mapNotNull null
            }
            val fileName = dto.name?.trim()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            QuranTranslationEdition(
                id = id,
                fileName = "$fileName.json",
                author = dto.author.orEmpty().trim(),
                language = language
            )
        }
    }
}

@Serializable
private data class QuranEditionDto(@SerialName("quran") val quran: List<QuranEditionVerseDto>? = null)

@Serializable
private data class QuranEditionIndexDto(
    @SerialName("name") val name: String? = null,
    @SerialName("author") val author: String? = null,
    @SerialName("language") val language: String? = null
)

@Serializable
private data class QuranEditionVerseDto(
    @SerialName("chapter") val chapter: Int? = null,
    @SerialName("verse") val verse: Int? = null,
    @SerialName("text") val text: String? = null
)
