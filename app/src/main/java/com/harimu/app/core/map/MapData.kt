package com.harimu.app.core.map

/**
 * G3-B (LP-08 + LP-09): Peta Interaktif + Radar Cuaca + Data Penerbangan.
 *
 * File ini MURNI (tanpa Android, tanpa MapLibre, tanpa jaringan) supaya
 * seluruh logika — parsing, bounding box, biaya kredit OpenSky, dan
 * pembangunan URL tile — dapat diuji unit tanpa Robolectric.
 *
 * Dua tool, satu layar peta bersama (CORE-31 Radar, CORE-32 Penerbangan):
 * - Radar: RainViewer `api.rainviewer.com/public/weather-maps.json`
 *   (tanpa kunci) → overlay raster tile dari URL frame.
 * - Penerbangan: OpenSky `/states/all` dengan bounding box (SELALU pakai
 *   bbox — tanpa itu respons sangat besar dan boros kredit).
 *
 * Peta dasar: MapLibre Native Android (varian OpenGL ES) + style vector
 * CARTO Voyager. Kunci CARTO TIDAK ada di file ini — diteruskan sebagai
 * parameter dari BuildConfig (baca local.properties, gitignored).
 */

/** Lapisan yang ditampilkan di layar peta bersama. */
enum class MapLayer {
    RADAR,
    FLIGHTS
}

/** Satu frame radar RainViewer (waktu dalam epoch detik, UTC). */
data class RadarFrame(
    /** Path frame, mis. "/v2/radar/1796589000". */
    val path: String,
    /** Epoch detik frame ini. */
    val time: Long
)

/** Hasil `GET api.rainviewer.com/public/weather-maps.json`. */
data class RadarFrames(
    /** Host tile, mis. "https://tilecache.rainviewer.com". */
    val host: String,
    /** Epoch detik saat dokumen dibuat. */
    val generated: Long,
    /** Frame masa lalu (terurut menaik menurut waktu). */
    val past: List<RadarFrame>,
    /** Frame prakiraan (nowcast, bisa kosong). */
    val nowcast: List<RadarFrame>,
    /** True bila data berasal dari mode mock gateway (bukan live). */
    val mock: Boolean = false
) {
    /** Frame terbaru dari masa lalu (yang digambar bila tidak ada pilihan). */
    fun latestPast(): RadarFrame? = past.lastOrNull()
}

/** Satu pesawat dari OpenSky `/states/all` (state vector). */
data class FlightState(
    /** Alamat ICAO 24-bit, mis. "7c6b2d" (huruf kecil, hex). */
    val icao24: String,
    /** Callsign yang sudah di-trim, mis. "GIA648" (bisa kosong). */
    val callsign: String,
    /** Negara asal pesawat. */
    val originCountry: String,
    /** Bujur (selalu ada pada state yang bisa digambar). */
    val longitude: Double,
    /** Lintang (selalu ada pada state yang bisa digambar). */
    val latitude: Double,
    /** Ketinggian barometrik (meter, null bila tidak dilaporkan). */
    val baroAltitude: Double?,
    /** True bila pesawat di darat. */
    val onGround: Boolean,
    /** Kecepatan darat (m/s, null bila tidak dilaporkan). */
    val velocity: Double?,
    /** Arah sebenarnya (derajat, null bila tidak dilaporkan). */
    val trueTrack: Double?,
    /** Laju vertikal (m/s, null bila tidak dilaporkan). */
    val verticalRate: Double?,
    /** Ketinggian geometrik (meter, null bila tidak dilaporkan). */
    val geoAltitude: Double?,
    /** Kode squawk (bisa kosong). */
    val squawk: String
)

/** Hasil `/states/all` setelah dibersihkan (state tanpa koordinat dibuang). */
data class FlightStates(
    val states: List<FlightState>,
    /** Waktu server (epoch detik) dari field `time` respons. */
    val serverTime: Long,
    /** True bila data berasal dari mode mock gateway (bukan live). */
    val mock: Boolean = false
)

/** Kotak pembatas geografis (derajat desimal). */
data class MapBbox(val latMin: Double, val lonMin: Double, val latMax: Double, val lonMax: Double) {
    /** Luas dalam derajat persegi (dipakai penentuan biaya kredit OpenSky). */
    fun areaSqDegrees(): Double = (latMax - latMin) * (lonMax - lonMin)

    /**
     * Biaya kredit OpenSky `/states/all` per panggilan (dokumen resmi
     * `rest.rst`): ≤25 sq° = 1, 25–100 = 2, 100–400 = 3, >400 = 4.
     * Anonim 400 kredit/hari → bbox Indonesia (782 sq°) = 100 panggilan/hari.
     */
    fun openSkyCreditCost(): Int {
        val area = areaSqDegrees()
        return when {
            area <= 25.0 -> 1
            area <= 100.0 -> 2
            area <= 400.0 -> 3
            else -> 4
        }
    }

