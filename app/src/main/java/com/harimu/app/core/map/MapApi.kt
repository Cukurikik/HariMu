package com.harimu.app.core.map

import com.harimu.app.core.ai.AiClient
import com.harimu.app.core.network.ApiErrorKind
import com.harimu.app.core.network.HarimuHttp
import com.harimu.app.core.network.HarimuHttpException
import com.harimu.app.core.network.HttpProfile
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

/**
 * Radar Cuaca + Data Penerbangan — G3-B (LP-08 + LP-09).
 *
 * Kontrak ternormalisasi yang sama dipakai gateway maupun langsung, agar
 * [MapRepository] tidak perlu membedakan sumber (pola `CountryDataApi`,
 * G2-H). Urutan rantai dibedakan per fungsi (keputusan G3-B):
 * - Radar: gateway dulu → langsung (gateway men-cache weather-maps.json
 *   di KV; semua pengguna memakai satu IP gateway, bukan kuota per-IP).
 * - Penerbangan: langsung dulu → gateway (kuota anonim OpenSky 400/hari
 *   adalah per-IP perangkat; merutekan semua pengguna lewat satu IP
 *   gateway akan menghabiskan kuota bersama dalam ~100 panggilan bbox
 *   Indonesia — jadi jalur langsung adalah kanoniknya).
 *
 * Atribusi: setiap hasil WAJIB menampilkan "Weather data by RainViewer"
 * (radar) / "Data: OpenSky Network" (penerbangan) — syarat penyedia.
 */

/** Kontrak radar: daftar frame RainViewer. */
interface RadarApi {
    suspend fun fetchFrames(): RadarFrames
}

/** Kontrak penerbangan: state pesawat dalam satu bounding box. */
interface FlightApi {
    suspend fun fetchStates(bbox: MapBbox): FlightStates
}

/** Adapter gateway radar: `POST /v1/radar-frames` lewat [AiClient]. */
class GatewayRadarApi(private val client: AiClient) : RadarApi {
    override suspend fun fetchFrames(): RadarFrames {
        val result = client.radarFrames()
        return RadarFrames(
            host = result.host,
            generated = result.generated,
            past = result.past.map { RadarFrame(path = it.path, time = it.time) },
            nowcast = result.nowcast.map { RadarFrame(path = it.path, time = it.time) },
            mock = result.mock
        )
    }
}

/** Adapter gateway penerbangan: `POST /v1/flight-states` lewat [AiClient]. */
class GatewayFlightApi(private val client: AiClient) : FlightApi {
    override suspend fun fetchStates(bbox: MapBbox): FlightStates {
        val result = client.flightStates(bbox.latMin, bbox.lonMin, bbox.latMax, bbox.lonMax)
        return FlightStates(
            states = result.states.map {
                FlightState(
                    icao24 = it.icao24,
                    callsign = it.callsign,
                    originCountry = it.originCountry,
                    longitude = it.longitude,
                    latitude = it.latitude,
                    baroAltitude = it.baroAltitude,
                    onGround = it.onGround,
                    velocity = it.velocity,
                    trueTrack = it.trueTrack,
                    verticalRate = it.verticalRate,
                    geoAltitude = it.geoAltitude,
                    squawk = it.squawk
                )
            },
            serverTime = result.serverTime,
            mock = result.mock
        )
    }
}

/**
 * Adapter langsung ke RainViewer (tanpa kunci) — fallback bila gateway
 * tidak terjangkau, dan jalur utama bila pengguna memilih "langsung saja".
 * Throttle klien: `api.rainviewer.com` min interval 1 detik
 * (`NetworkPolicy`) — batas sopan sisi klien; provider TIDAK
 * mendokumentasikan batas laju. Frame diperbarui tiap 10 menit; cache
 * dipegang [MapRepository] (bukan Room — data sesaat, bukan riwayat).
 */
class HttpDirectRainViewerApi(private val baseUrl: String = DEFAULT_BASE_URL) : RadarApi {

    override suspend fun fetchFrames(): RadarFrames {
        val body = HarimuHttp.getText(
            url = "$baseUrl/public/weather-maps.json",
            service = SERVICE,
            profile = HttpProfile.TEXT
        )
        return DirectRainViewerJson.parseFrames(body)
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://api.rainviewer.com"
        const val SERVICE = "RainViewer"
        const val PROVIDER_ID = "rainviewer-direct"
    }
}

/**
 * Adapter langsung ke OpenSky (anonim, tanpa kunci) — jalur KANONIK
 * penerbangan (alasan di KDoc file). SELALU memakai bounding box:
 * tanpa bbox respons global sangat besar dan membakar 4 kredit/panggilan.
 * Throttle klien: `opensky-network.org` maks 400/hari (`NetworkPolicy`)
 * — sama dengan kuota anonim provider; 429 diteruskan sebagai
 * `RATE_LIMITED` (retryable) oleh [HarimuHttp].
 */
class HttpDirectOpenSkyApi(private val baseUrl: String = DEFAULT_BASE_URL) : FlightApi {

    override suspend fun fetchStates(bbox: MapBbox): FlightStates {
        bbox.requireValid()
        val url = "$baseUrl/api/states/all" +
            "?lamin=${bbox.latMin}&lomin=${bbox.lonMin}&lamax=${bbox.latMax}&lomax=${bbox.lonMax}"
        val body = HarimuHttp.getText(
            url = url,
            service = SERVICE,
            profile = HttpProfile.TEXT
        )
        return DirectOpenSkyJson.parseStates(body)
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://opensky-network.org"
        const val SERVICE = "OpenSky"
        const val PROVIDER_ID = "opensky-direct"
    }
}

