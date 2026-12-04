package com.harimu.app.core.design.nusantara

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.harimu.app.R
import com.harimu.app.core.design.HariMuColors
import com.harimu.app.core.design.HariMuThemeTokens
import com.harimu.app.core.design.MonoTextStyle
import com.harimu.app.core.nusantara.Earthquake
import com.harimu.app.core.nusantara.WeatherForecast
import java.time.OffsetDateTime
import kotlin.math.cos
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Peta skematik Nusantara (Fase 8) — proyeksi + data murni untuk layar Peta Nusantara.
 *
 * Proyeksi equirectangular atas bbox [95°BT, -11°LS, 141°BT, 6°LU]: (0, 0) adalah
 * barat laut, (1, 1) tenggara. Garis pantai digambar dari aset
 * `assets/nusantara_map.json` (Natural Earth 50m, domain publik, disederhanakan)
 * — BUKAN library peta, BUKAN ubin dari jaringan.
 *
 * Semua fungsi di sini murni dan teruji di [NusantaraMapProjectionTest] (gerbang peta):
 * tidak ada data simulasi — pin hanya dibuat dari gempa BMKG yang sebenarnya.
 */

/** Proyeksi equirectangular lat/lon <-> pecahan posisi peta [0, 1]. */
object NusantaraMapProjection {
    const val MIN_LONGITUDE = 95.0
    const val MAX_LONGITUDE = 141.0
    const val MIN_LATITUDE = -11.0
    const val MAX_LATITUDE = 6.0

    /** lat/lon -> (x, y) pecahan; (0, 0) barat laut, (1, 1) tenggara. */
    fun project(latitude: Double, longitude: Double): Pair<Double, Double> {
        val x = (longitude - MIN_LONGITUDE) / (MAX_LONGITUDE - MIN_LONGITUDE)
        val y = (MAX_LATITUDE - latitude) / (MAX_LATITUDE - MIN_LATITUDE)
        return x to y
    }

    /** (x, y) pecahan -> (lat, lon); kebalikan persis dari [project]. */
    fun unproject(x: Double, y: Double): Pair<Double, Double> {
        val latitude = MAX_LATITUDE - y * (MAX_LATITUDE - MIN_LATITUDE)
        val longitude = MIN_LONGITUDE + x * (MAX_LONGITUDE - MIN_LONGITUDE)
        return latitude to longitude
    }

    /** True bila koordinat berada di dalam bbox peta (batas inklusif). */
    fun isInside(latitude: Double, longitude: Double): Boolean =
        latitude in MIN_LATITUDE..MAX_LATITUDE && longitude in MIN_LONGITUDE..MAX_LONGITUDE

    /**
     * Parse string koordinat BMKG "lat,lon" (mis. "-3.98,121.75"); spasi di sekitar
     * angka ditoleransi. Null bila format salah atau di luar rentang geografis
     * (lat -90..90, lon -180..180).
     */
    fun parseBmkgCoordinates(raw: String?): Pair<Double, Double>? {
        if (raw.isNullOrBlank()) return null
        val parts = raw.split(",")
        if (parts.size != 2) return null
        val lat = parts[0].trim().toDoubleOrNull() ?: return null
        val lon = parts[1].trim().toDoubleOrNull() ?: return null
        if (lat !in -90.0..90.0 || lon !in -180.0..180.0) return null
        return lat to lon
    }
}

/**
 * Kota preset peta — lima kota kunci yang jadi jangkar geografi layar.
 *
 * Koordinat adalah pusat kota (bukan kantor kelurahan). Kode adm4 adalah id
 * kelurahan emsifa (tanpa titik, persis seperti yang dikirim aplikasi ke BMKG
 * lewat [com.harimu.app.core.nusantara.WeatherRepository.load]) dan terverifikasi
 * dari data wilayah emsifa (api-wilayah-indonesia, gh-pages):
 * - Jakarta: kelurahan GONDANGDIA, Menteng, Jakarta Pusat (3173020004)
 * - Bandung: kelurahan BRAGA, Sumur Bandung, Kota Bandung (3273170001)
 * - Surabaya: kelurahan KETABANG, Genteng, Kota Surabaya (3578190002) — pusat kota
 *   Tunjungan; titiknya duduk di garis pantai skematik (lihat toleransi gerbang)
 * - Medan: kelurahan MESJID, Medan Kota, Kota Medan (1275060007) — Mesjid Raya
 * - Makassar: kelurahan LOSARI, Ujung Pandang, Kota Makassar (7371050002) — Losari
 */
