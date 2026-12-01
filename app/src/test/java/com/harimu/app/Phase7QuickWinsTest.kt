package com.harimu.app

import android.content.Context
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.harimu.app.core.area.AreaEntry
import com.harimu.app.core.area.AreaLookupApi
import com.harimu.app.core.area.AreaLookupRepository
import com.harimu.app.core.data.SettingsRepository
import com.harimu.app.core.nusantara.School
import com.harimu.app.core.nusantara.SchoolStatus
import com.harimu.app.core.nusantara.statusKind
import com.harimu.app.core.nusantara.statusLabel
import com.harimu.app.core.prayer.PrayerSchedule
import com.harimu.app.feature.area.AreaLookupUiState
import com.harimu.app.feature.area.AreaLookupViewModel
import com.harimu.app.feature.nusantara.FavoriteCity
import com.harimu.app.feature.nusantara.decodeFavoriteCity
import com.harimu.app.feature.nusantara.encodeFavoriteCity
import com.harimu.app.feature.prayer.formatCountdownMinutes
import com.harimu.app.feature.prayer.nextPrayerCountdown
import java.time.LocalTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * Test fungsi murni quick wins Gelombang 0 (batch 7A): hitung mundur sholat
 * (B-04), pemetaan status sekolah (R-06), paging + debounce area (C-03),
 * dan kota favorit/last cuaca (B-08).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class Phase7QuickWinsTest {

    // ---- B-04: hitung mundur sholat ----

    private fun schedule() = PrayerSchedule(
        cityId = "1",
        city = "Jakarta",
        region = "DKI Jakarta",
        dateLabel = "1 Jan 2026",
        isoDate = "2026-01-01",
        imsak = "04:30",
        subuh = "04:40",
        terbit = "05:55",
        dhuha = "06:20",
        dzuhur = "11:42",
        ashar = "15:00",
        maghrib = "17:56",
        isya = "19:08"
    )

    @Test
    fun nextPrayerCountdownFindsUpcomingSlot() {
        val countdown = nextPrayerCountdown(schedule(), LocalTime.of(10, 0))!!
        assertEquals(4, countdown.index)
        assertEquals(102L, countdown.minutesUntil)
        assertFalse(countdown.isTomorrow)
    }

    @Test
    fun nextPrayerCountdownWrapsToTomorrowsFirstSlot() {
        val countdown = nextPrayerCountdown(schedule(), LocalTime.of(21, 0))!!
        assertEquals(0, countdown.index)
        assertTrue(countdown.isTomorrow)
        assertEquals(450L, countdown.minutesUntil)
    }

    @Test
    fun nextPrayerCountdownAtExactSlotIsZeroMinutes() {
        val countdown = nextPrayerCountdown(schedule(), LocalTime.of(17, 56))!!
        assertEquals(6, countdown.index)
        assertEquals(0L, countdown.minutesUntil)
        assertFalse(countdown.isTomorrow)
    }

    @Test
    fun nextPrayerCountdownReturnsNullWhenUnparseable() {
        val broken = schedule().copy(
            imsak = "?",
            subuh = "?",
            terbit = "?",
            dhuha = "?",
            dzuhur = "?",
            ashar = "?",
            maghrib = "?",
            isya = "?"
        )
        assertNull(nextPrayerCountdown(broken, LocalTime.of(12, 0)))
    }

    @Test
    fun formatCountdownMinutesFormatsHoursAndMinutes() {
        assertEquals("2 j 14 mnt", formatCountdownMinutes(134, false))
        assertEquals("2 h 14 min", formatCountdownMinutes(134, true))
        assertEquals("45 mnt", formatCountdownMinutes(45, false))
        assertEquals("1 j", formatCountdownMinutes(60, false))
        assertEquals("0 mnt", formatCountdownMinutes(0, false))
    }

    // ---- R-06: pemetaan status sekolah ----

    private fun school(status: String) = School(
        npsn = "123", name = "SDN 1", form = "SD", status = status,
        address = "", province = "", regency = "", district = "",
        latitude = "", longitude = ""
    )

    @Test
    fun schoolStatusMappingIsExplicit() {
        assertEquals(SchoolStatus.PRIVATE, school("S").statusKind())
        assertEquals("Swasta", school("S").statusLabel(false))
        assertEquals("Private", school("S").statusLabel(true))
        assertEquals(SchoolStatus.PUBLIC, school("N").statusKind())
        assertEquals("Negeri", school("N").statusLabel(false))
        assertEquals("Public", school("N").statusLabel(true))
        // A5-B19: kode tak dikenal bukan "Negeri" — melainkan "Tidak diketahui".
        assertEquals(SchoolStatus.UNKNOWN, school("").statusKind())
        assertEquals("Tidak diketahui", school("").statusLabel(false))
        assertEquals("Unknown", school("").statusLabel(true))
        assertEquals(SchoolStatus.UNKNOWN, school("X").statusKind())
        assertEquals("Tidak diketahui", school("X").statusLabel(false))
    }

    // ---- C-03: paging area 50/halaman + debounce ----

    private fun areaEntries(count: Int) = (1..count).map {
        AreaEntry("ID", "Prov", "Kab", "Kec", "Desa $it", "12345")
    }

    @Test
    fun areaPagingShowsFiftyAtATime() {
        val state = AreaLookupUiState(entries = areaEntries(120))
        assertEquals(50, state.visibleEntries.size)
        assertTrue(state.hasMoreResults)
        val page2 = state.copy(visibleCount = 100)
        assertEquals(100, page2.visibleEntries.size)
        assertTrue(page2.hasMoreResults)
        val all = state.copy(visibleCount = 120)
        assertEquals(120, all.visibleEntries.size)
        assertFalse(all.hasMoreResults)
    }

    @Test
    fun areaDebounceConstantIs400ms() {
        assertEquals(400L, AreaLookupViewModel.DEBOUNCE_MS)
    }

    @Test
    fun areaViewModelLoadsMoreFiftyAtATime() = runBlocking {
        val vm = AreaLookupViewModel(AreaLookupRepository(FakeAreaApi120()))
        vm.selectPresetAndSearch("desa", false)
        withTimeout(10_000) {
            while (vm.state.value.entries.isEmpty()) {
                shadowOf(Looper.getMainLooper()).idle()
                delay(50)
            }
        }
        assertEquals(50, vm.state.value.visibleEntries.size)
        assertTrue(vm.state.value.hasMoreResults)
        vm.loadMore()
        assertEquals(100, vm.state.value.visibleEntries.size)
        vm.loadMore()
        assertEquals(120, vm.state.value.visibleEntries.size)
        assertFalse(vm.state.value.hasMoreResults)
    }

    private class FakeAreaApi120 : AreaLookupApi {
        override suspend fun search(keyword: String): List<AreaEntry> =
            (1..120).map { AreaEntry("ID", "Prov", "Kab", "Kec", "Desa $it", "12345") }
    }

    // ---- B-08: kota favorit / kota terakhir ----

    @Test
    fun favoriteCityRoundTripsThroughEncoding() {
        val encoded = encodeFavoriteCity("31.71.01.1001", "Gambir")
        assertEquals("31.71.01.1001|Gambir", encoded)
        assertEquals(FavoriteCity("31.71.01.1001", "Gambir"), decodeFavoriteCity(encoded))
        assertEquals(FavoriteCity("abc", "abc"), decodeFavoriteCity("abc"))
        assertNull(decodeFavoriteCity(""))
        assertNull(decodeFavoriteCity("   "))
    }

    @Test
    fun settingsRepositoryPersistsFavoriteAndLastCity() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Context>()
        val repo = SettingsRepository(app)
        try {
            assertTrue(repo.favoriteCities().isEmpty())
            assertEquals("", repo.lastCity())
            repo.setFavoriteCities(listOf("31.71.01.1001|Gambir", "32.73.01.1001|Bandung"))
            repo.setLastCity("31.71.01.1001|Gambir")
            assertEquals(
                listOf("31.71.01.1001|Gambir", "32.73.01.1001|Bandung"),
                repo.favoriteCities()
            )
            assertEquals("31.71.01.1001|Gambir", repo.lastCity())
            assertEquals(
                listOf("31.71.01.1001|Gambir", "32.73.01.1001|Bandung"),
                repo.current().favoriteCities
            )
            assertEquals("31.71.01.1001|Gambir", repo.current().lastCity)
        } finally {
            repo.setFavoriteCities(emptyList())
            repo.setLastCity("")
        }
    }

    @After
    fun tearDown() = runBlocking {
        // Pastikan tidak ada sisa state DataStore untuk test lain.
        val app = ApplicationProvider.getApplicationContext<Context>()
        val repo = SettingsRepository(app)
        repo.setFavoriteCities(emptyList())
        repo.setLastCity("")
    }
}
