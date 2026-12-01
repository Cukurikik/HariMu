package com.harimu.app

import com.harimu.app.core.cloud.SigV4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Test keandalan Fase 10 (bagian SigV4): penandatanganan dengan hash
 * payload yang sudah dihitung sebelumnya (untuk unggah S3 streaming)
 * harus menghasilkan header yang identik dengan penandatanganan dari
 * byte array utuh.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class SigV4Test {

    @Test
    fun signPutWithHashMatchesSignPutWithBytes() {
        val payload = "hello hariMu".toByteArray(Charsets.UTF_8)
        val clock = { 1_767_225_600_000L }
        val fromBytes = SigV4.signPut(
            url = "https://example.test/bucket/key.txt",
            region = "auto",
            accessKeyId = "AKID",
            secretAccessKey = "secret",
            payload = payload,
            extraHeaders = mapOf("content-type" to "text/plain"),
            clock = clock
        )
        val fromHash = SigV4.signPutHashed(
            url = "https://example.test/bucket/key.txt",
            region = "auto",
            accessKeyId = "AKID",
            secretAccessKey = "secret",
            payloadHash = SigV4.sha256Hex(payload),
            extraHeaders = mapOf("content-type" to "text/plain"),
            clock = clock
        )
        assertEquals(fromBytes.authorization, fromHash.authorization)
        assertEquals(fromBytes.contentSha256, fromHash.contentSha256)
        assertEquals(fromBytes.amzDate, fromHash.amzDate)
        assertEquals(fromBytes.host, fromHash.host)
    }

    @Test
    fun sha256HexMatchesKnownVector() {
        assertEquals(
            "9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08",
            SigV4.sha256Hex("test".toByteArray(Charsets.UTF_8))
        )
    }
}
