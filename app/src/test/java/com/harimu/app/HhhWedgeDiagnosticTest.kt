package com.harimu.app

import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import android.view.View
import android.view.ViewGroup
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import com.harimu.app.core.design.HariMuTheme
import com.harimu.app.core.design.ThemeMode
import com.harimu.app.feature.studios.PdfStudioTab
import com.harimu.app.feature.studios.PdfVaultScreen
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import java.util.Locale
import java.util.concurrent.TimeUnit

// DIAGNOSTIC TEMPORARY — iter 16, hapus setelah diagnosis.
// Tes ini SENGAJA gagal: pesannya membawa trace per-ronde agar terlihat di log CI
// (stdout tes yang lulus tidak tampil di log). Tiga fase pada activity yang sama:
// (1) kontrol trivial A, (2) layar NYATA PdfVaultScreen dengan pemanggilan
// setTestContent yang SAMA PERSIS seperti tes pdfVaultScreenFilters yang gagal,
// (3) kontrol trivial B. Membedakan: komposisi layar nyata yang gagal sendiri,
// layar nyata yang MENGUNCI Recomposer untuk semua sesudahnya, atau wedge yang
// terjadi belakangan di suite. Kelas Hhh berjalan setelah HariMuUiAndNavigationTest
// dan sebelum HomeCatalogDiscoveryTest; probe bisection iter 16, tes sama persis seperti Aaa/Zzz.
// Helper di bawah disalin verbatim dari PdfVaultAndStudioTest.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class HhhWedgeDiagnosticTest {

    @Test
    @Config(qualifiers = "w840dp-h900dp")
    fun wedgeDiagnosticSetContentReplacementLands() {
        withMainActivity { activity ->
            val trace = StringBuilder()
            setTestContent(activity, isEnglish = true) {
                Box(Modifier.testTag("diag_content_a")) { Text("A") }
            }
            val phaseA = recordRounds(activity, "diag_content_a", null, trace, "A")
            val container = (activity.application as HariMuApp).container
            var openedTab: PdfStudioTab? = null
            var openedToolId: String? = "INIT"

            setTestContent(activity, isEnglish = true) {
                PdfVaultScreen(
                    container = container,
                    isEnglish = true,
                    onOpenTool = {},
                    onOpenPdfStudio = { tab, id ->
                        openedTab = tab
                        openedToolId = id
                    },
                    onBack = {}
                )
            }
            val phasePdf = recordRounds(activity, "pdf_vault_screen", "diag_content_a", trace, "PDF")
            trace.append("PDF openedTab=").append(openedTab)
                .append(" openedToolId=").append(openedToolId).append('\n')
            setTestContent(activity, isEnglish = true) {
                Box(Modifier.testTag("diag_content_b")) { Text("B") }
            }
            val phaseB = recordRounds(activity, "diag_content_b", "pdf_vault_screen", trace, "B")
            val summary = "WEDGE-DIAGNOSTIC: A landed=${phaseA.landed} firstRound=${phaseA.firstRound} " +
                "nodes=${phaseA.minNodes}..${phaseA.maxNodes} | " +
                "PDF landed=${phasePdf.landed} firstRound=${phasePdf.firstRound} " +
                "nodes=${phasePdf.minNodes}..${phasePdf.maxNodes} " +
                "tagAStillPresentInPdf=${phasePdf.sawOtherTag} | " +
                "B landed=${phaseB.landed} firstRound=${phaseB.firstRound} " +
                "nodes=${phaseB.minNodes}..${phaseB.maxNodes} " +
                "tagPdfStillPresentInB=${phaseB.sawOtherTag}"
            fail("$summary\n$trace")
        }
    }

    private data class PhaseResult(
        val landed: Boolean,
        val firstRound: Int,
        val minNodes: Int,
        val maxNodes: Int,
        val sawOtherTag: Boolean
    )

    private fun recordRounds(
        activity: MainActivity,
        tag: String,
        otherTag: String?,
        trace: StringBuilder,
        label: String
    ): PhaseResult {
        var firstRound = -1
        var minNodes = Int.MAX_VALUE
        var maxNodes = 0
        var sawOtherTag = false
        val nodeSeries = StringBuilder()
        val tagSeries = StringBuilder()
        var firstTags: List<String> = emptyList()
        var lastTags: List<String> = emptyList()
        var firstDecor = ""
        var lastDecor = ""
        val tStart = System.currentTimeMillis()
        repeat(50) { round ->
            flushMainUi(activity, frames = 2)
            val nodes = collectSemanticsNodes(activity.window.decorView)
            val tags = nodes.mapNotNull { it.config.getOrNull(SemanticsProperties.TestTag) }
            if (tags.contains(tag) && firstRound < 0) firstRound = round
            if (otherTag != null && tags.contains(otherTag)) sawOtherTag = true
            if (nodes.size < minNodes) minNodes = nodes.size
            if (nodes.size > maxNodes) maxNodes = nodes.size
            if (round == 0) {
                firstTags = tags.take(12)
                firstDecor = decorDescription(activity.window.decorView)
            }
            lastTags = tags.take(12)
            lastDecor = decorDescription(activity.window.decorView)
            if (round > 0) {
                nodeSeries.append(',')
                tagSeries.append(',')
            }
            nodeSeries.append(nodes.size)
            tagSeries.append(if (tags.contains(tag)) '1' else '0')
            Thread.sleep(20)
        }
        val tEnd = System.currentTimeMillis()
        trace.append(label).append(" nodes/round: ").append(nodeSeries)
            .append(" tMs=").append(tStart).append("..").append(tEnd).append('\n')
        trace.append(label).append(" hasTag/round: ").append(tagSeries).append('\n')
        trace.append(label).append(" firstTags=").append(firstTags)
            .append(" lastTags=").append(lastTags).append('\n')
        trace.append(label).append(" decor first=").append(firstDecor)
            .append(" last=").append(lastDecor).append('\n')
        return PhaseResult(
            landed = firstRound >= 0,
            firstRound = firstRound,
            minNodes = if (minNodes == Int.MAX_VALUE) 0 else minNodes,
            maxNodes = maxNodes,
            sawOtherTag = sawOtherTag
        )
    }

    private fun decorDescription(decor: View): String {
        if (decor !is ViewGroup) return "notViewGroup"
        val classes = StringBuilder()
        for (i in 0 until decor.childCount) {
            if (i > 0) classes.append(",")
            classes.append(decor.getChildAt(i).javaClass.simpleName)
        }
        return "children=${decor.childCount}[$classes]"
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
                    isSystemDark = false,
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
        fun layoutDecor(decor: View, widthPx: Int, heightPx: Int) {
            forceLayoutTree(decor)
            decor.measure(
                View.MeasureSpec.makeMeasureSpec(widthPx, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(heightPx, View.MeasureSpec.EXACTLY)
            )
            decor.layout(0, 0, widthPx, heightPx)
            decor.viewTreeObserver.dispatchOnPreDraw()
        }
        repeat(frames) {
            ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
            ShadowLooper.idleMainLooper(16, TimeUnit.MILLISECONDS)
            ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
            activity?.let { act ->
                val dm = act.resources.displayMetrics
                act.window?.decorView?.let { decor ->
                    layoutDecor(decor, dm.widthPixels, dm.heightPixels)
                }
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
}
