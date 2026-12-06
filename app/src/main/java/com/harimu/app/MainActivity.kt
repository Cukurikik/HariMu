@file:androidx.annotation.OptIn(UnstableApi::class)

package com.harimu.app

import android.content.ContextWrapper
import android.content.Intent
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowHeightSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.util.UnstableApi
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.harimu.app.core.cloud.OAuthCallbackBus
import com.harimu.app.core.data.AppSettings
import com.harimu.app.core.design.HariMuTheme
import com.harimu.app.core.design.HariMuTopBar
import com.harimu.app.core.jobs.ToolJobWorker
import com.harimu.app.core.network.fallbackDestinationLabels
import com.harimu.app.core.toolapi.DedicatedScreenRoute
import com.harimu.app.core.toolapi.Tool
import com.harimu.app.core.toolapi.ToolGroup
import com.harimu.app.core.toolapi.ToolOutputFile
import com.harimu.app.core.toolapi.ToolRegistry
import com.harimu.app.core.widget.WidgetDeepLink
import com.harimu.app.core.widget.WidgetDeepLinkBus
import com.harimu.app.core.widget.WidgetDestination
import com.harimu.app.feature.area.AreaLookupScreen
import com.harimu.app.feature.catalog.CatalogScreen
import com.harimu.app.feature.favorites.FavoritesScreen
import com.harimu.app.feature.history.HistoryScreen
import com.harimu.app.feature.home.HomeScreen
import com.harimu.app.feature.home.HomeViewModel
import com.harimu.app.feature.map.MapLayer
import com.harimu.app.feature.map.MapScreen
import com.harimu.app.feature.nusantara.DoasScreen
import com.harimu.app.feature.nusantara.EarthquakeScreen
import com.harimu.app.feature.nusantara.FootballScreen
import com.harimu.app.feature.nusantara.HeroesScreen
import com.harimu.app.feature.nusantara.NusantaraHubScreen
import com.harimu.app.feature.nusantara.PesantrenScreen
import com.harimu.app.feature.nusantara.QuranScreen
import com.harimu.app.feature.nusantara.RegionsScreen
import com.harimu.app.feature.nusantara.SchoolScreen
import com.harimu.app.feature.nusantara.SundaneseScreen
import com.harimu.app.feature.nusantara.TtsScreen
import com.harimu.app.feature.nusantara.VolcanoesScreen
import com.harimu.app.feature.nusantara.WeatherScreen
import com.harimu.app.feature.prayer.PrayerTimesScreen
import com.harimu.app.feature.settings.OpenSourceLicensesScreen
import com.harimu.app.feature.settings.SettingsScreen
import com.harimu.app.feature.studios.AudioForgeScreen
import com.harimu.app.feature.studios.AudioStudioScreen
import com.harimu.app.feature.studios.BackupScreen
import com.harimu.app.feature.studios.DuplicateFinderScreen
import com.harimu.app.feature.studios.EqualizerScreen
import com.harimu.app.feature.studios.FinanceScreen
import com.harimu.app.feature.studios.FlashcardsScreen
import com.harimu.app.feature.studios.ImageForgeScreen
import com.harimu.app.feature.studios.ImageMatrixScreen
import com.harimu.app.feature.studios.ImageOperationStackScreen
import com.harimu.app.feature.studios.KeyVaultScreen
import com.harimu.app.feature.studios.NotesTodosScreen
import com.harimu.app.feature.studios.PasswordGeneratorScreen
import com.harimu.app.feature.studios.PdfStudioScreen
import com.harimu.app.feature.studios.PdfVaultScreen
import com.harimu.app.feature.studios.QrScannerScreen
import com.harimu.app.feature.studios.ScreenRecorderScreen
import com.harimu.app.feature.studios.UnitConverterScreen
import com.harimu.app.feature.studios.UniversalConverterScreen
import com.harimu.app.feature.studios.VideoEditorScreen
import com.harimu.app.feature.studios.VideoForgeScreen
import com.harimu.app.feature.studios.VoiceRecorderScreen
import com.harimu.app.feature.tools.RadioScreen
import com.harimu.app.feature.tools.TriviaScreen
import com.harimu.app.feature.toolscreen.ToolScreen
import com.harimu.app.feature.toolscreen.UploadConsentDialog
import com.harimu.app.feature.toolscreen.openFile
import com.harimu.app.feature.toolscreen.shareFile
import com.harimu.app.navigation.HariMuAppShell
import com.harimu.app.navigation.SHELL_UP_BUTTON_TAG
import com.harimu.app.navigation.TopLevelDestination
import com.harimu.app.navigation.navigateToTopLevel
import java.io.File
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable data object HomeRoute

