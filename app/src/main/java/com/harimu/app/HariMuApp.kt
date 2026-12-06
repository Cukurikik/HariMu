package com.harimu.app

import android.app.Application
import android.util.Log
import androidx.work.Configuration
import androidx.work.WorkManager
import com.harimu.app.core.ai.AiClient
import com.harimu.app.core.area.AreaLookupRepository
import com.harimu.app.core.area.HttpVanmasonAreaApi
import com.harimu.app.core.cloud.CloudCredentialStore
import com.harimu.app.core.cloud.CloudUploader
import com.harimu.app.core.cloud.UploadQueue
import com.harimu.app.core.data.AppDatabase
import com.harimu.app.core.data.SettingsRepository
import com.harimu.app.core.data.WorkspaceRepository
import com.harimu.app.core.files.FileStorageManager
import com.harimu.app.core.files.ModelManager
import com.harimu.app.core.finance.FinanceRepository
import com.harimu.app.core.flashcards.FlashcardsRepository
import com.harimu.app.core.jobs.JobManager
import com.harimu.app.core.map.MapRepository
import com.harimu.app.core.network.ApiCache
import com.harimu.app.core.network.HarimuHttp
import com.harimu.app.core.network.ProviderHealthRecorder
import com.harimu.app.core.notes.NotesRepository
import com.harimu.app.core.notes.WorkManagerNotesReminderScheduler
import com.harimu.app.core.nusantara.DoaRepository
import com.harimu.app.core.nusantara.EarthquakeRepository
import com.harimu.app.core.nusantara.FootballRepository
import com.harimu.app.core.nusantara.HttpDevapiSchoolApi
import com.harimu.app.core.nusantara.HttpQuranApi
import com.harimu.app.core.nusantara.HttpQuranCloudApi
import com.harimu.app.core.nusantara.HttpQuranFirebaseApi
import com.harimu.app.core.nusantara.PesantrenRepository
import com.harimu.app.core.nusantara.QuranFallbackApi
import com.harimu.app.core.nusantara.QuranRepository
import com.harimu.app.core.nusantara.ReferenceRepository
import com.harimu.app.core.nusantara.RegionRepository
import com.harimu.app.core.nusantara.SchoolRepository
import com.harimu.app.core.nusantara.SundaneseRepository
import com.harimu.app.core.nusantara.TtsRepository
import com.harimu.app.core.nusantara.WeatherRepository
import com.harimu.app.core.prayer.HttpPrayerC04Api
import com.harimu.app.core.prayer.PrayerTimesRepository
import com.harimu.app.core.widget.WidgetSync
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(app: Application) {
    init {
        // Lapisan HTTP bersama (F-1): daftarkan konteks aplikasi untuk
        // pre-check ConnectivityManager; tanpa init, pre-check dilewati.
        HarimuHttp.init(app)
    }

    val database = AppDatabase.create(app)
    val storage = FileStorageManager(app)
    val modelManager = ModelManager(app)
    val settings = SettingsRepository(app)
    val workspace = WorkspaceRepository(database, settings, storage)

    /** Catatan & Todo lokal (G2-I, S-2) — Room v7 + WorkManager untuk pengingat. */
    val notes: NotesRepository by lazy {
        NotesRepository(database, WorkManagerNotesReminderScheduler(app))
    }

    /** Flashcard lokal (G2-J, S-6) — Room v8 + SM-2, tanpa jaringan. */
    val flashcards: FlashcardsRepository by lazy {
        FlashcardsRepository(database)
    }

    /** Keuangan Pribadi lokal (G3-A, S-7) — Room v9 + anggaran, tanpa jaringan. */
    val finance: FinanceRepository by lazy {
        FinanceRepository(database)
    }

    /** Peta Interaktif + Radar + Penerbangan (G3-B, LP-08/LP-09) — tanpa tabel Room baru. */
    val maps: MapRepository by lazy {
        MapRepository(
            aiClient = aiClient,
            settings = settings,
            health = providerHealthRecorder
        )
    }
    val cloudStore = CloudCredentialStore(app)
    val cloudUploader = CloudUploader()
    val uploadQueue = UploadQueue(app, cloudUploader)
    val aiClient: AiClient by lazy { AiClient(settings) }

    /** Cache respons API (F-6, C-05) + pencatat kesehatan provider (F-7, C-11). */
    val apiCache: ApiCache by lazy {
        ApiCache(database.apiCacheDao(), isEnabled = { settings.apiCacheEnabled() })
    }
    val providerHealthRecorder: ProviderHealthRecorder by lazy {
        ProviderHealthRecorder(database.providerHealthDao())
    }
    val prayerTimes: PrayerTimesRepository by lazy {
        PrayerTimesRepository(
            cache = apiCache,
            fallbackApi = HttpPrayerC04Api(),
            health = providerHealthRecorder,
            settings = settings
        )
    }
    val areaLookup: AreaLookupRepository by lazy {
        AreaLookupRepository(
            fallbackApi = HttpVanmasonAreaApi(),
            health = providerHealthRecorder,
            settings = settings
        )
    }
    val earthquakes: EarthquakeRepository by lazy { EarthquakeRepository(cache = apiCache) }
    val weather: WeatherRepository by lazy { WeatherRepository() }
    val regions: RegionRepository by lazy { RegionRepository() }
    val references: ReferenceRepository by lazy { ReferenceRepository(cache = apiCache) }
    val doas: DoaRepository by lazy { DoaRepository(cache = apiCache) }
    val schools: SchoolRepository by lazy {
        SchoolRepository(
            fallbackApi = HttpDevapiSchoolApi(),
            health = providerHealthRecorder,
            settings = settings
        )
    }
    val sundanese: SundaneseRepository by lazy { SundaneseRepository() }
    val tts: TtsRepository by lazy { TtsRepository() }
    val quran: QuranRepository by lazy {
        QuranRepository(
            api = HttpQuranApi(apiCache),
            fallbackApi = QuranFallbackApi(apiCache),
            cloudApi = HttpQuranCloudApi(apiCache),
            firebaseApi = HttpQuranFirebaseApi(apiCache),
            health = providerHealthRecorder,
            settings = settings
        )
    }
    val football: FootballRepository by lazy { FootballRepository() }
    val pesantren: PesantrenRepository by lazy { PesantrenRepository() }
    val jobManager: JobManager by lazy {
        JobManager(
            context = app,
            workManager = WorkManager.getInstance(app),
            jobDao = database.jobDao(),
            storage = storage
        )
    }
}

class HariMuApp :
    Application(),
    Configuration.Provider {
    lateinit var container: AppContainer
        private set

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setMinimumLoggingLevel(Log.INFO)
            .build()

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        appScope.launch {
            if (container.settings.current().autoCleanTemp) {
                container.storage.clearTempCache()
            }
            container.jobManager.recoverPendingJobs()
            // F-9/R-01: tugas unggah yang terjebak RUNNING karena proses mati
            // direset ke QUEUED agar dapat di-retry/dihapus lagi (A5-B01).
            container.uploadQueue.recoverStaleRunning()
            // F-12/C-15-A: tugas QUEUED lama dimigrasi ke WorkManager
            // (bukan drain-first); tugas baru dijadwalkan saat enqueue().
            container.uploadQueue.schedulePendingUploads()
            // G2-C: sinkronisasi widget layar utama (Glance) tiap 15 menit
            // + satu kali segera saat aplikasi mulai.
            WidgetSync.schedulePeriodic(this@HariMuApp)
            WidgetSync.request(this@HariMuApp)
        }
    }
}
