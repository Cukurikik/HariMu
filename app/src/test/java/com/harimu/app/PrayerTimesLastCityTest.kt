package com.harimu.app

import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.harimu.app.core.data.SettingsRepository
import com.harimu.app.core.prayer.PrayerCity
import com.harimu.app.core.prayer.PrayerSchedule
import com.harimu.app.core.prayer.PrayerTimesApi
import com.harimu.app.core.prayer.PrayerTimesRepository
import com.harimu.app.feature.prayer.PrayerTimesViewModel
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

/**
 * Test regresi A5-B13: kota sholat terakhir diingat dan dimuat otomatis
 * saat layar dibuka (pola yang sama dengan B-08 cuaca). API dipalsukan;
 * viewModelScope berjalan di looper utama Robolectric yang di-idle oleh
 * [waitUntil] (pola TriviaViewModelTest).
 *
 * Settings dipakai lewat fake in-memory (A9-B02), BUKAN DataStore asli:
 * edit DataStore asli dari runBlocking di main thread Robolectric hang
 * bila balapan dengan init DataStore oleh appScope di HariMuApp.onCreate
 * (jstack: main thread parkir di runBlocking.joinBlocking, worker IO
 * idle, sandbox tanpa file preferences_pb dan tanpa workdb — DataStore
 * tidak pernah menghasilkan nilai pertama). Yang diuji di sini adalah
 * logika ViewModel (prefill, simpan saat search berhasil,
 * loadLastCityIfAny); mekanisme persistensi kuncinya sendiri identik
 * dengan setLastCity yang sudah terbukti di Phase7QuickWinsTest.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class PrayerTimesLastCityTest {

    /** Fake SettingsRepository in-memory: hanya dua fungsi A5-B13 yang dipakai ViewModel. */
    private class FakeSettingsRepository(initialCity: String = "") :
        SettingsRepository(ApplicationProvider.getApplicationContext()) {
        var savedCity: String = initialCity
        override suspend fun prayerLastCity(): String = savedCity
        override suspend fun setPrayerLastCity(city: String) {
            savedCity = city.trim()
        }
    }

    private fun fakeSchedule() = PrayerSchedule(
        cityId = "1505",
        city = "KOTA YOGYAKARTA",
        region = "DI YOGYAKARTA",
        dateLabel = "Rabu, 25/11/2026",
        isoDate = "2026-11-25",
        imsak = "04:00",
        subuh = "04:10",
        terbit = "05:25",
        dhuha = "05:55",
        dzuhur = "11:35",
        ashar = "15:00",
        maghrib = "17:50",
        isya = "19:05"
    )

    private class FakePrayerTimesApi(private val schedule: PrayerSchedule) : PrayerTimesApi {
        override suspend fun findCities(keyword: String): List<PrayerCity> =
            listOf(PrayerCity("1505", "KOTA YOGYAKARTA"))

        override suspend fun schedule(cityId: String, date: LocalDate): PrayerSchedule = schedule
    }

    private fun viewModel(settings: SettingsRepository) = PrayerTimesViewModel(
        PrayerTimesRepository(FakePrayerTimesApi(fakeSchedule())),
        settings = settings
    )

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

    @Test
    fun initPrefillsLastCityIntoQuery() {
        val settings = FakeSettingsRepository("Bandung")
        val vm = viewModel(settings)
        waitUntil { vm.state.value.cityQuery == "Bandung" }
    }

    @Test
    fun loadLastCityIfAnyLoadsScheduleForSavedCity() {
        val settings = FakeSettingsRepository("Yogyakarta")
        val vm = viewModel(settings)
        vm.loadLastCityIfAny(false)
        waitUntil { vm.state.value.schedule != null }
        assertEquals("KOTA YOGYAKARTA", vm.state.value.schedule?.city)
        assertEquals("Yogyakarta", vm.state.value.cityQuery)
    }

    @Test
    fun successfulSearchSavesLastCity() {
        val settings = FakeSettingsRepository("")
        val vm = viewModel(settings)
        waitUntil { vm.state.value.cityQuery == "Jakarta" }
        vm.onCityQueryChange("Yogyakarta")
        vm.search(false)
        waitUntil { vm.state.value.schedule != null }
        waitUntil { settings.savedCity == "Yogyakarta" }
        assertEquals("Yogyakarta", settings.savedCity)
    }

    @Test
    fun loadLastCityIfAnyDoesNothingWithoutSavedCity() {
        val settings = FakeSettingsRepository("")
        val vm = viewModel(settings)
        vm.loadLastCityIfAny(false)
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        Thread.sleep(200)
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertNull(vm.state.value.schedule)
        assertEquals("Jakarta", vm.state.value.cityQuery)
    }
}