/**
 * Parser respons mentah RainViewer → [RadarFrames].
 * Dokumen: `{version, generated, host, radar: {past: [{time, path}],
 * nowcast: [...]}, satellite: {...}}` — hanya `radar` yang dipakai.
 * Dekode memakai `JsonElement` (bukan DTO `@Serializable`) seperti
 * `DirectWorldBankJson` (G2-H).
 */
object DirectRainViewerJson {

    private val json = Json { ignoreUnknownKeys = true }

    fun parseFrames(body: String): RadarFrames {
        val root = try {
            json.parseToJsonElement(body).jsonObject
        } catch (cause: IllegalArgumentException) {
            throw HarimuHttpException(
                ApiErrorKind.INVALID_RESPONSE,
                HttpDirectRainViewerApi.SERVICE,
                cause = cause
            )
        }
        val host = root.string("host")
            ?: throw HarimuHttpException(ApiErrorKind.INVALID_RESPONSE, HttpDirectRainViewerApi.SERVICE)
        val generated = root.long("generated") ?: 0L
        val radar = root.obj("radar")
            ?: throw HarimuHttpException(ApiErrorKind.INVALID_RESPONSE, HttpDirectRainViewerApi.SERVICE)
        return RadarFrames(
            host = host,
            generated = generated,
            past = radar.array("past").map { parseFrame(it) },
            nowcast = radar.array("nowcast").map { parseFrame(it) }
        )
    }

    private fun parseFrame(element: JsonElement): RadarFrame {
        val obj = element.jsonObject
        val path = obj.string("path")
            ?: throw HarimuHttpException(ApiErrorKind.INVALID_RESPONSE, HttpDirectRainViewerApi.SERVICE)
        return RadarFrame(path = path, time = obj.long("time") ?: 0L)
    }

    private fun JsonObject.string(key: String): String? = this[key]?.jsonPrimitive?.contentOrNull
    private fun JsonObject.long(key: String): Long? = this[key]?.jsonPrimitive?.longOrNull
    private fun JsonObject.obj(key: String): JsonObject? = this[key] as? JsonObject
    private fun JsonObject.array(key: String): JsonArray = this[key]?.jsonArray ?: JsonArray(emptyList())
}

/**
 * Parser respons mentah OpenSky `/states/all` → [FlightStates].
 * Dokumen: `{time, states: [[icao24, callsign, origin_country,
 * time_position, last_contact, longitude, latitude, baro_altitude,
 * on_ground, velocity, true_track, vertical_rate, sensors,
 * geo_altitude, squawk, spi, position_source], ...]}` — state adalah
 * ARRAY posisi, bukan objek (urutan field adalah kontrak API).
 * State tanpa bujur/lintang DIBUANG (tidak bisa digambar di peta) —
 * bukan error: provider memang mengembalikan null untuk posisi yang
 * belum diketahui.
 */
object DirectOpenSkyJson {

    private val json = Json { ignoreUnknownKeys = true }

    /** Jumlah elemen tiap state vector (kontrak API OpenSky). */
    const val STATE_FIELD_COUNT = 17

    fun parseStates(body: String): FlightStates {
        val root = try {
            json.parseToJsonElement(body).jsonObject
        } catch (cause: IllegalArgumentException) {
            throw HarimuHttpException(
                ApiErrorKind.INVALID_RESPONSE,
                HttpDirectOpenSkyApi.SERVICE,
                cause = cause
            )
        }
        val serverTime = root.long("time") ?: 0L
        val states = root.array("states").mapNotNull { parseState(it) }
        return FlightStates(states = states, serverTime = serverTime)
    }

    private fun parseState(element: JsonElement): FlightState? {
        // Elemen null (JsonNull) bukan array — dibuang, bukan error (kontrak di atas).
        val arr = (element as? JsonArray) ?: return null
        if (arr.size < STATE_FIELD_COUNT) return null
        val longitude = arr[5].jsonPrimitive.doubleOrNull ?: return null
        val latitude = arr[6].jsonPrimitive.doubleOrNull ?: return null
        val icao24 = arr[0].jsonPrimitive.contentOrNull?.trim().orEmpty()
        if (icao24.isEmpty()) return null
        return FlightState(
            icao24 = icao24,
            callsign = arr[1].jsonPrimitive.contentOrNull?.trim().orEmpty(),
            originCountry = arr[2].jsonPrimitive.contentOrNull.orEmpty(),
            longitude = longitude,
            latitude = latitude,
            baroAltitude = arr[7].jsonPrimitive.doubleOrNull,
            onGround = arr[8].jsonPrimitive.booleanOrNull ?: false,
            velocity = arr[9].jsonPrimitive.doubleOrNull,
            trueTrack = arr[10].jsonPrimitive.doubleOrNull,
            verticalRate = arr[11].jsonPrimitive.doubleOrNull,
            geoAltitude = arr[13].jsonPrimitive.doubleOrNull,
            squawk = arr[14].jsonPrimitive.contentOrNull.orEmpty()
        )
    }

    private fun JsonObject.long(key: String): Long? = this[key]?.jsonPrimitive?.longOrNull
    private fun JsonObject.array(key: String): JsonArray = this[key]?.jsonArray ?: JsonArray(emptyList())
}
