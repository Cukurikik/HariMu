package com.harimu.app.core.toolapi

import android.content.Context
import android.net.Uri
import androidx.compose.ui.graphics.vector.ImageVector
import com.harimu.app.R
import com.harimu.app.core.ai.AiClient
import com.harimu.app.core.data.SettingsRepository
import com.harimu.app.core.data.VaultKeyEntity
import com.harimu.app.core.files.FileStorageManager
import com.harimu.app.core.files.ModelManager
import com.harimu.app.core.network.ApiCache
import com.harimu.app.core.network.ProviderHealthRecorder
import java.io.File
import kotlinx.coroutines.flow.Flow

/**
 * Tool category shown on Home, Catalog and the studio hubs.
 *
 * [titleRes] is the localized display name; [titleId]/[titleEn] are the language-independent
 * labels used by search. [subtitleId]/[subtitleEn] describe the group on the Home cards.
 */
enum class ToolGroup(
    val titleRes: Int,
    val titleId: String,
    val titleEn: String,
    val subtitleId: String,
    val subtitleEn: String
) {
    CORE(
        titleRes = R.string.group_core,
        titleId = "Core",
        titleEn = "Core",
        subtitleId = "Editor, perekam, keamanan Vault, AI Gateway & layanan publik",
        subtitleEn = "Editors, recorders, Vault security, AI Gateway & public tools"
    ),
    VIDEO(
        titleRes = R.string.group_video,
        titleId = "Video Forge",
        titleEn = "Video Forge",
        subtitleId = "Potong, gabung, konversi, stabilisasi & efek video",
        subtitleEn = "Trim, merge, transcode, stabilize & video effects"
    ),
    AUDIO(
        titleRes = R.string.group_audio,
        titleId = "Audio Forge",
        titleEn = "Audio Forge",
        subtitleId = "DAW multitrack, mastering, EQ, reduksi derau & konverter",
        subtitleEn = "Multitrack DAW, mastering, EQ, noise reduction & converters"
    ),
    IMAGE(
        titleRes = R.string.group_image,
        titleId = "Image Forge",
        titleEn = "Image Forge",
        subtitleId = "Kanvas berlapis, segmentasi AI, LUT, EXIF & pengoptimal gambar",
        subtitleEn = "Multi-layer canvas, AI segmentation, LUT, EXIF & optimizers"
    ),
    PDF(
        titleRes = R.string.group_pdf,
        titleId = "PDF Vault",
        titleEn = "PDF Vault",
        subtitleId = "Gabung, pisah, redaksi permanen, OCR 8 bahasa & formulir",
        subtitleEn = "Merge, split, permanent redaction, 8-lang OCR & forms"
    ),
    CONVERTER(
        titleRes = R.string.group_converter,
        titleId = "Universal Converter",
        titleEn = "Universal Converter",
        subtitleId = "29 konverter media, dokumen, arsip aman, font, data & 3D",
        subtitleEn = "29 converters for media, docs, secure archives, fonts, data & 3D"
    ),
    NUSANTARA(
        titleRes = R.string.group_nusantara,
        titleId = "Nusantara",
        titleEn = "Nusantara",
        subtitleId = "Gempa, cuaca BMKG, wilayah, Al-Qur'an, doa & data publik Indonesia",
        subtitleEn = "Quakes, BMKG weather, regions, Qur'an, prayers & public data"
    ),

    /**
     * Grup baru G2-I (keputusan owner 2026-12-06, menjawab F3-G-01):
     * "Produktivitas" menampung Catatan & Todo Lokal (PRD-01); "Belajar"
     * (Flashcard) dan "Keuangan" (Keuangan Pribadi) adalah fase terpisah
     * sesudah ini. Menambah entri enum sudah cukup untuk tampil di Home,
     * Katalog, dan Favorit — semuanya memakai `ToolGroup.entries`.
     */
    PRODUKTIVITAS(
        titleRes = R.string.group_productivity,
        titleId = "Produktivitas",
        titleEn = "Productivity",
        subtitleId = "Catatan & daftar tugas lokal dengan pengingat",
        subtitleEn = "Local notes & to-do lists with reminders"
    ),

    /**
     * Grup baru G2-J (keputusan owner yang sama, 2026-12-06): "Belajar"
     * menampung Flashcard (BEL-01, SM-2 + impor/ekspor Anki CSV, lokal).
     * "Keuangan" (Keuangan Pribadi) adalah fase terpisah sesudah ini.
     */
    BELAJAR(
        titleRes = R.string.group_belajar,
        titleId = "Belajar",
        titleEn = "Learning",
        subtitleId = "Deck flashcard & pengulangan berjeda (SM-2)",
        subtitleEn = "Flashcard decks & spaced repetition (SM-2)"
    ),

    /**
     * Grup baru G3-A (keputusan owner yang sama, 2026-12-06, F3-G-01):
     * "Keuangan" menampung Keuangan Pribadi (KEU-01, anggaran + pelacak
     * pengeluaran, 100% lokal Room). Warna aksen Lime `#84CC16`
     * (lihat `HariMuColors.GroupKeuangan`): hijau "uang/tumbuh" yang
     * terbedakan dari kesembilan aksen lain — Amber Produktivitas
     * (`#F59E0B`) maupun Emerald Converter (`#10B981`).
     */
    KEUANGAN(
        titleRes = R.string.group_keuangan,
        titleId = "Keuangan",
        titleEn = "Finance",
        subtitleId = "Anggaran & pelacak pengeluaran, 100% lokal",
        subtitleEn = "Budgets & expense tracking, 100% on-device"
    );

    fun subtitle(isEnglish: Boolean): String = if (isEnglish) subtitleEn else subtitleId
}

