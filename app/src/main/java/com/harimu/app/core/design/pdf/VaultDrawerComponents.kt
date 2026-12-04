package com.harimu.app.core.design.pdf

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.harimu.app.R
import com.harimu.app.core.data.JobEntity
import com.harimu.app.core.design.FileInfo
import com.harimu.app.core.design.HariMuColors
import com.harimu.app.core.design.filesInfoState
import com.harimu.app.core.design.jobs.decodeJobOutputs
import com.harimu.app.core.files.FileStorageManager
import com.harimu.app.core.toolapi.Tool
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Stempel status dokumen di lemari Vault (Fase 7 — Vault Cabinet).
 *
 * Pemetaan `toolId` → stempel hidup di [stampForPdfTool] dan **terverifikasi
 * terhadap `feature/tools/PdfVaultTools.kt`** (lihat `VaultStampMappingTest`):
 * hanya PDF-09 (Kompres), PDF-10 (Enkripsi), dan PDF-22 (Tanda Tangan Digital)
 * yang menghasilkan klaim yang bisa dicap; semua tool lain → [ORIGINAL].
 */
enum class VaultStamp(val labelRes: Int) {
    /** Dokumen hasil tool tanpa klaim khusus (termasuk dekripsi/watermark/redaksi). */
    ORIGINAL(R.string.vault_stamp_original),

    /** Hasil PDF-09 "Kompres PDF" (ukuran sebelum→sesudah ada di `summary` job). */
    COMPRESSED(R.string.vault_stamp_compressed),

    /** Hasil PDF-10 "Enkripsi PDF" (AES-256). */
    ENCRYPTED(R.string.vault_stamp_encrypted),

    /**
     * Didefinisikan agar [StampBadge] bisa me-render-nya; sejak G2-B dikembalikan
     * [stampForPdfTool] untuk PDF-22 "Tanda Tangan Digital PDF" — satu-satunya tool
     * yang menandatangani dokumen secara digital (PDF-12 hanya menambah watermark,
     * bukan tanda tangan).
     */
    SIGNED(R.string.vault_stamp_signed)
}

/**
 * Pemetaan murni `toolId` → stempel, terverifikasi terhadap
 * `feature/tools/PdfVaultTools.kt` (2026-12-05):
 *
 * - PDF-09 "Kompres PDF" → [VaultStamp.COMPRESSED] (satu-satunya tool kompresi).
 * - PDF-10 "Enkripsi PDF" → [VaultStamp.ENCRYPTED] (satu-satunya tool enkripsi).
 * - PDF-22 "Tanda Tangan Digital PDF" → [VaultStamp.SIGNED] (satu-satunya tool
 *   tanda tangan kriptografis; G2-B — sebelumnya tidak ada tool yang menandatangani).
 * - PDF-11 "Dekripsi PDF" → [VaultStamp.ORIGINAL]: hasilnya justru TANPA
 *   enkripsi — mencap TERENKRIPSI adalah klaim palsu.
 * - PDF-12 "Tambah Watermark" → [VaultStamp.ORIGINAL]: watermark bukan tanda
 *   tangan digital — mencap DITANDATANGANI adalah klaim palsu.
 * - PDF-13 "Hapus Watermark" / PDF-14 "Redaksi Permanen" → [VaultStamp.ORIGINAL]:
 *   keduanya bukan enkripsi — mencap TERENKRIPSI adalah klaim palsu.
 * - Semua tool PDF lain + id tak dikenal → [VaultStamp.ORIGINAL].
 *
 * Menyimpang dari rencana §2.7 (yang menulis PDF-11/12 → DITANDATANGANI dan
 * PDF-13/14 → TERENKRIPSI): pemetaan rencana SALAH terhadap isi
 * `PdfVaultTools.kt` — keputusan dicatat di `docs/DECISIONS.md` butir 44.
 */
fun stampForPdfTool(toolId: String): VaultStamp = when (toolId) {
    "PDF-09" -> VaultStamp.COMPRESSED
    "PDF-10" -> VaultStamp.ENCRYPTED
    "PDF-22" -> VaultStamp.SIGNED
    else -> VaultStamp.ORIGINAL
}

/**
 * Satu laci lemari Vault: header baja dengan pelat kuningan (judul kategori +
 * jumlah alat) + pegangan + panah buka/tutup; isi tampil saat laci terbuka.
 * Status buka/tutup disimpan per [key] (pola `PdfCategorySection`).
 */
