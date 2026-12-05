package com.harimu.app.feature.tools

import android.graphics.Bitmap
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.FaceRetouchingNatural
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Spellcheck
import androidx.compose.material.icons.filled.Star
import com.harimu.app.core.ai.AiClient
import com.harimu.app.core.ai.AiException
import com.harimu.app.core.ai.AiMessage
import com.harimu.app.core.ai.COUNTRY_DEFAULT_CODE
import com.harimu.app.core.ai.COUNTRY_INDICATORS
import com.harimu.app.core.ai.COUNTRY_INDICATOR_OPTIONS
import com.harimu.app.core.ai.COUNTRY_MAX_YEARS
import com.harimu.app.core.ai.CountryDataFormatter
import com.harimu.app.core.ai.FrankfurterHistoryJson
import com.harimu.app.core.ai.GRAMMAR_DEFAULT_LANGUAGE
import com.harimu.app.core.ai.GRAMMAR_MAX_TOTAL_CHARS
import com.harimu.app.core.ai.GRAMMAR_SUPPORTED_LANGUAGES
import com.harimu.app.core.ai.GatewayCountryDataApi
import com.harimu.app.core.ai.GatewayGrammarCheckApi
import com.harimu.app.core.ai.GatewayMusicSearchApi
import com.harimu.app.core.ai.GeocodeRepository
import com.harimu.app.core.ai.HttpCurrencyApiDirectApi
import com.harimu.app.core.ai.HttpDirectDictionaryApi
import com.harimu.app.core.ai.HttpDirectItunesApi
import com.harimu.app.core.ai.HttpDirectLanguageToolApi
import com.harimu.app.core.ai.HttpDirectWorldBankApi
import com.harimu.app.core.ai.HttpFrankfurterDirectApi
import com.harimu.app.core.ai.HttpFrankfurterHistoryApi
import com.harimu.app.core.ai.HttpWiktionaryDirectApi
import com.harimu.app.core.ai.MUSIC_DEFAULT_COUNTRY
import com.harimu.app.core.ai.MUSIC_MAX_RESULTS
import com.harimu.app.core.ai.MUSIC_SUPPORTED_COUNTRIES
import com.harimu.app.core.ai.MusicMatchScorer
import com.harimu.app.core.ai.RateHistoryPoint
import com.harimu.app.core.ai.rateHistoryWindow
import com.harimu.app.core.engines.ImageIO
import com.harimu.app.core.media.AudioToolMath
import com.harimu.app.core.media.Id3Metadata
import com.harimu.app.core.media.Id3TagHelper
import com.harimu.app.core.media.MediaJob
import com.harimu.app.core.media.MediaUriUtils
import com.harimu.app.core.network.ApiErrorKind
import com.harimu.app.core.network.CacheOutcome
import com.harimu.app.core.network.CacheTtlClass
import com.harimu.app.core.network.FallbackStep
import com.harimu.app.core.network.HarimuHttp
import com.harimu.app.core.network.ProviderChain
import com.harimu.app.core.toolapi.ChartPoint
import com.harimu.app.core.toolapi.InputSpec
import com.harimu.app.core.toolapi.Tool
import com.harimu.app.core.toolapi.ToolContext
import com.harimu.app.core.toolapi.ToolGroup
import com.harimu.app.core.toolapi.ToolInput
import com.harimu.app.core.toolapi.ToolOutputFile
import com.harimu.app.core.toolapi.ToolParam
import com.harimu.app.core.toolapi.ToolProgress
import com.harimu.app.core.toolapi.ToolResult
import java.io.File
import java.time.LocalDate
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

/**
 * Tool AI berbasis cloud (CL) FASE 11: CORE-02/03(tambahan)/04, IMG-13..18, IMG-20, IMG-21.
 *
 * Semua tool ini **butuh AI Gateway + kunci provider di Worker**. Bila gateway belum diatur atau
 * provider belum punya kunci, tool gagal dengan pesan yang jelas — tidak pernah mengembalikan
 * gambar/naskah palsu. Bila Worker berjalan pada PROVIDER_MODE=mock, hasil mock ditandai di
 * ringkasan ("MOCK") supaya tidak bisa diklaim sebagai keluaran model sungguhan.
 */
fun aiCloudTools(): List<Tool> = listOf(
    videoGenTool(),
    analyzeImagesTool(),
    imageGeneratorTool(),
    chatTool(),
    translateTool(),
    weatherTool(),
    cloudImageTool(
        id = "IMG-13",
        op = "remove",
        icon = Icons.Filled.RemoveCircleOutline,
        titleId = "Penghapus Objek AI",
        titleEn = "AI Object Remover",
        descId = "Hapus objek yang ditandai lewat prompt (butuh gateway AI).",
        descEn = "Remove a described object through the AI gateway.",
        promptParam = "object",
        promptLabelId = "Objek yang dihapus",
        promptLabelEn = "Object to remove",
        promptDefault = "orang di latar belakang"
    ),
    cloudImageTool(
        id = "IMG-14",
        op = "restore",
        icon = Icons.Filled.AutoAwesome,
        titleId = "Penajam Foto AI",
        titleEn = "AI Photo Enhancer",
        descId = "Perbaiki detail, noise dan pencahayaan lewat model di gateway.",
        descEn = "Improve detail, noise and lighting with a gateway model.",
        promptParam = "instruction",
        promptLabelId = "Instruksi perbaikan",
        promptLabelEn = "Enhancement instruction",
        promptDefault = "pertajam detail dan perbaiki pencahayaan"
    ),
    cloudImageTool(
        id = "IMG-15",
        op = "restore",
        icon = Icons.Filled.FaceRetouchingNatural,
        titleId = "Restorasi Wajah AI",
        titleEn = "AI Face Restorer",
        descId = "Pulihkan wajah buram pada foto lama (butuh gateway AI).",
        descEn = "Restore blurry faces in old photos (requires the AI gateway).",
        promptParam = "instruction",
        promptLabelId = "Instruksi",
        promptLabelEn = "Instruction",
        promptDefault = "pulihkan wajah yang buram dan rusak, pertahankan identitas"
    ),
    cloudImageTool(
        id = "IMG-16",
        op = "style",
        icon = Icons.Filled.Brush,
        titleId = "Transfer Gaya AI",
        titleEn = "AI Style Transfer",
        descId = "Ubah gaya foto mengikuti gaya seni pilihan.",
        descEn = "Restyle a photo into a chosen art style.",
        promptParam = "style",
        promptLabelId = "Gaya",
        promptLabelEn = "Style",
        promptDefault = "lukisan cat air lembut",
        extraParam = ToolParam.DropdownParam(
            "stylePreset",
            "Preset Gaya",
            "Style Preset",
            listOf("Cat air", "Komik", "Cyberpunk", "Film 35mm", "Pastel"),
            "Cat air"
        )
    ),
    cloudImageTool(
        id = "IMG-17",
        op = "colorize",
        icon = Icons.Filled.Palette,
        titleId = "Pewarnaan Foto AI",
        titleEn = "AI Image Colorizer",
        descId = "Beri warna pada foto hitam-putih (butuh gateway AI).",
        descEn = "Add color to black-and-white photos (requires the AI gateway).",
        promptParam = "instruction",
        promptLabelId = "Catatan warna",
        promptLabelEn = "Color note",
        promptDefault = "warna natural, kulit hangat, langit biru"
    ),
    cloudImageTool(
        id = "IMG-18",
        op = "sky",
        icon = Icons.Filled.Landscape,
        titleId = "Ganti Langit AI",
        titleEn = "AI Sky Replacement",
        descId = "Ganti langit dengan deskripsi baru, menyatu dengan tepi objek.",
        descEn = "Replace the sky from a description, blended into the scene.",
        promptParam = "sky",
        promptLabelId = "Deskripsi langit",
        promptLabelEn = "Sky description",
        promptDefault = "senja oranye dengan awan tipis"
    ),
    cloudImageTool(
        id = "IMG-20",
        op = "cartoon",
        icon = Icons.Filled.Star,
        titleId = "Kartunisasi AI",
        titleEn = "AI Cartoonizer",
        descId = "Ubah foto menjadi ilustrasi kartun (butuh gateway AI).",
        descEn = "Turn a photo into a cartoon illustration (requires the gateway).",
        promptParam = "instruction",
        promptLabelId = "Gaya kartun",
        promptLabelEn = "Cartoon style",
        promptDefault = "kartun modern garis tebal, warna cerah"
    )
)

// ------------------------------------------------------------------ helper

private fun ToolContext.aiOrFail(): AiClient = ai ?: throw AiException(
    "ai_not_configured",
    "Klien AI tidak tersedia pada konteks tool ini"
)

private suspend fun ensureConsent(client: AiClient, isEnglish: Boolean) {
    if (!client.hasUploadConsent()) {
        throw AiException(
            "upload_consent_required",
            if (isEnglish) {
                "First cloud upload needs confirmation: open the tool again and tap “Allow upload”."
            } else {
                "Unggahan cloud pertama butuh konfirmasi: buka tool lagi dan tekan “Izinkan unggah”."
            }
        )
    }
}

private fun cloudBinarySummary(label: String, binary: com.harimu.app.core.ai.AiBinary, size: String): String =
    if (binary.mock) {
        "$label — hasil MOCK (provider mock / tanpa kunci), bukan model sungguhan"
    } else {
        "$label — $size"
    }

private suspend fun prepareImageBytes(
    ctx: ToolContext,
    uri: android.net.Uri,
    maxDim: Int = 2048
): Pair<ByteArray, String> {
    val bitmap = ImageIO.decodePreview(ctx.appContext, uri, maxDim)
    val bytes = withContext(Dispatchers.Default) { ImageIO.encodeToBytes(bitmap, "JPG", 92) }
    bitmap.recycle()
    return bytes to "image/jpeg"
}

private fun ToolContext.saveImage(bytes: ByteArray, tag: String): File {
    val file = storage.createOutputFile(tag, "png")
    file.writeBytes(bytes)
    return file
}

// ---------------------------------------------------------------- CORE-02

