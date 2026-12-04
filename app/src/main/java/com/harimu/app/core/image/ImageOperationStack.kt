package com.harimu.app.core.image

import kotlin.math.roundToInt

/**
 * Fase 9 — model murni tumpukan operasi gambar (tanpa Compose/Android).
 *
 * Dua sistem lapisan di HariMu TIDAK dicampur (rencana §2.9):
 * - (a) Lapisan komposisi — SUDAH ADA di `ImageMatrixScreen` (`MatrixLayer`,
 *   `moveLayer`/`toggleVisibility`): beberapa gambar/teks/stiker disusun di
 *   satu kanvas. Model ini BUKAN itu.
 * - (b) Lapisan operasi — model INI: urutan operasi pada SATU gambar
 *   (Potong → Ubah Ukuran → Kompres → Watermark → Putar → Filter).
 *
 * Semantik urutan: daftar atas→bawah = urutan penerapan. Lapisan yang
 * dimatikan dilewati (tidak diterapkan, tidak dihitung dimensinya).
 * `Compress` hanya pengaturan encode (format + kualitas) — tidak mengubah
 * piksel; format/kualitas efektif diambil dari `Compress` aktif TERAKHIR.
 */
sealed interface ImageOperation {
    val id: String
    val enabled: Boolean

    /** Kembalikan salinan operasi yang sama dengan flag aktif yang baru. */
    fun withEnabled(enabled: Boolean): ImageOperation

    data class Crop(
        override val id: String,
        /** Label rasio yang dipakai `ImageEngine.cropAspect`: "Asli" (tanpa potong), "1:1", "16:9", "9:16", "4:3", "3:4". */
        val ratioLabel: String = RATIO_ORIGINAL,
        override val enabled: Boolean = true
    ) : ImageOperation {
        override fun withEnabled(enabled: Boolean) = copy(enabled = enabled)

        companion object {
            const val RATIO_ORIGINAL = "Asli"
        }
    }

    data class Resize(
        override val id: String,
        /** Skala persen 10..200 (dipakai bila [maxEdge] == 0). */
        val scalePercent: Int = 100,
        /** Sisi terpanjang target dalam piksel; 0 = tidak dipakai. */
        val maxEdge: Int = 0,
        override val enabled: Boolean = true
    ) : ImageOperation {
        override fun withEnabled(enabled: Boolean) = copy(enabled = enabled)
    }

    data class Compress(
        override val id: String,
        /** Format encode: "JPG", "PNG", atau "WEBP" (lihat `ImageFormatMatrix`). */
        val format: String = "JPG",
        /** Kualitas encode 1..100 (PNG mengabaikannya). */
        val quality: Int = 85,
        override val enabled: Boolean = true
    ) : ImageOperation {
        override fun withEnabled(enabled: Boolean) = copy(enabled = enabled)
    }

    data class Watermark(
        override val id: String,
        val text: String = "",
        val opacityPercent: Int = 60,
        /** Posisi yang dipakai `ImageEngine.addWatermark`: "Kiri Atas", "Kanan Atas", "Tengah", "Kiri Bawah", "Kanan Bawah". */
        val position: String = "Kanan Bawah",
        val tiled: Boolean = false,
        override val enabled: Boolean = true
    ) : ImageOperation {
        override fun withEnabled(enabled: Boolean) = copy(enabled = enabled)
    }

    data class Rotate(
        override val id: String,
        /** Derajat putar; UI hanya menawarkan 90/180/270. */
        val degrees: Float = 90f,
        override val enabled: Boolean = true
    ) : ImageOperation {
        override fun withEnabled(enabled: Boolean) = copy(enabled = enabled)
    }

    data class Filter(
        override val id: String,
        /** Preset yang dipakai `ImageEngine.applyFilter`: "grayscale", "sepia", "invert", "warm", "cool", "vintage". */
        val preset: String = "grayscale",
        /** Penyesuaian kecerahan −100..100 (0 = netral; diteruskan apa adanya ke `applyFilter`). */
        val brightnessPercent: Int = 0,
        /** Penyesuaian kontras 0..200 persen (100 = netral; diteruskan sebagai `contrastPercent / 100f`). */
        val contrastPercent: Int = 100,
        /** Penyesuaian saturasi 0..200 persen (100 = netral; diteruskan sebagai `saturationPercent / 100f`). */
        val saturationPercent: Int = 100,
        override val enabled: Boolean = true
    ) : ImageOperation {
        override fun withEnabled(enabled: Boolean) = copy(enabled = enabled)
    }
}

/**
 * Tumpukan operasi yang terurut. Immutable: setiap mutasi mengembalikan
 * salinan baru (pola yang sama dengan `LayerHistory` di komposisi matriks).
 */
