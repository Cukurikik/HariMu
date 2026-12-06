package com.harimu.app

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.harimu.app.core.data.AppDatabase
import com.harimu.app.core.finance.FinanceCategoryEntity
import com.harimu.app.core.finance.FinanceTransactionEntity
import com.harimu.app.core.finance.FinanceType
import java.io.File
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Test migrasi Room v8→v9 (G3-A, S-7): dua tabel baru
 * (`finance_categories`, `finance_transactions`) + tiga indeks, tanpa
 * perubahan pada 12 tabel existing.
 *
 * Pola manual yang sama dengan FlashcardsRoomMigrationTest (tanpa dependency
 * `room-testing`): skema v8 dibangun dari SQL MIGRATION_5_6 + MIGRATION_6_7
 * + MIGRATION_7_8 + 10 tabel legacy, lalu dimigrasi dengan MIGRATION_8_9.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class FinanceRoomMigrationTest {

    private fun buildLegacyV8(app: Context, dbName: String) {
        app.deleteDatabase(dbName)
        val legacyHelper = object : SQLiteOpenHelper(app, dbName, null, 8) {
            override fun onCreate(sqlite: SQLiteDatabase) {
                sqlite.execSQL(
                    "CREATE TABLE IF NOT EXISTS `history` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `toolId` TEXT NOT NULL, `toolTitle` TEXT NOT NULL, `groupName` TEXT NOT NULL, `outputPath` TEXT NOT NULL, `outputName` TEXT NOT NULL, `mimeType` TEXT NOT NULL, `fileSizeBytes` INTEGER NOT NULL, `summary` TEXT NOT NULL, `success` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `jobId` TEXT NOT NULL, `outputsJson` TEXT NOT NULL, `textOutput` TEXT NOT NULL, `errorMessage` TEXT NOT NULL)"
                )
                sqlite.execSQL(
                    "CREATE TABLE IF NOT EXISTS `favorites` (`toolId` TEXT NOT NULL, `addedAt` INTEGER NOT NULL, PRIMARY KEY(`toolId`))"
                )
                sqlite.execSQL(
                    "CREATE TABLE IF NOT EXISTS `vault_keys` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `alias` TEXT NOT NULL, `algorithm` TEXT NOT NULL, `keySizeBits` INTEGER NOT NULL, `publicKeyPem` TEXT NOT NULL, `privateKeyPem` TEXT NOT NULL, `fingerprintSha256` TEXT NOT NULL, `keystoreBacked` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL)"
                )
                sqlite.execSQL(
                    "CREATE TABLE IF NOT EXISTS `jobs` (`jobId` TEXT NOT NULL, `workRequestId` TEXT NOT NULL, `toolId` TEXT NOT NULL, `toolTitle` TEXT NOT NULL, `groupName` TEXT NOT NULL, `isDummy` INTEGER NOT NULL, `status` TEXT NOT NULL, `progressPercent` INTEGER NOT NULL, `progressMessage` TEXT NOT NULL, `outputPath` TEXT NOT NULL, `outputMime` TEXT NOT NULL, `summary` TEXT NOT NULL, `errorMessage` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `isEnglish` INTEGER NOT NULL, `executionMode` TEXT NOT NULL, `inputJson` TEXT NOT NULL, `inputSummary` TEXT NOT NULL, `outputsJson` TEXT NOT NULL, `textOutput` TEXT NOT NULL, `isRetryable` INTEGER NOT NULL, `startedAt` INTEGER NOT NULL, `completedAt` INTEGER NOT NULL, PRIMARY KEY(`jobId`))"
                )
                sqlite.execSQL(
                    "CREATE TABLE IF NOT EXISTS `video_projects` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `clipsJson` TEXT NOT NULL, `outputResolution` TEXT NOT NULL, `lastExportPath` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                )
                sqlite.execSQL(
                    "CREATE TABLE IF NOT EXISTS `audio_projects` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `tracksJson` TEXT NOT NULL, `masterVolume` REAL NOT NULL, `lastExportPath` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                )
                // Tabel v6 (salinan SQL MIGRATION_5_6).
                sqlite.execSQL(
                    "CREATE TABLE IF NOT EXISTS `api_cache` (" +
                        "`key` TEXT NOT NULL, " +
                        "`functionId` TEXT NOT NULL, " +
                        "`providerId` TEXT NOT NULL, " +
                        "`responseJson` TEXT NOT NULL, " +
                        "`fetchedAt` INTEGER NOT NULL, " +
                        "`expiresAt` INTEGER NOT NULL, " +
                        "`etag` TEXT, PRIMARY KEY(`key`))"
                )
                sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_api_cache_functionId` ON `api_cache` (`functionId`)")
                sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_api_cache_expiresAt` ON `api_cache` (`expiresAt`)")
                sqlite.execSQL(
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
                // Tabel v7 (salinan SQL MIGRATION_6_7).
                sqlite.execSQL(
                    "CREATE TABLE IF NOT EXISTS `notes` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`title` TEXT NOT NULL, " +
                        "`body` TEXT NOT NULL, " +
                        "`pinned` INTEGER NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL, " +
                        "`updatedAt` INTEGER NOT NULL)"
                )
                sqlite.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_notes_pinned_updatedAt` " +
                        "ON `notes` (`pinned`, `updatedAt`)"
                )
                sqlite.execSQL(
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
                sqlite.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_todos_done_dueAt` " +
                        "ON `todos` (`done`, `dueAt`)"
                )
                sqlite.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_todos_createdAt` " +
                        "ON `todos` (`createdAt`)"
                )
                // Tabel v8 (salinan SQL MIGRATION_7_8).
                sqlite.execSQL(
                    "CREATE TABLE IF NOT EXISTS `flashcard_decks` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`description` TEXT NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL, " +
                        "`updatedAt` INTEGER NOT NULL)"
                )
                sqlite.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_flashcard_decks_updatedAt` " +
                        "ON `flashcard_decks` (`updatedAt`)"
                )
                sqlite.execSQL(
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
                sqlite.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_flashcards_deckId_dueAt` " +
                        "ON `flashcards` (`deckId`, `dueAt`)"
                )
                sqlite.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_flashcards_dueAt` " +
                        "ON `flashcards` (`dueAt`)"
                )
                // Satu baris riwayat + satu catatan + satu deck legacy — harus utuh.
                sqlite.execSQL(
                    "INSERT INTO `history` (`toolId`, `toolTitle`, `groupName`, `outputPath`, " +
                        "`outputName`, `mimeType`, `fileSizeBytes`, `summary`, `success`, " +
                        "`createdAt`, `jobId`, `outputsJson`, `textOutput`, `errorMessage`) " +
                        "VALUES ('CORE-01', 'Legacy Tool', 'CORE', '/tmp/x.txt', 'x.txt', " +
                        "'text/plain', 42, 'ok', 1, 1700000000000, 'job-legacy', '[]', '', '')"
                )
                sqlite.execSQL(
                    "INSERT INTO `notes` (`title`, `body`, `pinned`, `createdAt`, `updatedAt`) " +
                        "VALUES ('Legacy Note', 'isi', 0, 1700000000000, 1700000000000)"
                )
                sqlite.execSQL(
                    "INSERT INTO `flashcard_decks` (`name`, `description`, `createdAt`, `updatedAt`) " +
                        "VALUES ('Legacy Deck', '', 1700000000000, 1700000000000)"
                )
            }

            override fun onUpgrade(sqlite: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        legacyHelper.writableDatabase.close()
    }

    private fun indexNames(db: AppDatabase, table: String): List<String> {
        val cursor = db.openHelper.readableDatabase.query(
            "SELECT name FROM sqlite_master WHERE type = 'index' AND tbl_name = ? " +
                "AND name NOT LIKE 'sqlite_autoindex%'",
            arrayOf<Any?>(table)
        )
        return cursor.use {
            val names = mutableListOf<String>()
            while (it.moveToNext()) names.add(it.getString(0))
            names.sorted()
        }
    }

    @Test
    fun migration8To9CreatesFinanceTablesAndKeepsLegacyData() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_8_9_finance_test.db"
        buildLegacyV8(app, dbName)
        val migratedDb = Room.databaseBuilder(app, AppDatabase::class.java, dbName)
            .addMigrations(AppDatabase.MIGRATION_8_9)
            .build()
        try {
            assertEquals(
                listOf("index_finance_categories_name"),
                indexNames(migratedDb, "finance_categories")
            )
            assertEquals(
                listOf("index_finance_transactions_categoryId_occurredAt", "index_finance_transactions_occurredAt"),
                indexNames(migratedDb, "finance_transactions")
            )
            // Data legacy utuh.
            val legacyHistory = migratedDb.historyDao().getAllOnce()
            assertEquals(1, legacyHistory.size)
            assertEquals("Legacy Tool", legacyHistory.first().toolTitle)
            assertEquals(1, migratedDb.notesDao().count())
            assertEquals(1, migratedDb.flashcardDecksDao().count())
            // DAO baru bisa dipakai setelah migrasi.
            val categoryId = migratedDb.financeCategoryDao().insert(
                FinanceCategoryEntity(
                    name = "Migrasi",
                    budgetLimitMinor = 100_000,
                    createdAt = 1000L,
                    updatedAt = 1000L
                )
            )
            assertEquals(1, migratedDb.financeCategoryDao().count())
            migratedDb.financeTransactionDao().insert(
                FinanceTransactionEntity(
                    type = FinanceType.EXPENSE.code,
                    amountMinor = 45_000,
                    currency = "IDR",
                    categoryId = categoryId,
                    description = "Makan siang",
                    occurredAt = 1000L,
                    createdAt = 1000L,
                    updatedAt = 1000L
                )
            )
            assertEquals(1, migratedDb.financeTransactionDao().countByCategory(categoryId))
            // Indeks unik nama kategori: nama ganda ditolak SQLite.
            try {
                migratedDb.financeCategoryDao().insert(
                    FinanceCategoryEntity(name = "Migrasi", createdAt = 1000L, updatedAt = 1000L)
                )
                throw AssertionError("seharusnya melempar SQLiteConstraintException")
            } catch (expected: SQLiteConstraintException) {
                assertTrue(expected.message!!.contains("UNIQUE"))
            }
        } finally {
            migratedDb.close()
            app.deleteDatabase(dbName)
        }
    }

    @Test
    fun schema9JsonMatchesMigratedDatabase() {
        val candidates = listOf(
            File("schemas/com.harimu.app.core.data.AppDatabase/9.json"),
            File("app/schemas/com.harimu.app.core.data.AppDatabase/9.json")
        )
        val schemaFile = candidates.firstOrNull { it.exists() }
        assertNotNull(
            "File skema 9.json tidak ditemukan di: ${candidates.map { it.path }} (cwd=${File(".").absolutePath})",
            schemaFile
        )
        val root = Json { ignoreUnknownKeys = true }
            .parseToJsonElement(schemaFile!!.readText(Charsets.UTF_8)).jsonObject
        val database = root["database"]!!.jsonObject
        assertEquals(9, database["version"]!!.jsonPrimitive.content.toInt())
        val entities = database["entities"]!!.jsonArray.map { it.jsonObject }
        assertEquals(
            listOf(
                "api_cache", "audio_projects", "favorites", "finance_categories",
                "finance_transactions", "flashcard_decks", "flashcards", "history",
                "jobs", "notes", "provider_health", "todos", "vault_keys",
                "video_projects"
            ),
            entities.map { it["tableName"]!!.jsonPrimitive.content }.sorted()
        )
        val categories = entities.first { it["tableName"]!!.jsonPrimitive.content == "finance_categories" }
        assertEquals(
            listOf("id", "name", "budgetLimitMinor", "createdAt", "updatedAt"),
            categories["fields"]!!.jsonArray.map { it.jsonObject["columnName"]!!.jsonPrimitive.content }
        )
        assertEquals(
            listOf("index_finance_categories_name"),
            categories["indices"]!!.jsonArray.map { it.jsonObject["name"]!!.jsonPrimitive.content }.sorted()
        )
        assertEquals(
            true,
            categories["indices"]!!.jsonArray.first().jsonObject["unique"]!!.jsonPrimitive.content.toBoolean()
        )
        val transactions = entities.first { it["tableName"]!!.jsonPrimitive.content == "finance_transactions" }
        assertEquals(
            listOf(
                "id", "type", "amountMinor", "currency", "categoryId",
                "description", "occurredAt", "createdAt", "updatedAt"
            ),
            transactions["fields"]!!.jsonArray.map { it.jsonObject["columnName"]!!.jsonPrimitive.content }
        )
        assertEquals(
            listOf("index_finance_transactions_categoryId_occurredAt", "index_finance_transactions_occurredAt"),
            transactions["indices"]!!.jsonArray.map { it.jsonObject["name"]!!.jsonPrimitive.content }.sorted()
        )
    }

    @Test
    fun freshDatabaseVersion9CreatesFinanceTablesAndIndices() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(app, AppDatabase::class.java).build()
        try {
            assertEquals(
                listOf("index_finance_categories_name"),
                indexNames(db, "finance_categories")
            )
            assertEquals(
                listOf("index_finance_transactions_categoryId_occurredAt", "index_finance_transactions_occurredAt"),
                indexNames(db, "finance_transactions")
            )
            val categoryId = db.financeCategoryDao().insert(
                FinanceCategoryEntity(name = "Fresh", budgetLimitMinor = 0, createdAt = 1000L, updatedAt = 1000L)
            )
            assertEquals(1, db.financeCategoryDao().count())
            db.financeTransactionDao().insert(
                FinanceTransactionEntity(
                    type = FinanceType.INCOME.code,
                    amountMinor = 2_000_000,
                    currency = "IDR",
                    categoryId = categoryId,
                    description = "Gaji",
                    occurredAt = 1000L,
                    createdAt = 1000L,
                    updatedAt = 1000L
                )
            )
            assertEquals(1, db.financeTransactionDao().countByCategory(categoryId))
            assertEquals(2_000_000L, db.financeTransactionDao().sumByTypeAndMonth("INCOME", 0, 2000L))
        } finally {
            db.close()
        }
    }
}
