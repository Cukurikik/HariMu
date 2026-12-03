package com.harimu.app.core.design.audio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.harimu.app.R
import com.harimu.app.core.data.AudioTrackSpec
import com.harimu.app.core.design.HariMuColors
import com.harimu.app.core.design.MonoTextStyle
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.sin

/**
 * Matematika murni Analog Tape Deck (Fase 5) — tanpa Compose/Android, dapat diuji murni.
 *
 * Kontrak kejujuran (rencana §0.1 no. 2, §2.5, §8.5):
 * - Jarum VU digerakkan amplitudo waveform nyata pada posisi playhead
 *   ([vuStereoLevelsAtPlayhead]): puncak waveform klip yang aktif pada playhead,
 *   dikali gain efektif nyata (gain klip × volume track × volume master, dengan
 *   aturan mute/solo yang sama dengan engine preview), lalu dipisah kiri/kanan
 *   memakai hukum pan constant-power dari nilai `pan` track yang sebenarnya.
 *   Saat dijeda / tidak ada klip pada playhead → level 0 (jarum diam di kiri,
 *   seperti VU meter sungguhan tanpa sinyal). TIDAK ada angka acak/sinus.
 * - Sudut rol adalah fungsi murni posisi playhead nyata ([reelAngleDegrees]):
 *   dijeda → sudut membeku; seek → sudut melonjak konsisten. Laju putaran
 *   (putaran/detik) adalah stilasi tetap yang terdokumentasi, bukan besaran
 *   yang diukur — yang dijaga adalah gerakannya 1:1 dengan progres playback.
 * - Kenop memetakan nilai ↔ fraksi ↔ sudut secara murni ([knobFraction],
 *   [knobValue], [knobAngleDegrees], [knobValueAfterDrag]).
 */
object TapeDeckMath {

    /** Rentang skala VU klasik: -20 dB (jarum kiri) sampai +3 dB (jarum kanan). */
    const val VU_DB_MIN = -20f
    const val VU_DB_MAX = 3f

    /** Sapuan jarum: -42° (kiri) sampai +42° (kanan), 0° = lurus ke atas. */
    const val VU_ANGLE_MIN_DEG = -42f
    const val VU_ANGLE_MAX_DEG = 42f

    /** Zona merah VU dimulai pada 0 dB (sudut jarum dihitung [vuDbToAngle]). */
    const val VU_RED_ZONE_DB = 0f

    /** Laju putar rol (putaran/detik) — stilasi tetap, lihat KDoc objek. */
    const val SUPPLY_REEL_RPS = 0.4f
    const val TAKEUP_REEL_RPS = 0.55f

    /** Sapuan kenop putar: -135° sampai +135° (270°). */
    const val KNOB_ANGLE_MIN_DEG = -135f
    const val KNOB_ANGLE_MAX_DEG = 135f

    /** Jarak seret vertikal (px) untuk satu rentang penuh kenop. */
    const val KNOB_DRAG_PX_PER_FULL_RANGE = 180f

    /** Tanda skala VU (dB) yang digambar sebagai tick pada muka meter. */
    val VU_SCALE_MARKS_DB: List<Float> = listOf(-20f, -10f, -7f, -5f, -3f, -1f, 0f, 1f, 2f, 3f)

