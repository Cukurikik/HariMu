package com.harimu.app

import com.harimu.app.core.prayer.PrayerSchedule
import com.harimu.app.core.prayer.PrayerSlot
import com.harimu.app.core.widget.FavoriteShortcut
import com.harimu.app.core.widget.JobSummary
import com.harimu.app.core.widget.WidgetDeepLink
import com.harimu.app.core.widget.WidgetDestination
import com.harimu.app.core.widget.buildJobsWidgetState
import com.harimu.app.core.widget.buildPrayerWidgetState
import com.harimu.app.core.widget.countdownText
import com.harimu.app.core.widget.formatUpdatedAt
import com.harimu.app.core.widget.jobStatusLabel
import com.harimu.app.core.widget.minutesUntilPrayer
import com.harimu.app.core.widget.prayerSlotLabel
import com.harimu.app.core.widget.prayerTimeText
import com.harimu.app.core.widget.toJobsWidgetState
import com.harimu.app.core.widget.toMap
import com.harimu.app.core.widget.toPrayerWidgetState
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.JUnit4

/**
 * Test lapisan murni widget (G2-C): `WidgetState.kt` + `WidgetDeepLink.kt`.
 * JUnit4 murni seperti `NextPrayerTest` — tanpa Robolectric, tanpa Glance.
 */
@RunWith(JUnit4::class)
class WidgetStateTest {

    private fun schedule(
        imsak: String = "04:30",
        subuh: String = "04:40",
        terbit: String = "05:55",
        dhuha: String = "06:20",
        dzuhur: String = "12:04",
        ashar: String = "15:20",
        maghrib: String = "18:05",
        isya: String = "19:15"
    ) = PrayerSchedule(
        cityId = "1",
        city = "Jakarta",
        region = "DKI Jakarta",
        dateLabel = "5 Desember 2026",
        isoDate = "2026-12-05",
        imsak = imsak,
        subuh = subuh,
        terbit = terbit,
        dhuha = dhuha,
        dzuhur = dzuhur,
        ashar = ashar,
        maghrib = maghrib,
        isya = isya
    )

    private val tenAm = LocalDateTime.of(2026, 12, 5, 10, 0)

    @Test
    fun prayerBuilder_picksNextDzuhur_atTenAm() {
        val state = buildPrayerWidgetState(schedule(), "Jakarta", false, tenAm)
        assertEquals(PrayerSlot.DZUHUR, state?.slot)
        assertEquals(false, state?.isTomorrow)
        assertEquals("12:04", state?.let { prayerTimeText(it) })
        val nowEpoch = tenAm.atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
        assertEquals(124L, state?.let { minutesUntilPrayer(it, nowEpoch) })
    }

    @Test
    fun prayerBuilder_allPast_returnsTomorrowImsak() {
        val late = LocalDateTime.of(2026, 12, 5, 23, 30)
        val state = buildPrayerWidgetState(schedule(), "Jakarta", false, late)
        assertEquals(PrayerSlot.IMSAK, state?.slot)
        assertEquals(true, state?.isTomorrow)
    }

    @Test
    fun prayerBuilder_unparseableSlot_skippedToNextValid() {
        val broken = schedule(dzuhur = "bukan-jam")
        val state = buildPrayerWidgetState(broken, "Jakarta", false, tenAm)
        // Dzuhur rusak tapi slot lain masih bisa dibaca — builder memakai nextPrayer
        // kanonis, jadi hasilnya slot berikutnya yang valid (bukan null).
        assertEquals(PrayerSlot.ASHAR, state?.slot)
    }

    @Test
    fun prayerBuilder_allSlotsUnparseable_returnsNull() {
        val broken = schedule(
            imsak = "x",
            subuh = "x",
            terbit = "x",
            dhuha = "x",
            dzuhur = "x",
            ashar = "x",
            maghrib = "x",
            isya = "x"
        )
        assertNull(buildPrayerWidgetState(broken, "Jakarta", false, tenAm))
    }

    @Test
    fun prayerSlotLabel_allEight_idAndEn() {
        val expectedId = listOf("Imsak", "Subuh", "Terbit", "Dhuha", "Dzuhur", "Ashar", "Maghrib", "Isya")
        val expectedEn = listOf("Imsak", "Fajr", "Sunrise", "Duha", "Dhuhr", "Asr", "Maghrib", "Isha")
        val slots = PrayerSlot.entries
        assertEquals(expectedId, slots.map { prayerSlotLabel(it, false) })
        assertEquals(expectedEn, slots.map { prayerSlotLabel(it, true) })
    }

    @Test
    fun countdownText_idAndEn() {
        val state = buildPrayerWidgetState(schedule(), "Jakarta", false, tenAm)!!
        val now = tenAm.atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
        assertEquals("2 j 4 mnt", countdownText(state, now))
        val stateEn = buildPrayerWidgetState(schedule(), "Jakarta", true, tenAm)!!
        assertEquals("2 h 4 min", countdownText(stateEn, now))
    }

    @Test
    fun jobsBuilder_prefersRunningOverQueued() {
        val active = listOf(
            JobSummary("Tool Antre", "QUEUED", 0),
            JobSummary("Tool Jalan", "RUNNING", 45)
        )
        val state = buildJobsWidgetState(active, null, emptyList(), false)
        assertEquals(2, state.activeCount)
        assertEquals("Tool Jalan", state.activeTitle)
        assertEquals(45, state.activeProgress)
        assertEquals("RUNNING", state.activeStatus)
    }

