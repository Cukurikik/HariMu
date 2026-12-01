package com.harimu.app

import androidx.test.core.app.ApplicationProvider
import com.harimu.app.core.data.SettingsRepository
import com.harimu.app.core.nusantara.HttpQuranCloudApi
import com.harimu.app.core.nusantara.QuranApi
import com.harimu.app.core.nusantara.QuranCloudApi
import com.harimu.app.core.nusantara.QuranFirebaseApi
import com.harimu.app.core.nusantara.QuranRepository
import com.harimu.app.core.nusantara.QuranSurah
import com.harimu.app.core.nusantara.QuranSurahDetail
import com.harimu.app.core.nusantara.QuranVerse
import java.io.IOException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Test rantai fallback lapis kedua NUS-10 (E-06/E-07, C-06): kanonik gagal →
 * Quran Cloud → firebaseio (daftar saja). Tanpa jaringan.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class QuranFallbackChainTest {

    private fun surah(number: Int) = QuranSurah(
        number = number,
        name = "Al-Fatihah",
        translationId = "Pembukaan",
        translationEn = "The Opening",
        verseCount = 7,
        revelationId = "Makkiyyah"
    )

    private fun detail(number: Int) = QuranSurahDetail(
        surah = surah(number),
        verses = listOf(
            QuranVerse(1, "بِسْمِ ٱللَّهِ", "", "Dengan menyebut nama Allah.", "In the name of Allah.", "")
        )
    )

    @Test
    fun cloudServesListWhenCanonicalFails() = runBlocking {
        val repo = QuranRepository(
            api = FakeQuranApi(failure = IOException("quran-api-id down")),
            cloudApi = FakeCloudApi(listResult = listOf(surah(1))),
            firebaseApi = FakeFirebaseApi(listOf(surah(1)))
        )
        val result = repo.surahs()
        assertTrue(result.isSuccess)
        assertEquals(1, result.getOrThrow().size)
        assertEquals(HttpQuranCloudApi.PROVIDER_ID, repo.lastSourceProviderId)
    }

    @Test
    fun firebaseServesListWhenCloudFails() = runBlocking {
        val repo = QuranRepository(
            api = FakeQuranApi(failure = IOException("quran-api-id down")),
            cloudApi = FakeCloudApi(failure = IOException("quran cloud down")),
            firebaseApi = FakeFirebaseApi(listOf(surah(1), surah(2)))
        )
        val result = repo.surahs()
        assertTrue(result.isSuccess)
        assertEquals(2, result.getOrThrow().size)
        assertEquals("quran-firebaseio", repo.lastSourceProviderId)
    }

    @Test
    fun cloudServesDetailWhenCanonicalFails() = runBlocking {
        val repo = QuranRepository(
            api = FakeQuranApi(failure = IOException("quran-api-id down")),
            cloudApi = FakeCloudApi(detailResult = detail(1)),
            firebaseApi = FakeFirebaseApi(listOf(surah(1)))
        )
        val result = repo.surah(1)
        assertTrue(result.isSuccess)
        assertEquals("Dengan menyebut nama Allah.", result.getOrThrow().verses[0].translationId)
        assertEquals(HttpQuranCloudApi.PROVIDER_ID, repo.lastSourceProviderId)
    }

    @Test
    fun detailFailsWhenCloudFailsBecauseFirebaseHasNoVerses() = runBlocking {
        val cloud = FakeCloudApi(failure = IOException("quran cloud down"))
        val repo = QuranRepository(
            api = FakeQuranApi(failure = IOException("quran-api-id down")),
            cloudApi = cloud,
            firebaseApi = FakeFirebaseApi(listOf(surah(1)))
        )
        val result = repo.surah(1)
        assertTrue(result.isFailure)
        assertEquals(1, cloud.detailCalls)
    }

    @Test
    fun overrideForcesCloudWithoutTryingCanonical() = runBlocking {
        val settings = SettingsRepository(ApplicationProvider.getApplicationContext())
        settings.setProviderOverride(QuranRepository.FUNCTION_ID, HttpQuranCloudApi.PROVIDER_ID)
        val api = FakeQuranApi(failure = IOException("must not be called"))
        val repo = QuranRepository(
            api = api,
            cloudApi = FakeCloudApi(listResult = listOf(surah(1))),
            firebaseApi = FakeFirebaseApi(listOf(surah(1))),
            settings = settings
        )
        val result = repo.surahs()
        assertTrue(result.isSuccess)
        assertEquals(0, api.calls)
        assertEquals(HttpQuranCloudApi.PROVIDER_ID, repo.lastSourceProviderId)
        settings.clearProviderOverride(QuranRepository.FUNCTION_ID)
    }

    private class FakeQuranApi(private val failure: Throwable? = null) : QuranApi {
        var calls = 0
        override suspend fun surahs(): List<QuranSurah> {
            calls++
            failure?.let { throw it }
            throw IOException("no data")
        }

        override suspend fun surah(number: Int): QuranSurahDetail {
            calls++
            failure?.let { throw it }
            throw IOException("no data")
        }
    }

    private class FakeCloudApi(
        private val listResult: List<QuranSurah>? = null,
        private val detailResult: QuranSurahDetail? = null,
        private val failure: Throwable? = null
    ) : QuranCloudApi {
        var detailCalls = 0
        override suspend fun surahs(): List<QuranSurah> {
            failure?.let { throw it }
            return listResult ?: throw IOException("no data")
        }

        override suspend fun surah(number: Int): QuranSurahDetail {
            detailCalls++
            failure?.let { throw it }
            return detailResult ?: throw IOException("no data")
        }
    }

    private class FakeFirebaseApi(private val list: List<QuranSurah>) : QuranFirebaseApi {
        override suspend fun surahs(): List<QuranSurah> = list
    }
}
