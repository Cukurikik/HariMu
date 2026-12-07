package com.harimu.app.feature.studios

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.google.common.util.concurrent.ListenableFuture
import com.harimu.app.AppContainer
import com.harimu.app.R
import com.harimu.app.core.design.HariMuStatusBanner
import com.harimu.app.core.design.HariMuThemeTokens
import com.harimu.app.core.design.StatusTone
import com.harimu.app.core.design.utilities.UtilityScreenScaffold
import com.harimu.app.core.design.utilities.UtilitySectionCard
import com.harimu.app.core.qr.QrBitmaps.decodeQrBitmap
import com.harimu.app.core.qr.QrBitmaps.toBitmap
import com.harimu.app.core.qr.QrBitmaps.toPngBytes
import com.harimu.app.core.qr.QrCodeEngine
import com.harimu.app.core.toolapi.ToolOutputFile
import com.harimu.app.feature.toolscreen.shareFile
import java.io.File
import java.util.concurrent.Executors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Layar QR Code Generator + Scanner (CORE-25).
 *
 * Generate: ZXing [QrCodeEngine.encodeQr] → Bitmap, simpan PNG ke
 * outputsDir, bagikan via FileProvider. Scan: CameraX (pratinjau +
 * ImageAnalysis → [QrCodeEngine.decodeQrYuv]) atau gambar galeri
 * ([QrBitmaps.decodeQrBitmap]). Semua on-device; hasil pindaian tidak
 * disimpan tanpa izin. QR Wi-Fi menampilkan peringatan: kata sandi
 * Wi-Fi ikut terbagi dalam kode QR.
 *
 * Kegagalan kamera (provider gagal diambil / bind gagal — kamera tidak
 * ada, dipakai aplikasi lain, init CameraX gagal) TIDAK ditelan:
 * [QrScanPane] menampilkannya sebagai banner error dan mematikan
 * kamera agar pengguna bisa mencoba lagi.
 */

/**
 * Seam injeksi untuk binding kamera QR: produksi memakai CameraX
 * ([DefaultQrCameraBinder]), test memakai palsu yang mengembalikan
 * kegagalan deterministik tanpa menyentuh hardware.
 */
interface QrCameraBinder {
    suspend fun bind(
        providerFuture: ListenableFuture<ProcessCameraProvider>,
        lifecycleOwner: LifecycleOwner,
        preview: Preview,
        analysis: ImageAnalysis
    )
}

object DefaultQrCameraBinder : QrCameraBinder {
    override suspend fun bind(
        providerFuture: ListenableFuture<ProcessCameraProvider>,
        lifecycleOwner: LifecycleOwner,
        preview: Preview,
        analysis: ImageAnalysis
    ) {
        val provider = withContext(Dispatchers.IO) { providerFuture.get() }
        provider.unbindAll()
        provider.bindToLifecycle(
            lifecycleOwner,
            CameraSelector.DEFAULT_BACK_CAMERA,
            preview,
            analysis
        )
    }
}

@Composable
fun QrScannerScreen(
    container: AppContainer,
    isEnglish: Boolean,
    cameraBinder: QrCameraBinder = DefaultQrCameraBinder,
    onBack: () -> Unit
) {
    var tab by remember { mutableStateOf(QrTab.CREATE) }
    val spacing = HariMuThemeTokens.spacing
    UtilityScreenScaffold(
        title = stringResource(R.string.qr_title),
        onBack = onBack
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            TabRow(
                selectedTabIndex = tab.ordinal,
                modifier = Modifier.fillMaxWidth()
            ) {
                Tab(
                    selected = tab == QrTab.CREATE,
                    onClick = { tab = QrTab.CREATE },
                    text = { Text(stringResource(R.string.qr_tab_create)) },
                    modifier = Modifier.testTag("qr_tab_create")
                )
                Tab(
                    selected = tab == QrTab.SCAN,
                    onClick = { tab = QrTab.SCAN },
                    text = { Text(stringResource(R.string.qr_tab_scan)) },
                    modifier = Modifier.testTag("qr_tab_scan")
                )
            }
            when (tab) {
                QrTab.CREATE -> QrCreatePane(container)
                QrTab.SCAN -> QrScanPane(cameraBinder)
            }
        }
    }
}

