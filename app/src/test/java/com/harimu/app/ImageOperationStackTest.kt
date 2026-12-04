package com.harimu.app

import com.harimu.app.core.image.ImageOperation
import com.harimu.app.core.image.ImageOperationStack
import com.harimu.app.core.image.estimateResultBytes
import com.harimu.app.core.image.resultDimensionsAfter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Fase 9 — test murni model `ImageOperationStack` (tanpa Compose/Android).
 * Ditulis DULU sebelum model (RED-GREEN, rencana §3.9): urutan penerapan,
 * toggle, move, hapus, tambah, stack kosong, dimensi hasil, estimasi ukuran.
 * TIDAK ada Compose UI test di repo ini (nol `createComposeRule` — pola Fase 4–8).
 */
class ImageOperationStackTest {

    private fun crop(id: String) = ImageOperation.Crop(id = id, ratioLabel = "1:1")
    private fun resize(id: String) = ImageOperation.Resize(id = id, scalePercent = 50)
    private fun compress(id: String, quality: Int = 85) =
        ImageOperation.Compress(id = id, format = "JPG", quality = quality)

    @Test
    fun emptyStackHasNoActiveOperationsAndDefaultExport() {
        val stack = ImageOperationStack()
        assertTrue(stack.operations.isEmpty())
        assertTrue(stack.applyOrder().isEmpty())
        assertEquals("JPG", stack.effectiveFormat())
        assertEquals(85, stack.effectiveQuality())
    }

    @Test
    fun addPreservesInsertionOrderAsApplyOrder() {
        val stack = ImageOperationStack()
            .add(crop("op1"))
            .add(resize("op2"))
            .add(compress("op3"))
        assertEquals(listOf("op1", "op2", "op3"), stack.applyOrder().map { it.id })
    }

    @Test
    fun toggleSkipsOperationInApplyOrderAndRestoresIt() {
        val stack = ImageOperationStack()
            .add(crop("op1"))
            .add(resize("op2"))
            .add(compress("op3"))
            .toggle("op2")
        assertEquals(listOf("op1", "op3"), stack.applyOrder().map { it.id })
        val restored = stack.toggle("op2")
        assertEquals(listOf("op1", "op2", "op3"), restored.applyOrder().map { it.id })
    }

    @Test
    fun moveUpAndDownReordersAndClampsAtEnds() {
        val stack = ImageOperationStack()
            .add(crop("op1"))
            .add(resize("op2"))
            .add(compress("op3"))
        // op3 naik satu: op1, op3, op2
        assertEquals(
            listOf("op1", "op3", "op2"),
            stack.move("op3", -1).applyOrder().map { it.id }
        )
        // op1 turun satu: op2, op1, op3
        assertEquals(
            listOf("op2", "op1", "op3"),
            stack.move("op1", 1).applyOrder().map { it.id }
        )
        // op1 sudah di ujung atas: tetap
        assertEquals(
            listOf("op1", "op2", "op3"),
            stack.move("op1", -5).applyOrder().map { it.id }
        )
        // op3 sudah di ujung bawah: tetap
        assertEquals(
            listOf("op1", "op2", "op3"),
            stack.move("op3", 5).applyOrder().map { it.id }
        )
        // id tidak dikenal: tetap
        assertEquals(
            listOf("op1", "op2", "op3"),
            stack.move("tidak-ada", 1).applyOrder().map { it.id }
        )
    }

    @Test
    fun moveByIndexReorders() {
        val stack = ImageOperationStack()
            .add(crop("op1"))
            .add(resize("op2"))
            .add(compress("op3"))
        assertEquals(
            listOf("op2", "op3", "op1"),
            stack.move(0, 2).applyOrder().map { it.id }
        )
        assertEquals(
            listOf("op1", "op2", "op3"),
            stack.move(0, 0).applyOrder().map { it.id }
        )
        assertEquals(
            listOf("op1", "op2", "op3"),
            stack.move(9, 0).applyOrder().map { it.id }
        )
    }

    @Test
    fun removeDeletesOnlyTarget() {
        val stack = ImageOperationStack()
            .add(crop("op1"))
            .add(resize("op2"))
            .add(compress("op3"))
            .remove("op2")
        assertEquals(listOf("op1", "op3"), stack.applyOrder().map { it.id })
        assertEquals(
            listOf("op1", "op3"),
            stack.remove("tidak-ada").applyOrder().map { it.id }
        )
    }

    @Test
    fun updateReplacesParamsOfSameId() {
        val stack = ImageOperationStack()
            .add(ImageOperation.Resize(id = "op1", scalePercent = 50))
            .update(ImageOperation.Resize(id = "op1", scalePercent = 25))
        val updated = stack.applyOrder().first() as ImageOperation.Resize
        assertEquals(25, updated.scalePercent)
        assertEquals(1, stack.applyOrder().size)
    }

    @Test
    fun filterDefaultsAreNeutral() {
        // Default penyesuaian = netral engine (brightness 0, kontras 1x,
        // saturasi 1x) — tumpukan lama yang dibuat sebelum Item 2 tidak
        // berubah keluarannya.
        val filter = ImageOperation.Filter(id = "op1", preset = "warm")
        assertEquals(0, filter.brightnessPercent)
        assertEquals(100, filter.contrastPercent)
        assertEquals(100, filter.saturationPercent)
    }

