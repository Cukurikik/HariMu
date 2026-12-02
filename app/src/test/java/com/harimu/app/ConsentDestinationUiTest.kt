package com.harimu.app

import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import com.harimu.app.core.network.ApiCache
import com.harimu.app.core.network.CacheTtlClass
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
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
            // Ketahanan: dismiss berjalan lewat recomposition
            // (pendingDedicatedTool -> null) sehingga dialog bisa belum
            // hilang pada frame pertama sesudah klik; polling terbatas
            // sampai teks host hilang (maks 60 iterasi, pola yang sama
            // dengan waitUntilNodes). Bila dialog memang tidak tertutup,
            // polling habis dan assert di bawah tetap gagal — assertion
            // TIDAK dilemahkan.
            val afterDismiss = waitUntilNodes(activity) { nodes ->
                findByText(nodes, "Host: doa-doa-api-ahmadramadhan.fly.dev") == null
            }
            assertNotNull(findByTag(afterDismiss, "nusantara_hub_list"))
            assertNull(
                "Dialog must be gone after Batal",
                findByText(afterDismiss, "Host: doa-doa-api-ahmadramadhan.fly.dev")
            )
        }
    }

    @Test
    @Config(qualifiers = "in-rID-w360dp-h640dp")
    fun dedicatedToolDenganFallback_menampilkanDestinasiFallbackDiDialog() {
        // Fase 13, U-06: dialog consent harus menyebut SEMUA destinasi yang
        // mungkin menerima data, bukan hanya host utama. NUS-07 (Cari
        // Sekolah) punya fallback devapi.id; dialog harus menampilkan
        // "Atau langsung ke: devapi.id" di samping host utama.
        withMainActivity { activity ->
            openNusantaraHub(activity)

            val schoolNode = scrollUntilTag(activity, "nusantara_tool_NUS-07")
            assertNotNull("Expected nusantara_tool_NUS-07 in hub", schoolNode)
            clickNode(schoolNode!!)
            val dialogNodes = waitUntilNodes(activity) { nodes ->
                findByText(nodes, "Host: api-sekolah-indonesia.vercel.app") != null
            }
            assertNotNull(
                "Expected consent dialog showing the primary destination for NUS-07",
                findByText(dialogNodes, "Host: api-sekolah-indonesia.vercel.app")
            )
            assertNotNull(
                "Expected fallback destination line for NUS-07 (U-06)",
                findByText(dialogNodes, "Atau langsung ke: devapi.id")
            )
        }
    }

    @Test
    @Config(qualifiers = "in-rID-w360dp-h640dp")
    fun dedicatedToolTanpaDataPengguna_membukaLayarLangsungTanpaDialog() {
        withMainActivity { activity ->
            // Fase 12, perbaikan-2: layar gempa tidak boleh bergantung pada
            // fetch BMKG ASLI di JVM test CI. Bukti: tidak ada satu pun test
            // JVM lain yang melakukan network call asli (semua memakai
            // fake/fixture — grep HarimuHttp/OkHttpClient/URL di app/src/test
            // kosong), dan test ini gagal di 2 run CI meski wait sudah
            // 300 iterasi (~15-20 dtk) — bukan masalah waktu tunggu.
            // Data disuap lewat ApiCache (kontrak offline C-05/F-6):
            // loadDetailed() membaca cache dulu dan tidak pernah menyentuh
            // jaringan bila entri masih segar (HarimuHttp.run tidak
            // melakukan pre-check konektivitas; pre-check hanya ada di
            // jalur fetch). Payload = respons asli BMKG yang ditangkap
            // 2026-11-26 (fixture yang sama dipakai NusantaraTest dan
            // lolos di CI). Alur tetap end-to-end: navigasi asli, VM asli,
            // repository asli — hanya sumber datanya cache, bukan jaringan.
            // Assertion TIDAK berubah: kartu muncul + tidak ada dialog.
            val container = (activity.application as HariMuApp).container
            runBlocking { seedGempaCache(container.apiCache) }
            openNusantaraHub(activity)

            val quakeNode = scrollUntilTag(activity, "nusantara_tool_NUS-01")
            assertNotNull("Expected nusantara_tool_NUS-01 in hub", quakeNode)
            clickNode(quakeNode!!)
            // Fase 12: "nusantara_quake_card" adalah banner LiveQuake di HUB
            // (NusantaraHubScreen) — setelah navigasi, hub tidak lagi
            // ter-composer sehingga tag itu tidak pernah muncul di sini.
            // Tag kartu utama layar gempa adalah "earthquake_latest_card"
            // (preseden: NusantaraAndUtilitiesUiTest menunggu tag yang sama).
            val quakeNodes = waitUntilNodes(activity) { nodes ->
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

    /**
     * Suap ketiga feed gempa ke ApiCache agar loadDetailed() tidak pernah
     * menyentuh jaringan. Kunci sama persis dengan yang dipakai
     * EarthquakeRepository.cachedFeed ("NUS-01", "latest"/"recent"/"felt").
     * "felt" memakai fixture recent (bentuk respons gempadirasakan.json
     * sama: daftar gempa, parser yang sama).
     */
    private suspend fun seedGempaCache(apiCache: ApiCache) {
        apiCache.putRaw(apiCache.key("NUS-01", "latest"), "NUS-01", "BMKG", latestQuakeFixture, CacheTtlClass.SHORT)
        apiCache.putRaw(apiCache.key("NUS-01", "recent"), "NUS-01", "BMKG", recentQuakesFixture, CacheTtlClass.SHORT)
        apiCache.putRaw(apiCache.key("NUS-01", "felt"), "NUS-01", "BMKG", recentQuakesFixture, CacheTtlClass.SHORT)
    }

    // Respons asli data.bmkg.go.id/DataMKG/TEWS/autogempa.json (diambil
    // 2026-11-26). Disalin dari NusantaraTest (fixture yang sama).
    private val latestQuakeFixture = """
        {"Infogempa":{"gempa":{"Tanggal":"08 Nov 2026","Jam":"01:54:12 WIB",
        "DateTime":"2026-11-07T18:54:12+00:00","Coordinates":"-4.01,122.69",
        "Magnitude":"3.3","Kedalaman":"5 km",
        "Wilayah":"Pusat gempa berada di darat 20 km timur Kendari",
        "Potensi":"Gempa ini dirasakan untuk diteruskan pada masyarakat","Dirasakan":"",
        "Shakemap":"20261108015412.mmi.jpg"}}}
    """.trimIndent()

    private val recentQuakesFixture = """
        {"Infogempa":{"gempa":[
          {"Tanggal":"08 Nov 2026","Jam":"01:54:12 WIB","Magnitude":"3.3","Kedalaman":"5 km",
           "Wilayah":"Pusat gempa berada di darat 20 km timur Kendari","Potensi":"-","Dirasakan":"II Kendari"},
          {"Tanggal":"07 Nov 2026","Jam":"22:10:30 WIB","Magnitude":"4.1","Kedalaman":"10 km",
           "Wilayah":"Pusat gempa berada di laut 45 km barat daya Bima","Potensi":"-","Dirasakan":""}
        ]}}
    """.trimIndent()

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
        // Data gempa kini disuap dari cache (seedGempaCache), jadi kartu
        // muncul tanpa menunggu jaringan.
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
     *
     * Fase 12, perbaikan-3: hanya dialog yang masih showing yang
     * dikumpulkan. Di Robolectric 4.16.1, `ShadowDialog.dismiss()` HANYA
     * menandai `hasBeenDismissed = true` — dialog TIDAK dikeluarkan dari
     * `getShownDialogs()` dan `getLatestDialog()` tidak dikosongkan
     * (keduanya baru bersih di `reset()`; terverifikasi dari bytecode
     * shadows-framework-4.16.1.jar). DecorView dialog yang sudah
     * di-dismiss itu masih mengembalikan tree semantics lamanya, sehingga
     * assertion "dialog sudah hilang" sesudah klik Batal selalu gagal
     * walau dialog sudah benar-benar tertutup. `Dialog.isShowing`
     * (mShowing, di-set false oleh dismiss() asli) adalah filter yang
     * benar. Aman untuk assertion SEBELUM klik: saat itu dialog sedang
     * showing, jadi tetap masuk koleksi.
     */
    private fun collectAllWindowSemanticsNodes(
        activity: MainActivity,
        mergingEnabled: Boolean = false
    ): List<SemanticsNode> {
        val dm = activity.resources.displayMetrics
        val globalViews = runCatching {
            android.view.inspector.WindowInspector.getGlobalWindowViews()
        }.getOrNull().orEmpty()
        val shownDialogs = org.robolectric.shadows.ShadowDialog.getShownDialogs()
            .plus(listOfNotNull(org.robolectric.shadows.ShadowDialog.getLatestDialog()))
            .filter { it.isShowing }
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
        // Node teks (leaf) di dalam tombol tidak membawa OnClick; aksinya
        // ada di node tombol induknya (mis. teks "Batal" di dalam
        // TextButton pada UploadConsentDialog — run CI GREEN 2 gagal di
        // sini). Naik lewat parent sampai ketemu ancestor dengan OnClick
        // (SemanticsNode.getParent() terverifikasi ada di Compose 1.8.1).
        var current: SemanticsNode? = node
        while (current != null) {
            val action = current.config.getOrNull(SemanticsActions.OnClick)?.action
            if (action != null) {
                action.invoke()
                return
            }
            current = current.parent
        }
        error("Semantics node ${node.config.getOrNull(SemanticsProperties.TestTag)} has no OnClick action")
    }
}