data class PresetCity(
    val name: String,
    val lat: Double,
    val lon: Double,
    /** Kode adm4 BMKG (id kelurahan emsifa, tanpa titik) untuk chip cuaca. */
    val adm4: String,
    /** Nama kota untuk pencarian jadwal sholat MyQuran. */
    val prayerCity: String
)

val PRESET_CITIES: List<PresetCity> = listOf(
    PresetCity("Jakarta", -6.2088, 106.8456, "3173020004", "Jakarta"),
    PresetCity("Bandung", -6.9175, 107.6191, "3273170001", "Bandung"),
    PresetCity("Surabaya", -7.26, 112.74, "3578190002", "Surabaya"),
    PresetCity("Medan", 3.5952, 98.6722, "1275060007", "Medan"),
    PresetCity("Makassar", -5.1477, 119.4327, "7371050002", "Makassar")
)

// --- Aset garis pantai ---

@Serializable
private data class MapAssetJson(val bbox: List<Double>, val polygons: List<List<List<Double>>>)

/**
 * Aset garis pantai: bbox [minLon, minLat, maxLon, maxLat] dan poligon daratan,
 * tiap titik [lon, lat]. Di-parse dari `assets/nusantara_map.json`.
 */
data class NusantaraMapAsset(val bbox: List<Double>, val polygons: List<List<List<Double>>>)

/** Parse teks JSON aset garis pantai; field yang tidak dikenal diabaikan. */
fun parseMapAsset(text: String): NusantaraMapAsset {
    val decoded = Json { ignoreUnknownKeys = true }.decodeFromString<MapAssetJson>(text)
    return NusantaraMapAsset(bbox = decoded.bbox, polygons = decoded.polygons)
}

// --- Pin gempa ---

/** Satu gempa yang berhasil dipetakan (koordinat ter-parse + di dalam bbox). */
data class MapQuakePin(
    val quake: Earthquake,
    val lat: Double,
    val lon: Double,
    val magnitude: Double,
    /** True bila gempa terjadi dalam 1 jam terakhir (dari [MapPins] dibuat). */
    val isRecent: Boolean
)

/** Hasil pemetaan gempa: pin yang tampil di peta + gempa yang tidak bisa dipetakan. */
data class MapPins(val pins: List<MapQuakePin>, val unmapped: List<Earthquake>)

/** Gempa dianggap "baru" bila terjadi dalam jendela ini sebelum [nowMillis]. */
private const val RECENT_QUAKE_WINDOW_MILLIS = 60 * 60 * 1000L

/**
 * Petakan gempa BMKG ke pin peta (urutan masukan dipertahankan). Gempa masuk
 * [MapPins.unmapped] bila koordinatnya tidak ter-parse, magnitudonya tidak
 * ter-parse, atau posisinya di luar bbox peta — tidak pernah dibuat pin palsu.
 * [MapQuakePin.isRecent] true hanya untuk gempa dalam 1 jam terakhir.
 */
fun mapPins(quakes: List<Earthquake>, nowMillis: Long = System.currentTimeMillis()): MapPins {
    val pins = mutableListOf<MapQuakePin>()
    val unmapped = mutableListOf<Earthquake>()
    for (quake in quakes) {
        val coords = NusantaraMapProjection.parseBmkgCoordinates(quake.coordinates)
        val magnitude = quake.magnitude.trim().toDoubleOrNull()
        if (coords == null ||
            magnitude == null ||
            !NusantaraMapProjection.isInside(coords.first, coords.second)
        ) {
            unmapped += quake
            continue
        }
        val (lat, lon) = coords
        val quakeMillis = runCatching {
            OffsetDateTime.parse(quake.dateTime).toInstant().toEpochMilli()
        }.getOrNull()
        val isRecent = quakeMillis != null &&
            quakeMillis <= nowMillis &&
            nowMillis - quakeMillis <= RECENT_QUAKE_WINDOW_MILLIS
        pins += MapQuakePin(quake = quake, lat = lat, lon = lon, magnitude = magnitude, isRecent = isRecent)
    }
    return MapPins(pins = pins, unmapped = unmapped)
}