@Composable
fun VaultDrawer(
    title: String,
    icon: ImageVector,
    toolCount: Int,
    key: String,
    modifier: Modifier = Modifier,
    initiallyExpanded: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    var expanded by remember(key) { mutableStateOf(initiallyExpanded) }
    val openDescription = stringResource(R.string.vault_drawer_open)
    val closedDescription = stringResource(R.string.vault_drawer_closed)
    val steelBg = if (isSystemInDarkTheme()) HariMuColors.VaultDarkBg else HariMuColors.VaultLightBg

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { expanded = !expanded }
                .minimumInteractiveComponentSize()
                .semantics { stateDescription = if (expanded) openDescription else closedDescription }
                .testTag("vault_drawer_$key"),
            color = steelBg,
            border = BorderStroke(1.dp, HariMuColors.VaultBrass.copy(alpha = 0.55f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Pegangan laci: tiga garis pendek (dekoratif, bagian dari header).
                Column(
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.clearAndSetSemantics {}
                ) {
                    repeat(3) {
                        Box(
                            modifier = Modifier
                                .size(width = 18.dp, height = 2.dp)
                                .background(
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    RoundedCornerShape(1.dp)
                                )
                        )
                    }
                }
                // Pelat kuningan: nama kategori di atas kuningan, teks gelap (lolos AA).
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = HariMuColors.VaultBrass
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = HariMuColors.DeepObsidian,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = HariMuColors.DeepObsidian,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = HariMuColors.VaultBrass.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "$toolCount",
                        style = MaterialTheme.typography.labelSmall,
                        color = HariMuColors.VaultBrass,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        if (expanded) {
            content()
        }
    }
}

/**
 * Baris folder bertab: satu folder per tool dalam kategori. Mengetuk folder
 * membuka tool itu (routing yang sama dengan kartu launcher — `onToolClick`).
 * Folder = tab kecil di atas + badan berisi id mono + judul.
 */
@Composable
fun FolderTabRow(tools: List<Tool>, isEnglish: Boolean, onToolClick: (Tool) -> Unit, modifier: Modifier = Modifier) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(tools, key = { it.id }, contentType = { "tool" }) { tool ->
            Column(
                modifier = Modifier
                    .width(148.dp)
                    .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 6.dp, bottomEnd = 6.dp))
                    .clickable { onToolClick(tool) }
                    .minimumInteractiveComponentSize()
                    .testTag("vault_folder_tab_${tool.id}"),
                horizontalAlignment = Alignment.Start
            ) {
                // Lidah folder.
                Box(
                    modifier = Modifier
                        .size(width = 44.dp, height = 7.dp)
                        .background(
                            HariMuColors.VaultBrass.copy(alpha = 0.55f),
                            RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)
                        )
                )
                Surface(
                    shape = RoundedCornerShape(topEnd = 8.dp, bottomStart = 8.dp, bottomEnd = 8.dp),
                    color = HariMuColors.VaultBrass.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, HariMuColors.VaultBrass.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = tool.id,
                            style = MaterialTheme.typography.labelSmall,
                            color = HariMuColors.VaultBrass,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = tool.title(isEnglish),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            minLines = 2
                        )
                    }
                }
            }
        }
    }
}

