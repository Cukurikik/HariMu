package com.harimu.app.feature.tools

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import com.harimu.app.core.toolapi.DedicatedScreenRoute
import com.harimu.app.core.toolapi.Tool
import com.harimu.app.core.toolapi.ToolGroup

/**
 * Gelombang 2-E laporan kesenjangan fitur (docs/feature-gaps/G2-E-IMPLEMENTATION.md):
 * Pencari Berkas Duplikat + Analisis Penyimpanan (S-5).
 *
 * - CORE-28 Pencari Duplikat (SHA-256 streaming, on-device, tanpa jaringan)
 *
 * DedicatedTool + layar khusus. `requiresUploadConsent = false`
 * (Fase 11, S-6): pemindaian hanya membaca berkas di perangkat dan tidak
 * mengirim data pengguna ke mana pun; penghapusan hanya terjadi setelah
 * pengguna mengonfirmasi di layar (tidak pernah otomatis).
 *
 * Gelombang 2-I laporan kesenjangan fitur (docs/feature-gaps/G2-I-IMPLEMENTATION.md):
 * Catatan & Todo Lokal (S-2) — grup BARU "Produktivitas" (keputusan owner
 * 2026-12-06, menjawab F3-G-01).
 *
 * - PRD-01 Catatan & Todo (Room v7 lokal + pengingat WorkManager, tanpa
 *   akun, tanpa jaringan, tanpa ekspor pihak ketiga)
 *
 * DedicatedTool + layar khusus. `requiresUploadConsent = false`
 * (Fase 11, S-6): semua data tinggal di perangkat; pengingat adalah
 * notifikasi lokal WorkManager, bukan pengiriman data ke mana pun.
 */
fun gapWave2Tools(): List<Tool> = listOf(
    DedicatedTool(
        id = "CORE-28",
        group = ToolGroup.CORE,
        engineLabel = "NAT",
        icon = Icons.Filled.ContentCopy,
        dedicatedRoute = DedicatedScreenRoute.DUPLICATE_FINDER,
        titleId = "Pencari Duplikat",
        titleEn = "Duplicate Finder",
        descId = "Pindai hasil tool dengan hash SHA-256, temukan berkas yang isinya sama persis, " +
            "dan hapus salinannya dengan aman — lengkap dengan ringkasan penyimpanan per grup.",
        descEn = "Scan tool outputs with streaming SHA-256, find files with byte-identical " +
            "content, and delete the copies safely — with a per-group storage summary.",
        requiresUploadConsent = false
    ),
    DedicatedTool(
        id = "PRD-01",
        group = ToolGroup.PRODUKTIVITAS,
        engineLabel = "NAT",
        icon = Icons.Filled.Description,
        dedicatedRoute = DedicatedScreenRoute.NOTES_TODOS,
        titleId = "Catatan & Todo",
        titleEn = "Notes & To-Dos",
        descId = "Catatan dan daftar tugas yang tersimpan lokal di perangkat, lengkap " +
            "dengan pengingat — tanpa akun, tanpa jaringan.",
        descEn = "Notes and to-do lists stored locally on the device, with reminders — " +
            "no account, no network.",
        requiresUploadConsent = false
    )
)