private fun videoGenTool(): Tool = object : Tool {
    override val id = "CORE-02"
    override val group = ToolGroup.CORE
    override val engineLabel = "CL"
    override val icon = Icons.Filled.MovieCreation
    override val inputSpec = InputSpec.TextInput(
        hintId = "Contoh: ombak memecah di pantai berbatu saat matahari terbenam, gerak lambat...",
        hintEn = "Example: waves crashing on a rocky beach at sunset, slow motion...",
        sample = "Ombak memecah di pantai berbatu saat matahari terbenam, gerak lambat."
    )
    override val requiresNetwork = true
    override val params = listOf(
        ToolParam.SliderParam("durationSec", "Durasi (detik)", "Duration (sec)", 1f, 10f, 4f, 1f, "s"),
        ToolParam.DropdownParam("aspect", "Rasio", "Aspect Ratio", listOf("16:9", "9:16", "1:1"), "16:9")
    )

    override fun title(isEnglish: Boolean) = if (isEnglish) "Prompt Video Gen" else "Buat Video dari Prompt"
    override fun description(isEnglish: Boolean) = if (isEnglish) {
        "Generate a video clip through the AI gateway: job → polling → short-lived download URL."
    } else {
        "Buat klip video lewat AI Gateway: job → polling → URL unduhan berumur pendek."
    }

    override suspend fun run(ctx: ToolContext, input: ToolInput): Flow<ToolProgress> = flow {
        val client = ctx.aiOrFail()
        ensureConsent(client, ctx.isEnglish)
        val prompt = input.textInput.trim()
        require(prompt.isNotEmpty()) { "Tulis prompt video dulu" }
        val duration = input.getFloat("durationSec", 4f).toInt()
        val aspect = input.getString("aspect", "16:9")
        emit(ToolProgress.Running(5, "Mengirim job video ke gateway…"))
        val job = client.startVideoJob(prompt, duration, aspect)
        if (job.mock) {
            emit(ToolProgress.Running(10, "Gateway dalam mode MOCK — hasil video tidak nyata"))
        }
        val maxAttempts = 60
        var attempt = 0
        var status = client.pollVideoJob(job.jobId)
        while (!status.isDone && !status.isFailed && attempt < maxAttempts) {
            currentCoroutineContext().ensureActive()
            emit(
                ToolProgress.Running(
                    (10 + attempt.coerceAtMost(45)).coerceAtMost(85),
                    "Merender video… ${status.progress}% (polling ${attempt + 1})"
                )
            )
            delay((job.pollAfterSec.coerceIn(2, 15) * 1000).toLong())
            status = client.pollVideoJob(job.jobId)
            attempt += 1
        }
        if (status.isFailed) {
            throw IllegalStateException(status.error ?: "Generasi video gagal di provider")
        }
        val downloadUrl = status.downloadUrl
            ?: throw IllegalStateException("Job selesai tanpa URL unduhan")
        emit(ToolProgress.Running(88, "Mengunduh hasil video…"))
        val dest = ctx.storage.createOutputFile("AIVID", (status.mime ?: "video/mp4").substringAfter('/'))
        client.download(downloadUrl, dest) { _, _ -> }
        emit(
            ToolProgress.Done(
                ToolResult(
                    outputs = listOf(ToolOutputFile(dest, status.mime ?: "video/mp4", dest.name)),
                    summary = if (status.mock) {
                        "Video MOCK ${ctx.storage.formatBytes(
                            dest.length()
                        )} — tidak dapat diputar, bukan keluaran model"
                    } else {
                        "Video ${duration}s • ${ctx.storage.formatBytes(dest.length())}"
                    }
                )
            )
        )
    }.flowOn(Dispatchers.IO)
}

// ---------------------------------------------------------------- CORE-04

private fun analyzeImagesTool(): Tool = object : Tool {
    override val id = "CORE-04"
    override val group = ToolGroup.CORE
    override val engineLabel = "CL"
    override val icon = Icons.Filled.ImageSearch
    override val inputSpec = InputSpec.MultipleImages
    override val requiresNetwork = true
    override val params = listOf(
        ToolParam.TextParam(
            "question",
            "Pertanyaan",
            "Question",
            "Jelaskan isi gambar ini dan sebutkan teks yang terlihat"
        ),
        ToolParam.DropdownParam("detail", "Kedalaman Jawaban", "Answer Depth", listOf("Ringkas", "Detail"), "Ringkas")
    )

    override fun title(isEnglish: Boolean) = if (isEnglish) "Analyze Images" else "Analisis Gambar"
    override fun description(isEnglish: Boolean) = if (isEnglish) {
        "Ask questions about photos through the AI gateway's vision model."
    } else {
        "Tanyakan isi foto lewat model vision di AI Gateway."
    }

    override suspend fun run(ctx: ToolContext, input: ToolInput): Flow<ToolProgress> = flow {
        val client = ctx.aiOrFail()
        ensureConsent(client, ctx.isEnglish)
        require(input.uris.isNotEmpty()) { "Pilih minimal 1 gambar" }
        val question = input.getString("question", "").ifBlank { "Jelaskan isi gambar ini" }
        val detailed = input.getString("detail", "Ringkas") == "Detail"
        val finalQuestion = if (detailed) "$question Jawab detail dan terstruktur." else question
        val report = StringBuilder()
        var mock = false
        input.uris.forEachIndexed { index, uri ->
            currentCoroutineContext().ensureActive()
            emit(
                ToolProgress.Running(
                    (index * 100 / input.uris.size).coerceIn(5, 95),
                    "Menganalisis gambar ${index + 1}/${input.uris.size}…"
                )
            )
            val (bytes, mime) = prepareImageBytes(ctx, uri)
            val result = client.analyzeImage(bytes, mime, finalQuestion) { _, _ -> }
            mock = mock || result.mock
            report.append("Gambar ${index + 1}:\n").append(result.text.trim()).append("\n\n")
        }
        val dest = ctx.storage.createOutputFile("AI_ANALYZE", "txt")
        dest.writeText(report.toString().trim())
        emit(
            ToolProgress.Done(
                ToolResult(
                    outputs = listOf(ToolOutputFile(dest, "text/plain", dest.name)),
                    textOutput = report.toString().trim(),
                    summary = (if (mock) "Analisis MOCK (tanpa model) " else "Analisis selesai ") +
                        "${input.uris.size} gambar • ${ctx.storage.formatBytes(dest.length())}"
                )
            )
        )
    }.flowOn(Dispatchers.IO)
}

// ---------------------------------------------------------------- IMG-21

private fun imageGeneratorTool(): Tool = object : Tool {
    override val id = "IMG-21"
    override val group = ToolGroup.IMAGE
    override val engineLabel = "CL"
    override val icon = Icons.Filled.Cloud
    override val inputSpec = InputSpec.TextInput(
        hintId = "Contoh: kucing oren duduk di jendela, cahaya pagi, foto realistis...",
        hintEn = "Example: orange cat on a windowsill, morning light, photorealistic...",
        sample = "Kucing oren duduk di ambang jendela, cahaya pagi hangat, foto realistis."
    )
    override val requiresNetwork = true
    override val params = listOf(
        ToolParam.DropdownParam(
            "size",
            "Ukuran",
            "Size",
            listOf("1024x1024", "1024x1536", "1536x1024", "512x512"),
            "1024x1024"
        ),
        ToolParam.DropdownParam(
            "style",
            "Gaya",
            "Style",
            listOf("Fotorealistis", "Ilustrasi", "3D Render"),
            "Fotorealistis"
        )
    )

    override fun title(isEnglish: Boolean) = if (isEnglish) "AI Image Generator" else "Generator Gambar AI"
    override fun description(isEnglish: Boolean) = if (isEnglish) {
        "Create an image from a text prompt through the AI gateway."
    } else {
        "Buat gambar dari prompt teks lewat AI Gateway."
    }

    override suspend fun run(ctx: ToolContext, input: ToolInput): Flow<ToolProgress> = flow {
        val client = ctx.aiOrFail()
        ensureConsent(client, ctx.isEnglish)
        val prompt = input.textInput.trim()
        require(prompt.isNotEmpty()) { "Tulis prompt gambar dulu" }
        val style = input.getString("style", "Fotorealistis")
        val finalPrompt = when (style) {
            "Ilustrasi" -> "$prompt, gaya ilustrasi digital"
            "3D Render" -> "$prompt, render 3D halus"
            else -> prompt
        }
        emit(ToolProgress.Running(20, "Meminta gambar ke gateway…"))
        val binary = client.generateImage(finalPrompt, input.getString("size", "1024x1024"))
        emit(ToolProgress.Running(85, "Menyimpan gambar…"))
        val ext = if (binary.mime.contains("jpeg")) "jpg" else "png"
        val dest = ctx.storage.createOutputFile("AI_IMG", ext)
        dest.writeBytes(binary.bytes)
        val bitmap =
            withContext(Dispatchers.IO) {
                runCatching { ImageIO.decodePreview(ctx.appContext, android.net.Uri.fromFile(dest), 2048) }.getOrNull()
            }
        val size = bitmap?.let { "${it.width}×${it.height}" } ?: "ukuran tidak terbaca"
        bitmap?.recycle()
        emit(
            ToolProgress.Done(
                ToolResult(
                    outputs = listOf(ToolOutputFile(dest, binary.mime, dest.name)),
                    summary = cloudBinarySummary("Gambar dari prompt", binary, size) +
                        " • ${ctx.storage.formatBytes(dest.length())}"
                )
            )
        )
    }.flowOn(Dispatchers.IO)
}

// ---------------------------------------------------------------- CORE-10 (AI Chat)
// Catatan Fase 15: ID lama CORE-05 bertabrakan dengan Screen Recorder sehingga tool ini
// dibuang diam-diam oleh `distinctBy` di ToolRegistry. ID baru wajib unik.

