package com.harimu.app.core.media

import android.content.Context
import androidx.core.net.toUri
import com.harimu.app.core.data.EditorClipSpec
import com.harimu.app.core.files.FileStorageManager
import com.harimu.app.core.toolapi.ToolOutputFile
import com.harimu.app.core.toolapi.ToolProgress
import com.harimu.app.core.toolapi.ToolResult
import java.io.File
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToLong
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

object VideoEditorMath {

    fun normalizeRotation(deg: Int): Int {
        val mod = ((deg % 360) + 360) % 360
        return when {
            mod in 45..134 -> 90
            mod in 135..224 -> 180
            mod in 225..314 -> 270
            else -> 0
        }
    }

    fun effectiveClipDurationMs(clip: EditorClipSpec): Long {
        val start = clip.trimStartMs.coerceAtLeast(0L)
        val end = clip.trimEndMs.coerceAtLeast(start + 250L)
        val rawSpan = (end - start).coerceAtLeast(250L)
        val spd = clip.speed.coerceIn(0.25f, 4.0f).toDouble()
        return (rawSpan.toDouble() / spd).roundToLong().coerceAtLeast(200L)
    }

    fun totalTimelineDurationMs(clips: List<EditorClipSpec>): Long = clips.sumOf { effectiveClipDurationMs(it) }

    /**
     * Lebar tiap item klip di timeline (dp) — cerminan rumus render
     * `TimelineTrack` (Fase 4): proporsi durasi efektif × 1000 × zoom,
     * dijepit [minClipWidth, maxClipWidth]; klip terpilih minimal 212 dp
     * agar kontrolnya muat. Dipakai render DAN playhead agar keduanya
     * selalu sepakat tentang geometri yang sama.
     */
    fun timelineItemWidthsDp(
        clips: List<EditorClipSpec>,
        selectedClipId: String?,
        zoomLevel: Float,
        minClipWidth: Float = 80f,
        maxClipWidth: Float = 300f
    ): List<Float> {
        val total = totalTimelineDurationMs(clips)
        return clips.map { clip ->
            val effectiveMs = effectiveClipDurationMs(clip)
            val proportion = if (total > 0 && clips.isNotEmpty()) {
                effectiveMs.toFloat() / total
            } else {
                1f / clips.size.coerceAtLeast(1)
            }
            val baseWidth = (proportion * 1000f * zoomLevel).coerceIn(minClipWidth, maxClipWidth)
            if (clip.id == selectedClipId) baseWidth.coerceAtLeast(212f) else baseWidth
        }
    }

    /**
     * Offset-x playhead (dp) dari tepi kiri konten timeline; `null` bila
     * playhead tidak dapat ditampilkan (tanpa klip, total 0, atau posisi
     * di luar [0, total]). Batas klip dihitung dari durasi efektif
     * kumulatif — konsisten dengan `totalTimelineDurationMs`.
     */
    fun playheadOffsetDp(
        playheadMs: Long,
        clips: List<EditorClipSpec>,
        itemWidthsDp: List<Float>,
        itemSpacingDp: Float = 8f
    ): Float? {
        if (clips.isEmpty() || itemWidthsDp.size != clips.size) return null
        val total = totalTimelineDurationMs(clips)
        if (total <= 0 || playheadMs < 0 || playheadMs > total) return null
        var startMs = 0L
        var x = 0f
        for (i in clips.indices) {
            val effective = effectiveClipDurationMs(clips[i])
            val endMs = startMs + effective
            if (playheadMs <= endMs || i == clips.lastIndex) {
                val fraction = if (effective > 0) (playheadMs - startMs).toFloat() / effective else 0f
                return x + fraction.coerceIn(0f, 1f) * itemWidthsDp[i]
            }
            x += itemWidthsDp[i] + itemSpacingDp
            startMs = endMs
        }
        return null
    }

    /**
     * Posisi global timeline (ms) dari posisi sumber klip terpilih.
     * Posisi sumber dibagi kecepatan klip: pada 2×, 10 detik media hanya
     * menempati 5 detik timeline. Klip tak ditemukan → 0.
     */
    fun timelinePositionMs(
        clips: List<EditorClipSpec>,
        selectedClipId: String?,
        clipSourcePositionMs: Long,
        trimStartMs: Long
    ): Long {
        var offset = 0L
        for (clip in clips) {
            if (clip.id == selectedClipId) {
                val rawWithin = (clipSourcePositionMs - trimStartMs).coerceAtLeast(0L)
                val speed = clip.speed.coerceIn(0.25f, 4.0f).toDouble()
                val within = (rawWithin / speed).roundToLong().coerceIn(0L, effectiveClipDurationMs(clip))
                return offset + within
            }
            offset += effectiveClipDurationMs(clip)
        }
        return 0L
    }

