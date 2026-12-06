package com.harimu.app

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.harimu.app.core.data.ApiCacheEntity
import com.harimu.app.core.data.AppDatabase
import com.harimu.app.core.data.ProviderHealthEntity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Test migrasi Room 5→6 (F-5) tanpa dependency `room-testing` baru: skema v5
 * dibangun manual dari `app/schemas/.../5.json`, lalu dibuka dengan Room +
 * `MIGRATION_5_6`. Memverifikasi tabel baru ada, data existing utuh, dan DAO
 * baru bisa dipakai.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class Phase7RoomMigrationTest {

    @Test
    fun migration5To6CreatesNewTablesAndPreservesLegacyRows() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_5_6_test.db"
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
                sqlite.execSQL(
                    "INSERT INTO `history` (`toolId`, `toolTitle`, `groupName`, `outputPath`, `outputName`, `mimeType`, `fileSizeBytes`, `summary`, `success`, `createdAt`, `jobId`, `outputsJson`, `textOutput`, `errorMessage`) VALUES ('IMG-02', 'Smart Resizer', 'IMAGE', '/tmp/out.png', 'out.png', 'image/png', 1024, 'Resized 50%', 1, 1000, '', '[]', '', '')"
                )
                sqlite.execSQL(
                    "INSERT INTO `jobs` (`jobId`, `workRequestId`, `toolId`, `toolTitle`, `groupName`, `isDummy`, `status`, `progressPercent`, `progressMessage`, `outputPath`, `outputMime`, `summary`, `errorMessage`, `createdAt`, `updatedAt`, `isEnglish`, `executionMode`, `inputJson`, `inputSummary`, `outputsJson`, `textOutput`, `isRetryable`, `startedAt`, `completedAt`) VALUES ('legacy-job-1', '', 'VID-01', 'Trim Video', 'VIDEO', 0, 'SUCCEEDED', 100, 'Selesai', '/tmp/trim.mp4', 'video/mp4', 'Trim ok', '', 1000, 2000, 0, 'WORKER', '{}', 'video', '[]', '', 0, 0, 0)"
                )
            }

            override fun onUpgrade(sqlite: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        legacyHelper.writableDatabase.close()

        val migratedDb = Room.databaseBuilder(app, AppDatabase::class.java, dbName)
            .addMigrations(
                AppDatabase.MIGRATION_5_6,
                AppDatabase.MIGRATION_6_7,
                AppDatabase.MIGRATION_7_8,
                AppDatabase.MIGRATION_8_9
            )
            .build()
        try {
            // Data existing utuh.
            val histories = migratedDb.historyDao().getAllOnce()
            assertEquals(1, histories.size)
            assertEquals("IMG-02", histories.first().toolId)
            val legacyJob = migratedDb.jobDao().getById("legacy-job-1")
            assertNotNull(legacyJob)
            assertEquals("VID-01", legacyJob!!.toolId)

            // Tabel baru bisa dipakai.
            assertEquals(0, migratedDb.apiCacheDao().count())
            migratedDb.apiCacheDao().put(
                ApiCacheEntity(
                    key = "fn:abc123",
                    functionId = "fn",
                    providerId = "prov",
                    responseJson = "{}",
                    fetchedAt = 1000L,
                    expiresAt = 2000L,
                    etag = "v1"
                )
            )
            val cached = migratedDb.apiCacheDao().getByKey("fn:abc123")
            assertNotNull(cached)
            assertEquals("prov", cached!!.providerId)
            assertEquals("v1", cached.etag)
            assertEquals(1, migratedDb.apiCacheDao().count())
            assertEquals(2L, migratedDb.apiCacheDao().totalBytes())
            assertEquals(0, migratedDb.apiCacheDao().deleteExpired(1500L))
            assertEquals(1, migratedDb.apiCacheDao().deleteExpired(2500L))
            assertNull(migratedDb.apiCacheDao().getByKey("fn:abc123"))

            assertNull(migratedDb.providerHealthDao().getById("prov"))
            migratedDb.providerHealthDao().upsert(
                ProviderHealthEntity(
                    providerId = "prov",
                    functionId = "fn",
                    lastSuccessAt = 1000L,
                    totalSuccess = 3,
                    updatedAt = 1000L
                )
            )
            val health = migratedDb.providerHealthDao().getById("prov")
            assertNotNull(health)
            assertEquals(3, health!!.totalSuccess)
            assertEquals(1, migratedDb.providerHealthDao().getAll().size)
        } finally {
            migratedDb.close()
            app.deleteDatabase(dbName)
        }
    }
}