    @Test
    fun jobsBuilder_noRunning_usesOldestActive() {
        val active = listOf(
            JobSummary("Pertama", "QUEUED", 0),
            JobSummary("Kedua", "PREPARING", 10)
        )
        val state = buildJobsWidgetState(active, null, emptyList(), false)
        assertEquals("Pertama", state.activeTitle)
        assertEquals("QUEUED", state.activeStatus)
    }

    @Test
    fun jobsBuilder_progressCoercedToZeroToHundred() {
        val over = buildJobsWidgetState(listOf(JobSummary("A", "RUNNING", 150)), null, emptyList(), false)
        assertEquals(100, over.activeProgress)
        val under = buildJobsWidgetState(listOf(JobSummary("A", "RUNNING", -5)), null, emptyList(), false)
        assertEquals(0, under.activeProgress)
    }

    @Test
    fun jobsBuilder_emptyActive_keepsLastFinished() {
        val last = JobSummary("Selesai Kemarin", "SUCCEEDED", 100)
        val state = buildJobsWidgetState(emptyList(), last, emptyList(), false)
        assertEquals(0, state.activeCount)
        assertNull(state.activeTitle)
        assertEquals("Selesai Kemarin", state.lastFinishedTitle)
        assertEquals("SUCCEEDED", state.lastFinishedStatus)
    }

    @Test
    fun jobsBuilder_favoritesCappedAtFour() {
        val favs = (1..6).map { FavoriteShortcut("tool-$it", "Tool $it") }
        val state = buildJobsWidgetState(emptyList(), null, favs, false)
        assertEquals(4, state.favorites.size)
        assertEquals("tool-4", state.favorites.last().toolId)
    }

    @Test
    fun prayerEncodeDecode_roundTrip() {
        val state = buildPrayerWidgetState(schedule(), "Jakarta", true, tenAm)!!
        val restored = state.toMap().toPrayerWidgetState(true)
        assertEquals(state, restored)
    }

    @Test
    fun jobsEncodeDecode_roundTrip_sanitizesNewlineInTitle() {
        val favs = listOf(FavoriteShortcut("tool-1", "Judul\nDengan\u001FBaris"))
        val state = buildJobsWidgetState(
            listOf(JobSummary("Tool Jalan", "RUNNING", 30)),
            JobSummary("Lama", "FAILED", 0),
            favs,
            false
        )
        val restored = state.toMap().toJobsWidgetState(false)
        assertEquals(state.activeTitle, restored.activeTitle)
        assertEquals("Judul Dengan Baris", restored.favorites.first().title)
        assertEquals("tool-1", restored.favorites.first().toolId)
    }

    @Test
    fun prayerDecode_missingOrGarbageKeys_returnsNull() {
        assertNull(emptyMap<String, String>().toPrayerWidgetState(false))
        assertNull(mapOf("prayer_slot" to "BUKAN_SLOT", "prayer_epoch" to "123").toPrayerWidgetState(false))
        assertNull(mapOf("prayer_slot" to "DZUHUR", "prayer_epoch" to "bukan-angka").toPrayerWidgetState(false))
    }

    @Test
    fun jobsDecode_missingKeys_defaultsToEmpty() {
        val state = emptyMap<String, String>().toJobsWidgetState(false)
        assertEquals(0, state.activeCount)
        assertNull(state.activeTitle)
        assertEquals(0, state.activeProgress)
        assertTrue(state.favorites.isEmpty())
    }

    @Test
    fun widgetDeepLink_parse() {
        assertEquals(WidgetDestination.Prayer, WidgetDeepLink.parse("prayer"))
        assertEquals(WidgetDestination.Jobs, WidgetDeepLink.parse("jobs"))
        assertEquals(WidgetDestination.Tool("core-25"), WidgetDeepLink.parse("tool:core-25"))
        assertNull(WidgetDeepLink.parse(null))
        assertNull(WidgetDeepLink.parse(""))
        assertNull(WidgetDeepLink.parse("tool:"))
        assertNull(WidgetDeepLink.parse("bogus"))
        assertEquals("tool:core-25", WidgetDeepLink.toolDestination("core-25"))
    }

    @Test
    fun jobStatusLabel_allSeven_idAndEn() {
        val statuses = listOf("RUNNING", "QUEUED", "PREPARING", "SUCCEEDED", "FAILED", "CANCELLED", "INTERRUPTED")
        val expectedId = listOf("Berjalan", "Antre", "Menyiapkan", "Selesai", "Gagal", "Dibatalkan", "Terhenti")
        val expectedEn = listOf("Running", "Queued", "Preparing", "Done", "Failed", "Cancelled", "Interrupted")
        assertEquals(expectedId, statuses.map { jobStatusLabel(it, false) })
        assertEquals(expectedEn, statuses.map { jobStatusLabel(it, true) })
        assertEquals("UNKNOWN_X", jobStatusLabel("UNKNOWN_X", false))
    }

    @Test
    fun formatUpdatedAt_shape() {
        val text = formatUpdatedAt(1_765_400_000_000L)
        assertTrue(text.matches(Regex("\\d{2}:\\d{2}")))
    }
}
