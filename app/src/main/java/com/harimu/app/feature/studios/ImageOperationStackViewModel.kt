package com.harimu.app.feature.studios

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.harimu.app.AppContainer
import com.harimu.app.R
import com.harimu.app.core.engines.ImageEngine
import com.harimu.app.core.engines.ImageFormatMatrix
import com.harimu.app.core.engines.ImageIO
import com.harimu.app.core.image.ImageOperation
import com.harimu.app.core.image.ImageOperationApplier
import com.harimu.app.core.image.ImageOperationStack
import com.harimu.app.core.image.estimateResultBytes
import com.harimu.app.core.image.resultDimensionsAfter
import com.harimu.app.core.toolapi.ToolOutputFile
import com.harimu.app.core.toolapi.ToolProgress
import com.harimu.app.core.toolapi.ToolResult
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * State layar Tumpukan Operasi (Fase 9).
 *
 * [preview] adalah bitmap pratinjau (sisi terpanjang maks 1080 px) dengan
 * operasi aktif diterapkan — BUKAN gambar palsu. [estimatedSizeText]
 * dihitung dari encode nyata pratinjau yang diskalakan rasio piksel
 * ([estimateResultBytes]) dan SELALU ditampilkan dengan label "Perkiraan";
 * ukuran pasti hanya diketahui setelah ekspor (lihat [export]).
 */
data class ImageOperationStackUiState(
    val sourceUri: Uri? = null,
    val sourceWidth: Int = 0,
    val sourceHeight: Int = 0,
    val stack: ImageOperationStack = ImageOperationStack(),
    val preview: Bitmap? = null,
    val previewWidth: Int = 0,
    val previewHeight: Int = 0,
    /** Teks "Perkiraan: … • W × H" — kosong bila pratinjau belum dihitung. */
    val estimatedSizeText: String = "",
    val isRendering: Boolean = false,
    val isExporting: Boolean = false,
    val exportProgress: ToolProgress? = null,
    val lastMessage: String? = null
) {
    /** Dimensi hasil setelah operasi geometri aktif (dari sumber penuh). */
    val resultDimensions: Pair<Int, Int>
        get() = if (sourceWidth > 0) {
            resultDimensionsAfter(sourceWidth, sourceHeight, stack.applyOrder())
        } else {
            0 to 0
        }
}

/**
 * Tumpukan Operasi (Fase 9) — SATU gambar, urutan operasi yang bisa
 * diurutkan ulang dan dinyalakan/dimatikan per langkah.
 *
 * BUKAN Image Matrix: tidak ada lapisan komposisi, tidak ada kanvas, tidak
 * ada riwayat undo/redo, dan ekspor TIDAK mencatat riwayat (tidak ada id
 * tool untuk alur ini — jangan dikaitkan ke IMG-47).
 */
class ImageOperationStackViewModel(private val container: AppContainer, private val appContext: Context) : ViewModel() {

    private val _state = MutableStateFlow(ImageOperationStackUiState())
    val state: StateFlow<ImageOperationStackUiState> = _state.asStateFlow()

    private var sourceBitmap: Bitmap? = null
    private var retiredPreview: Bitmap? = null
    private var renderJob: Job? = null
    private var exportJob: Job? = null
    private var isEnglish: Boolean = Locale.getDefault().language.equals("en", ignoreCase = true)

    fun setLanguage(english: Boolean) {
        isEnglish = english
    }

    private fun str(resId: Int, vararg args: Any): String {
        val targetLocale = if (isEnglish) Locale.ENGLISH else Locale.forLanguageTag("id")
        val config = Configuration(appContext.resources.configuration).apply { setLocale(targetLocale) }
        val localized = appContext.createConfigurationContext(config)
        return localized.getString(resId, *args)
    }

    fun newOperationId(): String = UUID.randomUUID().toString()

    // ------------------------------------------------------------- source

