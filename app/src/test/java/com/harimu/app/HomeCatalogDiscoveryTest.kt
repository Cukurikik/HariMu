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
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.AnnotatedString
import androidx.test.core.app.ApplicationProvider
import com.harimu.app.core.design.HariMuTheme
import com.harimu.app.core.design.ThemeMode
import com.harimu.app.core.toolapi.Tool
import com.harimu.app.core.toolapi.ToolGroup
import com.harimu.app.core.toolapi.ToolRegistry
import com.harimu.app.feature.catalog.CatalogCapabilityFilter
import com.harimu.app.feature.catalog.CatalogScreen
import com.harimu.app.feature.catalog.CatalogSortOrder
import com.harimu.app.feature.catalog.filterAndSortCatalogTools
import com.harimu.app.feature.catalog.groupCatalogTools
import com.harimu.app.feature.favorites.FavoritesScreen
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class HomeCatalogDiscoveryTest {

    @Test
    fun catalogDiscoveryHelpersCoverLargeCatalogFilteringSortingAndGrouping() {
        val all = filterAndSortCatalogTools(
            query = "",
            isEnglish = true,
            selectedGroup = null,
            capabilityFilter = CatalogCapabilityFilter.ALL,
            sortOrder = CatalogSortOrder.DEFAULT
        )
        assertEquals(206, all.size)

        val sections = groupCatalogTools(all)
        assertEquals(10, sections.size)
        assertEquals(206, sections.sumOf { it.tools.size })

        val online = filterAndSortCatalogTools(
            query = "",
            isEnglish = true,
            selectedGroup = null,
            capabilityFilter = CatalogCapabilityFilter.ONLINE
        )
        assertTrue("Expected online tools to require network", online.isNotEmpty() && online.all { it.requiresNetwork })

        val onDevice = filterAndSortCatalogTools(
            query = "",
            isEnglish = true,
            selectedGroup = null,
            capabilityFilter = CatalogCapabilityFilter.ON_DEVICE
        )
        assertTrue(
            "Expected on-device tools to require neither network nor downloadable model",
            onDevice.isNotEmpty() && onDevice.all { !it.requiresNetwork && it.requiresModel == null }
        )

        val localModel = filterAndSortCatalogTools(
            query = "",
            isEnglish = true,
            selectedGroup = null,
            capabilityFilter = CatalogCapabilityFilter.LOCAL_MODEL
        )
        val expectedLocalModelCount = ToolRegistry.allTools.count { it.requiresModel != null }
        assertEquals(expectedLocalModelCount, localModel.size)
        assertTrue("Expected local-model tools to specify requiresModel", localModel.all { it.requiresModel != null })

        val sorted = filterAndSortCatalogTools(
            query = "",
            isEnglish = true,
            selectedGroup = ToolGroup.VIDEO,
            sortOrder = CatalogSortOrder.TITLE_ASC
        )
        assertEquals(ToolRegistry.countByGroup(ToolGroup.VIDEO), sorted.size)
        val titles = sorted.map { it.title(true).lowercase() }
        assertEquals(titles.sorted(), titles)

        // Multi-token cross-field search and exact-ID priority
        val exactId = ToolRegistry.search("VID-01", isEnglish = true)
        assertEquals("VID-01", exactId.first().id)

        val multiToken = ToolRegistry.search("trim video", isEnglish = true)
        assertTrue(multiToken.any { it.id == "VID-01" })

        val emptySearch = filterAndSortCatalogTools(
            query = "zzz_nonexistent_tool_999",
            isEnglish = true,
            selectedGroup = null
        )
        assertTrue(emptySearch.isEmpty())
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun workspaceFavoritesPersistToggleOrderAndUpdateHomeCatalogFavoritesUi() {
        // Fix #4: seed SEBELUM activity dibuat. Diagnosis perbaikan #3
        // (assert kartu, run 47012700636) membuktikan data ADA di Room
        // (assert favoriteIdsFlow.first() di test ini sendiri) tapi UI
        // tidak pernah menampilkannya meski tunggu 200 iterasi (~6-8 dtk).
        // Pola lama — activity dibuat dulu, lalu seed ditulis saat kolektor
        // UI baru mulai berlangganan — bergantung penuh pada penyegaran
        // invalidasi Room pasca-seed, yang sejak Fase 2 tidak pernah tiba
        // di UI. Dengan seed sebelum activity, emisi PERTAMA
        // favoriteIdsFlow sudah berisi [IMG-06, VID-01] begitu UI mulai
        // mengoleksi, jadi kartu awal tidak lagi bergantung pada invalidasi
        // pasca-seed. Langkah toggle dari UI di bawah tetap menguji
        // invalidasi untuk perubahan berikutnya; CI yang menjadi penentu.
        val container = ApplicationProvider.getApplicationContext<HariMuApp>().container
        runBlocking {
            // Clean slate
            container.workspace.favoriteIdsFlow.first().toList().forEach { id ->
                container.workspace.toggleFavorite(id)
            }
            container.workspace.toggleFavorite("   ") // ignored safely
            assertTrue(container.workspace.favoriteIdsFlow.first().isEmpty())

            container.workspace.toggleFavorite("VID-01")
            Thread.sleep(5)
            container.workspace.toggleFavorite("IMG-06")
            val ids = container.workspace.favoriteIdsFlow.first()
            assertEquals(listOf("IMG-06", "VID-01"), ids.toList())
        }

        withMainActivity { activity ->
            // Jeda menetap: beri waktu kolektor UI yang baru dibuat
            // menyelesaikan emisi pertamanya (yang kini sudah berisi data
            // seed di atas) sebelum wait di bawah. Anggaran tunggu TIDAK
            // dinaikkan: tetap 200 iterasi seperti perbaikan #3.
            Thread.sleep(500)

            // Launch root activity and verify Home displays Favorites section in order.
            // KOREKSI diagnosis Fase 2 ("di bawah lipatan, harus digulir"): seksi
            // favorit TIDAK perlu digulir — item LazyColumn-nya ter-composed pada
            // posisi awal (langkah awal test homeEmptySearchClears... menemukan
            // home_favorites_empty TANPA menggulir, dan kartu favorit hidup di
            // item yang sama dengan baris kosong itu, jadi ikut ter-composed
            // begitu datanya tiba). Yang ditunggu di sini hanyalah tibanya data
            // favorit di UI (aliran Room favoriteIdsFlow → MainActivity →
            // HomeScreen).
            // Fix #6: tunggu kartu SAMBIL menggulir, bukan hanya menunggu.
            // Item seksi favorit berada di ujung lipatan viewport test
            // (w360dp-h640dp): di atasnya ada header + bilah pencarian +
            // strip status + grid KPI, total ~470 dp, sementara viewport
            // LazyColumn tinggal ~472-496 dp setelah top bar (64 dp) dan
            // bilah navigasi bawah (80 dp) — jadi item bisa mulai di bawah
            // lipatan dan LazyColumn tidak akan pernah me-compose kartu
            // tanpa digulir. Di Fase 1 seksi ini berada jauh lebih tinggi
            // (tanpa strip/KPI), sehingga wait tanpa gulir cukup; sejak
            // Fase 2 tidak lagi. scrollUntilNodes memeriksa predikat dulu
            // tiap iterasi dan baru menggulir bila belum terpenuhi, jadi
            // bila kartu sudah terlihat perilakunya sama seperti
            // waitUntilNodes. Anggaran TIDAK dinaikkan: tetap 200 iterasi.
            // Fix #7: langkah 200 px, bukan 900 px — langkah 900 px
            // melompati seksi ini (900 px = 900 dp pada densitas 1.0,
            // viewport ~496 dp; viewport yang diperiksa [0, ~500],
            // [900, ~1400], ... tidak pernah memuat seksi di ~470-700 dp).
            // Helper juga membatasi langkah ke ±200 px (lihat KDoc-nya).
            val homeNodes = scrollUntilNodes(activity, 200f, maxIterations = 200) { nodes ->
                findByTag(nodes, "home_fav_card_IMG-06") != null &&
                    findByTag(nodes, "home_fav_card_VID-01") != null
            }
            // Assert kartu dulu, baru tombol: bila wait di atas timeout, yang
            // gagal adalah assert kartu — membuktikan data tidak tiba di UI.
            // Bila kartu ada tapi tombol tidak ada, barulah assert tombol yang
            // gagal — membuktikan tombolnya yang hilang. Sebelum perbaikan ini
            // keduanya tidak bisa dibedakan dari log CI.
            // Fix #5, diskriminator: bila seksi masih menampilkan
            // home_favorites_loading, emisi pertama favoriteIdsFlow memang
            // tidak pernah tiba di UI (favoritesLoaded tetap false). Bila
            // loading SUDAH hilang tapi kartu tetap tidak ada, emisinya
            // tiba dan masalahnya ada di rendering kartu — dua lapisan
            // yang sebelumnya tidak bisa dibedakan dari log CI.
            assertNull(
                "Seksi favorit masih loading: emisi pertama favoriteIdsFlow tidak pernah tiba di UI",
                findByTag(homeNodes, "home_favorites_loading")
            )
            // Fix #6, klasifikasi kegagalan: pesan assert ini mencatat
            // keadaan snapshot saat gagal (seksi/loading/kosong/see-all),
            // supaya log CI membedakan tiga lapisan: seksi TIDAK ADA =
            // item tidak ter-composed (di bawah lipatan); seksi ADA +
            // kosong ADA = set favorit di UI kosong (data/kolektor);
            // seksi ADA + kosong TIDAK ADA + kartu TIDAK ADA = kartu
            // tidak ter-render padahal datanya ada.
            // Fix #7, probe posisi viewport: flag strip/kpi/aktivitas/grup
            // menunjukkan item mana saja yang ter-composed di snapshot
            // akhir — bila grup=true tapi seksi=false, viewport sudah
            // mencapai bawah (gulir bekerja) dan seksi terlewati; bila
            // hanya strip/kpi yang true, gulir tidak menggerakkan daftar.
            assertNotNull(
                "Kartu favorit IMG-06 tidak pernah tampil di Home. " +
                    "Snapshot: seksi=${findByTag(homeNodes, "home_favorites_section") != null}, " +
                    "loading=${findByTag(homeNodes, "home_favorites_loading") != null}, " +
                    "kosong=${findByTag(homeNodes, "home_favorites_empty") != null}, " +
                    "seeAll=${findByTag(homeNodes, "home_favorites_see_all") != null}, " +
                    "strip=${findByTag(homeNodes, "home_status_strip") != null}, " +
                    "kpi=${findByTag(homeNodes, "home_kpi_grid") != null}, " +
                    "aktivitas=${findByTag(homeNodes, "home_activity_section") != null}, " +
                    "grup=${findByTag(homeNodes, "home_groups_see_all_button") != null}",
                findByTag(homeNodes, "home_fav_card_IMG-06")
            )
            assertNotNull(
                "Kartu favorit VID-01 tidak pernah tampil di Home (data Room tidak tiba di UI)",
                findByTag(homeNodes, "home_fav_card_VID-01")
            )
            assertNotNull(findByTag(homeNodes, "home_favorites_see_all"))

            // Unfavorite IMG-06 directly from Home quick card
            clickNode(findByTag(homeNodes, "home_fav_toggle_IMG-06")!!)
            val afterHomeUnfav = waitUntilNodes(activity, maxIterations = 100) { nodes ->
                findByTag(nodes, "home_fav_card_IMG-06") == null &&
                    findByTag(nodes, "home_fav_card_VID-01") != null
            }
            assertNull(findByTag(afterHomeUnfav, "home_fav_card_IMG-06"))

            // Navigate to Favorites tab and verify VID-01 selected state, then unfavorite to reach empty CTA
            clickNode(findByTag(afterHomeUnfav, "nav_favorites")!!)
            val favNodes = waitUntilNodes(activity, maxIterations = 100) { nodes ->
                findByTag(nodes, "tool_card_VID-01") != null
            }
            val favBtn = findByTag(favNodes, "fav_button_VID-01")!!
            assertEquals(true, favBtn.config.getOrNull(SemanticsProperties.Selected))

            clickNode(favBtn)
            val emptyFavNodes = waitUntilNodes(activity) { nodes ->
                findByTag(nodes, "favorites_browse_catalog_button") != null
            }
            assertNotNull(findByTag(emptyFavNodes, "favorites_browse_catalog_button"))

            // Empty Favorites CTA navigates to Catalog
            clickNode(findByTag(emptyFavNodes, "favorites_browse_catalog_button")!!)
            val catalogNodes = waitUntilNodes(activity) { nodes ->
                findByTag(nodes, "catalog_search_input") != null
            }
            assertNotNull(findByTag(catalogNodes, "catalog_search_input"))

            // Favorite PDF-01 inside Catalog via search and verify selected state flips to true
            setSearchText(catalogNodes, "catalog_search_input", "PDF-01")
            val pdfSearchNodes = waitUntilNodes(activity) { nodes ->
                findByTag(nodes, "fav_button_PDF-01") != null
            }
            val pdfFavBtn = findByTag(pdfSearchNodes, "fav_button_PDF-01")!!
            assertEquals(false, pdfFavBtn.config.getOrNull(SemanticsProperties.Selected))
            clickNode(pdfFavBtn)

            val pdfFavoritedNodes = waitUntilNodes(activity) { nodes ->
                findByTag(nodes, "fav_button_PDF-01")?.config?.getOrNull(SemanticsProperties.Selected) == true
            }
            assertEquals(
                true,
                findByTag(pdfFavoritedNodes, "fav_button_PDF-01")?.config?.getOrNull(SemanticsProperties.Selected)
            )
        }
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun catalogSearchFilterSortAndEmptyResetWorkAcrossLargeCatalog() {
        withMainActivity { activity ->
            var openedTool: Tool? = null
            setTestContent(activity, isEnglish = true) {
                CatalogScreen(
                    initialGroup = null,
                    isEnglish = true,
                    favoriteIds = setOf("VID-01"),
                    onOpenTool = { openedTool = it },
                    onToggleFavorite = {}
                )
            }

            // Grouped view on large 206-tool catalog shows first section and summary
            val initialNodes = collectSemanticsNodes(activity.window.decorView)
            assertNotNull(findByTag(initialNodes, "catalog_section_CORE"))
            assertTrue(
                collectAllText(initialNodes).any { it.contains("206") }
            )

            // Filter by Online capability
            clickNode(findByTag(initialNodes, "catalog_cap_ONLINE")!!)
            val onlineNodes = waitUntilNodes(activity) { nodes ->
                findByTag(nodes, "catalog_clear_filters_inline") != null &&
                    findByTag(nodes, "catalog_section_CORE") != null
            }
            assertNotNull(findByTag(onlineNodes, "catalog_clear_filters_inline"))

            // Toggle A-Z sort
            clickNode(findByTag(onlineNodes, "catalog_sort_toggle")!!)
            flushMainUi(activity)

            // Search for non-existent tool -> EmptyState with Reset Filters button
            val afterSortNodes = collectSemanticsNodes(activity.window.decorView)
            setSearchText(afterSortNodes, "catalog_search_input", "zzz_unknown_query")
            val emptyNodes = waitUntilNodes(activity) { nodes ->
                findByTag(nodes, "catalog_reset_filters_button") != null
            }
            assertNotNull(findByTag(emptyNodes, "catalog_reset_filters_button"))

            // Clicking Reset Filters restores full catalog
            clickNode(findByTag(emptyNodes, "catalog_reset_filters_button")!!)
            val resetNodes = waitUntilNodes(activity) { nodes ->
                findByTag(nodes, "catalog_section_CORE") != null &&
                    findByTag(nodes, "catalog_clear_filters_inline") == null
            }
            assertNotNull(findByTag(resetNodes, "catalog_section_CORE"))

            // Search by ID and open tool
            setSearchText(resetNodes, "catalog_search_input", "IMG-06")
            val imgNodes = waitUntilNodes(activity) { nodes ->
                findByTag(nodes, "tool_card_IMG-06") != null
            }
            clickNode(findByTag(imgNodes, "tool_card_IMG-06")!!)
            flushMainUi(activity)
            assertEquals("IMG-06", openedTool?.id)
        }
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun catalogSectionHeaderClickSelectsGroup() {
        // Arah desain ke-9 (11-CATALOG §3.2 + §6): seluruh baris header seksi bisa
        // diklik (bukan hanya teks "Aksi") dan lencana jumlah memakai tool_count_label.
        withMainActivity { activity ->
            setTestContent(activity, isEnglish = true) {
                CatalogScreen(
                    initialGroup = null,
                    isEnglish = true,
                    favoriteIds = emptySet(),
                    onOpenTool = {},
                    onToggleFavorite = {}
                )
            }

            val initialNodes = collectSemanticsNodes(activity.window.decorView)
            assertNotNull(findByTag(initialNodes, "catalog_section_CORE"))
            // Lencana jumlah CORE memakai tool_count_label: "32 tools" (EN).
            assertTrue(
                collectAllText(initialNodes).any { it.contains("32 tools") }
            )

            // Ketuk baris header seksi (di mana saja) memilih grup CORE.
            clickNode(findByTag(initialNodes, "catalog_section_CORE")!!)
            val groupNodes = waitUntilNodes(activity) { nodes ->
                findByTag(nodes, "catalog_section_CORE") == null &&
                    findByTag(nodes, "catalog_clear_filters_inline") != null
            }
            assertNull(findByTag(groupNodes, "catalog_section_CORE"))
            assertNotNull(findByTag(groupNodes, "catalog_clear_filters_inline"))
        }
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun homeEmptySearchClearsAndDiscoveryNavigationWorks() {
        withMainActivity { activity ->
            val container = (activity.application as HariMuApp).container
            runBlocking {
                container.workspace.favoriteIdsFlow.first().toList().forEach { id ->
                    container.workspace.toggleFavorite(id)
                }
            }
            val initialNodes = waitUntilNodes(activity) { nodes ->
                findByTag(nodes, "home_search_input") != null &&
                    findByTag(nodes, "home_favorites_empty") != null
            }
            assertNotNull(findByTag(initialNodes, "home_open_catalog_button"))

            // Search empty state on Home offers Clear Search CTA
            setSearchText(initialNodes, "home_search_input", "missing_tool_xyz")
            val emptySearchNodes = waitUntilNodes(activity) { nodes ->
                findByTag(nodes, "home_clear_search_button") != null
            }
            clickNode(findByTag(emptySearchNodes, "home_clear_search_button")!!)
            // Tunggu dulu sampai rekomposisi ke dashboard selesai (cabang
            // pencarian hilang, seksi favorit kembali) SEBELUM menggulir:
            // kalau langsung menggulir, pohon masih bisa berada di cabang
            // pencarian yang pendek (tidak bisa digulir) dan helper lama akan
            // menyerah di iterasi pertama tanpa pernah mencoba lagi.
            //
            // KOREKSI Fix #3: wait ini sebelumnya DIBUANG hasilnya — bila
            // dashboard belum kembali saat wait habis, test tetap lanjut
            // menggulir daftar cabang pencarian yang pendek (ScrollBy di
            // daftar pendek = no-op) lalu gagal di assert seksi aktivitas
            // dengan pesan yang menyesatkan. Kini hasilnya di-assert: bila
            // dashboard tidak kembali, test gagal DI SINI dengan pesan yang
            // menunjuk akar masalahnya (klik clear tidak terpropagasi),
            // bukan di assert gulir. Anggaran juga dinaikkan ke 100 iterasi
            // karena rekomposisi pasca-klik butuh waktu nyata di Robolectric.
            // Ini bukan pelemahan: tidak ada assertion yang dihapus, justru
            // ditambah satu assertion fail-fast.
            // Fix #6: pisahkan dua kondisi yang sebelumnya digabung dalam
            // satu wait tanpa gulir. (a) Kembalinya dashboard = tombol clear
            // hilang — tombol itu ada di cabang pencarian di ATAS daftar,
            // jadi ter-composed tanpa gulir dan hilangnya membuktikan
            // cabang pencarian sudah pergi. (b) Seksi favorit kosong baru
            // bisa muncul setelah digulir: item seksi favorit berada di
            // ujung lipatan viewport (~470 dp dari atas, viewport
            // ~472-496 dp) dan LazyColumn hanya me-compose item yang
            // terlihat — wait tanpa gulir tidak akan pernah menemukannya
            // bila item mulai di bawah lipatan. Anggaran TIDAK dinaikkan:
            // tetap 100 iterasi untuk tiap tahap.
            val dashboardNodes = waitUntilNodes(activity, maxIterations = 100) { nodes ->
                findByTag(nodes, "home_clear_search_button") == null
            }
            assertNull(
                "Tombol clear-search masih ada: dashboard tidak kembali setelah klik clear",
                findByTag(dashboardNodes, "home_clear_search_button")
            )
            // Fix #7: langkah 200 px (lihat catatan di test 1) — 900 px
            // melompati seksi favorit di tengah daftar.
            val scrolledDashboardNodes = scrollUntilNodes(activity, 200f, maxIterations = 100) { nodes ->
                findByTag(nodes, "home_favorites_empty") != null
            }
            // Fix #5, diskriminator (sama seperti test 1): bila seksi masih
            // loading, emisinya tidak pernah tiba; bila loading sudah hilang
            // tapi seksi kosong tidak muncul, masalahnya di rendering.
            assertNull(
                "Seksi favorit masih loading setelah klik clear: emisi favoriteIdsFlow tidak pernah tiba di UI",
                findByTag(scrolledDashboardNodes, "home_favorites_loading")
            )
            // Fix #6, klasifikasi kegagalan: pesan ini mencatat keadaan
            // snapshot saat gagal (seksi/loading/kartu), supaya log CI
            // membedakan "seksi tidak ter-composed" dari "set favorit di UI
            // masih berisi data" (kartu masih tampil = toggle-off di setup
            // tidak sampai ke kolektor UI).
            // Fix #7, probe posisi viewport (sama seperti test 1): flag
            // strip/kpi/aktivitas/grup menunjukkan sejauh mana viewport
            // sudah digulir di snapshot akhir.
            assertNotNull(
                "Seksi favorit kosong tidak kembali setelah klik clear: dashboard tidak kembali. " +
                    "Snapshot: seksi=${findByTag(scrolledDashboardNodes, "home_favorites_section") != null}, " +
                    "loading=${findByTag(scrolledDashboardNodes, "home_favorites_loading") != null}, " +
                    "kartuIMG06=${findByTag(scrolledDashboardNodes, "home_fav_card_IMG-06") != null}, " +
                    "kartuVID01=${findByTag(scrolledDashboardNodes, "home_fav_card_VID-01") != null}, " +
                    "strip=${findByTag(scrolledDashboardNodes, "home_status_strip") != null}, " +
                    "kpi=${findByTag(scrolledDashboardNodes, "home_kpi_grid") != null}, " +
                    "aktivitas=${findByTag(scrolledDashboardNodes, "home_activity_section") != null}, " +
                    "grup=${findByTag(scrolledDashboardNodes, "home_groups_see_all_button") != null}",
                findByTag(scrolledDashboardNodes, "home_favorites_empty")
            )
            // Seksi Aktivitas Terbaru berada di bawah lipatan — gulir sampai
            // ter-composed (lihat scrollUntilNodes). Anggaran dinaikkan ke 50
            // iterasi supaya gulir sempat mencoba setelah dashboard kembali.
            // Fix #7: langkah 200 px, bukan 900 px (lihat catatan di test 1).
            val restoredHomeNodes = scrollUntilNodes(activity, 200f, maxIterations = 50) { nodes ->
                findByTag(nodes, "home_activity_section") != null
            }
            assertNotNull(findByTag(restoredHomeNodes, "home_activity_section"))

            // Kembali ke atas: tombol buka katalog ada di header, yang sudah
            // keluar dari viewport (dan ter-dispose LazyColumn) setelah
            // menggulir ke bawah ke seksi aktivitas.
            // Fix #7: langkah -200 px, bukan -900 px.
            val topNodes = scrollUntilNodes(activity, -200f, maxIterations = 50) { nodes ->
                findByTag(nodes, "home_open_catalog_button") != null
            }
            assertNotNull(findByTag(topNodes, "home_open_catalog_button"))

            // Open Catalog via Home discovery header CTA
            clickNode(findByTag(topNodes, "home_open_catalog_button")!!)
            val catalogNodes = waitUntilNodes(activity) { nodes ->
                findByTag(nodes, "catalog_search_input") != null
            }
            assertNotNull(findByTag(catalogNodes, "catalog_search_input"))
        }
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun activityRecreationRetainsCatalogSearchAndFilters() {
        val controller: ActivityController<MainActivity> = Robolectric.buildActivity(MainActivity::class.java).setup()
        try {
            val activity = controller.get()
            flushMainUi(activity)

            // Navigate to Catalog tab, filter to VIDEO, and enter search query
            val homeNodes = collectSemanticsNodes(activity.window.decorView)
            clickNode(findByTag(homeNodes, "nav_catalog")!!)
            val catalogNodes = waitUntilNodes(activity) { nodes ->
                findByTag(nodes, "filter_VIDEO") != null
            }
            clickNode(findByTag(catalogNodes, "filter_VIDEO")!!)
            flushMainUi(activity, frames = 6)

            val videoNodes = collectSemanticsNodes(activity.window.decorView)
            setSearchText(videoNodes, "catalog_search_input", "Trim")
            val trimNodes = waitUntilNodes(activity) { nodes ->
                findByTag(nodes, "tool_card_VID-01") != null
            }
            assertNotNull(findByTag(trimNodes, "tool_card_VID-01"))

            // Recreate activity (simulating config change / state restoration)
            controller.recreate()
            val recreated = controller.get()
            flushMainUi(recreated, frames = 8)

            val restoredNodes = waitUntilNodes(recreated) { nodes ->
                findByTag(nodes, "catalog_search_input") != null &&
                    findByTag(nodes, "tool_card_VID-01") != null
            }
            assertNotNull(
                "Expected Catalog search & filter state retained across recreation",
                findByTag(restoredNodes, "tool_card_VID-01")
            )
            val searchText = findByTag(restoredNodes, "catalog_search_input")
                ?.config?.getOrNull(SemanticsProperties.EditableText)?.text
            assertEquals("Trim", searchText)
        } finally {
            runCatching { controller.pause().stop().destroy() }
            flushMainUi()
        }
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun favoritesScreenShowsOrderedToolsAndFiltersWhenPopulated() {
        withMainActivity { activity ->
            setTestContent(activity, isEnglish = true) {
                FavoritesScreen(
                    isEnglish = true,
                    favoriteIds = linkedSetOf("PDF-01", "VID-01"),
                    onOpenTool = {},
                    onToggleFavorite = {},
                    isLoading = false,
                    onBrowseCatalog = {}
                )
            }
            val nodes = collectSemanticsNodes(activity.window.decorView)
            val pdfCard = findByTag(nodes, "tool_card_PDF-01")
            val vidCard = findByTag(nodes, "tool_card_VID-01")
            assertNotNull(pdfCard)
            assertNotNull(vidCard)
            assertTrue(
                "Expected Room order (PDF-01 before VID-01) preserved",
                pdfCard!!.boundsInRoot.top < vidCard!!.boundsInRoot.top
            )

            // Filter by VIDEO group inside Favorites
            clickNode(findByTag(nodes, "favorites_filter_VIDEO")!!)
            val filteredNodes = waitUntilNodes(activity) { current ->
                findByTag(current, "tool_card_PDF-01") == null &&
                    findByTag(current, "tool_card_VID-01") != null
            }
            assertNull(findByTag(filteredNodes, "tool_card_PDF-01"))
            assertNotNull(findByTag(filteredNodes, "tool_card_VID-01"))
        }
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
        content: @Composable () -> Unit
    ) {
        activity.setContent {
            val baseContext = LocalContext.current
            val baseConfig = LocalConfiguration.current
            val targetLocale = if (isEnglish) Locale.ENGLISH else Locale.forLanguageTag("id")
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

    /**
     * Menunggu sampai [predicate] terpenuhi pada snapshot pohon semantik,
     * atau sampai [maxIterations] habis. Tiap iterasi memompa Main looper
     * (rekomposisi + frame) lalu tidur 20 mdtk agar thread latar (mis.
     * InvalidationTracker Room) sempat bekerja.
     *
     * PERHATIAN: bila predikat tidak pernah terpenuhi, yang dikembalikan
     * adalah snapshot fallback TERAKHIR — pemanggil WAJIB meng-assert
     * kondisi yang ditunggu (bukan hanya kondisi turunannya), supaya
     * kegagalan menunjuk akar masalahnya dan bukan gejala turunan.
     */
    private fun waitUntilNodes(
        activity: MainActivity,
        maxIterations: Int = 50,
        predicate: (List<SemanticsNode>) -> Boolean
    ): List<SemanticsNode> {
        repeat(maxIterations) {
            flushMainUi(activity, frames = 2)
            val nodes = collectSemanticsNodes(activity.window.decorView)
            if (predicate(nodes)) return nodes
            Thread.sleep(20)
        }
        return collectSemanticsNodes(activity.window.decorView)
    }

    /**
     * Seperti [waitUntilNodes], tapi menggulir daftar ke bawah selangkah demi
     * selangkah sampai predikat terpenuhi. Fase 2 membuat dashboard Home jauh
     * lebih tinggi (strip status + grid KPI di atas seksi favorit/aktivitas),
     * sehingga node di bawah lipatan belum ter-composed dan tidak akan pernah
     * muncul tanpa digulir — LazyColumn hanya me-compose item yang terlihat.
     *
     * Dua cacat versi pertama (diperbaiki di sini): (1) bila belum ada node
     * yang bisa digulir, helper langsung kembali — padahal pohon bisa masih
     * berada di cabang pencarian (pendek, tidak bisa digulir) sementara
     * rekomposisi ke dashboard belum selesai; kini helper terus polling
     * sampai pohon menjadi bisa digulir. (2) Tidak ada anggaran waktu nyata
     * antar iterasi, sehingga aliran data async (mis. Room) belum sempat
     * tiba; kini tiap iterasi tidur 20 mdtk seperti [waitUntilNodes].
     *
     * Fix #7: langkah gulir per iterasi DIBATASI ke 200 px (lihat `step` di
     * bawah). Langkah 900 px (dipakai perbaikan #6) MELOMPATI item di tengah daftar:
     * pada Robolectric (qualifiers w360dp-h640dp, densitas default 1.0)
     * 900 px = 900 dp, sementara viewport LazyColumn hanya ~496-560 dp —
     * jadi viewport yang diperiksa adalah [0, ~500], [900, ~1400], ... dan
     * item di kisaran ~470-700 dp (seksi favorit) tidak pernah masuk ke
     * snapshot mana pun, meski gulirnya sendiri bekerja (bukti: test
     * navigasi mencapai group_card_IMAGE — di BAWAH seksi ini — dengan
     * mekanisme yang sama). Dengan langkah 200 px (< viewport), setiap item
     * pasti terlihat di minimal satu snapshot yang diperiksa.
     */
    private fun scrollUntilNodes(
        activity: MainActivity,
        deltaY: Float,
        maxIterations: Int = 25,
        predicate: (List<SemanticsNode>) -> Boolean
    ): List<SemanticsNode> {
        // Fix #7: batasi langkah per iterasi — lihat KDoc di atas. Tanda
        // deltaY dipertahankan (negatif = gulir ke atas).
        val step = deltaY.coerceIn(-200f, 200f)
        repeat(maxIterations) {
            flushMainUi(activity, frames = 2)
            val nodes = collectSemanticsNodes(activity.window.decorView)
            if (predicate(nodes)) return nodes
            val scrollable = nodes.lastOrNull { node ->
                node.config.getOrNull(SemanticsProperties.VerticalScrollAxisRange) != null &&
                    node.config.getOrNull(SemanticsActions.ScrollBy) != null
            } ?: nodes.lastOrNull { it.config.getOrNull(SemanticsActions.ScrollBy) != null }
            if (scrollable != null) {
                scrollable.config.getOrNull(SemanticsActions.ScrollBy)?.action?.invoke(0f, step)
                flushMainUi(activity, frames = 2)
            }
            Thread.sleep(20)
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

    private fun collectAllText(nodes: List<SemanticsNode>): List<String> = nodes.flatMap { node ->
        node.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }
    }

    private fun findByTag(nodes: List<SemanticsNode>, tag: String): SemanticsNode? = nodes.firstOrNull { node ->
        node.config.getOrNull(SemanticsProperties.TestTag) == tag
    }

    private fun clickNode(node: SemanticsNode) {
        val action = node.config.getOrNull(SemanticsActions.OnClick)?.action
            ?: error("Semantics node ${node.config.getOrNull(SemanticsProperties.TestTag)} has no OnClick action")
        action.invoke()
    }

    private fun setSearchText(nodes: List<SemanticsNode>, tag: String, text: String) {
        val node = findByTag(nodes, tag)
            ?: error("Search input node $tag not found")
        val setText = node.config.getOrNull(SemanticsActions.SetText)?.action
            ?: error("Search input node $tag has no SetText action")
        setText.invoke(AnnotatedString(text))
    }
}
