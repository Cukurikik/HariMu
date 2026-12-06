package com.harimu.app.core.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.harimu.app.core.finance.FinanceCategoryDao
import com.harimu.app.core.finance.FinanceCategoryEntity
import com.harimu.app.core.finance.FinanceTransactionDao
import com.harimu.app.core.finance.FinanceTransactionEntity
import com.harimu.app.core.flashcards.FlashcardDeckEntity
import com.harimu.app.core.flashcards.FlashcardDecksDao
import com.harimu.app.core.flashcards.FlashcardEntity
import com.harimu.app.core.flashcards.FlashcardsDao
import com.harimu.app.core.notes.NoteEntity
import com.harimu.app.core.notes.NotesDao
import com.harimu.app.core.notes.TodoEntity
import com.harimu.app.core.notes.TodosDao

@Database(
    entities = [
        HistoryEntity::class,
        FavoriteEntity::class,
        VaultKeyEntity::class,
        JobEntity::class,
        VideoProjectEntity::class,
        AudioProjectEntity::class,
        ApiCacheEntity::class,
        ProviderHealthEntity::class,
        NoteEntity::class,
        TodoEntity::class,
        FlashcardDeckEntity::class,
        FlashcardEntity::class,
        FinanceCategoryEntity::class,
        FinanceTransactionEntity::class
    ],
    version = 9,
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
    abstract fun notesDao(): NotesDao
    abstract fun todosDao(): TodosDao
    abstract fun flashcardDecksDao(): FlashcardDecksDao
    abstract fun flashcardsDao(): FlashcardsDao
    abstract fun financeCategoryDao(): FinanceCategoryDao
    abstract fun financeTransactionDao(): FinanceTransactionDao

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

        /**
         * Migrasi 6→7 (G2-I, S-2): aditif saja — dua tabel baru (`notes`,
         * `todos`) + tiga indeks, tanpa perubahan pada 8 tabel existing, jadi
         * risiko kehilangan data nol.
         *
         * SQL di sini sama persis dengan skema yang dihasilkan Room dari
         * [NoteEntity] / [TodoEntity] (dibuktikan uji migrasi + `7.json`):
         * Room tidak menghasilkan klausa DEFAULT dari nilai default Kotlin,
         * jadi kolom dibuat tanpa DEFAULT; indeks bernama
         * `index_<tabel>_<kolom>_<kolom>` sesuai konvensi Room.
         */
        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `notes` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`title` TEXT NOT NULL, " +
                        "`body` TEXT NOT NULL, " +
                        "`pinned` INTEGER NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL, " +
                        "`updatedAt` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_notes_pinned_updatedAt` " +
                        "ON `notes` (`pinned`, `updatedAt`)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `todos` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`title` TEXT NOT NULL, " +
                        "`detail` TEXT NOT NULL, " +
                        "`dueAt` INTEGER, " +
                        "`remind` INTEGER NOT NULL, " +
                        "`done` INTEGER NOT NULL, " +
                        "`priority` INTEGER NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL, " +
                        "`updatedAt` INTEGER NOT NULL, " +
                        "`completedAt` INTEGER)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_todos_done_dueAt` " +
                        "ON `todos` (`done`, `dueAt`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_todos_createdAt` " +
                        "ON `todos` (`createdAt`)"
                )
            }
        }

        /**
         * Migrasi 7→8 (G2-J, S-6): aditif saja — dua tabel baru
         * (`flashcard_decks`, `flashcards`) + tiga indeks, tanpa perubahan
         * pada 10 tabel existing, jadi risiko kehilangan data nol.
         *
         * SQL di sini sama persis dengan skema yang dihasilkan Room dari
         * [FlashcardDeckEntity] / [FlashcardEntity] (dibuktikan uji migrasi
         * + `8.json`): Room tidak menghasilkan klausa DEFAULT dari nilai
         * default Kotlin, jadi kolom dibuat tanpa DEFAULT; `easeFactor`
         * REAL (Double Kotlin); indeks bernama
         * `index_<tabel>_<kolom>_<kolom>` sesuai konvensi Room.
         */
        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `flashcard_decks` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`description` TEXT NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL, " +
                        "`updatedAt` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_flashcard_decks_updatedAt` " +
                        "ON `flashcard_decks` (`updatedAt`)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `flashcards` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`deckId` INTEGER NOT NULL, " +
                        "`front` TEXT NOT NULL, " +
                        "`back` TEXT NOT NULL, " +
                        "`cloze` TEXT, " +
                        "`easeFactor` REAL NOT NULL, " +
                        "`intervalDays` INTEGER NOT NULL, " +
                        "`repetitions` INTEGER NOT NULL, " +
                        "`dueAt` INTEGER NOT NULL, " +
                        "`lastReviewedAt` INTEGER, " +
                        "`createdAt` INTEGER NOT NULL, " +
                        "`updatedAt` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_flashcards_deckId_dueAt` " +
                        "ON `flashcards` (`deckId`, `dueAt`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_flashcards_dueAt` " +
                        "ON `flashcards` (`dueAt`)"
                )
            }
        }

        /**
         * Migrasi 8→9 (G3-A, S-7): aditif saja — dua tabel baru
         * (`finance_categories`, `finance_transactions`) + tiga indeks, tanpa
         * perubahan pada 12 tabel existing, jadi risiko kehilangan data nol.
         *
         * SQL di sini sama persis dengan skema yang dihasilkan Room dari
         * [FinanceCategoryEntity] / [FinanceTransactionEntity] (dibuktikan uji
         * migrasi + `9.json`): Room tidak menghasilkan klausa DEFAULT dari
         * nilai default Kotlin, jadi kolom dibuat tanpa DEFAULT; indeks
         * bernama `index_<tabel>_<kolom>_<kolom>` sesuai konvensi Room;
         * indeks unik nama kategori memakai `CREATE UNIQUE INDEX`.
         */
        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `finance_categories` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`budgetLimitMinor` INTEGER NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL, " +
                        "`updatedAt` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_finance_categories_name` " +
                        "ON `finance_categories` (`name`)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `finance_transactions` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`type` TEXT NOT NULL, " +
                        "`amountMinor` INTEGER NOT NULL, " +
                        "`currency` TEXT NOT NULL, " +
                        "`categoryId` INTEGER NOT NULL, " +
                        "`description` TEXT NOT NULL, " +
                        "`occurredAt` INTEGER NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL, " +
                        "`updatedAt` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_finance_transactions_categoryId_occurredAt` " +
                        "ON `finance_transactions` (`categoryId`, `occurredAt`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_finance_transactions_occurredAt` " +
                        "ON `finance_transactions` (`occurredAt`)"
                )
            }
        }

        fun create(context: Context): AppDatabase = Room.databaseBuilder(
            context.applicationContext,
            AppDatabase::class.java,
            "harimu.db"
        )
            .addMigrations(MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9)
            // Hanya downgrade yang boleh destruktif. Upgrade versi skema WAJIB punya
            // Migration eksplisit (lihat docs/DECISIONS.md §18) supaya riwayat, favorit,
            // kunci vault, dan proyek tidak pernah terhapus diam-diam.
            .fallbackToDestructiveMigrationOnDowngrade()
            .build()
    }
}