    fun setSource(uri: Uri) {
        viewModelScope.launch {
            val decoded = withContext(Dispatchers.Default) {
                runCatching { ImageEngine.decodeBitmapSafe(appContext, uri) }.getOrNull()
            } ?: return@launch
            sourceBitmap?.takeIf { !it.isRecycled }?.recycle()
            sourceBitmap = decoded
            _state.update {
                it.copy(
                    sourceUri = uri,
                    sourceWidth = decoded.width,
                    sourceHeight = decoded.height,
                    preview = null,
                    estimatedSizeText = ""
                )
            }
            scheduleRender(0L)
        }
    }

    // ------------------------------------------------------------- stack (sinkron: state langsung berubah)

    fun addOperation(op: ImageOperation) {
        _state.update { it.copy(stack = it.stack.add(op)) }
        scheduleRender()
    }

    fun removeOperation(id: String) {
        _state.update { it.copy(stack = it.stack.remove(id)) }
        scheduleRender()
    }

    fun toggleOperation(id: String) {
        _state.update { it.copy(stack = it.stack.toggle(id)) }
        scheduleRender()
    }

    fun updateOperation(op: ImageOperation) {
        _state.update { it.copy(stack = it.stack.update(op)) }
        scheduleRender()
    }

    fun moveOperation(id: String, delta: Int) {
        _state.update { it.copy(stack = it.stack.move(id, delta)) }
        scheduleRender()
    }

    fun setStackEnabled(enabled: Boolean) {
        _state.update { it.copy(stack = it.stack.copy(stackEnabled = enabled)) }
        scheduleRender()
    }

    fun consumeMessage() {
        _state.update { it.copy(lastMessage = null) }
    }

    fun resetExportProgress() {
        _state.update { it.copy(exportProgress = null) }
    }

    // ------------------------------------------------------------ render

    private fun scheduleRender(debounceMs: Long = RENDER_DEBOUNCE_MS) {
        renderJob?.cancel()
        renderJob = viewModelScope.launch {
            if (debounceMs > 0) delay(debounceMs)
            val snapshot = _state.value
            val source = sourceBitmap?.takeIf { !it.isRecycled } ?: run {
                _state.update { it.copy(isRendering = false) }
                return@launch
            }
            _state.update { it.copy(isRendering = true) }
            val ops = snapshot.stack.applyOrder()
            val format = snapshot.stack.effectiveFormat()
            val quality = snapshot.stack.effectiveQuality()
            val rendered = withContext(Dispatchers.Default) {
                val downscaled = ImageEngine.resizeBitmap(source, 100, PREVIEW_MAX_EDGE)
                val applied = ImageOperationApplier.applyToBitmap(downscaled, ops)
                if (applied !== downscaled) downscaled.recycle()
                val encodedBytes = ImageIO.encodeToBytes(applied, format, quality).size.toLong()
                Triple(applied, encodedBytes, applied.width to applied.height)
            }
            val (bitmap, encodedBytes, dims) = rendered
            val (resultW, resultH) = resultDimensionsAfter(
                snapshot.sourceWidth,
                snapshot.sourceHeight,
                ops
            )
            val estimated = estimateResultBytes(
                encodedBytes,
                (dims.first * dims.second).toLong(),
                (resultW * resultH).toLong()
            )
            val previous = _state.value.preview
            retiredPreview?.takeIf { !it.isRecycled && it !== bitmap && it !== previous }?.recycle()
            retiredPreview = previous?.takeIf { it !== bitmap }
            _state.update {
                it.copy(
                    preview = bitmap,
                    previewWidth = dims.first,
                    previewHeight = dims.second,
                    estimatedSizeText = str(
                        R.string.op_stack_estimate,
                        container.storage.formatBytes(estimated)
                    ) + " • " + str(R.string.op_stack_dimensions, resultW, resultH),
                    isRendering = false
                )
            }
        }
    }

    // ------------------------------------------------------------ export

    fun cancelExport() {
        val job = exportJob ?: return
        exportJob = null
        job.cancel()
        _state.update {
            it.copy(
                isExporting = false,
                exportProgress = ToolProgress.Failed(str(R.string.op_stack_msg_export_cancelled))
            )
        }
    }

