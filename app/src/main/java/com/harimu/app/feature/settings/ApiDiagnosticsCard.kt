package com.harimu.app.feature.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.harimu.app.AppContainer
import com.harimu.app.R
import com.harimu.app.core.ai.AiQuota
import com.harimu.app.core.data.AppSettings
import com.harimu.app.core.data.ProviderHealthEntity
import com.harimu.app.core.design.ParamToggle
import com.harimu.app.core.network.ApiCacheStats
import com.harimu.app.core.network.OVERRIDE_FUNCTIONS
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Kartu diagnostik API (F-11, C-12/C-14): status per provider (dari
 * [ProviderHealthRecorder]), isi cache API ([ApiCacheStats]), kuota gateway
 * ([AiQuota]), dan pemilih override provider per fungsi.
 *
 * Saklar `api_diagnostics_enabled` mengontrol tampilnya bagian detail —
 * saklar itu sendiri selalu terlihat, jadi bukan kontrol mati (antislop
 * R-26). Override memakai chip (pola yang sama dengan pemilihan provider
 * cloud di [CloudConnectionsCard]): "Otomatis" berarti rantai fallback
 * normal, chip provider berarti paksa provider itu saja. "Hapus Cache API"
 * meminta konfirmasi dulu (C-14 §4).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ApiDiagnosticsCard(container: AppContainer, settings: AppSettings, isEnglish: Boolean) {
    val scope = rememberCoroutineScope()
    val locale = Locale.forLanguageTag(if (isEnglish) "en-US" else "id-ID")

    var healthRows by remember { mutableStateOf<List<ProviderHealthEntity>>(emptyList()) }
    var cacheStats by remember { mutableStateOf(ApiCacheStats(count = 0, totalBytes = 0L)) }
    var quota by remember { mutableStateOf<AiQuota?>(null) }
    var quotaState by remember { mutableStateOf("") }
    var overrides by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var loaded by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    var confirmClear by remember { mutableStateOf(false) }

    suspend fun refresh() {
        val snapshot = withContext(Dispatchers.IO) {
            val health = container.providerHealthRecorder.snapshot()
            val stats = container.apiCache.stats()
            val quotaResult = runCatching { container.aiClient.quota() }
            val currentOverrides = OVERRIDE_FUNCTIONS.associate { fn ->
                fn.functionId to runCatching {
                    container.settings.providerOverride(fn.functionId)
                }.getOrDefault("")
            }
            DiagnosticsSnapshot(health, stats, quotaResult.getOrNull(), quotaResult.exceptionOrNull(), currentOverrides)
        }
        healthRows = snapshot.health
        cacheStats = snapshot.cache
        quota = snapshot.quota
        quotaState = when {
            snapshot.quota != null -> "ok"
            snapshot.quotaError == null -> "none"
            else -> snapshot.quotaError.message.orEmpty()
        }
        overrides = snapshot.overrides
        loaded = true
    }

    LaunchedEffect(settings.apiDiagnosticsEnabled) {
        if (settings.apiDiagnosticsEnabled) refresh()
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                stringResource(R.string.api_diag_title),
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = stringResource(R.string.api_diag_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            ParamToggle(
                label = stringResource(R.string.api_diag_cache_toggle),
                checked = settings.apiCacheEnabled,
                onCheckedChange = { scope.launch { container.settings.setApiCacheEnabled(it) } },
                subtitle = stringResource(R.string.api_diag_cache_subtitle)
            )
            ParamToggle(
                label = stringResource(R.string.api_diag_enabled_toggle),
                checked = settings.apiDiagnosticsEnabled,
                onCheckedChange = { scope.launch { container.settings.setApiDiagnosticsEnabled(it) } },
                subtitle = stringResource(R.string.api_diag_enabled_subtitle)
            )

            if (!settings.apiDiagnosticsEnabled) return@Column

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(R.string.api_diag_health_title),
                    style = MaterialTheme.typography.titleSmall
                )
                IconButton(
                    onClick = { scope.launch { refresh() } },
                    modifier = Modifier.testTag("api_diag_refresh_button")
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.api_diag_refresh))
                }
            }
            if (!loaded) {
                Text(
                    text = stringResource(R.string.api_diag_loading),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else if (healthRows.isEmpty()) {
                Text(
                    text = stringResource(R.string.api_diag_health_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                healthRows.forEach { row ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "${row.providerId} • ${row.functionId}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = healthLine(row, locale, isEnglish),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (row.consecutiveFailures > 0) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }

            HorizontalDivider()

            Text(
                stringResource(R.string.api_diag_cache_title),
                style = MaterialTheme.typography.titleSmall
            )
            Text(
                text = stringResource(
                    R.string.api_diag_cache_stats_fmt,
                    cacheStats.count,
                    formatBytes(cacheStats.totalBytes)
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(
                onClick = { confirmClear = true },
                enabled = cacheStats.count > 0,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("api_diag_clear_cache_button")
            ) {
                Text(stringResource(R.string.api_diag_clear_btn))
            }
            if (status.isNotBlank()) {
                Text(
                    text = status,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider()

            Text(
                stringResource(R.string.api_diag_quota_title),
                style = MaterialTheme.typography.titleSmall
            )
            Text(
                text = quotaLine(quota, quotaState, isEnglish),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider()

            Text(
                stringResource(R.string.api_diag_override_title),
                style = MaterialTheme.typography.titleSmall
            )
            Text(
                text = stringResource(R.string.api_diag_override_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OVERRIDE_FUNCTIONS.forEach { fn ->
                val current = overrides[fn.functionId].orEmpty()
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "${if (isEnglish) fn.labelEn else fn.labelId} (${fn.functionId})",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = current.isBlank(),
                            onClick = {
                                scope.launch {
                                    container.settings.clearProviderOverride(fn.functionId)
                                    overrides = overrides + (fn.functionId to "")
                                }
                            },
                            label = { Text(stringResource(R.string.api_diag_override_auto)) }
                        )
                        fn.providers.forEach { provider ->
                            FilterChip(
                                selected = current == provider.providerId,
                                onClick = {
                                    scope.launch {
                                        container.settings.setProviderOverride(fn.functionId, provider.providerId)
                                        overrides = overrides + (fn.functionId to provider.providerId)
                                    }
                                },
                                label = { Text(provider.displayName) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.api_diag_clear_confirm_title)) },
            text = { Text(stringResource(R.string.api_diag_clear_confirm_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        confirmClear = false
                        scope.launch {
                            withContext(Dispatchers.IO) { container.apiCache.clearAll() }
                            status = if (isEnglish) "API cache cleared." else "Cache API dihapus."
                            refresh()
                        }
                    }
                ) {
                    Text(stringResource(R.string.api_diag_clear_confirm_btn))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) {
                    Text(stringResource(R.string.api_diag_cancel))
                }
            }
        )
    }
}

private data class DiagnosticsSnapshot(
    val health: List<ProviderHealthEntity>,
    val cache: ApiCacheStats,
    val quota: AiQuota?,
    val quotaError: Throwable?,
    val overrides: Map<String, String>
)

private fun healthLine(row: ProviderHealthEntity, locale: Locale, isEnglish: Boolean): String {
    val formatter = SimpleDateFormat("d MMM HH:mm", locale)
    val success = if (row.lastSuccessAt > 0) {
        formatter.format(Date(row.lastSuccessAt))
    } else if (isEnglish) {
        "never"
    } else {
        "belum pernah"
    }
    val failure = if (row.consecutiveFailures > 0 && row.lastFailureAt > 0) {
        val kind = row.lastFailureKind.ifBlank { "?" }
        if (isEnglish) {
            " • failing ${row.consecutiveFailures}x since ${formatter.format(Date(row.lastFailureAt))} ($kind)"
        } else {
            " • gagal ${row.consecutiveFailures}x sejak ${formatter.format(Date(row.lastFailureAt))} ($kind)"
        }
    } else {
        ""
    }
    return if (isEnglish) {
        "Last success: $success • ${row.totalSuccess} ok / ${row.totalFailure} failed$failure"
    } else {
        "Sukses terakhir: $success • ${row.totalSuccess} sukses / ${row.totalFailure} gagal$failure"
    }
}

private fun quotaLine(quota: AiQuota?, quotaState: String, isEnglish: Boolean): String {
    if (quota != null) {
        val reset = when {
            quota.resetsInSec >= 3600 -> "${quota.resetsInSec / 3600} jam"
            quota.resetsInSec > 0 -> "${quota.resetsInSec / 60} mnt"
            else -> if (isEnglish) "soon" else "segera"
        }
        return if (isEnglish) {
            "Gateway quota: ${quota.used} / ${quota.limit} used • resets in $reset"
        } else {
            "Kuota gateway: ${quota.used} / ${quota.limit} terpakai • reset dalam $reset"
        }
    }
    return if (quotaState == "none" || quotaState.isBlank()) {
        if (isEnglish) "Gateway quota: not available." else "Kuota gateway: tidak tersedia."
    } else if (isEnglish) {
        "Gateway quota unavailable: $quotaState"
    } else {
        "Kuota gateway tidak tersedia: $quotaState"
    }
}

private fun formatBytes(bytes: Long): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
    else -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
}
