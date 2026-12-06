package com.harimu.app.feature.tools

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Radar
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
 *
 * Gelombang 3-B (docs/feature-gaps/G3-B-IMPLEMENTATION.md): Peta
 * Interaktif + Radar Cuaca + Data Penerbangan (LP-08 + LP-09) — grup
 * CORE, K5 diputuskan owner 2026-12-07 (MapLibre + CARTO gratis).
 *
 * - CORE-31 Radar Cuaca (RainViewer, tanpa kunci; gateway dulu →
 *   langsung; engineLabel "CL" karena jalur kanoniknya gateway)
 * - CORE-32 Data Penerbangan (OpenSky, tanpa kunci; langsung dulu →
 *   gateway; engineLabel "REST" karena jalur kanoniknya langsung —
 *   kuota anonim OpenSky adalah per-IP perangkat)
 *
 * Kedua tool berbagi satu layar peta ([DedicatedScreenRoute.MAP_RADAR] /
 * [DedicatedScreenRoute.MAP_FLIGHTS]) dengan toggle layer; keduanya
 * `requiresUploadConsent = true` (default) + `consentDestination = null`
 * (default) karena mengirim data ke gateway — gate U-01 menampilkan host
 * gateway + label fallback dari OVERRIDE_FUNCTIONS (pola CORE-30, G2-H).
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
    ),
    DedicatedTool(
        id = "CORE-31",
        group = ToolGroup.CORE,
        engineLabel = "CL",
        icon = Icons.Filled.Radar,
        dedicatedRoute = DedicatedScreenRoute.MAP_RADAR,
        requiresNetwork = true,
        titleId = "Radar Cuaca",
        titleEn = "Weather Radar",
        descId = "Peta radar hujan Indonesia dari RainViewer — geser frame " +
            "waktu 10 menitan di atas peta interaktif (gratis, atribusi wajib).",
        descEn = "Indonesia rain radar map from RainViewer — scrub 10-minute " +
            "time frames over the interactive map (free, attribution required)."
    ),
    DedicatedTool(
        id = "CORE-32",
        group = ToolGroup.CORE,
        engineLabel = "REST",
        icon = Icons.Filled.Flight,
        dedicatedRoute = DedicatedScreenRoute.MAP_FLIGHTS,
        requiresNetwork = true,
        titleId = "Data Penerbangan",
        titleEn = "Flight Data",
        descId = "Pesawat live di atas Indonesia dari OpenSky Network — " +
            "callsign, ketinggian, dan kecepatan di atas peta interaktif.",
        descEn = "Live aircraft over Indonesia from the OpenSky Network — " +
            "callsign, altitude, and speed on the interactive map."
    )
)