    @Test
    fun filterUpdatePreservesAdjustments() {
        val stack = ImageOperationStack()
            .add(ImageOperation.Filter(id = "op1", preset = "warm"))
            .update(
                ImageOperation.Filter(
                    id = "op1",
                    preset = "warm",
                    brightnessPercent = -20,
                    contrastPercent = 120,
                    saturationPercent = 80
                )
            )
        val updated = stack.applyOrder().first() as ImageOperation.Filter
        assertEquals(-20, updated.brightnessPercent)
        assertEquals(120, updated.contrastPercent)
        assertEquals(80, updated.saturationPercent)
        assertEquals(1, stack.applyOrder().size)
    }

    @Test
    fun resizeMaxEdgeDefaultIsZeroAndUpdateKeepsIt() {
        val resize = ImageOperation.Resize(id = "op1", scalePercent = 50)
        assertEquals(0, resize.maxEdge)
        val stack = ImageOperationStack()
            .add(resize)
            .update(ImageOperation.Resize(id = "op1", scalePercent = 50, maxEdge = 2048))
        val updated = stack.applyOrder().first() as ImageOperation.Resize
        assertEquals(2048, updated.maxEdge)
        assertEquals(1, stack.applyOrder().size)
    }

    @Test
    fun stackDisabledHidesAllOperationsButKeepsThem() {
        val stack = ImageOperationStack()
            .add(crop("op1"))
            .add(resize("op2"))
        val disabled = stack.copy(stackEnabled = false)
        assertTrue(disabled.applyOrder().isEmpty())
        assertEquals(2, disabled.operations.size)
        assertEquals(listOf("op1", "op2"), disabled.copy(stackEnabled = true).applyOrder().map { it.id })
    }

    @Test
    fun effectiveExportUsesLastEnabledCompress() {
        val stack = ImageOperationStack()
            .add(compress("op1", quality = 80))
            .add(ImageOperation.Compress(id = "op2", format = "WEBP", quality = 70))
        assertEquals("WEBP", stack.effectiveFormat())
        assertEquals(70, stack.effectiveQuality())
        // Compress yang dimatikan tidak dipakai: jatuh ke op1
        val toggled = stack.toggle("op2")
        assertEquals("JPG", toggled.effectiveFormat())
        assertEquals(80, toggled.effectiveQuality())
    }

    @Test
    fun resultDimensionsCropFollowsTargetRatio() {
        val ops = listOf(ImageOperation.Crop(id = "c", ratioLabel = "1:1"))
        assertEquals(900 to 900, resultDimensionsAfter(1600, 900, ops))
        val same = listOf(ImageOperation.Crop(id = "c", ratioLabel = "16:9"))
        assertEquals(1600 to 900, resultDimensionsAfter(1600, 900, same))
        val original = listOf(ImageOperation.Crop(id = "c", ratioLabel = "Asli"))
        assertEquals(1600 to 900, resultDimensionsAfter(1600, 900, original))
        val tall = listOf(ImageOperation.Crop(id = "c", ratioLabel = "9:16"))
        assertEquals(506 to 900, resultDimensionsAfter(1600, 900, tall))
    }

    @Test
    fun resultDimensionsResizeFollowsScaleAndMaxEdge() {
        val scale = listOf(ImageOperation.Resize(id = "r", scalePercent = 50))
        assertEquals(500 to 400, resultDimensionsAfter(1000, 800, scale))
        val edge = listOf(ImageOperation.Resize(id = "r", scalePercent = 100, maxEdge = 400))
        assertEquals(400 to 320, resultDimensionsAfter(1000, 800, edge))
        val clamped = listOf(ImageOperation.Resize(id = "r", scalePercent = 500))
        assertEquals(2000 to 1600, resultDimensionsAfter(1000, 800, clamped))
    }

    @Test
    fun resultDimensionsRotateSwapsOnlyForQuarterTurns() {
        val quarter = listOf(ImageOperation.Rotate(id = "r", degrees = 90f))
        assertEquals(800 to 1000, resultDimensionsAfter(1000, 800, quarter))
        val half = listOf(ImageOperation.Rotate(id = "r", degrees = 180f))
        assertEquals(1000 to 800, resultDimensionsAfter(1000, 800, half))
        val combined = listOf(
            ImageOperation.Crop(id = "c", ratioLabel = "1:1"),
            ImageOperation.Resize(id = "r", scalePercent = 50),
            ImageOperation.Rotate(id = "t", degrees = 90f)
        )
        // 1000x800 -> crop 1:1 -> 800x800 -> resize 50% -> 400x400 -> rotate 90 -> 400x400
        assertEquals(400 to 400, resultDimensionsAfter(1000, 800, combined))
    }

    @Test
    fun estimateResultBytesScalesWithPixelCount() {
        // Pratinjau 100.000 byte untuk 1.000.000 piksel -> hasil 4.000.000 piksel = 400.000 byte
        assertEquals(400_000L, estimateResultBytes(100_000L, 1_000_000L, 4_000_000L))
        assertEquals(50_000L, estimateResultBytes(100_000L, 2_000_000L, 1_000_000L))
        // Penjaga nol: tidak pernah negatif / crash
        assertEquals(0L, estimateResultBytes(0L, 1_000_000L, 4_000_000L))
        assertEquals(0L, estimateResultBytes(100_000L, 0L, 4_000_000L))
        assertEquals(0L, estimateResultBytes(100_000L, 1_000_000L, 0L))
    }
}
