package com.harimu.app.feature.tools

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.SyncAlt
import com.harimu.app.core.toolapi.DedicatedScreenRoute
import com.harimu.app.core.toolapi.Tool
import com.harimu.app.core.toolapi.ToolGroup

/**
 * Gelombang 1-A laporan kesenjangan fitur (docs/feature-gaps/G1-A-IMPLEMENTATION.md):
 * 3 tool baru on-device, tanpa kunci API, tanpa jaringan.
 *
 * - CORE-25 QR Code Generator + Scanner (ZXing 3.5.4 + CameraX 1.7.0)
 * - CORE-26 Password Generator (SecureRandom, pendamping CORE-07 Key Vault)
 * - CNV-29 Unit Converter (matematika murni, satuan Indonesia)
 *
 * Ketiganya DedicatedTool + layar khusus. `requiresUploadConsent = false`
 * (Fase 11, S-6): tidak satu pun mengirim data pengguna ke mana pun —
 * QR diproses di perangkat, kata sandi hanya hidup di memori ViewModel,
 * konversi murni matematika. Lirik A-02 yang dicadangkan laporan sebagai
 * CORE-25 pindah menjadi CORE-27 (lihat docs/DECISIONS.md butir 49).
 */
fun gapWave1Tools(): List<Tool> = listOf(
    DedicatedTool(
        id = "CORE-25",
        group = ToolGroup.CORE,
        engineLabel = "ZXing",
        icon = Icons.Filled.QrCode,
        dedicatedRoute = DedicatedScreenRoute.QR_SCANNER,
        titleId = "QR Code Generator & Scanner",
        titleEn = "QR Code Generator & Scanner",
        descId = "Buat kode QR dari teks, URL, atau Wi-Fi, dan pindai QR dari kamera atau galeri — " +
            "semua di perangkat.",
        descEn = "Generate QR codes from text, URLs, or Wi-Fi, and scan QR codes with the camera " +
            "or from the gallery — fully on-device.",
        requiresUploadConsent = false
    ),
    DedicatedTool(
        id = "CORE-26",
        group = ToolGroup.CORE,
        engineLabel = "NAT",
        icon = Icons.Filled.Password,
        dedicatedRoute = DedicatedScreenRoute.PASSWORD_GENERATOR,
        titleId = "Password Generator",
        titleEn = "Password Generator",
        descId = "Buat kata sandi acak yang kuat (SecureRandom) atau passphrase Bahasa Indonesia, " +
            "lengkap dengan cek kekuatan. Kata sandi tidak pernah disimpan.",
        descEn = "Generate strong random passwords (SecureRandom) or Indonesian passphrases, " +
            "with a strength check. Passwords are never stored.",
        requiresUploadConsent = false
    ),
    DedicatedTool(
        id = "CNV-29",
        group = ToolGroup.CONVERTER,
        engineLabel = "NAT",
        icon = Icons.Filled.SyncAlt,
        dedicatedRoute = DedicatedScreenRoute.UNIT_CONVERTER,
        titleId = "Konverter Satuan",
        titleEn = "Unit Converter",
        descId = "Konversi panjang, berat, suhu, volume, data, kecepatan, dan area — termasuk satuan " +
            "Indonesia (ons, kuintal, are, hektar) — dengan rumus yang transparan.",
        descEn = "Convert length, weight, temperature, volume, data, speed, and area — including " +
            "Indonesian units (ons, kuintal, are, hektar) — with transparent formulas.",
        requiresUploadConsent = false
    )
)
