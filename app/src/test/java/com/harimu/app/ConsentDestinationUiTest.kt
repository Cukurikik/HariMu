package com.harimu.app

import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

/**
 * Regresi Fase 12: dialog consent untuk tool dedicated lama.
 *
 * Bukti masalah: tool dedicated (NUS-01..12, CORE-15/16) dibuka lewat
 * `openTool` di MainActivity yang langsung `navigateToStudio` tanpa
 * memeriksa consent — dialog consent (dengan destinasi benar) tidak pernah
 * muncul untuk tool yang mengirim data pengguna. Gate di ToolScreen hanya
 * berlaku untuk tool generik. Test ini membuktikan dialog muncul dengan
 * host yang benar, dan tool tanpa data pengguna membuka layar langsung.
 *
 * Harness disalin dari HariMuUiAndNavigationTest (pola yang sama).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class ConsentDestinationUiTest {

    @Test
    // Locale ID dipaksa: Robolectric default en-US sehingga stringResource
    // mengambil values-en; test ini meng-assert copy Indonesia (body dialog
    // + "Batal"). Mekanisme: @Config qualifiers bahasa (dok. Robolectric
    // "Device Configuration": locale default en-rUS bila tak disebut).
    @Config(qualifiers = "in-rID-w360dp-h640dp")
    fun dedicatedToolYangMengirimData_menampilkanDialogDenganDestinasiBenar() {
        withMainActivity { activity ->
            openNusantaraHub(activity)

            val doaNode = scrollUntilTag(activity, "nusantara_tool_NUS-06")
            assertNotNull("Expected nusantara_tool_NUS-06 in hub", doaNode)
            clickNode(doaNode!!)
            val dialogNodes = waitUntilNodes(activity) { nodes ->
                findByText(nodes, "Host: doa-doa-api-ahmadramadhan.fly.dev") != null
            }
            assertNotNull(
                "Expected consent dialog showing the true destination for NUS-06",
                findByText(dialogNodes, "Host: doa-doa-api-ahmadramadhan.fly.dev")
            )
            assertNotNull(
                "Expected direct-provider body in the dialog",
                findByText(dialogNodes, "Data yang Anda masukkan akan dikirim ke penyedia di atas.")
            )

            // Batal: dialog tertutup, layar tidak berpindah (tetap di hub).
            val cancelNode = findByText(dialogNodes, "Batal")
            assertNotNull("Expected Batal button in the dialog", cancelNode)
            clickNode(cancelNode!!)
            flushMainUi(activity, frames = 8)
            val afterDismiss = collectAllWindowSemanticsNodes(activity)
            assertNotNull(findByTag(afterDismiss, "nusantara_hub_list"))
            assertNull(
                "Dialog must be gone after Batal",
                findByText(afterDismiss, "Host: doa-doa-api-ahmadramadhan.fly.dev")
            )
        }
    }

    @Test
    @Config(qualifiers = "in-rID-w360dp-h640dp")
    fun dedicatedToolTanpaDataPengguna_membukaLayarLangsungTanpaDialog() {
        withMainActivity { activity ->
            openNusantaraHub(activity)

            val quakeNode = scrollUntilTag(activity, "nusantara_tool_NUS-01")
            assertNotNull("Expected nusantara_tool_NUS-01 in hub", quakeNode)
            clickNode(quakeNode!!)
            // Fase 12: "nusantara_quake_card" adalah banner LiveQuake di HUB
            // (NusantaraHubScreen) — setelah navigasi, hub tidak lagi
            // ter-composer sehingga tag itu tidak pernah muncul di sini.
            // Tag kartu utama layar gempa adalah "earthquake_latest_card"
            // (preseden: NusantaraAndUtilitiesUiTest menunggu tag yang sama).
            // Fetch BMKG ASLI (3 feed: autogempa/gempaterkini/gempadirasakan
            // lewat NusantaraHttp, cache kosong di CI) — butuh anggaran
            // tunggu jauh lebih besar dari default 60 iterasi (~3 dtk).
            val quakeNodes = waitUntilNodes(activity, iterations = 300) { nodes ->
                findByTag(nodes, "earthquake_latest_card") != null
            }
            assertNotNull(findByTag(quakeNodes, "earthquake_latest_card"))
            assertNull(
                "No consent dialog must appear for a public-feed tool",
                findByText(quakeNodes, "Persetujuan Unggahan")
            )
        }
    }

    @Test
    @Config(qualifiers = "in-rID-w360dp-h640dp")
    fun bagianBaru_menampilkanToolGelombang2() {
        withMainActivity { activity ->
            listOf("CORE-22", "CORE-23", "CORE-24").forEach { id ->
                val card = scrollNewRowUntilTag(activity, "home_new_card_$id")
                assertNotNull("Expected $id in the home Baru section (G-02, gelombang 2)", card)
            }
        }
    }

    private fun openNusantaraHub(activity: MainActivity) {
        val groupCard = scrollUntilTag(activity, "group_card_NUSANTARA")
        assertNotNull("Expected group_card_NUSANTARA on Home", groupCard)
        clickNode(groupCard!!)
        val hubNodes = waitUntilNodes(activity) { nodes ->
            findByTag(nodes, "nusantara_hub_list") != null
        }
        assertNotNull(findByTag(hubNodes, "nusantara_hub_list"))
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

    private fun waitUntilNodes(
        activity: MainActivity,
        iterations: Int = 60,
        predicate: (List<SemanticsNode>) -> Boolean
    ): List<SemanticsNode> {
        // Default 60 iterasi — sama dengan preseden NusantaraAndUtilitiesUiTest.
        // Layar gempa memuat 3 feed BMKG lewat jaringan sebelum kartunya muncul,
        // jadi test NUS-01 memakai 300 iterasi (~15-20 dtk wall time).
        repeat(iterations) {
            flushMainUi(activity, frames = 2)
            val nodes = collectAllWindowSemanticsNodes(activity)
            if (predicate(nodes)) return nodes
            Thread.sleep(20)
        }
        return collectAllWindowSemanticsNodes(activity)
    }

    /**
     * Kumpulkan node semantics dari SEMUA window, bukan hanya decor view
     * activity — AlertDialog Compose hidup di window dialog terpisah, jadi
     * `activity.window.decorView` saja tidak pernah melihatnya. Pola disalin
     * dari P13UxAndAccessibilityTest (ShadowDialog + WindowInspector).
     */
    private fun collectAllWindowSemanticsNodes(
        activity: MainActivity,
        mergingEnabled: Boolean = false
    ): List<SemanticsNode> {
        val dm = activity.resources.displayMetrics
        val globalViews = runCatching {
            android.view.inspector.WindowInspector.getGlobalWindowViews()
        }.getOrNull().orEmpty()
        val shownDialogs = org.robolectric.shadows.ShadowDialog.getShownDialogs() +
            listOfNotNull(org.robolectric.shadows.ShadowDialog.getLatestDialog())
        val dialogViews = shownDialogs.mapNotNull { it.window?.decorView }
        val windowRoots = (dialogViews + globalViews + listOfNotNull(activity.window?.decorView)).distinct()
        windowRoots.forEach { decor ->
            decor.measure(
                View.MeasureSpec.makeMeasureSpec(dm.widthPixels, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(dm.heightPixels, View.MeasureSpec.EXACTLY)
            )
            decor.layout(0, 0, dm.widthPixels, dm.heightPixels)
            decor.viewTreeObserver.dispatchOnPreDraw()
        }
        return windowRoots.flatMap { view -> collectSemanticsNodes(view, mergingEnabled) }
    }

    private fun scrollUntilTag(activity: MainActivity, tag: String): SemanticsNode? {
        repeat(25) {
            flushMainUi(activity, frames = 2)
            val nodes = collectSemanticsNodes(activity.window.decorView)
            findByTag(nodes, tag)?.let { return it }
            val scrollable = nodes.lastOrNull { node ->
                node.config.getOrNull(SemanticsProperties.VerticalScrollAxisRange) != null &&
                    node.config.getOrNull(SemanticsActions.ScrollBy) != null
            } ?: nodes.lastOrNull { it.config.getOrNull(SemanticsActions.ScrollBy) != null }
                ?: return null
            scrollable.config.getOrNull(SemanticsActions.ScrollBy)?.action?.invoke(0f, 900f)
            flushMainUi(activity, frames = 2)
        }
        return findByTag(collectSemanticsNodes(activity.window.decorView), tag)
    }

    /**
     * Scroll LazyRow "Baru" (home_new_list) secara horizontal sampai kartu
     * ter-compose. scrollUntilTag hanya men-scroll vertikal, sementara kartu
     * ke-7 (CORE-22, 196dp, viewport 360dp) tidak pernah ter-compose tanpa
     * scroll horizontal. Fase 1 membawa section ke viewport vertikal dulu
     * (LazyRow hanya ter-compose bila terlihat), fase 2 men-scroll row-nya.
     */
    private fun scrollNewRowUntilTag(activity: MainActivity, tag: String): SemanticsNode? {
        scrollUntilTag(activity, "home_new_list") ?: return null
        repeat(25) {
            flushMainUi(activity, frames = 2)
            val nodes = collectSemanticsNodes(activity.window.decorView)
            findByTag(nodes, tag)?.let { return it }
            val row = findByTag(nodes, "home_new_list")
                ?: nodes.lastOrNull { node ->
                    node.config.getOrNull(SemanticsProperties.HorizontalScrollAxisRange) != null &&
                        node.config.getOrNull(SemanticsActions.ScrollBy) != null
                } ?: return null
            row.config.getOrNull(SemanticsActions.ScrollBy)?.action?.invoke(600f, 0f)
            flushMainUi(activity, frames = 2)
        }
        return findByTag(collectSemanticsNodes(activity.window.decorView), tag)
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

    private fun findByText(nodes: List<SemanticsNode>, text: String): SemanticsNode? = nodes.firstOrNull { node ->
        node.config.getOrNull(SemanticsProperties.Text)?.any { it.text.contains(text) } == true
    }

    private fun clickNode(node: SemanticsNode) {
        val action = node.config.getOrNull(SemanticsActions.OnClick)?.action
            ?: error("Semantics node ${node.config.getOrNull(SemanticsProperties.TestTag)} has no OnClick action")
        action.invoke()
    }
}