private fun chatTool(): Tool = object : Tool {
    override val id = "CORE-10"
    override val group = ToolGroup.CORE
    override val engineLabel = "CL"
    override val icon = Icons.Filled.AutoAwesome
    override val inputSpec = InputSpec.TextInput(
        hintId = "Contoh: Jelaskan tentang Pulau Komodo dalam tiga kalimat...",
        hintEn = "Example: Explain Komodo Island in three sentences...",
        sample = "Jelaskan tentang Pulau Komodo dalam tiga kalimat."
    )
    override val requiresNetwork = true
    override val params = listOf(
        ToolParam.DropdownParam(
            "temperature",
            "Kreativitas",
            "Temperature",
            listOf("0.3", "0.7", "1.0"),
            "0.7"
        ),
        ToolParam.SliderParam("maxTokens", "Maks Token", "Max Tokens", 64f, 4096f, 512f, 64f, "token")
    )

    override fun title(isEnglish: Boolean) = if (isEnglish) "AI Chat" else "Obrolan AI"
    override fun description(isEnglish: Boolean) = if (isEnglish) {
        "Chat with an AI model through the gateway (Cloudflare Workers AI with external fallback)."
    } else {
        "Obrolan dengan model AI lewat gateway (Cloudflare Workers AI dengan fallback eksternal)."
    }

    override suspend fun run(ctx: ToolContext, input: ToolInput): Flow<ToolProgress> = flow {
        val client = ctx.aiOrFail()
        ensureConsent(client, ctx.isEnglish)
        val message = input.textInput.trim()
        require(message.isNotEmpty()) { "Tulis pesan dulu" }
        val temperature = input.getString("temperature", "0.7").toDoubleOrNull() ?: 0.7
        val maxTokens = input.getFloat("maxTokens", 512f).toInt()
        emit(ToolProgress.Running(20, "Mengirim pesan ke gateway…"))
        val messages = listOf(AiMessage("user", message))
        val result = client.chat(messages, maxTokens = maxTokens, temperature = temperature)
        val dest = ctx.storage.createOutputFile("AI_CHAT", "txt")
        dest.writeText(result.text.trim())
        emit(
            ToolProgress.Done(
                ToolResult(
                    outputs = listOf(ToolOutputFile(dest, "text/plain", dest.name)),
                    textOutput = result.text.trim(),
                    summary = if (result.mock) {
                        "Balasan MOCK (tanpa model sungguhan)"
                    } else {
                        "Balasan AI • sisa kuota: ${result.quotaRemaining ?: 0}"
                    }
                )
            )
        )
    }.flowOn(Dispatchers.IO)
}

// ---------------------------------------------------------------- CORE-11 (AI Translate)

private fun translateTool(): Tool = object : Tool {
    override val id = "CORE-11"
    override val group = ToolGroup.CORE
    override val engineLabel = "CL"
    override val icon = Icons.Filled.Colorize
    override val inputSpec = InputSpec.TextInput(
        hintId = "Contoh: Selamat pagi, apa kabar?",
        hintEn = "Example: Good morning, how are you?",
        sample = "Selamat pagi, apa kabar?"
    )
    override val requiresNetwork = true
    override val params = listOf(
        ToolParam.DropdownParam(
            "targetLang",
            "Bahasa Target",
            "Target Language",
            listOf("id", "en", "ja", "ko", "zh", "ar", "es", "fr", "de", "pt", "it", "ru", "th", "vi", "ms"),
            "id"
        ),
        ToolParam.DropdownParam(
            "sourceLang",
            "Bahasa Sumber (kosongkan = otomatis)",
            "Source Language (empty = auto)",
            listOf("", "id", "en", "ja", "ko", "zh", "ar", "es", "fr", "de", "pt", "it", "ru", "th", "vi", "ms"),
            ""
        )
    )

    override fun title(isEnglish: Boolean) = if (isEnglish) "AI Translate" else "Terjemah AI"
    override fun description(isEnglish: Boolean) = if (isEnglish) {
        "Translate text through the gateway (LibreTranslate / Open-Meteo family)."
    } else {
        "Terjemahkan teks lewat gateway (LibreTranslate)."
    }

    override suspend fun run(ctx: ToolContext, input: ToolInput): Flow<ToolProgress> = flow {
        val client = ctx.aiOrFail()
        ensureConsent(client, ctx.isEnglish)
        val text = input.textInput.trim()
        require(text.isNotEmpty()) { "Tulis teks yang ingin diterjemahkan dulu" }
        val targetLang = input.getString("targetLang", "id")
        val sourceLang = input.getString("sourceLang", "").takeIf { it.isNotBlank() }
        emit(ToolProgress.Running(20, "Mengirim teks ke gateway…"))
        val result = client.translate(text, targetLang = targetLang, sourceLang = sourceLang)
        val dest = ctx.storage.createOutputFile("AI_TRANSLATE", "txt")
        dest.writeText(result.text.trim())
        emit(
            ToolProgress.Done(
                ToolResult(
                    outputs = listOf(ToolOutputFile(dest, "text/plain", dest.name)),
                    textOutput = result.text.trim(),
                    summary = if (result.mock) {
                        "Terjemahan MOCK (tanpa model sungguhan)"
                    } else {
                        "Terjemahan ke $targetLang • sisa kuota: ${result.quotaRemaining ?: 0}"
                    }
                )
            )
        )
    }.flowOn(Dispatchers.IO)
}

// ---------------------------------------------------------------- CORE-12 (AI Weather)

private val COORDINATE_INPUT = Regex("^\\s*(-?\\d+(?:\\.\\d+)?)\\s*,\\s*(-?\\d+(?:\\.\\d+)?)\\s*$")

private fun weatherTool(): Tool = object : Tool {
    override val id = "CORE-12"
    override val group = ToolGroup.CORE
    override val engineLabel = "CL"
    override val icon = Icons.Filled.Landscape
    override val inputSpec = InputSpec.TextInput(
        hintId = "Nama kota atau koordinat, contoh: Jakarta",
        hintEn = "City name or coordinates, e.g. Jakarta",
        sample = "Jakarta"
    )
    override val requiresNetwork = true
    override val params: List<ToolParam> = emptyList()

    override fun title(isEnglish: Boolean) = if (isEnglish) "AI Weather" else "Cuaca AI"
    override fun description(isEnglish: Boolean) = if (isEnglish) {
        "Current weather through the gateway (Open-Meteo). Enter a city name or latitude,longitude; the gateway geocodes the name."
    } else {
        "Cuaca terkini lewat gateway (Open-Meteo). Masukkan nama kota atau latitude,longitude; gateway yang melakukan geocoding."
    }

    override suspend fun run(ctx: ToolContext, input: ToolInput): Flow<ToolProgress> = flow {
        val client = ctx.aiOrFail()
        ensureConsent(client, ctx.isEnglish)
        val raw = input.textInput.trim()
        require(raw.isNotEmpty()) {
            if (ctx.isEnglish) {
                "Enter a city name or " +
                    "latitude,longitude"
            } else {
                "Masukkan nama kota atau latitude,longitude"
            }
        }
        val coordinates = COORDINATE_INPUT.find(raw)
        var geocodedViaFallback = false
        val result = if (coordinates != null) {
            val lat = coordinates.groupValues[1].toDoubleOrNull()
                ?: throw IllegalArgumentException("Latitude tidak valid")
            val lon = coordinates.groupValues[2].toDoubleOrNull()
                ?: throw IllegalArgumentException("Longitude tidak valid")
            emit(ToolProgress.Running(20, "Mengambil data cuaca ke gateway…"))
            client.weather(lat, lon)
        } else {
            emit(ToolProgress.Running(20, "Mencari lokasi \"$raw\" lalu mengambil cuaca…"))
            try {
                client.weatherAtPlace(raw)
            } catch (error: Throwable) {
                // E-08: geocoding gateway gagal (tempat tak ditemukan / error
                // sementara) → geocode via Nominatim, lalu cuaca via gateway.
                // Tidak berlaku bila gateway belum dikonfigurasi / tidak sah /
                // payload terlalu besar — cuaca tetap butuh gateway
                // (E-16, K1-held), jadi error asli diteruskan.
                val kind = ProviderChain.kindOf(error)
                if (kind == ApiErrorKind.NOT_CONFIGURED ||
                    kind == ApiErrorKind.UNAUTHORIZED ||
                    kind == ApiErrorKind.PAYLOAD_TOO_LARGE
                ) {
                    throw error
                }
                val geocoded = GeocodeRepository(
                    aiClient = client,
                    health = ctx.providerHealth,
                    settings = ctx.settings
                ).geocode(raw, if (ctx.isEnglish) "en" else "id")
                    .getOrElse { throw error }
                geocodedViaFallback = true
                client.weather(geocoded.latitude, geocoded.longitude)
            }
        }
        val text = buildString {
            append("Cuaca di ${result.location}: ${result.temperature}°C, ${result.condition}")
            if (geocodedViaFallback) {
                append("\nGeocode: Nominatim (OpenStreetMap)")
            }
        }
        val dest = ctx.storage.createOutputFile("AI_WEATHER", "txt")
        dest.writeText(text)
        emit(
            ToolProgress.Done(
                ToolResult(
                    outputs = listOf(ToolOutputFile(dest, "text/plain", dest.name)),
                    textOutput = text,
                    summary = if (result.mock) {
                        "Cuaca MOCK (tanpa model sungguhan)"
                    } else {
                        "Cuaca ${result.location} • ${result.temperature}°C • sisa kuota: ${result.quotaRemaining ?: 0}"
                    }
                )
            )
        )
    }.flowOn(Dispatchers.IO)
}

// ------------------------------------------- CORE-13 & CORE-14 (utilitas data publik)

/** Mata uang yang didukung dropdown. Frankfurter memakai kode ISO-4217. */
private val CURRENCY_CODES = listOf("IDR", "USD", "EUR", "SGD", "MYR", "JPY", "GBP", "AUD", "CNY", "SAR")

private fun formatRate(rate: Double): String = when {
    rate >= 100 -> String.format(Locale.US, "%.2f", rate)
    rate >= 1 -> String.format(Locale.US, "%.4f", rate)
    else -> String.format(Locale.US, "%.6f", rate)
}

