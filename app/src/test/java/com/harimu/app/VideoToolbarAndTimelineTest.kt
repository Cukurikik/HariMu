package com.harimu.app

import android.app.Application
import com.harimu.app.core.data.EditorClipSpec
import com.harimu.app.core.design.video.InspectorSection
import com.harimu.app.core.design.video.VideoToolbarActionId
import com.harimu.app.core.design.video.VideoToolbarTarget
import com.harimu.app.core.design.video.buildVideoToolbarItems
import com.harimu.app.core.media.VideoEditorMath
import com.harimu.app.core.toolapi.ToolRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Test murni Fase 4 (CapCut Mobile Studio) — tanpa Compose: pemetaan
 * toolbar → aksi nyata, geometri playhead timeline, dan pemetaan posisi
 * timeline ↔ posisi sumber klip (termasuk kecepatan).
 *
 * TIDAK ada Compose UI test di repo ini (nol `createComposeRule` —
 * pola repo: Robolectric + test murni / ActivityController). Kontrak
 * toolbar dibuktikan di sini pada data pemetaannya; composable hanya
 * me-render data itu dan meneruskan target yang dipilih.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class VideoToolbarAndTimelineTest {

    private fun clip(
        id: String,
        durationMs: Long,
        trimStartMs: Long = 0L,
        trimEndMs: Long = durationMs,
        speed: Float = 1.0f
    ) = EditorClipSpec(
        id = id,
        uriString = "file:///$id.mp4",
        displayName = "$id.mp4",
        durationMs = durationMs,
        trimStartMs = trimStartMs,
        trimEndMs = trimEndMs,
        speed = speed,
        rotationDeg = 0,
        muteAudio = false
    )

    // ---- Toolbar: 6 tombol, semuanya ke aksi nyata -----------------------

    @Test
    fun toolbarItemsMapToRealActions() {
        val items = buildVideoToolbarItems(clip("c1", 30_000L, 5_000L, 25_000L))

        assertEquals(
            listOf(
                VideoToolbarActionId.Trim,
                VideoToolbarActionId.Text,
                VideoToolbarActionId.Sticker,
                VideoToolbarActionId.Effects,
                VideoToolbarActionId.Audio,
                VideoToolbarActionId.Filter
            ),
            items.map { it.id }
        )

        assertEquals(
            VideoToolbarTarget.FocusSection(InspectorSection.Trim),
            items[0].target
        )
        assertEquals(
            VideoToolbarTarget.OpenTool(
                "VID-15",
                mapOf("startSec" to 5.0f, "endSec" to 25.0f)
            ),
            items[1].target
        )
        assertEquals(
            VideoToolbarTarget.OpenTool(
                "VID-17",
                mapOf("startSec" to 5.0f, "endSec" to 25.0f)
            ),
            items[2].target
        )
        assertEquals(
            VideoToolbarTarget.OpenTool("VID-28", emptyMap()),
            items[3].target
        )
        assertEquals(
            VideoToolbarTarget.OpenTool("VID-16", emptyMap()),
            items[4].target
        )
        assertEquals(
            VideoToolbarTarget.OpenTool("VID-26", mapOf("preset" to "Manual")),
            items[5].target
        )

        // Setiap target tool benar-benar ada di registry (195 tool).
        items.mapNotNull { (it.target as? VideoToolbarTarget.OpenTool)?.toolId }
            .forEach { toolId ->
                assertNotNull("Tool toolbar tidak ada di registry: $toolId", ToolRegistry.findById(toolId))
            }
    }

    @Test
    fun toolbarTrimRangeEndsAtClipEnd() {
        // Rumus yang sama dengan ClipInspector: endSec = 0f bila trim
        // akhir mencapai akhir klip.
        val items = buildVideoToolbarItems(clip("c1", 30_000L, 5_000L, 30_000L))
        val textTarget = items[1].target as VideoToolbarTarget.OpenTool
        assertEquals(mapOf("startSec" to 5.0f, "endSec" to 0f), textTarget.params)
    }

    // ---- Geometri timeline ------------------------------------------------

    @Test
    fun timelineItemWidthsMirrorRenderRules() {
        val clips = listOf(clip("c1", 2_000L), clip("c2", 60_000L))
        // Tanpa seleksi: klip kecil dijepit ke lebar minimum 80 dp.
        assertEquals(listOf(80f, 300f), VideoEditorMath.timelineItemWidthsDp(clips, null, 1.0f))
        // Klip terpilih minimal 212 dp agar kontrolnya muat.
        assertEquals(listOf(212f, 300f), VideoEditorMath.timelineItemWidthsDp(clips, "c1", 1.0f))
    }

    @Test
    fun playheadOffsetFollowsRealGeometry() {
        val clips = listOf(clip("c1", 10_000L), clip("c2", 5_000L))
        // zoom 0,25: lebar [166,67; 83,33] dp (tanpa seleksi agar tidak
        // kena aturan minimum 212 dp klip terpilih).
        val widths = VideoEditorMath.timelineItemWidthsDp(clips, null, 0.25f)
        assertEquals(166.67f, widths[0], 0.02f)
        assertEquals(83.33f, widths[1], 0.02f)

        assertEquals(83.33f, VideoEditorMath.playheadOffsetDp(5_000L, clips, widths)!!, 0.02f)
        assertEquals(166.67f, VideoEditorMath.playheadOffsetDp(10_000L, clips, widths)!!, 0.02f)
        // 12.500 ms: akhir klip 1 (166,67) + spasi 8 + setengah klip 2.
        assertEquals(216.33f, VideoEditorMath.playheadOffsetDp(12_500L, clips, widths)!!, 0.02f)
        // Tepat di akhir total: ujung konten.
        assertEquals(258.0f, VideoEditorMath.playheadOffsetDp(15_000L, clips, widths)!!, 0.02f)
        assertNull(VideoEditorMath.playheadOffsetDp(15_001L, clips, widths))
        assertNull(VideoEditorMath.playheadOffsetDp(-1L, clips, widths))
        assertNull(VideoEditorMath.playheadOffsetDp(0L, emptyList(), emptyList()))
    }

    // ---- Posisi timeline ↔ posisi sumber (dengan kecepatan) --------------

    @Test
    fun timelinePositionAccountsForSpeed() {
        val clips = listOf(
            clip("c1", 20_000L, trimStartMs = 2_000L, trimEndMs = 12_000L, speed = 1.0f),
            clip("c2", 10_000L, trimStartMs = 0L, trimEndMs = 10_000L, speed = 2.0f)
        )
        // Klip 1 efektif 10 detik; klip 2 efektif 5 detik (10 detik / 2×).
        assertEquals(15_000L, VideoEditorMath.totalTimelineDurationMs(clips))

        // Sumber 7.000 di klip 1 → (7.000 − 2.000) / 1 = 5.000.
        assertEquals(5_000L, VideoEditorMath.timelinePositionMs(clips, "c1", 7_000L, 2_000L))
        // Sumber 4.000 di klip 2 → offset 10.000 + (4.000 − 0) / 2 = 12.000.
        assertEquals(12_000L, VideoEditorMath.timelinePositionMs(clips, "c2", 4_000L, 0L))
        // Klip tak dikenal → awal.
        assertEquals(0L, VideoEditorMath.timelinePositionMs(clips, "hilang", 4_000L, 0L))
    }

    @Test
    fun seekTargetForTimelineMsIsInverseOfPosition() {
        val clips = listOf(
            clip("c1", 20_000L, trimStartMs = 2_000L, trimEndMs = 12_000L, speed = 1.0f),
            clip("c2", 10_000L, trimStartMs = 0L, trimEndMs = 10_000L, speed = 2.0f)
        )

        assertEquals(
            VideoEditorMath.TimelineSeekTarget("c1", 7_000L),
            VideoEditorMath.seekTargetForTimelineMs(5_000L, clips)
        )
        // 12.000 ms: di klip 2, 2.000 ms efektif → sumber 0 + 2.000 × 2.
        assertEquals(
            VideoEditorMath.TimelineSeekTarget("c2", 4_000L),
            VideoEditorMath.seekTargetForTimelineMs(12_000L, clips)
        )
        // Akhir total → akhir klip 2 (sumber 10.000).
        assertEquals(
            VideoEditorMath.TimelineSeekTarget("c2", 10_000L),
            VideoEditorMath.seekTargetForTimelineMs(15_000L, clips)
        )
        // Di luar rentang dijepit, bukan null.
        assertEquals(
            VideoEditorMath.TimelineSeekTarget("c2", 10_000L),
            VideoEditorMath.seekTargetForTimelineMs(99_999L, clips)
        )
        assertEquals(
            VideoEditorMath.TimelineSeekTarget("c1", 2_000L),
            VideoEditorMath.seekTargetForTimelineMs(-100L, clips)
        )
        assertNull(VideoEditorMath.seekTargetForTimelineMs(5_000L, emptyList()))
    }

    @Test
    fun seekMsFromFractionClamps() {
        assertEquals(7_500L, VideoEditorMath.seekMsFromFraction(0.5f, 15_000L))
        assertEquals(15_000L, VideoEditorMath.seekMsFromFraction(1.5f, 15_000L))
        assertEquals(0L, VideoEditorMath.seekMsFromFraction(-0.5f, 15_000L))
    }
}
