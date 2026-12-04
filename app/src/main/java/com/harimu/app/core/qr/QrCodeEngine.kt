package com.harimu.app.core.qr

import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.LuminanceSource
import com.google.zxing.NotFoundException
import com.google.zxing.Result
import com.google.zxing.common.BitMatrix
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

/**
 * Engine QR on-device (CORE-25) berbasis ZXing core — murni JVM, tanpa
 * dependensi Android. Encode memakai [QRCodeWriter], decode memakai
 * [QRCodeReader] + [HybridBinarizer]; tidak ada jaringan, tidak ada
 * penyimpanan: hasil pindaian hanya dikembalikan ke pemanggil.
 *
 * Batas isi: 2.000 karakter (di bawah kapasitas maksimum QR byte-mode
 * level M, ~2.331 byte) agar encode gagal cepat dengan pesan yang jelas
 * bila konten terlalu panjang.
 */
object QrCodeEngine {

    const val MAX_CONTENT_CHARS = 2000
    const val DEFAULT_SIZE = 512
    const val DEFAULT_MARGIN = 2

    private val decodeHints = mapOf(
        DecodeHintType.TRY_HARDER to true,
        DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE)
    )

    /**
     * Encode [content] menjadi matriks QR. Melempar [IllegalArgumentException]
     * bila konten kosong atau melebihi [MAX_CONTENT_CHARS], dan
     * [com.google.zxing.WriterException] bila konten tidak muat di QR.
     */
    fun encodeQr(
        content: String,
        size: Int = DEFAULT_SIZE,
        margin: Int = DEFAULT_MARGIN,
        errorCorrection: ErrorCorrectionLevel = ErrorCorrectionLevel.M
    ): BitMatrix {
        require(content.isNotBlank()) { "Konten QR tidak boleh kosong" }
        require(content.length <= MAX_CONTENT_CHARS) {
            "Konten QR melebihi batas $MAX_CONTENT_CHARS karakter"
        }
        require(size in 64..4096) { "Ukuran QR harus 64..4096 px" }
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to errorCorrection,
            EncodeHintType.MARGIN to margin,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        return QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, size, size, hints)
    }

    /** Decode matriks QR kembali menjadi teks, atau null bila tidak terbaca. */
    fun decodeQr(matrix: BitMatrix): String? {
        val source = BitMatrixLuminanceSource(matrix)
        return decodeBitmap(BinaryBitmap(HybridBinarizer(source)))
    }

    /**
     * Decode satu frame kamera (YUV420, plane Y saja) berukuran
     * [width] x [height]. Mencoba orientasi normal lalu terbalik
     * (QR terang di latar gelap).
     */
    fun decodeQrYuv(data: ByteArray, width: Int, height: Int): String? {
        require(data.size >= width * height) { "Buffer YUV lebih kecil dari width*height" }
        val source = com.google.zxing.PlanarYUVLuminanceSource(
            data,
            width,
            height,
            0,
            0,
            width,
            height,
            false
        )
        return decodeBitmap(BinaryBitmap(HybridBinarizer(source)))
            ?: decodeBitmap(BinaryBitmap(HybridBinarizer(source.invert())))
    }

    /** Decode dari [LuminanceSource] apa pun (mis. [com.google.zxing.RGBLuminanceSource]). */
    fun decodeQrSource(source: LuminanceSource): String? = decodeBitmap(BinaryBitmap(HybridBinarizer(source)))
        ?: decodeBitmap(BinaryBitmap(HybridBinarizer(source.invert())))

    private fun decodeBitmap(bitmap: BinaryBitmap): String? = try {
        val result: Result = QRCodeReader().decode(bitmap, decodeHints)
        result.text
    } catch (_: NotFoundException) {
        null
    }

    // ---- Payload Wi-Fi (WIFI:S:<ssid>;T:<WPA|WEP|nopass>;P:<password>;H:<true|false>;;) ----

    enum class WifiSecurity(val wire: String) {
        WPA("WPA"),
        WEP("WEP"),
        NOPASS("nopass")
    }

    data class WifiQrData(val ssid: String, val password: String, val security: WifiSecurity, val hidden: Boolean)

    /**
     * Bangun payload Wi-Fi sesuai format de-facto `WIFI:...;;` yang dibaca
     * aplikasi kamera Android. Karakter `\\ ; , : "` di-escape dengan `\`.
     */
    fun buildWifiQrPayload(ssid: String, password: String, security: WifiSecurity, hidden: Boolean = false): String {
        require(ssid.isNotBlank()) { "SSID tidak boleh kosong" }
        if (security != WifiSecurity.NOPASS) {
            require(password.isNotEmpty()) { "Kata sandi Wi-Fi tidak boleh kosong" }
        }
        val body = StringBuilder("WIFI:")
            .append("S:").append(escapeWifi(ssid)).append(";")
            .append("T:").append(security.wire).append(";")
        if (security != WifiSecurity.NOPASS) {
            body.append("P:").append(escapeWifi(password)).append(";")
        }
        if (hidden) body.append("H:true;")
        body.append(";")
        return body.toString()
    }

    /** Parse payload `WIFI:...;;` kembali menjadi [WifiQrData], atau null bila bukan format Wi-Fi. */
    fun parseWifiQrPayload(text: String): WifiQrData? {
        if (!text.startsWith("WIFI:")) return null
        val fields = parseWifiFields(text.removePrefix("WIFI:"))
        val ssid = fields["S"] ?: return null
        if (ssid.isBlank()) return null
        val security = when (fields["T"]?.uppercase()) {
            "WEP" -> WifiSecurity.WEP
            "NOPASS" -> WifiSecurity.NOPASS
            "WPA", "WPA2", "WPA3", null -> WifiSecurity.WPA
            else -> return null
        }
        return WifiQrData(
            ssid = ssid,
            password = fields["P"].orEmpty(),
            security = security,
            hidden = fields["H"]?.equals("true", ignoreCase = true) == true
        )
    }

    private fun escapeWifi(value: String): String {
        val out = StringBuilder()
        for (ch in value) {
            if (ch == '\\' || ch == ';' || ch == ',' || ch == ':' || ch == '"') out.append('\\')
            out.append(ch)
        }
        return out.toString()
    }

    private fun unescapeWifi(value: String): String {
        val out = StringBuilder()
        var i = 0
        while (i < value.length) {
            val ch = value[i]
            if (ch == '\\' && i + 1 < value.length) {
                out.append(value[i + 1])
                i += 2
            } else {
                out.append(ch)
                i++
            }
        }
        return out.toString()
    }

    /** Pecah `K:V;K:V;;` dengan menghormati escape `\`. */
    private fun parseWifiFields(body: String): Map<String, String> {
        val fields = mutableMapOf<String, String>()
        val segments = mutableListOf<String>()
        val current = StringBuilder()
        var i = 0
        while (i < body.length) {
            val ch = body[i]
            if (ch == '\\' && i + 1 < body.length) {
                current.append(ch).append(body[i + 1])
                i += 2
            } else if (ch == ';') {
                segments.add(current.toString())
                current.clear()
                i++
            } else {
                current.append(ch)
                i++
            }
        }
        if (current.isNotEmpty()) segments.add(current.toString())
        for (segment in segments) {
            val colon = segment.indexOf(':')
            if (colon > 0) {
                fields[segment.substring(0, colon)] = unescapeWifi(segment.substring(colon + 1))
            }
        }
        return fields
    }

    /** [LuminanceSource] di atas [BitMatrix] — dipakai untuk round-trip test encode→decode. */
    private class BitMatrixLuminanceSource(private val matrix: BitMatrix) :
        LuminanceSource(matrix.width, matrix.height) {
        override fun getRow(y: Int, row: ByteArray?): ByteArray {
            val out = row ?: ByteArray(width)
            for (x in 0 until width) {
                out[x] = if (matrix[x, y]) 0 else -1
            }
            return out
        }

        override fun getMatrix(): ByteArray {
            val out = ByteArray(width * height)
            for (y in 0 until height) {
                for (x in 0 until width) {
                    out[y * width + x] = if (matrix[x, y]) 0 else -1
                }
            }
            return out
        }
    }
}