    /**
     * Ekspor hasil tumpukan pada resolusi penuh. TIDAK mencatat riwayat
     * (tidak ada id tool untuk alur ini). Ukuran berkas di pesan selesai
     * adalah ukuran nyata berkas yang ditulis.
     */
    fun export(format: String = "JPG", quality: Int = 85, onDone: (java.io.File?, String) -> Unit = { _, _ -> }) {
        val snapshot = _state.value
        val source = sourceBitmap?.takeIf { !it.isRecycled }
        if (source == null) {
            val msg = str(R.string.op_stack_msg_export_need_image)
            _state.update { it.copy(exportProgress = ToolProgress.Failed(msg)) }
            onDone(null, msg)
            return
        }
        if (snapshot.isExporting) return

        _state.update {
            it.copy(
                isExporting = true,
                exportProgress = ToolProgress.Running(20, str(R.string.op_stack_msg_export_rendering))
            )
        }

        exportJob = viewModelScope.launch {
            val entry = runCatching { ImageFormatMatrix.requireEncodable(format) }
                .getOrElse { ImageFormatMatrix.requireEncodable("PNG") }
            val ops = snapshot.stack.applyOrder()
            var resultBitmap: Bitmap? = null
            try {
                resultBitmap = withContext(Dispatchers.Default) {
                    ImageOperationApplier.applyToBitmap(source, ops)
                }
                _state.update {
                    it.copy(
                        exportProgress = ToolProgress.Running(
                            75,
                            str(R.string.op_stack_msg_export_saving, entry.id)
                        )
                    )
                }
                val dest = container.storage.createOutputFile(
                    "STACK",
                    ImageFormatMatrix.extensionFor(entry.id)
                )
                val mime = ImageFormatMatrix.mimeTypeFor(entry.id)
                val encoded = resultBitmap
                withContext(Dispatchers.IO) { ImageIO.encode(encoded, dest, entry.id, quality) }
                if (encoded !== source) encoded.recycle()
                resultBitmap = null
                val formattedSize = container.storage.formatBytes(dest.length())
                val summary = str(R.string.op_stack_export_done, dest.name, formattedSize)
                val outputFile = ToolOutputFile(dest, mime, dest.name)
                _state.update {
                    it.copy(
                        isExporting = false,
                        exportProgress = ToolProgress.Done(
                            ToolResult(outputs = listOf(outputFile), summary = summary)
                        ),
                        lastMessage = summary
                    )
                }
                onDone(dest, summary)
            } catch (c: CancellationException) {
                _state.update { it.copy(isExporting = false) }
                throw c
            } catch (error: Throwable) {
                val message = error.localizedMessage ?: str(R.string.op_stack_export_failed)
                _state.update {
                    it.copy(isExporting = false, exportProgress = ToolProgress.Failed(message))
                }
                onDone(null, message)
            } finally {
                if (resultBitmap != null && !resultBitmap.isRecycled && resultBitmap !== source) {
                    resultBitmap.recycle()
                }
                exportJob = null
            }
        }
    }

    override fun onCleared() {
        renderJob?.cancel()
        exportJob?.cancel()
        sourceBitmap?.takeIf { !it.isRecycled }?.recycle()
        sourceBitmap = null
        retiredPreview?.takeIf { !it.isRecycled }?.recycle()
        retiredPreview = null
        _state.value.preview?.takeIf { !it.isRecycled }?.recycle()
        super.onCleared()
    }

    class Factory(private val container: AppContainer, private val appContext: Context) :
        ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(ImageOperationStackViewModel::class.java)) {
                return ImageOperationStackViewModel(container, appContext) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }

    companion object {
        /** Sisi terpanjang pratinjau (rencana §2.9: pratinjau kecil, tanpa bitmap penuh di memori). */
        const val PREVIEW_MAX_EDGE = 1080

        /** Debounce recompute pratinjau (rencana §2.9: ±300 ms). */
        const val RENDER_DEBOUNCE_MS = 300L
    }
}
