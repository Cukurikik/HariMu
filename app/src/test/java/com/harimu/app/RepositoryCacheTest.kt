package com.harimu.app

import com.harimu.app.core.data.ApiCacheDao
import com.harimu.app.core.data.ApiCacheEntity
import com.harimu.app.core.network.ApiCache
import com.harimu.app.core.network.CacheTtlClass
import com.harimu.app.core.nusantara.HttpQuranApi
import com.harimu.app.core.nusantara.QuranFallbackApi
import com.harimu.app.core.nusantara.QuranRepository
import com.harimu.app.core.nusantara.QuranTranslationEdition
import com.harimu.app.core.prayer.HttpPrayerTimesApi
import com.harimu.app.core.prayer.PrayerTimesRepository
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Uji luring F-6 (R-13) di level repository: jadwal yang sudah pernah
 * dimuat tetap disajikan saat API mati, ditandai basi; tanpa cache,
 * kegagalan diteruskan sebagai error (tidak ada jadwal karangan).
 * API memakai host mati (`offline.invalid`) agar tidak ada jaringan nyata.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class RepositoryCacheTest {

    private class FakeApiCacheDao : ApiCacheDao {
        val map = LinkedHashMap<String, ApiCacheEntity>()
        override suspend fun getByKey(key: String): ApiCacheEntity? = map[key]
        override suspend fun put(entity: ApiCacheEntity) {
            map[entity.key] = entity
        }

        override suspend fun deleteByKey(key: String) {
            map.remove(key)
        }

        override suspend fun deleteExpired(now: Long): Int {
            val expired = map.values.filter { it.expiresAt <= now }
            expired.forEach { map.remove(it.key) }
            return expired.size
        }

        override suspend fun clearAll() {
            map.clear()
        }

        override suspend fun count(): Int = map.size
        override suspend fun totalBytes(): Long =
            map.values.sumOf { it.responseJson.toByteArray(Charsets.UTF_8).size.toLong() }

        override suspend fun pruneOldest(count: Int) {
            repeat(count) { map.keys.firstOrNull()?.let { map.remove(it) } }
        }
    }

    private val citiesJson = """
        {"status":true,"data":[{"id":"121","lokasi":"KOTA YOGYAKARTA"}]}
    """.trimIndent()

    private val scheduleJson = """
        {"status":true,"data":{"id":121,"lokasi":"KOTA YOGYAKARTA","daerah":"DI YOGYAKARTA",
         "jadwal":{"tanggal":"01 Des 2026","date":"2026-12-01","imsak":"04:15","subuh":"04:25",
          "terbit":"05:45","dhuha":"06:10","dzuhur":"11:45","ashar":"15:05","maghrib":"17:50","isya":"19:05"}}}
    """.trimIndent()

    private val date = LocalDate.of(2026, 12, 1)

    private fun offlineRepository(cache: ApiCache): PrayerTimesRepository =
        PrayerTimesRepository(HttpPrayerTimesApi("https://offline.invalid"), cache)

    private suspend fun seedCitiesAndSchedule(cache: ApiCache) {
        val citiesKey = cache.key("CORE-15", "cities", "yogya")
        assertTrue(cache.putRaw(citiesKey, "CORE-15", "myquran", citiesJson, CacheTtlClass.DAILY))
        val scheduleKey = cache.key("CORE-15", "schedule", "121", "2026-12-01")
        assertTrue(cache.putRaw(scheduleKey, "CORE-15", "myquran", scheduleJson, CacheTtlClass.DAILY))
    }

    @Test
    fun offlineServesStaleCachedSchedule() = runBlocking {
        var now = 1_000_000L
        val dao = FakeApiCacheDao()
        val cache = ApiCache(dao, nowMillis = { now })
        val repository = offlineRepository(cache)
        seedCitiesAndSchedule(cache)
        // Lewati TTL DAILY; refresh background ke host mati gagal diam-diam.
        now += CacheTtlClass.DAILY.ttlMillis + 1_000
        val result = repository.loadDetailed("yogya", date)
        assertTrue(result.isSuccess)
        val cached = result.getOrThrow()
        assertTrue(cached.isStale)
        assertEquals("KOTA YOGYAKARTA", cached.value.city)
        assertEquals("04:25", cached.value.subuh)
        assertEquals("17:50", cached.value.maghrib)
        assertEquals("myquran", cached.sourceProviderId)
    }

    @Test
    fun offlineWithoutCacheFailsInsteadOfInventing() = runBlocking {
        val cache = ApiCache(FakeApiCacheDao(), nowMillis = { 1_000_000L })
        val repository = offlineRepository(cache)
        val result = repository.loadDetailed("yogya", date)
        assertTrue(result.isFailure)
    }

    @Test
    fun freshCacheIsServedWithoutHittingApi() = runBlocking {
        val dao = FakeApiCacheDao()
        val cache = ApiCache(dao, nowMillis = { 1_000_000L })
        val repository = offlineRepository(cache)
        seedCitiesAndSchedule(cache)
        val result = repository.loadDetailed("yogya", date)
        assertTrue(result.isSuccess)
        val cached = result.getOrThrow()
        assertFalse(cached.isStale)
        assertTrue(cached.fromCache)
        assertEquals(1_000_000L, cached.fetchedAtMillis)
    }

    // C-06: rincian surah kanonik (~349 KB) tidak lagi diunduh pada setiap
    // buka — disajikan dari cache STATIC. Base URL mati membuktikan
    // jaringan tidak disentuh.
    private val surahDetailJson = """
        {"data":{"number":1,"numberOfVerses":7,
         "name":{"transliteration":"Al-Fatihah","translation":{"id":"Pembukaan","en":"The Opening"}},
         "revelation":{"id":"Makkiyyah"},
         "verses":[{"number":{"inSurah":1},
          "text":{"arab":"بِسْمِ اللَّهِ","transliteration":{"en":"Bismillaahir Rahmaanir Raheem"}},
          "translation":{"id":"Dengan menyebut nama Allah.","en":"In the name of Allah."},
          "audio":{"primary":"https://example.invalid/1.mp3"}}]}}
    """.trimIndent()

    @Test
    fun quranSurahDetailServedFromStaticCacheWithoutNetwork() = runBlocking {
        val dao = FakeApiCacheDao()
        val cache = ApiCache(dao, nowMillis = { 1_000_000L })
        val key = cache.key("NUS-10", "surah-kanonik", "1")
        assertTrue(cache.putRaw(key, "NUS-10", "quran-api-id", surahDetailJson, CacheTtlClass.STATIC))
        val repository = QuranRepository(api = HttpQuranApi(cache, "https://offline.invalid"))
        val result = repository.surah(1)
        assertTrue(result.isSuccess)
        val detail = result.getOrThrow()
        assertEquals("Al-Fatihah", detail.surah.name)
        assertEquals("Pembukaan", detail.surah.translationId)
        assertEquals(1, detail.verses.size)
        assertEquals("بِسْمِ اللَّهِ", detail.verses[0].arabic)
        assertEquals("Dengan menyebut nama Allah.", detail.verses[0].translationId)
        assertEquals("In the name of Allah.", detail.verses[0].translationEn)
    }

    // B-03: edisi terjemahan pilihan mengganti slot bahasanya; slot bahasa
    // satunya tetap memakai edisi bawaan. Semua berkas edisi di-seed ke
    // cache — tidak ada jaringan.
    private fun editionFile(vararg verses: Pair<Int, String>): String {
        val items = verses.joinToString(",") { (number, text) ->
            """{"chapter":1,"verse":$number,"text":"$text"}"""
        }
        return """{"quran":[$items]}"""
    }

    @Test
    fun quranSurahWithEditionReplacesOnlyChosenLanguageSlot() = runBlocking {
        val dao = FakeApiCacheDao()
        val cache = ApiCache(dao, nowMillis = { 1_000_000L })
        val arabic = editionFile(1 to "بِسْمِ اللَّهِ", 2 to "ٱلْحَمْدُ لِلَّهِ")
        val indonesian = editionFile(
            1 to "Dengan menyebut nama Allah.",
            2 to "Segala puji bagi Allah."
        )
        val englishDefault = editionFile(
            1 to "In the name of Allah.",
            2 to "All praise is due to Allah."
        )
        val yusufAli = editionFile(
            1 to "In the name of Allah, Most Gracious, Most Merciful.",
            2 to "Praise be to Allah, the Cherisher and Sustainer of the worlds."
        )
        listOf(
            "ara-quranuthmanihaf.json" to arabic,
            "ind-indonesianislam.json" to indonesian,
            "eng-abdelhaleem.json" to englishDefault,
            "eng-abdullahyusufal.json" to yusufAli
        ).forEach { (fileName, body) ->
            val key = cache.key("NUS-10", "edition", fileName)
            assertTrue(cache.putRaw(key, "NUS-10", "quran-api-jsdelivr", body, CacheTtlClass.STATIC))
        }
        val fallback = QuranFallbackApi(cache)
        val edition = QuranTranslationEdition(
            id = "eng_abdullahyusufal",
            fileName = "eng-abdullahyusufal.json",
            author = "Abdullah Yusuf Ali",
            language = "en"
        )
        val detail = fallback.surahWithEdition(1, edition)
        assertEquals(2, detail.verses.size)
        assertEquals("بِسْمِ اللَّهِ", detail.verses[0].arabic)
        assertEquals("Dengan menyebut nama Allah.", detail.verses[0].translationId)
        assertEquals(
            "In the name of Allah, Most Gracious, Most Merciful.",
            detail.verses[0].translationEn
        )
        assertEquals("", detail.verses[0].latin)
    }
}
