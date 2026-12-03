package com.harimu.app

import com.harimu.app.core.prayer.PrayerSchedule
import com.harimu.app.core.prayer.PrayerSlot
import com.harimu.app.core.prayer.countdownMinutes
import com.harimu.app.core.prayer.formatCountdownMinutes
import com.harimu.app.core.prayer.nextPrayer
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.JUnit4

/**
 * Test murni untuk API kanonis sholat-berikutnya (Fase 8, `core.prayer.NextPrayer`).
 * Logika yang sama sebelumnya tinggal di PrayerTimesViewModel dan sudah teruji di
 * NusantaraAndUtilitiesUiTest + Phase7QuickWinsTest; file ini mengunci perilaku
 * API baru yang dipakai kartu kota Peta Nusantara (delegasi VM tidak mengubah
 * perilaku — test lama tetap jalan).
 */
@RunWith(JUnit4::class)
class NextPrayerTest {

    private fun schedule(
        imsak: String = "04:30",
        subuh: String = "04:40",
        terbit: String = "05:55",
        dhuha: String = "06:20",
        dzuhur: String = "12:00",
        ashar: String = "15:15",
        maghrib: String = "18:00",
        isya: String = "19:10"
    ) = PrayerSchedule(
        cityId = "1",
        city = "Jakarta",
        region = "DKI Jakarta",
        dateLabel = "Rabu, 21/01/2026",
        isoDate = "2026-01-21",
        imsak = imsak,
        subuh = subuh,
        terbit = terbit,
        dhuha = dhuha,
        dzuhur = dzuhur,
        ashar = ashar,
        maghrib = maghrib,
        isya = isya
    )

    @Test
    fun nextPrayerIsDzuhurBeforeNoon() {
        val next = nextPrayer(schedule(), LocalTime.of(11, 0))
        assertEquals(4, next?.index)
        assertEquals(PrayerSlot.DZUHUR, next?.slot)
        assertEquals(LocalTime.of(12, 0), next?.time)
        assertEquals(60L, next?.minutesUntil)
        assertFalse(next!!.isTomorrow)
    }

    @Test
    fun nextPrayerAtExactSlotTimeCountsAsNow() {
        val next = nextPrayer(schedule(), LocalTime.of(12, 0))
        assertEquals(4, next?.index)
        assertEquals(0L, next?.minutesUntil)
    }

    @Test
    fun nextPrayerAfterIsyaIsImsakTomorrow() {
        val next = nextPrayer(schedule(), LocalTime.of(19, 30))
        assertEquals(0, next?.index)
        assertEquals(PrayerSlot.IMSAK, next?.slot)
        assertTrue(next!!.isTomorrow)
        // 19:30 -> 04:30 besok = 9 jam.
        assertEquals(540L, next.minutesUntil)
    }

    @Test
    fun nextPrayerNullWhenNothingParses() {
        val broken = schedule(
            imsak = "-",
            subuh = "-",
            terbit = "-",
            dhuha = "-",
            dzuhur = "-",
            ashar = "-",
            maghrib = "-",
            isya = "-"
        )
        assertNull(nextPrayer(broken, LocalTime.of(11, 0)))
        assertNull(countdownMinutes(broken, LocalTime.of(11, 0)))
    }

    @Test
    fun countdownMinutesMatchesNextPrayer() {
        assertEquals(60L, countdownMinutes(schedule(), LocalTime.of(11, 0)))
        assertEquals(5L, countdownMinutes(schedule(), LocalTime.of(11, 55)))
    }

    @Test
    fun formatCountdownMinutesIdAndEn() {
        assertEquals("2 j 14 mnt", formatCountdownMinutes(134, false))
        assertEquals("2 h 14 min", formatCountdownMinutes(134, true))
        assertEquals("1 j", formatCountdownMinutes(60, false))
        assertEquals("1 h", formatCountdownMinutes(60, true))
        assertEquals("5 mnt", formatCountdownMinutes(5, false))
        assertEquals("5 min", formatCountdownMinutes(5, true))
    }
}
