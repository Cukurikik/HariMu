package com.harimu.app

import android.app.Application
import com.harimu.app.core.design.nusantara.MapQuakePin
import com.harimu.app.core.design.nusantara.NusantaraMapProjection
import com.harimu.app.core.design.nusantara.PRESET_CITIES
import com.harimu.app.core.design.nusantara.mapPins
import com.harimu.app.core.design.nusantara.nearestQuakePin
import com.harimu.app.core.design.nusantara.parseMapAsset
import com.harimu.app.core.nusantara.Earthquake
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * GERBANG PETA Fase 8 — ditulis DULU (RED-GREEN) sebelum UI peta apa pun.
 * Membuktikan: (i) proyeksi equirectangular lat/lon → titik bekerja untuk 5 kota
 * preset + gempa contoh, (ii) parsing string koordinat BMKG ("lat,lon") pada
 * format nyata, (iii) aset garis pantai `nusantara_map.json` (Natural Earth 50m,
 * domain publik) termuat dan kelima kota preset berada di darat (dalam toleransi
 * garis pantai skematik 0,02° — kota pesisir seperti Surabaya duduk tepat di
 * garis pantai pada presisi data ini).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class NusantaraMapProjectionTest {

    // --- Proyeksi ---

    @Test
    fun projectMapsBboxCornersToEdges() {
        // Sudut barat laut bbox (6°LU, 95°BT) -> pojok kiri atas (0, 0).
        val (xNw, yNw) = NusantaraMapProjection.project(6.0, 95.0)
        assertEquals(0.0, xNw, 1e-9)
        assertEquals(0.0, yNw, 1e-9)
        // Sudut tenggara bbox (11°LS, 141°BT) -> pojok kanan bawah (1, 1).
        val (xSe, ySe) = NusantaraMapProjection.project(-11.0, 141.0)
        assertEquals(1.0, xSe, 1e-9)
        assertEquals(1.0, ySe, 1e-9)
    }

    @Test
    fun projectMapsPresetCitiesInRelativeOrder() {
        val byName = PRESET_CITIES.associateBy { it.name }
        val jakarta = byName.getValue("Jakarta")
        val bandung = byName.getValue("Bandung")
        val surabaya = byName.getValue("Surabaya")
        val medan = byName.getValue("Medan")
        val makassar = byName.getValue("Makassar")

        fun frac(city: com.harimu.app.core.design.nusantara.PresetCity) =
            NusantaraMapProjection.project(city.lat, city.lon)

        // Semua kota di dalam peta.
        for (city in PRESET_CITIES) {
            val (x, y) = frac(city)
            assertTrue("${city.name} x=$x di luar [0,1]", x in 0.0..1.0)
            assertTrue("${city.name} y=$y di luar [0,1]", y in 0.0..1.0)
        }
        // Barat -> timur: Medan < Jakarta < Surabaya < Makassar.
        val (xMedan, _) = frac(medan)
        val (xJakarta, yJakarta) = frac(jakarta)
        val (xSurabaya, _) = frac(surabaya)
        val (xMakassar, _) = frac(makassar)
        assertTrue(xMedan < xJakarta)
        assertTrue(xJakarta < xSurabaya)
        assertTrue(xSurabaya < xMakassar)
        // Utara -> selatan: Medan (3,6°LU) di atas Jakarta; Bandung di bawah Jakarta.
        val (_, yMedan) = frac(medan)
        val (_, yBandung) = frac(bandung)
        assertTrue(yMedan < yJakarta)
        assertTrue(yBandung > yJakarta)
        // Jakarta-Bandung jauh lebih dekat daripada Jakarta-Makassar.
        val dJktBdg = abs(xJakarta - frac(bandung).first) + abs(yJakarta - yBandung)
        val dJktMks = abs(xJakarta - xMakassar) + abs(yJakarta - frac(makassar).second)
        assertTrue(dJktBdg < dJktMks)
    }

    @Test
    fun projectRoundTripsWithinTolerance() {
        for (city in PRESET_CITIES) {
            val (x, y) = NusantaraMapProjection.project(city.lat, city.lon)
            val (lat, lon) = NusantaraMapProjection.unproject(x, y)
            assertEquals(city.lat, lat, 1e-9)
            assertEquals(city.lon, lon, 1e-9)
        }
        val (lat, lon) = NusantaraMapProjection.unproject(0.5, 0.5)
        assertEquals(-2.5, lat, 1e-9)
        assertEquals(118.0, lon, 1e-9)
    }

    @Test
    fun isInsideBboxRejectsOutsideCoordinates() {
        assertTrue(NusantaraMapProjection.isInside(-6.2, 106.8))
        assertTrue(NusantaraMapProjection.isInside(3.59, 98.67))
        assertFalse(NusantaraMapProjection.isInside(6.01, 106.8))
        assertFalse(NusantaraMapProjection.isInside(-11.01, 106.8))
        assertFalse(NusantaraMapProjection.isInside(-6.2, 94.99))
        assertFalse(NusantaraMapProjection.isInside(-6.2, 141.01))
        // Gempa di luar Indonesia (mis. Pasifik) bukan di dalam bbox.
        assertFalse(NusantaraMapProjection.isInside(-2.0, 150.0))
    }

    // --- Parsing koordinat BMKG ("lat,lon") ---

    @Test
    fun parseBmkgCoordinatesParsesRealFormats() {
        // Format nyata feed BMKG: "lat,lon" desimal.
        assertEquals(-3.98 to 121.75, NusantaraMapProjection.parseBmkgCoordinates("-3.98,121.75"))
        assertEquals(-0.61 to 120.12, NusantaraMapProjection.parseBmkgCoordinates("-0.61,120.12"))
        // Spasi di sekitar angka ditoleransi.
        assertEquals(-6.2 to 106.84, NusantaraMapProjection.parseBmkgCoordinates("  -6.20, 106.84  "))
        // Nol dan tanda plus.
        assertEquals(0.0 to 100.0, NusantaraMapProjection.parseBmkgCoordinates("0,100"))
    }

    @Test
    fun parseBmkgCoordinatesRejectsInvalid() {
        assertNull(NusantaraMapProjection.parseBmkgCoordinates(""))
        assertNull(NusantaraMapProjection.parseBmkgCoordinates("   "))
        assertNull(NusantaraMapProjection.parseBmkgCoordinates("abc"))
        assertNull(NusantaraMapProjection.parseBmkgCoordinates("1,2,3"))
        assertNull(NusantaraMapProjection.parseBmkgCoordinates("6.20"))
        assertNull(NusantaraMapProjection.parseBmkgCoordinates(","))
        assertNull(NusantaraMapProjection.parseBmkgCoordinates("null"))
        // Di luar rentang geografis.
        assertNull(NusantaraMapProjection.parseBmkgCoordinates("-91,0"))
        assertNull(NusantaraMapProjection.parseBmkgCoordinates("0,181"))
        assertNull(NusantaraMapProjection.parseBmkgCoordinates("12.5,abc"))
    }

    // --- Aset garis pantai ---

    @Test
    fun mapAssetParsesAndContainsLand() {
        val text = RuntimeEnvironment.getApplication().assets
            .open("nusantara_map.json").bufferedReader().readText()
        val asset = parseMapAsset(text)
        assertTrue("bbox harus 95,-11,141,6", asset.bbox == listOf(95.0, -11.0, 141.0, 6.0))
        assertTrue("poligon terlalu sedikit: ${asset.polygons.size}", asset.polygons.size >= 10)
        val totalPoints = asset.polygons.sumOf { it.size }
        assertTrue("titik terlalu sedikit: $totalPoints", totalPoints >= 500)
        // Semua titik di dalam bbox.
        for (polygon in asset.polygons) {
            for (point in polygon) {
                assertTrue(point[0] in 95.0..141.0)
                assertTrue(point[1] in -11.0..6.0)
            }
        }
    }

    @Test
    fun presetCitiesAreOnLandWithinCoastTolerance() {
        val text = RuntimeEnvironment.getApplication().assets
            .open("nusantara_map.json").bufferedReader().readText()
        val asset = parseMapAsset(text)
        for (city in PRESET_CITIES) {
            assertTrue(
                "${city.name} (${city.lat}, ${city.lon}) tidak di darat peta",
                isOnLand(city.lon, city.lat, asset.polygons, COAST_TOLERANCE_DEG)
            )
        }
    }

    @Test
    fun isOnLandRejectsOpenSea() {
        val text = RuntimeEnvironment.getApplication().assets
            .open("nusantara_map.json").bufferedReader().readText()
        val asset = parseMapAsset(text)
        // Samudra Hindia di barat Sumatra dan Pasifik di timur Halmahera.
        assertFalse(isOnLand(100.0, -5.0, asset.polygons, COAST_TOLERANCE_DEG))
        assertFalse(isOnLand(130.0, 0.0, asset.polygons, COAST_TOLERANCE_DEG))
    }

    // --- Pin gempa ---

    @Test
    fun mapPinsKeepsOnlyParseableInBboxQuakes() {
        val now = 1_768_968_000_000L // 2026-01-21 11:00 WIB
        val quakes = listOf(
            quake("5.2", "-3.98,121.75", "2026-01-21T10:00:00+07:00"),
            quake("4.1", "-6.20,106.84", "2026-01-20T08:00:00+07:00"),
            quake("3.3", "", "2026-01-21T09:00:00+07:00"),
            quake("6.0", "-2.00,150.00", "2026-01-21T09:30:00+07:00")
        )
        val result = mapPins(quakes, now)
        assertEquals(2, result.pins.size)
        assertEquals(-3.98, result.pins[0].lat, 1e-9)
        assertEquals(121.75, result.pins[0].lon, 1e-9)
        assertEquals(5.2, result.pins[0].magnitude, 1e-9)
        assertEquals(2, result.unmapped.size)
    }

    @Test
    fun mapPinsMarksRecentQuakes() {
        val now = 1_768_968_000_000L // 2026-01-21 11:00 WIB
        val fresh = quake("5.0", "-3.98,121.75", "2026-01-21T10:30:00+07:00")
        val old = quake("4.0", "-6.20,106.84", "2026-01-20T08:00:00+07:00")
        val broken = quake("4.5", "-3.98,121.75", "bukan-tanggal")
        val result = mapPins(listOf(fresh, old, broken), now)
        assertTrue(result.pins[0].isRecent)
        assertFalse(result.pins[1].isRecent)
        assertFalse(result.pins[2].isRecent)
    }

    @Test
    fun nearestQuakePinPicksClosestToCity() {
        val jakarta = PRESET_CITIES.first { it.name == "Jakarta" }
        val pins = listOf(
            MapQuakePin(
                quake("5.2", "-3.98,121.75", "2026-01-21T10:00:00+07:00"),
                -3.98,
                121.75,
                5.2,
                false
            ),
            MapQuakePin(
                quake("4.1", "-6.20,106.84", "2026-01-20T08:00:00+07:00"),
                -6.20,
                106.84,
                4.1,
                false
            )
        )
        assertEquals(4.1, nearestQuakePin(jakarta, pins)?.magnitude ?: -1.0, 1e-9)
        val makassar = PRESET_CITIES.first { it.name == "Makassar" }
        assertEquals(5.2, nearestQuakePin(makassar, pins)?.magnitude ?: -1.0, 1e-9)
    }

    @Test
    fun nearestQuakePinNullWhenNoPins() {
        val jakarta = PRESET_CITIES.first { it.name == "Jakarta" }
        assertNull(nearestQuakePin(jakarta, emptyList()))
    }

    private fun quake(magnitude: String, coordinates: String, dateTime: String) = Earthquake(
        magnitude = magnitude,
        depth = "10 km",
        region = "Uji",
        date = "21 Jan 2026",
        time = "10:00:00 WIB",
        dateTime = dateTime,
        coordinates = coordinates,
        potential = "",
        felt = "",
        shakemap = ""
    )

    companion object {
        /**
         * Toleransi garis pantai skematik (0,02° ≈ 2,2 km): kota pesisir seperti
         * Surabaya duduk tepat di garis pantai pada presisi data Natural Earth 50m
         * yang disederhanakan, sehingga titiknya boleh berjarak sejauh ini dari
         * tepi poligon dan tetap dihitung "di darat".
         */
        const val COAST_TOLERANCE_DEG = 0.02
    }
}

