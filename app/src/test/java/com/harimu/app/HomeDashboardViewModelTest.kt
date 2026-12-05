package com.harimu.app

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.harimu.app.core.ai.AiQuota
import com.harimu.app.core.data.HistoryDao
import com.harimu.app.core.data.HistoryEntity
import com.harimu.app.core.data.JobDao
import com.harimu.app.core.data.JobEntity
import com.harimu.app.core.files.FileStorageManager
import com.harimu.app.core.jobs.ToolJobWorker
import com.harimu.app.feature.home.AiQuotaUi
import com.harimu.app.feature.home.HomeDashboardUiState
import com.harimu.app.feature.home.HomeViewModel
import com.harimu.app.feature.home.computeDashboardKpis
import java.io.File
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

/**
 * Test Fase 2 UI/UX — agregasi KPI dashboard ([computeDashboardKpis]) dan
 * [HomeViewModel]. Semua angka berasal dari data palsu yang dikendalikan
 * penuh oleh test (zona Asia/Jakarta, "sekarang" tetap).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class HomeDashboardViewModelTest {

    private val zone = ZoneId.of("Asia/Jakarta")

    /** Kamis, 3 Des 2026 10:00 WIB — "sekarang" yang tetap untuk semua test. */
    private val nowMillis: Long = LocalDateTime.of(2026, 12, 3, 10, 0)
        .atZone(zone).toInstant().toEpochMilli()

    private fun hoursAgo(hours: Long): Long = nowMillis - hours * 3_600_000L

    private fun history(id: Long, toolId: String, createdAt: Long, outputPath: String = "") = HistoryEntity(
        id = id,
        toolId = toolId,
        toolTitle = toolId,
        groupName = "IMAGE",
        outputPath = outputPath,
        outputName = "out-$id.bin",
        mimeType = "application/octet-stream",
        fileSizeBytes = 1_024L,
        summary = "",
        createdAt = createdAt
    )

    private fun job(jobId: String, status: String, createdAt: Long) = JobEntity(
        jobId = jobId,
        workRequestId = "wr-$jobId",
        toolId = "IMG-06",
        toolTitle = "IMG-06",
        groupName = "IMAGE",
        isDummy = false,
        status = status,
        createdAt = createdAt
    )

    private class FakeHistoryDao(private val flow: MutableStateFlow<List<HistoryEntity>>) : HistoryDao {
        override fun observeAll(): Flow<List<HistoryEntity>> = flow
        override suspend fun getAllOnce(): List<HistoryEntity> = flow.value
        override suspend fun insert(entity: HistoryEntity): Long = 0
        override suspend fun deleteById(id: Long) {}
        override suspend fun clearAll() {}
    }

    private class FakeJobDao(private val flow: MutableStateFlow<List<JobEntity>>) : JobDao {
        override fun observeAll(): Flow<List<JobEntity>> = flow
        override fun observeById(jobId: String): Flow<JobEntity?> = flowOf(flow.value.firstOrNull { it.jobId == jobId })
        override fun observeLatestForTool(toolId: String): Flow<JobEntity?> =
            flowOf(flow.value.firstOrNull { it.toolId == toolId })
        override suspend fun getPendingOrRunning(): List<JobEntity> = emptyList()
        override suspend fun getLatestFinishedOnce(): JobEntity? {
            // Cerminkan query asli di Daos.kt: job selesai terbaru menurut completedAt.
            val finished = flow.value.filter { job ->
                job.status == ToolJobWorker.STATUS_SUCCEEDED ||
                    job.status == ToolJobWorker.STATUS_FAILED ||
                    job.status == ToolJobWorker.STATUS_CANCELLED ||
                    job.status == ToolJobWorker.STATUS_INTERRUPTED
            }
            return finished.maxByOrNull { it.completedAt }
        }
        override suspend fun getById(jobId: String): JobEntity? = null
        override suspend fun upsert(entity: JobEntity) {}
        override suspend fun updateProgress(
            jobId: String,
            status: String,
            percent: Int,
            message: String,
            startedAt: Long,
            updatedAt: Long
        ) {}
        override suspend fun updateCompletion(
            jobId: String,
            status: String,
            percent: Int,
            message: String,
            outputPath: String,
            outputMime: String,
            summary: String,
            errorMessage: String,
            outputsJson: String,
            textOutput: String,
            isRetryable: Boolean,
            completedAt: Long,
            updatedAt: Long
        ) {}
        override suspend fun deleteById(jobId: String) {}
        override suspend fun clearFinished() {}
    }

    private fun createViewModel(
        history: List<HistoryEntity> = emptyList(),
        jobs: List<JobEntity> = emptyList(),
        gatewayUrl: String = "https://gateway.example.test",
        nowProvider: () -> Long = { nowMillis },
        quotaLoader: suspend () -> AiQuota = { AiQuota(used = 780, limit = 1000, resetsInSec = 3600) }
    ): HomeViewModel {
        val app = ApplicationProvider.getApplicationContext<Application>()
        return HomeViewModel(
            historyDao = FakeHistoryDao(MutableStateFlow(history)),
            jobDao = FakeJobDao(MutableStateFlow(jobs)),
            storage = FileStorageManager(app),
            gatewayUrl = gatewayUrl,
            ioDispatcher = Dispatchers.Unconfined,
            defaultDispatcher = Dispatchers.Unconfined,
            nowProvider = nowProvider,
            zone = zone,
            quotaLoader = quotaLoader
        )
    }

    /** Pompa main looper sampai [predicate] terpenuhi (maks ~2 detik) lalu kembalikan state. */
    private fun awaitState(vm: HomeViewModel, predicate: (HomeDashboardUiState) -> Boolean): HomeDashboardUiState {
        repeat(200) {
            val state = vm.state.value
            if (predicate(state)) return state
            ShadowLooper.idleMainLooper(10, TimeUnit.MILLISECONDS)
            Thread.sleep(5)
        }
        return vm.state.value
    }

    @Test
    fun computeDashboardKpisCountsDistinctToolsAndSucceededJobs() {
        val history = listOf(
            history(1, "IMG-06", hoursAgo(1)), // hari ini
            history(2, "IMG-06", hoursAgo(25)), // kemarin — tool sama, hari beda
            history(3, "VID-01", hoursAgo(2)), // hari ini
            history(4, "AUD-01", hoursAgo(8 * 24)), // minggu lalu
            history(5, "PDF-01", hoursAgo(15 * 24)) // di luar kedua minggu
        )
        val jobs = listOf(
            job("j1", ToolJobWorker.STATUS_SUCCEEDED, hoursAgo(3)),
            job("j2", ToolJobWorker.STATUS_SUCCEEDED, hoursAgo(26)),
            job("j3", ToolJobWorker.STATUS_SUCCEEDED, hoursAgo(10 * 24)),
            job("j4", ToolJobWorker.STATUS_FAILED, hoursAgo(1)),
            job("j5", ToolJobWorker.STATUS_RUNNING, hoursAgo(1))
        )

        val result = computeDashboardKpis(history, jobs, nowMillis, zone)

        // Tool minggu ini: IMG-06 + VID-01 = 2; minggu lalu: AUD-01 = 1 → delta +1.
        assertEquals(2, result.toolsUsed.value)
        assertEquals(1, result.toolsUsed.delta)
        // Sparkline 7 hari (27 Nov → 3 Des): hanya 2 Des (1) dan 3 Des (2) berisi.
        assertEquals(listOf(0f, 0f, 0f, 0f, 0f, 1f, 2f), result.toolsUsed.sparkline)
        // Job selesai: 3 total, 2 minggu ini; gagal/berjalan tidak dihitung.
        assertEquals(3, result.jobsCompleted.value)
        assertEquals(2, result.jobsCompletedThisWeek)
        assertNull(result.jobsCompleted.delta)
        assertEquals(listOf(0f, 0f, 0f, 0f, 0f, 1f, 1f), result.jobsCompleted.sparkline)
    }

    @Test
    fun viewModelLoadsKpisAndRecentActivityFromDaos() {
        val realFile = File.createTempFile("harimu-activity", ".bin")
        val history = listOf(
            history(1, "IMG-06", hoursAgo(1), outputPath = realFile.absolutePath),
            history(2, "VID-01", hoursAgo(2)),
            history(3, "IMG-06", hoursAgo(3)),
            history(4, "AUD-01", hoursAgo(4)),
            history(5, "PDF-01", hoursAgo(5)),
            history(6, "CORE-17", hoursAgo(6))
        )
        val jobs = listOf(
            job("j1", ToolJobWorker.STATUS_SUCCEEDED, hoursAgo(1)),
            job("j2", ToolJobWorker.STATUS_SUCCEEDED, hoursAgo(2)),
            job("j3", ToolJobWorker.STATUS_FAILED, hoursAgo(1))
        )
        val vm = createViewModel(history = history, jobs = jobs)

        val state = awaitState(vm) { it.toolsUsed != null && it.jobsCompleted != null }

        assertEquals(5, state.toolsUsed!!.value) // IMG-06, VID-01, AUD-01, PDF-01, CORE-17
        assertEquals(2, state.jobsCompleted!!.value)
        assertEquals(2, state.jobsCompletedThisWeek)
        // Aktivitas terbaru: 5 pertama, urutan DAO dipertahankan; hanya baris 1 punya berkas.
        assertEquals(5, state.recentActivity.size)
        assertEquals(1L, state.recentActivity[0].history.id)
        assertTrue(state.recentActivity[0].hasOutputFile)
        assertFalse(state.recentActivity[1].hasOutputFile)
        assertFalse(state.isLoading)
        // Kuota + gateway: loader mengembalikan 780/1000 → LIVE.
        assertEquals(AiQuotaUi.Available(used = 780, limit = 1000), state.aiQuota)
        assertEquals(true, state.gatewayLive)
        assertTrue(state.gatewayConfigured)
        // Penyimpanan dibaca dari disk nyata (bukan simulasi).
        assertNotNull(state.storageUsedBytes)
        assertNotNull(state.storageFreeBytes)
        realFile.delete()
    }

    @Test
    fun viewModelShowsNotConfiguredWhenGatewayUrlBlank() {
        val vm = createViewModel(gatewayUrl = "")

        val state = awaitState(vm) { it.aiQuota != AiQuotaUi.Loading }

        assertEquals(AiQuotaUi.NotConfigured, state.aiQuota)
        assertNull(state.gatewayLive)
        assertFalse(state.gatewayConfigured)
    }

    @Test
    fun viewModelShowsUnreachableWhenQuotaFails() {
        val vm = createViewModel(quotaLoader = { throw IllegalStateException("boom") })

        val state = awaitState(vm) { it.aiQuota != AiQuotaUi.Loading }

        assertEquals(AiQuotaUi.Unreachable, state.aiQuota)
        assertEquals(false, state.gatewayLive)
        assertTrue(state.gatewayConfigured)
    }

    @Test
    fun refreshIsThrottledWithinThirtySeconds() {
        var quotaCalls = 0
        var now = nowMillis
        val vm = createViewModel(
            nowProvider = { now },
            quotaLoader = {
                quotaCalls++
                AiQuota(used = 10, limit = 100, resetsInSec = 60)
            }
        )
        // Muat awal (init) sudah memanggil quota sekali.
        awaitState(vm) { it.aiQuota != AiQuotaUi.Loading }
        assertEquals(1, quotaCalls)

        // Refresh dalam 30 detik → tidak memuat ulang.
        vm.refresh()
        assertEquals(1, quotaCalls)

        // Setelah 31 detik → memuat ulang.
        now += 31_000L
        vm.refresh()
        awaitState(vm) { quotaCalls == 2 }
        assertEquals(2, quotaCalls)
    }
}