    /** Validasi sebelum kuota: rentang sah + min < max (pola G2-H). */
    fun requireValid() {
        require(latMin in -90.0..90.0) { "latMin harus -90..90" }
        require(latMax in -90.0..90.0) { "latMax harus -90..90" }
        require(lonMin in -180.0..180.0) { "lonMin harus -180..180" }
        require(lonMax in -180.0..180.0) { "lonMax harus -180..180" }
        require(latMin < latMax) { "latMin harus < latMax" }
        require(lonMin < lonMax) { "lonMin harus < lonMax" }
    }
}

/** Bounding box default: wilayah Indonesia (lat −11..6, lon 95..141). */
val INDONESIA_BBOX: MapBbox = MapBbox(latMin = -11.0, lonMin = 95.0, latMax = 6.0, lonMax = 141.0)

/** Konstanta konfigurasi peta (URL + atribusi). */
object MapConfig {
    /** Style vector CARTO Voyager (data OSM, CDN global). */
    const val CARTO_STYLE_BASE_URL: String = "https://basemaps.cartocdn.com/gl/voyager-gl-style/style.json"

    /**
     * URL style lengkap. Kunci CARTO diteruskan sebagai parameter (dari
     * BuildConfig — bukan hardcode). Bila kunci kosong, URL tanpa `?key=`
     * dikembalikan: CARTO menampilkan notice (bukan basemap) — perilaku
     * yang didokumentasikan, bukan bug. Kunci didapat gratis via email di
     * https://carto.com/basemaps/apikey/ (tanpa akun/kartu).
     */
    fun cartoStyleUrl(apiKey: String): String = if (apiKey.isBlank()) {
        CARTO_STYLE_BASE_URL
    } else {
        "$CARTO_STYLE_BASE_URL?key=$apiKey"
    }

    /** Ukuran tile radar (px) — RainViewer mendukung 256 atau 512. */
    const val RADAR_TILE_SIZE: Int = 512

    /** Skema warna radar (2 = Universal Blue, default dokumentasi). */
    const val RADAR_COLOR_SCHEME: Int = 2

    /** Opsi tile radar `{smooth}_{snow}` (1_1 = halus + salju). */
    const val RADAR_TILE_OPTIONS: String = "1_1"

    /** Zoom maksimum tile RainViewer. */
    const val RADAR_MAX_ZOOM: Int = 7

    /**
     * URL tile radar satu frame.
     * Template resmi: `{host}{path}/{size}/{z}/{x}/{y}/{color}/{options}.png`.
     */
    fun radarTileUrl(host: String, framePath: String, z: Int, x: Int, y: Int): String =
        "$host$framePath/$RADAR_TILE_SIZE/$z/$x/$y/$RADAR_COLOR_SCHEME/$RADAR_TILE_OPTIONS.png"

    /**
     * Template URL tile radar untuk MapLibre `TileSet` — placeholder
     * `{z}/{x}/{y}` diisi native renderer saat tile diminta.
     */
    fun radarTileUrlTemplate(host: String, framePath: String): String =
        "$host$framePath/$RADAR_TILE_SIZE/{z}/{x}/{y}/$RADAR_COLOR_SCHEME/$RADAR_TILE_OPTIONS.png"

    /** Pusat awal kamera: tengah Indonesia. */
    const val INDONESIA_CENTER_LAT: Double = -2.5
    const val INDONESIA_CENTER_LON: Double = 118.0

    /** Zoom awal (seluruh Indonesia muat). */
    const val INDONESIA_ZOOM: Double = 4.0

    /** Atribusi peta dasar — HARUS selalu terlihat (syarat CARTO + OSM). */
    const val ATTRIBUTION_MAP: String = "© OpenStreetMap contributors © CARTO"

    /** Atribusi radar — wajib tampil (syarat RainViewer). */
    const val ATTRIBUTION_RADAR: String = "Weather data by RainViewer"
    const val ATTRIBUTION_RADAR_URL: String = "https://www.rainviewer.com"

    /** Atribusi penerbangan (syarat OpenSky: sebut sumber). */
    const val ATTRIBUTION_FLIGHTS: String = "Data: OpenSky Network"
    const val ATTRIBUTION_FLIGHTS_URL: String = "https://opensky-network.org"

    /** Host API RainViewer (tanpa kunci). */
    const val RAINVIEWER_HOST: String = "api.rainviewer.com"

    /** Host API OpenSky (anonim 400 kredit/hari; OAuth2 bila login). */
    const val OPENSKY_HOST: String = "opensky-network.org"
}
