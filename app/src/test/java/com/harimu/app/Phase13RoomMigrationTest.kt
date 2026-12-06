package com.harimu.app

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.harimu.app.core.data.ApiCacheEntity
import com.harimu.app.core.data.AppDatabase
import com.harimu.app.core.data.ProviderHealthEntity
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
 * Penguatan test migrasi Room v6 (Fase 13, item 2 — wajib Gate G-5).
 *
 * `Phase7RoomMigrationTest` sudah membuktikan tabel baru terbentuk, data
 * legacy utuh, dan DAO baru bisa dipakai. Yang belum diasert di sana:
 *
 * - indeks `index_api_cache_functionId` / `index_api_cache_expiresAt`
 *   benar-benar terbentuk setelah migrasi (bukan hanya dideklarasikan
 *   di entitas);
 * - isi file `app/schemas/.../6.json` cocok dengan skema yang dimigrasi
 *   (versi 6, 8 entitas, kolom + indeks `api_cache`/`provider_health`);
 * - pembuatan baru v6 (bukan migrasi) juga membentuk tabel + indeks.
 *
 * Tanpa dependency `room-testing` baru — pola manual yang sama dengan
 * Fase 7 (skema v5 dibangun dari `5.json`).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class Phase13RoomMigrationTest {

    private fun buildLegacyV5(app: Context, dbName: String) {
        app.deleteDatabase(dbName)
        val legacyHelper = object : SQLiteOpenHelper(app, dbName, null, 5) {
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
            }

            override fun onUpgrade(sqlite: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        legacyHelper.writableDatabase.close()
    }

    /**
     * Nama indeks yang DIDEKLARASIKAN Room pada sebuah tabel. `sqlite_autoindex%`
     * dikecualikan: SQLite membuat autoindex internal untuk PRIMARY KEY TEXT
     * (`ApiCacheEntity.key`) — bukan indeks yang dideklarasikan entitas, jadi
     * bukan bagian dari yang diuji di sini.
     */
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
    fun migration5To6CreatesDeclaredIndices() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_5_6_indices_test.db"
        buildLegacyV5(app, dbName)
        val migratedDb = Room.databaseBuilder(app, AppDatabase::class.java, dbName)
            .addMigrations(
                AppDatabase.MIGRATION_5_6,
                AppDatabase.MIGRATION_6_7,
                AppDatabase.MIGRATION_7_8,
                AppDatabase.MIGRATION_8_9
            )
            .build()
        try {
            assertEquals(
                listOf("index_api_cache_expiresAt", "index_api_cache_functionId"),
                indexNames(migratedDb, "api_cache")
            )
            assertEquals(emptyList<String>(), indexNames(migratedDb, "provider_health"))
            // DAO baru tetap bisa dipakai setelah migrasi.
            migratedDb.apiCacheDao().put(
                ApiCacheEntity(
                    key = "fn:idx1",
                    functionId = "fn",
                    providerId = "prov",
                    responseJson = "{}",
                    fetchedAt = 1000L,
                    expiresAt = 2000L
                )
            )
            assertEquals(1, migratedDb.apiCacheDao().count())
        } finally {
            migratedDb.close()
            app.deleteDatabase(dbName)
        }
    }

    @Test
    fun schema6JsonMatchesMigratedDatabase() {
        val candidates = listOf(
            File("schemas/com.harimu.app.core.data.AppDatabase/6.json"),
            File("app/schemas/com.harimu.app.core.data.AppDatabase/6.json")
        )
        val schemaFile = candidates.firstOrNull { it.exists() }
        assertNotNull(
            "File skema 6.json tidak ditemukan di: ${candidates.map { it.path }} (cwd=${File(".").absolutePath})",
            schemaFile
        )
        val root = Json { ignoreUnknownKeys = true }
            .parseToJsonElement(schemaFile!!.readText(Charsets.UTF_8)).jsonObject
        val database = root["database"]!!.jsonObject
        assertEquals(6, database["version"]!!.jsonPrimitive.content.toInt())
        val entities = database["entities"]!!.jsonArray.map { it.jsonObject }
        assertEquals(
            listOf(
                "api_cache",
                "audio_projects",
                "favorites",
                "history",
                "jobs",
                "provider_health",
                "vault_keys",
                "video_projects"
            ),
            entities.map { it["tableName"]!!.jsonPrimitive.content }.sorted()
        )
        val apiCache = entities.first { it["tableName"]!!.jsonPrimitive.content == "api_cache" }
        assertEquals(
            listOf("key", "functionId", "providerId", "responseJson", "fetchedAt", "expiresAt", "etag"),
            apiCache["fields"]!!.jsonArray.map { it.jsonObject["columnName"]!!.jsonPrimitive.content }
        )
        assertEquals(
            listOf("index_api_cache_expiresAt", "index_api_cache_functionId"),
            apiCache["indices"]!!.jsonArray.map { it.jsonObject["name"]!!.jsonPrimitive.content }.sorted()
        )
        val health = entities.first { it["tableName"]!!.jsonPrimitive.content == "provider_health" }
        assertEquals(
            listOf(
                "providerId", "functionId", "lastSuccessAt", "lastFailureAt",
                "lastFailureKind", "consecutiveFailures", "totalSuccess", "totalFailure", "updatedAt"
            ),
            health["fields"]!!.jsonArray.map { it.jsonObject["columnName"]!!.jsonPrimitive.content }
        )
        // Room menghilangkan key "indices" (bukan array kosong) untuk entitas
        // tanpa indeks — key yang absen berarti "tidak ada indeks".
        assertTrue((health["indices"]?.jsonArray?.isEmpty() ?: true))
    }

    @Test
    fun freshDatabaseVersion6CreatesCacheTablesAndIndices() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(app, AppDatabase::class.java).build()
        try {
            assertEquals(
                listOf("index_api_cache_expiresAt", "index_api_cache_functionId"),
                indexNames(db, "api_cache")
            )
            db.apiCacheDao().put(
                ApiCacheEntity(
                    key = "fn:fresh1",
                    functionId = "fn",
                    providerId = "prov",
                    responseJson = "{}",
                    fetchedAt = 1000L,
                    expiresAt = 2000L
                )
            )
            assertEquals(1, db.apiCacheDao().count())
            db.providerHealthDao().upsert(
                ProviderHealthEntity(
                    providerId = "prov",
                    functionId = "fn",
                    lastSuccessAt = 1000L,
                    totalSuccess = 1,
                    updatedAt = 1000L
                )
            )
            assertEquals(1, db.providerHealthDao().getAll().size)
        } finally {
            db.close()
        }
    }
}
