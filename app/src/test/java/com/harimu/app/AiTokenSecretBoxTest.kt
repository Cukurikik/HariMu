package com.harimu.app

import com.harimu.app.core.data.SettingsRepository
import com.harimu.app.core.security.SecretBox
import javax.crypto.spec.SecretKeySpec
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Regresi Fase 11, S-1 (menutup A5-B04): token instal AI wajib tersimpan tersegel
 * SecretBox (AES-256-GCM), bukan plaintext, dengan migrasi sekali jalan untuk
 * instalasi lama. Pola kunci test mengikuti B12SettingsCloudAiSecurityTest.
 *
 * Pembuktian "tersegel" dilakukan dengan mengganti kunci (key-switch), bukan
 * dengan membaca berkas DataStore mentah: bila nilai tersimpan plaintext,
 * ganti kunci tidak akan memengaruhi pembacaan; bila tersegel, kunci yang salah
 * membuat unseal gagal. Cara ini menghindari balapan tulis DataStore di
 * Robolectric (berkas kadang belum mendarat saat dibaca — lihat A9-B02).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class AiTokenSecretBoxTest {

    private val testKey = SecretKeySpec(ByteArray(32) { (it + 7).toByte() }, "AES")
    private val otherKey = SecretKeySpec(ByteArray(32) { (it + 41).toByte() }, "AES")

    private lateinit var repo: SettingsRepository

    @Before
    fun setUp() {
        SecretBox.keyProviderForTest = { testKey }
        val app = RuntimeEnvironment.getApplication() as HariMuApp
        repo = app.container.settings
    }

    @After
    fun tearDown() = runBlocking {
        runCatching { repo.clearAiToken() }
        SecretBox.keyProviderForTest = null
    }

    @Test
    fun saveAiToken_tersegel_dibuktikanDenganGantiKunci() = runBlocking {
        repo.saveAiToken("tok-rahasia-11-a", 1893456000L)

        assertEquals("tok-rahasia-11-a", repo.aiToken().first)
        assertEquals(1893456000L, repo.aiToken().second)
        // Kunci diganti: bila nilai tersimpan plaintext, pembacaan tidak terpengaruh.
        // Bila tersegel, unseal dengan kunci salah harus gagal.
        SecretBox.keyProviderForTest = { otherKey }
        assertEquals("" to 1893456000L, repo.aiToken())
        SecretBox.keyProviderForTest = { testKey }
        assertEquals("tok-rahasia-11-a", repo.aiToken().first)
    }

    @Test
    fun aiToken_memigrasiPlaintextLama_sekaliJalan() = runBlocking {
        // Tanam token legacy plaintext lewat jalur fallback saveAiToken
        // (seal gagal -> simpan plaintext, agar instalasi tidak brick).
        SecretBox.keyProviderForTest = { throw IllegalStateException("keystore rusak") }
        repo.saveAiToken("tok-legacy-11-b", 1893456000L)
        // Provider masih rusak: nilai tetap terbaca -> tersimpan plaintext
        // (bila tersegel, unseal tanpa kunci pasti gagal).
        assertEquals("tok-legacy-11-b", repo.aiToken().first)

        // Kunci pulih: pembacaan pertama memigrasi dan tetap mengembalikan token.
        SecretBox.keyProviderForTest = { testKey }
        assertEquals("tok-legacy-11-b", repo.aiToken().first)
        // Setelah migrasi, nilai harus tersegel: kunci salah membuat baca gagal.
        SecretBox.keyProviderForTest = { otherKey }
        assertEquals("" to 1893456000L, repo.aiToken())
        // Kunci benar kembali: nilai tersegel tetap utuh.
        SecretBox.keyProviderForTest = { testKey }
        assertEquals("tok-legacy-11-b", repo.aiToken().first)
    }

    @Test
    fun aiToken_unsealGagal_mengembalikanKosong() = runBlocking {
        repo.saveAiToken("tok-rahasia-11-c", 1893456000L)
        // Kunci master berganti (mis. Keystore di-reset): unseal harus gagal aman.
        SecretBox.keyProviderForTest = { otherKey }
        assertEquals("" to 1893456000L, repo.aiToken())
    }

    @Test
    fun clearAiToken_menghapusTersegel() = runBlocking {
        repo.saveAiToken("tok-rahasia-11-d", 1893456000L)
        assertEquals("tok-rahasia-11-d", repo.aiToken().first)
        repo.clearAiToken()
        assertEquals("" to 0L, repo.aiToken())
    }
}
