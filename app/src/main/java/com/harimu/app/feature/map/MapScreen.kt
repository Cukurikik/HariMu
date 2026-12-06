package com.harimu.app.feature.map

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.harimu.app.AppContainer
import com.harimu.app.R
import com.harimu.app.core.design.HariMuThemeTokens
import com.harimu.app.core.design.accentColor
import com.harimu.app.core.design.utilities.UtilityAttributionFooter
import com.harimu.app.core.design.utilities.UtilityEmptyState
import com.harimu.app.core.design.utilities.UtilityErrorCard
import com.harimu.app.core.design.utilities.UtilityHeroBanner
import com.harimu.app.core.design.utilities.UtilityQuickChips
import com.harimu.app.core.design.utilities.UtilityScreenScaffold
import com.harimu.app.core.design.utilities.UtilitySectionCard
import com.harimu.app.core.map.FlightState
import com.harimu.app.core.map.MapConfig
import com.harimu.app.core.map.MapLayer
import com.harimu.app.core.toolapi.ToolGroup
import com.harimu.app.feature.toolscreen.UploadConsentDialog
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression.get
import org.maplibre.android.style.layers.PropertyFactory.rasterOpacity
import org.maplibre.android.style.layers.PropertyFactory.textAllowOverlap
import org.maplibre.android.style.layers.PropertyFactory.textColor
import org.maplibre.android.style.layers.PropertyFactory.textField
import org.maplibre.android.style.layers.PropertyFactory.textHaloColor
import org.maplibre.android.style.layers.PropertyFactory.textHaloWidth
import org.maplibre.android.style.layers.PropertyFactory.textSize
import org.maplibre.android.style.layers.RasterLayer
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.android.style.sources.RasterSource
import org.maplibre.android.style.sources.TileSet
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point

/** Id sumber + layer MapLibre di dalam style (tetap — bukan string UI). */
private const val RADAR_SOURCE_ID = "harimu-radar-source"
private const val RADAR_LAYER_ID = "harimu-radar-layer"
private const val FLIGHTS_SOURCE_ID = "harimu-flights-source"
private const val FLIGHTS_LAYER_ID = "harimu-flights-layer"

/**
 * Layar Peta Interaktif (G3-B, CORE-31 Radar + CORE-32 Penerbangan).
 *
 * Satu [MapView] (View-based) di dalam [AndroidView] — JANGAN pakai wrapper
 * Compose pihak ketiga (Ramani Maps dsb.). Lifecycle MapView diteruskan
 * dari LifecycleOwner Compose (onStart/onResume/onPause/onStop);
 * onDestroy HANYA di onDispose (bukan di ON_DESTROY — sekali saja).
 *
 * Atribusi MapLibre (`uiSettings.isAttributionEnabled`) dibiarkan AKTIF
 * dan TIDAK PERNAH dimatikan (syarat CARTO + OSM); footer layar
 * menambahkan atribusi teks RainViewer/OpenSky per layer.
 */
