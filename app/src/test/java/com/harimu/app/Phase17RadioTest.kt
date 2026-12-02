package com.harimu.app

import com.harimu.app.core.discovery.RadioStation
import com.harimu.app.feature.tools.RadioViewModel
import com.harimu.app.feature.tools.upgradeStreamUrlToHttps
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Test M-01 (Fase 17, temuan Fase 16 — naik ke HIGH setelah diukur:
 * 73 dari 100 stasiun terpopuler memakai `http://`, yang selalu gagal
 * karena cleartext diblokir, dan kegagalan itu diam):
 *
 * - URL stream `http://` dinaikkan ke `https://` saat stasiun dipilih.
 * - Kegagalan putar (`onPlayerError`) tersimpan di state dan dibersihkan
 *   saat stasiun dipilih ulang / pemutaran dihentikan.
 */
class Phase17RadioTest {

    private fun station(url: String) = RadioStation(
        stationUuid = "uuid-1",
        name = "Stasiun Uji",
        streamUrl = url,
        homepage = null,
        favicon = null,
        tags = null,
        country = "Indonesia",
        language = "Indonesian",
        votes = 10,
        bitrate = 128,
        codec = "MP3",
        clickCount = 0
    )

    @Test
    fun httpUpgradedToHttps() {
        assertEquals(
            "https://stream.example.test:8000/live",
            upgradeStreamUrlToHttps("http://stream.example.test:8000/live")
        )
    }

    @Test
    fun httpsAndOtherSchemesUntouched() {
        assertEquals("https://stream.example.test/live", upgradeStreamUrlToHttps("https://stream.example.test/live"))
        assertEquals("", upgradeStreamUrlToHttps(""))
        assertEquals("  https://x.test/  ".trim(), upgradeStreamUrlToHttps("  https://x.test/  "))
        assertEquals("https://x.test/", upgradeStreamUrlToHttps("  http://x.test/  "))
    }

    @Test
    fun selectStationUpgradesHttpToHttps() {
        val vm = RadioViewModel()
        vm.selectStation(station("http://stream.example.test:8000/live"))
        assertEquals(
            "https://stream.example.test:8000/live",
            vm.state.value.playingStation?.streamUrl
        )
        assertNull(vm.state.value.playbackError)
    }

    @Test
    fun playbackErrorSurfacesAndClears() {
        val vm = RadioViewModel()
        vm.selectStation(station("https://stream.example.test/live"))
        vm.setPlaybackError("tidak bisa diputar")
        assertEquals("tidak bisa diputar", vm.state.value.playbackError)
        assertFalse(vm.state.value.isPlaying)

        vm.selectStation(station("https://stream.example.test/live"))
        assertNull(vm.state.value.playbackError)

        vm.setPlaybackError("tidak bisa diputar")
        vm.stop()
        assertNull(vm.state.value.playbackError)
        assertNull(vm.state.value.playingStation)
    }
}