private fun exchangeRateTool(): Tool = object : Tool {
    override val id = "CORE-13"
    override val group = ToolGroup.CORE
    override val engineLabel = "CL"
    override val icon = Icons.Filled.CurrencyExchange
    override val inputSpec = InputSpec.TextInput(
        hintId = "Jumlah, contoh: 100",
        hintEn = "Amount, e.g. 100",
        sample = "100"
    )
    override val requiresNetwork = true
    override val params = listOf(
        ToolParam.DropdownParam("base", "Dari", "From", CURRENCY_CODES, "IDR"),
        ToolParam.DropdownParam("target", "Ke", "To", CURRENCY_CODES, "USD"),
        // B-01: rentang riwayat kurs (hari kalender; ECB hanya hari kerja).
        ToolParam.DropdownParam("range", "Riwayat (hari)", "History (days)", listOf("7", "30"), "7")
    )

    override fun title(isEnglish: Boolean) = if (isEnglish) "Currency Converter" else "Konversi Mata Uang"
    override fun description(isEnglish: Boolean) = if (isEnglish) {
        "Reference exchange rates (Frankfurter / central banks) through the gateway. Daily reference rates, not live quotes. Works without a gateway (direct fallback)."
    } else {
        "Kurs referensi (Frankfurter / bank sentral) lewat gateway. Kurs harian, bukan kuotasi langsung. Tetap berfungsi tanpa gateway (fallback langsung)."
    }

    override suspend fun run(ctx: ToolContext, input: ToolInput): Flow<ToolProgress> = flow {
        val amount = input.textInput.trim().ifBlank { "1" }.replace(",", ".").toDoubleOrNull()
            ?: throw IllegalArgumentException(
                if (ctx.isEnglish) "Amount must be a number, e.g. 100" else "Jumlah harus berupa angka, contoh: 100"
            )
        require(amount > 0) {
            if (ctx.isEnglish) "Amount must be greater than zero" else "Jumlah harus lebih dari nol"
        }
        val base = input.getString("base", "IDR")
        val target = input.getString("target", "USD")
        require(base != target) {
            if (ctx.isEnglish) {
                "Pick a target currency different from the " +
                    "source"
            } else {
                "Pilih mata uang tujuan yang berbeda dari sumber"
            }
        }
        emit(ToolProgress.Running(20, "Mengambil kurs $base → $target…"))
        // Rantai fallback (E-01/E-02, C-06): gateway → Frankfurter langsung
        // → Currency-api langsung. `NOT_CONFIGURED` (gateway belum diatur)
        // JUGA dapat di-fallback di sini (C-03 + arsitektur §6.3) — tool
        // tetap berfungsi tanpa gateway. Penolakan consent gateway juga
        // jatuh ke langsung (bukan cloud). Override provider (F-11, C-12)
        // dari Settings memaksa satu langkah saja.
        val outcome = ProviderChain.run(
            functionId = "CORE-13",
            steps = ProviderChain.applyOverride(
                listOf(
                    FallbackStep("gateway-rates", "AI Gateway") {
                        val client = ctx.aiOrFail()
                        ensureConsent(client, ctx.isEnglish)
                        client.exchangeRates(base, listOf(target))
                    },
                    FallbackStep(
                        HttpFrankfurterDirectApi.PROVIDER_ID,
                        "Frankfurter langsung"
                    ) {
                        HttpFrankfurterDirectApi().exchangeRates(base, listOf(target))
                    },
                    FallbackStep(
                        HttpCurrencyApiDirectApi.PROVIDER_ID,
                        "Currency-api langsung"
                    ) {
                        HttpCurrencyApiDirectApi().exchangeRates(base, listOf(target))
                    }
                ),
                ctx.settings?.providerOverride("CORE-13").orEmpty()
            ),
            health = ctx.providerHealth,
            allowNotConfiguredFallback = true
        ).getOrThrow()
        val result = outcome.value
        val rate = result.rates[target]
            ?: throw IllegalStateException(
                if (ctx.isEnglish) {
                    "The gateway returned no rate for " +
                        "$target"
                } else {
                    "Gateway tidak mengembalikan kurs untuk $target"
                }
            )
        val converted = amount * rate
        // B-01: riwayat kurs dari Frankfurter v2 langsung (ECB-only, sama
        // seperti kurs v1 yang dipakai konversi — tidak tercampur blend v2).
        // Riwayat bersifat tambahan: bila gagal, konversi tetap berhasil dan
        // hasilnya mencatat riwayat tidak tersedia (bukan gagal total).
        val rangeDays = input.getString("range", "7").toIntOrNull()
            ?.takeIf { it == 7 || it == 30 } ?: 7
        val (historyFrom, historyTo) = rateHistoryWindow(rangeDays, LocalDate.now())
        var historyError: String? = null
        val historyOutcome: CacheOutcome<List<RateHistoryPoint>>? = try {
            val api = HttpFrankfurterHistoryApi()
            val cache = ctx.apiCache
            if (cache != null) {
                cache.getOrFetch(
                    cache.key("CORE-13", "history", base, target, rangeDays.toString()),
                    "CORE-13",
                    HttpFrankfurterHistoryApi.PROVIDER_ID,
                    CacheTtlClass.RATES,
                    FrankfurterHistoryJson::parse,
                    fetchRaw = { api.historyRaw(base, target, historyFrom, historyTo) }
                )
            } else {
                val points = api.history(base, target, historyFrom, historyTo)
                CacheOutcome.Fresh(points, System.currentTimeMillis(), HttpFrankfurterHistoryApi.PROVIDER_ID)
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (e: Exception) {
            historyError = e.localizedMessage?.take(120)
            null
        }
        val historyPoints = historyOutcome?.value.orEmpty()
        val sourceLabel = when (outcome.providerId) {
            "gateway-rates" -> if (ctx.isEnglish) "Source: via gateway" else "Sumber: via gateway"
            HttpCurrencyApiDirectApi.PROVIDER_ID -> if (ctx.isEnglish) {
                "Source: direct, Currency-api (cdn.jsdelivr.net)"
            } else {
                "Sumber: langsung, Currency-api (cdn.jsdelivr.net)"
            }
            else -> if (ctx.isEnglish) {
                "Source: direct, Frankfurter (api.frankfurter.dev)"
            } else {
                "Sumber: langsung, Frankfurter (api.frankfurter.dev)"
            }
        }
        val text = buildString {
            appendLine(String.format(Locale.US, "%,.2f %s = %,.2f %s", amount, base, converted, target))
            appendLine("1 $base = ${formatRate(rate)} $target")
            appendLine(
                if (result.mock) {
                    if (ctx.isEnglish) "MOCK rate, not real data" else "Kurs MOCK, bukan data nyata"
                } else {
                    "Kurs referensi ${result.date} • ${result.source}"
                }
            )
            appendLine(sourceLabel)
            // B-01: tabel riwayat di output teks (catatan tahan lama; grafik
            // hanya tampil di tampilan hasil saat itu juga).
            if (historyOutcome != null && historyPoints.isNotEmpty()) {
                val staleNote = if (historyOutcome is CacheOutcome.Stale) {
                    if (ctx.isEnglish) " (stale data)" else " (data basi)"
                } else {
                    ""
                }
                appendLine(
                    if (ctx.isEnglish) {
                        "History $historyFrom to $historyTo • Frankfurter (ECB)$staleNote"
                    } else {
                        "Riwayat $historyFrom s.d. $historyTo • Frankfurter (ECB)$staleNote"
                    }
                )
                historyPoints.forEach { point ->
                    appendLine("${point.date}: ${formatRate(point.rate)}")
                }
            } else if (historyError != null) {
                appendLine(
                    if (ctx.isEnglish) {
                        "Rate history unavailable (${historyError.orEmpty()})"
                    } else {
                        "Riwayat kurs tidak tersedia (${historyError.orEmpty()})"
                    }
                )
            }
        }.trim()
        val dest = ctx.storage.createOutputFile("AI_RATES", "txt")
        dest.writeText(text)
        emit(
            ToolProgress.Done(
                ToolResult(
                    outputs = listOf(ToolOutputFile(dest, "text/plain", dest.name)),
                    textOutput = text,
                    summary = if (result.mock) {
                        "Kurs MOCK, bukan data nyata"
                    } else if (outcome.providerId == "gateway-rates") {
                        "Kurs ${result.date} • sisa kuota: ${result.quotaRemaining ?: 0}"
                    } else if (outcome.providerId == HttpCurrencyApiDirectApi.PROVIDER_ID) {
                        "Kurs ${result.date} • langsung: Currency-api"
                    } else {
                        "Kurs ${result.date} • langsung: Frankfurter"
                    },
                    // B-01: grafik garis riwayat (minimal 2 titik; bila
                    // riwayat gagal, grafik tidak tampil tetapi konversi
                    // tetap berhasil — tabel riwayat di teks juga absen dan
                    // diganti catatan "tidak tersedia").
                    chartSeries = historyPoints.map { ChartPoint(it.date, it.rate) }
                        .takeIf { it.size >= 2 },
                    chartTitle = if (historyPoints.size >= 2) {
                        if (ctx.isEnglish) {
                            "Rate history $base to $target ($rangeDays days)"
                        } else {
                            "Riwayat kurs $base ke $target ($rangeDays hari)"
                        }
                    } else {
                        null
                    }
                )
            )
        )
    }.flowOn(Dispatchers.IO)
}

private fun dictionaryTool(): Tool = object : Tool {
    override val id = "CORE-14"
    override val group = ToolGroup.CORE
    override val engineLabel = "CL"
    override val icon = Icons.Filled.MenuBook
    override val inputSpec = InputSpec.TextInput(
        hintId = "Kata, contoh: hello",
        hintEn = "Word, e.g. hello",
        sample = "hello"
    )
    override val requiresNetwork = true
    override val params = listOf(
        ToolParam.DropdownParam(
            "lang",
            "Bahasa",
            "Language",
            listOf("en", "hi", "es", "fr", "ja", "ru", "de", "it", "ko", "pt", "ar", "tr"),
            "en"
        )
    )

    override fun title(isEnglish: Boolean) = if (isEnglish) "Dictionary" else "Kamus"
    override fun description(isEnglish: Boolean) = if (isEnglish) {
        "Free Dictionary API (data Wiktionary, CC BY-SA) through the gateway. Not every word or language has an entry. Works without a gateway (direct fallback)."
    } else {
        "Free Dictionary API (data Wiktionary, CC BY-SA) lewat gateway. Tidak semua kata/bahasa punya entri. Tetap berfungsi tanpa gateway (fallback langsung)."
    }

    override suspend fun run(ctx: ToolContext, input: ToolInput): Flow<ToolProgress> = flow {
        val word = input.textInput.trim()
        require(word.isNotEmpty()) {
            if (ctx.isEnglish) "Type the word to look up" else "Tulis kata yang ingin dicari"
        }
        val language = input.getString("lang", "en")
        emit(ToolProgress.Running(20, "Mencari \"$word\" di kamus $language…"))
        // Rantai fallback (E-03/E-04, C-06): gateway (kontrak v2) → Free Dictionary
        // langsung (skema v2 yang sama) → Wiktionary langsung. `NOT_CONFIGURED`
        // dapat di-fallback. Override provider (F-11, C-12) dari Settings
        // memaksa satu langkah saja.
        val outcome = ProviderChain.run(
            functionId = "CORE-14",
            steps = ProviderChain.applyOverride(
                listOf(
                    FallbackStep("gateway-dictionary", "AI Gateway") {
                        val client = ctx.aiOrFail()
                        ensureConsent(client, ctx.isEnglish)
                        client.dictionary(word, language)
                    },
                    FallbackStep(
                        HttpDirectDictionaryApi.PROVIDER_ID,
                        "Free Dictionary langsung"
                    ) {
                        HttpDirectDictionaryApi().lookup(word, language)
                    },
                    FallbackStep(
                        HttpWiktionaryDirectApi.PROVIDER_ID,
                        "Wiktionary langsung"
                    ) {
                        HttpWiktionaryDirectApi().lookup(word, language)
                    }
                ),
                ctx.settings?.providerOverride("CORE-14").orEmpty()
            ),
            health = ctx.providerHealth,
            allowNotConfiguredFallback = true
        ).getOrThrow()
        val result = outcome.value
        val sourceLabel = when (outcome.providerId) {
            "gateway-dictionary" -> if (ctx.isEnglish) "Source: via gateway" else "Sumber: via gateway"
            HttpWiktionaryDirectApi.PROVIDER_ID -> if (ctx.isEnglish) {
                "Source: direct, Wiktionary (en.wiktionary.org)"
            } else {
                "Sumber: langsung, Wiktionary (en.wiktionary.org)"
            }
            else -> if (ctx.isEnglish) {
                "Source: direct, Free Dictionary API"
            } else {
                "Sumber: langsung, Free Dictionary API"
            }
        }
        val text = buildString {
            appendLine(listOf(result.word, result.phonetic.orEmpty()).filter { it.isNotBlank() }.joinToString(" "))
            result.meanings.forEach { meaning ->
                appendLine()
                if (meaning.partOfSpeech.isNotBlank()) appendLine(meaning.partOfSpeech)
                meaning.definitions.forEachIndexed { index, definition ->
                    appendLine("${index + 1}. ${definition.definition}")
                    definition.example?.takeIf { it.isNotBlank() }?.let { example ->
                        appendLine("   ${if (ctx.isEnglish) "Example" else "Contoh"}: $example")
                    }
                }
                if (meaning.synonyms.isNotEmpty()) {
                    appendLine(
                        "   ${if (ctx.isEnglish) "Synonyms" else "Sinonim"}: ${meaning.synonyms.joinToString(", ")}"
                    )
                }
                if (meaning.antonyms.isNotEmpty()) {
                    appendLine(
                        "   ${if (ctx.isEnglish) "Antonyms" else "Antonim"}: ${meaning.antonyms.joinToString(", ")}"
                    )
                }
            }
            if (result.truncated) {
                val shown = result.meanings.sumOf { it.definitions.size }
                appendLine()
                appendLine(
                    if (ctx.isEnglish) {
                        "Showing $shown of ${result.totalDefinitions} definitions"
                    } else {
                        "Menampilkan $shown dari ${result.totalDefinitions} definisi"
                    }
                )
            }
            appendLine()
            append(result.source)
            appendLine()
            append(sourceLabel)
        }.trim()
        val outputs = mutableListOf<ToolOutputFile>()
        val dest = ctx.storage.createOutputFile("AI_DICTIONARY", "txt")
        dest.writeText(text)
        outputs.add(ToolOutputFile(dest, "text/plain", dest.name))
        // Audio pengucapan (C-09): unduh sebagai output agar layar hasil
        // dapat memutarnya (AudioResultPreview). Gagal unduh tidak fatal —
        // hasil teks tetap ditampilkan.
        result.audioUrl?.takeIf { it.isNotBlank() }?.let { audioUrl ->
            runCatching {
                val bytes = HarimuHttp.getBytes(audioUrl, "Free Dictionary API")
                val audioFile = ctx.storage.createOutputFile("AI_DICTIONARY_AUDIO", "mp3")
                audioFile.writeBytes(bytes)
                outputs.add(ToolOutputFile(audioFile, "audio/mpeg", "pengucapan.mp3"))
            }
        }
        emit(
            ToolProgress.Done(
                ToolResult(
                    outputs = outputs,
                    textOutput = text,
                    summary = if (result.mock) {
                        "Kamus MOCK, bukan data Wiktionary"
                    } else if (outcome.providerId == "gateway-dictionary") {
                        "${result.word} • ${result.meanings.size} makna • sisa kuota: ${result.quotaRemaining ?: 0}"
                    } else if (outcome.providerId == HttpWiktionaryDirectApi.PROVIDER_ID) {
                        "${result.word} • ${result.meanings.size} makna • langsung: Wiktionary"
                    } else {
                        "${result.word} • ${result.meanings.size} makna • langsung: Free Dictionary"
                    }
                )
            )
        )
    }.flowOn(Dispatchers.IO)
}

/** Utilitas data publik yang tidak butuh kunci API di APK (lewat gateway). */
fun utilityApiTools(): List<Tool> =
    listOf(exchangeRateTool(), dictionaryTool(), grammarTool(), musicSearchTool(), countryDataTool())

private fun grammarTool(): Tool = object : Tool {
    override val id = "CORE-29"
    override val group = ToolGroup.CORE
    override val engineLabel = "CL"
    override val icon = Icons.Filled.Spellcheck
    override val inputSpec = InputSpec.TextInput(
        hintId = "Teks, contoh: This are a test.",
        hintEn = "Text, e.g. This are a test.",
        sample = "This are a test."
    )
    override val requiresNetwork = true
    override val params = listOf(
        ToolParam.DropdownParam(
            "lang",
            "Bahasa",
            "Language",
            GRAMMAR_SUPPORTED_LANGUAGES,
            GRAMMAR_DEFAULT_LANGUAGE
        )
    )

    override fun title(isEnglish: Boolean) = if (isEnglish) "Grammar Check" else "Cek Tata Bahasa"
    override fun description(isEnglish: Boolean) = if (isEnglish) {
        "LanguageTool via gateway (free tier). Checks grammar and spelling in English and 11 other languages. Bahasa Indonesia is not supported by the provider yet. Works without a gateway (direct fallback)."
    } else {
        "LanguageTool lewat gateway (tier gratis). Memeriksa tata bahasa dan ejaan dalam bahasa Inggris dan 11 bahasa lain. Bahasa Indonesia belum didukung provider. Tetap berfungsi tanpa gateway (fallback langsung)."
    }

    override suspend fun run(ctx: ToolContext, input: ToolInput): Flow<ToolProgress> = flow {
        val text = input.textInput.trim()
        require(text.isNotEmpty()) {
            if (ctx.isEnglish) "Type the text to check" else "Tulis teks yang ingin diperiksa"
        }
        require(text.length <= GRAMMAR_MAX_TOTAL_CHARS) {
            if (ctx.isEnglish) {
                "Text is too long (max $GRAMMAR_MAX_TOTAL_CHARS characters). Split it into shorter parts."
            } else {
                "Teks terlalu panjang (maks $GRAMMAR_MAX_TOTAL_CHARS karakter). Bagi menjadi bagian yang lebih pendek."
            }
        }
        val language = input.getString("lang", GRAMMAR_DEFAULT_LANGUAGE)
        require(GRAMMAR_SUPPORTED_LANGUAGES.contains(language)) {
            if (ctx.isEnglish) {
                "Language '$language' is not supported by LanguageTool (Bahasa Indonesia is not supported by the provider yet)."
            } else {
                "Bahasa '$language' tidak didukung LanguageTool (Bahasa Indonesia belum didukung provider)."
            }
        }
        emit(ToolProgress.Running(20, if (ctx.isEnglish) "Checking grammar…" else "Memeriksa tata bahasa…"))
        // Rantai fallback (G2-F, C-06): gateway (kontrak ternormalisasi) →
        // LanguageTool langsung (skema yang sama). `NOT_CONFIGURED` dapat
        // di-fallback — tool tetap berfungsi tanpa gateway. Override provider
        // (F-11, C-12) dari Settings memaksa satu langkah saja. Penolakan
        // consent gateway jatuh ke langsung (bukan cloud) — preseden CORE-13.
        val outcome = ProviderChain.run(
            functionId = "CORE-29",
            steps = ProviderChain.applyOverride(
                listOf(
                    FallbackStep("gateway-grammar", "AI Gateway") {
                        val client = ctx.aiOrFail()
                        ensureConsent(client, ctx.isEnglish)
                        GatewayGrammarCheckApi(client).check(text, language)
                    },
                    FallbackStep(
                        HttpDirectLanguageToolApi.PROVIDER_ID,
                        "LanguageTool langsung"
                    ) {
                        HttpDirectLanguageToolApi().check(text, language)
                    }
                ),
                ctx.settings?.providerOverride("CORE-29").orEmpty()
            ),
            health = ctx.providerHealth,
            allowNotConfiguredFallback = true
        ).getOrElse { failure ->
            // Offline menjelaskan segalanya — biarkan pesan offline yang
            // bicara; selain itu beri pesan ramah sesuai jenis kegagalan.
            if (ProviderChain.kindOf(failure) == ApiErrorKind.NO_NETWORK) throw failure
            val kind = ProviderChain.kindOf(failure)
            throw IllegalStateException(
                when {
                    kind == ApiErrorKind.RATE_LIMITED -> if (ctx.isEnglish) {
                        "LanguageTool usage limit reached. Try again in a moment."
                    } else {
                        "Batas pemakaian LanguageTool tercapai. Coba lagi sebentar lagi."
                    }
                    kind == ApiErrorKind.PAYLOAD_TOO_LARGE -> if (ctx.isEnglish) {
                        "Text is too long. Split it into shorter parts and check again."
                    } else {
                        "Teks terlalu panjang. Bagi menjadi bagian yang lebih pendek lalu periksa lagi."
                    }
                    else -> if (ctx.isEnglish) {
                        "Grammar could not be checked. Both the gateway and LanguageTool are unreachable — try again in a moment."
                    } else {
                        "Tata bahasa tidak dapat diperiksa. Gateway dan LanguageTool sama-sama tidak terjangkau — coba lagi sebentar lagi."
                    }
                }
            )
        }
        val result = outcome.value
        val sourceLabel = when (outcome.providerId) {
            "gateway-grammar" -> if (ctx.isEnglish) {
                "Source: LanguageTool via gateway"
            } else {
                "Sumber: LanguageTool via gateway"
            }
            else -> if (ctx.isEnglish) {
                "Source: direct, LanguageTool (api.languagetool.org)"
            } else {
                "Sumber: langsung, LanguageTool (api.languagetool.org)"
            }
        }
        val languageLabel = result.detectedLanguage?.let { detected ->
            if (ctx.isEnglish) {
                "${result.language.name} (detected: ${detected.name})"
            } else {
                "${result.language.name} (terdeteksi: ${detected.name})"
            }
        } ?: result.language.name.ifBlank { language }
        val outputText = buildString {
            appendLine(
                if (ctx.isEnglish) {
                    "Checked text ($languageLabel) • $sourceLabel"
                } else {
                    "Teks diperiksa ($languageLabel) • $sourceLabel"
                }
            )
            appendLine()
            if (result.matches.isEmpty()) {
                appendLine(
                    if (ctx.isEnglish) {
                        "No grammar or spelling issues found."
                    } else {
                        "Tidak ditemukan masalah tata bahasa atau ejaan."
                    }
                )
            } else {
                appendLine(
                    if (ctx.isEnglish) {
                        "Found ${result.totalMatches} issue(s):"
                    } else {
                        "Ditemukan ${result.totalMatches} masalah:"
                    }
                )
                result.matches.forEachIndexed { index, match ->
                    appendLine()
                    val fragment = text.substring(
                        match.offset.coerceIn(0, text.length),
                        (match.offset + match.length).coerceIn(0, text.length)
                    )
                    appendLine("${index + 1}. \"$fragment\" — ${match.message}")
                    if (match.replacements.isNotEmpty()) {
                        appendLine(
                            "   ${if (ctx.isEnglish) "Suggestion" else "Saran"}: ${match.replacements.joinToString(
                                ", "
                            )}"
                        )
                    }
                    appendLine("   ${if (ctx.isEnglish) "Rule" else "Aturan"}: ${match.ruleId}")
                }
                if (result.truncated) {
                    appendLine()
                    appendLine(
                        if (ctx.isEnglish) {
                            "Showing ${result.matches.size} of ${result.totalMatches} issues"
                        } else {
                            "Menampilkan ${result.matches.size} dari ${result.totalMatches} masalah"
                        }
                    )
                }
            }
            appendLine()
            appendLine(sourceLabel)
            appendLine(
                if (ctx.isEnglish) {
                    "Note: Bahasa Indonesia is not supported by LanguageTool yet."
                } else {
                    "Catatan: Bahasa Indonesia belum didukung LanguageTool."
                }
            )
        }.trim()
        val outputs = mutableListOf<ToolOutputFile>()
        val dest = ctx.storage.createOutputFile("AI_GRAMMAR_CHECK", "txt")
        dest.writeText(outputText)
        outputs.add(ToolOutputFile(dest, "text/plain", dest.name))
        emit(
            ToolProgress.Done(
                ToolResult(
                    outputs = outputs,
                    textOutput = outputText,
                    summary = if (result.mock) {
                        "Cek tata bahasa MOCK, bukan pemeriksaan sungguhan"
                    } else if (outcome.providerId == "gateway-grammar") {
                        "${result.totalMatches} masalah • $languageLabel • sisa kuota: ${result.quotaRemaining ?: 0}"
                    } else {
                        "${result.totalMatches} masalah • $languageLabel • langsung: LanguageTool"
                    }
                )
            )
        )
    }.flowOn(Dispatchers.IO)
}

