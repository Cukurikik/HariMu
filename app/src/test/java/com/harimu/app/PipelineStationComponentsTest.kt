package com.harimu.app

import android.app.Application
import com.harimu.app.core.converter.DetectedSource
import com.harimu.app.core.converter.SourceFormat
import com.harimu.app.core.data.JobEntity
import com.harimu.app.core.design.converter.PipelineMath
import com.harimu.app.core.jobs.ToolJobWorker
import com.harimu.app.core.toolapi.ToolGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Test murni matematika Pipeline Factory (Fase 6 UI/UX Redesign) — tanpa Compose.
 * Membuktikan kontrak kejujuran: job aktif yang dipilih, job selesai terbaru,
 * posisi kotak di ban berjalan, dan label chip format — semuanya fungsi murni
 * dari data nyata (JobEntity / DetectedSource).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class PipelineStationComponentsTest {

    private fun job(id: String, status: String, percent: Int = 0, updatedAt: Long = 1_000L) = JobEntity(
        jobId = id,
        workRequestId = "00000000-0000-0000-0000-000000000001",
        toolId = "CNV-01",
        toolTitle = "Test Converter",
        groupName = ToolGroup.CONVERTER.name,
        isDummy = false,
        status = status,
        progressPercent = percent,
        updatedAt = updatedAt
    )

    private fun source(name: String, ext: String, format: SourceFormat) =
        DetectedSource("file:///$name", name, ext, 100L, format, "Header")

    @Test
    fun activeJobPrefersRunningOverPreparingOverQueued() {
        val queued = job("q1", ToolJobWorker.STATUS_QUEUED)
        val preparing = job("p1", ToolJobWorker.STATUS_PREPARING)
        val running = job("r1", ToolJobWorker.STATUS_RUNNING, percent = 42)
        assertEquals("r1", PipelineMath.activeJob(listOf(queued, preparing, running))?.jobId)
        assertEquals("p1", PipelineMath.activeJob(listOf(queued, preparing))?.jobId)
        assertEquals("q1", PipelineMath.activeJob(listOf(queued))?.jobId)
        assertNull(PipelineMath.activeJob(emptyList()))
    }

    @Test
    fun activeJobIgnoresFinishedJobs() {
        val done = job("d1", ToolJobWorker.STATUS_SUCCEEDED, percent = 100)
        val failed = job("f1", ToolJobWorker.STATUS_FAILED)
        val cancelled = job("c1", ToolJobWorker.STATUS_CANCELLED)
        assertNull(PipelineMath.activeJob(listOf(done, failed, cancelled)))
    }

    @Test
    fun latestFinishedJobPicksNewestSucceeded() {
        val old = job("old", ToolJobWorker.STATUS_SUCCEEDED, updatedAt = 1_000L)
        val newer = job("new", ToolJobWorker.STATUS_SUCCEEDED, updatedAt = 5_000L)
        // Gagal yang lebih baru tidak boleh menggeser hasil selesai terbaru.
        val failedNewer = job("bad", ToolJobWorker.STATUS_FAILED, updatedAt = 9_000L)
        assertEquals("new", PipelineMath.latestFinishedJob(listOf(old, newer, failedNewer))?.jobId)
        assertNull(PipelineMath.latestFinishedJob(listOf(failedNewer)))
        assertNull(PipelineMath.latestFinishedJob(emptyList()))
    }

    @Test
    fun conveyorBoxFractionClampsAndFollowsJob() {
        assertEquals(0f, PipelineMath.conveyorBoxFraction(0), 0f)
        assertEquals(0.5f, PipelineMath.conveyorBoxFraction(50), 0f)
        assertEquals(1f, PipelineMath.conveyorBoxFraction(100), 0f)
        assertEquals(0f, PipelineMath.conveyorBoxFraction(-5), 0f)
        assertEquals(1f, PipelineMath.conveyorBoxFraction(150), 0f)

        assertEquals(
            0.42f,
            PipelineMath.boxFractionForJob(job("r", ToolJobWorker.STATUS_RUNNING, percent = 42)),
            0.001f
        )
        // Antre / menyiapkan: kotak parkir di ujung awal (belum bergerak).
        assertEquals(0f, PipelineMath.boxFractionForJob(job("q", ToolJobWorker.STATUS_QUEUED)), 0f)
        assertEquals(0f, PipelineMath.boxFractionForJob(job("p", ToolJobWorker.STATUS_PREPARING)), 0f)
        assertEquals(0f, PipelineMath.boxFractionForJob(null), 0f)
        assertEquals(
            1f,
            PipelineMath.boxFractionForJob(job("r", ToolJobWorker.STATUS_RUNNING, percent = 150)),
            0f
        )
    }

    @Test
    fun formatChipLabelFormatsArrow() {
        assertEquals("MP4 → MP3", PipelineMath.formatChipLabel("mp4", "mp3"))
        assertEquals("MP4", PipelineMath.formatChipLabel("mp4", null))
        assertEquals("MP3", PipelineMath.formatChipLabel(null, "mp3"))
        assertEquals("", PipelineMath.formatChipLabel(null, null))
        assertEquals("", PipelineMath.formatChipLabel("", "  "))
        assertEquals("PNG → WEBP", PipelineMath.formatChipLabel(" png ", "webp"))
    }

    @Test
    fun sourceFormatLabelsAreDistinctAndUppercase() {
        val sources = listOf(
            source("a.png", "png", SourceFormat.PNG),
            source("b.png", "png", SourceFormat.PNG),
            source("c.pdf", "pdf", SourceFormat.PDF)
        )
        assertEquals(
            listOf("PNG" to "WEBP", "PDF" to "WEBP"),
            PipelineMath.sourceFormatLabels(sources, "webp")
        )
        assertEquals(
            listOf("PNG" to null, "PDF" to null),
            PipelineMath.sourceFormatLabels(sources, null)
        )
        assertTrue(PipelineMath.sourceFormatLabels(emptyList(), "webp").isEmpty())
        assertTrue(
            PipelineMath.sourceFormatLabels(
                listOf(source("x", "", SourceFormat.UNKNOWN)),
                "mp3"
            ).isEmpty()
        )
    }
}
