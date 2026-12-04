package com.harimu.app.core.image

import android.graphics.Bitmap
import com.harimu.app.core.engines.ImageEngine

/**
 * Fase 9 — pemetaan tumpukan operasi → engine gambar yang sudah ada.
 * TIDAK ada engine baru: setiap operasi memakai fungsi `ImageEngine` yang
 * sama dengan IMG tool yang bersangkutan (Potong = `cropAspect`, Ubah Ukuran
 * = `resizeBitmap`, Watermark = `addWatermark`, Putar = `rotateBitmap`,
 * Filter = `applyFilter`). `Compress` tidak mengubah piksel — hanya
 * pengaturan encode saat ekspor.
 *
 * Kepemilikan bitmap: [src] milik pemanggil (jangan di-recycle di sini).
 * Bitmap antara yang dibuat engine di-recycle begitu digantikan oleh hasil
 * operasi berikutnya; bitmap hasil dikembalikan ke pemanggil.
 */
object ImageOperationApplier {

    fun applyToBitmap(src: Bitmap, ops: List<ImageOperation>): Bitmap {
        var current = src
        var ownsCurrent = false
        for (op in ops) {
            val next = when (op) {
                is ImageOperation.Crop -> ImageEngine.cropAspect(current, op.ratioLabel)
                is ImageOperation.Resize -> ImageEngine.resizeBitmap(current, op.scalePercent, op.maxEdge)
                is ImageOperation.Compress -> current
                is ImageOperation.Watermark ->
                    if (op.text.isBlank()) {
                        current
                    } else {
                        ImageEngine.addWatermark(
                            current,
                            op.text,
                            op.opacityPercent,
                            op.position,
                            op.tiled
                        )
                    }
                is ImageOperation.Rotate -> ImageEngine.rotateBitmap(current, op.degrees)
                is ImageOperation.Filter ->
                    ImageEngine.applyFilter(
                        current,
                        op.preset,
                        op.brightnessPercent.toFloat(),
                        op.contrastPercent / 100f,
                        op.saturationPercent / 100f
                    )
            }
            if (next !== current) {
                if (ownsCurrent) current.recycle()
                current = next
                ownsCurrent = true
            }
        }
        return current
    }
}