// ------------------------------------------------------- CORE-30 (G2-H)

/**
 * CORE-30 "Data Negara" (G2-H, S-10/A-15): profil negara + 6 indikator
 * World Development Indicators (populasi, PDB, PDB per kapita, harapan
 * hidup, populasi perkotaan, pengangguran) dari World Bank API.
 *
 * Provider: World Bank API (tanpa kunci) lewat rantai gateway →
 * langsung. Data CC BY 4.0 — pemakaian komersial diizinkan dengan
 * atribusi (K1); setiap hasil membawa "Sumber: World Bank, World
 * Development Indicators (CC BY 4.0)". REST Countries DITOLAK — v1–v4
 * dimatikan, v5 butuh kunci (F3-A-15); metadata negara (ibu kota,
 * kawasan, tingkat pendapatan) diambil dari `/v2/country` Bank Dunia
 * sendiri. Tanpa grafik gambar — deret tahunan ditampilkan sebagai
 * tabel + grafik batang teks di keluaran txt.
 */
private fun countryDataTool(): Tool = object : Tool {
    override val id = "CORE-30"
    override val group = ToolGroup.CORE
    override val engineLabel = "CL"
    override val icon = Icons.Filled.Public
    override val inputSpec = InputSpec.TextInput(
        hintId = "Kode negara, contoh: ID",
        hintEn = "Country code, e.g. ID",
        sample = COUNTRY_DEFAULT_CODE
    )
    override val requiresNetwork = true
    override val params = listOf(
        ToolParam.DropdownParam(
            "indicator",
            "Indikator",
            "Indicator",
            COUNTRY_INDICATOR_OPTIONS,
            "all"
        )
    )

    override fun title(isEnglish: Boolean) = if (isEnglish) "Country Data" else "Data Negara"

    override fun description(isEnglish: Boolean) = if (isEnglish) {
        "Country profile and 6 World Bank indicators (population, GDP, GDP per capita, life expectancy, urban population, unemployment). Data: World Bank, World Development Indicators (CC BY 4.0). Works without a gateway (direct fallback)."
    } else {
        "Profil negara + 6 indikator World Bank (populasi, PDB, PDB per kapita, harapan hidup, populasi perkotaan, pengangguran). Data: World Bank, World Development Indicators (CC BY 4.0). Tetap berfungsi tanpa gateway (fallback langsung)."
    }

    override suspend fun run(ctx: ToolContext, input: ToolInput): Flow<ToolProgress> = flow {
        val code = input.textInput.trim().uppercase(java.util.Locale.ROOT)
        require(code.length == 2 && code.all { it in 'A'..'Z' }) {
            if (ctx.isEnglish) {
                "Country code must be 2 letters (ISO 3166-1 alpha-2), e.g. ID"
            } else {
                "Kode negara harus 2 huruf (ISO 3166-1 alpha-2), contoh: ID"
            }
        }
        val indicatorParam = input.getString("indicator", "all")
        val indicators = if (indicatorParam == "all") {
            COUNTRY_INDICATORS.map { it.code }
        } else {
            listOf(indicatorParam)
        }
        require(indicators.all { wanted -> COUNTRY_INDICATORS.any { it.code == wanted } }) {
            if (ctx.isEnglish) {
                "Indicator '$indicatorParam' is not supported"
            } else {
                "Indikator '$indicatorParam' tidak didukung"
            }
        }
        emit(ToolProgress.Running(20, if (ctx.isEnglish) "Fetching country data…" else "Mengambil data negara…"))
        // Rantai fallback (G2-H, C-06): gateway (kontrak ternormalisasi) →
        // World Bank langsung (skema yang sama). `NOT_CONFIGURED` dapat
        // di-fallback — tool tetap berfungsi tanpa gateway. Override provider
        // (F-11, C-12) dari Settings memaksa satu langkah saja. Penolakan
        // consent gateway jatuh ke langsung (bukan cloud) — preseden CORE-13.
        val outcome = ProviderChain.run(
            functionId = "CORE-30",
            steps = ProviderChain.applyOverride(
                listOf(
                    FallbackStep("gateway-country", "AI Gateway") {
                        val client = ctx.aiOrFail()
                        ensureConsent(client, ctx.isEnglish)
                        GatewayCountryDataApi(client).fetch(code, indicators)
                    },
                    FallbackStep(
                        HttpDirectWorldBankApi.PROVIDER_ID,
                        "World Bank langsung"
                    ) {
                        HttpDirectWorldBankApi().fetch(code, indicators)
                    }
                ),
                ctx.settings?.providerOverride("CORE-30").orEmpty()
            ),
            health = ctx.providerHealth,
            allowNotConfiguredFallback = true
        ).getOrElse { failure ->
            // Offline menjelaskan segalanya — biarkan pesan offline yang
            // bicara; selain itu beri pesan ramah sesuai jenis kegagalan.
            if (ProviderChain.kindOf(failure) == ApiErrorKind.NO_NETWORK) throw failure
            val kind = ProviderChain.kindOf(failure)
            throw IllegalStateException(
                when {
                    kind == ApiErrorKind.NOT_FOUND -> if (ctx.isEnglish) {
                        "Country '$code' was not found in the World Bank database. Check the 2-letter code."
                    } else {
                        "Negara '$code' tidak ditemukan di basis data World Bank. Periksa kode 2 hurufnya."
                    }
                    kind == ApiErrorKind.RATE_LIMITED -> if (ctx.isEnglish) {
                        "World Bank usage limit reached. Try again in a moment."
                    } else {
                        "Batas pemakaian World Bank tercapai. Coba lagi sebentar lagi."
                    }
                    else -> if (ctx.isEnglish) {
                        "Country data could not be fetched. Both the gateway and World Bank are unreachable — try again in a moment."
                    } else {
                        "Data negara tidak dapat diambil. Gateway dan World Bank sama-sama tidak terjangkau — coba lagi sebentar lagi."
                    }
                }
            )
        }
        val result = outcome.value
        val sourceLabel = when (outcome.providerId) {
            "gateway-country" -> if (ctx.isEnglish) {
                "Source: World Bank via gateway"
            } else {
                "Sumber: World Bank via gateway"
            }
            else -> if (ctx.isEnglish) {
                "Source: direct, World Bank (api.worldbank.org)"
            } else {
                "Sumber: langsung, World Bank (api.worldbank.org)"
            }
        }
        val outputText = buildString {
            val meta = result.country
            appendLine(
                if (ctx.isEnglish) {
                    "${meta.name} ($code) • $sourceLabel"
                } else {
                    "${meta.name} ($code) • $sourceLabel"
                }
            )
            if (meta.capital.isNotBlank() || meta.region.isNotBlank() || meta.incomeLevel.isNotBlank()) {
                appendLine(
                    listOf(
                        if (meta.capital.isNotBlank()) {
                            if (ctx.isEnglish) "Capital: ${meta.capital}" else "Ibu kota: ${meta.capital}"
                        } else {
                            null
                        },
                        if (meta.region.isNotBlank()) {
                            if (ctx.isEnglish) "Region: ${meta.region}" else "Kawasan: ${meta.region}"
                        } else {
                            null
                        },
                        if (meta.incomeLevel.isNotBlank()) {
                            if (ctx.isEnglish) "Income: ${meta.incomeLevel}" else "Pendapatan: ${meta.incomeLevel}"
                        } else {
                            null
                        }
                    ).filterNotNull().joinToString(" • ")
                )
            }
            result.indicators.forEach { indicator ->
                val def = COUNTRY_INDICATORS.firstOrNull { it.code == indicator.code }
                val label = if (ctx.isEnglish) {
                    def?.nameEn ?: indicator.name
                } else {
                    def?.nameId ?: indicator.name
                }
                val unit = if (ctx.isEnglish) def?.unitEn.orEmpty() else def?.unitId.orEmpty()
                appendLine()
                appendLine("$label (${indicator.code})")
                val latest = indicator.values.firstOrNull { it.value != null }
                if (latest == null) {
                    appendLine(
                        if (ctx.isEnglish) {
                            "  No data available for the last ${COUNTRY_MAX_YEARS} years."
                        } else {
                            "  Tidak ada data untuk ${COUNTRY_MAX_YEARS} tahun terakhir."
                        }
                    )
                } else {
                    appendLine(
                        "  ${if (ctx.isEnglish) "Latest" else "Terbaru"} (${latest.year}): " +
                            "${CountryDataFormatter.formatValue(indicator.code, latest.value!!, ctx.isEnglish)}" +
                            if (unit.isNotBlank()) " $unit" else ""
                    )
                    val chart = CountryDataFormatter.barChart(indicator.values) { value ->
                        CountryDataFormatter.formatValue(indicator.code, value, ctx.isEnglish)
                    }
                    if (chart.isNotEmpty()) {
                        appendLine("  ${if (ctx.isEnglish) "Last years" else "Tahun terakhir"}:")
                        chart.forEach { line -> appendLine("  $line") }
                    }
                }
            }
            appendLine()
            appendLine(sourceLabel)
            appendLine(
                if (ctx.isEnglish) {
                    "Source: World Bank, World Development Indicators (CC BY 4.0) — https://data.worldbank.org/summary-terms-of-use"
                } else {
                    "Sumber: World Bank, World Development Indicators (CC BY 4.0) — https://data.worldbank.org/summary-terms-of-use"
                }
            )
            appendLine(
                if (ctx.isEnglish) {
                    "Note: annual data; the latest year differs per indicator."
                } else {
                    "Catatan: data tahunan; tahun terbaru berbeda per indikator."
                }
            )
        }.trim()
        val outputs = mutableListOf<ToolOutputFile>()
        val dest = ctx.storage.createOutputFile("AI_COUNTRY_DATA", "txt")
        dest.writeText(outputText)
        outputs.add(ToolOutputFile(dest, "text/plain", dest.name))
        val latestPop = result.indicators.firstOrNull { it.code == "SP.POP.TOTL" }
            ?.values?.firstOrNull { it.value != null }
        val summaryCore = if (latestPop != null) {
            "${result.country.name} • ${result.indicators.size} indikator • " +
                "Populasi ${CountryDataFormatter.formatValue(
                    "SP.POP.TOTL",
                    latestPop.value!!,
                    ctx.isEnglish
                )} (${latestPop.year})"
        } else {
            "${result.country.name} • ${result.indicators.size} indikator"
        }
        emit(
            ToolProgress.Done(
                ToolResult(
                    outputs = outputs,
                    textOutput = outputText,
                    summary = if (result.mock) {
                        "Data negara MOCK, bukan data World Bank"
                    } else if (outcome.providerId == "gateway-country") {
                        "$summaryCore • sisa kuota: ${result.quotaRemaining ?: 0}"
                    } else {
                        "$summaryCore • langsung: World Bank"
                    }
                )
            )
        )
    }.flowOn(Dispatchers.IO)
}

