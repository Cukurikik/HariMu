package com.harimu.app

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.harimu.app.core.data.AppDatabase
import com.harimu.app.core.flashcards.FlashcardDeckEntity
import com.harimu.app.core.flashcards.FlashcardEntity
import java.io.File
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Test migrasi Room v7→v8 (G2-J, S-6): dua tabel baru (`flashcard_decks`,
 * `flashcards`) + tiga indeks, tanpa perubahan pada 10 tabel existing.
 *
 * Pola manual yang sama dengan NotesRoomMigrationTest (tanpa dependency
 * `room-testing`): skema v7 dibangun dari SQL MIGRATION_5_6 + MIGRATION_6_7
 * + 8 tabel legacy, lalu dimigrasi dengan MIGRATION_7_8.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class FlashcardsRoomMigrationTest {

    private fun buildLegacyV7(app: Context, dbName: String) {
        app.deleteDatabase(dbName)
        val legacyHelper = object : SQLiteOpenHelper(app, dbName, null, 7) {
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
                // Satu baris riwayat + satu catatan legacy — harus utuh setelah migrasi.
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
    fun migration7To8CreatesFlashcardTablesAndKeepsLegacyData() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_7_8_flashcards_test.db"
        buildLegacyV7(app, dbName)
        val migratedDb = Room.databaseBuilder(app, AppDatabase::class.java, dbName)
            .addMigrations(AppDatabase.MIGRATION_7_8, AppDatabase.MIGRATION_8_9)
            .build()
        try {
            assertEquals(
                listOf("index_flashcard_decks_updatedAt"),
                indexNames(migratedDb, "flashcard_decks")
            )
            assertEquals(
                listOf("index_flashcards_deckId_dueAt", "index_flashcards_dueAt"),
                indexNames(migratedDb, "flashcards")
            )
            // Data legacy utuh.
            val legacyHistory = migratedDb.historyDao().getAllOnce()
            assertEquals(1, legacyHistory.size)
            assertEquals("Legacy Tool", legacyHistory.first().toolTitle)
            assertEquals(1, migratedDb.notesDao().count())
            // DAO baru bisa dipakai setelah migrasi.
            val deckId = migratedDb.flashcardDecksDao().insert(
                FlashcardDeckEntity(name = "Migrasi", description = "", createdAt = 1000L, updatedAt = 1000L)
            )
            assertEquals(1, migratedDb.flashcardDecksDao().count())
            migratedDb.flashcardsDao().insert(
                FlashcardEntity(
                    deckId = deckId, front = "hola", back = "hello", cloze = null,
                    easeFactor = 2.5, intervalDays = 0, repetitions = 0, dueAt = 1000L,
                    lastReviewedAt = null, createdAt = 1000L, updatedAt = 1000L
                )
            )
            assertEquals(1, migratedDb.flashcardsDao().countByDeck(deckId))
        } finally {
            migratedDb.close()
            app.deleteDatabase(dbName)
        }
    }

    @Test
    fun schema8JsonMatchesMigratedDatabase() {
        val candidates = listOf(
            File("schemas/com.harimu.app.core.data.AppDatabase/8.json"),
            File("app/schemas/com.harimu.app.core.data.AppDatabase/8.json")
        )
        val schemaFile = candidates.firstOrNull { it.exists() }
        assertNotNull(
            "File skema 8.json tidak ditemukan di: ${candidates.map { it.path }} (cwd=${File(".").absolutePath})",
            schemaFile
        )
        val root = Json { ignoreUnknownKeys = true }
            .parseToJsonElement(schemaFile!!.readText(Charsets.UTF_8)).jsonObject
        val database = root["database"]!!.jsonObject
        assertEquals(8, database["version"]!!.jsonPrimitive.content.toInt())
        val entities = database["entities"]!!.jsonArray.map { it.jsonObject }
        assertEquals(
            listOf(
                "api_cache", "audio_projects", "favorites", "flashcard_decks",
                "flashcards", "history", "jobs", "notes", "provider_health",
                "todos", "vault_keys", "video_projects"
            ),
            entities.map { it["tableName"]!!.jsonPrimitive.content }.sorted()
        )
        val decks = entities.first { it["tableName"]!!.jsonPrimitive.content == "flashcard_decks" }
        assertEquals(
            listOf("id", "name", "description", "createdAt", "updatedAt"),
            decks["fields"]!!.jsonArray.map { it.jsonObject["columnName"]!!.jsonPrimitive.content }
        )
        assertEquals(
            listOf("index_flashcard_decks_updatedAt"),
            decks["indices"]!!.jsonArray.map { it.jsonObject["name"]!!.jsonPrimitive.content }.sorted()
        )
        val cards = entities.first { it["tableName"]!!.jsonPrimitive.content == "flashcards" }
        assertEquals(
            listOf(
                "id", "deckId", "front", "back", "cloze", "easeFactor",
                "intervalDays", "repetitions", "dueAt", "lastReviewedAt",
                "createdAt", "updatedAt"
            ),
            cards["fields"]!!.jsonArray.map { it.jsonObject["columnName"]!!.jsonPrimitive.content }
        )
        assertEquals(
            listOf("index_flashcards_deckId_dueAt", "index_flashcards_dueAt"),
            cards["indices"]!!.jsonArray.map { it.jsonObject["name"]!!.jsonPrimitive.content }.sorted()
        )
    }

    @Test
    fun freshDatabaseVersion8CreatesFlashcardTablesAndIndices() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(app, AppDatabase::class.java).build()
        try {
            assertEquals(
                listOf("index_flashcard_decks_updatedAt"),
                indexNames(db, "flashcard_decks")
            )
            assertEquals(
                listOf("index_flashcards_deckId_dueAt", "index_flashcards_dueAt"),
                indexNames(db, "flashcards")
            )
            val deckId = db.flashcardDecksDao().insert(
                FlashcardDeckEntity(name = "Fresh", description = "", createdAt = 1000L, updatedAt = 1000L)
            )
            assertEquals(1, db.flashcardDecksDao().count())
            db.flashcardsDao().insert(
                FlashcardEntity(
                    deckId = deckId, front = "hola", back = "hello", cloze = null,
                    easeFactor = 2.5, intervalDays = 0, repetitions = 0, dueAt = 1000L,
                    lastReviewedAt = null, createdAt = 1000L, updatedAt = 1000L
                )
            )
            assertEquals(1, db.flashcardsDao().countByDeck(deckId))
        } finally {
            db.close()
        }
    }
}
