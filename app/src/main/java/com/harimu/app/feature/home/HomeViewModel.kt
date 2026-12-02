package com.harimu.app.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.harimu.app.AppContainer
import com.harimu.app.core.ai.AiQuota
import com.harimu.app.core.data.HistoryDao
import com.harimu.app.core.data.HistoryEntity
import com.harimu.app.core.data.JobDao
import com.harimu.app.core.data.JobEntity
import com.harimu.app.core.files.FileStorageManager
import com.harimu.app.core.jobs.ToolJobWorker
import java.io.File
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Angka satu KPI "minggu ini" beserta pembanding dan deret sparkline 7 hari. */
data class HomeKpiNumbers(
    /** Nilai utama KPI. */
    val value: Int,
    /** Selisih vs minggu sebelumnya; null = tidak ada pembanding yang bermakna. */
    val delta: Int? = null,
    /** 7 titik (6 hari lalu → hari ini); kosong = tidak ada sparkline. */
    val sparkline: List<Float> = emptyList()
)

/** Status kuota AI gateway untuk kartu KPI kuota — jujur, tidak pernah angka palsu. */
sealed interface AiQuotaUi {
    /** Masih memuat. */
    data object Loading : AiQuotaUi

    /** Gateway menjawab: [used] dari [limit]. */
    data class Available(val used: Int, val limit: Int) : AiQuotaUi

    /** Gateway belum diatur (URL kosong). */
    data object NotConfigured : AiQuotaUi

    /** Gateway diatur tapi tidak menjawab. */
    data object Unreachable : AiQuotaUi
}

/** Satu baris aktivitas terbaru — beserta apakah berkas keluarannya masih ada di disk. */
data class RecentActivityItem(val history: HistoryEntity, val hasOutputFile: Boolean)

/** State dashboard Home — semua angka berasal dari sumber data nyata. */
data class HomeDashboardUiState(
    val toolsUsed: HomeKpiNumbers? = null,
    val jobsCompleted: HomeKpiNumbers? = null,
    /** Job yang selesai minggu ini (subset dari [jobsCompleted]). */
    val jobsCompletedThisWeek: Int? = null,
    /** Ukuran cache sementara (byte); null = belum dimuat. */
    val storageUsedBytes: Long? = null,
    /** Ruang kosong disk (byte); null = belum dimuat. */
    val storageFreeBytes: Long? = null,
    val aiQuota: AiQuotaUi = AiQuotaUi.Loading,
    /** null = belum diketahui; true = gateway menjawab; false = tidak terjangkau. */
    val gatewayLive: Boolean? = null,
    val gatewayConfigured: Boolean = false,
    val recentActivity: List<RecentActivityItem> = emptyList(),
    val isLoading: Boolean = true
)

/** Hasil agregasi murni atas riwayat + job — tanpa Android, unit test murni. */
data class ComputedDashboardKpis(
    val toolsUsed: HomeKpiNumbers,
    val jobsCompleted: HomeKpiNumbers,
    val jobsCompletedThisWeek: Int
)

/**
 * Menghitung KPI dashboard dari riwayat dan job.
 *
 * "Minggu ini" = 7 hari kalender terakhir termasuk hari ini (zona waktu perangkat).
 * [HomeKpiNumbers.delta] untuk tool = selisih tool berbeda minggu ini vs minggu
 * sebelumnya; untuk job, delta tidak dipakai (diganti [ComputedDashboardKpis.jobsCompletedThisWeek]).
 * Sparkline = 7 titik, dari 6 hari lalu ke hari ini.
 */
fun computeDashboardKpis(
    history: List<HistoryEntity>,
    jobs: List<JobEntity>,
    nowMillis: Long,
    zone: ZoneId = ZoneId.systemDefault()
): ComputedDashboardKpis {
    val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
    fun dayStartEpoch(daysAgo: Int): Long =
        today.minusDays(daysAgo.toLong()).atStartOfDay(zone).toInstant().toEpochMilli()

    val weekStart = dayStartEpoch(6)
    val prevWeekStart = dayStartEpoch(13)

    val thisWeekHistory = history.filter { it.createdAt >= weekStart }
    val prevWeekHistory = history.filter { it.createdAt in prevWeekStart until weekStart }
    val toolsThisWeek = thisWeekHistory.map { it.toolId }.toSet().size
    val toolsPrevWeek = prevWeekHistory.map { it.toolId }.toSet().size
    val toolsSparkline = (6 downTo 0).map { daysAgo ->
        val start = dayStartEpoch(daysAgo)
        val end = dayStartEpoch(daysAgo - 1)
        history.filter { it.createdAt in start until end }
            .map { it.toolId }.toSet().size.toFloat()
    }
    val toolsUsed = HomeKpiNumbers(
        value = toolsThisWeek,
        delta = toolsThisWeek - toolsPrevWeek,
        sparkline = toolsSparkline
    )

    val succeeded = jobs.filter { it.status == ToolJobWorker.STATUS_SUCCEEDED }
    val jobsThisWeek = succeeded.count { it.createdAt >= weekStart }
    val jobsSparkline = (6 downTo 0).map { daysAgo ->
        val start = dayStartEpoch(daysAgo)
        val end = dayStartEpoch(daysAgo - 1)
        succeeded.count { it.createdAt in start until end }.toFloat()
    }
    val jobsCompleted = HomeKpiNumbers(
        value = succeeded.size,
        delta = null,
        sparkline = jobsSparkline
    )

    return ComputedDashboardKpis(
        toolsUsed = toolsUsed,
        jobsCompleted = jobsCompleted,
        jobsCompletedThisWeek = jobsThisWeek
    )
}