enum class DedicatedScreenRoute {
    VIDEO_EDITOR,
    VOICE_RECORDER,
    SCREEN_RECORDER,
    IMAGE_MATRIX,
    EQUALIZER,
    AUDIO_STUDIO,
    KEY_VAULT,
    WORKSPACE_BACKUP,
    PRAYER_TIMES,
    AREA_LOOKUP,
    EARTHQUAKE,
    BMKG_WEATHER,
    REGIONS,
    HEROES,
    VOLCANOES,
    DUAS,
    SCHOOLS,
    SUNDANESE,
    CROSSWORD,
    QURAN,
    FOOTBALL,
    PESANTREN,
    TRIVIA,
    RADIO,
    QR_SCANNER,
    PASSWORD_GENERATOR,
    UNIT_CONVERTER,
    DUPLICATE_FINDER,
    NOTES_TODOS,
    FLASHCARDS,
    FINANCE,

    // G3-B: dua tool berbagi satu layar peta — rute dibedakan supaya
    // ketukan "Radar Cuaca" membuka layer Radar dan "Penerbangan"
    // membuka layer Penerbangan.
    MAP_RADAR,
    MAP_FLIGHTS,
    SETTINGS
}

sealed interface InputSpec {
    data object None : InputSpec
    data object SingleImage : InputSpec
    data object MultipleImages : InputSpec
    data object SingleVideo : InputSpec
    data object MultipleVideos : InputSpec
    data object SingleAudio : InputSpec
    data object MultipleAudios : InputSpec
    data object SinglePdf : InputSpec
    data object MultiplePdfs : InputSpec
    data object ZipFile : InputSpec
    data object AnyFile : InputSpec
    data object VideoAndAudio : InputSpec
    data object VideoAndImage : InputSpec
    data object VideoAndSubtitle : InputSpec
    data object VideoAndMedia : InputSpec
    data object AudioAndImage : InputSpec
    data object AudioAndWatermarkAudio : InputSpec
    data object PdfAndImage : InputSpec
    data class TextInput(val hintId: String, val hintEn: String, val sample: String = "") : InputSpec
}

sealed class ToolParam {
    abstract val key: String
    abstract val labelId: String
    abstract val labelEn: String

    data class SliderParam(
        override val key: String,
        override val labelId: String,
        override val labelEn: String,
        val min: Float,
        val max: Float,
        val defaultValue: Float,
        val step: Float = 1f,
        val unit: String = ""
    ) : ToolParam()

    data class DropdownParam(
        override val key: String,
        override val labelId: String,
        override val labelEn: String,
        val options: List<String>,
        val defaultOption: String = options.firstOrNull().orEmpty()
    ) : ToolParam()

    data class ToggleParam(
        override val key: String,
        override val labelId: String,
        override val labelEn: String,
        val defaultValue: Boolean = false
    ) : ToolParam()

    data class TextParam(
        override val key: String,
        override val labelId: String,
        override val labelEn: String,
        val defaultValue: String = "",
        val placeholderId: String = "",
        val placeholderEn: String = ""
    ) : ToolParam()
}

data class ModelSpec(
    val id: String,
    val name: String,
    val sizeBytes: Long,
    val sizeLabel: String,
    val sha256: String = ""
)

/**
 * Pencarian kunci Key Vault (CORE-07) berdasarkan alias, untuk tool yang memakai kunci
 * vault tanpa membawa Room ke dalam kontrak tool (Fase G2-B, PDF-22).
 *
 * Implementasi tinggal di [com.harimu.app.core.data.WorkspaceRepository]; null di
 * [ToolContext] bila tool tidak memakai vault — mengikuti pola nullable yang sama
 * dengan `ai`/`models`/`apiCache`/`providerHealth`/`settings`.
 */
interface VaultKeyLookup {
    suspend fun byAlias(alias: String): VaultKeyEntity?
    suspend fun aliases(): List<String>
}

data class ToolContext(
    val appContext: Context,
    val storage: FileStorageManager,
    val isEnglish: Boolean,
    /** Klien AI Gateway; null pada tes/lingkungan tanpa container (tool cloud akan memberi error jelas). */
    val ai: AiClient? = null,
    /** Pengelola model on-device untuk unduh/checksum/hapus. */
    val models: ModelManager? = null,
    /** Cache respons API (F-6); null bila tool tidak memakai cache. */
    val apiCache: ApiCache? = null,
    /** Pencatat kesehatan provider pasif (F-7); null bila tool tidak mencatat. */
    val providerHealth: ProviderHealthRecorder? = null,
    /** Repository pengaturan (F-11); null bila tool tidak membaca override provider. */
    val settings: SettingsRepository? = null,
    /** Pencarian kunci Key Vault (G2-B, PDF-22); null bila tool tidak memakai vault. */
    val vaultKeys: VaultKeyLookup? = null
)

