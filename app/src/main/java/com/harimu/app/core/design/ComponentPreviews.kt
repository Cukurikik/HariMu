package com.harimu.app.core.design

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.harimu.app.R
import com.harimu.app.core.data.EditorClipSpec
import com.harimu.app.core.data.HistoryEntity
import com.harimu.app.core.data.JobEntity
import com.harimu.app.core.design.audio.RotaryKnob
import com.harimu.app.core.design.audio.TapeDeckPanel
import com.harimu.app.core.design.converter.ConveyorProgress
import com.harimu.app.core.design.converter.FormatChip
import com.harimu.app.core.design.converter.PipelineArrowDown
import com.harimu.app.core.design.converter.StationCard
import com.harimu.app.core.design.home.DashboardKpiDisplay
import com.harimu.app.core.design.home.DashboardKpiGrid
import com.harimu.app.core.design.home.QuickAccessGrid
import com.harimu.app.core.design.home.RecentActivityList
import com.harimu.app.core.design.home.RunningJobsChip
import com.harimu.app.core.design.image.OperationStackPanel
import com.harimu.app.core.design.jobs.JobCenterFilter
import com.harimu.app.core.design.jobs.JobFilterChips
import com.harimu.app.core.design.jobs.JobRow
import com.harimu.app.core.design.jobs.JobStatusCounts
import com.harimu.app.core.design.jobs.JobStatusSummary
import com.harimu.app.core.design.nusantara.MapQuakePin
import com.harimu.app.core.design.nusantara.NusantaraCityCard
import com.harimu.app.core.design.nusantara.NusantaraMapView
import com.harimu.app.core.design.nusantara.PRESET_CITIES
import com.harimu.app.core.design.nusantara.parseMapAsset
import com.harimu.app.core.design.pdf.FolderTabRow
import com.harimu.app.core.design.pdf.StampBadge
import com.harimu.app.core.design.pdf.VaultDial
import com.harimu.app.core.design.pdf.VaultDrawer
import com.harimu.app.core.design.pdf.VaultStamp
import com.harimu.app.core.design.video.InspectorSection
import com.harimu.app.core.design.video.VideoToolToolbar
import com.harimu.app.core.design.video.buildVideoToolbarItems
import com.harimu.app.core.image.ImageOperation
import com.harimu.app.core.image.ImageOperationStack
import com.harimu.app.core.jobs.ToolJobWorker
import com.harimu.app.core.nusantara.Earthquake
import com.harimu.app.core.nusantara.WeatherForecast
import com.harimu.app.core.nusantara.WeatherLocation
import com.harimu.app.core.nusantara.WeatherSlot
import com.harimu.app.core.prayer.PrayerSchedule
import com.harimu.app.core.toolapi.ToolGroup
import com.harimu.app.core.toolapi.ToolRegistry
import com.harimu.app.feature.home.RecentActivityItem
import com.harimu.app.feature.studios.ImageOperationStackUiState
import java.text.SimpleDateFormat
import java.util.Locale