/**
 * ViewModel dashboard Home (Fase 2 UI/UX).
 *
 * Sumber data tiap KPI:
 * - Tool Dipakai Minggu Ini: [HistoryDao.observeAll] → agregasi [computeDashboardKpis].
 * - Job Selesai: [JobDao.observeAll] → job berstatus SUCCEEDED → agregasi yang sama.
 * - Penyimpanan: [FileStorageManager.tempCacheSizeBytes] / [FileStorageManager.availableDiskSpaceBytes].
 * - Kuota AI + status gateway: [quotaLoader] ([com.harimu.app.core.ai.AiClient.quota] di
 *   produksi) — satu panggilan yang berhasil membuktikan gateway LIVE; gagal = tidak
 *   terjangkau, bukan angka palsu.
 *
 * [quotaLoader] disuntikkan agar ViewModel bisa diuji tanpa AiClient asli.
 */
class HomeViewModel(
    private val historyDao: HistoryDao,
    private val jobDao: JobDao,
    private val storage: FileStorageManager,
    gatewayUrl: String = "",
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val nowProvider: () -> Long = { System.currentTimeMillis() },
    private val zone: ZoneId = ZoneId.systemDefault(),
    private val quotaLoader: suspend () -> AiQuota
) : ViewModel() {

    private val _state = MutableStateFlow(HomeDashboardUiState())
    val state: StateFlow<HomeDashboardUiState> = _state.asStateFlow()

    @Volatile
    private var gatewayUrl: String = gatewayUrl

    private var gatewayLoadJob: Job? = null

    /** Terakhir kali gateway + penyimpanan dimuat (epoch ms) — throttle refresh saat resume. */
    @Volatile
    private var lastGatewayLoadMillis: Long = 0L

    init {
        viewModelScope.launch {
            combine(historyDao.observeAll(), jobDao.observeAll()) { history, jobs ->
                history to jobs
            }.collect { (history, jobs) ->
                val computed = withContext(defaultDispatcher) {
                    computeDashboardKpis(history, jobs, nowProvider(), zone)
                }
                val activity = withContext(ioDispatcher) {
                    history.take(5).map { item ->
                        RecentActivityItem(
                            history = item,
                            hasOutputFile = item.outputPath.isNotBlank() &&
                                File(item.outputPath).exists()
                        )
                    }
                }
                _state.update {
                    it.copy(
                        toolsUsed = computed.toolsUsed,
                        jobsCompleted = computed.jobsCompleted,
                        jobsCompletedThisWeek = computed.jobsCompletedThisWeek,
                        recentActivity = activity,
                        isLoading = false
                    )
                }
            }
        }
        refreshGatewayAndStorage()
    }

    /** Dipanggil saat Home muncul kembali — dimuat ulang hanya bila sudah ≥ 30 detik. */
    fun refresh() {
        val now = nowProvider()
        if (now - lastGatewayLoadMillis < REFRESH_THROTTLE_MILLIS) return
        refreshGatewayAndStorage()
    }

    /** URL gateway berubah (misalnya pengguna menggantinya di Pengaturan). */
    fun updateGatewayUrl(url: String) {
        if (url == gatewayUrl) return
        gatewayUrl = url
        refreshGatewayAndStorage()
    }

    private fun refreshGatewayAndStorage() {
        gatewayLoadJob?.cancel()
        gatewayLoadJob = viewModelScope.launch(ioDispatcher) {
            lastGatewayLoadMillis = nowProvider()
            val url = gatewayUrl
            if (url.isBlank()) {
                _state.update {
                    it.copy(
                        gatewayConfigured = false,
                        gatewayLive = null,
                        aiQuota = AiQuotaUi.NotConfigured
                    )
                }
            } else {
                _state.update { it.copy(gatewayConfigured = true) }
                val quota = runCatching { quotaLoader() }.getOrNull()
                if (quota != null) {
                    _state.update {
                        it.copy(
                            gatewayLive = true,
                            aiQuota = AiQuotaUi.Available(quota.used, quota.limit)
                        )
                    }
                } else {
                    _state.update {
                        it.copy(
                            gatewayLive = false,
                            aiQuota = AiQuotaUi.Unreachable
                        )
                    }
                }
            }
            val used = runCatching { storage.tempCacheSizeBytes() }.getOrNull()
            val free = runCatching { storage.availableDiskSpaceBytes() }.getOrNull()
            _state.update { it.copy(storageUsedBytes = used, storageFreeBytes = free) }
        }
    }

    class Factory(private val container: AppContainer, private val gatewayUrl: String) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = HomeViewModel(
            historyDao = container.database.historyDao(),
            jobDao = container.database.jobDao(),
            storage = container.storage,
            gatewayUrl = gatewayUrl,
            quotaLoader = { container.aiClient.quota() }
        ) as T
    }

    companion object {
        const val REFRESH_THROTTLE_MILLIS = 30_000L
    }
}
