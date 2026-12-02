package com.harimu.app.core.cloud

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.io.File
import java.util.UUID
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
enum class UploadStatus { QUEUED, RUNNING, DONE, FAILED }

@Serializable
data class UploadTask(
    val id: String = UUID.randomUUID().toString(),
    val filePath: String,
    val displayName: String,
    val mimeType: String,
    val provider: CloudProvider,
    val createdAt: Long = System.currentTimeMillis(),
    val attempts: Int = 0,
    val status: UploadStatus = UploadStatus.QUEUED,
    val lastError: String = "",
    val remoteUrl: String = "",
    val bytes: Long = 0L,
    val sourceFilePath: String = ""
)

/** Kebijakan retry murni (diuji unit): 3 percobaan, jeda 2 s → 8 s → 30 s. */
object UploadRetryPolicy {
    const val MAX_ATTEMPTS = 3

    /**
     * Jeda sebelum percobaan ulang ke-[attempt]. Bila provider mengirim
     * `Retry-After` ([retryAfterSec] > 0, sudah dibaca dari header),
     * nilai header yang dipakai (clamp 1–30 dtk, mengikuti C-04);
     * tanpa header, jadwal tetap yang dipakai (F7).
     */
    fun delayMillis(attempt: Int, retryAfterSec: Long = 0): Long {
        if (retryAfterSec > 0) return retryAfterSec.coerceIn(1, 30) * 1_000L
        return when (attempt) {
            1 -> 2_000L
            2 -> 8_000L
            else -> 30_000L
        }
    }

    fun shouldRetry(task: UploadTask, error: CloudException?): Boolean {
        if (task.attempts >= MAX_ATTEMPTS) return false
        return error == null || error.retryable
    }
}

/**
 * Antrean unggah persisten (CORE-09).
 *
 * Berkas hasil tool disalin ke `filesDir/cloud_queue/` agar tetap ada walau cache dibersihkan.
 * Antrean disimpan sebagai JSON di `filesDir/cloud/queue.json` (bukan DataStore) dan diproses
 * berurutan dengan retry eksponensial. Status dapat diamati secara reaktif lewat [tasksFlow]
 * atau dibaca seketika lewat [snapshot].
 *
 * Penjadwalan (F-12, C-15-A): setiap tugas dijadwalkan sebagai kerja unik WorkManager
 * (`UploadWork-<taskId>`, KEEP, `Constraints(CONNECTED)`) lewat [scheduleUploadWork];
 * tugas `QUEUED` lama dimigrasi ke WorkManager saat startup
 * ([schedulePendingUploads], dipanggil setelah [recoverStaleRunning]).
 * `queue.json` tetap sumber kebenaran untuk daftar UI + riwayat; WorkManager
 * adalah penjadwal, bukan penyimpanan. [processPending] dipertahankan sebagai
 * jalur manual/sinkron bila WorkManager tidak tersedia.
 *
 * Batas jujur:
 * - Penjadwalan ulang setelah proses mati dapat menduplikasi unggahan pada
 *   provider yang tidak idempotent (Drive, Dropbox, REST kustom); S3 PUT
 *   dengan key yang sama menimpa. Jendela duplikasi kecil dan sudah ada
 *   pada loop in-process lama.
 * - Tidak ada unggahan paralel; satu berkas pada satu waktu agar hemat data.
 */