@Composable
fun MapScreen(container: AppContainer, isEnglish: Boolean, onBack: () -> Unit, initialLayer: MapLayer? = null) {
    val vm: MapViewModel = viewModel(factory = MapViewModel.Factory(container, isEnglish))
    val state by vm.state.collectAsStateWithLifecycle()
    val spacing = HariMuThemeTokens.spacing
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    var showUploadConsent by remember { mutableStateOf(false) }
    var mapViewRef by remember { mutableStateOf<MapView?>(null) }
    var mapStyleRef by remember { mutableStateOf<Style?>(null) }

    LaunchedEffect(initialLayer) {
        if (initialLayer != null) vm.selectLayer(initialLayer)
    }

    // Terapkan layer aktif ke style begitu style siap / data berubah.
    LaunchedEffect(
        state.layer,
        state.radarFrames,
        state.selectedFrameIndex,
        state.flights,
        mapStyleRef
    ) {
        val style = mapStyleRef ?: return@LaunchedEffect
        applyMapLayer(style, state)
    }

    // Kartu consent muncul sebagai dialog begitu repository menolak.
    LaunchedEffect(state.consentRequired) {
        if (state.consentRequired) showUploadConsent = true
    }

    UtilityScreenScaffold(
        title = stringResource(R.string.map_title),
        onBack = onBack,
        onRefresh = { vm.refresh(force = true) },
        isRefreshing = state.isLoading,
        backTestTag = "map_back_button",
        refreshTestTag = "map_refresh_button"
    ) { _ ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            item(key = "hero") {
                UtilityHeroBanner(
                    title = stringResource(R.string.map_title),
                    description = stringResource(R.string.map_intro),
                    badge = stringResource(R.string.map_badge),
                    accent = ToolGroup.CORE.accentColor()
                )
            }

            item(key = "layer-toggle") {
                val radarLabel = stringResource(R.string.map_layer_radar)
                val flightsLabel = stringResource(R.string.map_layer_flights)
                UtilityQuickChips(
                    items = MapLayer.entries,
                    selectedKey = state.layer.name,
                    keyOf = { it.name },
                    labelOf = {
                        when (it) {
                            MapLayer.RADAR -> radarLabel
                            MapLayer.FLIGHTS -> flightsLabel
                        }
                    },
                    tag = "map_layer_chips",
                    onSelect = { vm.selectLayer(it) },
                    label = stringResource(R.string.map_layer_label),
                    accent = ToolGroup.CORE.accentColor()
                )
            }

            item(key = "map") {
                AndroidView(
                    factory = { ctx ->
                        MapLibre.getInstance(ctx.applicationContext)
                        MapView(ctx).apply {
                            getMapAsync { map ->
                                // Atribusi (tombol "i") WAJIB aktif — syarat CARTO + OSM.
                                map.uiSettings.isAttributionEnabled = true
                                map.moveCamera(
                                    CameraUpdateFactory.newLatLngZoom(
                                        LatLng(
                                            MapConfig.INDONESIA_CENTER_LAT,
                                            MapConfig.INDONESIA_CENTER_LON
                                        ),
                                        MapConfig.INDONESIA_ZOOM
                                    )
                                )
                                map.setStyle(vm.styleUrl) { style ->
                                    mapStyleRef = style
                                    applyMapLayer(style, vm.state.value)
                                }
                            }
                            addOnDidFailLoadingMapListener { error ->
                                vm.onStyleLoadFailed(error)
                            }
                        }.also { mapViewRef = it }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(420.dp)
                        .testTag("map_view")
                )
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        val mapView = mapViewRef ?: return@LifecycleEventObserver
                        when (event) {
                            Lifecycle.Event.ON_START -> mapView.onStart()
                            Lifecycle.Event.ON_RESUME -> mapView.onResume()
                            Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                            Lifecycle.Event.ON_STOP -> mapView.onStop()
                            else -> Unit
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                        mapViewRef?.onDestroy()
                        mapViewRef = null
                        mapStyleRef = null
                    }
                }
            }

            if (!vm.cartoKeyConfigured) {
                item(key = "carto-key-notice") {
                    UtilitySectionCard {
                        Text(
                            text = stringResource(R.string.map_carto_key_missing),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            if (state.styleError != null) {
                item(key = "style-error") {
                    UtilityErrorCard(
                        message = stringResource(
                            R.string.map_style_failed,
                            state.styleError ?: ""
                        ),
                        onRetry = { vm.refresh(force = true) },
                        testTag = "map_style_retry_button"
                    )
                }
            }

            if (state.layer == MapLayer.RADAR) {
                val frames = state.radarFrames
                val frameCount = frames?.past?.size ?: 0
                if (frameCount > 0) {
                    item(key = "frame-controls") {
                        val selected = state.selectedFrame()
                        Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                            Text(
                                text = stringResource(
                                    R.string.map_frame_label,
                                    state.selectedFrameIndex + 1,
                                    frameCount
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (selected != null) {
                                Text(
                                    text = formatFrameTime(selected.time),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                            ) {
                                OutlinedButton(
                                    onClick = { vm.selectFrame(state.selectedFrameIndex - 1) },
                                    enabled = state.selectedFrameIndex > 0,
                                    modifier = Modifier.testTag("map_frame_prev_button")
                                ) { Text(stringResource(R.string.map_frame_prev)) }
                                Slider(
                                    value = state.selectedFrameIndex.toFloat(),
                                    onValueChange = { vm.selectFrame(it.toInt()) },
                                    valueRange = 0f..(frameCount - 1).toFloat(),
                                    steps = (frameCount - 2).coerceAtLeast(0),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("map_frame_slider")
                                )
                                OutlinedButton(
                                    onClick = { vm.selectFrame(state.selectedFrameIndex + 1) },
                                    enabled = state.selectedFrameIndex < frameCount - 1,
                                    modifier = Modifier.testTag("map_frame_next_button")
                                ) { Text(stringResource(R.string.map_frame_next)) }
                            }
                        }
                    }
                } else if (!state.isLoading) {
                    item(key = "no-radar") {
                        UtilityEmptyState(
                            icon = Icons.Filled.Radar,
                            title = stringResource(R.string.map_no_radar),
                            subtitle = stringResource(R.string.map_no_radar_hint)
                        )
                    }
                }
            }

            if (state.layer == MapLayer.FLIGHTS) {
                val flights = state.flights
                if (flights != null && flights.states.isNotEmpty()) {
                    item(key = "flights-count") {
                        Text(
                            text = stringResource(R.string.map_flights_count, flights.states.size),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    items(
                        items = flights.states.sortedBy { it.callsign.ifBlank { it.icao24 } },
                        key = { it.icao24 }
                    ) { flight ->
                        FlightRow(flight = flight, isEnglish = isEnglish)
                    }
                } else if (!state.isLoading) {
                    item(key = "no-flights") {
                        UtilityEmptyState(
                            icon = Icons.Filled.Flight,
                            title = stringResource(R.string.map_no_flights),
                            subtitle = stringResource(R.string.map_no_flights_hint)
                        )
                    }
                }
            }

            if (state.errorMessage != null) {
                item(key = "error") {
                    UtilityErrorCard(
                        message = state.errorMessage ?: "",
                        onRetry = { vm.refresh(force = true) },
                        testTag = "map_retry_button"
                    )
                }
            }

            if (state.consentRequired && !showUploadConsent) {
                item(key = "consent-notice") {
                    UtilitySectionCard {
                        Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                            Text(
                                text = stringResource(R.string.map_consent_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = stringResource(R.string.map_consent_body),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                                Button(
                                    onClick = { showUploadConsent = true },
                                    modifier = Modifier.testTag("map_consent_allow_button")
                                ) { Text(stringResource(R.string.map_consent_allow)) }
                                OutlinedButton(
                                    onClick = { vm.retryDirectOnly() },
                                    modifier = Modifier.testTag("map_consent_direct_button")
                                ) { Text(stringResource(R.string.map_consent_direct)) }
                            }
                        }
                    }
                }
            }

            item(key = "attribution") {
                val mockSuffix = when {
                    state.layer == MapLayer.RADAR && state.radarFrames?.mock == true -> " · MOCK"
                    state.layer == MapLayer.FLIGHTS && state.flights?.mock == true -> " · MOCK"
                    else -> ""
                }
                val provider = when (state.layer) {
                    MapLayer.RADAR -> state.radarProviderId ?: "RainViewer"
                    MapLayer.FLIGHTS -> state.flightsProviderId ?: "OpenSky"
                }
                val sourceText = when (state.layer) {
                    MapLayer.RADAR ->
                        "${MapConfig.ATTRIBUTION_MAP} · " +
                            "${MapConfig.ATTRIBUTION_RADAR}$mockSuffix"
                    MapLayer.FLIGHTS ->
                        "${MapConfig.ATTRIBUTION_MAP} · " +
                            "${MapConfig.ATTRIBUTION_FLIGHTS}$mockSuffix"
                }
                UtilityAttributionFooter(
                    sourceText = sourceText,
                    freshnessNote = stringResource(R.string.map_provider_prefix, provider),
                    fetchedAtMillis = state.lastRefreshAtMs
                )
            }
        }
    }

    if (showUploadConsent) {
        UploadConsentDialog(
            onConfirm = {
                showUploadConsent = false
                vm.dismissConsent()
                scope.launch {
                    runCatching { container.aiClient.grantUploadConsent() }
                    vm.refresh()
                }
            },
            onDismiss = {
                showUploadConsent = false
            },
            isEnglish = isEnglish,
            fallbackDestinations = listOf(
                if (state.layer == MapLayer.RADAR) "RainViewer" else "OpenSky"
            )
        )
    }
}

@Composable
private fun FlightRow(flight: FlightState, isEnglish: Boolean) {
    val spacing = HariMuThemeTokens.spacing
    UtilitySectionCard {
        Column(
            modifier = Modifier.padding(spacing.sm),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = flight.callsign.ifBlank { flight.icao24 },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = flight.originCountry,
                style = MaterialTheme.typography.bodyMedium
            )
            val altitude = flight.baroAltitude?.let { "%,.0f".format(it) } ?: "—"
            val speed = flight.velocity?.let { "%,.0f".format(it * 3.6) } ?: "—"
            Text(
                text = stringResource(R.string.map_flight_detail, altitude, speed),
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = if (flight.onGround) {
                    stringResource(R.string.map_on_ground)
                } else {
                    stringResource(R.string.map_airborne)
                },
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}

/** "HH:mm" waktu perangkat dari epoch detik (frame RainViewer memakai UTC). */
private fun formatFrameTime(epochSeconds: Long): String {
    val formatter = DateTimeFormatter.ofPattern("HH:mm")
    return Instant.ofEpochSecond(epochSeconds)
        .atZone(ZoneId.systemDefault())
        .format(formatter)
}

/**
 * Terapkan layer aktif ke style MapLibre. Radar = RasterSource + RasterLayer
 * (template tile `{z}/{x}/{y}`); penerbangan = GeoJsonSource +
 * SymbolLayer (label callsign). Layer lain selalu dihapus dulu supaya
 * toggle tidak menumpuk sumber.
 */
private fun applyMapLayer(style: Style, state: MapViewModel.MapUiState) {
    when (state.layer) {
        MapLayer.RADAR -> {
            removeFlightsLayer(style)
            val frames = state.radarFrames ?: return
            val frame = state.selectedFrame() ?: return
            val template = MapConfig.radarTileUrlTemplate(frames.host, frame.path)
            style.removeLayer(RADAR_LAYER_ID)
            style.removeSource(RADAR_SOURCE_ID)
            style.addSource(RasterSource(RADAR_SOURCE_ID, TileSet("2.2.0", template)))
            style.addLayer(
                RasterLayer(RADAR_LAYER_ID, RADAR_SOURCE_ID)
                    .withProperties(rasterOpacity(0.7f))
            )
        }
        MapLayer.FLIGHTS -> {
            removeRadarLayer(style)
            val flights = state.flights ?: return
            val features = flights.states.map { flight ->
                Feature.fromGeometry(
                    Point.fromLngLat(flight.longitude, flight.latitude)
                ).apply {
                    addStringProperty("callsign", flight.callsign.ifBlank { flight.icao24 })
                }
            }
            val collection = FeatureCollection.fromFeatures(features)
            val source = style.getSourceAs<GeoJsonSource>(FLIGHTS_SOURCE_ID)
            if (source != null) {
                source.setGeoJson(collection)
            } else {
                style.addSource(GeoJsonSource(FLIGHTS_SOURCE_ID, collection))
                style.addLayer(
                    SymbolLayer(FLIGHTS_LAYER_ID, FLIGHTS_SOURCE_ID)
                        .withProperties(
                            textField(get("callsign")),
                            textSize(12f),
                            textColor("#1A1A1A"),
                            textHaloColor("#FFFFFF"),
                            textHaloWidth(1.5f),
                            textAllowOverlap(true)
                        )
                )
            }
        }
    }
}

private fun removeRadarLayer(style: Style) {
    style.removeLayer(RADAR_LAYER_ID)
    style.removeSource(RADAR_SOURCE_ID)
}

private fun removeFlightsLayer(style: Style) {
    style.removeLayer(FLIGHTS_LAYER_ID)
    style.removeSource(FLIGHTS_SOURCE_ID)
}
