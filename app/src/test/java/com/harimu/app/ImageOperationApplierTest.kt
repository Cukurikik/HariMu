package com.harimu.app

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Color
import com.harimu.app.core.engines.ImageEngine
import com.harimu.app.core.image.ImageOperation
import com.harimu.app.core.image.ImageOperationApplier
import com.harimu.app.core.image.ImageOperationStack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Tindak lanjut Fase 10 Item 2 — test piksel applier + engine.
 *
 * KELAS INI WAJIB `@GraphicsMode(NATIVE)` — JANGAN DIHAPUS. Alasannya
 * (terbukti dari bytecode Robolectric 4.16.1, bukan asumsi):
 * `ImageEngine.applyFilter` menggambar lewat `Canvas.drawBitmap` +
 * `Paint(ColorMatrixColorFilter)`. Dalam mode grafis LEGACY (default
 * Robolectric, tanpa anotasi ini), `ShadowLegacyCanvas.drawBitmap`
 * HANYA mencatat deskripsi dan menyalin piksel sumber APA ADANYA ke
 * bitmap target (`ShadowLegacyBitmap.drawBitmap(src, x, y)` — tanpa
 * parameter `Paint`, jadi `ColorMatrixColorFilter` MUSTAHIL diterapkan).
 * Akibatnya keluaran `applyFilter` di mode legacy = input tidak berubah,
 * berapa pun preset/brightness/contrast/saturation-nya — persis 3
 * kegagalan CI fix #1 (`R: expected 160, got 100`, dsb.). Mode NATIVE
 * memakai raster Skia sungguhan sehingga filter warna benar-benar
 * diterapkan dan nilai piksel di bawah dapat diamati. Tanpa anotasi ini,
 * test `filterDefaultsPreserveLegacyOutput` pun lolos secara VACUOUS
 * (kedua sisi sama-sama identitas).
 *
 * Urutan matriks di `ImageEngine.applyFilter` (terverifikasi dari referensi
 * API `ColorMatrix`: `postConcat(x)` = `setConcat(x, this)` = terapkan
 * matriks lama dulu, lalu x): preset -> saturasi -> kecerahan/kontras.
 * Nilai eksak di bawah dihitung dari urutan itu; toleransi ±2 menutup
 * pembulatan Skia. Bitmap 8x8 solid, piksel tengah dibaca.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ImageOperationApplierTest {

    private fun solid(r: Int, g: Int, b: Int, w: Int = 8, h: Int = 8): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(Color.rgb(r, g, b))
        return bmp
    }

    private fun channels(bmp: Bitmap): Triple<Int, Int, Int> {
        val pixel = bmp.getPixel(0, 0)
        return Triple(Color.red(pixel), Color.green(pixel), Color.blue(pixel))
    }

    private fun apply(stack: ImageOperationStack, src: Bitmap): Bitmap =
        ImageOperationApplier.applyToBitmap(src, stack.applyOrder())

    private fun assertChannels(expected: Triple<Int, Int, Int>, actual: Triple<Int, Int, Int>, delta: Int = 2) {
        assertTrue(
            "R: expected ${expected.first} ±$delta, got ${actual.first}",
            kotlin.math.abs(actual.first - expected.first) <= delta
        )
        assertTrue(
            "G: expected ${expected.second} ±$delta, got ${actual.second}",
            kotlin.math.abs(actual.second - expected.second) <= delta
        )
        assertTrue(
            "B: expected ${expected.third} ±$delta, got ${actual.third}",
            kotlin.math.abs(actual.third - expected.third) <= delta
        )
    }

    @Test
    fun filterDefaultsPreserveLegacyOutput() {
        // Filter() dengan default (0/100/100) harus byte-identik dengan
        // pemanggilan engine lama tanpa penyesuaian.
        val src = solid(100, 150, 200)
        val viaStack = apply(
            ImageOperationStack().add(ImageOperation.Filter(id = "f", preset = "warm")),
            src
        )
        val legacy = ImageEngine.applyFilter(src, "warm")
        for (y in 0 until 8 step 3) {
            for (x in 0 until 8 step 3) {
                assertEquals(legacy.getPixel(x, y), viaStack.getPixel(x, y))
            }
        }
    }

    @Test
    fun filterBrightnessBrightensAfterPreset() {
        // (100,100,100) -> warm (110,102,88) -> +50 kecerahan -> (160,152,138).
        val src = solid(100, 100, 100)
        val out = apply(
            ImageOperationStack().add(
                ImageOperation.Filter(id = "f", preset = "warm", brightnessPercent = 50)
            ),
            src
        )
        assertChannels(Triple(160, 152, 138), channels(out))
        // Kontrol: tanpa kecerahan, hanya preset warm yang bekerja.
        val control = apply(
            ImageOperationStack().add(ImageOperation.Filter(id = "f", preset = "warm")),
            src
        )
        assertChannels(Triple(110, 102, 88), channels(control))
    }

    @Test
    fun filterContrastSpreadsFromMidGray() {
        // Preset "none" = matriks identitas, jadi kontras murni:
        // 2x100-128 = 72; 2x200-128 = 272 -> dijepit 255.
        val dark = apply(
            ImageOperationStack().add(
                ImageOperation.Filter(id = "f", preset = "none", contrastPercent = 200)
            ),
            solid(100, 100, 100)
        )
        assertChannels(Triple(72, 72, 72), channels(dark))
        val bright = apply(
            ImageOperationStack().add(
                ImageOperation.Filter(id = "f", preset = "none", contrastPercent = 200)
            ),
            solid(200, 200, 200)
        )
        assertChannels(Triple(255, 255, 255), channels(bright))
    }

    @Test
    fun filterSaturationZeroDesaturatesNamedPreset() {
        // INI test kunci perbaikan engine Item 2: sebelum perbaikan,
        // saturasi diabaikan untuk preset bernama, jadi "warm" pada
        // (200,100,50) tetap (220,102,44). Sesudah perbaikan, saturasi 0
        // diterapkan setelah preset: abu-abu 0.299*220 + 0.587*102 +
        // 0.114*44 = ~131 di semua kanal.
        val out = apply(
            ImageOperationStack().add(
                ImageOperation.Filter(id = "f", preset = "warm", saturationPercent = 0)
            ),
            solid(200, 100, 50)
        )
        val (r, g, b) = channels(out)
        assertTrue("R≈G, got $r vs $g", kotlin.math.abs(r - g) <= 2)
        assertTrue("G≈B, got $g vs $b", kotlin.math.abs(g - b) <= 2)
        assertTrue("gray ~131, got $r", r in 125..137)
    }

    @Test
    fun resizeMaxEdgeCapsLongestEdgeViaApplier() {
        val src = solid(10, 20, 30, w = 100, h = 50)
        val byEdge = apply(
            ImageOperationStack().add(ImageOperation.Resize(id = "r", scalePercent = 100, maxEdge = 50)),
            src
        )
        assertEquals(50, byEdge.width)
        assertEquals(25, byEdge.height)
        // maxEdge menang atas skala: 200% diabaikan bila maxEdge terisi.
        val precedence = apply(
            ImageOperationStack().add(ImageOperation.Resize(id = "r", scalePercent = 200, maxEdge = 50)),
            src
        )
        assertEquals(50, precedence.width)
        assertEquals(25, precedence.height)
        // Tanpa maxEdge, skala yang dipakai.
        val byScale = apply(
            ImageOperationStack().add(ImageOperation.Resize(id = "r", scalePercent = 50)),
            src
        )
        assertEquals(50, byScale.width)
        assertEquals(25, byScale.height)
    }
}
