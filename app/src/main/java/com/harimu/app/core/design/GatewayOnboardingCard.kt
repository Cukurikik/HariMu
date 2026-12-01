package com.harimu.app.core.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.harimu.app.R

/**
 * Kartu onboarding AI Gateway (G-05): menjelaskan apa itu gateway, tool
 * mana yang membutuhkannya, dan tool mana yang tetap berfungsi tanpanya.
 *
 * Fakta yang ditampilkan (C-07): Kurs (CORE-13) dan Kamus (CORE-14) punya
 * fallback langsung dan berfungsi tanpa gateway; Terjemah (CORE-11) dan
 * Cuaca (CORE-12) butuh gateway (fallback langsungnya tertahan keputusan
 * owner K3/K1). Kartu ini tidak mengklaim apa pun di luar itu.
 *
 * Ditampilkan di Beranda hanya bila gateway belum diatur (setelah diatur,
 * kartu sudah menjalankan tugasnya), dan selalu di Pengaturan tepat di atas
 * kolom URL gateway. Tombol "Buka Pengaturan" hanya tampil bila
 * [onOpenSettings] diberikan (di Pengaturan sendiri tidak perlu).
 */
@Composable
fun GatewayOnboardingCard(
    gatewayUrl: String,
    isEnglish: Boolean,
    modifier: Modifier = Modifier,
    onOpenSettings: (() -> Unit)? = null
) {
    val trimmedUrl = gatewayUrl.trim()
    val isConfigured = trimmedUrl.isNotBlank()
    val hostLabel = remember(trimmedUrl) {
        if (!isConfigured) {
            ""
        } else {
            runCatching { java.net.URI(trimmedUrl).host }.getOrNull()?.takeIf { it.isNotBlank() } ?: trimmedUrl
        }
    }
    val containerColor = if (isConfigured) {
        HariMuThemeTokens.semantic.infoContainer
    } else {
        HariMuThemeTokens.semantic.warningContainer
    }
    val contentColor = if (isConfigured) {
        HariMuThemeTokens.semantic.onInfoContainer
    } else {
        HariMuThemeTokens.semantic.onWarningContainer
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("gateway_onboarding_card"),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, contentColor.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (isConfigured) Icons.Filled.Info else Icons.Filled.Warning,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.tool_ai_gateway_card_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = contentColor
                )
            }
            Text(
                text = if (isConfigured) {
                    stringResource(R.string.gateway_onboarding_body_configured_fmt, hostLabel)
                } else {
                    stringResource(R.string.gateway_onboarding_body_missing)
                },
                style = MaterialTheme.typography.bodySmall,
                color = contentColor
            )
            if (onOpenSettings != null) {
                TextButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("gateway_onboarding_open_settings_button")
                ) {
                    Text(stringResource(R.string.tool_ai_open_settings))
                }
            }
        }
    }
}
