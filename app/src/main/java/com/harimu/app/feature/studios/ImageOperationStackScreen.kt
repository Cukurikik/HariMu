package com.harimu.app.feature.studios

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.PhotoSizeSelectLarge
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.invisibleToUser
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.harimu.app.AppContainer
import com.harimu.app.R
import com.harimu.app.core.data.AppSettings
import com.harimu.app.core.design.HariMuColors
import com.harimu.app.core.design.image.OperationStackPanel
import com.harimu.app.core.image.ImageOperation
import com.harimu.app.core.toolapi.ToolOutputFile
import com.harimu.app.core.toolapi.ToolProgress
import com.harimu.app.feature.toolscreen.openFile
import com.harimu.app.feature.toolscreen.saveFile
import com.harimu.app.feature.toolscreen.shareFile
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Fase 9 — layar Tumpukan Operasi: SATU gambar + urutan operasi.
 *
 * BUKAN Image Matrix: tidak ada lapisan komposisi/kanvas/undo. Ekspor
 * memakai engine yang sama (ImageIO) tetapi TIDAK mencatat riwayat dan
 * tidak menawarkan unggah cloud (tidak ada id tool untuk alur ini).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImageOperationStackScreen(container: AppContainer, isEnglish: Boolean, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val vm: ImageOperationStackViewModel = viewModel(
        factory = ImageOperationStackViewModel.Factory(container, context.applicationContext)
    )
    val state by vm.state.collectAsStateWithLifecycle()
    val settings by container.settings.settingsFlow.collectAsStateWithLifecycle(initialValue = AppSettings())

    LaunchedEffect(isEnglish) { vm.setLanguage(isEnglish) }
    LaunchedEffect(state.lastMessage) {
        val message = state.lastMessage ?: return@LaunchedEffect
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        vm.consumeMessage()
    }

    var showAddSheet by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var pendingSaveFile by remember { mutableStateOf<ToolOutputFile?>(null) }

    val savedToast = stringResource(R.string.toast_saved)
    val saveFailedToast = stringResource(R.string.toast_save_failed)

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.setSource(uri)
    }

    val safSaveLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/*")) { destUri ->
            val src = pendingSaveFile
            if (destUri != null && src != null) {
                scope.launch {
                    val ok = withContext(Dispatchers.IO) {
                        container.storage.copyFileToUri(src.file, destUri)
                    }
                    Toast.makeText(context, if (ok) savedToast else saveFailedToast, Toast.LENGTH_SHORT).show()
                }
            }
        }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.op_stack_title),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (state.sourceUri != null) {
                                stringResource(
                                    R.string.op_stack_meta,
                                    state.stack.operations.size,
                                    state.resultDimensions.first,
                                    state.resultDimensions.second
                                )
                            } else {
                                stringResource(R.string.op_stack_subtitle)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("op_stack_back_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("op_stack_pick_btn")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.op_stack_pick_image))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { padding ->
        if (state.sourceUri == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.op_stack_no_image_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = stringResource(R.string.op_stack_no_image_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp, bottom = 16.dp)
                )
                Button(
                    onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HariMuColors.ElectricOrange),
                    modifier = Modifier.testTag("op_stack_pick_image_btn")
                ) {
                    Text(text = stringResource(R.string.op_stack_pick_image))
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp)
            ) {
                OperationStackPanel(
                    state = state,
                    onToggleStack = vm::setStackEnabled,
                    onToggleOp = vm::toggleOperation,
                    onMoveOp = vm::moveOperation,
                    onRemoveOp = vm::removeOperation,
                    onUpdateOp = vm::updateOperation,
                    onAddStep = { showAddSheet = true },
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = { showExportDialog = true },
                    enabled = !state.isExporting,
                    colors = ButtonDefaults.buttonColors(containerColor = HariMuColors.ElectricOrange),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("op_stack_export_btn")
                ) {
                    Text(text = stringResource(R.string.op_stack_export))
                }
            }
        }
    }

    if (showAddSheet) {
        ModalBottomSheet(onDismissRequest = { showAddSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(R.string.op_stack_add_step_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                AddStepRow(
                    icon = Icons.Filled.Crop,
                    label = stringResource(R.string.op_crop),
                    onClick = {
                        vm.addOperation(ImageOperation.Crop(id = vm.newOperationId()))
                        showAddSheet = false
                    }
                )
                AddStepRow(
                    icon = Icons.Filled.PhotoSizeSelectLarge,
                    label = stringResource(R.string.op_resize),
                    onClick = {
                        vm.addOperation(ImageOperation.Resize(id = vm.newOperationId()))
                        showAddSheet = false
                    }
                )
                AddStepRow(
                    icon = Icons.Filled.Compress,
                    label = stringResource(R.string.op_compress),
                    onClick = {
                        vm.addOperation(ImageOperation.Compress(id = vm.newOperationId()))
                        showAddSheet = false
                    }
                )
                AddStepRow(
                    icon = Icons.Filled.TextFields,
                    label = stringResource(R.string.op_watermark),
                    onClick = {
                        vm.addOperation(ImageOperation.Watermark(id = vm.newOperationId()))
                        showAddSheet = false
                    }
                )
                AddStepRow(
                    icon = Icons.Filled.RotateRight,
                    label = stringResource(R.string.op_rotate),
                    onClick = {
                        vm.addOperation(ImageOperation.Rotate(id = vm.newOperationId()))
                        showAddSheet = false
                    }
                )
                AddStepRow(
                    icon = Icons.Filled.Tune,
                    label = stringResource(R.string.op_filter),
                    onClick = {
                        vm.addOperation(ImageOperation.Filter(id = vm.newOperationId()))
                        showAddSheet = false
                    }
                )
                Spacer(modifier = Modifier.size(16.dp))
            }
        }
    }

    if (showExportDialog) {
        OpStackExportDialog(
            state = state,
            onExport = { format, quality -> vm.export(format = format, quality = quality) },
            onDismiss = {
                showExportDialog = false
                vm.resetExportProgress()
            },
            onOpenResult = (state.exportProgress as? ToolProgress.Done)?.result?.outputs?.firstOrNull()?.let { out ->
                { openFile(out, container.storage, context) }
            },
            onShareResult = (state.exportProgress as? ToolProgress.Done)?.result?.outputs?.firstOrNull()?.let { out ->
                { shareFile(out, container.storage, context) }
            },
            onSaveResult = (state.exportProgress as? ToolProgress.Done)?.result?.outputs?.firstOrNull()?.let { out ->
                {
                    saveFile(
                        output = out,
                        storage = container.storage,
                        settings = settings,
                        scope = scope,
                        context = context,
                        savedToast = savedToast,
                        saveFailedToast = saveFailedToast,
                        pendingExportFile = { pendingSaveFile = it },
                        safSaveLauncher = safSaveLauncher
                    )
                }
            },
            onCancelExport = vm::cancelExport
        )
    }
}

@Composable
private fun AddStepRow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(text = label, style = MaterialTheme.typography.bodyLarge)
            Spacer(modifier = Modifier.weight(1f))
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        }
    }
}

/**
 * Dialog ekspor tumpukan — format + kualitas + progres + aksi hasil.
 * Sengaja BUKAN `ImageMatrixExportDialog`: dialog itu menerima
 * `List<MatrixLayer>` (sistem komposisi) dan tidak berlaku untuk tumpukan
 * operasi; mencampur keduanya melanggar pemisahan Fase 9.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OpStackExportDialog(
    state: ImageOperationStackUiState,
    onExport: (String, Int) -> Unit,
    onDismiss: () -> Unit,
    onOpenResult: (() -> Unit)?,
    onShareResult: (() -> Unit)?,
    onSaveResult: (() -> Unit)?,
    onCancelExport: () -> Unit
) {
    var format by remember(state.stack.effectiveFormat()) { mutableStateOf(state.stack.effectiveFormat()) }
    var quality by remember(state.stack.effectiveQuality()) { mutableIntStateOf(state.stack.effectiveQuality()) }
    val progress = state.exportProgress
    val doneOutput = (progress as? ToolProgress.Done)?.result

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.op_stack_export)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.op_stack_choose_format),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("JPG", "PNG", "WEBP").forEach { fmt ->
                        FilterChip(
                            selected = format == fmt,
                            onClick = { format = fmt },
                            label = { Text(fmt) }
                        )
                    }
                }
                // Label ditempel sebagai contentDescription PADA Slider:
                // mergeDescendants pada Column pembungkus tidak pernah bisa
                // menarik properti keluar dari Slider M3 1.3.2 yang adalah
                // merge boundary sendiri (pola yang sama dengan slider di
                // OperationStackPanel; lihat 10-FINAL.md §11.3).
                val exportQualityLabel = stringResource(R.string.op_stack_quality, quality)
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = exportQualityLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        // Label visual disembunyikan dari TalkBack: slider sudah
                        // mengumumkannya lewat contentDescription (10-FINAL.md §11.3).
                        modifier = Modifier.semantics { invisibleToUser() }
                    )
                    Slider(
                        value = quality.toFloat(),
                        onValueChange = { quality = it.roundToInt() },
                        valueRange = 10f..100f,
                        modifier = Modifier.fillMaxWidth().semantics { contentDescription = exportQualityLabel }
                    )
                }
                when (progress) {
                    is ToolProgress.Running -> {
                        LinearProgressIndicator(
                            progress = { progress.percent / 100f },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(text = progress.message, style = MaterialTheme.typography.bodyMedium)
                        TextButton(onClick = onCancelExport) {
                            Text(text = stringResource(R.string.action_cancel))
                        }
                    }
                    is ToolProgress.Failed -> {
                        Text(
                            text = progress.error,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    is ToolProgress.Done -> {
                        Text(
                            text = doneOutput?.summary ?: "",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (onOpenResult != null) {
                                OutlinedButton(onClick = onOpenResult) {
                                    Text(text = stringResource(R.string.action_open))
                                }
                            }
                            if (onShareResult != null) {
                                OutlinedButton(onClick = onShareResult) {
                                    Text(text = stringResource(R.string.action_share))
                                }
                            }
                            if (onSaveResult != null) {
                                OutlinedButton(onClick = onSaveResult) {
                                    Text(text = stringResource(R.string.action_save))
                                }
                            }
                        }
                    }
                    else -> {
                        if (state.isExporting) {
                            Text(
                                text = stringResource(R.string.op_stack_exporting),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onExport(format, quality) },
                enabled = progress !is ToolProgress.Running && !state.isExporting
            ) {
                Text(text = stringResource(R.string.op_stack_export))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.action_close))
            }
        }
    )
}