data class ImageOperationStack(
    val operations: List<ImageOperation> = emptyList(),
    /** Saklar cepat "tumpukan hidup/mati": bila mati, pratinjau = gambar asli. */
    val stackEnabled: Boolean = true
) {
    /** Operasi yang benar-benar diterapkan, urutan atas→bawah = urutan penerapan. */
    fun applyOrder(): List<ImageOperation> = if (!stackEnabled) emptyList() else operations.filter { it.enabled }

    fun add(op: ImageOperation): ImageOperationStack = copy(operations = operations + op)

    fun remove(id: String): ImageOperationStack = copy(operations = operations.filterNot { it.id == id })

    fun toggle(id: String): ImageOperationStack =
        copy(operations = operations.map { if (it.id == id) it.withEnabled(!it.enabled) else it })

    fun update(op: ImageOperation): ImageOperationStack =
        copy(operations = operations.map { if (it.id == op.id) op else it })

    /** Geser operasi sejauh [delta] langkah (negatif = ke atas / diterapkan lebih awal). */
    fun move(id: String, delta: Int): ImageOperationStack {
        val index = operations.indexOfFirst { it.id == id }
        if (index < 0) return this
        val target = (index + delta).coerceIn(0, operations.lastIndex)
        if (target == index) return this
        val next = operations.toMutableList()
        val item = next.removeAt(index)
        next.add(target, item)
        return copy(operations = next)
    }

    /** Pindahkan operasi dari [fromIndex] ke [toIndex] (seret-urut / drag reorder). */
    fun move(fromIndex: Int, toIndex: Int): ImageOperationStack {
        if (fromIndex !in operations.indices || toIndex !in operations.indices) return this
        if (fromIndex == toIndex) return this
        val next = operations.toMutableList()
        val item = next.removeAt(fromIndex)
        next.add(toIndex, item)
        return copy(operations = next)
    }

    /** Format encode efektif: `Compress` aktif TERAKHIR, atau "JPG" bila tidak ada. */
    fun effectiveFormat(): String =
        applyOrder().filterIsInstance<ImageOperation.Compress>().lastOrNull()?.format ?: "JPG"

    /** Kualitas encode efektif: `Compress` aktif TERAKHIR, atau 85 bila tidak ada. */
    fun effectiveQuality(): Int = applyOrder().filterIsInstance<ImageOperation.Compress>().lastOrNull()?.quality ?: 85
}

/**
 * Dimensi hasil setelah operasi geometri, tanpa bitmap — cerminan matematika
 * `ImageEngine.cropAspect` / `resizeBitmap` / `rotateBitmap` (dipakai badge
 * ukuran + label dimensi kartu; pratinjau/ekspor tetap menghitung dari
 * bitmap nyata, fungsi ini hanya untuk tampilan).
 */
fun resultDimensionsAfter(width: Int, height: Int, ops: List<ImageOperation>): Pair<Int, Int> {
    var w = width.coerceAtLeast(1)
    var h = height.coerceAtLeast(1)
    for (op in ops) {
        when (op) {
            is ImageOperation.Crop -> {
                val targetRatio = when (op.ratioLabel) {
                    "1:1" -> 1f
                    "16:9" -> 16f / 9f
                    "9:16" -> 9f / 16f
                    "4:3" -> 4f / 3f
                    "3:4" -> 3f / 4f
                    else -> w.toFloat() / h.toFloat()
                }
                val srcRatio = w.toFloat() / h.toFloat()
                if (srcRatio > targetRatio) {
                    w = (h * targetRatio).roundToInt().coerceIn(1, w)
                } else {
                    h = (w / targetRatio).roundToInt().coerceIn(1, h)
                }
            }
            is ImageOperation.Resize -> {
                if (op.maxEdge > 0) {
                    val scale = minOf(op.maxEdge.toFloat() / w, op.maxEdge.toFloat() / h).coerceAtMost(2f)
                    w = (w * scale).roundToInt().coerceAtLeast(1)
                    h = (h * scale).roundToInt().coerceAtLeast(1)
                } else {
                    val factor = (op.scalePercent / 100f).coerceIn(0.1f, 2.0f)
                    w = (w * factor).roundToInt().coerceAtLeast(1)
                    h = (h * factor).roundToInt().coerceAtLeast(1)
                }
            }
            is ImageOperation.Rotate -> {
                val deg = ((op.degrees % 360f) + 360f) % 360f
                if (deg == 90f || deg == 270f) {
                    val tmp = w
                    w = h
                    h = tmp
                }
            }
            else -> Unit
        }
    }
    return w to h
}

/**
 * Estimasi ukuran hasil (byte) dari ukuran encode pratinjau: ukuran encode
 * JPEG/WebP kira-kira sebanding dengan jumlah piksel pada kualitas yang sama.
 * Hasil fungsi ini SELALU ditampilkan dengan label "perkiraan" di UI —
 * angka pastinya hanya diketahui setelah ekspor (encode penuh).
 */
fun estimateResultBytes(previewEncodedBytes: Long, previewPixelCount: Long, resultPixelCount: Long): Long {
    if (previewEncodedBytes <= 0 || previewPixelCount <= 0 || resultPixelCount <= 0) return 0L
    return (previewEncodedBytes * resultPixelCount / previewPixelCount).coerceAtLeast(1L)
}
