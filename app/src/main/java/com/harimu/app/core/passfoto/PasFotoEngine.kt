package com.harimu.app.core.passfoto

import android.content.Context
import android.graphics.Bitmap
import com.harimu.app.core.ai.BackgroundRemovalRequest
import com.harimu.app.core.ai.BackgroundSegmenters
import com.harimu.app.core.ai.ResilientBackgroundSegmenter
import com.harimu.app.core.engines.ImageEngine
import kotlin.math.roundToInt

/**
 * Mesin Pas Foto — IMG-48 (Gelombang 1-B, QW-8).
 *
 * Alur: potong ke rasio ukuran → ganti latar (segmentasi subjek, ML Kit dengan
 * fallback otomatis ke flood fill tepi) → skala ke piksel cetak 300 DPI →
 * watermark teks opsional. Semua on-device, tanpa jaringan, tanpa kunci.
 *
 * Spesifikasi ukuran (300 DPI, rumus px = cm ÷ 2,54 × 300; sumber:
 * https://swift.id/panduan/ukuran-pas-foto/):
 * - 3×4 cm → 354 × 472 px, rasio 3:4
 * - 4×6 cm → 472 × 709 px, rasio 2:3
 *
 * Warna latar: regulasi Indonesia menyebut NAMA warna, bukan kode hex.
 * Konvensi yang dipakai (nilai hex studio yang umum, bukan nilai resmi):
 * - Merah #E30613 — KTP tahun lahir ganjil; SKCK (Tribratanews Polri)
 * - Biru #0057B8 (royal blue) — KTP tahun lahir genap; SIM (SINAR); Buku Nikah
 * - Putih #FFFFFF — paspor (3,5×4,5 cm) & visa
 * Aturan tahun lahir ganjil/genap HANYA berlaku untuk foto KTP-el (pernyataan
 * Dirjen Dukcapil ke Kompas.com, Juni 2025); untuk dokumen lain yang menentukan
 * adalah pengumuman instansinya — karena itu tool ini membiarkan pengguna
 * memilih warna secara eksplisit, bukan menebak dari tahun lahir.
 */
object PasFotoEngine {

    /** Ukuran pas foto yang didukung tool ini. */
    enum class PasFotoSize(
        val paramValue: String,
        val ratioW: Int,
        val ratioH: Int,
        val widthPx: Int,
        val heightPx: Int
    ) {
        TIGA_EMPAT("3×4", 3, 4, 354, 472),
        EMPAT_ENAM("4×6", 2, 3, 472, 709);

        companion object {
            fun fromParam(value: String): PasFotoSize = when (value.trim()) {
                "4×6", "4x6" -> EMPAT_ENAM
                else -> TIGA_EMPAT
            }
        }
    }

    /** Warna latar pas foto (nilai hex konvensional — lihat KDoc di atas). */
    enum class PasFotoBackground(val paramValue: String, val hex: String) {
        MERAH("Merah", "#E30613"),
        BIRU("Biru", "#0057B8"),
        PUTIH("Putih", "#FFFFFF");

        companion object {
            fun fromParam(value: String): PasFotoBackground = when (value.trim()) {
                "Biru" -> BIRU
                "Putih" -> PUTIH
                else -> MERAH
            }
        }
    }

    /**
     * Potong tengah ke rasio target (lebar:tinggi). Sama algoritmanya dengan
     * [ImageEngine.cropAspect] tetapi menerima rasio eksplisit — `cropAspect`
     tidak mengenal label "2:3" (4×6) sehingga tidak dipakai di sini agar
     perilaku IMG-01 tidak berubah.
     */
    fun cropToRatio(src: Bitmap, ratioW: Int, ratioH: Int): Bitmap {
        require(ratioW > 0 && ratioH > 0) { "Rasio harus positif" }
        val targetRatio = ratioW.toFloat() / ratioH.toFloat()
        val srcRatio = src.width.toFloat() / src.height.toFloat()
        val cropW: Int
        val cropH: Int
        if (srcRatio > targetRatio) {
            cropH = src.height
            cropW = (cropH * targetRatio).roundToInt().coerceIn(1, src.width)
        } else {
            cropW = src.width
            cropH = (cropW / targetRatio).roundToInt().coerceIn(1, src.height)
        }
        val x = ((src.width - cropW) / 2).coerceAtLeast(0)
        val y = ((src.height - cropH) / 2).coerceAtLeast(0)
        return Bitmap.createBitmap(src, x, y, cropW, cropH)
    }

    /** Skala ke dimensi piksel cetak yang tepat (filter bilinear). */
    fun resizeExact(src: Bitmap, widthPx: Int, heightPx: Int): Bitmap {
        require(widthPx > 0 && heightPx > 0) { "Dimensi target harus positif" }
        if (src.width == widthPx && src.height == heightPx) return src
        return Bitmap.createScaledBitmap(src, widthPx, heightPx, true)
    }

    /**
     * Jalankan seluruh alur pas foto pada [src] (bitmap TIDAK didaur ulang di sini;
     * pemanggil yang mengelola daur ulang seperti pola IMG-02/IMG-12).
     *
     * [segmenter] dapat diinjeksi (default [BackgroundSegmenters.default]) agar
     * test memakai jalur fallback deterministik tanpa Play Services — pola yang
     * sama dipakai `BackgroundSegmenterTest` (segmenter FULL palsu yang gagal).
     */
    suspend fun process(
        context: Context,
        src: Bitmap,
        size: PasFotoSize,
        background: PasFotoBackground,
        watermarkText: String,
        watermarkOpacityPercent: Int,
        segmenter: ResilientBackgroundSegmenter = BackgroundSegmenters.default
    ): Bitmap {
        val cropped = cropToRatio(src, size.ratioW, size.ratioH)
        val outcome = segmenter.removeBackground(
            context = context,
            source = cropped,
            request = BackgroundRemovalRequest(backgroundColorHex = background.hex)
        )
        val segmented = outcome.bitmap
        val resized = resizeExact(segmented, size.widthPx, size.heightPx)
        val watermarked = if (watermarkText.isBlank()) {
            resized
        } else {
            ImageEngine.addWatermark(
                resized,
                watermarkText.trim(),
                watermarkOpacityPercent.coerceIn(5, 100),
                "Kanan Bawah",
                false
            )
        }
        if (segmented !== resized && segmented !== watermarked && !segmented.isRecycled) segmented.recycle()
        if (cropped !== segmented && !cropped.isRecycled) cropped.recycle()
        if (resized !== watermarked && !resized.isRecycled) resized.recycle()
        return watermarked
    }
}