    /**
     * Level stereo [0f..1f] pada [playheadPositionMs], dari data nyata:
     * puncak waveform klip yang menutupi playhead × gain efektif nyata,
     * dipisah kiri/kanan dengan hukum pan constant-power dari `pan` track.
     * Mengembalikan `0f to 0f` bila tidak ada klip yang menutupi playhead,
     * bila `masterVolume` 0, atau bila semua track ter-mute/ter-solo-out.
     */
    fun vuStereoLevelsAtPlayhead(
        tracks: List<AudioTrackSpec>,
        waveforms: Map<String, List<Float>>,
        playheadPositionMs: Long,
        masterVolume: Float
    ): Pair<Float, Float> {
        if (masterVolume <= 0f) return 0f to 0f
        val hasAnySolo = tracks.any { it.solo && !it.mute }
        var left = 0f
        var right = 0f
        for (track in tracks) {
            if (track.mute) continue
            if (hasAnySolo && !track.solo) continue
            // Hukum pan constant-power: pan -1 → kiri penuh, +1 → kanan penuh,
            // 0 → keduanya 0.707 (daya total tetap).
            val pan = track.pan.coerceIn(-1f, 1f)
            val leftPan = cos((pan + 1f) * PI.toFloat() / 4f)
            val rightPan = sin((pan + 1f) * PI.toFloat() / 4f)
            for (clip in track.clips) {
                val clipDur = AudioTimelineMath.effectiveClipDurationMs(clip)
                val endOnTimeline = clip.offsetMs + clipDur
                if (playheadPositionMs < clip.offsetMs || playheadPositionMs >= endOnTimeline) continue
                val peaks = waveforms[clip.id].orEmpty()
                if (peaks.isEmpty()) continue
                val localMs = playheadPositionMs - clip.offsetMs + clip.trimStartMs
                val frac = (localMs.toFloat() / clip.durationMs.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
                val idx = (frac * (peaks.size - 1)).toInt().coerceIn(0, peaks.lastIndex)
                val peak = peaks[idx].coerceIn(0f, 1f)
                val gain = AudioTimelineMath.computeClipEffectivePlaybackGain(track, clip, masterVolume, hasAnySolo)
                val level = peak * gain
                left = max(left, level * leftPan)
                right = max(right, level * rightPan)
            }
        }
        return left.coerceIn(0f, 1f) to right.coerceIn(0f, 1f)
    }

    /** Level linear [0f..1f] → dB VU, dijepit pada skala meter. */
    fun vuLevelToDb(level: Float): Float {
        if (level <= 0f) return VU_DB_MIN
        return (20f * log10(level)).coerceIn(VU_DB_MIN, VU_DB_MAX)
    }

    /** dB VU → sudut jarum (derajat, 0° = lurus ke atas, + = ke kanan). */
    fun vuDbToAngle(db: Float): Float {
        val clamped = db.coerceIn(VU_DB_MIN, VU_DB_MAX)
        val frac = (clamped - VU_DB_MIN) / (VU_DB_MAX - VU_DB_MIN)
        return VU_ANGLE_MIN_DEG + frac * (VU_ANGLE_MAX_DEG - VU_ANGLE_MIN_DEG)
    }

    /** Level linear → sudut jarum. */
    fun vuLevelToAngle(level: Float): Float = vuDbToAngle(vuLevelToDb(level))

    /** Sudut rol (derajat, 0..360) sebagai fungsi murni posisi playhead nyata. */
    fun reelAngleDegrees(playheadPositionMs: Long, revolutionsPerSecond: Float): Float {
        if (revolutionsPerSecond <= 0f) return 0f
        val seconds = playheadPositionMs.coerceAtLeast(0L) / 1000f
        return (seconds * revolutionsPerSecond * 360f) % 360f
    }

    /** Nilai → fraksi [0f..1f] dalam rentang. */
    fun knobFraction(value: Float, min: Float, max: Float): Float {
        if (max <= min) return 0f
        return ((value - min) / (max - min)).coerceIn(0f, 1f)
    }

    /** Fraksi [0f..1f] → nilai dalam rentang. */
    fun knobValue(fraction: Float, min: Float, max: Float): Float {
        if (max <= min) return min
        return min + fraction.coerceIn(0f, 1f) * (max - min)
    }

    /** Fraksi → sudut kenop (derajat, -135° = minimum, +135° = maksimum). */
    fun knobAngleDegrees(fraction: Float): Float =
        KNOB_ANGLE_MIN_DEG + fraction.coerceIn(0f, 1f) * (KNOB_ANGLE_MAX_DEG - KNOB_ANGLE_MIN_DEG)

    /**
     * Nilai baru setelah seret vertikal: [dragUpPx] positif = seret ke atas
     * (nilai naik), negatif = seret ke bawah. Dijepit pada [min]..[max].
     */
    fun knobValueAfterDrag(value: Float, dragUpPx: Float, min: Float, max: Float): Float {
        if (max <= min) return min
        val fraction = knobFraction(value, min, max) + dragUpPx / KNOB_DRAG_PX_PER_FULL_RANGE
        return knobValue(fraction, min, max)
    }
}

/**
 * VU meter analog: muka krem, skala dB dengan zona merah ≥ 0 dB, jarum yang
 * sudutnya dibaca dari [level] di fase Draw. Saat [level] 0 jarum diam di
 * kiri (tanpa sinyal). Label + nilai dB ditampilkan di bawah muka meter.
 */
@Composable
fun VuMeter(level: Float, label: String, meterId: String, modifier: Modifier = Modifier) {
    val db = TapeDeckMath.vuLevelToDb(level)
    val angle = TapeDeckMath.vuDbToAngle(db)
    val dbText = String.format(Locale.US, "%+.0f dB", db)
    val cd = stringResource(R.string.tape_vu_level_cd, label, String.format(Locale.US, "%+.0f", db))
    Column(
        modifier = modifier
            .semantics { contentDescription = cd }
            .testTag("tape_vu_meter_$meterId"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.3f)
                .clip(RoundedCornerShape(8.dp))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val faceColor = HariMuColors.TapeNeedleCream
                val inkColor = HariMuColors.TapeDarkBg
                val redColor = HariMuColors.TapeRecordRed
                drawRoundRect(
                    color = faceColor,
                    size = size,
                    cornerRadius = CornerRadius(8.dp.toPx())
                )
                val pivot = Offset(size.width / 2f, size.height * 0.96f)
                val radius = size.width * 0.44f
                // Busur skala.
                drawArc(
                    color = inkColor.copy(alpha = 0.55f),
                    startAngle = TapeDeckMath.vuDbToAngle(TapeDeckMath.VU_DB_MIN) - 90f,
                    sweepAngle = TapeDeckMath.VU_ANGLE_MAX_DEG - TapeDeckMath.VU_ANGLE_MIN_DEG,
                    useCenter = false,
                    topLeft = Offset(pivot.x - radius, pivot.y - radius),
                    size = Size(radius * 2f, radius * 2f),
                    style = Stroke(width = 2.dp.toPx())
                )
                // Busur zona merah (0 dB .. +3 dB).
                drawArc(
                    color = redColor,
                    startAngle = TapeDeckMath.vuDbToAngle(TapeDeckMath.VU_RED_ZONE_DB) - 90f,
                    sweepAngle = TapeDeckMath.VU_ANGLE_MAX_DEG -
                        TapeDeckMath.vuDbToAngle(TapeDeckMath.VU_RED_ZONE_DB),
                    useCenter = false,
                    topLeft = Offset(pivot.x - radius, pivot.y - radius),
                    size = Size(radius * 2f, radius * 2f),
                    style = Stroke(width = 3.dp.toPx())
                )
                // Tick skala.
                for (markDb in TapeDeckMath.VU_SCALE_MARKS_DB) {
                    val markAngle = TapeDeckMath.vuDbToAngle(markDb)
                    val rad = Math.toRadians(markAngle.toDouble()).toFloat()
                    val isRed = markDb >= TapeDeckMath.VU_RED_ZONE_DB
                    val outer = Offset(
                        pivot.x + kotlin.math.sin(rad) * radius,
                        pivot.y - kotlin.math.cos(rad) * radius
                    )
                    val inner = Offset(
                        pivot.x + kotlin.math.sin(rad) * (radius - 7.dp.toPx()),
                        pivot.y - kotlin.math.cos(rad) * (radius - 7.dp.toPx())
                    )
                    drawLine(
                        color = if (isRed) redColor else inkColor.copy(alpha = 0.8f),
                        start = inner,
                        end = outer,
                        strokeWidth = 2.dp.toPx()
                    )
                }
                // Jarum (diputar di fase Draw dari sudut data nyata).
                rotate(degrees = angle, pivot = pivot) {
                    drawLine(
                        color = inkColor,
                        start = pivot,
                        end = Offset(pivot.x, pivot.y - radius + 6.dp.toPx()),
                        strokeWidth = 2.5.dp.toPx()
                    )
                }
                drawCircle(color = inkColor, radius = 5.dp.toPx(), center = pivot)
                // Bingkai muka meter.
                drawRoundRect(
                    color = inkColor.copy(alpha = 0.35f),
                    size = size,
                    cornerRadius = CornerRadius(8.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx())
                )
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = dbText,
                style = MonoTextStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Rol pita: lingkaran gelap dengan 3 jari-jari krem + hub kayu. Berputar
 * mengikuti [angleDegrees] (fungsi murni posisi playhead nyata) lewat
 * `graphicsLayer` — dijeda, sudut membeku.
 */
@Composable
fun TapeReel(angleDegrees: Float, reelId: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.testTag("tape_reel_$reelId"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { rotationZ = angleDegrees }
        ) {
            val dark = HariMuColors.TapeDarkBg
            val cream = HariMuColors.TapeNeedleCream
            val wood = HariMuColors.TapeWood
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerR = size.minDimension / 2f
            drawCircle(color = dark, radius = outerR, center = center)
            drawCircle(
                color = cream.copy(alpha = 0.25f),
                radius = outerR * 0.82f,
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )
            // 3 jari-jari.
            for (i in 0 until 3) {
                val rad = Math.toRadians((i * 120).toDouble()).toFloat()
                val end = Offset(
                    center.x + kotlin.math.sin(rad) * outerR * 0.78f,
                    center.y - kotlin.math.cos(rad) * outerR * 0.78f
                )
                drawLine(
                    color = cream,
                    start = center,
                    end = end,
                    strokeWidth = (outerR * 0.16f).coerceAtLeast(2.dp.toPx())
                )
            }
            drawCircle(color = wood, radius = outerR * 0.22f, center = center)
            drawCircle(color = cream, radius = outerR * 0.09f, center = center)
        }
    }
}

/**
 * Kenop putar chunky (64 dp): seret vertikal (ke atas = naik), semantics
 * `progressBarRangeInfo` + aksi `setProgress` (TalkBack) + tombol panah
 * keyboard (atas/kanan = naik, bawah/kiri = turun, langkah = rentang/20).
 * Nilai dan label ditampilkan di bawah kenop.
 */
@Composable
fun RotaryKnob(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    label: String,
    valueText: String,
    knobId: String,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val fraction = TapeDeckMath.knobFraction(value, valueRange.start, valueRange.endInclusive)
    val angle = TapeDeckMath.knobAngleDegrees(fraction)
    val step = (valueRange.endInclusive - valueRange.start) / 20f
    Column(
        modifier = modifier
            .semantics(mergeDescendants = true) {
                contentDescription = "$label: $valueText"
                if (enabled) {
                    progressBarRangeInfo = ProgressBarRangeInfo(
                        current = value,
                        range = valueRange,
                        steps = 0
                    )
                    setProgress { target ->
                        onValueChange(target.coerceIn(valueRange.start, valueRange.endInclusive))
                        true
                    }
                }
            }
            .onKeyEvent { event ->
                if (!enabled || event.type != KeyEventType.KeyDown) return@onKeyEvent false
                when (event.key) {
                    Key.DirectionUp, Key.DirectionRight -> {
                        onValueChange((value + step).coerceIn(valueRange.start, valueRange.endInclusive))
                        true
                    }
                    Key.DirectionDown, Key.DirectionLeft -> {
                        onValueChange((value - step).coerceIn(valueRange.start, valueRange.endInclusive))
                        true
                    }
                    else -> false
                }
            }
            .testTag("tape_knob_$knobId"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .pointerInput(enabled, valueRange) {
                    if (!enabled) return@pointerInput
                    detectVerticalDragGestures { _, dragAmount ->
                        onValueChange(
                            TapeDeckMath.knobValueAfterDrag(
                                value = value,
                                dragUpPx = -dragAmount,
                                min = valueRange.start,
                                max = valueRange.endInclusive
                            )
                        )
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = if (enabled) 1f else 0.45f }
            ) {
                val wood = HariMuColors.TapeWood
                val dark = HariMuColors.TapeDarkBg
                val cream = HariMuColors.TapeNeedleCream
                val center = Offset(size.width / 2f, size.height / 2f)
                val outerR = size.minDimension / 2f
                drawCircle(color = wood, radius = outerR, center = center)
                drawCircle(color = dark, radius = outerR * 0.82f, center = center)
                // Tick di sekeliling (fraksi 0 / 0.25 / 0.5 / 0.75 / 1).
                for (tickFrac in listOf(0f, 0.25f, 0.5f, 0.75f, 1f)) {
                    val tickAngle = TapeDeckMath.knobAngleDegrees(tickFrac)
                    val rad = Math.toRadians(tickAngle.toDouble()).toFloat()
                    val outer = Offset(
                        center.x + kotlin.math.sin(rad) * outerR * 0.98f,
                        center.y - kotlin.math.cos(rad) * outerR * 0.98f
                    )
                    val inner = Offset(
                        center.x + kotlin.math.sin(rad) * outerR * 0.86f,
                        center.y - kotlin.math.cos(rad) * outerR * 0.86f
                    )
                    drawLine(color = cream.copy(alpha = 0.7f), start = inner, end = outer, strokeWidth = 2.dp.toPx())
                }
                // Garis penanda nilai.
                val indRad = Math.toRadians(angle.toDouble()).toFloat()
                val indEnd = Offset(
                    center.x + kotlin.math.sin(indRad) * outerR * 0.72f,
                    center.y - kotlin.math.cos(indRad) * outerR * 0.72f
                )
                drawLine(color = cream, start = center, end = indEnd, strokeWidth = 3.dp.toPx())
                drawCircle(color = cream, radius = 3.dp.toPx(), center = center)
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = valueText,
            style = MonoTextStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Tombol transport fisik: bundar 56 dp, "timbul" 2 px saat ditekan
 * (translate di fase Draw). Varian [isRecord] memakai merah rekam.
 */
@Composable
fun TransportButton(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String,
    testTag: String,
    enabled: Boolean = true,
    isRecord: Boolean = false,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = if (isRecord) {
            HariMuColors.TapeRecordRed
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        contentColor = if (isRecord) {
            Color.White
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        border = BorderStroke(
            1.dp,
            if (isRecord) {
                HariMuColors.TapeRecordRed
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        interactionSource = interactionSource,
        modifier = modifier
            .size(56.dp)
            .graphicsLayer { translationY = if (pressed) 2f else 0f }
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

/**
 * Panel Tape Deck: strip kayu di atas, baris rol–VU–VU–rol, strip label
 * kaset di bawah (judul proyek + klip aktif + timecode, semua data nyata).
 * Latar krem (terang) / cokelat gelap (gelap) — varian tema area (§2.10).
 */
@Composable
fun TapeDeckPanel(
    leftLevel: Float,
    rightLevel: Float,
    leftReelAngle: Float,
    rightReelAngle: Float,
    projectTitle: String,
    activeClipName: String?,
    timecode: String,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val panelBg = if (isDark) HariMuColors.TapeDarkBg else HariMuColors.TapeCreamBg
    val onPanel = if (isDark) HariMuColors.TapeNeedleCream else HariMuColors.TapeDarkBg
    val leftLabel = stringResource(R.string.tape_vu_left)
    val rightLabel = stringResource(R.string.tape_vu_right)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(panelBg)
            .border(1.dp, HariMuColors.TapeWood.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
            .testTag("audio_tape_deck_panel")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .background(HariMuColors.TapeWood)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.tape_deck_panel_label),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = onPanel
            )
            Text(
                text = timecode,
                style = MonoTextStyle,
                color = onPanel.copy(alpha = 0.8f)
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TapeReel(
                angleDegrees = leftReelAngle,
                reelId = "left",
                modifier = Modifier.size(72.dp)
            )
            VuMeter(
                level = leftLevel,
                label = leftLabel,
                meterId = "left",
                modifier = Modifier.weight(1f)
            )
            VuMeter(
                level = rightLevel,
                label = rightLabel,
                meterId = "right",
                modifier = Modifier.weight(1f)
            )
            TapeReel(
                angleDegrees = rightReelAngle,
                reelId = "right",
                modifier = Modifier.size(72.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Album,
                contentDescription = null,
                tint = onPanel.copy(alpha = 0.8f),
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = projectTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = onPanel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (activeClipName != null) {
                    Text(
                        text = activeClipName,
                        style = MonoTextStyle,
                        color = onPanel.copy(alpha = 0.75f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (isPlaying) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(HariMuColors.TapeRecordRed)
                )
            }
        }
    }
}