    data class TimelineSeekTarget(val clipId: String, val sourceMs: Long)

    /**
     * Klip + posisi sumber untuk satu posisi global timeline (ms) —
     * kebalikan `timelinePositionMs`, dipakai ketuk ruler timeline.
     * Posisi dijepit ke [0, total]; tanpa klip → `null`.
     */
    fun seekTargetForTimelineMs(timelineMs: Long, clips: List<EditorClipSpec>): TimelineSeekTarget? {
        if (clips.isEmpty()) return null
        val total = totalTimelineDurationMs(clips)
        val clamped = timelineMs.coerceIn(0L, total)
        var startMs = 0L
        for (i in clips.indices) {
            val clip = clips[i]
            val effective = effectiveClipDurationMs(clip)
            val endMs = startMs + effective
            if (clamped <= endMs || i == clips.lastIndex) {
                val within = (clamped - startMs).coerceIn(0L, effective)
                val speed = clip.speed.coerceIn(0.25f, 4.0f).toDouble()
                val sourceWithin = (within * speed).roundToLong()
                return TimelineSeekTarget(clip.id, clip.trimStartMs.coerceAtLeast(0L) + sourceWithin)
            }
            startMs = endMs
        }
        return null
    }

    /** Posisi (ms) dari fraksi 0..1 atas total durasi — pemetaan ketuk ruler timeline. */
    fun seekMsFromFraction(fraction: Float, totalDurationMs: Long): Long =
        (fraction.coerceIn(0f, 1f) * totalDurationMs).toLong()

    fun targetCanvasDimensions(resolutionPreset: String, landscape: Boolean = true): TargetDimensions {
        val shortSide = VideoToolMath.parseResolutionShortSide(resolutionPreset)
        val longSide = VideoToolMath.makeEven((shortSide * 16f / 9f).toInt())
        return if (landscape) {
            TargetDimensions(width = longSide, height = VideoToolMath.makeEven(shortSide))
        } else {
            TargetDimensions(width = VideoToolMath.makeEven(shortSide), height = longSide)
        }
    }

    fun buildSegmentFfmpegArgs(
        inputPath: String,
        outputPath: String,
        clip: EditorClipSpec,
        targetWidth: Int,
        targetHeight: Int,
        sourceHasAudio: Boolean,
        includeAudioTrack: Boolean
    ): List<String> {
        val safeW = VideoToolMath.makeEven(targetWidth.coerceAtLeast(320))
        val safeH = VideoToolMath.makeEven(targetHeight.coerceAtLeast(240))
        val startMs = clip.trimStartMs.coerceAtLeast(0L)
        val rawSpanMs = (clip.trimEndMs - startMs).coerceAtLeast(250L)
        val speed = clip.speed.coerceIn(0.25f, 4.0f)
        val rot = normalizeRotation(clip.rotationDeg)

        val videoFilters = buildList {
            if (rot != 0) add(VideoToolMath.buildFfmpegRotateFilter(rot))
            if (abs(speed - 1.0f) > 0.01f) add(VideoToolMath.buildSetPtsFilter(speed))
            add("scale=$safeW:$safeH:force_original_aspect_ratio=decrease")
            add("pad=$safeW:$safeH:(ow-iw)/2:(oh-ih)/2")
            add("fps=30")
            add("format=yuv420p")
            add("setsar=1")
        }.joinToString(",")

        val hasUsableAudio = sourceHasAudio && !clip.muteAudio
        val outDurSec = String.format(Locale.US, "%.3f", effectiveClipDurationMs(clip) / 1000.0)
        val ssStr = String.format(Locale.US, "%.3f", startMs / 1000.0)
        val tStr = String.format(Locale.US, "%.3f", rawSpanMs / 1000.0)

        return buildList {
            add("-y")
            if (startMs > 0L) {
                add("-ss")
                add(ssStr)
            }
            add("-t")
            add(tStr)
            add("-i")
            add(inputPath)

            if (includeAudioTrack && !hasUsableAudio) {
                add("-f")
                add("lavfi")
                add("-t")
                add(outDurSec)
                add("-i")
                add("anullsrc=channel_layout=stereo:sample_rate=44100")
                add("-filter_complex")
                add("[0:v]$videoFilters[vout];[1:a]aformat=sample_rates=44100:channel_layouts=stereo[aout]")
                add("-map")
                add("[vout]")
                add("-map")
                add("[aout]")
                add("-c:a")
                add("aac")
                add("-b:a")
                add("160k")
            } else if (includeAudioTrack && hasUsableAudio) {
                val audioFilters = buildList {
                    if (abs(speed - 1.0f) > 0.01f) add(VideoToolMath.buildAtempoFilterChain(speed))
                    add("aformat=sample_rates=44100:channel_layouts=stereo")
                }.joinToString(",")
                add("-filter_complex")
                add("[0:v]$videoFilters[vout];[0:a]$audioFilters[aout]")
                add("-map")
                add("[vout]")
                add("-map")
                add("[aout]")
                add("-c:a")
                add("aac")
                add("-b:a")
                add("160k")
            } else {
                add("-vf")
                add(videoFilters)
                add("-an")
            }

            add("-c:v")
            add("mpeg4")
            add("-q:v")
            add("3")
            add("-movflags")
            add("+faststart")
            add(outputPath)
        }
    }
}

