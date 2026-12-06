package com.harimu.app

import com.harimu.app.core.cloud.OAuthPkce
import com.harimu.app.core.toolapi.ToolRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Regresi Fase 11, S-6 (consent tool API langsung) dan S-5 (validasi state OAuth).
 * Test JUnit biasa — ToolRegistry dapat diinstansiasi di JVM (lihat ToolRegistryTest).
 */
class SecurityConsentPolicyTest {

    @Test
    fun directToolsYangMengirimDataPengguna_wajibConsent_denganDestinasiJujur() {
        val byId = ToolRegistry.allTools.associateBy { it.id }
        val expected = mapOf(
            "CORE-17" to "wikipedia.org",
            "CORE-19" to "api.sunrise-sunset.org",
            "CORE-20" to "world.openfoodfacts.org",
            "CORE-27" to "song-lyrics-api-azharimm.vercel.app"
        )
        expected.forEach { (id, destination) ->
            val tool = byId.getValue(id)
            assertTrue("$id mengirim data pengguna — wajib consent", tool.requiresUploadConsent)
            assertEquals("$id destinasi consent harus $destination", destination, tool.consentDestination)
        }
    }

    @Test
    fun directToolsTanpaDataPengguna_bolehOptOut() {
        val byId = ToolRegistry.allTools.associateBy { it.id }
        listOf(
            "CORE-18", "CORE-21", "NUS-13", "CORE-22", "CORE-23",
            "CORE-25", "CORE-26", "CNV-29", "PDF-22", "PRD-01", "BEL-01", "KEU-01"
        ).forEach { id ->
            val tool = byId.getValue(id)
            assertFalse("$id tidak mengirim data pengguna — tidak perlu consent", tool.requiresUploadConsent)
        }
    }

    @Test
    fun oldDirectToolsYangMengirimDataPengguna_wajibConsent_denganDestinasiJujur() {
        val byId = ToolRegistry.allTools.associateBy { it.id }
        val expected = mapOf(
            "NUS-06" to "doa-doa-api-ahmadramadhan.fly.dev",
            "NUS-07" to "api-sekolah-indonesia.vercel.app",
            "NUS-08" to "hibersunda.vercel.app",
            "NUS-09" to "kunci-tts-api.vercel.app",
            "CORE-15" to "api.myquran.com",
            "CORE-16" to "alamat.thecloudalert.com"
        )
        expected.forEach { (id, destination) ->
            val tool = byId.getValue(id)
            assertTrue("$id mengirim data pengguna — wajib consent", tool.requiresUploadConsent)
            assertEquals("$id destinasi consent harus $destination", destination, tool.consentDestination)
        }
    }

    @Test
    fun oldDirectToolsTanpaDataPengguna_bolehOptOut() {
        val byId = ToolRegistry.allTools.associateBy { it.id }
        // Pilihan dari katalog publik (feed, daftar statis, liga/musim, surah,
        // wilayah) bukan data pribadi — sesuai preseden CORE-22/23 di atas.
        listOf("NUS-01", "NUS-02", "NUS-03", "NUS-04", "NUS-05", "NUS-10", "NUS-11", "NUS-12").forEach { id ->
            val tool = byId.getValue(id)
            assertFalse("$id tidak mengirim data pengguna — tidak perlu consent", tool.requiresUploadConsent)
            assertNull("$id opt-out — tidak boleh punya destinasi", tool.consentDestination)
        }
    }

    @Test
    fun tidakAdaTool_denganDestinasi_tanpaConsent() {
        ToolRegistry.allTools.forEach { tool ->
            if (tool.consentDestination != null) {
                assertTrue("${tool.id} punya destinasi tapi tidak wajib consent", tool.requiresUploadConsent)
            }
        }
    }

    @Test
    fun radioInternet_wajibConsent_denganDestinasiRadioBrowser() {
        // Fase 12, U-01: Radio mengirim teks pencarian yang diketik pengguna
        // ke Radio Browser — wajib consent + destinasi jujur (mirror primer).
        // Tanpa destinasi, gate openTool akan menampilkan host gateway yang
        // menyesatkan (data tidak pernah menyentuh gateway).
        val tool = ToolRegistry.allTools.associateBy { it.id }.getValue("CORE-24")
        assertTrue("CORE-24 mengirim teks pencarian — wajib consent", tool.requiresUploadConsent)
        assertEquals(
            "CORE-24 destinasi consent harus mirror primer Radio Browser",
            "de1.api.radio-browser.info",
            tool.consentDestination
        )
    }

    @Test
    fun gatewayToolsYangMengirimDataPengguna_wajibConsent_tanpaDestinasiHardcode() {
        // G2-F, S-6: tool gateway (CORE-13/14/29) mengirim teks pengguna ke
        // gateway — wajib consent, tetapi destinasi TIDAK di-hardcode di
        // tool: gate U-01 menampilkan host gateway + label fallback dari
        // OVERRIDE_FUNCTIONS (CORE-29: gateway-grammar / languagetool-direct).
        // G2-G: AUD-29 sama — mengirim istilah pencarian ke gateway.
        // G2-H: CORE-30 sama — mengirim kode negara ke gateway.
        // G3-B: CORE-31/32 sama — mengirim permintaan radar / bbox ke gateway.
        val byId = ToolRegistry.allTools.associateBy { it.id }
        listOf("CORE-13", "CORE-14", "CORE-29", "CORE-30", "CORE-31", "CORE-32", "AUD-29").forEach { id ->
            val tool = byId.getValue(id)
            assertTrue("$id mengirim data pengguna ke gateway — wajib consent", tool.requiresUploadConsent)
            assertNull(
                "$id tool gateway — destinasi ditampilkan gate dari OVERRIDE_FUNCTIONS, bukan hardcode",
                tool.consentDestination
            )
        }
    }

    @Test
    fun oAuthState_hanyaValid_bilaKeduanyaTidakKosongDanSama() {
        assertTrue(OAuthPkce.isStateValid("abc", "abc"))
        assertFalse("state berbeda harus ditolak", OAuthPkce.isStateValid("abc", "xyz"))
        assertFalse("kedua state kosong harus ditolak", OAuthPkce.isStateValid("", ""))
        assertFalse("pending kosong harus ditolak", OAuthPkce.isStateValid("abc", ""))
        assertFalse("expected kosong harus ditolak", OAuthPkce.isStateValid("", "abc"))
    }
}
