package com.harimu.app

import com.harimu.app.core.data.HistoryEntity
import com.harimu.app.core.data.JobEntity
import com.harimu.app.core.design.JobDisplayStatus
import com.harimu.app.core.design.jobs.JobCenterFilter
import com.harimu.app.core.design.jobs.computeJobStatusSummary
import com.harimu.app.core.design.jobs.estimateRemainingMillis
import com.harimu.app.core.design.jobs.filterJobsByDisplayStatus
import com.harimu.app.core.design.jobs.formatJobEta
import com.harimu.app.core.design.jobs.groupHistoryByDate
import com.harimu.app.core.design.jobs.toDisplayStatus
import com.harimu.app.core.design.jobs.toFilter
import com.harimu.app.core.design.jobs.toJobDisplayStatus
import com.harimu.app.core.jobs.ToolJobWorker
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Test logika murni Ruang Job (Fase 3 — UI/UX Redesign): pemetaan status,
 * ringkasan, filter, ETA, dan pengelompokan riwayat per tanggal. Tanpa
 * Robolectric — fungsi-fungsi ini murni (tanpa Android framework).
 */
class JobCenterLogicTest {

    private fun job(jobId: String, status: String, percent: Int = 0, startedAt: Long = 0L): JobEntity = JobEntity(
        jobId = jobId,
        workRequestId = "",
        toolId = "VID-01",
        toolTitle = "Trim Video",
        groupName = "VIDEO",
        isDummy = true,
        status = status,
        progressPercent = percent,
        startedAt = startedAt,
        updatedAt = startedAt
    )

    private fun history(id: Long, createdAt: Long): HistoryEntity = HistoryEntity(
        id = id,
        toolId = "IMG-02",
        toolTitle = "Smart Resizer",
        groupName = "IMAGE",
        outputPath = "/tmp/out.png",
        outputName = "out.png",
        mimeType = "image/png",
        fileSizeBytes = 1024,
        summary = "Resized",
        createdAt = createdAt
    )

    @Test
    fun toJobDisplayStatusMapsAllSevenWorkerStatuses() {
        assertEquals(JobDisplayStatus.RUNNING, toJobDisplayStatus(ToolJobWorker.STATUS_RUNNING))
        assertEquals(JobDisplayStatus.RUNNING, toJobDisplayStatus(ToolJobWorker.STATUS_PREPARING))
        assertEquals(JobDisplayStatus.QUEUED, toJobDisplayStatus(ToolJobWorker.STATUS_QUEUED))
        assertEquals(JobDisplayStatus.SUCCEEDED, toJobDisplayStatus(ToolJobWorker.STATUS_SUCCEEDED))
        assertEquals(JobDisplayStatus.FAILED, toJobDisplayStatus(ToolJobWorker.STATUS_FAILED))
        assertEquals(JobDisplayStatus.FAILED, toJobDisplayStatus(ToolJobWorker.STATUS_INTERRUPTED))
        // CANCELLED ikut kelompok Gagal (dulu bagian ATTENTION — rencana §2.3).
        assertEquals(JobDisplayStatus.FAILED, toJobDisplayStatus(ToolJobWorker.STATUS_CANCELLED))
        // Status tak dikenal tidak hilang diam-diam: ikut Gagal (perlu perhatian).
        assertEquals(JobDisplayStatus.FAILED, toJobDisplayStatus("SOMETHING_ELSE"))
    }

    @Test
    fun computeJobStatusSummaryCountsEachDisplayStatus() {
        val jobs = listOf(
            job("r1", ToolJobWorker.STATUS_RUNNING),
            job("r2", ToolJobWorker.STATUS_PREPARING),
            job("q1", ToolJobWorker.STATUS_QUEUED),
            job("s1", ToolJobWorker.STATUS_SUCCEEDED),
            job("f1", ToolJobWorker.STATUS_FAILED),
            job("f2", ToolJobWorker.STATUS_INTERRUPTED),
            job("f3", ToolJobWorker.STATUS_CANCELLED)
        )
        val summary = computeJobStatusSummary(jobs)
        assertEquals(2, summary.running)
        assertEquals(1, summary.queued)
        assertEquals(1, summary.succeeded)
        assertEquals(3, summary.failed)
        assertEquals(7, summary.total)
        assertEquals(0, computeJobStatusSummary(emptyList()).total)
    }

    @Test
    fun filterJobsByDisplayStatusKeepsOnlyMatchingGroup() {
        val jobs = listOf(
            job("r1", ToolJobWorker.STATUS_RUNNING),
            job("p1", ToolJobWorker.STATUS_PREPARING),
            job("q1", ToolJobWorker.STATUS_QUEUED),
            job("s1", ToolJobWorker.STATUS_SUCCEEDED),
            job("f1", ToolJobWorker.STATUS_FAILED)
        )
        assertEquals(
            listOf("r1", "p1"),
            filterJobsByDisplayStatus(jobs, JobDisplayStatus.RUNNING).map { it.jobId }
        )
        assertEquals(
            listOf("q1"),
            filterJobsByDisplayStatus(jobs, JobDisplayStatus.QUEUED).map { it.jobId }
        )
        assertEquals(
            listOf("s1"),
            filterJobsByDisplayStatus(jobs, JobDisplayStatus.SUCCEEDED).map { it.jobId }
        )
        assertEquals(
            listOf("f1"),
            filterJobsByDisplayStatus(jobs, JobDisplayStatus.FAILED).map { it.jobId }
        )
        assertEquals(5, filterJobsByDisplayStatus(jobs, null).size)
    }