@Serializable data object HistoryRoute

@Serializable data object FavoritesRoute

@Serializable data object SettingsRoute

@Serializable data class CatalogRoute(val groupName: String? = null, val initialQuery: String? = null)

@Serializable data class ToolRoute(val toolId: String, val jobId: String? = null)

@Serializable data object VoiceRecorderRoute

@Serializable data object ScreenRecorderRoute

@Serializable data object VideoEditorRoute

@Serializable data object VideoForgeRoute

@Serializable data object ImageForgeRoute

@Serializable data object ImageMatrixRoute

@Serializable data object ImageOperationStackRoute

@Serializable data object AudioForgeRoute

@Serializable data object EqualizerRoute

@Serializable data object AudioStudioRoute

@Serializable data object PdfVaultRoute

@Serializable data class PdfStudioRoute(val initialTab: String? = null, val initialToolId: String? = null)

@Serializable data class UniversalConverterRoute(val initialToolId: String? = null)

@Serializable data object KeyVaultRoute

@Serializable data object BackupRoute

@Serializable data object PrayerTimesRoute

@Serializable data object AreaLookupRoute

@Serializable data object NusantaraRoute

@Serializable data object EarthquakeRoute

@Serializable data class BmkgWeatherRoute(val initialAdm4: String? = null)

@Serializable data object RegionsRoute

@Serializable data object HeroesRoute

@Serializable data object VolcanoesRoute

@Serializable data object DoasRoute

@Serializable data object SchoolRoute

@Serializable data object SundaneseRoute

@Serializable data object TtsRoute

@Serializable data object QuranRoute

@Serializable data object FootballRoute

@Serializable data object PesantrenRoute

@Serializable data object TriviaRoute

@Serializable data object RadioRoute

@Serializable data object QrScannerRoute

@Serializable data object PasswordGeneratorRoute

@Serializable data object UnitConverterRoute

@Serializable data object DuplicateFinderRoute

@Serializable data object NotesTodosRoute

@Serializable data object FlashcardsRoute

@Serializable data object FinanceRoute

// G3-B: satu layar peta bersama; initialLayer "RADAR" / "FLIGHTS" (null = default Radar).
@Serializable data class MapRoute(val initialLayer: String? = null)

