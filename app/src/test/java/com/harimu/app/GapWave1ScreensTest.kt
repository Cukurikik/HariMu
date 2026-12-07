package com.harimu.app

import android.Manifest
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import android.view.View
import android.view.ViewGroup
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.setContent
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Density
import androidx.lifecycle.LifecycleOwner
import androidx.test.core.app.ApplicationProvider
import com.google.common.util.concurrent.ListenableFuture
import com.harimu.app.core.design.HariMuTheme
import com.harimu.app.core.design.ThemeMode
import com.harimu.app.core.toolapi.DedicatedScreenRoute
import com.harimu.app.core.toolapi.ToolRegistry
import com.harimu.app.feature.studios.PasswordGeneratorScreen
import com.harimu.app.feature.studios.QrCameraBinder
import com.harimu.app.feature.studios.QrScannerScreen
import com.harimu.app.feature.studios.UnitConverterScreen
import java.util.Locale
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

/**
 * Smoke test layar Gelombang 1-A (CORE-25, CORE-26, CNV-29) — pola repo:
 * Robolectric + ActivityController + setTestContent, tanpa
 * `createComposeRule` (tidak ada Compose UI test di repo ini).
 *
 * File BARU — sengaja terpisah dari FinalisasiAccessibilityTest.kt
 * (perintah koordinator 2026-12-04 18:20 WIB: file itu jangan diedit).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class GapWave1ScreensTest {

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun unitConverterScreen_defaultMenampilkanHasilKmKeMeter() {
        withMainActivity { activity ->
            setTestContent(activity, isEnglish = false) {
                UnitConverterScreen(isEnglish = false) {}
            }
            val nodes = collectSemanticsNodes(activity.window.decorView)
            val result = findByTag(nodes, "uc_result_text")
            assertNotNull("Expected uc_result_text", result)
            val text = collectAllText(listOf(result!!)).joinToString(" ")
            assertTrue("Expected '1.000 m' in '$text'", text.contains("1.000 m"))
            assertNotNull(findByTag(nodes, "uc_category_weight"))
            assertNotNull(findByTag(nodes, "uc_category_temperature"))
        }
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun unitConverterScreen_inputTidakValid_menampilkanPesan() {
        withMainActivity { activity ->
            setTestContent(activity, isEnglish = false) {
                UnitConverterScreen(isEnglish = false) {}
            }
            val field = findByTag(collectSemanticsNodes(activity.window.decorView), "uc_input_field")
            assertNotNull("Expected uc_input_field", field)
            setTextNode(field!!, "abc")
            flushMainUi(activity)
            val texts = collectAllText(collectSemanticsNodes(activity.window.decorView))
            assertTrue(
                "Expected invalid-number message, got: $texts",
                texts.any { it.contains("Masukkan angka yang valid") }
            )
        }
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun passwordGeneratorScreen_generateMenampilkanHasilDanKekuatan() {
        withMainActivity { activity ->
            setTestContent(activity, isEnglish = false) {
                PasswordGeneratorScreen(isEnglish = false) {}
            }
            val generate = scrollUntilTag(activity, "pw_generate_button")
            assertNotNull("Expected pw_generate_button", generate)
            clickNode(generate!!)
            flushMainUi(activity)
            val nodes = collectSemanticsNodes(activity.window.decorView)
            assertNotNull(findByTag(nodes, "pw_result_text"))
            assertNotNull(findByTag(nodes, "pw_strength_text"))
            assertNotNull(findByTag(nodes, "pw_copy_button"))
            val texts = collectAllText(nodes)
            assertTrue("Expected strength label, got: $texts", texts.any { it.contains("Kekuatan") })
        }
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun passwordGeneratorScreen_modePassphrase_menampilkanSliderKata() {
        withMainActivity { activity ->
            setTestContent(activity, isEnglish = false) {
                PasswordGeneratorScreen(isEnglish = false) {}
            }
            val mode = findByTag(collectSemanticsNodes(activity.window.decorView), "pw_mode_passphrase")
            assertNotNull("Expected pw_mode_passphrase", mode)
            clickNode(mode!!)
            flushMainUi(activity)
            val nodes = collectSemanticsNodes(activity.window.decorView)
            assertNotNull(findByTag(nodes, "pw_words_slider"))
        }
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun qrScannerScreen_tabBuat_generateMenampilkanGambar() {
        withMainActivity { activity ->
            val container = (activity.application as HariMuApp).container
            setTestContent(activity, isEnglish = false) {
                QrScannerScreen(container, isEnglish = false) {}
            }
            val field = findByTag(collectSemanticsNodes(activity.window.decorView), "qr_content_field")
            assertNotNull("Expected qr_content_field", field)
            setTextNode(field!!, "https://harimu.app")
            flushMainUi(activity)
            val generate = scrollUntilTag(activity, "qr_generate_button")
            assertNotNull("Expected qr_generate_button", generate)
            clickNode(generate!!)
            flushMainUi(activity)
            val nodes = collectSemanticsNodes(activity.window.decorView)
            assertNotNull(findByTag(nodes, "qr_result_image"))
            assertNotNull(findByTag(nodes, "qr_save_button"))
            assertNotNull(findByTag(nodes, "qr_share_button"))
        }
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun qrScannerScreen_tabPindai_menampilkanTombolGaleri() {
        withMainActivity { activity ->
            val container = (activity.application as HariMuApp).container
            setTestContent(activity, isEnglish = false) {
                QrScannerScreen(container, isEnglish = false) {}
            }
            val tab = findByTag(collectSemanticsNodes(activity.window.decorView), "qr_tab_scan")
            assertNotNull("Expected qr_tab_scan", tab)
            clickNode(tab!!)
            flushMainUi(activity)
            val nodes = collectSemanticsNodes(activity.window.decorView)
            assertNotNull(findByTag(nodes, "qr_pick_gallery_button"))
        }
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun qrScannerScreen_tabPindai_kameraGagal_menampilkanPesanError() {
        val failingBinder = object : QrCameraBinder {
            override suspend fun bind(
                providerFuture: ListenableFuture<ProcessCameraProvider>,
                lifecycleOwner: LifecycleOwner,
                preview: Preview,
                analysis: ImageAnalysis
            ): Unit = throw IllegalStateException("Kamera dipakai aplikasi lain")
        }
        withMainActivity { activity ->
            val appContext = ApplicationProvider.getApplicationContext<Context>()
            shadowOf(appContext.packageManager).grantPermissions(Manifest.permission.CAMERA)
            val container = (activity.application as HariMuApp).container
            setTestContent(activity, isEnglish = false) {
                QrScannerScreen(container, isEnglish = false, cameraBinder = failingBinder) {}
            }
            val tab = findByTag(collectSemanticsNodes(activity.window.decorView), "qr_tab_scan")
            assertNotNull("Expected qr_tab_scan", tab)
            clickNode(tab!!)
            flushMainUi(activity)
            val start = scrollUntilTag(activity, "qr_start_camera_button")
            assertNotNull("Expected qr_start_camera_button", start)
            clickNode(start!!)
            flushMainUi(activity)
            flushMainUi(activity)
            val nodes = collectSemanticsNodes(activity.window.decorView)
            assertNotNull(
                "Expected qr_camera_error saat bind kamera gagal",
                findByTag(nodes, "qr_camera_error")
            )
            val texts = collectAllText(nodes)
            assertTrue(
                "Pesan error kamera harus terbaca pengguna",
                texts.any { it.contains("Kamera tidak dapat dibuka") }
            )
        }
    }

    @Test
    fun gapWave1Tools_terdaftarDenganRuteDedicatedDanTanpaConsent() {
        val byId = ToolRegistry.allTools.associateBy { it.id }
        val qr = byId.getValue("CORE-25")
        assertEquals(DedicatedScreenRoute.QR_SCANNER, qr.dedicatedRoute)
        assertFalse("CORE-25 on-device — tidak perlu consent", qr.requiresUploadConsent)
        val pw = byId.getValue("CORE-26")
        assertEquals(DedicatedScreenRoute.PASSWORD_GENERATOR, pw.dedicatedRoute)
        assertFalse("CORE-26 on-device — tidak perlu consent", pw.requiresUploadConsent)
        val uc = byId.getValue("CNV-29")
        assertEquals(DedicatedScreenRoute.UNIT_CONVERTER, uc.dedicatedRoute)
        assertFalse("CNV-29 on-device — tidak perlu consent", uc.requiresUploadConsent)
    }

    // ---- Helper pola repo (disalin dari P13UxAndAccessibilityTest) ----

    private fun collectAllText(nodes: List<SemanticsNode>): List<String> = nodes.flatMap { node ->
        node.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }
    }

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

    private fun scrollUntilTag(activity: MainActivity, tag: String): SemanticsNode? {
        val nodes = scrollUntilPredicate(activity) { current ->
            val node = findByTag(current, tag) ?: return@scrollUntilPredicate false
            node.size.height > 0 && (node.boundsInRoot.bottom - node.boundsInRoot.top) >= node.size.height - 1f
        }
        return findByTag(nodes, tag)
    }

    private fun scrollUntilPredicate(
        activity: MainActivity,
        predicate: (List<SemanticsNode>) -> Boolean
    ): List<SemanticsNode> {
        repeat(25) {
            flushMainUi(activity, frames = 2)
            val nodes = collectSemanticsNodes(activity.window.decorView)
            if (predicate(nodes)) return nodes
            val scrollable = nodes.lastOrNull { node ->
                node.config.getOrNull(SemanticsProperties.VerticalScrollAxisRange) != null &&
                    node.config.getOrNull(SemanticsActions.ScrollBy) != null
            } ?: nodes.lastOrNull { it.config.getOrNull(SemanticsActions.ScrollBy) != null }
                ?: return nodes
            scrollable.config.getOrNull(SemanticsActions.ScrollBy)?.action?.invoke(0f, 520f)
            flushMainUi(activity, frames = 2)
        }
        return collectSemanticsNodes(activity.window.decorView)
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

    private fun clickNode(node: SemanticsNode) {
        val action = node.config.getOrNull(SemanticsActions.OnClick)?.action
            ?: error("Semantics node ${node.config.getOrNull(SemanticsProperties.TestTag)} has no OnClick action")
        action.invoke()
    }

    private fun setTextNode(node: SemanticsNode, text: String) {
        val action = node.config.getOrNull(SemanticsActions.SetText)?.action
            ?: error("Semantics node ${node.config.getOrNull(SemanticsProperties.TestTag)} has no SetText action")
        action.invoke(AnnotatedString(text))
    }
}
