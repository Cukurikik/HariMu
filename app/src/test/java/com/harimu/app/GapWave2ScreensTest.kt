package com.harimu.app

import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import android.view.View
import android.view.ViewGroup
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.setContent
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
import androidx.compose.ui.unit.Density
import com.harimu.app.core.design.HariMuTheme
import com.harimu.app.core.design.ThemeMode
import com.harimu.app.core.toolapi.DedicatedScreenRoute
import com.harimu.app.core.toolapi.ToolRegistry
import com.harimu.app.feature.studios.DuplicateFinderScreen
import java.io.File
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
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

/**
 * Smoke test layar Gelombang 2-E (CORE-28) — pola GapWave1ScreensTest:
 * Robolectric + ActivityController + setTestContent, tanpa
 * `createComposeRule` (tidak ada Compose UI test di repo ini).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class GapWave2ScreensTest {

    @Test
    fun gapWave2Tools_terdaftarDenganRuteDedicatedDanTanpaConsent() {
        val byId = ToolRegistry.allTools.associateBy { it.id }
        val dup = byId.getValue("CORE-28")
        assertEquals(DedicatedScreenRoute.DUPLICATE_FINDER, dup.dedicatedRoute)
        assertFalse("CORE-28 on-device — tidak perlu consent", dup.requiresUploadConsent)
        assertFalse("CORE-28 on-device — tidak butuh jaringan", dup.requiresNetwork)
        assertEquals("Pencari Duplikat", dup.title(isEnglish = false))
        assertTrue(ToolRegistry.search("duplikat", isEnglish = false).any { it.id == "CORE-28" })
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun duplicateFinderScreen_idleMenampilkanTombolPindai() {
        withMainActivity { activity ->
            val container = (activity.application as HariMuApp).container
            setTestContent(activity, isEnglish = false) {
                DuplicateFinderScreen(container, isEnglish = false) {}
            }
            val nodes = collectSemanticsNodes(activity.window.decorView)
            assertNotNull(findByTag(nodes, "dup_scan_button"))
            assertTrue(collectAllText(nodes).any { it.contains("Pencari Duplikat") })
        }
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun duplicateFinderScreen_scanMenampilkanKelompokDuplikat() {
        withMainActivity { activity ->
            val container = (activity.application as HariMuApp).container
            val content = "duplikat layar".toByteArray(Charsets.UTF_8)
            val oldest = File(container.storage.outputsDir, "HariMu_CORE-01_20261205_120000.txt").apply {
                writeBytes(content)
                setLastModified(1_000L)
            }
            val newest = File(container.storage.outputsDir, "HariMu_CORE-01_20261205_120001.txt").apply {
                writeBytes(content)
                setLastModified(2_000L)
            }
            try {
                setTestContent(activity, isEnglish = false) {
                    DuplicateFinderScreen(container, isEnglish = false) {}
                }
                val scanButton = findByTag(
                    collectSemanticsNodes(activity.window.decorView),
                    "dup_scan_button"
                )
                assertNotNull("Expected dup_scan_button", scanButton)
                clickNode(scanButton!!)
                // Pindai jalan di Dispatchers.IO + StateFlow; pompa looper utama
                // sambil menunggu kartu kelompok muncul (batas ~15 detik).
                var nodes = collectSemanticsNodes(activity.window.decorView)
                var found = findByTag(nodes, "dup_group_0")
                var tries = 0
                while (found == null && tries < 150) {
                    flushMainUi(activity, frames = 2)
                    Thread.sleep(100)
                    nodes = collectSemanticsNodes(activity.window.decorView)
                    found = findByTag(nodes, "dup_group_0")
                    tries++
                }
                assertNotNull("Expected dup_group_0 setelah pindai", found)
                assertNotNull(findByTag(nodes, "dup_summary_card"))
                // Fix #3 G2-E: tombol hapus adalah item terakhir LazyColumn —
                // setelah kartu ringkasan (±332dp) + kartu grup (±192dp)
                // posisinya ±556dp, di bawah lipatan viewport ±552dp (top
                // bar 64dp + status bar 24dp), jadi LazyColumn belum
                // mengomposisinya. BUKAN seleksi kosong: pindai selesai dan
                // grup tampil, dan selectedPaths = {newest} (default minus
                // protected kosong di lingkungan test). Gulir dulu
                // (langkah 200f — pelajaran G1-B) sampai tombol muncul.
                nodes = scrollUntilPredicate(activity, stepPx = 200f) {
                    findByTag(it, "dup_delete_button") != null
                }
                assertNotNull(findByTag(nodes, "dup_delete_button"))
                // Checkbox berkas terbaru (indeks 1) ada; yang tertua dipertahankan.
                assertNotNull(findByTag(nodes, "dup_file_checkbox_0_1"))
            } finally {
                oldest.delete()
                newest.delete()
            }
        }
    }

    // ---- Helper pola repo (disalin dari GapWave1ScreensTest) ----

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

    // Pola NusantaraAndUtilitiesUiTest:889 — gulir LazyColumn selangkah demi
    // selangkah sampai predikat terpenuhi (langkah 200f — pelajaran G1-B:
    // langkah 900f melompati seksi pada density 1.0).
    private fun scrollUntilPredicate(
        activity: MainActivity,
        stepPx: Float = 900f,
        predicate: (List<SemanticsNode>) -> Boolean
    ): List<SemanticsNode> {
        repeat(20) {
            flushMainUi(activity, frames = 2)
            val nodes = collectSemanticsNodes(activity.window.decorView)
            if (predicate(nodes)) return nodes
            val scrollable = nodes.lastOrNull { node ->
                node.config.getOrNull(SemanticsProperties.VerticalScrollAxisRange) != null &&
                    node.config.getOrNull(SemanticsActions.ScrollBy) != null
            } ?: nodes.lastOrNull { it.config.getOrNull(SemanticsActions.ScrollBy) != null }
                ?: return nodes
            scrollable.config.getOrNull(SemanticsActions.ScrollBy)?.action?.invoke(0f, stepPx)
            flushMainUi(activity, frames = 2)
        }
        return collectSemanticsNodes(activity.window.decorView)
    }
}
