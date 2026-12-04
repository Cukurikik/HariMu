package com.harimu.app

import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import android.view.View
import android.view.ViewGroup
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.harimu.app.core.data.AudioTrackSpec
import com.harimu.app.core.design.HariMuTheme
import com.harimu.app.core.design.HariMuTopBar
import com.harimu.app.core.design.ThemeMode
import com.harimu.app.core.design.image.OperationStackPanel
import com.harimu.app.core.design.nusantara.NusantaraMapView
import com.harimu.app.core.design.nusantara.PRESET_CITIES
import com.harimu.app.core.design.nusantara.parseMapAsset
import com.harimu.app.core.image.ImageOperation
import com.harimu.app.core.image.ImageOperationStack
import com.harimu.app.core.nusantara.WeatherForecast
import com.harimu.app.core.nusantara.WeatherLocation
import com.harimu.app.core.nusantara.WeatherSlot
import com.harimu.app.feature.history.HistoryScreen
import com.harimu.app.feature.home.HomeScreen
import com.harimu.app.feature.home.HomeViewModel
import com.harimu.app.feature.studios.AudioForgeScreen
import com.harimu.app.feature.studios.ImageForgeScreen
import com.harimu.app.feature.studios.ImageOperationStackUiState
import com.harimu.app.feature.studios.TrackMixerCard
import com.harimu.app.feature.studios.UniversalConverterScreen
import com.harimu.app.feature.studios.VideoForgeScreen
import java.time.LocalDateTime
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

