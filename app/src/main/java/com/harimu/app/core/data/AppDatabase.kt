package com.harimu.app.core.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        HistoryEntity::class,
        FavoriteEntity::class,
        VaultKeyEntity::class,
        JobEntity::class,
        VideoProjectEntity::class,
        AudioProjectEntity::class,
        ApiCacheEntity::class,
        ProviderHealthEntity::class
    ],
    version = 6,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun historyDao(): HistoryDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun vaultKeyDao(): VaultKeyDao
    abstract fun jobDao(): JobDao
    abstract fun videoProjectDao(): VideoProjectDao
    abstract fun audioProjectDao(): AudioProjectDao
    abstract fun apiCacheDao(): ApiCacheDao
    abstract fun providerHealthDao(): ProviderHealthDao

    companion object {
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE history ADD COLUMN jobId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE history ADD COLUMN outputsJson TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE history ADD COLUMN textOutput TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE history ADD COLUMN errorMessage TEXT NOT NULL DEFAULT ''")

                db.execSQL("ALTER TABLE jobs ADD COLUMN isEnglish INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE jobs ADD COLUMN executionMode TEXT NOT NULL DEFAULT 'WORKER'")
                db.execSQL("ALTER TABLE jobs ADD COLUMN inputJson TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE jobs ADD COLUMN inputSummary TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE jobs ADD COLUMN outputsJson TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE jobs ADD COLUMN textOutput TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE jobs ADD COLUMN isRetryable INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE jobs ADD COLUMN startedAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE jobs ADD COLUMN completedAt INTEGER NOT NULL DEFAULT 0")
            }
        }

        /**
         * Migrasi 5→6 (F-5, C-05/C-11): aditif saja — dua tabel baru, tanpa
         * perubahan pada 6 tabel existing, jadi risiko kehilangan data nol.
         *
         * Catatan penyimpangan dari SQL di `06-API-ARCHITECTURE.md` §7.3:
         * SQL dokumen memakai `DEFAULT 0`/`DEFAULT ''` pada kolom
         * `provider_health`, tetapi Room tidak menghasilkan klausa DEFAULT
         * dari nilai default Kotlin — validasi skema Room membandingkan
         * `defaultValue` dan akan menolak migrasi yang membuat tabel dengan
         * DEFAULT berbeda dari entitas. SQL di sini sama persis dengan
         * skema yang dihasilkan Room dari [ApiCacheEntity] /
         * [ProviderHealthEntity] (dibuktikan uji migrasi + `6.json`).
         */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `api_cache` (" +
                        "`key` TEXT NOT NULL, " +
                        "`functionId` TEXT NOT NULL, " +
                        "`providerId` TEXT NOT NULL, " +
                        "`responseJson` TEXT NOT NULL, " +
                        "`fetchedAt` INTEGER NOT NULL, " +
                        "`expiresAt` INTEGER NOT NULL, " +
                        "`etag` TEXT, PRIMARY KEY(`key`))"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_api_cache_functionId` ON `api_cache` (`functionId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_api_cache_expiresAt` ON `api_cache` (`expiresAt`)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `provider_health` (" +
                        "`providerId` TEXT NOT NULL, " +
                        "`functionId` TEXT NOT NULL, " +
                        "`lastSuccessAt` INTEGER NOT NULL, " +
                        "`lastFailureAt` INTEGER NOT NULL, " +
                        "`lastFailureKind` TEXT NOT NULL, " +
                        "`consecutiveFailures` INTEGER NOT NULL, " +
                        "`totalSuccess` INTEGER NOT NULL, " +
                        "`totalFailure` INTEGER NOT NULL, " +
                        "`updatedAt` INTEGER NOT NULL, PRIMARY KEY(`providerId`))"
                )
            }
        }

        fun create(context: Context): AppDatabase = Room.databaseBuilder(
            context.applicationContext,
            AppDatabase::class.java,
            "harimu.db"
        )
            .addMigrations(MIGRATION_4_5, MIGRATION_5_6)
            // Hanya downgrade yang boleh destruktif. Upgrade versi skema WAJIB punya
            // Migration eksplisit (lihat docs/DECISIONS.md §18) supaya riwayat, favorit,
            // kunci vault, dan proyek tidak pernah terhapus diam-diam.
            .fallbackToDestructiveMigrationOnDowngrade()
            .build()
    }
}
