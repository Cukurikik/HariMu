package com.harimu.app.core.map

import com.harimu.app.core.ai.AiClient
import com.harimu.app.core.ai.AiException
import com.harimu.app.core.data.SettingsRepository
import com.harimu.app.core.network.ChainOutcome
import com.harimu.app.core.network.FallbackStep
import com.harimu.app.core.network.ProviderChain
import com.harimu.app.core.network.ProviderHealthRecorder

/**
 * Repositori Peta — G3-B (LP-08 + LP-09).
 *
 * Dua rantai fallback (C-06, ADR-06-05) dengan urutan berbeda per fungsi:
 * - Radar (CORE-31): gateway dulu → langsung. Gateway men-cache
 *   weather-maps.json di KV; semua pengguna memakai satu IP gateway.
 *   Consent dicek SEBELUM rantai bila langkah gateway akan jalan —
 *   penolakan consent TIDAK boleh jatuh diam-diam ke langsung (pengguna
 *   harus melihat kartu consent di layar dan memilih sendiri).
 * - Penerbangan (CORE-32): langsung dulu → gateway. Kuota anonim OpenSky
 *   400/hari adalah per-IP perangkat; merutekan semua pengguna lewat satu
 *   IP gateway akan menghabiskan kuota bersama dalam ~100 panggilan bbox
 *   Indonesia. Langkah gateway adalah TERAKHIR, jadi penolakan consent di
 *   sana mengakhiri rantai dengan error consent (kartu consent tampil).
 *
 * Rantai hanya berisi langkah yang BISA jalan: bila gateway belum
 * dikonfigurasi, langkah gateway tidak dimasukkan (bukan dicoba lalu
 * gagal `NOT_CONFIGURED`) — hasil akhirnya sama dengan
 * `allowNotConfiguredFallback`, tanpa percobaan + catatan kesehatan yang
 * sia-sia. Override provider (`api_provider_override_CORE-31/32`,
 * C-12) diterapkan seperti tool gateway lain.
 *
 * TIDAK ada tabel Room baru: data radar/penerbangan bersifat sesaat.
 * Frame radar di-cache di memori 10 menit (RainViewer memperbarui frame
 * tiap 10 menit); state penerbangan TIDAK di-cache (data live, resolusi
 * 10 detik) — throttle 400/hari di `NetworkPolicy` yang membatasi.
 */
class MapRepository(
    private val aiClient: AiClient,
    private val settings: SettingsRepository,
    private val health: ProviderHealthRecorder? = null,
    private val gatewayRadar: RadarApi = GatewayRadarApi(aiClient),
    private val directRadar: RadarApi = HttpDirectRainViewerApi(),
    private val gatewayFlights: FlightApi = GatewayFlightApi(aiClient),
    private val directFlights: FlightApi = HttpDirectOpenSkyApi()
) {
    private var cachedRadar: ChainOutcome<RadarFrames>? = null
    private var cachedRadarAtMs: Long = 0L

    /**
     * Muat frame radar. `allowGateway = false` = jalur langsung saja
     * (pilihan "Pakai langsung saja" di kartu consent — tanpa gateway,
     * tanpa consent). `force = true` mengabaikan cache memori.
     */
    suspend fun refreshRadar(
        isEnglish: Boolean,
        allowGateway: Boolean = true,
        force: Boolean = false
    ): Result<ChainOutcome<RadarFrames>> {
        if (!force) {
            cachedRadar?.let { cached ->
                if (System.currentTimeMillis() - cachedRadarAtMs < RADAR_CACHE_MS) {
                    return Result.success(cached)
                }
            }
        }
        val useGateway = allowGateway && aiClient.isConfigured()
        val steps = mutableListOf<FallbackStep<RadarFrames>>()
        if (useGateway) {
            steps += FallbackStep(GATEWAY_RADAR_ID, "AI Gateway") { gatewayRadar.fetchFrames() }
        }
        steps += FallbackStep(
            HttpDirectRainViewerApi.PROVIDER_ID,
            "RainViewer langsung"
        ) { directRadar.fetchFrames() }
        val filtered = ProviderChain.applyOverride(
            steps,
            settings.providerOverride("CORE-31")
        )
        // Consent hanya bila langkah gateway benar-benar akan jalan
        // (override bisa memaksakan langsung saja).
        if (filtered.any { it.providerId == GATEWAY_RADAR_ID }) {
            ensureConsent(aiClient, isEnglish)
        }
        return ProviderChain.run("CORE-31", filtered, health).onSuccess { outcome ->
            cachedRadar = outcome
            cachedRadarAtMs = System.currentTimeMillis()
        }
    }

    /**
     * Muat state pesawat dalam [bbox] (SELALU pakai bbox — tanpa itu
     * respons global sangat besar dan boros kredit). `allowGateway =
     * false` = langsung saja.
     */
    suspend fun refreshFlights(
        bbox: MapBbox,
        isEnglish: Boolean,
        allowGateway: Boolean = true
    ): Result<ChainOutcome<FlightStates>> {
        bbox.requireValid()
        val useGateway = allowGateway && aiClient.isConfigured()
        val steps = mutableListOf<FallbackStep<FlightStates>>()
        steps += FallbackStep(
            HttpDirectOpenSkyApi.PROVIDER_ID,
            "OpenSky langsung"
        ) { directFlights.fetchStates(bbox) }
        if (useGateway) {
            steps += FallbackStep(GATEWAY_FLIGHTS_ID, "AI Gateway") {
                ensureConsent(aiClient, isEnglish)
                gatewayFlights.fetchStates(bbox)
            }
        }
        val filtered = ProviderChain.applyOverride(
            steps,
            settings.providerOverride("CORE-32")
        )
        return ProviderChain.run("CORE-32", filtered, health)
    }

    companion object {
        /** Id langkah gateway (harus sama dengan OVERRIDE_FUNCTIONS). */
        const val GATEWAY_RADAR_ID = "gateway-radar"
        const val GATEWAY_FLIGHTS_ID = "gateway-flights"

        /** Cache frame radar di memori (RainViewer: frame baru tiap 10 menit). */
        const val RADAR_CACHE_MS: Long = 10L * 60L * 1000L
    }
}

/**
 * Sama dengan `ensureConsent` di AiCloudTools.kt (S-6): unggahan cloud
 * pertama butuh konfirmasi pengguna. Diduplikasi di sini karena fungsi
 * itu private di file tool — pemanggil di sini adalah layar khusus,
 * bukan `Tool.run()`.
 */
private suspend fun ensureConsent(client: AiClient, isEnglish: Boolean) {
    if (!client.hasUploadConsent()) {
        throw AiException(
            "upload_consent_required",
            if (isEnglish) {
                "First cloud upload needs confirmation: open the tool again and tap “Allow upload”."
            } else {
                "Unggahan cloud pertama butuh konfirmasi: buka tool lagi dan tekan “Izinkan unggah”."
            }
        )
    }
}