/**
 * Fase 10 — sapuan aksesibilitas (4 test).
 *
 * Menjepit perbaikan Fase 10: (1) label + slider tumpukan operasi menjadi
 * satu node semantics sehingga TalkBack mengumumkan label beserta nilainya —
 * label ditempel sebagai contentDescription PADA Slider (bukan mergeDescendants
 * parent: Slider M3 1.3.2 adalah merge boundary sendiri, lihat §11.3),
 * (2) chip cuaca peta memenuhi target sentuh 48 dp, (3) chip M/S mixer
 * mengumumkan aksinya (bukan huruf "M"/"S").
 *
 * Tindak lanjut Fase 10: (4) judul layar redesign membawa heading()
 * (Item 1); slider baru Item 2 (maxEdge + kecerahan/kontras/saturasi)
 * diuji lewat test (1) yang sama; test (1) kini juga menjepit Item 4 —
 * label visual invisibleToUser sehingga label diumumkan tepat sekali.
 *
 * Harness mengikuti B14AccessibilityAdaptiveTest (Robolectric +
 * ActivityController + getAllSemanticsNodes) karena repo ini tanpa
 * createComposeRule; pohon semantics dibaca dalam keadaan TERGABUNG
 * (mergingEnabled = true) — persis seperti yang dibaca TalkBack.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class FinalisasiAccessibilityTest {

    @Test
    // Locale ID dipaksa via qualifiers (lihat trackMixerMuteSoloChipsAnnounceTheirActions):
    // tanpa ini stringResource mengambil values-en ("Scale 50%") dan label
    // Indonesia ("Skala 50%") tidak pernah ditemukan.
    @Config(qualifiers = "in-rID-w360dp-h640dp")
    fun operationStackSlidersAnnounceLabelAndValueAsOneNode() {
        withMainActivity { activity ->
            // Satu langkah per render: kartu di LazyColumn hanya ter-compose
            // bila masuk viewport, jadi tiap slider diuji dengan tumpukan
            // satu langkah (deterministik tanpa scroll).
            val cases = listOf(
                Triple(ImageOperation.Resize(id = "op1", scalePercent = 50), "Skala 50%", 50f),
                Triple(ImageOperation.Compress(id = "op2", format = "JPG", quality = 85), "Kualitas 85", 85f),
                Triple(ImageOperation.Watermark(id = "op3", text = "HariMu", opacityPercent = 60), "Opasitas 60%", 60f),
                // Tindak lanjut Item 2 — slider baru: maxEdge + 3 penyesuaian Filter.
                Triple(
                    ImageOperation.Resize(id = "op4", scalePercent = 100, maxEdge = 2048),
                    "Sisi terpanjang 2048 px",
                    2048f
                ),
                Triple(
                    ImageOperation.Filter(id = "op5", preset = "warm", brightnessPercent = -20),
                    "Kecerahan -20",
                    -20f
                ),
                Triple(ImageOperation.Filter(id = "op6", preset = "warm", contrastPercent = 120), "Kontras 120%", 120f),
                Triple(ImageOperation.Filter(id = "op7", preset = "warm", saturationPercent = 80), "Saturasi 80%", 80f)
            )
            for ((op, labelText, expectedValue) in cases) {
                setTestContent(activity, isEnglish = false) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        OperationStackPanel(
                            state = ImageOperationStackUiState(
                                stack = ImageOperationStack(operations = listOf(op)),
                                estimatedSizeText = "Perkiraan: 312 KB"
                            ),
                            onToggleStack = {},
                            onToggleOp = {},
                            onMoveOp = { _, _ -> },
                            onRemoveOp = {},
                            onUpdateOp = {},
                            onAddStep = {},
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                val nodes = waitUntilMergedNodes(activity) { current ->
                    current.any { node -> nodeHasContentDescription(node, labelText) }
                }
                assertSliderLabelNode(nodes, labelText, expectedValue)
            }
        }
    }

    @Test
    @OptIn(ExperimentalMaterial3Api::class)
    // Tindak lanjut Item 1 — judul 8 layar redesign membawa heading().
    // Empat layar TopAppBar di-render langsung (hanya butuh container);
    // PDF Vault + Nusantara diwakili HariMuTopBar-nya (mekanisme yang
    // sama — kedua layar itu memakai HariMuTopBar, bukan judul sendiri);
    // Home lewat ViewModel Factory; Jobs lewat judul jumlah riwayat
    // HistoryScreen (Ruang Job tidak punya judul layar sendiri).
    @Config(qualifiers = "in-rID-w360dp-h640dp")
    fun redesignedScreenTitlesCarryHeadingSemantics() {
        withMainActivity { activity ->
            val container = (activity.application as HariMuApp).container
            // "Universal Converter" punya DUPLIKAT teks di badan layar
            // (ConverterHeroHeader memakai string judul yang sama tanpa
            // heading()), jadi judul TopAppBar-nya dicari lewat testTag
            // "converter_screen_title", bukan lewat teks — pencarian lewat
            // teks menemukan simpul hero yang memang bukan judul layar
            // (itulah penyebab gagalnya test ini di CI fix #1).
            val topBarScreens = listOf<Triple<String, String?, @Composable () -> Unit>>(
                Triple("Video Forge", null) {
                    VideoForgeScreen(container = container, isEnglish = false, onBack = {})
                },
                Triple("Audio Forge", null) {
                    AudioForgeScreen(container = container, isEnglish = false, onBack = {})
                },
                Triple("Universal Converter", "converter_screen_title") {
                    UniversalConverterScreen(
                        container = container,
                        isEnglish = false,
                        onOpenTool = {},
                        onBack = {}
                    )
                },
                Triple("Image Forge", null) {
                    ImageForgeScreen(container = container, isEnglish = false, onBack = {})
                }
            )
            for ((title, titleTag, screen) in topBarScreens) {
                setTestContent(activity, isEnglish = false) { screen() }
                if (titleTag != null) {
                    val nodes = waitUntilMergedNodes(activity) { current ->
                        findByTag(current, titleTag) != null
                    }
                    val titleNode = findByTag(nodes, titleTag)
                    assertNotNull("Judul '$title' harus ada di layar", titleNode)
                    assertNotNull(
                        "Judul '$title' harus membawa properti heading()",
                        titleNode!!.config.getOrNull(SemanticsProperties.Heading)
                    )
                } else {
                    val nodes = waitUntilMergedNodes(activity) { current ->
                        current.any { node -> nodeHasText(node, title) }
                    }
                    assertHeadingNode(nodes, title)
                }
            }
            setTestContent(activity, isEnglish = false) {
                HariMuTopBar(title = "PDF Vault")
            }
            val topBarNodes = waitUntilMergedNodes(activity) { current ->
                current.any { node -> nodeHasText(node, "PDF Vault") }
            }
            assertHeadingNode(topBarNodes, "PDF Vault")
            // Home: sapaan mengikuti jam saat ini (logika yang sama dengan
            // HomeScreen: 5-10 pagi, 11-14 siang, 15-18 sore, sisanya malam).
            val greeting = when (LocalDateTime.now().hour) {
                in 5..10 -> "Selamat pagi"
                in 11..14 -> "Selamat siang"
                in 15..18 -> "Selamat sore"
                else -> "Selamat malam"
            }
            val homeViewModel = HomeViewModel.Factory(container, "").create(HomeViewModel::class.java)
            setTestContent(activity, isEnglish = false) {
                HomeScreen(
                    isEnglish = false,
                    favoriteIds = emptySet(),
                    viewModel = homeViewModel,
                    themeMode = ThemeMode.SYSTEM,
                    onOpenTool = {},
                    onOpenGroup = {},
                    onToggleFavorite = {}
                )
            }
            val homeNodes = waitUntilMergedNodes(activity) { current ->
                current.any { node -> nodeHasText(node, greeting) }
            }
            assertHeadingNode(homeNodes, greeting)
            // Jobs: satu baris riwayat di-seed (DB dibersihkan dulu agar
            // judul jumlah persis "1 item"), lalu judul seksi riwayat
            // HistoryScreen dijepit heading-nya.
            runBlocking(Dispatchers.IO) {
                container.database.clearAllTables()
                container.workspace.recordHistory(
                    toolId = "IMG-02",
                    toolTitle = "Smart Resizer",
                    groupName = "IMAGE",
                    outputFile = null,
                    mimeType = "image/png",
                    summary = "Resized output",
                    jobId = "ui-hist-job"
                )
            }
            setTestContent(activity, isEnglish = false) {
                HistoryScreen(container = container)
            }
            val historyNodes = waitUntilMergedNodes(activity) { current ->
                current.any { node -> nodeHasText(node, "1 item") }
            }
            assertHeadingNode(historyNodes, "1 item")
            runBlocking(Dispatchers.IO) {
                container.database.clearAllTables()
            }
        }
    }

    private fun assertHeadingNode(nodes: List<SemanticsNode>, titleText: String) {
        val node = nodes.firstOrNull { candidate -> nodeHasText(candidate, titleText) }
        assertNotNull("Judul '$titleText' harus ada di layar", node)
        assertNotNull(
            "Judul '$titleText' harus membawa properti heading()",
            node!!.config.getOrNull(SemanticsProperties.Heading)
        )
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun mapWeatherChipMeetsMinimumTouchTarget() {
        withMainActivity { activity ->
            val assetText = RuntimeEnvironment.getApplication().assets
                .open("nusantara_map.json").bufferedReader().readText()
            val asset = parseMapAsset(assetText)
            val jakarta = PRESET_CITIES.first { it.name == "Jakarta" }
            val forecast = WeatherForecast(
                location = WeatherLocation(
                    adm4 = jakarta.adm4,
                    province = "DKI Jakarta",
                    city = "Kota Jakarta Pusat",
                    district = "Menteng",
                    village = "Gondangdia"
                ),
                slots = listOf(
                    WeatherSlot(
                        localTime = "2026-01-21T12:00:00+07:00",
                        temperatureC = 28,
                        humidityPercent = 75,
                        conditionId = "1",
                        conditionEn = "Clear",
                        windSpeed = "10",
                        iconUrl = "",
                        conditionDescId = "Cerah"
                    )
                )
            )
            setTestContent(activity, isEnglish = false) {
                Column(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                    NusantaraMapView(
                        asset = asset,
                        pins = emptyList(),
                        cities = PRESET_CITIES,
                        selectedCity = jakarta,
                        cityWeather = mapOf(jakarta.adm4 to forecast),
                        showQuakes = false,
                        showWeather = true,
                        showPrayer = false,
                        selectedPin = null,
                        onCitySelected = {},
                        onPinSelected = {},
                        modifier = Modifier.fillMaxWidth().height(320.dp)
                    )
                }
            }
            val nodes = waitUntilMergedNodes(activity) { current ->
                findByTag(current, "nusantara_map_weather_Jakarta") != null
            }
            val chip = findByTag(nodes, "nusantara_map_weather_Jakarta")
            assertNotNull("Chip cuaca Jakarta harus ada", chip)
            val density = activity.resources.displayMetrics.density
            val heightDp = (chip!!.boundsInRoot.bottom - chip.boundsInRoot.top) / density
            assertTrue("Tinggi target sentuh chip cuaca ${heightDp}dp < 48dp", heightDp >= 48f - 0.5f)
        }
    }

    @Test
    // Locale ID dipaksa via qualifiers (bukan hanya createConfigurationContext
    // di harness): Robolectric default en-US sehingga stringResource mengambil
    // values-en ("Mute track"), padahal test ini meng-assert copy Indonesia
    // ("Bisukan trek"/"Solo trek"). Pola yang sama dipakai ConsentDestinationUiTest
    // (@Config qualifiers "in-rID-w360dp-h640dp", 4 test, hijau di CI).
    @Config(qualifiers = "in-rID-w360dp-h640dp")
    fun trackMixerMuteSoloChipsAnnounceTheirActions() {
        withMainActivity { activity ->
            setTestContent(activity, isEnglish = false) {
                Column(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                    TrackMixerCard(
                        track = AudioTrackSpec("t1", "Vocal"),
                        trackColor = Color.Blue,
                        isSelected = false,
                        canDelete = true,
                        isEnglish = false,
                        onSelect = {},
                        onRenameTrack = {},
                        onUpdate = { _, _, _, _ -> },
                        onAddClip = {},
                        onDeleteTrack = {}
                    )
                }
            }
            val nodes = waitUntilMergedNodes(activity) { current ->
                current.any { node -> nodeHasContentDescription(node, "Bisukan trek") }
            }
            val muteNode = nodes.firstOrNull { node -> nodeHasContentDescription(node, "Bisukan trek") }
            assertNotNull("Chip bisukan harus mengumumkan 'Bisukan trek'", muteNode)
            assertNotNull("Chip bisukan harus bisa diklik", muteNode!!.config.getOrNull(SemanticsActions.OnClick))
            assertEquals(
                "Chip bisukan harus tidak terpilih (trek tidak di-mute)",
                false,
                muteNode.config.getOrNull(SemanticsProperties.Selected)
            )
            val soloNode = nodes.firstOrNull { node -> nodeHasContentDescription(node, "Solo trek") }
            assertNotNull("Chip solo harus mengumumkan 'Solo trek'", soloNode)
            assertNotNull("Chip solo harus bisa diklik", soloNode!!.config.getOrNull(SemanticsActions.OnClick))
            assertEquals(
                "Chip solo harus tidak terpilih (trek tidak di-solo)",
                false,
                soloNode.config.getOrNull(SemanticsProperties.Selected)
            )
        }
    }

    // --- Pembantu ---

    private fun assertSliderLabelNode(nodes: List<SemanticsNode>, labelText: String, expectedValue: Float) {
        // M3 1.3.2 Slider adalah merge boundary sendiri: sliderSemantics
        // merangkai getIncreaseHorizontalSemanticsBounds() yang menerapkan
        // semantics(mergeDescendants = true) pada node akar Slider — jadi
        // properti slider TIDAK PERNAH bisa ditarik ke Column pembungkus
        // oleh mergeDescendants, apa pun isi helper ini. Yang benar:
        // label ditempel sebagai contentDescription PADA Slider (produksi),
        // sehingga node tergabung Slider sendiri membawa label + SetProgress
        // + ProgressBarRangeInfo. Koreksi atas fix #2: ProgressBarRangeInfo
        // MEMANG diterbitkan Slider — bukan oleh SliderKt, melainkan oleh
        // foundation ProgressSemanticsKt.progressSemantics yang dipanggil
        // sliderSemantics (bytecode: ProgressBarRangeInfo.<init> +
        // setProgressBarRangeInfo); klaim "0 referensi" fix #2 keliru
        // karena hanya menggeledah SliderKt. Nilai kini dijepit eksak dari
        // ProgressBarRangeInfo.current, bukan dari angka di dalam label.
        // Label Text visual tetap dijepit keberadaannya (pengguna yang
        // melihat tetap butuh label di layar).
        val node = nodes.firstOrNull { node ->
            nodeHasContentDescription(node, labelText) &&
                node.config.getOrNull(SemanticsActions.SetProgress) != null
        }
        assertNotNull("Slider '$labelText' harus satu node dengan label + aksi SetProgress", node)
        val rangeInfo = node!!.config.getOrNull(SemanticsProperties.ProgressBarRangeInfo)
        assertNotNull("Slider '$labelText' harus menerbitkan ProgressBarRangeInfo", rangeInfo)
        assertEquals("Nilai slider '$labelText'", expectedValue, rangeInfo!!.current, 0.01f)
        // Label Text visual tetap dijepit keberadaannya (pengguna yang
        // melihat tetap butuh label di layar). Tindak lanjut Item 4 —
        // label diumumkan TEPAT SEKALI: node Text visual ditandai
        // invisibleToUser sehingga TalkBack melewatinya, dan tepat satu
        // node (slider) yang membawa label sebagai contentDescription.
        // Bukti bytecode compose-ui 1.8.1: getAllSemanticsNodesToMap
        // memasukkan SEMUA node tanpa cek visibilitas (dan
        // SemanticsNode.getChildren tidak mengenal InvisibleToUser), jadi
        // node visual tetap muncul di pohon tergabung — assert keberadaan
        // di bawah tetap lolos dengan invisibleToUser, bukan dilemahkan.
        val visualLabel = nodes.firstOrNull { candidate -> nodeHasText(candidate, labelText) }
        assertNotNull("Label visual '$labelText' harus tetap ada di layar", visualLabel)
        assertNotNull(
            "Label visual '$labelText' harus invisibleToUser agar TalkBack tidak mengumumkannya 2x",
            visualLabel!!.config.getOrNull(SemanticsProperties.InvisibleToUser)
        )
        val announcedCount = nodes.count { candidate -> nodeHasContentDescription(candidate, labelText) }
        assertEquals(
            "Label '$labelText' harus diumumkan tepat sekali (satu node pembawa: slider)",
            1,
            announcedCount
        )
    }

    private fun nodeHasText(node: SemanticsNode, text: String): Boolean =
        node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == text } == true

    private fun nodeHasContentDescription(node: SemanticsNode, description: String): Boolean =
        node.config.getOrNull(SemanticsProperties.ContentDescription)?.any { it == description } == true

    private fun withMainActivity(block: (MainActivity) -> Unit) {
        val controller: ActivityController<MainActivity> = Robolectric.buildActivity(MainActivity::class.java).setup()
        try {
            val activity = controller.get()
            flushMainUi(activity)
            block(activity)
        } finally {
            runCatching { controller.pause().stop().destroy() }
            flushMainUi()
        }
    }

    private fun setTestContent(
        activity: MainActivity,
        isEnglish: Boolean,
        themeMode: ThemeMode = ThemeMode.SYSTEM,
        fontScale: Float = 1.0f,
        content: @Composable () -> Unit
    ) {
        activity.setContent {
            val baseContext = LocalContext.current
            val baseConfig = LocalConfiguration.current
            val baseDensity = LocalDensity.current
            val targetLocale = if (isEnglish) Locale.ENGLISH else Locale.forLanguageTag("id")
            val localizedConfig = remember(baseConfig, targetLocale, fontScale) {
                Configuration(baseConfig).apply {
                    setLocale(targetLocale)
                    this.fontScale = fontScale
                }
            }
            val localizedResources = remember(baseContext, localizedConfig) {
                baseContext.createConfigurationContext(localizedConfig).resources
            }
            val localizedContext = remember(baseContext, localizedResources) {
                object : ContextWrapper(baseContext) {
                    override fun getResources(): Resources = localizedResources
                }
            }
            CompositionLocalProvider(
                LocalConfiguration provides localizedConfig,
                LocalContext provides localizedContext,
                LocalDensity provides Density(baseDensity.density, fontScale),
                LocalActivityResultRegistryOwner provides activity,
                LocalOnBackPressedDispatcherOwner provides activity
            ) {
                HariMuTheme(
                    themeMode = themeMode,
                    isSystemDark = themeMode == ThemeMode.DARK || themeMode == ThemeMode.AMOLED,
                    dynamicColor = false,
                    content = content
                )
            }
        }
        flushMainUi(activity)
    }

    private fun flushMainUi(activity: MainActivity? = null, frames: Int = 4) {
        fun forceLayoutTree(view: View) {
            view.forceLayout()
            if (view is ViewGroup) {
                for (i in 0 until view.childCount) {
                    forceLayoutTree(view.getChildAt(i))
                }
            }
        }
        repeat(frames) {
            ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
            ShadowLooper.idleMainLooper(16, TimeUnit.MILLISECONDS)
            ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
            activity?.window?.decorView?.let { decor ->
                val dm = activity.resources.displayMetrics
                forceLayoutTree(decor)
                decor.measure(
                    View.MeasureSpec.makeMeasureSpec(dm.widthPixels, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(dm.heightPixels, View.MeasureSpec.EXACTLY)
                )
                decor.layout(0, 0, dm.widthPixels, dm.heightPixels)
                decor.viewTreeObserver.dispatchOnPreDraw()
            }
        }
    }

    private fun waitUntilMergedNodes(
        activity: MainActivity,
        predicate: (List<SemanticsNode>) -> Boolean
    ): List<SemanticsNode> {
        repeat(50) {
            flushMainUi(activity, frames = 2)
            val nodes = collectSemanticsNodes(activity.window.decorView, mergingEnabled = true)
            if (predicate(nodes)) return nodes
            Thread.sleep(20)
        }
        return collectSemanticsNodes(activity.window.decorView, mergingEnabled = true)
    }

    private fun collectSemanticsNodes(rootView: View, mergingEnabled: Boolean = false): List<SemanticsNode> {
        val roots = mutableListOf<RootForTest>()
        fun walk(view: View) {
            if (view is RootForTest) roots += view
            if (view is ViewGroup) {
                for (i in 0 until view.childCount) {
                    walk(view.getChildAt(i))
                }
            }
        }
        walk(rootView)
        return roots.flatMap { root ->
            root.semanticsOwner.getAllSemanticsNodes(mergingEnabled = mergingEnabled)
        }
    }

    private fun findByTag(nodes: List<SemanticsNode>, tag: String): SemanticsNode? = nodes.firstOrNull { node ->
        node.config.getOrNull(SemanticsProperties.TestTag) == tag
    }
}