private enum class QrTab { CREATE, SCAN }

private enum class QrContentType { TEXT, URL, WIFI }

@Composable
private fun QrCreatePane(container: AppContainer) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val spacing = HariMuThemeTokens.spacing
    var type by remember { mutableStateOf(QrContentType.TEXT) }
    var text by remember { mutableStateOf("") }
    var ssid by remember { mutableStateOf("") }
    var wifiPassword by remember { mutableStateOf("") }
    var security by remember { mutableStateOf(QrCodeEngine.WifiSecurity.WPA) }
    var hidden by remember { mutableStateOf(false) }
    var qrBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var savedFile by remember { mutableStateOf<File?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.md)
    ) {
        item { Spacer(Modifier.height(spacing.xs)) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = type == QrContentType.TEXT,
                    onClick = { type = QrContentType.TEXT },
                    label = { Text(stringResource(R.string.qr_type_text)) },
                    modifier = Modifier.testTag("qr_type_text")
                )
                FilterChip(
                    selected = type == QrContentType.URL,
                    onClick = { type = QrContentType.URL },
                    label = { Text(stringResource(R.string.qr_type_url)) },
                    modifier = Modifier.testTag("qr_type_url")
                )
                FilterChip(
                    selected = type == QrContentType.WIFI,
                    onClick = { type = QrContentType.WIFI },
                    label = { Text(stringResource(R.string.qr_type_wifi)) },
                    modifier = Modifier.testTag("qr_type_wifi")
                )
            }
        }
        item {
            UtilitySectionCard {
                if (type == QrContentType.WIFI) {
                    OutlinedTextField(
                        value = ssid,
                        onValueChange = { ssid = it },
                        label = { Text(stringResource(R.string.qr_ssid_label)) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("qr_ssid_field")
                    )
                    Spacer(Modifier.height(spacing.xs))
                    OutlinedTextField(
                        value = wifiPassword,
                        onValueChange = { wifiPassword = it },
                        label = { Text(stringResource(R.string.qr_wifi_password_label)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("qr_wifi_password_field")
                    )
                    Spacer(Modifier.height(spacing.xs))
                    WifiSecurityDropdown(security) { security = it }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = hidden,
                            onCheckedChange = { hidden = it },
                            modifier = Modifier.testTag("qr_wifi_hidden")
                        )
                        Text(
                            text = stringResource(R.string.qr_wifi_hidden_label),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    HariMuStatusBanner(
                        message = stringResource(R.string.qr_wifi_warning),
                        tone = StatusTone.WARNING
                    )
                } else {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        label = { Text(stringResource(R.string.qr_content_label)) },
                        placeholder = {
                            Text(
                                if (type == QrContentType.URL) {
                                    "https://contoh.id"
                                } else {
                                    stringResource(R.string.qr_content_hint)
                                }
                            )
                        },
                        minLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("qr_content_field")
                    )
                }
                error?.let {
                    Spacer(Modifier.height(spacing.xs))
                    HariMuStatusBanner(message = it, tone = StatusTone.ERROR)
                }
                Spacer(Modifier.height(spacing.xs))
                Button(
                    onClick = {
                        error = null
                        savedFile = null
                        val payload = runCatching {
                            when (type) {
                                QrContentType.WIFI -> QrCodeEngine.buildWifiQrPayload(
                                    ssid = ssid,
                                    password = wifiPassword,
                                    security = security,
                                    hidden = hidden
                                )
                                else -> text.trim().takeIf { it.isNotEmpty() }
                                    ?: throw IllegalArgumentException("empty")
                            }
                        }.getOrNull()
                        if (payload == null) {
                            error = context.getString(R.string.qr_content_empty_error)
                            qrBitmap = null
                            return@Button
                        }
                        qrBitmap = runCatching {
                            QrCodeEngine.encodeQr(payload).toBitmap()
                        }.getOrElse {
                            error = context.getString(R.string.qr_generate_error)
                            null
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("qr_generate_button")
                ) {
                    Text(stringResource(R.string.qr_generate_button))
                }
            }
        }
        qrBitmap?.let { bitmap ->
            item {
                UtilitySectionCard(highlighted = true) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = stringResource(R.string.qr_title),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("qr_result_image")
                    )
                    Spacer(Modifier.height(spacing.xs))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val file = runCatching {
                                        withContext(Dispatchers.IO) {
                                            val out = container.storage.createOutputFile("qr", "png")
                                            out.writeBytes(bitmap.toPngBytes())
                                            out
                                        }
                                    }.getOrNull()
                                    if (file != null) {
                                        savedFile = file
                                        Toast.makeText(
                                            context,
                                            context.getString(R.string.qr_saved_toast, file.name),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    } else {
                                        Toast.makeText(
                                            context,
                                            context.getString(R.string.qr_save_failed_toast),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("qr_save_button")
                        ) {
                            Text(stringResource(R.string.qr_save_button))
                        }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val file = savedFile ?: runCatching {
                                        withContext(Dispatchers.IO) {
                                            val out = container.storage.createOutputFile("qr", "png")
                                            out.writeBytes(bitmap.toPngBytes())
                                            out
                                        }
                                    }.getOrNull()
                                    if (file != null) {
                                        savedFile = file
                                        shareFile(
                                            ToolOutputFile(file, "image/png"),
                                            container.storage,
                                            context
                                        )
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("qr_share_button")
                        ) {
                            Text(stringResource(R.string.qr_share_button))
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(spacing.md)) }
    }
}

@Composable
private fun WifiSecurityDropdown(selected: QrCodeEngine.WifiSecurity, onSelect: (QrCodeEngine.WifiSecurity) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier.testTag("qr_wifi_security_menu")
        ) {
            Text(wifiSecurityLabel(selected))
            Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            QrCodeEngine.WifiSecurity.entries.forEach { item ->
                DropdownMenuItem(
                    text = { Text(wifiSecurityLabel(item)) },
                    onClick = {
                        onSelect(item)
                        expanded = false
                    },
                    modifier = Modifier.testTag("qr_wifi_security_${item.name.lowercase()}")
                )
            }
        }
    }
}

@Composable
private fun wifiSecurityLabel(security: QrCodeEngine.WifiSecurity): String {
    val res = when (security) {
        QrCodeEngine.WifiSecurity.WPA -> R.string.qr_wifi_security_wpa
        QrCodeEngine.WifiSecurity.WEP -> R.string.qr_wifi_security_wep
        QrCodeEngine.WifiSecurity.NOPASS -> R.string.qr_wifi_security_nopass
    }
    return stringResource(res)
}

@Composable
private fun QrScanPane(cameraBinder: QrCameraBinder = DefaultQrCameraBinder) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val spacing = HariMuThemeTokens.spacing
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var cameraActive by remember { mutableStateOf(false) }
    var previewView by remember { mutableStateOf<PreviewView?>(null) }
    var scannedText by remember { mutableStateOf<String?>(null) }
    var scanError by remember { mutableStateOf<String?>(null) }
    // Pesan error kamera (provider/bind gagal) — ditampilkan sebagai banner,
    // bukan ditelan diam-diam; kamera dimatikan agar pengguna bisa coba lagi.
    var cameraError by remember { mutableStateOf<String?>(null) }

    val cameraProviderFuture = remember { ProcessCameraProvider.getInstance(context) }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (granted) cameraActive = true
    }
    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val bitmap = runCatching {
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
        }.getOrNull()
        val decoded = bitmap?.let { decodeQrBitmap(it) }
        if (decoded != null) {
            scannedText = decoded
            scanError = null
            cameraActive = false
        } else {
            scanError = context.getString(R.string.qr_no_qr_found)
        }
    }

    // Bind kamera saat pratinjau siap + kamera aktif; lepas saat keluar.
    // Kegagalan provider/bind (kamera tidak ada, dipakai aplikasi lain,
    // init CameraX gagal) ditampilkan ke pengguna — layar tidak boleh diam.
    LaunchedEffect(previewView, cameraActive) {
        val pv = previewView ?: return@LaunchedEffect
        if (!cameraActive) return@LaunchedEffect
        cameraError = null
        runCatching {
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(pv.surfaceProvider)
            }
            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
            analysis.setAnalyzer(analysisExecutor) { proxy ->
                if (scannedText == null) {
                    val bytes = yuvPlaneBytes(proxy)
                    val decoded = QrCodeEngine.decodeQrYuv(bytes, proxy.width, proxy.height)
                    if (decoded != null) {
                        ContextCompat.getMainExecutor(context).execute {
                            scannedText = decoded
                            cameraActive = false
                        }
                    }
                }
                proxy.close()
            }
            cameraBinder.bind(cameraProviderFuture, lifecycleOwner, preview, analysis)
        }.onFailure { error ->
            Log.w("QrScannerScreen", "Kamera gagal dibuka", error)
            cameraActive = false
            cameraError = context.getString(R.string.qr_camera_error)
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            if (cameraProviderFuture.isDone) {
                runCatching { cameraProviderFuture.get().unbindAll() }
            }
            analysisExecutor.shutdown()
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.md)
    ) {
        item { Spacer(Modifier.height(spacing.xs)) }
        cameraError?.let {
            item {
                HariMuStatusBanner(
                    message = it,
                    tone = StatusTone.ERROR,
                    modifier = Modifier.testTag("qr_camera_error")
                )
            }
        }
        if (scannedText == null) {
            item {
                UtilitySectionCard {
                    if (hasCameraPermission && cameraActive) {
                        AndroidView(
                            factory = { ctx ->
                                PreviewView(ctx).also { previewView = it }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(320.dp)
                                .testTag("qr_camera_preview")
                        )
                        Spacer(Modifier.height(spacing.xs))
                        Text(
                            text = stringResource(R.string.qr_scan_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.qr_scan_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(spacing.xs))
                        Button(
                            onClick = {
                                if (hasCameraPermission) {
                                    cameraActive = true
                                } else {
                                    permissionLauncher.launch(Manifest.permission.CAMERA)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("qr_start_camera_button")
                        ) {
                            Text(stringResource(R.string.qr_start_camera_button))
                        }
                    }
                    Spacer(Modifier.height(spacing.xs))
                    OutlinedButton(
                        onClick = { galleryLauncher.launch("image/*") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("qr_pick_gallery_button")
                    ) {
                        Text(stringResource(R.string.qr_pick_gallery))
                    }
                }
            }
        }
        scanError?.let {
            item { HariMuStatusBanner(message = it, tone = StatusTone.ERROR) }
        }
        scannedText?.let { text ->
            item {
                UtilitySectionCard(highlighted = true) {
                    Text(
                        text = stringResource(R.string.qr_scan_result_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.testTag("qr_scan_result")
                    )
                    val wifi = remember(text) { QrCodeEngine.parseWifiQrPayload(text) }
                    wifi?.let { data ->
                        Spacer(Modifier.height(spacing.xs))
                        Text(
                            text = stringResource(
                                R.string.qr_scan_wifi_label,
                                data.ssid,
                                wifiSecurityLabel(data.security)
                            ),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (data.security != QrCodeEngine.WifiSecurity.NOPASS) {
                            Spacer(Modifier.height(spacing.xs))
                            HariMuStatusBanner(
                                message = stringResource(R.string.qr_wifi_warning),
                                tone = StatusTone.WARNING
                            )
                        }
                    }
                    Spacer(Modifier.height(spacing.xs))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE)
                                    as ClipboardManager
                                clipboard.setPrimaryClip(
                                    ClipData.newPlainText("harimu_qr_scan", text)
                                )
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.qr_copied_toast),
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("qr_copy_button")
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null)
                            Text(stringResource(R.string.qr_copy_button))
                        }
                        Button(
                            onClick = {
                                scannedText = null
                                scanError = null
                                if (hasCameraPermission) cameraActive = true
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("qr_scan_again_button")
                        ) {
                            Text(stringResource(R.string.qr_scan_again))
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(spacing.md)) }
    }
}

/** Salin plane Y (luminance) dari [ImageProxy], menghormati rowStride. */
private fun yuvPlaneBytes(proxy: ImageProxy): ByteArray {
    val plane = proxy.planes[0]
    val buffer = plane.buffer
    val rowStride = plane.rowStride
    val width = proxy.width
    val height = proxy.height
    if (rowStride == width) {
        val bytes = ByteArray(buffer.remaining())
        buffer.get(bytes)
        return bytes
    }
    val bytes = ByteArray(width * height)
    val row = ByteArray(rowStride)
    for (y in 0 until height) {
        buffer.get(row)
        row.copyInto(bytes, y * width, 0, width)
    }
    return bytes
}