/**
 * Gempa terdekat dari sebuah kota (jarak equirectangular sederhana atas derajat,
 * cukup untuk label "gempa terdekat" di kartu kota — bukan jarak geodesik).
 * Null bila tidak ada pin.
 */
fun nearestQuakePin(city: PresetCity, pins: List<MapQuakePin>): MapQuakePin? {
    if (pins.isEmpty()) return null
    val latRad = Math.toRadians(city.lat)
    return pins.minByOrNull { pin ->
        val dLat = pin.lat - city.lat
        val dLon = (pin.lon - city.lon) * cos(latRad)
        dLat * dLat + dLon * dLon
    }
}

/** Lapisan peta yang bisa dinyalakan/dimatikan dari hub (tombol lapisan). */
enum class MapLayer {
    QUAKE,
    WEATHER,
    PRAYER
}

/**
 * Peta skematik Nusantara: laut + daratan dari aset garis pantai (Canvas +
 * `drawWithCache`, path dibangun sekali per ukuran/aset), pin gempa + penanda kota
 * sebagai node Compose (bukan gambar) sehingga punya semantics, contentDescription,
 * dan aksi klik.
 *
 * Warna laut/darat diambil dari token peta ([HariMuColors]) sesuai tema — warna peta
 * adalah data (laut/darat), bukan hiasan. Bila [asset] null (aset belum termuat),
 * peta menampilkan laut saja; pemuat aset adalah tanggung jawab pemanggil.
 */