@Serializable data object OpenSourceLicensesRoute

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as HariMuApp).container
        handleOAuthIntent(intent)
        handleWidgetIntent(intent)

        setContent {
            val settings by container.settings.settingsFlow.collectAsStateWithLifecycle(initialValue = AppSettings())
            val windowSizeClass = calculateWindowSizeClass(this)

            val baseContext = LocalContext.current
            val baseConfig = LocalConfiguration.current
            val targetLocale = if (settings.isEnglish) Locale.ENGLISH else Locale.forLanguageTag("id")
            val localizedConfig = remember(baseConfig, targetLocale) {
                Configuration(baseConfig).apply { setLocale(targetLocale) }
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
                LocalActivityResultRegistryOwner provides this@MainActivity,
                LocalOnBackPressedDispatcherOwner provides this@MainActivity
            ) {
                HariMuTheme(
                    themeMode = settings.resolvedThemeMode(),
                    isSystemDark = isSystemInDarkTheme(),
                    dynamicColor = settings.dynamicColor
                ) {
                    HariMuRoot(
                        container = container,
                        settings = settings,
                        widthSizeClass = windowSizeClass.widthSizeClass,
                        heightSizeClass = windowSizeClass.heightSizeClass
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleOAuthIntent(intent)
        handleWidgetIntent(intent)
    }

    private fun handleOAuthIntent(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme == "harimu" && data.host == "oauth") {
            OAuthCallbackBus.publish(data.toString())
        }
    }

    // G2-C: deep link dari widget layar utama (extra Intent yang dipasang
    // Glance lewat ActionParameters; extra dihapus setelah dibaca supaya
    // rotasi/rekreasi activity tidak membuka tujuan yang sama dua kali).
    private fun handleWidgetIntent(intent: Intent?) {
        val destination = WidgetDeepLink.parse(intent?.getStringExtra(WidgetDeepLink.EXTRA_DESTINATION))
            ?: return
        intent?.removeExtra(WidgetDeepLink.EXTRA_DESTINATION)
        WidgetDeepLinkBus.publish(destination)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HariMuRoot(
    container: AppContainer,
    settings: AppSettings,
    widthSizeClass: WindowWidthSizeClass,
    heightSizeClass: WindowHeightSizeClass
) {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    // Fase 12, U-01: tool dedicated yang menunggu persetujuan consent
    // sebelum navigasi (dialog ditampilkan di bawah, setelah NavHost).
    var pendingDedicatedTool by remember { mutableStateOf<Tool?>(null) }
    // Fix #5 (UI/UX Fase 2): favoriteIdsFlow dikumpulkan lewat StateFlow
    // eager (stateIn, SharingStarted.Eagerly), bukan langsung dengan
    // collectAsState pada Flow dingin Room. Empat putaran perbaikan sudah
    // membuktikan emisi pertama Flow dingin itu tidak pernah tiba di UI
    // di Robolectric — baik dengan collectAsStateWithLifecycle (Fase 2),
    // collectAsState (fix #4; hipotesis repeatOnLifecycle TERBANTAH oleh
    // run 47038670798), seed sebelum activity dibuat, maupun tunggu
    // ~6-8 dtk — padahal datanya ADA di Room (assert favoriteIdsFlow.first()
    // di test sendiri) dan container/database-nya SAMA (satu AppContainer
    // dari HariMuApp.onCreate; test 2 bahkan seed lewat container milik
    // activity sendiri). stateIn mulai mengoleksi upstream SECARA EAGER
    // begitu remember berjalan (saat komposisi, di Main.immediate) dan
    // StateFlow me-replay nilai terakhir ke setiap kolektor — UI tidak
    // lagi bergantung pada penangkapan emisi pertama Flow dingin oleh
    // LaunchedEffect. Di produksi setara: langganan hidup selama
    // HariMuRoot ter-composed, seperti collectAsState sebelumnya; aliran
    // settings dan jobs di bawah tetap memakai collectAsStateWithLifecycle.
    val favoriteIdsState: StateFlow<Set<String>?> = remember(container) {
        container.workspace.favoriteIdsFlow.stateIn(
            scope = scope,
            started = SharingStarted.Eagerly,
            initialValue = null
        )
    }
    val favoriteIdsOrNull by favoriteIdsState.collectAsState()
    val favoriteIds = favoriteIdsOrNull ?: emptySet()
    val favoritesLoaded = favoriteIdsOrNull != null
    val allJobs by container.jobManager.observeAllJobs().collectAsStateWithLifecycle(initialValue = emptyList())
    val activeJobCount = remember(allJobs) { allJobs.count { ToolJobWorker.isActiveStatus(it.status) } }
    val attentionJobCount = remember(allJobs) { allJobs.count { ToolJobWorker.isAttentionStatus(it.status) } }
    val toggleFavorite: (String) -> Unit = remember(container) {
        { id -> scope.launch(Dispatchers.IO) { container.workspace.toggleFavorite(id) } }
    }
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = navBackStackEntry?.destination
    // The first frame has no back stack entry yet; show the frame as if Home were active.
    val currentTopLevel = if (navBackStackEntry == null) {
        TopLevelDestination.HOME
    } else {
        TopLevelDestination.of(currentDest)
    }

    fun navigateToStudio(route: DedicatedScreenRoute) {
        when (route) {
            DedicatedScreenRoute.VIDEO_EDITOR -> navController.navigate(VideoEditorRoute)
            DedicatedScreenRoute.VOICE_RECORDER -> navController.navigate(VoiceRecorderRoute)
            DedicatedScreenRoute.SCREEN_RECORDER -> navController.navigate(ScreenRecorderRoute)
            DedicatedScreenRoute.IMAGE_MATRIX -> navController.navigate(ImageMatrixRoute)
            DedicatedScreenRoute.EQUALIZER -> navController.navigate(EqualizerRoute)
            DedicatedScreenRoute.AUDIO_STUDIO -> navController.navigate(AudioStudioRoute)
            DedicatedScreenRoute.KEY_VAULT -> navController.navigate(KeyVaultRoute)
            DedicatedScreenRoute.WORKSPACE_BACKUP -> navController.navigate(BackupRoute)
            DedicatedScreenRoute.PRAYER_TIMES -> navController.navigate(PrayerTimesRoute)
            DedicatedScreenRoute.AREA_LOOKUP -> navController.navigate(AreaLookupRoute)
            DedicatedScreenRoute.EARTHQUAKE -> navController.navigate(EarthquakeRoute)
            DedicatedScreenRoute.BMKG_WEATHER -> navController.navigate(BmkgWeatherRoute())
            DedicatedScreenRoute.REGIONS -> navController.navigate(RegionsRoute)
            DedicatedScreenRoute.HEROES -> navController.navigate(HeroesRoute)
            DedicatedScreenRoute.VOLCANOES -> navController.navigate(VolcanoesRoute)
            DedicatedScreenRoute.DUAS -> navController.navigate(DoasRoute)
            DedicatedScreenRoute.SCHOOLS -> navController.navigate(SchoolRoute)
            DedicatedScreenRoute.SUNDANESE -> navController.navigate(SundaneseRoute)
            DedicatedScreenRoute.CROSSWORD -> navController.navigate(TtsRoute)
            DedicatedScreenRoute.QURAN -> navController.navigate(QuranRoute)
            DedicatedScreenRoute.FOOTBALL -> navController.navigate(FootballRoute)
            DedicatedScreenRoute.PESANTREN -> navController.navigate(PesantrenRoute)
            DedicatedScreenRoute.TRIVIA -> navController.navigate(TriviaRoute)
            DedicatedScreenRoute.RADIO -> navController.navigate(RadioRoute)
            DedicatedScreenRoute.QR_SCANNER -> navController.navigate(QrScannerRoute)
            DedicatedScreenRoute.PASSWORD_GENERATOR -> navController.navigate(PasswordGeneratorRoute)
            DedicatedScreenRoute.UNIT_CONVERTER -> navController.navigate(UnitConverterRoute)
            DedicatedScreenRoute.DUPLICATE_FINDER -> navController.navigate(DuplicateFinderRoute)
            DedicatedScreenRoute.NOTES_TODOS -> navController.navigate(NotesTodosRoute)
            DedicatedScreenRoute.FLASHCARDS -> navController.navigate(FlashcardsRoute)
            DedicatedScreenRoute.FINANCE -> navController.navigate(FinanceRoute)
            DedicatedScreenRoute.MAP_RADAR -> navController.navigate(MapRoute(MapLayer.RADAR.name))
            DedicatedScreenRoute.MAP_FLIGHTS -> navController.navigate(MapRoute(MapLayer.FLIGHTS.name))
            DedicatedScreenRoute.SETTINGS -> navController.navigateToTopLevel(TopLevelDestination.SETTINGS)
        }
    }

    fun openTool(tool: Tool, jobId: String? = null) {
        val dedicated = tool.dedicatedRoute
        if (dedicated != null) {
            // Fase 12, U-01: gate consent untuk tool dedicated (pola yang
            // sama dengan tombol Run di ToolScreen). Tool generik sudah
            // di-gate di ToolScreen — jangan di-gate ganda di sini.
            if (tool.requiresNetwork && tool.requiresUploadConsent) {
                scope.launch {
                    val consent = runCatching { container.aiClient.hasUploadConsent() }.getOrDefault(false)
                    if (consent) {
                        navigateToStudio(dedicated)
                    } else {
                        pendingDedicatedTool = tool
                    }
                }
            } else {
                navigateToStudio(dedicated)
            }
        } else {
            navController.navigate(ToolRoute(tool.id, jobId))
        }
    }

    // G2-C: deep link widget layar utama (pola yang sama dengan OAuthCallbackBus).
    // Jalan pintas tool lewat openTool supaya gate consent U-01 tetap berlaku.
    LaunchedEffect(Unit) {
        WidgetDeepLinkBus.flow.collect { destination ->
            when (destination) {
                WidgetDestination.Prayer -> navController.navigate(PrayerTimesRoute)
                WidgetDestination.Jobs -> navController.navigateToTopLevel(TopLevelDestination.HISTORY)
                is WidgetDestination.Tool -> {
                    ToolRegistry.findById(destination.toolId)?.let { openTool(it) }
                }
            }
        }
    }

    HariMuAppShell(
        widthSizeClass = widthSizeClass,
        heightSizeClass = heightSizeClass,
        currentDestination = currentDest,
        // Primary navigation belongs to the persistent tabs; the Nusantara hub is a frame
        // destination opened from content and keeps only its top bar with an up action.
        showNavigation = currentTopLevel?.showInNavigationBar == true,
        onSelectDestination = { destination -> navController.navigateToTopLevel(destination) },
        topBar = {
            if (currentTopLevel != null && !currentTopLevel.providesOwnTopBar) {
                val topBarTitleRes = when (currentTopLevel) {
                    TopLevelDestination.FAVORITES -> R.string.nav_favorites
                    TopLevelDestination.HISTORY -> R.string.nav_history
                    TopLevelDestination.SETTINGS -> R.string.nav_settings
                    else -> R.string.app_name
                }
                HariMuTopBar(
                    title = stringResource(topBarTitleRes),
                    onBack = if (!currentTopLevel.showInNavigationBar) {
                        { navController.popBackStack() }
                    } else {
                        null
                    },
                    backTestTag = SHELL_UP_BUTTON_TAG
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        ) {
            NavHost(
                navController = navController,
                startDestination = HomeRoute
            ) {
                composable<HomeRoute> {
                    // Fase 2 UI/UX: dashboard Home — ViewModel milik back stack entry Home.
                    val homeViewModel: HomeViewModel = viewModel(
                        factory = HomeViewModel.Factory(container, settings.aiGatewayUrl)
                    )
                    val context = LocalContext.current
                    HomeScreen(
                        isEnglish = settings.isEnglish,
                        favoriteIds = favoriteIds,
                        viewModel = homeViewModel,
                        themeMode = settings.resolvedThemeMode(),
                        onOpenTool = { tool -> openTool(tool) },
                        onOpenGroup = { group ->
                            when (group) {
                                ToolGroup.NUSANTARA -> navController.navigate(NusantaraRoute)
                                ToolGroup.AUDIO -> navController.navigate(AudioForgeRoute)
                                ToolGroup.PDF -> navController.navigate(PdfVaultRoute)
                                ToolGroup.CONVERTER -> navController.navigate(UniversalConverterRoute())
                                else -> navController.navigate(CatalogRoute(group.name))
                            }
                        },
                        onToggleFavorite = toggleFavorite,
                        activeJobCount = activeJobCount,
                        attentionJobCount = attentionJobCount,
                        onOpenJobCenter = { navController.navigateToTopLevel(TopLevelDestination.HISTORY) },
                        isLoadingWorkspace = !favoritesLoaded,
                        onOpenCatalog = { navController.navigateToTopLevel(TopLevelDestination.CATALOG) },
                        onOpenFavorites = { navController.navigateToTopLevel(TopLevelDestination.FAVORITES) },
                        onSearchInCatalog = { query ->
                            navController.navigate(CatalogRoute(groupName = null, initialQuery = query))
                        },
                        gatewayUrl = settings.aiGatewayUrl,
                        onOpenSettings = { navController.navigateToTopLevel(TopLevelDestination.SETTINGS) },
                        onOpenHistoryItem = { item ->
                            val file = File(item.outputPath)
                            if (item.outputPath.isNotBlank() && file.exists()) {
                                openFile(
                                    ToolOutputFile(file, item.mimeType, item.outputName, item.summary),
                                    container.storage,
                                    context
                                )
                            } else {
                                ToolRegistry.findById(item.toolId)?.let { openTool(it) }
                            }
                        },
                        onShareHistoryItem = { item ->
                            val file = File(item.outputPath)
                            if (item.outputPath.isNotBlank() && file.exists()) {
                                shareFile(
                                    ToolOutputFile(file, item.mimeType, item.outputName, item.summary),
                                    container.storage,
                                    context
                                )
                            }
                        }
                    )
                }
                composable<HistoryRoute> {
                    HistoryScreen(
                        container = container,
                        onOpenTool = { id, jid ->
                            ToolRegistry.findById(id)?.let { tool -> openTool(tool, jid) }
                        }
                    )
                }
                composable<FavoritesRoute> {
                    FavoritesScreen(
                        isEnglish = settings.isEnglish,
                        favoriteIds = favoriteIds,
                        onOpenTool = ::openTool,
                        onToggleFavorite = toggleFavorite,
                        isLoading = !favoritesLoaded,
                        onBrowseCatalog = { navController.navigateToTopLevel(TopLevelDestination.CATALOG) }
                    )
                }
                composable<SettingsRoute> {
                    SettingsScreen(
                        container = container,
                        settings = settings,
                        onOpenStudio = ::navigateToStudio,
                        onOpenInternalTool = { id -> navController.navigate(ToolRoute(id)) },
                        onOpenLicenses = { navController.navigate(OpenSourceLicensesRoute) }
                    )
                }
                composable<CatalogRoute> { entry ->
                    val args = entry.toRoute<CatalogRoute>()
                    val initialGroup = args.groupName?.let { name ->
                        ToolGroup.entries.firstOrNull { it.name == name }
                    }
                    CatalogScreen(
                        initialGroup = initialGroup,
                        isEnglish = settings.isEnglish,
                        favoriteIds = favoriteIds,
                        onOpenTool = ::openTool,
                        onToggleFavorite = toggleFavorite,
                        // Direct entries into a group or pre-filled query keep an explicit way back;
                        // the catalog tab itself is a root destination and has nothing to pop.
                        onBack = if (args.groupName != null || !args.initialQuery.isNullOrBlank()) {
                            { navController.popBackStack() }
                        } else {
                            null
                        },
                        onOpenAudioForge = { navController.navigate(AudioForgeRoute) },
                        onOpenImageForge = { navController.navigate(ImageForgeRoute) },
                        onOpenImageMatrix = { navController.navigate(ImageMatrixRoute) },
                        onOpenPdfVault = { navController.navigate(PdfVaultRoute) },
                        onOpenPdfStudio = { navController.navigate(PdfStudioRoute()) },
                        onOpenUniversalConverter = { navController.navigate(UniversalConverterRoute()) },
                        onOpenVideoForge = { navController.navigate(VideoForgeRoute) },
                        initialQuery = args.initialQuery.orEmpty()
                    )
                }
                composable<ToolRoute> { entry ->
                    val args = entry.toRoute<ToolRoute>()
                    ToolScreen(
                        toolId = args.toolId,
                        container = container,
                        isEnglish = settings.isEnglish,
                        isFavorite = args.toolId in favoriteIds,
                        onToggleFavorite = { toggleFavorite(args.toolId) },
                        onBack = { navController.popBackStack() },
                        onOpenPdfStudio = { tab, id ->
                            navController.navigate(PdfStudioRoute(initialTab = tab, initialToolId = id))
                        },
                        onOpenUniversalConverter = { id ->
                            navController.navigate(UniversalConverterRoute(initialToolId = id))
                        },
                        initialJobId = args.jobId,
                        onOpenJobCenter = { navController.navigateToTopLevel(TopLevelDestination.HISTORY) },
                        onOpenSettings = { navController.navigateToTopLevel(TopLevelDestination.SETTINGS) }
                    )
                }
                composable<VoiceRecorderRoute> {
                    VoiceRecorderScreen(container, settings.isEnglish) { navController.popBackStack() }
                }
                composable<ScreenRecorderRoute> {
                    ScreenRecorderScreen(container, settings.isEnglish) { navController.popBackStack() }
                }
                composable<VideoEditorRoute> {
                    VideoEditorScreen(
                        container = container,
                        isEnglish = settings.isEnglish,
                        onOpenTool = { toolId -> navController.navigate(ToolRoute(toolId)) },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable<VideoForgeRoute> {
                    VideoForgeScreen(
                        container = container,
                        isEnglish = settings.isEnglish,
                        onOpenTool = ::openTool,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable<ImageForgeRoute> {
                    ImageForgeScreen(
                        container = container,
                        isEnglish = settings.isEnglish,
                        onOpenTool = ::openTool,
                        onOpenImageMatrix = { navController.navigate(ImageMatrixRoute) },
                        onOpenOperationStack = { navController.navigate(ImageOperationStackRoute) },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable<ImageMatrixRoute> {
                    ImageMatrixScreen(container, settings.isEnglish) { navController.popBackStack() }
                }
                composable<ImageOperationStackRoute> {
                    ImageOperationStackScreen(container, settings.isEnglish) { navController.popBackStack() }
                }
                composable<AudioForgeRoute> {
                    AudioForgeScreen(
                        container = container,
                        isEnglish = settings.isEnglish,
                        onOpenTool = ::openTool,
                        onOpenAudioStudio = { navController.navigate(AudioStudioRoute) },
                        onOpenEqualizer = { navController.navigate(EqualizerRoute) },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable<EqualizerRoute> {
                    EqualizerScreen(container, settings.isEnglish) { navController.popBackStack() }
                }
                composable<AudioStudioRoute> {
                    AudioStudioScreen(
                        container = container,
                        isEnglish = settings.isEnglish,
                        onOpenTool = { toolId -> navController.navigate(ToolRoute(toolId)) },
                        onOpenVoiceRecorder = { navController.navigate(VoiceRecorderRoute) },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable<PdfVaultRoute> {
                    PdfVaultScreen(
                        container = container,
                        isEnglish = settings.isEnglish,
                        onOpenTool = ::openTool,
                        onOpenPdfStudio = { tab, id ->
                            navController.navigate(PdfStudioRoute(initialTab = tab.name, initialToolId = id))
                        },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable<PdfStudioRoute> { entry ->
                    val args = entry.toRoute<PdfStudioRoute>()
                    PdfStudioScreen(
                        container = container,
                        isEnglish = settings.isEnglish,
                        initialToolId = args.initialToolId,
                        initialTabName = args.initialTab,
                        onOpenTool = { toolId -> navController.navigate(ToolRoute(toolId)) },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable<UniversalConverterRoute> { entry ->
                    val args = entry.toRoute<UniversalConverterRoute>()
                    UniversalConverterScreen(
                        container = container,
                        isEnglish = settings.isEnglish,
                        initialToolId = args.initialToolId,
                        onOpenTool = ::openTool,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable<KeyVaultRoute> {
                    KeyVaultScreen(container, settings.isEnglish) { navController.popBackStack() }
                }
                composable<BackupRoute> {
                    BackupScreen(container, settings.isEnglish) { navController.popBackStack() }
                }
                composable<PrayerTimesRoute> {
                    PrayerTimesScreen(container, settings.isEnglish) { navController.popBackStack() }
                }
                composable<AreaLookupRoute> {
                    AreaLookupScreen(container, settings.isEnglish) { navController.popBackStack() }
                }
                composable<NusantaraRoute> {
                    NusantaraHubScreen(
                        container = container,
                        isEnglish = settings.isEnglish,
                        onOpenTool = { tool -> openTool(tool) },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable<EarthquakeRoute> {
                    EarthquakeScreen(container, settings.isEnglish) { navController.popBackStack() }
                }
                composable<TriviaRoute> {
                    TriviaScreen(settings.isEnglish) { navController.popBackStack() }
                }
                composable<RadioRoute> {
                    RadioScreen(settings.isEnglish) { navController.popBackStack() }
                }
                composable<QrScannerRoute> {
                    QrScannerScreen(container, settings.isEnglish) { navController.popBackStack() }
                }
                composable<PasswordGeneratorRoute> {
                    PasswordGeneratorScreen(settings.isEnglish) { navController.popBackStack() }
                }
                composable<UnitConverterRoute> {
                    UnitConverterScreen(settings.isEnglish) { navController.popBackStack() }
                }
                composable<DuplicateFinderRoute> {
                    DuplicateFinderScreen(container, settings.isEnglish) { navController.popBackStack() }
                }
                composable<NotesTodosRoute> {
                    NotesTodosScreen(container, settings.isEnglish) { navController.popBackStack() }
                }
                composable<FlashcardsRoute> {
                    FlashcardsScreen(container, settings.isEnglish) { navController.popBackStack() }
                }
                composable<FinanceRoute> {
                    FinanceScreen(container, settings.isEnglish) { navController.popBackStack() }
                }
                composable<MapRoute> { entry ->
                    val args = entry.toRoute<MapRoute>()
                    val initialLayer = when (args.initialLayer) {
                        MapLayer.FLIGHTS.name -> MapLayer.FLIGHTS
                        MapLayer.RADAR.name -> MapLayer.RADAR
                        else -> null
                    }
                    MapScreen(
                        container = container,
                        isEnglish = settings.isEnglish,
                        initialLayer = initialLayer,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable<BmkgWeatherRoute> { entry ->
                    val args = entry.toRoute<BmkgWeatherRoute>()
                    WeatherScreen(
                        container = container,
                        isEnglish = settings.isEnglish,
                        initialAdm4 = args.initialAdm4,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable<RegionsRoute> {
                    RegionsScreen(
                        container = container,
                        isEnglish = settings.isEnglish,
                        onOpenWeather = { adm4 -> navController.navigate(BmkgWeatherRoute(initialAdm4 = adm4)) },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable<HeroesRoute> {
                    HeroesScreen(container, settings.isEnglish) { navController.popBackStack() }
                }
                composable<VolcanoesRoute> {
                    VolcanoesScreen(container, settings.isEnglish) { navController.popBackStack() }
                }
                composable<DoasRoute> {
                    DoasScreen(container, settings.isEnglish) { navController.popBackStack() }
                }
                composable<SchoolRoute> {
                    SchoolScreen(container, settings.isEnglish) { navController.popBackStack() }
                }
                composable<SundaneseRoute> {
                    SundaneseScreen(container, settings.isEnglish) { navController.popBackStack() }
                }
                composable<TtsRoute> {
                    TtsScreen(container, settings.isEnglish) { navController.popBackStack() }
                }
                composable<QuranRoute> {
                    QuranScreen(container, settings.isEnglish) { navController.popBackStack() }
                }
                composable<FootballRoute> {
                    FootballScreen(container, settings.isEnglish) { navController.popBackStack() }
                }
                composable<PesantrenRoute> {
                    PesantrenScreen(container, settings.isEnglish) { navController.popBackStack() }
                }
                composable<OpenSourceLicensesRoute> {
                    OpenSourceLicensesScreen(
                        isEnglish = settings.isEnglish,
                        onBack = { navController.popBackStack() }
                    )
                }
            }

            // Fase 12, U-01: dialog consent tool dedicated (AlertDialog
            // membuka window sendiri; penempatan di sini hanya soal komposisi).
            pendingDedicatedTool?.let { pendingTool ->
                UploadConsentDialog(
                    onConfirm = {
                        pendingDedicatedTool = null
                        scope.launch {
                            container.settings.setAiUploadConsent(true)
                            pendingTool.dedicatedRoute?.let { navigateToStudio(it) }
                        }
                    },
                    onDismiss = { pendingDedicatedTool = null },
                    isEnglish = settings.isEnglish,
                    // Fase 11, S-6: tool API langsung menampilkan provider
                    // sebenarnya, bukan host gateway.
                    directDestination = pendingTool.consentDestination,
                    // Fase 13, U-06: sebut juga destinasi fallback yang mungkin
                    // menerima data saat ProviderChain memilih provider lain.
                    fallbackDestinations = fallbackDestinationLabels(
                        pendingTool.id,
                        pendingTool.consentDestination
                    )
                )
            }
        }
    }
}
