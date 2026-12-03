package com.harimu.app

import android.app.Application
import com.harimu.app.core.data.AudioClipSpec
import com.harimu.app.core.data.AudioTrackSpec
import com.harimu.app.core.design.audio.TapeDeckMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Test murni Fase 5 (Analog Tape Deck) — tanpa Compose: level stereo VU dari
 * waveform nyata pada posisi playhead (termasuk mute/solo, volume master,
 * dan pemisah kiri/kanan hukum pan), pemetaan level → dB → sudut jarum,
 * sudut rol sebagai fungsi murni playhead, dan pemetaan kenop
 * (nilai ↔ fraksi ↔ sudut ↔ seret).
 *
 * TIDAK ada Compose UI test di repo ini (nol `createComposeRule` —
 * pola repo: Robolectric + test murni / ActivityController). Kontrak deck
 * dibuktikan di sini pada data dan matematikanya; composable hanya me-render
 * data itu. Jarum VU dan rol pita TIDAK pernah digerakkan angka acak/sinus:
 * keduanya fungsi murni posisi playhead + waveform nyata.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class AnalogTapeComponentsTest {

    private fun track(
        id: String,
        pan: Float = 0f,
        volume: Float = 1f,
        mute: Boolean = false,
        solo: Boolean = false,
        clips: List<AudioClipSpec> = emptyList()
    ) = AudioTrackSpec(
        trackId = id,
        name = id,
        volume = volume,
        pan = pan,
        mute = mute,
        solo = solo,
        clips = clips
    )

    private fun clip(
        id: String,
        offsetMs: Long = 0L,
        durationMs: Long = 10_000L,
        trimStartMs: Long = 0L,
        trimEndMs: Long = 10_000L,
        gainDb: Float = 0f
    ) = AudioClipSpec(
        id = id,
        uriString = "file:///tmp/$id.wav",
        displayName = "$id.wav",
        durationMs = durationMs,
        trimStartMs = trimStartMs,
        trimEndMs = trimEndMs,
        offsetMs = offsetMs,
        gainDb = gainDb
    )

    @Test
    fun vuStereoLevelsFollowWaveformAtPlayhead() {
        // Puncak naik linear 0.0 -> 1.0 sepanjang klip (10 bar).
        val peaks = List(10) { idx -> idx / 9f }
        val waves = mapOf("c1" to peaks)
        val tracks = listOf(track("tr_1", clips = listOf(clip("c1"))))

        // Playhead di 0 ms -> bar pertama (0.0) -> level 0.
        assertEquals(0f to 0f, TapeDeckMath.vuStereoLevelsAtPlayhead(tracks, waves, 0L, 1f))
        // Playhead di tengah klip (5.000 ms, fraksi 0.5 -> bar ke-4 ~0.44),
        // pan tengah -> kiri == kanan (constant-power 0.707).
        val (left, right) = TapeDeckMath.vuStereoLevelsAtPlayhead(tracks, waves, 5_000L, 1f)
        assertEquals(left, right, 0.001f)
        assertTrue("level tengah klip harus > 0.2, dapat $left", left > 0.2f)
        assertTrue("level tengah klip harus < 0.5, dapat $left", left < 0.5f)
        // Playhead di luar klip -> 0.
        assertEquals(0f to 0f, TapeDeckMath.vuStereoLevelsAtPlayhead(tracks, waves, 10_000L, 1f))
        assertEquals(0f to 0f, TapeDeckMath.vuStereoLevelsAtPlayhead(tracks, waves, -500L, 1f))
        // Tanpa waveform -> 0 (tidak ada data, bukan angka palsu).
        assertEquals(0f to 0f, TapeDeckMath.vuStereoLevelsAtPlayhead(tracks, emptyMap(), 5_000L, 1f))
    }

    @Test
    fun vuStereoLevelsRespectMuteSoloAndMasterVolume() {
        val peaks = List(10) { 1f }
        val waves = mapOf("c1" to peaks, "c2" to peaks)
        val muted = listOf(track("tr_1", mute = true, clips = listOf(clip("c1"))))
        assertEquals(0f to 0f, TapeDeckMath.vuStereoLevelsAtPlayhead(muted, waves, 5_000L, 1f))

        // Solo di track lain (tanpa klip) membisukan track ini.
        val soloOther = listOf(
            track("tr_1", clips = listOf(clip("c1"))),
            track("tr_2", solo = true)
        )
        val (leftSolo, rightSolo) = TapeDeckMath.vuStereoLevelsAtPlayhead(soloOther, waves, 5_000L, 1f)
        assertEquals(0f, leftSolo, 0.001f)
        assertEquals(0f, rightSolo, 0.001f)
        // Track yang di-solo sendiri tetap terdengar (pan tengah 0.707).
        val soloSelf = listOf(track("tr_1", solo = true, clips = listOf(clip("c1"))))
        val (leftSelf, _) = TapeDeckMath.vuStereoLevelsAtPlayhead(soloSelf, waves, 5_000L, 1f)
        assertEquals(0.7071f, leftSelf, 0.001f)

        // Volume master 0 -> 0; 0.5 -> setengah level (pan tengah 0.707).
        val tracks = listOf(track("tr_1", clips = listOf(clip("c1"))))
        assertEquals(0f to 0f, TapeDeckMath.vuStereoLevelsAtPlayhead(tracks, waves, 5_000L, 0f))
        val (leftHalf, _) = TapeDeckMath.vuStereoLevelsAtPlayhead(tracks, waves, 5_000L, 0.5f)
        assertEquals(0.5f * 0.7071f, leftHalf, 0.001f)
    }

    @Test
    fun vuStereoLevelsSplitByPan() {
        val peaks = List(10) { 1f }
        val waves = mapOf("c1" to peaks)
        // Pan penuh kiri -> kanan 0.
        val leftOnly = listOf(track("tr_1", pan = -1f, clips = listOf(clip("c1"))))
        val (l1, r1) = TapeDeckMath.vuStereoLevelsAtPlayhead(leftOnly, waves, 5_000L, 1f)
        assertEquals(1f, l1, 0.001f)
        assertEquals(0f, r1, 0.001f)
        // Pan penuh kanan -> kiri 0.
        val rightOnly = listOf(track("tr_1", pan = 1f, clips = listOf(clip("c1"))))
        val (l2, r2) = TapeDeckMath.vuStereoLevelsAtPlayhead(rightOnly, waves, 5_000L, 1f)
        assertEquals(0f, l2, 0.001f)
        assertEquals(1f, r2, 0.001f)
        // Pan tengah -> kiri == kanan.
        val center = listOf(track("tr_1", pan = 0f, clips = listOf(clip("c1"))))
        val (l3, r3) = TapeDeckMath.vuStereoLevelsAtPlayhead(center, waves, 5_000L, 1f)
        assertEquals(l3, r3, 0.001f)
        assertEquals(0.7071f, l3, 0.001f)
    }

    @Test
    fun vuStereoLevelsRespectClipTrimWindow() {
        // Klip dipangkas 2.000..8.000 ms dari sumber 10.000 ms; puncak naik linear.
        val peaks = List(10) { idx -> idx / 9f }
        val waves = mapOf("c1" to peaks)
        val tracks = listOf(
            track("tr_1", clips = listOf(clip("c1", trimStartMs = 2_000L, trimEndMs = 8_000L)))
        )
        // Playhead di awal klip (offset 0) -> posisi sumber 2.000 ms (fraksi 0.2 -> bar 1/9).
        val (left, right) = TapeDeckMath.vuStereoLevelsAtPlayhead(tracks, waves, 0L, 1f)
        assertEquals(left, right, 0.001f)
        assertEquals(0.0786f, left, 0.001f)
        // Playhead 1 ms sebelum akhir klip (5.999 ms) -> posisi sumber 7.999 ms
        // (fraksi ~0.8 -> bar 7/9). Ujung akhir interval setengah-terbuka
        // [offset, end) tidak termasuk: playhead tepat 6.000 ms sudah di luar klip.
        val (leftEnd, _) = TapeDeckMath.vuStereoLevelsAtPlayhead(tracks, waves, 5_999L, 1f)
        assertEquals(0.55f, leftEnd, 0.01f)
    }

    @Test
    fun vuLevelToDbAndAngleMapsScale() {
        // 1.0 -> 0 dB; 0.0 -> dasar skala; 0.5 -> -6 dB.
        assertEquals(0f, TapeDeckMath.vuLevelToDb(1f), 0.001f)
        assertEquals(TapeDeckMath.VU_DB_MIN, TapeDeckMath.vuLevelToDb(0f), 0.001f)
        assertEquals(-6.02f, TapeDeckMath.vuLevelToDb(0.5f), 0.01f)
        // Sudut: min di -20 dB, maks di +3 dB, monoton naik; level 0 -> sudut minimum.
        assertEquals(TapeDeckMath.VU_ANGLE_MIN_DEG, TapeDeckMath.vuDbToAngle(-20f), 0.001f)
        assertEquals(TapeDeckMath.VU_ANGLE_MAX_DEG, TapeDeckMath.vuDbToAngle(3f), 0.001f)
        assertEquals(TapeDeckMath.VU_ANGLE_MIN_DEG, TapeDeckMath.vuLevelToAngle(0f), 0.001f)
        assertTrue(TapeDeckMath.vuDbToAngle(-10f) < TapeDeckMath.vuDbToAngle(0f))
        assertTrue(TapeDeckMath.vuDbToAngle(0f) < TapeDeckMath.vuDbToAngle(3f))
        // Zona merah dimulai tepat di 0 dB (sudut 0 dB > sudut -1 dB).
        val redStart = TapeDeckMath.vuDbToAngle(TapeDeckMath.VU_RED_ZONE_DB)
        assertTrue(redStart > TapeDeckMath.vuDbToAngle(-1f))
        assertTrue(redStart < TapeDeckMath.VU_ANGLE_MAX_DEG)
        // Jepit di luar rentang.
        assertEquals(TapeDeckMath.VU_ANGLE_MIN_DEG, TapeDeckMath.vuDbToAngle(-99f), 0.001f)
        assertEquals(TapeDeckMath.VU_ANGLE_MAX_DEG, TapeDeckMath.vuDbToAngle(99f), 0.001f)
    }

    @Test
    fun reelAngleIsPureFunctionOfPlayhead() {
        // 0 ms -> 0°; deterministik; satu putaran penuh kembali ke 0°.
        assertEquals(0f, TapeDeckMath.reelAngleDegrees(0L, 0.4f), 0.001f)
        assertEquals(
            TapeDeckMath.reelAngleDegrees(1_250L, 0.4f),
            TapeDeckMath.reelAngleDegrees(1_250L, 0.4f),
            0.001f
        )
        // 0.4 putaran/detik -> satu putaran per 2.500 ms.
        assertEquals(0f, TapeDeckMath.reelAngleDegrees(2_500L, 0.4f), 0.001f)
        assertEquals(180f, TapeDeckMath.reelAngleDegrees(1_250L, 0.4f), 0.001f)
        // Laju berbeda -> sudut berbeda pada posisi yang sama.
        assertTrue(
            TapeDeckMath.reelAngleDegrees(1_000L, 0.55f) > TapeDeckMath.reelAngleDegrees(1_000L, 0.4f)
        )
        // Playhead negatif / laju nol -> 0°.
        assertEquals(0f, TapeDeckMath.reelAngleDegrees(-500L, 0.4f), 0.001f)
        assertEquals(0f, TapeDeckMath.reelAngleDegrees(5_000L, 0f), 0.001f)
    }

    @Test
    fun knobMappingRoundTrips() {
        // Fraksi <-> nilai bolak-balik; sudut -135°..+135°.
        assertEquals(0f, TapeDeckMath.knobFraction(0f, 0f, 2f), 0.001f)
        assertEquals(1f, TapeDeckMath.knobFraction(2f, 0f, 2f), 0.001f)
        assertEquals(0.5f, TapeDeckMath.knobFraction(1f, 0f, 2f), 0.001f)
        assertEquals(1f, TapeDeckMath.knobValue(0.5f, 0f, 2f), 0.001f)
        assertEquals(-24f, TapeDeckMath.knobValue(0f, -24f, 24f), 0.001f)
        assertEquals(24f, TapeDeckMath.knobValue(1f, -24f, 24f), 0.001f)
        assertEquals(-135f, TapeDeckMath.knobAngleDegrees(0f), 0.001f)
        assertEquals(0f, TapeDeckMath.knobAngleDegrees(0.5f), 0.001f)
        assertEquals(135f, TapeDeckMath.knobAngleDegrees(1f), 0.001f)
        // Jepit fraksi/nilai di luar rentang.
        assertEquals(0f, TapeDeckMath.knobFraction(-5f, 0f, 2f), 0.001f)
        assertEquals(2f, TapeDeckMath.knobValue(2f, 0f, 2f), 0.001f)
    }

    @Test
    fun knobValueAfterDragMovesAndClamps() {
        // Seret ke atas (positif) menaikkan; ke bawah menurunkan.
        assertEquals(1.5f, TapeDeckMath.knobValueAfterDrag(1f, 45f, 0f, 2f), 0.001f)
        assertEquals(0.5f, TapeDeckMath.knobValueAfterDrag(1f, -45f, 0f, 2f), 0.001f)
        // Satu rentang penuh = 180 px.
        assertEquals(2f, TapeDeckMath.knobValueAfterDrag(1f, 90f, 0f, 2f), 0.001f)
        assertEquals(0f, TapeDeckMath.knobValueAfterDrag(1f, -90f, 0f, 2f), 0.001f)
        // Jepit di batas.
        assertEquals(2f, TapeDeckMath.knobValueAfterDrag(1.9f, 500f, 0f, 2f), 0.001f)
        assertEquals(0f, TapeDeckMath.knobValueAfterDrag(0.1f, -500f, 0f, 2f), 0.001f)
        // Rentang negatif (gain dB, pan) bekerja sama.
        assertEquals(12f, TapeDeckMath.knobValueAfterDrag(-12f, 90f, -24f, 24f), 0.001f)
        assertEquals(0.5f, TapeDeckMath.knobValueAfterDrag(0f, 45f, -1f, 1f), 0.001f)
    }
}
