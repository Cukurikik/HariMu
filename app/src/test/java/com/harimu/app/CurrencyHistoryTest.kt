package com.harimu.app

import com.harimu.app.core.ai.FrankfurterHistoryJson
import com.harimu.app.core.ai.rateHistoryWindow
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Test parser + jendela tanggal time-series Frankfurter v2 (B-01).
 * Fixture adalah respons nyata `GET /v2/rates?from=2026-11-20&to=2026-11-30
 * &base=EUR&quotes=USD` (default blended) yang diprobe live 2026-12-01
 * (HTTP 200). Tanpa jaringan.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class CurrencyHistoryTest {

    private val liveFixture =
        """[{"date":"2026-11-20","base":"EUR","quote":"USD","rate":1.0987},""" +
            """{"date":"2026-11-21","base":"EUR","quote":"USD","rate":1.0986},""" +
            """{"date":"2026-11-22","base":"EUR","quote":"USD","rate":1.0985},""" +
            """{"date":"2026-11-23","base":"EUR","quote":"USD","rate":1.0979},""" +
            """{"date":"2026-11-24","base":"EUR","quote":"USD","rate":1.0949},""" +
            """{"date":"2026-11-25","base":"EUR","quote":"USD","rate":1.0952},""" +
            """{"date":"2026-11-26","base":"EUR","quote":"USD","rate":1.0968},""" +
            """{"date":"2026-11-27","base":"EUR","quote":"USD","rate":1.0968},""" +
            """{"date":"2026-11-28","base":"EUR","quote":"USD","rate":1.0967},""" +
            """{"date":"2026-11-29","base":"EUR","quote":"USD","rate":1.0965},""" +
            """{"date":"2026-11-30","base":"EUR","quote":"USD","rate":1.0938}]"""

    @Test
    fun frankfurterV2ParsesRealTimeSeries() {
        val points = FrankfurterHistoryJson.parse(liveFixture)
        assertEquals(11, points.size)
        assertEquals("2026-11-20", points.first().date)
        assertEquals(1.0987, points.first().rate, 0.0001)
        assertEquals("2026-11-30", points.last().date)
        assertEquals(1.0938, points.last().rate, 0.0001)
        val dates = points.map { it.date }
        assertEquals(dates.sorted(), dates)
    }

    @Test
    fun frankfurterV2RejectsEmptySeries() {
        assertThrows(IllegalStateException::class.java) {
            FrankfurterHistoryJson.parse("[]")
        }
    }

    @Test
    fun frankfurterV2SkipsRowsWithoutRate() {
        val body =
            """[{"date":"2026-11-20","base":"EUR","quote":"USD","rate":1.0987},""" +
                """{"date":"2026-11-21","base":"EUR","quote":"USD"},""" +
                """{"date":"2026-11-22","base":"EUR","quote":"USD","rate":1.0985}]"""
        val points = FrankfurterHistoryJson.parse(body)
        assertEquals(2, points.size)
        assertEquals("2026-11-20", points[0].date)
        assertEquals("2026-11-22", points[1].date)
    }

    @Test
    fun historyWindowCoversRequestedDays() {
        val today = LocalDate.of(2026, 12, 1)
        val seven = rateHistoryWindow(7, today)
        assertEquals("2026-11-24", seven.first)
        assertEquals("2026-12-01", seven.second)
        val thirty = rateHistoryWindow(30, today)
        assertEquals("2026-11-01", thirty.first)
        assertEquals("2026-12-01", thirty.second)
    }

    @Test
    fun historyWindowRejectsNonPositiveDays() {
        assertThrows(IllegalArgumentException::class.java) {
            rateHistoryWindow(0, LocalDate.of(2026, 12, 1))
        }
    }

    @Test
    fun historyPointsAreFiniteAndPositive() {
        val points = FrankfurterHistoryJson.parse(liveFixture)
        assertTrue(points.all { it.rate.isFinite() && it.rate > 0.0 })
    }
}
