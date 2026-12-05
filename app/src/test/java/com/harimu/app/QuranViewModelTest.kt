package com.harimu.app

import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.harimu.app.core.data.ApiCacheDao
import com.harimu.app.core.data.ApiCacheEntity
import com.harimu.app.core.data.SettingsRepository
import com.harimu.app.core.network.ApiCache
import com.harimu.app.core.network.CacheTtlClass
import com.harimu.app.core.nusantara.QuranApi
import com.harimu.app.core.nusantara.QuranFallbackApi
import com.harimu.app.core.nusantara.QuranRepository
import com.harimu.app.core.nusantara.QuranSurah
import com.harimu.app.core.nusantara.QuranSurahDetail
import com.harimu.app.core.nusantara.QuranTranslationEdition
import com.harimu.app.core.nusantara.QuranVerse
import com.harimu.app.feature.nusantara.QuranViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

/**
 * Test G2-D untuk QuranViewModel: pilihan edisi terjemahan dipulihkan
 * dari DataStore, dipertahankan saat ganti surah, dan hanya pilihan yang
 * berhasil dimuat yang disimpan. Pola PrayerTimesLastCityTest
 * (Robolectric + waitUntil + fake Settings in-memory, A9-B02).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class QuranViewModelTest {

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

    /** Fake SettingsRepository in-memory: hanya dua fungsi G2-D yang dipakai ViewModel. */
    private class FakeSettingsRepository(initialEditionId: String = "") :
        SettingsRepository(ApplicationProvider.getApplicationContext()) {
        var savedEditionId: String = initialEditionId
        override suspend fun quranLastEditionId(): String = savedEditionId
        override suspend fun setQuranLastEditionId(id: String) {
            savedEditionId = id.trim()
        }
    }

    private class FakeQuranApi : QuranApi {
        private val surah = QuranSurah(18, "Al-Kahf", "Goa", "The Cave", 110, "Makkiyyah")
        override suspend fun surahs() = listOf(surah)
        override suspend fun surah(number: Int) = QuranSurahDetail(
            surah = surah,
            verses = listOf(
                QuranVerse(
                    number = 1,
                    arabic = "الْحَمْدُ لِلَّهِ",
                    latin = "Alhamdu lillah",
                    translationId = "Segala puji bagi Allah",
                    translationEn = "Praise be to Allah",
                    audioUrl = "https://example.invalid/2141.mp3"
                )
            )
        )
    }

    private val yusufAli = QuranTranslationEdition(
        id = "eng_abdullahyusufal",
        fileName = "eng-abdullahyusufal.json",
        author = "Abdullah Yusuf Ali",
        language = "en"
    )

    private fun editionFile(chapter: Int, vararg verses: Pair<Int, String>): String {
        val items = verses.joinToString(",") { (number, text) ->
            """{"chapter":$chapter,"verse":$number,"text":"$text"}"""
        }
        return """{"quran":[$items]}"""
    }

    private fun indexJson(): String {
        val curated = QuranFallbackApi.CURATED_EDITION_IDS.joinToString(",") { id ->
            val language = if (id.startsWith("ind_")) "Indonesian" else "English"
            val name = id.replace('_', '-')
            """"$id":{"name":"$name","author":"Author $id","language":"$language"}"""
        }
        return "{$curated}"
    }

    /** Repository dengan katalog edisi + berkas edisi surah 18 yang di-seed ke cache. */
    private fun repositoryWithEditions(): QuranRepository {
        val dao = FakeApiCacheDao()
        val cache = ApiCache(dao, nowMillis = { 1_000_000L })
        val indexKey = cache.key("NUS-10", "editions-index")
        cache.putRawForTest(indexKey, indexJson())
        listOf(
            "ara-quranuthmanihaf.json" to editionFile(18, 1 to "الْحَمْدُ لِلَّهِ"),
            "ind-indonesianislam.json" to editionFile(18, 1 to "Segala puji bagi Allah."),
            "eng-abdelhaleem.json" to editionFile(18, 1 to "Praise be to Allah."),
            "eng-abdullahyusufal.json" to editionFile(
                18,
                1 to "Praise be to Allah, the Cherisher and Sustainer of the worlds."
            )
        ).forEach { (fileName, body) ->
            cache.putRawForTest(cache.key("NUS-10", "edition", fileName), body)
        }
        return QuranRepository(api = FakeQuranApi(), fallbackApi = QuranFallbackApi(cache))
    }

    private fun ApiCache.putRawForTest(key: String, body: String) {
        kotlinx.coroutines.runBlocking {
            assertTrue(putRaw(key, "NUS-10", "quran-api-jsdelivr", body, CacheTtlClass.STATIC))
        }
    }

    private fun viewModel(
        repository: QuranRepository = repositoryWithEditions(),
        settings: SettingsRepository = FakeSettingsRepository()
    ) = QuranViewModel(repository, settings)

    private fun waitUntil(timeoutMs: Long = 5000, condition: () -> Boolean) {
        val shadowLooper = Shadows.shadowOf(Looper.getMainLooper())
        val end = System.currentTimeMillis() + timeoutMs
        while (!condition()) {
            shadowLooper.idle()
            if (System.currentTimeMillis() > end) error("Timeout menunggu kondisi")
            Thread.sleep(20)
            shadowLooper.idle()
        }
    }

    private fun openSurah18(vm: QuranViewModel) {
        vm.load(false)
        waitUntil { vm.state.value.loaded }
        vm.openSurah(18, false)
        waitUntil { vm.state.value.detail != null }
    }

    @Test
    fun loadEditionsLoadsFourteenAndRestoresSavedEdition() {
        val settings = FakeSettingsRepository("eng_abdullahyusufal")
        val vm = viewModel(settings = settings)
        vm.loadEditions(false)
        waitUntil { vm.state.value.translationEditions.size == 14 }
        assertEquals("eng_abdullahyusufal", vm.state.value.selectedEdition?.id)
        assertEquals("Author eng_abdullahyusufal", vm.state.value.selectedEdition?.author)
    }

    @Test
    fun loadEditionsIgnoresUnknownSavedEdition() {
        val settings = FakeSettingsRepository("eng_tidakada")
        val vm = viewModel(settings = settings)
        vm.loadEditions(false)
        waitUntil { vm.state.value.translationEditions.size == 14 }
        assertNull(vm.state.value.selectedEdition)
    }

    @Test
    fun selectEditionPersistsIdAndReloadsDetailWithEdition() {
        val settings = FakeSettingsRepository()
        val vm = viewModel(settings = settings)
        openSurah18(vm)
        assertEquals("Praise be to Allah", vm.state.value.detail?.verses?.firstOrNull()?.translationEn)
        vm.loadEditions(false)
        waitUntil { vm.state.value.translationEditions.size == 14 }
        vm.selectEdition(yusufAli, false)
        waitUntil {
            vm.state.value.selectedEdition?.id == "eng_abdullahyusufal" &&
                vm.state.value.detail?.verses?.firstOrNull()?.translationEn ==
                "Praise be to Allah, the Cherisher and Sustainer of the worlds."
        }
        // Fix #1 G2-D: ekspektasi lama ("Dengan menyebut nama Allah.") adalah teks
        // Bismillah dari fixture surah 1 di QuranEditionsTest — salah salin.
        // Fixture test ini surah 18 ayat 1; edisi Inggris hanya mengganti slot
        // EN (QuranFallbackApi.surahWithEdition), slot ID tetap edisi bawaan
        // Indonesia yang di-seed ("Segala puji bagi Allah."). Nilai aktual di
        // log CI ("Segala puji bagi Allah.") membuktikan jalur produksi benar.
        assertEquals("Segala puji bagi Allah.", vm.state.value.detail?.verses?.firstOrNull()?.translationId)
        assertEquals("eng_abdullahyusufal", settings.savedEditionId)
    }

    @Test
    fun selectEditionNullReturnsToDefaultAndClearsSavedId() {
        val settings = FakeSettingsRepository("eng_abdullahyusufal")
        val vm = viewModel(settings = settings)
        openSurah18(vm)
        vm.loadEditions(false)
        waitUntil { vm.state.value.selectedEdition?.id == "eng_abdullahyusufal" }
        vm.selectEdition(null, false)
        waitUntil {
            vm.state.value.selectedEdition == null &&
                vm.state.value.detail?.verses?.firstOrNull()?.translationEn == "Praise be to Allah"
        }
        assertEquals("", settings.savedEditionId)
    }

    @Test
    fun openSurahKeepsSelectedEditionAcrossSurahs() {
        val settings = FakeSettingsRepository()
        val vm = viewModel(settings = settings)
        openSurah18(vm)
        vm.loadEditions(false)
        waitUntil { vm.state.value.translationEditions.size == 14 }
        vm.selectEdition(yusufAli, false)
        waitUntil {
            vm.state.value.detail?.verses?.firstOrNull()?.translationEn ==
                "Praise be to Allah, the Cherisher and Sustainer of the worlds."
        }
        vm.closeSurah()
        assertEquals("eng_abdullahyusufal", vm.state.value.selectedEdition?.id)
        vm.openSurah(18, false)
        waitUntil { vm.state.value.detail != null && !vm.state.value.isLoadingDetail }
        assertEquals(
            "Praise be to Allah, the Cherisher and Sustainer of the worlds.",
            vm.state.value.detail?.verses?.firstOrNull()?.translationEn
        )
        assertEquals("eng_abdullahyusufal", vm.state.value.selectedEdition?.id)
    }

    @Test
    fun loadEditionsFailureSetsError() {
        val vm = QuranViewModel(QuranRepository(api = FakeQuranApi()), FakeSettingsRepository())
        vm.loadEditions(false)
        waitUntil { vm.state.value.editionsError != null }
        assertTrue(vm.state.value.translationEditions.isEmpty())
        assertNull(vm.state.value.selectedEdition)
    }
}
