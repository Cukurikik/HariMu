package com.harimu.app.core.qr

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.BitMatrix
import java.io.ByteArrayOutputStream

/**
 * Adaptor Android untuk [QrCodeEngine]: [BitMatrix] ↔ [Bitmap] dan
 * decode dari [Bitmap]/byte PNG. Tidak menyimpan apa pun ke disk;
 * penyimpanan PNG ditangani pemanggil lewat FileStorageManager.
 */
object QrBitmaps {

    /** Render matriks QR menjadi [Bitmap] ARGB_8888 (hitam di atas putih). */
    fun BitMatrix.toBitmap(dark: Int = Color.BLACK, light: Int = Color.WHITE): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        for (y in 0 until height) {
            for (x in 0 until width) {
                bitmap.setPixel(x, y, if (this[x, y]) dark else light)
            }
        }
        return bitmap
    }

    /** Decode QR dari [Bitmap] (mis. gambar dari galeri), atau null bila tidak terbaca. */
    fun decodeQrBitmap(bitmap: Bitmap): String? {
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        val source = RGBLuminanceSource(bitmap.width, bitmap.height, pixels)
        return QrCodeEngine.decodeQrSource(source)
    }

    /** Kompres [Bitmap] menjadi byte PNG. */
    fun Bitmap.toPngBytes(): ByteArray {
        val out = ByteArrayOutputStream()
        compress(Bitmap.CompressFormat.PNG, 100, out)
        return out.toByteArray()
    }

    /** Decode QR dari byte PNG (mis. file gambar), atau null bila bukan gambar/QR valid. */
    fun decodeQrPngBytes(bytes: ByteArray): String? {
        val bitmap = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            ?: return null
        return try {
            decodeQrBitmap(bitmap)
        } finally {
            bitmap.recycle()
        }
    }
}