@Preview(showBackground = true, name = "ToolCard Light")
@Preview(
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    fontScale = 1.4f,
    name = "ToolCard Dark LargeFont"
)
@Composable
private fun PreviewToolCard() {
    HariMuTheme(themeMode = ThemeMode.SYSTEM, isSystemDark = false) {
        Column(
            modifier = Modifier.padding(HariMuThemeTokens.spacing.sm),
            verticalArrangement = Arrangement.spacedBy(HariMuThemeTokens.spacing.xs)
        ) {
            ToolCard(
                id = "VID-01",
                title = "Potong Video",
                description = "Potong segmen video MP4 secara cepat lewat MediaMuxer tanpa render ulang.",
                engineLabel = "M3/NAT",
                icon = Icons.Filled.ContentCut,
                accent = HariMuColors.GroupVideo,
                isFavorite = true,
                onClick = {},
                onToggleFavorite = {}
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview(showBackground = true, name = "Chrome & Surfaces Light")
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Chrome & Surfaces AMOLED")
@Composable
private fun PreviewChromeAndSurfaces() {
    HariMuTheme(themeMode = ThemeMode.AMOLED, isSystemDark = true) {
        Column(
            modifier = Modifier.padding(HariMuThemeTokens.spacing.sm),
            verticalArrangement = Arrangement.spacedBy(HariMuThemeTokens.spacing.sm)
        ) {
            HariMuTopBar(
                title = "Pro Video Editor",
                subtitle = "198 tools • On-device",
                onBack = {}
            )
            HariMuSectionCard {
                Text("Section Card", style = MaterialTheme.typography.titleMedium)
                HariMuInsetPanel {
                    Text(
                        "Inset Panel (surfaceContainerLow) menghindari kartu bersarang.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            HariMuElevatedCard {
                Text("Elevated Card", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Preview(showBackground = true, name = "Buttons, Inputs & Search Light")
@Composable
private fun PreviewButtonsAndInputs() {
    HariMuTheme(themeMode = ThemeMode.LIGHT, isSystemDark = false) {
        Column(
            modifier = Modifier.padding(HariMuThemeTokens.spacing.sm),
            verticalArrangement = Arrangement.spacedBy(HariMuThemeTokens.spacing.sm)
        ) {
            HariMuSearchBar(
                query = "compress pdf",
                onQueryChange = {}
            )
            HariMuTextField(
                value = "HariMu_Project_01",
                onValueChange = {},
                label = "Nama Proyek"
            )
            HariMuPrimaryButton(
                text = "Jalankan Tool",
                onClick = {},
                icon = Icons.Filled.PlayArrow,
                modifier = Modifier.fillMaxWidth()
            )
            HariMuSecondaryButton(
                text = "Simpan Pengaturan",
                onClick = {},
                icon = Icons.Filled.Check,
                modifier = Modifier.fillMaxWidth()
            )
            HariMuDestructiveButton(
                text = "Hapus Riwayat",
                onClick = {},
                icon = Icons.Filled.Delete,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Preview(showBackground = true, name = "Status Banners")
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Status Banners Dark")
@Composable
private fun PreviewStatusBanners() {
    HariMuTheme(themeMode = ThemeMode.SYSTEM, isSystemDark = false) {
        Column(
            modifier = Modifier.padding(HariMuThemeTokens.spacing.sm),
            verticalArrangement = Arrangement.spacedBy(HariMuThemeTokens.spacing.xs)
        ) {
            HariMuStatusBanner(
                message = "Semua operasi berjalan lokal di perangkat.",
                tone = StatusTone.INFO
            )
            HariMuStatusBanner(
                message = "File berhasil diekspor ke folder pilihan.",
                tone = StatusTone.SUCCESS
            )
            HariMuStatusBanner(
                message = "Video berdurasi > 20 detik akan diproses per segmen.",
                tone = StatusTone.WARNING
            )
            HariMuStatusBanner(
                message = "Berkas tidak dapat dibuka atau rusak.",
                tone = StatusTone.ERROR,
                actionLabel = "Coba Lagi",
                onAction = {}
            )
        }
    }
}

@Preview(showBackground = true, name = "GroupHeader Dark")
@Composable
private fun PreviewGroupHeader() {
    HariMuTheme(themeMode = ThemeMode.DARK, isSystemDark = true) {
        GroupHeader(
            title = "Video Forge",
            subtitle = "Potong, gabung, ekstrak audio & frame",
            toolCount = 30,
            icon = Icons.Filled.Videocam,
            accent = HariMuColors.GroupVideo,
            modifier = Modifier.padding(HariMuThemeTokens.spacing.sm)
        )
    }
}

@Preview(showBackground = true, name = "Param Controls")
@Composable
private fun PreviewParamControls() {
    HariMuTheme(themeMode = ThemeMode.LIGHT, isSystemDark = false) {
        Column(
            modifier = Modifier.padding(HariMuThemeTokens.spacing.sm),
            verticalArrangement = Arrangement.spacedBy(HariMuThemeTokens.spacing.sm)
        ) {
            ParamSlider(
                label = "Kualitas Kompresi",
                value = 85f,
                min = 20f,
                max = 100f,
                unit = "%",
                onValueChange = {}
            )
            ParamDropdown(
                label = "Format Tujuan",
                options = listOf("PNG", "JPG", "WEBP", "PDF"),
                selectedOption = "WEBP",
                onOptionSelected = {}
            )
            ParamToggle(
                label = "Hapus metadata EXIF otomatis",
                subtitle = "Lindungi lokasi dan informasi perangkat sebelum dibagikan",
                checked = true,
                onCheckedChange = {}
            )
        }
    }
}

@Preview(showBackground = true, name = "FilePickerField AMOLED")
@Composable
private fun PreviewFilePickerField() {
    HariMuTheme(themeMode = ThemeMode.AMOLED, isSystemDark = true) {
        FilePickerField(
            title = "File Masukan",
            buttonLabel = "Pilih File",
            selectedFiles = listOf("sample_video.mp4", "overlay.png"),
            onPickClick = {},
            modifier = Modifier.padding(HariMuThemeTokens.spacing.sm)
        )
    }
}

@Preview(showBackground = true, name = "ProgressSheet Dark")
@Composable
private fun PreviewProgressSheet() {
    HariMuTheme(themeMode = ThemeMode.DARK, isSystemDark = true) {
        ProgressSheet(
            percent = 64,
            message = "Memproses frame video...",
            onCancel = {},
            modifier = Modifier.padding(HariMuThemeTokens.spacing.sm)
        )
    }
}

@Preview(showBackground = true, name = "ResultCard Light")
@Preview(showBackground = true, fontScale = 1.4f, name = "ResultCard LargeFont")
@Composable
private fun PreviewResultCard() {
    HariMuTheme(themeMode = ThemeMode.LIGHT, isSystemDark = false) {
        ResultCard(
            summary = "HariMu_IMG_20261123.png (1.2 MB)",
            onOpen = {},
            onShare = {},
            onSave = {},
            onUploadToCloud = {},
            modifier = Modifier.padding(HariMuThemeTokens.spacing.sm)
        )
    }
}

@Preview(showBackground = true, name = "Empty & Error States Dark")
@Composable
private fun PreviewEmptyAndErrorStates() {
    HariMuTheme(themeMode = ThemeMode.DARK, isSystemDark = true) {
        Column(
            modifier = Modifier.padding(HariMuThemeTokens.spacing.sm),
            verticalArrangement = Arrangement.spacedBy(HariMuThemeTokens.spacing.sm)
        ) {
            EmptyState(
                icon = Icons.Filled.History,
                title = "Belum Ada Riwayat",
                subtitle = "Hasil ekspor dari tool akan muncul di sini.",
                actionLabel = "Jelajahi Katalog",
                onAction = {}
            )
            ErrorState(
                message = "Format berkas tidak didukung atau rusak.",
                onRetry = {}
            )
        }
    }
}

@Preview(showBackground = true, name = "ModelDownloadDialog Light")
@Composable
private fun PreviewModelDownloadDialog() {
    HariMuTheme(themeMode = ThemeMode.LIGHT, isSystemDark = false) {
        ModelDownloadDialog(
            modelName = "U2-Net Segmentasi",
            modelSizeLabel = "42 MB",
            onConfirmDownload = {},
            onDismiss = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 840, heightDp = 360, name = "Responsive Container Expanded")
@Composable
private fun PreviewResponsiveContainer() {
    HariMuTheme(themeMode = ThemeMode.LIGHT, isSystemDark = false) {
        HariMuResponsiveContainer(maxWidth = HariMuThemeTokens.layout.formMaxWidth) {
            HariMuSectionCard {
                Text("Tablet Centered Form Surface", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Max width 640.dp prevents awkward edge-to-edge stretching on tablets.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// UI/UX Redesign Fase 1 — komponen bersama (KpiComponents, StatusComponents).

@Preview(showBackground = true, name = "KpiCard Light")
@Preview(
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    fontScale = 1.4f,
    name = "KpiCard Dark LargeFont"
)
@Composable
private fun PreviewKpiCard() {
    HariMuTheme(themeMode = ThemeMode.SYSTEM, isSystemDark = false) {
        Column(
            modifier = Modifier.padding(HariMuThemeTokens.spacing.sm),
            verticalArrangement = Arrangement.spacedBy(HariMuThemeTokens.spacing.sm)
        ) {
            KpiCard(
                label = "Tool Dipakai Minggu Ini",
                value = "128",
                delta = "+12 dari minggu lalu",
                deltaTone = StatusTone.SUCCESS,
                sparklineValues = listOf(2f, 5f, 3f, 8f, 6f, 9f),
                onClick = {}
            )
            KpiCard(
                label = "Penyimpanan Terpakai",
                value = "2,1 GB"
            )
        }
    }
}

@Preview(showBackground = true, name = "Status Strip & Job Chips Light")
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Status Strip & Job Chips AMOLED")
@Composable
private fun PreviewStatusComponents() {
    HariMuTheme(themeMode = ThemeMode.AMOLED, isSystemDark = true) {
        Column(
            modifier = Modifier.padding(HariMuThemeTokens.spacing.sm),
            verticalArrangement = Arrangement.spacedBy(HariMuThemeTokens.spacing.sm)
        ) {
            SystemStatusStrip(
                items = listOf(
                    SystemStatusItem("Gateway", "LIVE", StatusTone.SUCCESS),
                    SystemStatusItem("Penyimpanan", "2,1 GB / 8 GB", StatusTone.INFO),
                    SystemStatusItem("Tema", "Gelap", StatusTone.WARNING),
                    SystemStatusItem("Sinkron", "Gagal", StatusTone.ERROR)
                )
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(HariMuThemeTokens.spacing.xs)
            ) {
                JobStatusChip(JobDisplayStatus.RUNNING, percent = 62)
                JobStatusChip(JobDisplayStatus.QUEUED)
                JobStatusChip(JobDisplayStatus.SUCCEEDED)
                JobStatusChip(JobDisplayStatus.FAILED)
            }
        }
    }
}

@Preview(showBackground = true, name = "Job Room Dark")
@Preview(showBackground = true, fontScale = 1.4f, name = "Job Room Dark LargeFont")
@Composable
private fun PreviewJobRoom() {
    val now = System.currentTimeMillis()
    val dateFormatter = SimpleDateFormat("dd MMM HH:mm", Locale.forLanguageTag("id"))
    HariMuTheme(themeMode = ThemeMode.DARK, isSystemDark = true) {
        Column(
            modifier = Modifier.padding(HariMuThemeTokens.spacing.sm),
            verticalArrangement = Arrangement.spacedBy(HariMuThemeTokens.spacing.sm)
        ) {
            JobStatusSummary(
                summary = JobStatusCounts(running = 2, queued = 5, succeeded = 46, failed = 1),
                selected = null,
                onSelect = {}
            )
            JobFilterChips(
                selected = JobCenterFilter.ALL,
                summary = JobStatusCounts(running = 2, queued = 5, succeeded = 46, failed = 1),
                uploadCount = 3,
                onSelect = {}
            )
            JobRow(
                job = JobEntity(
                    jobId = "preview-running",
                    workRequestId = "",
                    toolId = "VID-08",
                    toolTitle = "Kompres Video",
                    groupName = "VIDEO",
                    isDummy = true,
                    status = ToolJobWorker.STATUS_RUNNING,
                    progressPercent = 62,
                    progressMessage = "Encoding 62%",
                    inputSummary = "liburan.mp4",
                    startedAt = now - 100_000L,
                    updatedAt = now
                ),
                canRetry = false,
                isEnglish = false,
                dateFormatter = dateFormatter,
                onCancel = {},
                onOpenTool = {},
                onOpenDetails = {}
            )
            JobRow(
                job = JobEntity(
                    jobId = "preview-failed",
                    workRequestId = "",
                    toolId = "AUD-11",
                    toolTitle = "Ekstrak Audio",
                    groupName = "AUDIO",
                    isDummy = true,
                    status = ToolJobWorker.STATUS_FAILED,
                    errorMessage = "File rusak",
                    isRetryable = true,
                    startedAt = now - 45_000L,
                    updatedAt = now - 5_000L
                ),
                canRetry = true,
                isEnglish = false,
                dateFormatter = dateFormatter,
                onRetry = {},
                onOpenTool = {},
                onOpenDetails = {}
            )
        }
    }
}

@Preview(showBackground = true, name = "Video Tool Toolbar Light")
@Preview(
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    name = "Video Tool Toolbar Dark"
)
@Composable
private fun PreviewVideoToolToolbar() {
    val sampleClip = EditorClipSpec(
        id = "preview-clip",
        uriString = "file:///preview.mp4",
        displayName = "Liburan.mp4",
        durationMs = 30_000L,
        trimStartMs = 5_000L,
        trimEndMs = 25_000L,
        speed = 1.0f,
        rotationDeg = 0,
        muteAudio = false
    )
    Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(text = "Toolbar — tanpa fokus", style = MaterialTheme.typography.labelLarge)
        VideoToolToolbar(
            items = buildVideoToolbarItems(sampleClip),
            focusedSection = null,
            onTargetSelected = {}
        )
        Text(text = "Toolbar — Potong fokus (Trim)", style = MaterialTheme.typography.labelLarge)
        VideoToolToolbar(
            items = buildVideoToolbarItems(sampleClip),
            focusedSection = InspectorSection.Trim,
            onTargetSelected = {}
        )
    }
}

@Preview(showBackground = true, name = "Analog Tape Deck Light")
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Analog Tape Deck Dark")
@Composable
private fun PreviewAnalogTapeDeck() {
    Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        TapeDeckPanel(
            leftLevel = 0.62f,
            rightLevel = 0.55f,
            leftReelAngle = 120f,
            rightReelAngle = 200f,
            projectTitle = "Proyek Audio",
            activeClipName = "rekaman-01.wav",
            timecode = "00:12",
            isPlaying = true
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            RotaryKnob(
                value = 1f,
                valueRange = 0f..2f,
                onValueChange = {},
                label = stringResource(R.string.tape_knob_volume),
                valueText = "1.00x",
                knobId = "preview_volume"
            )
            RotaryKnob(
                value = 0f,
                valueRange = -1f..1f,
                onValueChange = {},
                label = stringResource(R.string.tape_knob_pan),
                valueText = "C",
                knobId = "preview_pan"
            )
            RotaryKnob(
                value = 3f,
                valueRange = -24f..24f,
                onValueChange = {},
                label = stringResource(R.string.tape_knob_gain),
                valueText = "+3 dB",
                knobId = "preview_gain"
            )
        }
    }
}

@Preview(showBackground = true, name = "Pipeline Factory Light")
@Preview(
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    name = "Pipeline Factory Dark"
)
@Composable
private fun PreviewPipelineFactory() {
    HariMuTheme(themeMode = ThemeMode.SYSTEM, isSystemDark = false) {
        Column(
            modifier = Modifier.padding(HariMuThemeTokens.spacing.sm),
            verticalArrangement = Arrangement.spacedBy(HariMuThemeTokens.spacing.xs)
        ) {
            StationCard(
                number = "01",
                title = stringResource(R.string.pipeline_station_input),
                subtitle = stringResource(R.string.pipeline_station_input_sub)
            ) {
                FormatChip(sourceExt = "mp4", targetExt = "mp3")
            }
            PipelineArrowDown()
            StationCard(
                number = "02",
                title = stringResource(R.string.pipeline_station_machine),
                subtitle = stringResource(R.string.pipeline_station_machine_sub)
            ) {
                ConveyorProgress(
                    job = JobEntity(
                        jobId = "preview-1",
                        workRequestId = "00000000-0000-0000-0000-000000000001",
                        toolId = "CNV-01",
                        toolTitle = "Video to MP3",
                        groupName = ToolGroup.CONVERTER.name,
                        isDummy = false,
                        status = ToolJobWorker.STATUS_RUNNING,
                        progressPercent = 42,
                        progressMessage = "Mengonversi…"
                    )
                )
            }
            PipelineArrowDown()
            StationCard(
                number = "03",
                title = stringResource(R.string.pipeline_station_output),
                subtitle = stringResource(R.string.pipeline_station_output_sub)
            ) {
                FormatChip(sourceExt = null, targetExt = "mp3")
            }
        }
    }
}

@Preview(showBackground = true, name = "Vault Cabinet Light")
@Preview(
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    name = "Vault Cabinet Dark"
)
@Composable
private fun PreviewVaultCabinet() {
    HariMuTheme(themeMode = ThemeMode.SYSTEM, isSystemDark = false) {
        Column(
            modifier = Modifier.padding(HariMuThemeTokens.spacing.sm),
            verticalArrangement = Arrangement.spacedBy(HariMuThemeTokens.spacing.xs)
        ) {
            VaultDial()
            VaultDrawer(
                title = stringResource(R.string.pdf_vault_cat_security),
                icon = Icons.Filled.Lock,
                toolCount = 5,
                key = "SECURITY_PRIVACY"
            ) {
                FolderTabRow(
                    tools = listOfNotNull(
                        ToolRegistry.findById("PDF-10"),
                        ToolRegistry.findById("PDF-11"),
                        ToolRegistry.findById("PDF-14")
                    ),
                    isEnglish = false,
                    onToolClick = {}
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(HariMuThemeTokens.spacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StampBadge(stamp = VaultStamp.ENCRYPTED)
                    StampBadge(stamp = VaultStamp.COMPRESSED)
                    StampBadge(stamp = VaultStamp.ORIGINAL)
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "Nusantara Map Light")
@Composable
private fun PreviewNusantaraMap() {
    HariMuTheme(themeMode = ThemeMode.SYSTEM, isSystemDark = false) {
        Column(
            modifier = Modifier.padding(HariMuThemeTokens.spacing.sm),
            verticalArrangement = Arrangement.spacedBy(HariMuThemeTokens.spacing.xs)
        ) {
            NusantaraMapView(
                asset = previewMapAsset(),
                pins = previewQuakePins(),
                cities = PRESET_CITIES,
                selectedCity = PRESET_CITIES[0],
                cityWeather = mapOf(
                    "3173020004" to previewForecast()
                ),
                showQuakes = true,
                showWeather = true,
                showPrayer = true,
                selectedPin = null,
                onCitySelected = {},
                onPinSelected = {},
                modifier = Modifier.height(320.dp)
            )
        }
    }
}

@Preview(showBackground = true, name = "Nusantara City Card Light")
@Composable
private fun PreviewNusantaraCityCard() {
    HariMuTheme(themeMode = ThemeMode.SYSTEM, isSystemDark = false) {
        Column(modifier = Modifier.padding(HariMuThemeTokens.spacing.sm)) {
            NusantaraCityCard(
                city = PRESET_CITIES[0],
                schedule = PrayerSchedule(
                    cityId = "1",
                    city = "Jakarta",
                    region = "DKI Jakarta",
                    dateLabel = "Rabu, 21/01/2026",
                    isoDate = "2026-01-21",
                    imsak = "04:30",
                    subuh = "04:40",
                    terbit = "05:55",
                    dhuha = "06:20",
                    dzuhur = "12:00",
                    ashar = "15:15",
                    maghrib = "18:00",
                    isya = "19:10"
                ),
                isPrayerLoading = false,
                prayerError = null,
                forecast = previewForecast(),
                nearestQuake = previewQuakePins().firstOrNull(),
                isEnglish = false,
                onOpenPrayer = {},
                onOpenWeather = {}
            )
        }
    }
}

/** Aset contoh untuk preview peta: dua poligon kasar (Sumatra + Jawa), BUKAN data produksi. */
private fun previewMapAsset() = parseMapAsset(
    "{\"bbox\":[95.0,-11.0,141.0,6.0],\"polygons\":[" +
        "[[95.0,5.0],[100.0,0.0],[105.0,-5.0],[100.0,-6.0],[95.0,-1.0]]," +
        "[[105.0,-6.0],[110.0,-7.0],[114.0,-8.0],[112.0,-9.0],[106.0,-8.0]]]}"
)

/** Pin contoh untuk preview peta (data contoh, bukan gempa nyata). */
private fun previewQuakePins() = listOf(
    MapQuakePin(
        quake = Earthquake(
            magnitude = "5.2",
            depth = "10 km",
            region = "Contoh: Kendari",
            date = "21 Jan 2026",
            time = "10:00:00 WIB",
            dateTime = "2026-01-21T10:00:00+07:00",
            coordinates = "-3.98,121.75",
            potential = "",
            felt = "",
            shakemap = ""
        ),
        lat = -3.98,
        lon = 121.75,
        magnitude = 5.2,
        isRecent = true
    ),
    MapQuakePin(
        quake = Earthquake(
            magnitude = "4.1",
            depth = "12 km",
            region = "Contoh: Jakarta",
            date = "20 Jan 2026",
            time = "08:00:00 WIB",
            dateTime = "2026-01-20T08:00:00+07:00",
            coordinates = "-6.20,106.84",
            potential = "",
            felt = "",
            shakemap = ""
        ),
        lat = -6.20,
        lon = 106.84,
        magnitude = 4.1,
        isRecent = false
    )
)

/** Prakiraan contoh untuk preview kartu kota (data contoh, bukan prakiraan nyata). */
private fun previewForecast() = WeatherForecast(
    location = WeatherLocation(
        adm4 = "3173020004",
        province = "DKI Jakarta",
        city = "Kota Jakarta Pusat",
        district = "Menteng",
        village = "Gondangdia"
    ),
    slots = listOf(
        WeatherSlot(
            localTime = "2026-01-21T12:00:00+07:00",
            temperatureC = 28,
            humidityPercent = 75,
            conditionId = "1",
            conditionEn = "Clear",
            windSpeed = "10",
            iconUrl = "",
            conditionDescId = "Cerah"
        )
    )
)

@Preview(showBackground = true, name = "Operation Stack Panel Light")
@Composable
private fun PreviewOperationStackPanel() {
    HariMuTheme(themeMode = ThemeMode.SYSTEM, isSystemDark = false) {
        Column(modifier = Modifier.padding(HariMuThemeTokens.spacing.sm)) {
            OperationStackPanel(
                state = ImageOperationStackUiState(
                    sourceWidth = 1600,
                    sourceHeight = 900,
                    stack = ImageOperationStack(
                        operations = listOf(
                            ImageOperation.Crop(id = "op1", ratioLabel = "16:9"),
                            ImageOperation.Resize(id = "op2", scalePercent = 50),
                            ImageOperation.Compress(id = "op3", format = "JPG", quality = 85, enabled = false),
                            ImageOperation.Watermark(id = "op4", text = "HariMu", opacityPercent = 60)
                        )
                    ),
                    estimatedSizeText = "Perkiraan: 312 KB • 800 × 450"
                ),
                onToggleStack = {},
                onToggleOp = {},
                onMoveOp = { _, _ -> },
                onRemoveOp = {},
                onUpdateOp = {},
                onAddStep = {}
            )
        }
    }
}

/**
 * Fase 10 — preview Dashboard (Fase 2) yang selama ini belum ada: grid KPI +
 * chip job berjalan + Akses Cepat + Aktivitas Terbaru, dengan data contoh
 * (bukan data nyata — hanya untuk render preview).
 */
@Preview(showBackground = true, name = "Dashboard Light")
@Preview(showBackground = true, fontScale = 1.4f, name = "Dashboard LargeFont")
@Composable
private fun PreviewDashboard() {
    HariMuTheme(themeMode = ThemeMode.SYSTEM, isSystemDark = false) {
        Column(
            modifier = Modifier.padding(HariMuThemeTokens.spacing.sm),
            verticalArrangement = Arrangement.spacedBy(HariMuThemeTokens.spacing.sm)
        ) {
            DashboardKpiGrid(
                toolsUsed = DashboardKpiDisplay(
                    label = "Tool Dipakai",
                    value = "12",
                    countUpTarget = 12,
                    delta = "+3",
                    deltaTone = StatusTone.SUCCESS,
                    sparkline = listOf(0.2f, 0.4f, 0.3f, 0.6f, 0.5f, 0.8f, 1f),
                    testTag = "preview_kpi_tools"
                ),
                jobsCompleted = DashboardKpiDisplay(
                    label = "Job Selesai",
                    value = "46",
                    delta = "+5",
                    deltaTone = StatusTone.SUCCESS,
                    testTag = "preview_kpi_jobs"
                ),
                storage = DashboardKpiDisplay(
                    label = "Penyimpanan",
                    value = "2,1 GB",
                    testTag = "preview_kpi_storage"
                ),
                aiQuota = DashboardKpiDisplay(
                    label = "Kuota AI",
                    value = "62%",
                    delta = "38% tersisa",
                    deltaTone = StatusTone.INFO,
                    testTag = "preview_kpi_quota"
                ),
                columns = 2
            )
            RunningJobsChip(activeCount = 2, attentionCount = 1, onClick = {})
            QuickAccessGrid(
                favoriteTools = listOfNotNull(
                    ToolRegistry.findById("VID-01"),
                    ToolRegistry.findById("IMG-06")
                ),
                isEnglish = false,
                isLoading = false,
                onOpenTool = {},
                onToggleFavorite = {},
                onOpenFavorites = {},
                columns = 2
            )
            RecentActivityList(
                items = listOf(
                    RecentActivityItem(
                        history = HistoryEntity(
                            toolId = "VID-01",
                            toolTitle = "Potong Video",
                            groupName = "VIDEO",
                            outputPath = "",
                            outputName = "video.mp4",
                            mimeType = "video/mp4",
                            fileSizeBytes = 1024,
                            summary = "Selesai"
                        ),
                        hasOutputFile = false
                    )
                ),
                isLoading = false,
                onOpenItem = {},
                onShareItem = {}
            )
        }
    }
}