class VideoEditorEngine(
    private val media3: Media3TransformerEngine = Media3TransformerEngine(),
    private val mediaJob: MediaJob = MediaJob()
) {

    fun exportTimeline(
        context: Context,
        storage: FileStorageManager,
        clips: List<EditorClipSpec>,
        resolutionPreset: String,
        isEnglish: Boolean = false
    ): Flow<ToolProgress> = flow {
        if (clips.isEmpty()) {
            emit(
                ToolProgress.Failed(
                    if (isEnglish) {
                        "Add at least 1 video clip to the " +
                            "timeline."
                    } else {
                        "Tambahkan minimal 1 klip video ke timeline."
                    }
                )
            )
            return@flow
        }
        if (!storage.hasEnoughDiskSpace()) {
            emit(
                ToolProgress.Failed(
                    if (isEnglish) {
                        "Not enough free disk space."
                    } else {
                        "Ruang disk tidak cukup untuk mengekspor " +
                            "timeline."
                    }
                )
            )
            return@flow
        }

        emit(ToolProgress.Queued)
        val jobDir = storage.createJobTempDir("editor_${UUID.randomUUID().toString().take(8)}")
        val renderedFiles = mutableListOf<File>()
        val clipUris = clips.map { it.uriString.toUri() }

        try {
            val validation = VideoToolMath.validateVideoInputs(
                context,
                storage,
                clipUris,
                minCount = 1,
                isEnglish = isEnglish
            )
            if (!validation.valid) {
                emit(ToolProgress.Failed(validation.errorMessage ?: "Invalid timeline clip"))
                return@flow
            }
            val probes = validation.probes
            val firstProbe = probes.first()
            val landscape = firstProbe.orientedWidth >= firstProbe.orientedHeight || firstProbe.orientedWidth == 0
            val dims = VideoEditorMath.targetCanvasDimensions(resolutionPreset, landscape)
            val includeAudio = clips.indices.any { idx -> probes[idx].hasAudio && !clips[idx].muteAudio }

            val segmentFiles = mutableListOf<File>()
            val segmentEngines = mutableListOf<String>()
            for (idx in clips.indices) {
                currentCoroutineContext().ensureActive()
                val rawClip = clips[idx]
                val probe = probes[idx]
                val safeEnd = if (probe.durationMs > 0L) {
                    rawClip.trimEndMs.coerceAtMost(probe.durationMs)
                } else {
                    rawClip.trimEndMs
                }
                val safeStart = rawClip.trimStartMs.coerceIn(0L, (safeEnd - 250L).coerceAtLeast(0L))
                val clip = rawClip.copy(
                    trimStartMs = safeStart,
                    trimEndMs = safeEnd.coerceAtLeast(safeStart + 250L)
                )
                val clipUri = clipUris[idx]
                val pctStart = 5 + ((idx * 75) / clips.size)
                emit(
                    ToolProgress.Running(
                        percent = pctStart,
                        message = if (isEnglish) {
                            "Processing clip ${idx + 1}/${clips.size}: ${clip.displayName}…"
                        } else {
                            "Memproses klip ${idx + 1}/${clips.size}: ${clip.displayName}…"
                        }
                    )
                )

                val segmentOut = File(jobDir, String.format(Locale.US, "seg_%03d.mp4", idx))
                val canUseMedia3 = includeAudio == (probe.hasAudio && !clip.muteAudio)

                var segmentSuccess = false
                if (canUseMedia3) {
                    val req = Media3Request(
                        inputUri = clipUri,
                        toolTag = "ED_SEG_$idx",
                        removeAudio = clip.muteAudio || !probe.hasAudio,
                        clipStartMs = clip.trimStartMs.coerceAtLeast(0L),
                        clipEndMs = clip.trimEndMs.coerceAtLeast(clip.trimStartMs + 250L),
                        targetWidth = dims.width,
                        targetHeight = dims.height,
                        rotationDegrees = VideoToolMath.mapRotationToMedia3Degrees(clip.rotationDeg),
                        speed = clip.speed.coerceIn(0.25f, 4.0f)
                    )
                    var producedFile: File? = null
                    media3.runTransformerOnly(context, storage, req, isEnglish)
                        .catch { e -> if (e is CancellationException) throw e }
                        .collect { prog ->
                            if (prog is ToolProgress.Done) {
                                producedFile = prog.result.outputs.firstOrNull()?.file
                            } else if (prog is ToolProgress.Running) {
                                val subPct = pctStart + ((prog.percent * 75) / (clips.size * 100))
                                emit(ToolProgress.Running(subPct.coerceIn(pctStart, 82), prog.message))
                            }
                        }
                    val produced = producedFile
                    if (produced != null && produced.exists() && produced.length() > 0L) {
                        if (!produced.renameTo(segmentOut)) {
                            produced.copyTo(segmentOut, overwrite = true)
                            MediaUriUtils.cleanupQuietly(produced)
                        }
                        segmentSuccess = true
                        segmentEngines.add("M3")
                    }
                }

                if (!segmentSuccess) {
                    val localIn = MediaUriUtils.copyUriToSafeTemp(
                        context = context,
                        storage = storage,
                        uri = clipUri,
                        jobDir = jobDir,
                        index = idx,
                        fallbackExt = "mp4"
                    )
                    val args = VideoEditorMath.buildSegmentFfmpegArgs(
                        inputPath = localIn.absolutePath,
                        outputPath = segmentOut.absolutePath,
                        clip = clip,
                        targetWidth = dims.width,
                        targetHeight = dims.height,
                        sourceHasAudio = probe.hasAudio,
                        includeAudioTrack = includeAudio
                    )
                    val stepResult = mediaJob.runStep(
                        arguments = args,
                        expectedDurationMs = VideoEditorMath.effectiveClipDurationMs(clip),
                        isEnglish = isEnglish
                    )
                    if (stepResult.isFailure || !segmentOut.exists() || segmentOut.length() == 0L) {
                        val reason = stepResult.exceptionOrNull()?.localizedMessage
                            ?: if (isEnglish) {
                                "Failed rendering clip " +
                                    "#${idx + 1}"
                            } else {
                                "Gagal merender klip ke-${idx + 1}"
                            }
                        emit(ToolProgress.Failed(reason))
                        return@flow
                    }
                    segmentEngines.add("FF")
                }

                segmentFiles.add(segmentOut)
                renderedFiles.add(segmentOut)
            }

            currentCoroutineContext().ensureActive()
            val finalOutput = MediaUriUtils.createOutputFile(storage, "EDITOR", "mp4")
            if (segmentFiles.size == 1) {
                emit(ToolProgress.Running(90, if (isEnglish) "Finalizing export…" else "Menyelesaikan ekspor…"))
                segmentFiles.first().copyTo(finalOutput, overwrite = true)
            } else {
                emit(
                    ToolProgress.Running(
                        85,
                        if (isEnglish) {
                            "Merging ${segmentFiles.size} timeline " +
                                "clips…"
                        } else {
                            "Menggabungkan ${segmentFiles.size} klip timeline…"
                        }
                    )
                )
                var mergedViaMedia3 = false
                val mergeReq = Media3Request(
                    inputUri = segmentFiles.first().toUri(),
                    additionalInputUris = segmentFiles.drop(1).map { it.toUri() },
                    toolTag = "ED_MERGE"
                )
                var mergedOutFile: File? = null
                media3.runTransformerOnly(context, storage, mergeReq, isEnglish)
                    .catch { e -> if (e is CancellationException) throw e }
                    .collect { prog ->
                        if (prog is ToolProgress.Done) {
                            mergedOutFile = prog.result.outputs.firstOrNull()?.file
                        } else if (prog is ToolProgress.Running) {
                            val p = 85 + (prog.percent / 8)
                            emit(ToolProgress.Running(p.coerceIn(85, 98), prog.message))
                        }
                    }
                val mFile = mergedOutFile
                if (mFile != null && mFile.exists() && mFile.length() > 0L) {
                    if (!mFile.renameTo(finalOutput)) {
                        mFile.copyTo(finalOutput, overwrite = true)
                        MediaUriUtils.cleanupQuietly(mFile)
                    }
                    mergedViaMedia3 = true
                }

                if (!mergedViaMedia3) {
                    val totalDurMs = VideoEditorMath.totalTimelineDurationMs(clips)
                    val mixedCodecs = segmentEngines.distinct().size > 1
                    val copyConcatSucceeded = if (!mixedCodecs) {
                        val concatList = File(jobDir, "concat.txt")
                        concatList.writeText(
                            segmentFiles.joinToString("\n") { "file '${it.absolutePath.replace("'", "'\\''")}'" },
                            Charsets.UTF_8
                        )
                        val copyResult = mediaJob.runStep(
                            arguments = listOf(
                                "-y",
                                "-f", "concat",
                                "-safe", "0",
                                "-i", concatList.absolutePath,
                                "-c", "copy",
                                "-movflags", "+faststart",
                                finalOutput.absolutePath
                            ),
                            expectedDurationMs = totalDurMs,
                            isEnglish = isEnglish
                        )
                        copyResult.isSuccess && finalOutput.exists() && finalOutput.length() > 0L
                    } else {
                        false
                    }

                    if (!copyConcatSucceeded) {
                        MediaUriUtils.cleanupQuietly(finalOutput)
                        val reencodeArgs = buildList {
                            add("-y")
                            segmentFiles.forEach { seg ->
                                add("-i")
                                add(seg.absolutePath)
                            }
                            val vChains = segmentFiles.indices.joinToString("") { idx ->
                                "[$idx:v]scale=${dims.width}:${dims.height}:force_original_aspect_ratio=decrease," +
                                    "pad=${dims.width}:${dims.height}:(ow-iw)/2:(oh-ih)/2,setsar=1,fps=30,format=yuv420p[v$idx];"
                            }
                            if (includeAudio) {
                                val pairs = segmentFiles.indices.joinToString("") { idx ->
                                    "[v$idx][$idx:a]"
                                }
                                add("-filter_complex")
                                add("${vChains}${pairs}concat=n=${segmentFiles.size}:v=1:a=1[vout][aout]")
                                add("-map")
                                add("[vout]")
                                add("-map")
                                add("[aout]")
                                add("-c:a")
                                add("aac")
                                add("-b:a")
                                add("160k")
                            } else {
                                val vOnly = segmentFiles.indices.joinToString("") { idx -> "[v$idx]" }
                                add("-filter_complex")
                                add("${vChains}${vOnly}concat=n=${segmentFiles.size}:v=1:a=0[vout]")
                                add("-map")
                                add("[vout]")
                                add("-an")
                            }
                            add("-c:v")
                            add("mpeg4")
                            add("-q:v")
                            add("3")
                            add("-movflags")
                            add("+faststart")
                            add(finalOutput.absolutePath)
                        }
                        val reencodeRes = mediaJob.runStep(
                            arguments = reencodeArgs,
                            expectedDurationMs = totalDurMs,
                            isEnglish = isEnglish
                        )
                        if (reencodeRes.isFailure || !finalOutput.exists() || finalOutput.length() == 0L) {
                            val reason = reencodeRes.exceptionOrNull()?.localizedMessage
                                ?: if (isEnglish) {
                                    "Failed merging timeline clips"
                                } else {
                                    "Gagal menggabungkan klip " +
                                        "timeline"
                                }
                            MediaUriUtils.cleanupQuietly(finalOutput)
                            emit(ToolProgress.Failed(reason))
                            return@flow
                        }
                    }
                }
            }

            val finalProbe = MediaProbe.probeFile(finalOutput)
            val sizeText = storage.formatBytes(finalOutput.length())
            emit(
                ToolProgress.Done(
                    ToolResult(
                        outputs = listOf(ToolOutputFile(finalOutput, "video/mp4", finalOutput.name)),
                        textOutput = finalProbe.formatSummary(isEnglish),
                        summary = if (isEnglish) {
                            "Exported ${clips.size} clips: ${finalOutput.name} ($sizeText)"
                        } else {
                            "Ekspor ${clips.size} klip selesai: ${finalOutput.name} ($sizeText)"
                        }
                    )
                )
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            emit(ToolProgress.Failed(t.localizedMessage ?: "Timeline export failed"))
        } finally {
            MediaUriUtils.cleanupQuietly(jobDir)
        }
    }.flowOn(Dispatchers.IO)
}