/** Cap miring ala stempel karet: border + teks warna stempel, dimiringkan −8°. */
@Composable
fun StampBadge(stamp: VaultStamp, modifier: Modifier = Modifier) {
    val (borderColor, textColor) = when (stamp) {
        VaultStamp.ENCRYPTED, VaultStamp.SIGNED -> HariMuColors.VaultStampRed to HariMuColors.VaultStampRed
        VaultStamp.COMPRESSED -> HariMuColors.VaultSealGreen to HariMuColors.VaultSealGreen
        VaultStamp.ORIGINAL -> MaterialTheme.colorScheme.outline to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        modifier = modifier.rotate(-8f),
        shape = RoundedCornerShape(4.dp),
        color = Color.Transparent,
        border = BorderStroke(1.5.dp, borderColor)
    ) {
        Text(
            text = stringResource(stamp.labelRes).uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = textColor,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

/**
 * Daftar dokumen hasil job PDF yang SUCCEEDED di satu laci: nama berkas +
 * stempel (dari `toolId` job) + ukuran mono — atau teks `job_file_missing`
 * bila berkas output sudah tidak ada (tanpa tombol mati: baris hanya tampil).
 * Status berkas dibaca di IO lewat [filesInfoState] (pola A5-B10), bukan saat
 * komposisi; sebelum baca pertama selesai ukuran dikosongkan (bukan ditebak).
 */
@Composable
fun VaultDocumentSection(categoryName: String, documents: List<JobEntity>, modifier: Modifier = Modifier) {
    if (documents.isEmpty()) return
    val shown = documents.take(5)
    val outputs = remember(documents) { shown.map { decodeJobOutputs(it).firstOrNull()?.file } }
    val filesInfo by filesInfoState(
        files = outputs.filterNotNull(),
        refreshKey = documents.maxOfOrNull { it.updatedAt }
    )
    val infoByFile: Map<String, FileInfo> = if (filesInfo.loaded) {
        filesInfo.infos.associateBy { it.file.absolutePath }
    } else {
        emptyMap()
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("vault_documents_$categoryName"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(start = 4.dp, top = 4.dp)
        ) {
            Text(
                text = stringResource(R.string.vault_documents_title),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Surface(
                shape = RoundedCornerShape(100.dp),
                color = HariMuColors.VaultBrass.copy(alpha = 0.16f)
            ) {
                Text(
                    text = "${documents.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = HariMuColors.VaultBrass,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
        shown.forEach { job ->
            val output = decodeJobOutputs(job).firstOrNull()
            val file = output?.file
            val info = file?.let { infoByFile[it.absolutePath] }
            VaultDocumentRow(
                job = job,
                displayName = output?.displayName?.takeIf { it.isNotBlank() }
                    ?: file?.name?.takeIf { it.isNotBlank() }
                    ?: job.toolTitle,
                sizeText = when {
                    !filesInfo.loaded -> ""
                    info == null || !info.exists -> ""
                    else -> FileStorageManager.companionFormatBytes(info.sizeBytes)
                },
                fileMissing = filesInfo.loaded && (info == null || !info.exists)
            )
        }
        if (documents.size > shown.size) {
            Text(
                text = stringResource(R.string.vault_documents_more, documents.size - shown.size),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp)
            )
        }
    }
}

@Composable
private fun VaultDocumentRow(
    job: JobEntity,
    displayName: String,
    sizeText: String,
    fileMissing: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("vault_doc_${job.jobId}"),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.PictureAsPdf,
                contentDescription = null,
                tint = HariMuColors.VaultBrass,
                modifier = Modifier.size(20.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (fileMissing) {
                        stringResource(R.string.job_file_missing)
                    } else if (sizeText.isBlank()) {
                        job.toolTitle
                    } else {
                        "${job.toolTitle} • $sizeText"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (fileMissing) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            StampBadge(stamp = stampForPdfTool(job.toolId))
        }
    }
}

/**
 * Dial kombinasi dekoratif kecil untuk header brankas — STATIS, bukan kontrol
 * fungsional: lingkaran kuningan + 12 takik + jarum tetap di 40°. Tidak ada
 * interaksi, tidak ada animasi, disembunyikan dari TalkBack.
 */
@Composable
fun VaultDial(modifier: Modifier = Modifier) {
    val brass = HariMuColors.VaultBrass
    val red = HariMuColors.VaultStampRed
    Canvas(
        modifier = modifier
            .size(56.dp)
            .clearAndSetSemantics {}
    ) {
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        drawCircle(
            color = brass,
            radius = radius,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx())
        )
        drawCircle(color = brass, radius = 3.dp.toPx(), center = center)
        for (tick in 0 until 12) {
            val angle = tick * 30f * PI.toFloat() / 180f - PI.toFloat() / 2f
            val outer = Offset(
                center.x + (radius - 3.dp.toPx()) * cos(angle),
                center.y + (radius - 3.dp.toPx()) * sin(angle)
            )
            val inner = Offset(
                center.x + (radius - 9.dp.toPx()) * cos(angle),
                center.y + (radius - 9.dp.toPx()) * sin(angle)
            )
            drawLine(color = brass, start = inner, end = outer, strokeWidth = 2.dp.toPx())
        }
        val pointerAngle = 40f * PI.toFloat() / 180f - PI.toFloat() / 2f
        drawLine(
            color = red,
            start = center,
            end = Offset(
                center.x + (radius - 12.dp.toPx()) * cos(pointerAngle),
                center.y + (radius - 12.dp.toPx()) * sin(pointerAngle)
            ),
            strokeWidth = 2.5.dp.toPx()
        )
    }
}
