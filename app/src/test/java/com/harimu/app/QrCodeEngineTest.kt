package com.harimu.app

import com.google.zxing.common.BitMatrix
import com.harimu.app.core.qr.QrCodeEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Test murni JVM (CORE-25): round-trip encode→decode ZXing, payload
 * Wi-Fi (termasuk escaping), dan frame YUV kamera. Tanpa Robolectric.
 */
class QrCodeEngineTest {

    @Test
    fun encodeDecode_roundTrip_teksDanUrl() {
        listOf("Halo HariMu", "https://harimu.app/alat?x=1", "1234567890").forEach { content ->
            val matrix = QrCodeEngine.encodeQr(content)
            assertEquals(content, QrCodeEngine.decodeQr(matrix))
        }
    }

    @Test
    fun encode_kontenKosong_ditolak() {
        assertThrows(IllegalArgumentException::class.java) {
            QrCodeEngine.encodeQr("   ")
        }
    }

    @Test
    fun encode_kontenTerlaluPanjang_ditolak() {
        assertThrows(IllegalArgumentException::class.java) {
            QrCodeEngine.encodeQr("x".repeat(QrCodeEngine.MAX_CONTENT_CHARS + 1))
        }
    }

    @Test
    fun encode_ukuranDiLuarBatas_ditolak() {
        assertThrows(IllegalArgumentException::class.java) {
            QrCodeEngine.encodeQr("test", size = 32)
        }
    }

    @Test
    fun decodeQrYuv_roundTrip_dariMatriks() {
        val content = "https://example.com/qr"
        val matrix = QrCodeEngine.encodeQr(content, size = 128)
        val width = matrix.width
        val height = matrix.height
        // Plane Y: modul hitam = 0, putih = 255.
        val yuv = ByteArray(width * height) { i ->
            val x = i % width
            val y = i / width
            if (matrix[x, y]) 0 else -1
        }
        assertEquals(content, QrCodeEngine.decodeQrYuv(yuv, width, height))
    }

    @Test
    fun decodeQr_matriksKosong_null() {
        assertNull(QrCodeEngine.decodeQr(BitMatrix(64, 64)))
    }

    @Test
    fun decodeQrYuv_bufferTerlaluKecil_ditolak() {
        assertThrows(IllegalArgumentException::class.java) {
            QrCodeEngine.decodeQrYuv(ByteArray(10), 64, 64)
        }
    }

    @Test
    fun wifiPayload_roundTrip_wpa() {
        val payload = QrCodeEngine.buildWifiQrPayload(
            ssid = "RumahKu",
            password = "rahasia123",
            security = QrCodeEngine.WifiSecurity.WPA
        )
        assertTrue(payload.startsWith("WIFI:S:RumahKu;T:WPA;P:rahasia123;"))
        val parsed = QrCodeEngine.parseWifiQrPayload(payload)
        assertEquals("RumahKu", parsed?.ssid)
        assertEquals("rahasia123", parsed?.password)
        assertEquals(QrCodeEngine.WifiSecurity.WPA, parsed?.security)
        assertEquals(false, parsed?.hidden)
    }

    @Test
    fun wifiPayload_escaping_karakterKhusus() {
        val password = "p;ass\\word:1,2"
        val payload = QrCodeEngine.buildWifiQrPayload(
            ssid = "Kantor;Utama",
            password = password,
            security = QrCodeEngine.WifiSecurity.WPA,
            hidden = true
        )
        val parsed = QrCodeEngine.parseWifiQrPayload(payload)
        assertEquals("Kantor;Utama", parsed?.ssid)
        assertEquals(password, parsed?.password)
        assertEquals(true, parsed?.hidden)
    }

    @Test
    fun wifiPayload_nopass_tanpaPassword() {
        val payload = QrCodeEngine.buildWifiQrPayload(
            ssid = "TamanKota",
            password = "",
            security = QrCodeEngine.WifiSecurity.NOPASS
        )
        val parsed = QrCodeEngine.parseWifiQrPayload(payload)
        assertEquals(QrCodeEngine.WifiSecurity.NOPASS, parsed?.security)
        assertEquals("", parsed?.password)
    }

    @Test
    fun wifiPayload_bukanWifi_null() {
        assertNull(QrCodeEngine.parseWifiQrPayload("https://example.com"))
        assertNull(QrCodeEngine.parseWifiQrPayload("WIFI:"))
        assertNull(QrCodeEngine.parseWifiQrPayload("WIFI:T:WPA;P:x;;"))
    }

    @Test
    fun wifiPayload_ssidKosong_ditolak() {
        assertThrows(IllegalArgumentException::class.java) {
            QrCodeEngine.buildWifiQrPayload(
                ssid = "  ",
                password = "x",
                security = QrCodeEngine.WifiSecurity.WPA
            )
        }
    }
}
