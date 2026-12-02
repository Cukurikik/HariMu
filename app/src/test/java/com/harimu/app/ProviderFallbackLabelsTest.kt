package com.harimu.app

import com.harimu.app.core.network.fallbackDestinationLabels
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Test helper label fallback dialog consent (Fase 13, U-06).
 *
 * Aturan: dialog consent harus menyebut SEMUA destinasi yang mungkin
 * menerima data pengguna, bukan hanya destinasi utama — karena provider
 * efektif baru dipilih saat eksekusi (ProviderChain), setelah consent
 * diberikan. Label yang dikembalikan adalah nama provider dari katalog
 * yang sama dengan kartu diagnostik + "coba provider lain" (C-12),
 * dikurangi entri yang sudah ditampilkan sebagai destinasi utama:
 * gateway (untuk CORE-12/13/14) atau host consentDestination
 * (untuk tool langsung NUS-07, CORE-15, CORE-16).
 */
class ProviderFallbackLabelsTest {

    @Test
    fun core13MenyebutFrankfurterDanCurrencyApi() {
        assertEquals(
            listOf("Frankfurter", "Currency-api"),
            fallbackDestinationLabels("CORE-13", null)
        )
    }

    @Test
    fun core14MenyebutFreeDictionaryDanWiktionary() {
        assertEquals(
            listOf("Free Dictionary", "Wiktionary"),
            fallbackDestinationLabels("CORE-14", null)
        )
    }

    @Test
    fun core12MenyebutNominatim() {
        assertEquals(
            listOf("Nominatim"),
            fallbackDestinationLabels("CORE-12", null)
        )
    }

    @Test
    fun nus07MenyebutDevapiSaja() {
        assertEquals(
            listOf("devapi.id"),
            fallbackDestinationLabels("NUS-07", "api-sekolah-indonesia.vercel.app")
        )
    }

    @Test
    fun core15MenyebutJadwalsholatorgSaja() {
        assertEquals(
            listOf("jadwalsholatorg"),
            fallbackDestinationLabels("CORE-15", "api.myquran.com")
        )
    }

    @Test
    fun core16MenyebutVanmasonSaja() {
        assertEquals(
            listOf("vanmason"),
            fallbackDestinationLabels("CORE-16", "alamat.thecloudalert.com")
        )
    }

    @Test
    fun nus10TanpaDestinasiUtamaMenyebutSemuaProvider() {
        // NUS-10 nyata: requiresUploadConsent=false (tidak ada dialog), jadi
        // kasus ini hanya mendokumentasikan perilaku murni helper: tanpa
        // destinasi utama, semua provider rantai dikembalikan.
        assertEquals(
            listOf("Quran API", "jsDelivr", "Quran Cloud", "Firebase"),
            fallbackDestinationLabels("NUS-10", null)
        )
    }

    @Test
    fun fungsiTanpaRantaiMengembalikanKosong() {
        assertEquals(emptyList<String>(), fallbackDestinationLabels("CORE-11", null))
        assertEquals(emptyList<String>(), fallbackDestinationLabels("NUS-06", "doa-doa-api-ahmadramadhan.fly.dev"))
        assertEquals(emptyList<String>(), fallbackDestinationLabels("TIDAK-ADA", null))
    }
}