// ------------------------------------------------------- AUD-29 (G2-G)

/**
 * AUD-29 "Cari Metadata Musik" (G2-G, S-9/A-10): cari lagu di katalog
 * iTunes lalu isi tag ID3 berkas audio secara otomatis.
 *
 * Provider: iTunes Search API (tanpa kunci) lewat rantai gateway →
 * langsung. MusicBrainz DITOLAK — Web Service-nya gratis hanya
 * non-komersial, sementara K1 (owner, 2026-12-01) memutuskan HariMu
 * komersial. Hanya metadata TEKS yang dipakai — sampul album & pratinjau
 * TIDAK dipakai (ketentuan Apple: konten promosi hanya untuk mempromosikan
 * konten toko). Tanpa sidik jari audio (hanya pencarian teks
 * artis/judul/album atau tag ID3 yang sudah ada di berkas).
 *
 * Penulisan tag memakai ulang jalur AUD-18: mp3 ditulis langsung
 * (ID3v2.3, sampul lama dipertahankan), format lain via FFmpeg copy +
 * `Id3TagHelper.buildFfmpegMetadataArgs`. Berkas asli TIDAK PERNAH
 * diubah — keluaran selalu salinan baru.
 */
private fun musicSearchTool(): Tool = object : Tool {
    override val id = "AUD-29"
    override val group = ToolGroup.AUDIO
    override val engineLabel = "CL"
    override val icon = Icons.Filled.MusicNote
    override val inputSpec = InputSpec.SingleAudio
    override val requiresNetwork = true
    override val params = listOf(
        ToolParam.TextParam(
            "artist",
            "Artis",
            "Artist",
            "",
            "Nama artis (boleh kosong bila judul terisi)",
            "Artist name (optional if the title is filled)"
        ),
        ToolParam.TextParam(
            "title",
            "Judul",
            "Title",
            "",
            "Judul lagu",
            "Song title"
        ),
        ToolParam.TextParam(
            "album",
            "Album",
            "Album",
            "",
            "Nama album (opsional, mempersempit pencarian)",
            "Album name (optional, narrows the search)"
        ),
        ToolParam.DropdownParam(
            "country",
            "Toko iTunes",
            "iTunes Store",
            MUSIC_SUPPORTED_COUNTRIES,
            MUSIC_DEFAULT_COUNTRY
        )
    )

    override fun title(isEnglish: Boolean) = if (isEnglish) "Music Metadata Search" else "Cari Metadata Musik"

    override fun description(isEnglish: Boolean) = if (isEnglish) {
        "Find a song in the iTunes catalog and fill the audio file's ID3 tags automatically. " +
            "Text metadata only — no album art or previews (Apple terms)."
    } else {
        "Cari lagu di katalog iTunes lalu isi tag ID3 berkas audio secara otomatis. " +
            "Hanya metadata teks — tanpa sampul album atau pratinjau (ketentuan Apple)."
    }

    override suspend fun run(ctx: ToolContext, input: ToolInput): Flow<ToolProgress> = flow {
        val client = ctx.aiOrFail()
        ensureConsent(client, ctx.isEnglish)
        val validation = AudioToolMath.validateAudioInputs(ctx.appContext, ctx.storage, input.uris, 1, ctx.isEnglish)
        if (!validation.valid) {
            emit(ToolProgress.Failed(validation.errorMessage ?: "Invalid audio"))
            return@flow
        }
        val audioUri = input.uris.first()
        emit(ToolProgress.Running(10, "Membaca tag yang sudah ada…"))

        val jobDir = ctx.storage.createJobTempDir("aud_music_${UUID.randomUUID()}")
        val localIn = try {
            MediaUriUtils.copyUriToSafeTemp(
                context = ctx.appContext,
                storage = ctx.storage,
                uri = audioUri,
                jobDir = jobDir,
                index = 0,
                fallbackExt = "mp3"
            )
        } catch (e: Exception) {
            MediaUriUtils.cleanupQuietly(jobDir)
            throw e
        }
        val srcExt = MediaUriUtils.resolveExtension(ctx.appContext, audioUri, "mp3")
            .lowercase(Locale.ROOT)
        val existing = Id3TagHelper.readTags(localIn)
        val durationMs = audioDurationMs(ctx.appContext, audioUri)

        val artist = input.getString("artist", "").trim().ifBlank { existing.artist.trim() }
        val title = input.getString("title", "").trim().ifBlank { existing.title.trim() }
        val album = input.getString("album", "").trim().ifBlank { existing.album.trim() }
        if (title.isBlank() && artist.isBlank()) {
            MediaUriUtils.cleanupQuietly(jobDir)
            error(
                if (ctx.isEnglish) {
                    "Fill in the artist or title (or use a file that already has ID3 tags) — " +
                        "there is nothing to search for."
                } else {
                    "Isi artis atau judul (atau pakai berkas yang sudah punya tag ID3) — " +
                        "tidak ada yang bisa dicari."
                }
            )
        }
        val country = input.getString("country", MUSIC_DEFAULT_COUNTRY).trim()
            .uppercase(Locale.ROOT)
            .takeIf { it in MUSIC_SUPPORTED_COUNTRIES } ?: MUSIC_DEFAULT_COUNTRY
        val term = listOf(artist, title, album).filter { it.isNotBlank() }.joinToString(" ")

        emit(ToolProgress.Running(25, "Mencari \"$term\" di katalog iTunes…"))
        // Rantai fallback (G2-G, C-06): gateway → iTunes langsung.
        // `NOT_CONFIGURED` dapat di-fallback — tool tetap berfungsi tanpa
        // gateway. Override provider (F-11, C-12) dari Settings memaksa
        // satu langkah saja. `RATE_LIMITED` dapat di-fallback (C-06) —
        // batas gateway jatuh ke langsung.
        val outcome = ProviderChain.run(
            functionId = "AUD-29",
            steps = ProviderChain.applyOverride(
                listOf(
                    FallbackStep("gateway-music", "AI Gateway") {
                        GatewayMusicSearchApi(client).search(term, country, MUSIC_MAX_RESULTS)
                    },
                    FallbackStep(
                        HttpDirectItunesApi.PROVIDER_ID,
                        "iTunes langsung"
                    ) {
                        HttpDirectItunesApi().search(term, country, MUSIC_MAX_RESULTS)
                    }
                ),
                ctx.settings?.providerOverride("AUD-29").orEmpty()
            ),
            health = ctx.providerHealth,
            allowNotConfiguredFallback = true
        ).getOrElse { failure ->
            // Offline menjelaskan segalanya — biarkan pesan offline yang
            // bicara; selain itu beri pesan ramah sesuai jenis kegagalan.
            if (ProviderChain.kindOf(failure) == ApiErrorKind.NO_NETWORK) throw failure
            val kind = ProviderChain.kindOf(failure)
            throw IllegalStateException(
                when {
                    kind == ApiErrorKind.RATE_LIMITED -> if (ctx.isEnglish) {
                        "iTunes usage limit reached. Try again in a moment."
                    } else {
                        "Batas pemakaian iTunes tercapai. Coba lagi sebentar lagi."
                    }
                    else -> if (ctx.isEnglish) {
                        "Music could not be searched. Both the gateway and iTunes are unreachable — try again in a moment."
                    } else {
                        "Musik tidak dapat dicari. Gateway dan iTunes sama-sama tidak terjangkau — coba lagi sebentar lagi."
                    }
                }
            )
        }
        val searchResult = outcome.value
        val best = MusicMatchScorer.pickBest(searchResult.tracks, title, artist, durationMs)
        if (best == null) {
            MediaUriUtils.cleanupQuietly(jobDir)
            val sourceLabel = if (outcome.providerId == "gateway-music") "gateway" else "iTunes langsung"
            error(
                if (ctx.isEnglish) {
                    "No match found in the iTunes catalog for \"$term\" (source: $sourceLabel, " +
                        "${searchResult.tracks.size} candidate(s) checked). " +
                        "Try a different spelling or another store."
                } else {
                    "Tidak ditemukan kecocokan di katalog iTunes untuk \"$term\" (sumber: $sourceLabel, " +
                        "${searchResult.tracks.size} kandidat diperiksa). " +
                        "Coba ejaan lain atau toko lain."
                }
            )
        }
        val score = MusicMatchScorer.scoreTrack(best, title, artist, durationMs)
        emit(ToolProgress.Running(60, "Menulis tag: ${best.trackName} — ${best.artistName}…"))

        val metadata = Id3Metadata(
            title = best.trackName,
            artist = best.artistName,
            album = best.collectionName,
            year = best.releaseYear?.toString().orEmpty(),
            genre = best.genre,
            coverBytes = existing.coverBytes,
            coverMime = existing.coverMime
        )
        val outSpec = when (srcExt) {
            "mp3" -> AudioToolMath.FORMAT_SPECS.getValue("MP3")
            "flac" -> AudioToolMath.FORMAT_SPECS.getValue("FLAC")
            "ogg", "oga" -> AudioToolMath.FORMAT_SPECS.getValue("OGG")
            "m4a", "aac" -> AudioToolMath.FORMAT_SPECS.getValue("M4A (AAC)")
            "wav" -> AudioToolMath.FORMAT_SPECS.getValue("WAV")
            else -> AudioToolMath.FORMAT_SPECS.getValue("MP3")
        }
        val outputFile = MediaUriUtils.createOutputFile(ctx.storage, "AUD_MUSIC_META", outSpec.extension)
        try {
            if (srcExt == "mp3") {
                withContext(Dispatchers.Default) {
                    Id3TagHelper.writeId3v23Mp3(localIn, outputFile, metadata)
                }
            } else {
                val mediaJob = MediaJob()
                val args = buildList {
                    add("-y")
                    add("-i")
                    add(localIn.absolutePath)
                    add("-map")
                    add("0:a")
                    add("-c:a")
                    add("copy")
                    val cover = existing.coverBytes
                    val supportsAttachedPic = outSpec.id == "M4A (AAC)" || outSpec.id == "FLAC"
                    if (cover != null && cover.isNotEmpty() && supportsAttachedPic) {
                        val coverFile = File(jobDir, "cover.jpg")
                        coverFile.writeBytes(cover)
                        add("-i")
                        add(coverFile.absolutePath)
                        add("-map")
                        add("1:0")
                        add("-c:v")
                        add("copy")
                        add("-disposition:v")
                        add("attached_pic")
                    }
                    addAll(Id3TagHelper.buildFfmpegMetadataArgs(metadata))
                    add(outputFile.absolutePath)
                }
                val res = mediaJob.runStep(args, isEnglish = ctx.isEnglish)
                if (res.isFailure || !outputFile.exists() || outputFile.length() == 0L) {
                    error("FFmpeg gagal menulis tag metadata")
                }
            }
        } catch (e: Exception) {
            runCatching { outputFile.delete() }
            MediaUriUtils.cleanupQuietly(jobDir)
            throw e
        }
        MediaUriUtils.cleanupQuietly(jobDir)

        val sourceLabel = if (outcome.providerId == "gateway-music") {
            "iTunes via gateway"
        } else if (ctx.isEnglish) {
            "iTunes direct"
        } else {
            "iTunes langsung"
        }
        val yearText = best.releaseYear?.toString().orEmpty()
        val summaryText = buildString {
            appendLine(
                if (ctx.isEnglish) {
                    "Music metadata — ${best.trackName} — ${best.artistName}"
                } else {
                    "Metadata musik — ${best.trackName} — ${best.artistName}"
                }
            )
            appendLine("Album: ${best.collectionName}")
            if (yearText.isNotBlank()) {
                appendLine(if (ctx.isEnglish) "Year: $yearText" else "Tahun: $yearText")
            }
            if (best.genre.isNotBlank()) {
                appendLine(if (ctx.isEnglish) "Genre: ${best.genre}" else "Genre: ${best.genre}")
            }
            if (best.trackNumber != null) {
                val total = best.trackCount?.let { "/$it" }.orEmpty()
                appendLine(
                    if (ctx.isEnglish) "Track: ${best.trackNumber}$total" else "Trek: ${best.trackNumber}$total"
                )
            }
            appendLine(
                if (ctx.isEnglish) {
                    "Match score: ${"%.0f".format(score * 100)}% (minimum 60%)"
                } else {
                    "Skor kecocokan: ${"%.0f".format(score * 100)}% (minimum 60%)"
                }
            )
            appendLine(if (ctx.isEnglish) "Source: $sourceLabel" else "Sumber: $sourceLabel")
            if (searchResult.mock) {
                appendLine(
                    if (ctx.isEnglish) "MOCK result (gateway mock mode)" else "Hasil MOCK (mode mock gateway)"
                )
            }
            appendLine(
                if (ctx.isEnglish) {
                    "Note: text metadata only. Album art and previews are not used — " +
                        "Apple terms allow promotional content only to promote store content."
                } else {
                    "Catatan: hanya metadata teks. Sampul album & pratinjau TIDAK dipakai — " +
                        "ketentuan Apple hanya mengizinkan konten promosi untuk mempromosikan konten toko."
                }
            )
        }.trimEnd()
        val summaryFile = ctx.storage.createOutputFile("AUD_MUSIC_META", "txt")
        summaryFile.writeText(summaryText)
        val outputs = listOf(
            ToolOutputFile(outputFile, outSpec.mimeType, outputFile.name),
            ToolOutputFile(summaryFile, "text/plain", summaryFile.name)
        )
        emit(
            ToolProgress.Done(
                ToolResult(
                    outputs = outputs,
                    textOutput = summaryText,
                    summary = "${best.trackName} — ${best.artistName} • ${best.collectionName}" +
                        (if (yearText.isNotBlank()) " ($yearText)" else "") +
                        " • ${if (ctx.isEnglish) "source" else "sumber"}: $sourceLabel"
                )
            )
        )
    }.flowOn(Dispatchers.IO)
}

