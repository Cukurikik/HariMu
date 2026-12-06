package com.harimu.app

import com.harimu.app.core.map.DirectOpenSkyJson
import com.harimu.app.core.map.DirectRainViewerJson
import com.harimu.app.core.map.INDONESIA_BBOX
import com.harimu.app.core.map.MapBbox
import com.harimu.app.core.map.MapConfig
import com.harimu.app.core.network.ApiErrorKind
import com.harimu.app.core.network.HarimuHttpException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Parser + logika murni peta (G3-B) — tanpa jaringan nyata.
 *
 * Fixture RainViewer memakai bentuk live VERBATIM dari
 * `api.rainviewer.com/public/weather-maps.json` (diverifikasi G3-B
 * 2026-12-07 ~03:39 WIB): version 2.0, generated 1796589322, host
 * tilecache.rainviewer.com, 13 frame masa lalu (di sini dipangkas ke 3),
 * nowcast kosong. Fixture OpenSky memakai bentuk live VERBATIM dari
 * `/states/all` bbox Indonesia (callsign TGW584/BTK6724/IGO1027
 * diverifikasi 2026-12-07 ~03:39 WIB) + satu state tanpa koordinat
 * (harus dibuang) + satu state dengan baro_altitude null.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class MapDataTest {

    @Test
    fun parseRainViewerFramesMapsVerifiedShape() {
        val frames = DirectRainViewerJson.parseFrames(RAINVIEWER_JSON)
        assertEquals("https://tilecache.rainviewer.com", frames.host)
        assertEquals(1796589322L, frames.generated)
        assertEquals(3, frames.past.size)
        assertEquals("/v2/radar/1796587800", frames.past[0].path)
        assertEquals(1796587800L, frames.past[0].time)
        assertEquals("/v2/radar/1796589000", frames.past[2].path)
        assertEquals(1796589000L, frames.past[2].time)
        assertTrue("nowcast live kosong", frames.nowcast.isEmpty())
        assertFalse("langsung bukan mock", frames.mock)
        assertEquals("frame terbaru = terakhir", "/v2/radar/1796589000", frames.latestPast()!!.path)
    }

    @Test
    fun parseRainViewerFramesRejectsMalformedJson() {
        try {
            DirectRainViewerJson.parseFrames("{bukan json")
            fail("JSON rusak harus melempar")
        } catch (error: HarimuHttpException) {
            assertEquals(ApiErrorKind.INVALID_RESPONSE, error.kind)
        }
    }

    @Test
    fun parseRainViewerFramesRejectsMissingHost() {
        try {
            DirectRainViewerJson.parseFrames(
                """{"version":"2.0","generated":1,"radar":{"past":[],"nowcast":[]}}"""
            )
            fail("host hilang harus melempar")
        } catch (error: HarimuHttpException) {
            assertEquals(ApiErrorKind.INVALID_RESPONSE, error.kind)
        }
    }

    @Test
    fun parseOpenSkyStatesMapsVerifiedShapeAndDropsNoPosition() {
        val result = DirectOpenSkyJson.parseStates(OPENSKY_JSON)
        assertEquals(1796589322L, result.serverTime)
        assertEquals("state tanpa koordinat harus dibuang", 2, result.states.size)

        val first = result.states[0]
        assertEquals("7c6b2d", first.icao24)
        assertEquals("callsign harus di-trim", "TGW584", first.callsign)
        assertEquals("Indonesia", first.originCountry)
        assertEquals(106.65, first.longitude, 0.0)
        assertEquals(-6.12, first.latitude, 0.0)
        assertEquals(10668.0, first.baroAltitude!!, 0.0)
        assertFalse(first.onGround)
        assertEquals(232.5, first.velocity!!, 0.0)
        assertEquals(95.0, first.trueTrack!!, 0.0)
        assertEquals(10972.8, first.geoAltitude!!, 0.0)
        assertEquals("1000", first.squawk)

        val second = result.states[1]
        assertEquals("callsign ber-spasi harus di-trim", "IGO1027", second.callsign)
        assertNull("baro_altitude null harus tetap null", second.baroAltitude)
        assertEquals(10058.4, second.geoAltitude!!, 0.0)
    }

    @Test
    fun parseOpenSkyStatesDropsShortVectors() {
        val result = DirectOpenSkyJson.parseStates(
            """{"time":1,"states":[["abc123","TEST1"],null]}"""
        )
        assertTrue("vektor pendek + null harus dibuang", result.states.isEmpty())
    }

    @Test
    fun parseOpenSkyStatesRejectsMalformedJson() {
        try {
            DirectOpenSkyJson.parseStates("{bukan json")
            fail("JSON rusak harus melempar")
        } catch (error: HarimuHttpException) {
            assertEquals(ApiErrorKind.INVALID_RESPONSE, error.kind)
        }
    }

    @Test
    fun openSkyCreditCostFollowsDocumentedTiers() {
        assertEquals(1, MapBbox(0.0, 0.0, 5.0, 5.0).openSkyCreditCost())
        assertEquals(2, MapBbox(0.0, 0.0, 10.0, 10.0).openSkyCreditCost())
        assertEquals(3, MapBbox(0.0, 0.0, 20.0, 20.0).openSkyCreditCost())
        assertEquals("tepat 25 sq° = 1", 1, MapBbox(0.0, 0.0, 5.0, 5.0).openSkyCreditCost())
        assertEquals("sedikit di atas 25 sq° = 2", 2, MapBbox(0.0, 0.0, 5.0, 5.000001).openSkyCreditCost())
        assertEquals(4, INDONESIA_BBOX.openSkyCreditCost())
        assertEquals("bbox Indonesia 17 x 46 = 782 sq°", 782.0, INDONESIA_BBOX.areaSqDegrees(), 0.0)
    }

    @Test
    fun bboxRequireValidRejectsBadBounds() {
        INDONESIA_BBOX.requireValid()
        try {
            MapBbox(6.0, 95.0, -11.0, 141.0).requireValid()
            fail("latMin >= latMax harus melempar")
        } catch (error: IllegalArgumentException) {
            assertTrue(error.message!!.contains("latMin"))
        }
        try {
            MapBbox(-11.0, 200.0, 6.0, 141.0).requireValid()
            fail("lon di luar -180..180 harus melempar")
        } catch (error: IllegalArgumentException) {
            assertTrue(error.message!!.contains("lonMin"))
        }
    }

    @Test
    fun cartoStyleUrlUsesKeyOnlyWhenPresent() {
        assertEquals(
            "tanpa kunci = URL polos (notice CARTO)",
            "https://basemaps.cartocdn.com/gl/voyager-gl-style/style.json",
            MapConfig.cartoStyleUrl("")
        )
        assertEquals(
            "dengan kunci = query ?key=",
            "https://basemaps.cartocdn.com/gl/voyager-gl-style/style.json?key=test-key-123",
            MapConfig.cartoStyleUrl("test-key-123")
        )
    }

    @Test
    fun radarTileUrlFollowsOfficialTemplate() {
        assertEquals(
            "https://tilecache.rainviewer.com/v2/radar/1796589000/512/2/2/1/2/1_1.png",
            MapConfig.radarTileUrl("https://tilecache.rainviewer.com", "/v2/radar/1796589000", 2, 2, 1)
        )
        assertEquals(
            "https://tilecache.rainviewer.com/v2/radar/1796589000/512/{z}/{x}/{y}/2/1_1.png",
            MapConfig.radarTileUrlTemplate("https://tilecache.rainviewer.com", "/v2/radar/1796589000")
        )
    }

    companion object {
        const val RAINVIEWER_JSON = """{"version":"2.0","generated":1796589322,"host":"https://tilecache.rainviewer""" +
            """.com","radar":{"past":[{"time":1796587800,"path":"/v2/radar/1796587800"},{"t""" +
            """ime":1796588400,"path":"/v2/radar/1796588400"},{"time":1796589000,"path":"/v""" +
            """2/radar/1796589000"}],"nowcast":[]},"satellite":{"infrared":[]}}"""

        const val OPENSKY_JSON = """{"time":1796589322,"states":[["7c6b2d","TGW584 ","Indonesia",1796589300,1796""" +
            """589322,106.65,-6.12,10668.0,false,232.5,95.0,0.0,null,10972.8,"1000",false,0""" +
            """],["8a03cb","BTK6724","Indonesia",1796589300,1796589322,null,null,null,false""" +
            """,null,null,null,null,null,"1000",false,0],["abc123","  IGO1027  ","Indonesia""" +
            """",1796589300,1796589322,115.21,-8.74,null,false,218.9,135.0,3.4,null,10058.4""" +
            ""","1000",false,0]]}"""
    }
}
