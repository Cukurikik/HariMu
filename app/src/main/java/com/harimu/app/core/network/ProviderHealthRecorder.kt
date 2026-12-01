package com.harimu.app.core.network

import com.harimu.app.core.data.ProviderHealthDao
import com.harimu.app.core.data.ProviderHealthEntity

/**
 * Pencatatan kesehatan provider yang pasif (C-11, ADR-06-13): satu tulis
 * Room per percobaan repository; tanpa probe berkala, tanpa penonaktifan
 * otomatis. `consecutiveFailures` hanya untuk peringatan di Diagnostik API
 * (F-11, batch 7C). Pencatatan tidak pernah melempar — kegagalan tulis
 * ditelan agar tidak merusak alur utama.
 */
class ProviderHealthRecorder(
    private val dao: ProviderHealthDao,
    private val nowMillis: () -> Long = { System.currentTimeMillis() }
) {

    suspend fun recordSuccess(providerId: String, functionId: String) {
        runCatching {
            val now = nowMillis()
            val existing = dao.getById(providerId)
            dao.upsert(
                (existing ?: ProviderHealthEntity(providerId = providerId, functionId = functionId, updatedAt = now))
                    .copy(
                        functionId = functionId,
                        lastSuccessAt = now,
                        consecutiveFailures = 0,
                        totalSuccess = (existing?.totalSuccess ?: 0) + 1,
                        updatedAt = now
                    )
            )
        }
    }

    suspend fun recordFailure(providerId: String, functionId: String, kind: ApiErrorKind) {
        runCatching {
            val now = nowMillis()
            val existing = dao.getById(providerId)
            dao.upsert(
                (existing ?: ProviderHealthEntity(providerId = providerId, functionId = functionId, updatedAt = now))
                    .copy(
                        functionId = functionId,
                        lastFailureAt = now,
                        lastFailureKind = kind.name,
                        consecutiveFailures = (existing?.consecutiveFailures ?: 0) + 1,
                        totalFailure = (existing?.totalFailure ?: 0) + 1,
                        updatedAt = now
                    )
            )
        }
    }

    /** Potret kesehatan provider untuk kartu diagnostik (F-11) — read-only. */
    suspend fun snapshot(): List<ProviderHealthEntity> = runCatching { dao.getAll() }.getOrDefault(emptyList())
}