@Composable
fun NusantaraMapView(
    asset: NusantaraMapAsset?,
    pins: List<MapQuakePin>,
    cities: List<PresetCity>,
    selectedCity: PresetCity?,
    cityWeather: Map<String, WeatherForecast>,
    showQuakes: Boolean,
    showWeather: Boolean,
    showPrayer: Boolean,
    selectedPin: MapQuakePin?,
    onCitySelected: (PresetCity) -> Unit,
    onPinSelected: (MapQuakePin?) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val seaColor = if (isDark) HariMuColors.MapSeaDark else HariMuColors.MapSeaLight
    val landColor = if (isDark) HariMuColors.MapLandDark else HariMuColors.MapLandLight
    val coastColor = if (isDark) HariMuColors.MapCoastDark else HariMuColors.MapCoastLight

    // Denyut pin gempa terbaru: hanya berjalan bila ada pin < 1 jam. Bukan
    // rememberInfiniteTransition — loop LaunchedEffect + animateFloatAsState.
    val hasRecent = pins.any { it.isRecent }
    var pulseUp by remember { mutableStateOf(false) }
    LaunchedEffect(hasRecent) {
        if (!hasRecent) return@LaunchedEffect
        while (true) {
            pulseUp = !pulseUp
            delay(800)
        }
    }
    val pulseScale by animateFloatAsState(
        targetValue = if (pulseUp) 1.5f else 1f,
        animationSpec = tween(durationMillis = 800),
        label = "quakePulse"
    )
    val pulseAlpha by animateFloatAsState(
        targetValue = if (pulseUp) 0f else 0.55f,
        animationSpec = tween(durationMillis = 800),
        label = "quakePulseAlpha"
    )

    val mapContentDesc = stringResource(R.string.nusantara_map_title)
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(HariMuThemeTokens.shapes.card)
            .background(seaColor)
            .drawWithCache {
                val path = Path().apply {
                    asset?.polygons?.forEach { polygon ->
                        polygon.forEachIndexed { index, point ->
                            val (x, y) = NusantaraMapProjection.project(point[1], point[0])
                            val px = (x * size.width).toFloat()
                            val py = (y * size.height).toFloat()
                            if (index == 0) moveTo(px, py) else lineTo(px, py)
                        }
                        close()
                    }
                }
                onDrawBehind {
                    drawPath(path, color = landColor)
                    drawPath(path, color = coastColor, style = Stroke(width = 1.dp.toPx()))
                }
            }
            .semantics { contentDescription = mapContentDesc }
            .testTag("nusantara_map")
    ) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }

        // Pin gempa (lapisan Gempa).
        if (showQuakes) {
            for (pin in pins) {
                val (fracX, fracY) = NusantaraMapProjection.project(pin.lat, pin.lon)
                val xDp = with(density) { (fracX.toFloat() * widthPx).toDp() - 24.dp }
                val yDp = with(density) { (fracY.toFloat() * heightPx).toDp() - 24.dp }
                val pinDesc = stringResource(
                    R.string.nusantara_map_pin_desc,
                    pin.quake.magnitude,
                    pin.quake.region.ifBlank { pin.quake.date }
                )
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .offset { IntOffset(xDp.roundToPx(), yDp.roundToPx()) }
                        .testTag("nusantara_map_pin_${pin.magnitude}")
                        .semantics { contentDescription = pinDesc }
                        .clickable(role = Role.Button) { onPinSelected(pin) },
                    contentAlignment = Alignment.Center
                ) {
                    if (pin.isRecent) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .scale(pulseScale)
                                .background(
                                    color = HariMuColors.MapQuakeRed.copy(alpha = pulseAlpha),
                                    shape = CircleShape
                                )
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = HariMuColors.MapQuakeRed,
                        border = BorderStroke(
                            1.dp,
                            if (pin == selectedPin) Color.White else Color.Transparent
                        ),
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = pin.quake.magnitude,
                                style = MonoTextStyle.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        // Penanda kota (lapisan Sholat): titik emas; kota terpilih berlabel + cincin.
        if (showPrayer) {
            for (city in cities) {
                val (fracX, fracY) = NusantaraMapProjection.project(city.lat, city.lon)
                val xDp = with(density) { (fracX.toFloat() * widthPx).toDp() - 6.dp }
                val yDp = with(density) { (fracY.toFloat() * heightPx).toDp() - 6.dp }
                val isSelected = city == selectedCity
                val cityDesc = stringResource(R.string.nusantara_map_city_desc, city.name)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .offset {
                            IntOffset(
                                (xDp - 18.dp).roundToPx(),
                                (yDp - 18.dp).roundToPx()
                            )
                        }
                        .testTag("nusantara_map_marker_${city.name}")
                        .semantics {
                            contentDescription = cityDesc
                        }
                        .clickable(role = Role.Button) { onCitySelected(city) },
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .border(2.dp, HariMuColors.MapPrayerGold, CircleShape)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .background(HariMuColors.MapPrayerGold, shape = CircleShape)
                    )
                    if (isSelected) {
                        Text(
                            text = city.name,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }
                }
            }
        }

        // Chip cuaca per kota (lapisan Cuaca): suhu dari slot pertama yang punya angka.
        if (showWeather) {
            for (city in cities) {
                val forecast = cityWeather[city.adm4] ?: continue
                val temp = forecast.slots.firstOrNull { it.temperatureC != null }?.temperatureC
                    ?: continue
                val (fracX, fracY) = NusantaraMapProjection.project(city.lat, city.lon)
                val xDp = with(density) { (fracX.toFloat() * widthPx).toDp() + 8.dp }
                val yDp = with(density) { (fracY.toFloat() * heightPx).toDp() - 22.dp }
                Surface(
                    shape = HariMuThemeTokens.shapes.card,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    modifier = Modifier
                        .offset { IntOffset(xDp.roundToPx(), yDp.roundToPx()) }
                        // Chip cuaca mungil (teks 11 sp) — target sentuh
                        // tetap 48 dp (DoD §0.1 no. 7). Dipatok eksplisit
                        // dengan sizeIn: minimumInteractiveComponentSize()
                        // saja tidak terbukti menghasilkan 48 dp terukur
                        // pada chip ini (FinalisasiAccessibilityTest
                        // mapWeatherChipMeetsMinimumTouchTarget).
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("nusantara_map_weather_${city.name}")
                        .clickable(role = Role.Button) { onCitySelected(city) }
                ) {
                    Text(
                        text = "${city.name} $temp°",
                        style = MonoTextStyle.copy(fontSize = 11.sp),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}
