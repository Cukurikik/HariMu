package com.harimu.app.core.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "history")
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val toolId: String,
    val toolTitle: String,
    val groupName: String,
    val outputPath: String,
    val outputName: String,
    val mimeType: String,
    val fileSizeBytes: Long,
    val summary: String,
    val success: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val jobId: String = "",
    val outputsJson: String = "",
    val textOutput: String = "",
    val errorMessage: String = ""
)

@Serializable
@Entity(tableName = "favorites")
data class FavoriteEntity(@PrimaryKey val toolId: String, val addedAt: Long = System.currentTimeMillis())

@Serializable
@Entity(tableName = "vault_keys")
data class VaultKeyEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val alias: String,
    val algorithm: String,
    val keySizeBits: Int,
    val publicKeyPem: String,
    val privateKeyPem: String,
    val fingerprintSha256: String,
    val keystoreBacked: Boolean,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "jobs")
data class JobEntity(
    @PrimaryKey val jobId: String,
    val workRequestId: String,
    val toolId: String,
    val toolTitle: String,
    val groupName: String,
    val isDummy: Boolean,
    val status: String,
    val progressPercent: Int = 0,
    val progressMessage: String = "",
    val outputPath: String = "",
    val outputMime: String = "",
    val summary: String = "",
    val errorMessage: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isEnglish: Boolean = false,
    val executionMode: String = "WORKER",
    val inputJson: String = "",
    val inputSummary: String = "",
    val outputsJson: String = "",
    val textOutput: String = "",
    val isRetryable: Boolean = false,
    val startedAt: Long = 0L,
    val completedAt: Long = 0L
)

@Serializable
data class EditorClipSpec(
    val id: String,
    val uriString: String,
    val displayName: String,
    val durationMs: Long,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = durationMs,
    val speed: Float = 1.0f,
    val rotationDeg: Int = 0,
    val muteAudio: Boolean = false
)

@Serializable
data class AudioClipSpec(
    val id: String,
    val uriString: String,
    val displayName: String,
    val durationMs: Long,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = durationMs,
    val offsetMs: Long = 0L,
    val gainDb: Float = 0f
)

@Serializable
data class AudioTrackSpec(
    val trackId: String,
    val name: String,
    val volume: Float = 1.0f,
    val pan: Float = 0.0f,
    val mute: Boolean = false,
    val solo: Boolean = false,
    val clips: List<AudioClipSpec> = emptyList()
)

@Entity(tableName = "video_projects")
data class VideoProjectEntity(
    @PrimaryKey val id: String,
    val title: String,
    val clipsJson: String,
    val outputResolution: String = "720p",
    val lastExportPath: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "audio_projects")
data class AudioProjectEntity(
    @PrimaryKey val id: String,
    val title: String,
    val tracksJson: String,
    val masterVolume: Float = 1.0f,
    val lastExportPath: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

// ---------------------------------------------------------------------------
// Room v6 — cache respons API + kesehatan provider (F-5, C-05/C-11).
// Hanya aditif: tidak ada perubahan pada 6 tabel existing.
// ---------------------------------------------------------------------------

/**
 * Satu entri cache respons API (C-05). Kunci: `"{function}:{params-hash}"`.
 * Hanya respons sukses yang lolos validasi yang ditulis; respons error tidak
 * pernah menimpa cache baik. Data cache selalu ditampilkan dengan penanda
 * "data per {waktu}" / "luring" (C-05 §4–§5).
 */
@Entity(
    tableName = "api_cache",
    indices = [Index("functionId"), Index("expiresAt")]
)
data class ApiCacheEntity(
    @PrimaryKey val key: String,
    val functionId: String,
    val providerId: String,
    val responseJson: String,
    val fetchedAt: Long,
    val expiresAt: Long,
    val etag: String? = null
)

/**
 * Kesehatan provider yang dicatat secara pasif (C-11, ADR-06-13): satu
 * tulis Room per percobaan repository; tanpa probe berkala, tanpa
 * penonaktifan otomatis. `consecutiveFailures` hanya untuk peringatan di
 * Diagnostik API (F-11, batch 7C).
 */
@Entity(tableName = "provider_health")
data class ProviderHealthEntity(
    @PrimaryKey val providerId: String,
    val functionId: String,
    val lastSuccessAt: Long = 0,
    val lastFailureAt: Long = 0,
    val lastFailureKind: String = "",
    val consecutiveFailures: Int = 0,
    val totalSuccess: Int = 0,
    val totalFailure: Int = 0,
    val updatedAt: Long
)
