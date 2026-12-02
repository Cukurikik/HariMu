package com.harimu.app

import com.harimu.app.core.cloud.CloudConfig
import com.harimu.app.core.cloud.CloudProvider
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Test validasi L-14 (Fase 17, temuan Fase 16): endpoint `http://`
 * non-lokal diterima validasi padahal Network Security Config memblokir
 * cleartext — upload gagal diam-diam. Sekarang ditolak dengan pesan yang
 * menjelaskan pemblokiran; `http://` ke localhost tetap diizinkan.
 */
class Phase17CloudValidationTest {

    private fun s3(endpoint: String) = CloudConfig(
        provider = CloudProvider.S3_R2,
        endpoint = endpoint,
        bucket = "bkt",
        accessKeyId = "AKID",
        secretAccessKey = "secret"
    )

    private fun rest(url: String) = CloudConfig(
        provider = CloudProvider.CUSTOM_REST,
        customUrl = url,
        customMethod = "POST",
        customFieldName = "file"
    )

    @Test
    fun s3HttpNonLocalRejected() {
        val error = s3("http://minio.example.test:9000").validationError(false)
        assertNotNull("http:// non-lokal harus ditolak", error)
        assertTrue(error!!.contains("http://"))
        val english = s3("http://minio.example.test:9000").validationError(true)
        assertNotNull(english)
        assertTrue(english!!.contains("cleartext"))
    }

    @Test
    fun s3HttpPrivateLanRejected() {
        assertNotNull(s3("http://192.168.1.5:9000").validationError(false))
    }

    @Test
    fun s3HttpLocalhostAllowed() {
        assertNull(s3("http://localhost:9000").validationError(false))
        assertNull(s3("http://127.0.0.1:9000").validationError(false))
        assertNull(s3("http://10.0.2.2:9000").validationError(false))
    }

    @Test
    fun s3HttpsAllowed() {
        assertNull(s3("https://s3.example.test").validationError(false))
    }

    @Test
    fun restHttpNonLocalRejected() {
        val error = rest("http://api.example.test/upload").validationError(false)
        assertNotNull("http:// non-lokal harus ditolak", error)
        assertTrue(error!!.contains("http://"))
    }

    @Test
    fun restHttpLocalhostAllowed() {
        assertNull(rest("http://localhost:8080/upload").validationError(false))
        assertNull(rest("http://127.0.0.1:8080/upload").validationError(false))
    }

    @Test
    fun restHttpsAllowed() {
        assertNull(rest("https://api.example.test/upload").validationError(false))
    }
}