/** Durasi audio (ms) via MediaMetadataRetriever — best-effort, null bila gagal (supaya test Robolectric lolos). */
private fun audioDurationMs(context: android.content.Context, uri: android.net.Uri): Long? = runCatching {
    val mmr = android.media.MediaMetadataRetriever()
    try {
        mmr.setDataSource(context, uri)
        mmr.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)
            ?.toLongOrNull()?.takeIf { it > 0 }
    } finally {
        mmr.release()
    }
}.getOrNull()

// ------------------------------------------------------- IMG-13..18, 20

private fun cloudImageTool(
    id: String,
    op: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    titleId: String,
    titleEn: String,
    descId: String,
    descEn: String,
    promptParam: String,
    promptLabelId: String,
    promptLabelEn: String,
    promptDefault: String,
    extraParam: ToolParam? = null
): Tool = object : Tool {
    override val id = id
    override val group = ToolGroup.IMAGE
    override val engineLabel = "CL"
    override val icon = icon
    override val inputSpec = InputSpec.SingleImage
    override val requiresNetwork = true
    override val params = buildList {
        add(ToolParam.TextParam(promptParam, promptLabelId, promptLabelEn, promptDefault))
        extraParam?.let { add(it) }
        add(ToolParam.DropdownParam("format", "Format Simpan", "Save Format", listOf("PNG", "JPG"), "PNG"))
    }

    override fun title(isEnglish: Boolean) = if (isEnglish) titleEn else titleId
    override fun description(isEnglish: Boolean): String {
        val base = if (isEnglish) descEn else descId
        return "$base ${if (isEnglish) "(requires AI gateway)" else "(butuh AI Gateway)"}"
    }

    override suspend fun run(ctx: ToolContext, input: ToolInput): Flow<ToolProgress> = flow {
        val client = ctx.aiOrFail()
        ensureConsent(client, ctx.isEnglish)
        val uri = input.uris.firstOrNull() ?: error("Pilih 1 gambar")
        emit(ToolProgress.Running(15, "Menyiapkan gambar (maks 2048 px)…"))
        val (bytes, mime) = prepareImageBytes(ctx, uri)
        val style = input.getString("stylePreset", "")
        val prompt = listOf(input.getString(promptParam, promptDefault), style)
            .filter { it.isNotBlank() }
            .joinToString(", ")
        emit(ToolProgress.Running(30, "Mengunggah ${ctx.storage.formatBytes(bytes.size.toLong())} ke gateway…"))
        val binary = client.editImage(op, bytes, mime, prompt) { _, _ -> }
        emit(ToolProgress.Running(90, "Menyimpan hasil…"))
        val format = input.getString("format", "PNG")
        val ext = if (format == "JPG") "jpg" else "png"
        val dest = ctx.storage.createOutputFile("AI_${id.replace("-", "")}", ext)
        dest.writeBytes(binary.bytes)
        emit(
            ToolProgress.Done(
                ToolResult(
                    outputs = listOf(ToolOutputFile(dest, binary.mime, dest.name)),
                    summary = cloudBinarySummary("$titleId selesai", binary, dest.name) +
                        " • ${ctx.storage.formatBytes(dest.length())}"
                )
            )
        )
    }.flowOn(Dispatchers.IO)
}

/** Format angka konsisten untuk ringkasan (mis. 1.2 detik). */
internal fun formatSeconds(value: Double): String = String.format(Locale.US, "%.1f", value)

/** Bitmap dibuang setelah dipakai supaya memori tidak menumpuk antar tool. */
internal fun Bitmap.recycleQuietly() {
    if (!isRecycled) recycle()
}