/** Ray casting + jarak ke tepi terdekat (khusus test gerbang; bukan kode produksi). */
private fun isOnLand(lon: Double, lat: Double, polygons: List<List<List<Double>>>, toleranceDeg: Double): Boolean {
    for (polygon in polygons) {
        if (pointInPolygon(lon, lat, polygon)) return true
        for (i in polygon.indices) {
            val a = polygon[i]
            val b = polygon[(i + 1) % polygon.size]
            if (segmentDistance(lon, lat, a[0], a[1], b[0], b[1]) <= toleranceDeg) return true
        }
    }
    return false
}

private fun pointInPolygon(lon: Double, lat: Double, polygon: List<List<Double>>): Boolean {
    var inside = false
    var j = polygon.size - 1
    for (i in polygon.indices) {
        val (xi, yi) = polygon[i]
        val (xj, yj) = polygon[j]
        if ((yi > lat) != (yj > lat) &&
            lon < (xj - xi) * (lat - yi) / (yj - yi) + xi
        ) {
            inside = !inside
        }
        j = i
    }
    return inside
}

private fun segmentDistance(px: Double, py: Double, x1: Double, y1: Double, x2: Double, y2: Double): Double {
    val dx = x2 - x1
    val dy = y2 - y1
    if (dx == 0.0 && dy == 0.0) return kotlin.math.hypot(px - x1, py - y1)
    // Kurung di sekitar pembagian: `.coerceIn` mengikat ke penyebut bila tanpa
    // kurung, sehingga t tidak pernah dijepit ke [0,1] dan jarak diukur ke garis
    // tak berhingga, bukan ke segmen (laut lepas ikut "di darat").
    val t = (((px - x1) * dx + (py - y1) * dy) / (dx * dx + dy * dy))
        .coerceIn(0.0, 1.0)
    return kotlin.math.hypot(px - (x1 + t * dx), py - (y1 + t * dy))
}