data class ToolInput(
    val uris: List<Uri> = emptyList(),
    val secondaryUri: Uri? = null,
    val textInput: String = "",
    val params: Map<String, Any> = emptyMap()
) {
    fun getString(key: String, default: String = ""): String = params[key]?.toString() ?: default

    fun getFloat(key: String, default: Float = 0f): Float = when (val v = params[key]) {
        is Number -> v.toFloat()
        is String -> v.toFloatOrNull() ?: default
        else -> default
    }

    fun getInt(key: String, default: Int = 0): Int = when (val v = params[key]) {
        is Number -> v.toInt()
        is String -> v.toDoubleOrNull()?.toInt() ?: default
        else -> default
    }

    fun getBoolean(key: String, default: Boolean = false): Boolean = when (val v = params[key]) {
        is Boolean -> v
        is String -> v.equals("true", ignoreCase = true)
        else -> default
    }
}

data class ToolOutputFile(
    val file: File,
    val mimeType: String,
    val displayName: String = file.name,
    val summary: String = ""
)

/** Satu titik deret waktu untuk grafik garis di hasil tool (B-01). */
data class ChartPoint(val label: String, val value: Double)

data class ToolResult(
    val outputs: List<ToolOutputFile> = emptyList(),
    val summary: String,
    val textOutput: String? = null,
    /**
     * Deret waktu opsional untuk grafik garis di tampilan hasil (mis. riwayat
     * kurs CORE-13). Tidak disimpan ke riwayat — saat hasil dibuka ulang dari
     * Riwayat, deretnya tetap ada sebagai tabel di [textOutput].
     */
    val chartSeries: List<ChartPoint>? = null,
    val chartTitle: String? = null
)

/** Satu provider alternatif untuk sebuah fungsi API (G-04/F-11). */
data class ProviderAlternative(val providerId: String, val displayName: String)

/**
 * Aksi terstruktur saat tool gagal (G-04): apa yang bisa dilakukan pengguna
 * selain "coba lagi". Saat ini satu jenis aksi — mencoba provider lain dari
 * rantai fungsi itu (override F-11). Nullable di [ToolProgress.Failed]:
 * null berarti tidak ada aksi (tool bukan tool rantai provider).
 */
sealed interface ToolFailureAction {
    data class TryOtherProvider(
        val functionId: String,
        val alternatives: List<ProviderAlternative>,
        /** Provider yang sedang dipaksa override; null berarti otomatis (seluruh rantai). */
        val currentOverrideProviderId: String?
    ) : ToolFailureAction
}

sealed interface ToolProgress {
    data object Queued : ToolProgress
    data class Running(val percent: Int, val message: String) : ToolProgress
    data class Done(val result: ToolResult) : ToolProgress
    data class Failed(val error: String, val action: ToolFailureAction? = null) : ToolProgress
}

interface Tool {
    val id: String
    val group: ToolGroup
    val icon: ImageVector
    val engineLabel: String
    val inputSpec: InputSpec
    val params: List<ToolParam> get() = emptyList()
    val isStub: Boolean get() = false
    val requiresNetwork: Boolean get() = false

    /**
     * True bila tool mengirim data pengguna ke luar perangkat dan karena itu wajib
     * meminta persetujuan unggah (Fase 11, S-6 — menutup celah Fase 7B).
     *
     * Consent BUKAN soal gateway saja: setiap tool yang mengirim data pengguna
     * (teks pencarian, koordinat, barcode, …) ke provider mana pun — gateway
     * maupun API langsung — wajib consent. Tool yang tidak mengirim data pengguna
     * (mis. Trivia, USGS, OpenLigaDB, F1: hanya membaca katalog publik) boleh
     * opt-out dengan `false`. Default true agar semua tool existing berperilaku
     * sama seperti sebelumnya.
     */
    val requiresUploadConsent: Boolean get() = true

    /**
     * Destinasi yang ditampilkan di dialog consent untuk tool API langsung
     * (Fase 11, S-6). Null = gateway yang dikonfigurasi (perilaku lama).
     * Wajib diisi bila tool langsung mengirim data pengguna dan
     * [requiresUploadConsent] true — agar pengguna menyetujui tujuan yang
     * sebenarnya, bukan host gateway.
     */
    val consentDestination: String? get() = null
    val requiresModel: ModelSpec? get() = null
    val dedicatedRoute: DedicatedScreenRoute? get() = null
    val heavyBackground: Boolean get() = false
    val plannedPhase: String get() = ""
    val aliasOfId: String? get() = null
    val titleRes: Int get() = 0
    val descriptionRes: Int get() = 0

    fun title(isEnglish: Boolean): String
    fun description(isEnglish: Boolean): String
    suspend fun run(ctx: ToolContext, input: ToolInput): Flow<ToolProgress>
}
