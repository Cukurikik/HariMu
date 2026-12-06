package com.harimu.app

import com.harimu.app.core.toolapi.DedicatedScreenRoute
import com.harimu.app.core.toolapi.ToolGroup
import com.harimu.app.core.toolapi.ToolRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Registry + consent tool peta (G3-B, CORE-31 Radar + CORE-32 Penerbangan).
 *
 * Kedua tool berbagi satu layar peta (rute dibedakan supaya ketukan
 * "Radar Cuaca" membuka layer Radar dan "Penerbangan" membuka layer
 * Penerbangan). Keduanya tool gateway (wajib consent, tanpa destinasi
 * hardcode — gate menampilkan host gateway + label fallback dari
 * OVERRIDE_FUNCTIONS, pola CORE-30 G2-H).
 */
class MapToolTest {

    @Test
    fun core31RadarIsRegisteredAsGatewayTool() {
        val tool = ToolRegistry.findById("CORE-31")
            ?: throw AssertionError("CORE-31 tidak terdaftar")
        assertEquals(ToolGroup.CORE, tool.group)
        assertEquals("CL", tool.engineLabel)
        assertEquals(DedicatedScreenRoute.MAP_RADAR, tool.dedicatedRoute)
        assertTrue("Radar butuh jaringan", tool.requiresNetwork)
        assertTrue("Radar mengirim data ke gateway — wajib consent", tool.requiresUploadConsent)
        assertNull("Radar tool gateway — tanpa destinasi hardcode", tool.consentDestination)
        assertEquals("Radar Cuaca", tool.title(isEnglish = false))
        assertEquals("Weather Radar", tool.title(isEnglish = true))
        assertTrue(tool.description(isEnglish = false).isNotBlank())
        assertTrue(tool.description(isEnglish = true).isNotBlank())
    }

    @Test
    fun core32FlightsIsRegisteredAsGatewayTool() {
        val tool = ToolRegistry.findById("CORE-32")
            ?: throw AssertionError("CORE-32 tidak terdaftar")
        assertEquals(ToolGroup.CORE, tool.group)
        assertEquals("REST", tool.engineLabel)
        assertEquals(DedicatedScreenRoute.MAP_FLIGHTS, tool.dedicatedRoute)
        assertTrue("Penerbangan butuh jaringan", tool.requiresNetwork)
        assertTrue("Penerbangan mengirim data ke gateway — wajib consent", tool.requiresUploadConsent)
        assertNull("Penerbangan tool gateway — tanpa destinasi hardcode", tool.consentDestination)
        assertEquals("Data Penerbangan", tool.title(isEnglish = false))
        assertEquals("Flight Data", tool.title(isEnglish = true))
        assertTrue(tool.description(isEnglish = false).isNotBlank())
        assertTrue(tool.description(isEnglish = true).isNotBlank())
    }
}
