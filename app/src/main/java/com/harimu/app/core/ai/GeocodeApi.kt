package com.harimu.app.core.ai

import com.harimu.app.core.data.SettingsRepository
import com.harimu.app.core.network.FallbackStep
import com.harimu.app.core.network.HarimuHttp
import com.harimu.app.core.network.HarimuHttpException
import com.harimu.app.core.network.ProviderChain
import com.harimu.app.core.network.ProviderHealthRecorder
import kotlinx.serialization.Serializable

/** Satu hasil geocode: koordinat + nama tampil + provider yang melayani. */
data class GeocodeResult(val latitude: Double, val longitude: Double, val displayName: String, val providerId: String)

/**
 * Geocode nama tempat (E-08, C-06): gateway `/v1/geocode` → Nominatim
 * langsung (OpenStreetMap, ODbL). Dipakai jalur nama tempat CORE-12 bila
 * geocoding gateway gagal.
 *
 * Batas jujur: rantai ini hanya membantu bila gateway hidup tetapi
 * geocoder-nya gagal menemukan tempat (atau error sementara) — bila gateway
 * mati total, cuaca tetap butuh gateway (E-16, K1-held) dan rantai tidak
 * menolong. `NOT_CONFIGURED` tidak di-fallback di sini.
 * Override provider per fungsi (F-11/G-04) dibaca dari [SettingsRepository].
 */
class GeocodeRepository(
    private val aiClient: AiClient? = null,
    private val nominatimApi: NominatimApi = HttpNominatimApi(),
    private val health: ProviderHealthRecorder? = null,
    private val settings: SettingsRepository? = null
) {

    suspend fun geocode(query: String, language: String = "id"): Result<GeocodeResult> {
        val q = query.trim()
        if (q.isEmpty()) {
            return Result.failure(IllegalArgumentException("Nama tempat kosong"))
        }
        val steps = buildList {
            aiClient?.let { client ->
                add(
                    FallbackStep<GeocodeResult>("gateway-geocode", "AI Gateway") {
                        val found = client.geocode(q, language)
                        GeocodeResult(
                            latitude = found.latitude,
                            longitude = found.longitude,
                            displayName = found.label.ifBlank { found.name },
                            providerId = "gateway-geocode"
                        )
                    }
                )
            }
            add(
                FallbackStep(NominatimApi.PROVIDER_ID, "Nominatim") {
                    val found = nominatimApi.search(q, language)
                    GeocodeResult(
                        latitude = found.latitude,
                        longitude = found.longitude,
                        displayName = found.displayName,
                        providerId = NominatimApi.PROVIDER_ID
                    )
                }
            )
        }
        val override = settings?.providerOverride(FUNCTION_ID).orEmpty()
        return ProviderChain.run(
            FUNCTION_ID,
            ProviderChain.applyOverride(steps, override),
            health
        ).map { it.value }
    }

    companion object {
        const val FUNCTION_ID = "CORE-12"
    }
}

interface NominatimApi {
    suspend fun search(query: String, language: String = "id"): GeocodeResult

    companion object {
        const val PROVIDER_ID = "nominatim"
    }
}

/**
 * Adapter Nominatim (OpenStreetMap): `GET /search?q=&format=json&limit=1`.
 * Throttle 1 req/detik diberlakukan [HarimuHttp] (C-07); User-Agent terpusat
 * memenuhi syarat lisensi (ODbL). Hasil pertama dipakai; kosong → NOT_FOUND.
 */
class HttpNominatimApi(private val baseUrl: String = DEFAULT_BASE_URL) : NominatimApi {

    override suspend fun search(query: String, language: String): GeocodeResult {
        val lang = language.trim().lowercase().takeIf { it.length == 2 } ?: "id"
        val url = HarimuHttp.url(baseUrl, "search").newBuilder()
            .addQueryParameter("q", query.trim())
            .addQueryParameter("format", "json")
            .addQueryParameter("limit", "1")
            .addQueryParameter("accept-language", lang)
            .build()
            .toString()
        return NominatimJson.parse(HarimuHttp.getText(url, SERVICE))
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://nominatim.openstreetmap.org"
        const val SERVICE = "nominatim.openstreetmap.org"
    }
}

/** Pemetaan JSON Nominatim; dipisah agar bisa diuji tanpa jaringan. */
object NominatimJson {

    fun parse(body: String): GeocodeResult {
        val results = HarimuHttp.decode<List<NominatimDto>>(body, HttpNominatimApi.SERVICE)
        val first = results.firstOrNull()
            ?: throw HarimuHttpException(
                com.harimu.app.core.network.ApiErrorKind.NOT_FOUND,
                HttpNominatimApi.SERVICE
            )
        val lat = first.lat.toDoubleOrNull()
        val lon = first.lon.toDoubleOrNull()
        if (lat == null || lon == null) {
            throw HarimuHttpException(
                com.harimu.app.core.network.ApiErrorKind.INVALID_RESPONSE,
                HttpNominatimApi.SERVICE
            )
        }
        return GeocodeResult(
            latitude = lat,
            longitude = lon,
            displayName = first.displayName.trim(),
            providerId = NominatimApi.PROVIDER_ID
        )
    }
}

@Serializable
private data class NominatimDto(
    val lat: String = "",
    val lon: String = "",
    @kotlinx.serialization.SerialName("display_name") val displayName: String = ""
)
