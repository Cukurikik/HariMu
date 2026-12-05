package com.harimu.app

import com.harimu.app.core.data.ApiCacheDao
import com.harimu.app.core.data.ApiCacheEntity
import com.harimu.app.core.network.ApiCache
import com.harimu.app.core.network.CacheTtlClass
import com.harimu.app.core.nusantara.HttpQuranApi
import com.harimu.app.core.nusantara.QuranEditionsJson
import com.harimu.app.core.nusantara.QuranFallbackApi
import com.harimu.app.core.nusantara.QuranRepository
import com.harimu.app.core.nusantara.QuranTranslationEdition
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Uji G2-D (B-03 + C-06) di level parser + repository: indeks edisi
 * Quran-api (492 edisi) dikurasi menjadi 14 edisi (6 Indonesia + 8
 * Inggris); daftar surah kanonik disajikan dari cache STATIC tanpa
 * jaringan; edisi terjemahan gagal dengan jujur bila katalog tidak ada.
 * Semua jaringan dimatikan (base URL `offline.invalid` + cache yang
 * di-seed) — pola RepositoryCacheTest.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class QuranEditionsTest {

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

    private fun cache() = ApiCache(FakeApiCacheDao(), nowMillis = { 1_000_000L })

    /** Indeks edisi sintetis: satu entri per id kurasi + entri pengecoh. */
    private fun indexJson(extraEntries: String = ""): String {
        val curated = QuranFallbackApi.CURATED_EDITION_IDS.joinToString(",") { id ->
            val language = if (id.startsWith("ind_")) "Indonesian" else "English"
            val name = id.replace('_', '-')
            """"$id":{"name":"$name","author":"Author $id","language":"$language"}"""
        }
        return "{$curated$extraEntries}"
    }

    private fun editionFile(vararg verses: Pair<Int, String>): String {
        val items = verses.joinToString(",") { (number, text) ->
            """{"chapter":1,"verse":$number,"text":"$text"}"""
        }
        return """{"quran":[$items]}"""
    }

    @Test
    fun parseReturnsExactlyFourteenCuratedEditionsInOrder() {
        val french = ""","fra_muhammadhamidullah":{"name":"fra-muhammadhamidullah",""" +
            """"author":"M. Hamidullah","language":"French"}"""
        val notCurated = ""","eng_notauthor":{"name":"eng-notauthor","author":"Nobody","language":"English"}"""
        val extra = french + notCurated
        val editions = QuranEditionsJson.parse(indexJson(extra))
        assertEquals(QuranFallbackApi.CURATED_EDITION_IDS, editions.map { it.id })
        assertEquals("ind-indonesianislam.json", editions[0].fileName)
        assertEquals("Author ind_indonesianislam", editions[0].author)
        assertEquals("id", editions[0].language)
        assertEquals("eng-abdelhaleem.json", editions[6].fileName)
        assertEquals("en", editions[6].language)
        assertEquals("eng-maududi.json", editions[13].fileName)
    }

    @Test
    fun parseSkipsUnknownLanguageMissingNameAndBlankName() {
        val body = """{
            "ind_indonesianislam":{"name":"ind-indonesianislam","author":"Kemenag","language":"French"},
            "eng_abdelhaleem":{"name":"","author":"Abdel Haleem","language":"English"},
            "eng_maududi":{"name":"eng-maududi","author":"Maududi","language":"English"}
        }"""
        val editions = QuranEditionsJson.parse(body)
        assertEquals(listOf("eng_maududi"), editions.map { it.id })
        assertEquals(emptyList<QuranTranslationEdition>(), QuranEditionsJson.parse("{}"))
    }

    @Test
    fun translationEditionsServedFromSeededIndexCache() = runBlocking {
        val cache = cache()
        val key = cache.key("NUS-10", "editions-index")
        assertTrue(cache.putRaw(key, "NUS-10", "quran-api-jsdelivr", indexJson(), CacheTtlClass.STATIC))
        val repository = QuranRepository(
            api = HttpQuranApi(cache, "https://offline.invalid"),
            fallbackApi = QuranFallbackApi(cache)
        )
        val result = repository.translationEditions()
        assertTrue(result.isSuccess)
        val editions = result.getOrThrow()
        assertEquals(14, editions.size)
        assertEquals(QuranFallbackApi.CURATED_EDITION_IDS, editions.map { it.id })
    }

    @Test
    fun translationEditionsFailsHonestlyWithoutFallbackApi() = runBlocking {
        val repository = QuranRepository(api = HttpQuranApi(cache(), "https://offline.invalid"))
        val result = repository.translationEditions()
        assertTrue(result.isFailure)
    }

    @Test
    fun surahsServedFromStaticCacheWithoutNetwork() = runBlocking {
        val cache = cache()
        val listJson = """
            {"data":[
              {"number":1,"numberOfVerses":7,
               "name":{"transliteration":"Al-Fatihah","translation":{"id":"Pembukaan","en":"The Opening"}},
               "revelation":{"id":"Makkiyyah"}},
              {"number":114,"numberOfVerses":6,
               "name":{"transliteration":"An-Nas","translation":{"id":"Manusia","en":"Mankind"}},
               "revelation":{"id":"Makkiyyah"}}
            ]}
        """.trimIndent()
        val key = cache.key("NUS-10", "surah-list")
        assertTrue(cache.putRaw(key, "NUS-10", "quran-api-id", listJson, CacheTtlClass.STATIC))
        val repository = QuranRepository(api = HttpQuranApi(cache, "https://offline.invalid"))
        val result = repository.surahs()
        assertTrue(result.isSuccess)
        val surahs = result.getOrThrow()
        assertEquals(2, surahs.size)
        assertEquals("Al-Fatihah", surahs[0].name)
        assertEquals("An-Nas", surahs[1].name)
    }

    @Test
    fun surahWithEditionViaRepositorySetsSourceProvider() = runBlocking {
        val cache = cache()
        val arabic = editionFile(1 to "بِسْمِ اللَّهِ")
        val indonesian = editionFile(1 to "Dengan menyebut nama Allah.")
        val englishDefault = editionFile(1 to "In the name of Allah.")
        val yusufAli = editionFile(1 to "In the name of Allah, Most Gracious, Most Merciful.")
        listOf(
            "ara-quranuthmanihaf.json" to arabic,
            "ind-indonesianislam.json" to indonesian,
            "eng-abdelhaleem.json" to englishDefault,
            "eng-abdullahyusufal.json" to yusufAli
        ).forEach { (fileName, body) ->
            val key = cache.key("NUS-10", "edition", fileName)
            assertTrue(cache.putRaw(key, "NUS-10", "quran-api-jsdelivr", body, CacheTtlClass.STATIC))
        }
        val repository = QuranRepository(
            api = HttpQuranApi(cache, "https://offline.invalid"),
            fallbackApi = QuranFallbackApi(cache)
        )
        val edition = QuranTranslationEdition(
            id = "eng_abdullahyusufal",
            fileName = "eng-abdullahyusufal.json",
            author = "Abdullah Yusuf Ali",
            language = "en"
        )
        val result = repository.surahWithEdition(1, edition)
        assertTrue(result.isSuccess)
        val detail = result.getOrThrow()
        assertEquals("In the name of Allah, Most Gracious, Most Merciful.", detail.verses[0].translationEn)
        assertEquals("Dengan menyebut nama Allah.", detail.verses[0].translationId)
        assertEquals("", detail.verses[0].latin)
        assertEquals("quran-api-jsdelivr", repository.lastSourceProviderId)
    }
}