    @Test
    fun displayStatusAndFilterRoundTrip() {
        for (status in JobDisplayStatus.entries) {
            assertEquals(status, status.toFilter().toDisplayStatus())
        }
        assertNull(JobCenterFilter.ALL.toDisplayStatus())
        assertNull(JobCenterFilter.UPLOADS.toDisplayStatus())
    }

    @Test
    fun estimateRemainingMillisDerivesFromElapsedAndPercent() {
        // Berjalan 50% setelah 60 detik -> sisa ±60 detik.
        val half = job("r1", ToolJobWorker.STATUS_RUNNING, percent = 50, startedAt = 1_000L)
        assertEquals(60_000L, estimateRemainingMillis(half, 61_000L))
        // Berjalan 25% setelah 30 detik -> sisa 90 detik.
        val quarter = job("r2", ToolJobWorker.STATUS_RUNNING, percent = 25, startedAt = 1_000L)
        assertEquals(90_000L, estimateRemainingMillis(quarter, 31_000L))
        // Berjalan 90% setelah 90 detik -> sisa 10 detik.
        val almost = job("r3", ToolJobWorker.STATUS_RUNNING, percent = 90, startedAt = 10_000L)
        assertEquals(10_000L, estimateRemainingMillis(almost, 100_000L))
    }

    @Test
    fun estimateRemainingMillisReturnsNullWhenNotComputable() {
        // Bukan RUNNING: tidak ada ETA.
        assertNull(estimateRemainingMillis(job("q1", ToolJobWorker.STATUS_QUEUED, 50, 1_000L), 61_000L))
        assertNull(estimateRemainingMillis(job("p1", ToolJobWorker.STATUS_PREPARING, 50, 1_000L), 61_000L))
        // Persen 0: belum ada laju -> tidak bisa memperkirakan.
        assertNull(estimateRemainingMillis(job("r0", ToolJobWorker.STATUS_RUNNING, 0, 1_000L), 61_000L))
        // Persen 100: praktis selesai -> tidak ada sisa.
        assertNull(estimateRemainingMillis(job("r100", ToolJobWorker.STATUS_RUNNING, 100, 1_000L), 61_000L))
        // startedAt kosong: tidak ada titik awal.
        assertNull(estimateRemainingMillis(job("r9", ToolJobWorker.STATUS_RUNNING, 50, 0L), 61_000L))
        // Belum ada waktu berjalan.
        assertNull(estimateRemainingMillis(job("r8", ToolJobWorker.STATUS_RUNNING, 50, 61_000L), 61_000L))
    }

    @Test
    fun formatJobEtaFormatsDurations() {
        assertEquals("41 dtk", formatJobEta(41_000L, isEnglish = false))
        assertEquals("41s", formatJobEta(41_000L, isEnglish = true))
        assertEquals("2m 5d", formatJobEta(125_000L, isEnglish = false))
        assertEquals("2m 5s", formatJobEta(125_000L, isEnglish = true))
        assertEquals("1j 3m", formatJobEta(3_780_000L, isEnglish = false))
        assertEquals("1h 3m", formatJobEta(3_780_000L, isEnglish = true))
    }

    @Test
    fun groupHistoryByDateGroupsNewestFirst() {
        val zone = ZoneId.of("Asia/Jakarta")
        val day1 = LocalDate.of(2026, 12, 3).atStartOfDay(zone).toInstant().toEpochMilli()
        val day2 = LocalDate.of(2026, 12, 2).atStartOfDay(zone).toInstant().toEpochMilli()
        val items = listOf(
            history(1, day2 + 3_600_000L),
            history(2, day1 + 7_200_000L),
            history(3, day1 + 3_600_000L),
            history(4, day2 + 7_200_000L)
        )
        val groups = groupHistoryByDate(items, zone)
        assertEquals(2, groups.size)
        assertEquals(LocalDate.of(2026, 12, 3), groups[0].date)
        assertEquals(listOf(2L, 3L), groups[0].items.map { it.id })
        assertEquals(LocalDate.of(2026, 12, 2), groups[1].date)
        assertEquals(listOf(4L, 1L), groups[1].items.map { it.id })
        assertTrue(groupHistoryByDate(emptyList(), zone).isEmpty())
    }

    @Test
    fun groupHistoryByDateRespectsZoneBoundaries() {
        // 2026-12-03 00:30 WIB == 2026-12-02 17:30 UTC: tanggalnya beda per zona.
        val instant = Instant.parse("2026-12-02T17:30:00Z").toEpochMilli()
        val item = history(1, instant)
        val jakarta = groupHistoryByDate(listOf(item), ZoneId.of("Asia/Jakarta"))
        assertEquals(LocalDate.of(2026, 12, 3), jakarta.single().date)
        val utc = groupHistoryByDate(listOf(item), ZoneId.of("UTC"))
        assertEquals(LocalDate.of(2026, 12, 2), utc.single().date)
    }
}