class UploadQueue(
    context: Context,
    private val uploader: CloudUploader = CloudUploader(),
    private val sleeper: suspend (Long) -> Unit = { delay(it) },
    private val workScheduler: (String) -> Unit = { taskId ->
        defaultScheduleWork(context.applicationContext, taskId)
    }
) {
    private val queueDir = File(context.filesDir, "cloud_queue").apply { mkdirs() }
    private val stateFile = File(context.filesDir, "cloud/queue.json").apply { parentFile?.mkdirs() }
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = false
    }
    private val mutex = Mutex()
    private val _tasksFlow = MutableStateFlow(readLocked())
    val tasksFlow: StateFlow<List<UploadTask>> = _tasksFlow.asStateFlow()

    /** Penomoran unik nama berkas staged (L-05): milidetik saja bisa bertabrakan. */
    private val stageCounter = AtomicLong(0)

    /**
     * Unggahan yang sedang berjalan di instance ini (Fase 13, tindak lanjut
     * G-2/F-12). Himpunan ini yang membedakan "RUNNING yang masih hidup"
     * dari "RUNNING yatim": proses baru selalu mulai dengan himpunan kosong,
     * jadi tugas RUNNING di `queue.json` yang tidak ada di himpunan ini
     * pasti ditinggalkan proses yang sudah mati. Dijaga [mutex] yang sama
     * dengan antrean agar klaim dan registrasi atomik terhadap satu sama lain.
     */
    private val activeUploads = mutableSetOf<String>()

    private suspend fun unmarkActive(taskId: String) = mutex.withLock { activeUploads.remove(taskId) }

    /**
     * Klaim satu tugas RUNNING sebagai yatim (Fase 13).
     *
     * Mengembalikan true bila tugas diklaim: statusnya RUNNING di
     * `queue.json` DAN tidak sedang berjalan di instance ini — tugas lalu
     * direset ke QUEUED agar bisa diproses ulang. Mengembalikan false bila
     * tugas tidak ditemukan, bukan RUNNING, atau masih aktif di instance
     * ini (unggahan yang hidup tidak boleh diklaim).
     *
     * Eksak, bukan heuristik waktu: tidak ada ambang "sudah berapa lama
     * RUNNING" — satu-satunya sinyal adalah keanggotaan himpunan aktif.
     */
    suspend fun claimStale(taskId: String): Boolean = withContext(Dispatchers.IO) {
        mutex.withLock {
            val tasks = readLocked()
            val task = tasks.firstOrNull { it.id == taskId } ?: return@withContext false
            if (task.status != UploadStatus.RUNNING || taskId in activeUploads) return@withContext false
            writeLocked(tasks.map { if (it.id == taskId) it.copy(status = UploadStatus.QUEUED) else it })
            true
        }
    }

    suspend fun snapshot(): List<UploadTask> = withContext(Dispatchers.IO) {
        mutex.withLock {
            val loaded = readLocked()
            _tasksFlow.value = loaded
            loaded
        }
    }

    /**
     * Penahan sementara (F-9/R-01, C-15 §1): reset tugas `RUNNING` → `QUEUED`
     * saat startup. Dipanggil sekali dari `HariMuApp.onCreate()` di samping
     * `JobManager.recoverPendingJobs()` — pola pemulihan proses-mati yang sama.
     * Tugas yang terjebak RUNNING karena proses mati dapat di-retry/dihapus
     * lagi (A5-B01). Idempotent; mengembalikan jumlah tugas yang direset.
     *
     * Sengaja TIDAK dipanggil dari [snapshot]: saat unggah sedang berjalan,
     * tugas memang berstatus RUNNING dan tidak boleh direset.
     *
     * Fase 13: hanya mereset tugas yang [claimStale] klaim — unggahan yang
     * masih hidup di instance ini tidak tersentuh. Versi lama mereset SEMUA
     * RUNNING tanpa membedakan, sehingga balapan dengan worker yang baru
     * mulai (`HariMuApp.onCreate` memanggilnya secara async).
     */
    suspend fun recoverStaleRunning(): Int = withContext(Dispatchers.IO) {
        val runningIds = mutex.withLock {
            readLocked().filter { it.status == UploadStatus.RUNNING }.map { it.id }
        }
        var recovered = 0
        for (id in runningIds) if (claimStale(id)) recovered++
        recovered
    }

    /**
     * Menjadwalkan satu tugas ke WorkManager (F-12). Idempotent: nama kerja
     * unik per tugas + `ExistingWorkPolicy.KEEP` — penjadwalan dua kali
     * adalah no-op di sisi WorkManager.
     */
    fun scheduleUploadWork(taskId: String) {
        workScheduler(taskId)
    }

    /**
     * Migrasi antrean lama (C-15-A): menjadwalkan semua tugas `QUEUED` ke
     * WorkManager. Dipanggil saat startup setelah [recoverStaleRunning].
     * Mengembalikan jumlah tugas yang dijadwalkan.
     */
    suspend fun schedulePendingUploads(): Int = withContext(Dispatchers.IO) {
        val queued = mutex.withLock { readLocked().filter { it.status == UploadStatus.QUEUED } }
        queued.forEach { scheduleUploadWork(it.id) }
        queued.size
    }

    suspend fun enqueue(file: File, mimeType: String, provider: CloudProvider): UploadTask =
        withContext(Dispatchers.IO) {
            require(file.exists()) { "Berkas tidak ditemukan" }
            val safeName = file.name.replace(Regex("[^A-Za-z0-9._-]"), "_")
            // L-05: milidetik + counter atomik — dua enqueue dalam milidetik
            // yang sama dengan nama yang sama tidak lagi saling menimpa.
            val stagedName = "${System.currentTimeMillis()}_${stageCounter.incrementAndGet()}_$safeName"
            val copied = File(queueDir, stagedName)
            file.copyTo(copied, overwrite = true)
            val task = UploadTask(
                filePath = copied.absolutePath,
                displayName = file.name,
                mimeType = mimeType,
                provider = provider,
                bytes = copied.length(),
                sourceFilePath = file.absolutePath
            )
            mutex.withLock {
                val tasks = readLocked().toMutableList()
                tasks.add(0, task)
                writeLocked(tasks)
            }
            scheduleUploadWork(task.id)
            task
        }

    suspend fun removeTask(taskId: String) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val tasks = readLocked()
            tasks.firstOrNull { it.id == taskId }?.let { removed ->
                File(removed.filePath).delete()
            }
            writeLocked(tasks.filterNot { it.id == taskId })
        }
    }

    suspend fun clearFinished() = withContext(Dispatchers.IO) {
        mutex.withLock {
            val tasks = readLocked()
            tasks.filter { it.status == UploadStatus.DONE || it.status == UploadStatus.FAILED }
                .forEach { File(it.filePath).delete() }
            writeLocked(tasks.filter { it.status == UploadStatus.QUEUED || it.status == UploadStatus.RUNNING })
        }
    }

    /**
     * Proses satu tugas sampai selesai (DONE) atau gagal (FAILED), dengan retry
     * [UploadRetryPolicy] di dalamnya. Dipakai [UploadWorker] (F-12) dan
     * [processPending]. Mengembalikan tugas final, atau null bila tugas
     * dihapus sebelum/saat berjalan. Tugas yang sudah DONE dikembalikan
     * tanpa dikerjakan; tugas RUNNING (dikerjakan executor lain) dilewati
     * agar tidak ada dua unggahan bersamaan untuk berkas yang sama.
     */
    suspend fun processOne(
        taskId: String,
        configProvider: suspend () -> CloudConfig,
        persistConfig: suspend (CloudConfig) -> Unit,
        onProgress: suspend (UploadTask) -> Unit = {}
    ): UploadTask? = withContext(Dispatchers.IO) {
        // L-03: klaim atomik — baca status + tandai RUNNING + daftarkan aktif
        // dalam SATU kunci mutex. Sebelumnya baca dan tandai terpisah, jadi
        // dua processOne konkuren bisa sama-sama membaca QUEUED lalu
        // mengunggah tugas yang sama dua kali. Registrasi aktif dilakukan
        // SEBELUM status RUNNING tertulis: sejak titik ini klaim lain
        // melihat tugas ini aktif (claimStale → false).
        // Tanpa anotasi tipe eksplisit: `val start: UploadTask?` TIDAK
        // di-smart-cast oleh kotlinc 2.2.10 dari Elvis-return di
        // initializer (dibuktikan repro: varian tanpa anotasi terkompilasi,
        // varian beranotasi gagal 16 error yang sama). Elvis di bawah sudah
        // menangani null sesuai kontrak (tugas dihapus → return null).
        // `claimed` membedakan klaim segar dari status yang sudah ada:
        // tugas DONE/RUNNING yang ditemukan di sini dikembalikan apa adanya
        // tanpa dikerjakan — tanpa penanda ini, tugas RUNNING (milik
        // executor lain) lolos penjaga `status != RUNNING` lalu diunggah
        // sampai DONE (Fase 17: processOneSkipsRunningTask gagal).
        var claimed = false
        val start = mutex.withLock {
            val found = readLocked().firstOrNull { it.id == taskId } ?: return@withLock null
            if (found.status == UploadStatus.DONE || found.status == UploadStatus.RUNNING) {
                return@withLock found
            }
            claimed = true
            val running = found.copy(status = UploadStatus.RUNNING)
            activeUploads.add(running.id)
            val tasks = readLocked().toMutableList()
            val index = tasks.indexOfFirst { it.id == taskId }
            if (index >= 0) tasks[index] = running else tasks.add(0, running)
            writeLocked(tasks)
            running
        } ?: return@withContext null
        if (!claimed) return@withContext start
        var task = start
        try {
            onProgress(task)
            var lastError: CloudException? = null
            while (true) {
                val config = runCatching { configProvider() }
                    .getOrElse { error ->
                        lastError = CloudException(error.message ?: "Konfigurasi tidak terbaca", retryable = false)
                        null
                    }
                if (config == null) break
                try {
                    val refreshed = uploader.refreshTokenIfNeeded(config)
                    if (refreshed != config) persistConfig(refreshed)
                    val outcome = uploader.upload(File(task.filePath), task.displayName, task.mimeType, refreshed)
                    task = task.copy(
                        status = UploadStatus.DONE,
                        remoteUrl = outcome.remoteUrl,
                        bytes = outcome.bytes,
                        lastError = ""
                    )
                    val finished = File(task.filePath)
                    finished.delete()
                    lastError = null
                    break
                } catch (cancelled: CancellationException) {
                    // F2: pembatalan BUKAN kegagalan — merambat apa adanya agar
                    // tugas tetap RUNNING (attempts tidak hangus) dan dipulihkan
                    // saat startup (F-9); jangan dibungkus jadi FAILED.
                    throw cancelled
                } catch (error: CloudException) {
                    lastError = error
                    task = task.copy(attempts = task.attempts + 1, lastError = error.message.orEmpty())
                    if (!UploadRetryPolicy.shouldRetry(task, error)) break
                    update(task)
                    onProgress(task)
                    sleeper(UploadRetryPolicy.delayMillis(task.attempts, error.retryAfterSec))
                } catch (error: Exception) {
                    lastError = CloudException(error.message ?: "Unggah gagal", retryable = false, cause = error)
                    task = task.copy(attempts = task.attempts + 1, lastError = lastError.message.orEmpty())
                    break
                }
            }
            if (task.status != UploadStatus.DONE) {
                task = task.copy(status = UploadStatus.FAILED, lastError = lastError?.message ?: task.lastError)
            }
            update(task)
            onProgress(task)
            task
        } finally {
            // Selalu dibersihkan — termasuk saat dibatalkan (F2): setelah
            // finally ini jalan, tugas RUNNING yang tertinggal bisa diklaim
            // sebagai yatim oleh instance/proses berikutnya.
            unmarkActive(task.id)
        }
    }

    /**
     * Proses semua tugas QUEUED secara sinkron di proses ini (jalur manual).
     * Jalur utama setelah F-12 adalah WorkManager ([schedulePendingUploads]);
     * metode ini dipertahankan sebagai fallback bila WorkManager tidak
     * tersedia dan untuk retry manual dari UI.
     */
    suspend fun processPending(
        configProvider: suspend () -> CloudConfig,
        persistConfig: suspend (CloudConfig) -> Unit,
        onProgress: suspend (UploadTask) -> Unit = {}
    ): Int = withContext(Dispatchers.IO) {
        var uploaded = 0
        // Fase 13: klaim dulu tugas RUNNING yang yatim (proses mati), lalu
        // proses yang QUEUED — tanpa ini tugas yatim menunggu startup
        // berikutnya memanggil recoverStaleRunning().
        val initial = mutex.withLock { readLocked() }
        for (stale in initial.filter { it.status == UploadStatus.RUNNING }) {
            claimStale(stale.id)
        }
        val queued = mutex.withLock { readLocked().filter { it.status == UploadStatus.QUEUED } }
        for (original in queued) {
            val finished = processOne(original.id, configProvider, persistConfig, onProgress)
            if (finished?.status == UploadStatus.DONE) uploaded++
        }
        uploaded
    }

    /**
     * Reset semua tugas FAILED ke QUEUED lalu jadwalkan ke WorkManager (F-12).
     * Mengembalikan jumlah tugas yang dijadwalkan.
     */
    suspend fun retryFailed(): Int = withContext(Dispatchers.IO) {
        mutex.withLock {
            val tasks = readLocked().map {
                if (it.status ==
                    UploadStatus.FAILED
                ) {
                    it.copy(status = UploadStatus.QUEUED, attempts = 0, lastError = "")
                } else {
                    it
                }
            }
            writeLocked(tasks)
        }
        schedulePendingUploads()
    }

    /**
     * Reset satu tugas FAILED ke QUEUED lalu jadwalkan ke WorkManager (F-12).
     * Mengembalikan 1 bila tugas dijadwalkan, 0 bila tugas tidak ditemukan
     * atau tidak berstatus FAILED.
     */
    suspend fun retryTask(taskId: String): Int = withContext(Dispatchers.IO) {
        mutex.withLock {
            val tasks = readLocked().map {
                if (it.id == taskId && it.status == UploadStatus.FAILED) {
                    it.copy(status = UploadStatus.QUEUED, attempts = 0, lastError = "")
                } else {
                    it
                }
            }
            writeLocked(tasks)
        }
        val queued = mutex.withLock {
            readLocked().firstOrNull { it.id == taskId && it.status == UploadStatus.QUEUED }
        }
        if (queued != null) {
            scheduleUploadWork(taskId)
            1
        } else {
            0
        }
    }

    private suspend fun update(task: UploadTask) = mutex.withLock {
        val tasks = readLocked().toMutableList()
        val index = tasks.indexOfFirst { it.id == task.id }
        if (index >= 0) tasks[index] = task else tasks.add(0, task)
        writeLocked(tasks)
    }

    private fun readLocked(): List<UploadTask> {
        if (!stateFile.exists()) return emptyList()
        val primary = runCatching {
            json.decodeFromString<List<UploadTask>>(stateFile.readText(Charsets.UTF_8))
        }.getOrNull()
        if (primary != null) return primary
        // L-04: queue.json korup (crash saat tulis / storage penuh) — coba
        // salinan terakhir sebelum tulis hilang diam-diam. Tanpa ini,
        // seluruh antrean hilang dan berkas staged menjadi yatim.
        val backup = File(stateFile.parentFile, "${stateFile.name}.bak")
        val recovered = runCatching {
            if (!backup.exists()) {
                emptyList()
            } else {
                json.decodeFromString<List<UploadTask>>(backup.readText(Charsets.UTF_8))
            }
        }.getOrNull()
        if (recovered != null && recovered.isNotEmpty()) {
            android.util.Log.w(
                "UploadQueue",
                "queue.json korup; dipulihkan ${recovered.size} tugas dari queue.json.bak"
            )
            return recovered
        }
        return emptyList()
    }

    private fun writeLocked(tasks: List<UploadTask>) {
        stateFile.parentFile?.mkdirs()
        // L-04: simpan salinan terakhir sebelum menimpa, agar queue.json
        // yang korup bisa dipulihkan dari .bak (lihat readLocked).
        runCatching {
            if (stateFile.exists()) {
                stateFile.copyTo(
                    File(stateFile.parentFile, "${stateFile.name}.bak"),
                    overwrite = true
                )
            }
        }
        val temp = File(stateFile.parentFile, "${stateFile.name}.part")
        temp.writeText(json.encodeToString(tasks), Charsets.UTF_8)
        if (!temp.renameTo(stateFile)) {
            stateFile.writeText(json.encodeToString(tasks), Charsets.UTF_8)
            temp.delete()
        }
        _tasksFlow.value = tasks
    }

    companion object {
        fun uniqueWorkName(taskId: String): String = "UploadWork-$taskId"

        /**
         * Penjadwal default (F-12): satu kerja unik per tugas, KEEP (idempotent),
         * hanya jalan saat ada jaringan. Dipakai sebagai default [workScheduler];
         * test menginjeksi lambda pencatat agar tidak menyentuh WorkManager.
         */
        fun defaultScheduleWork(appContext: Context, taskId: String) {
            WorkManager.getInstance(appContext).enqueueUniqueWork(
                uniqueWorkName(taskId),
                ExistingWorkPolicy.KEEP,
                OneTimeWorkRequestBuilder<UploadWorker>()
                    .setInputData(workDataOf(UploadWorker.KEY_TASK_ID to taskId))
                    .setConstraints(
                        Constraints.Builder()
                            .setRequiredNetworkType(NetworkType.CONNECTED)
                            .build()
                    )
                    .addTag(UploadWorker.TAG_UPLOAD)
                    .build()
            )
        }

        fun findLatestForFile(filePath: String, tasks: List<UploadTask>): UploadTask? {
            if (filePath.isBlank()) return null
            return tasks.firstOrNull { it.sourceFilePath == filePath || it.filePath == filePath }
        }
    }
}
