package com.harimu.app.feature.tools

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import com.harimu.app.core.toolapi.DedicatedScreenRoute
import com.harimu.app.core.toolapi.Tool
import com.harimu.app.core.toolapi.ToolGroup

/**
 * Gelombang 3-A laporan kesenjangan fitur (docs/feature-gaps/G3-A-IMPLEMENTATION.md):
 * Keuangan Pribadi (S-7) — grup BARU "Keuangan" (keputusan owner
 * 2026-12-06, menjawab F3-G-01).
 *
 * - KEU-01 Keuangan Pribadi (Room v9 lokal + anggaran per kategori dengan
 *   peringatan 75%/90% + pelacak pengeluaran + ekspor CSV bulanan, tanpa
 *   akun, tanpa jaringan, tanpa impor struk OCR — OCR adalah fase kedua
 *   dan TIDAK dibangun di sini)
 *
 * DedicatedTool + layar khusus. `requiresUploadConsent = false`
 * (Fase 11, S-6): semua data tinggal di perangkat; ekspor CSV hanya
 * menulis berkas yang dibagikan pengguna, bukan pengiriman data.
 *
 * ID "KEU-01" mengikuti pola prefix grup baru: PRD-01 (Produktivitas,
 * G2-I) dan BEL-01 (Belajar, G2-J).
 */
fun gapWave3Tools(): List<Tool> = listOf(
    DedicatedTool(
        id = "KEU-01",
        group = ToolGroup.KEUANGAN,
        engineLabel = "NAT",
        icon = Icons.Filled.AccountBalanceWallet,
        dedicatedRoute = DedicatedScreenRoute.FINANCE,
        titleId = "Keuangan Pribadi",
        titleEn = "Personal Finance",
        descId = "Anggaran per kategori dengan peringatan 75%/90% dan pelacak " +
            "pengeluaran bulanan — tersimpan lokal, tanpa akun, tanpa jaringan.",
        descEn = "Per-category budgets with 75%/90% alerts and a monthly " +
            "expense tracker — stored locally, no account, no network.",
        requiresUploadConsent = false
    )
)
