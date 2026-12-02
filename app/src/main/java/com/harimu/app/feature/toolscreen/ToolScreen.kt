@file:androidx.annotation.OptIn(UnstableApi::class)

package com.harimu.app.feature.toolscreen

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Help
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.util.UnstableApi
import com.harimu.app.AppContainer
import com.harimu.app.R
import com.harimu.app.core.data.AppSettings
import com.harimu.app.core.design.EmptyStateCard
import com.harimu.app.core.design.HariMuThemeTokens
import com.harimu.app.core.design.HariMuTopBar
import com.harimu.app.core.design.ModelDownloadDialog
import com.harimu.app.core.design.ProgressCallbacks
import com.harimu.app.core.design.ToolParameterPanel
import com.harimu.app.core.design.ToolProgressView
import com.harimu.app.core.network.fallbackDestinationLabels
import com.harimu.app.core.toolapi.ToolProgress
import com.harimu.app.core.toolapi.ToolRegistry
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolScreen(
    toolId: String,
    container: AppContainer,
    isEnglish: Boolean,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit,
    onOpenPdfStudio: (String, String) -> Unit = { _, _ -> },
    onOpenUniversalConverter: (String) -> Unit = {},
    initialJobId: String? = null,
    onOpenJobCenter: () -> Unit = {},
    onOpenSettings: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val spacing = HariMuThemeTokens.spacing
    val tool = remember(toolId) { ToolRegistry.findById(toolId) }

    if (tool == null) {
        Scaffold(
            topBar = {
                HariMuTopBar(
                    title = toolId,
                    onBack = onBack,
                    backTestTag = "tool_back_button"
                )
            }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(spacing.md),
                contentAlignment = Alignment.Center
            ) {
                EmptyStateCard(
                    icon = Icons.Filled.Help,
                    title = if (isEnglish) "Tool not found" else "Tool tidak ditemukan",
                    subtitle = if (isEnglish) {
                        "No tool matches ID $toolId."
                    } else {
                        "Tidak ada tool dengan ID $toolId."
                    }
                )
            }
        }
        return
    }

    val vm: ToolViewModel = viewModel(
        key = "tool_${toolId}_${initialJobId.orEmpty()}",
        factory = ToolViewModel.Factory(toolId, container, initialJobId)
    )
    LaunchedEffect(context) {
        vm.bindContext(context)
    }
    LaunchedEffect(tool.id) {
        ToolPrefillBus.consume(tool.id)?.let { prefill ->
            if (prefill.uris.isNotEmpty()) {
                vm.setUris(prefill.uris)
            }
            if (prefill.secondaryUri != null) {
                vm.setSecondaryUri(prefill.secondaryUri)
            }
            if (prefill.textInput.isNotBlank()) {
                vm.setTextInput(prefill.textInput)
            }
            prefill.params.forEach { (key, value) ->
                vm.setParam(key, value)
            }
        }
    }

    val state by vm.state.collectAsStateWithLifecycle()
    val settings by container.settings.settingsFlow.collectAsStateWithLifecycle(initialValue = AppSettings())

    fun takeReadPermission(uri: Uri) {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
    }

    val singleImagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) vm.setUris(listOf(uri))
    }
    val multiImagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(20)
    ) { uris ->
        if (uris.isNotEmpty()) vm.setUris(uris)
    }
    val singleVideoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) vm.setUris(listOf(uri))
    }
    val multiVideoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(8)
    ) { uris ->
        if (uris.isNotEmpty()) vm.setUris(uris)
    }
    val singleDocPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            takeReadPermission(uri)
            vm.setUris(listOf(uri))
        }
    }
    val multiDocPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            uris.forEach(::takeReadPermission)
            vm.setUris(uris)
        }
    }
    val secondaryAudioPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            takeReadPermission(uri)
            vm.setSecondaryUri(uri)
        }
    }
    val secondaryImagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) vm.setSecondaryUri(uri)
    }
    val secondarySubtitlePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            takeReadPermission(uri)
            vm.setSecondaryUri(uri)
        }
    }
    val secondaryBgMediaPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            takeReadPermission(uri)
            vm.setSecondaryUri(uri)
        }
    }
    val pickers = remember(
        singleImagePicker,
        multiImagePicker,
        singleVideoPicker,
        multiVideoPicker,
        singleDocPicker,
        multiDocPicker,
        secondaryAudioPicker,
        secondaryImagePicker,
        secondarySubtitlePicker,
        secondaryBgMediaPicker
    ) {
        Pickers(
            singleImagePicker = singleImagePicker,
            multiImagePicker = multiImagePicker,
            singleVideoPicker = singleVideoPicker,
            multiVideoPicker = multiVideoPicker,
            singleDocPicker = singleDocPicker,
            multiDocPicker = multiDocPicker,
            secondaryAudioPicker = secondaryAudioPicker,
            secondaryImagePicker = secondaryImagePicker,
            secondarySubtitlePicker = secondarySubtitlePicker,
            secondaryBgMediaPicker = secondaryBgMediaPicker
        )
    }

    val safSaveLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        vm.completeSafExport(uri)
    }

    var notificationDeniedOnce by rememberSaveable(tool.id) { mutableStateOf(false) }
    var hasNotificationPermission by remember(context, tool.id) {
        mutableStateOf(checkNotificationPermission(context))
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted || checkNotificationPermission(context)
        if (!granted) notificationDeniedOnce = true
    }

    var isModelDownloaded by remember(tool.id, tool.requiresModel?.id) {
        mutableStateOf(tool.requiresModel?.let { container.modelManager.isDownloaded(it.id) } ?: true)
    }
    var showModelDialog by remember(tool.id) { mutableStateOf(false) }
    var showUploadConsentDialog by remember(tool.id) { mutableStateOf(false) }

    fun triggerExecution(skipModelCheck: Boolean = false) {
        val spec = tool.requiresModel
        if (!skipModelCheck && spec != null && !isModelDownloaded) {
            showModelDialog = true
        } else {
            vm.execute(isEnglish)
        }
    }

    val validators = remember(context, tool.id) {
        ToolWorkspaceValidator.buildParamValidators(context, tool)
    }
    val usesWorker = remember(tool.id) { vm.usesBackgroundWorker(tool) }
    val readiness = remember(
        context,
        tool.id,
        state.selectedUris,
        state.secondaryUri,
        state.textInput,
        state.paramValues,
        usesWorker,
        hasNotificationPermission,
        settings.aiUploadConsent,
        isModelDownloaded
    ) {
        ToolWorkspaceValidator.evaluateReadiness(
            context = context,
            tool = tool,
            selectedUris = state.selectedUris,
            secondaryUri = state.secondaryUri,
            textInput = state.textInput,
            paramValues = state.paramValues,
            usesWorker = usesWorker,
            hasNotificationPermission = hasNotificationPermission,
            hasUploadConsent = settings.aiUploadConsent,
            isModelDownloaded = isModelDownloaded,
            checkUriReadability = true
        )
    }
    val progressState = remember(state) { state.toUiProgressState() }
    val doneResult = (state.progress as? ToolProgress.Done)?.result
    val copiedToast = stringResource(R.string.toast_copied)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 840.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                HariMuTopBar(
                    title = tool.title(isEnglish),
                    subtitle = "${tool.id} • ${tool.engineLabel}",
                    onBack = onBack,
                    backTestTag = "tool_back_button",
                    actions = {
                        val favDesc = stringResource(
                            if (isFavorite) R.string.cd_remove_favorite else R.string.cd_add_favorite,
                            tool.title(isEnglish)
                        )
                        IconButton(
                            onClick = onToggleFavorite,
                            modifier = Modifier
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .minimumInteractiveComponentSize()
                                .semantics { contentDescription = favDesc }
                                .testTag("tool_fav_button")
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                contentDescription = null,
                                tint = if (isFavorite) {
                                    HariMuThemeTokens.semantic.favoriteAccent
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                )
            },
            bottomBar = {
                if (!isWide) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = spacing.md, vertical = spacing.xs),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(modifier = Modifier.widthIn(max = HariMuThemeTokens.layout.formMaxWidth)) {
                                RunButtonSection(
                                    tool = tool,
                                    state = state,
                                    readiness = readiness,
                                    showUploadConsent = { showUploadConsentDialog = true },
                                    onExecute = { triggerExecution() },
                                    scope = scope,
                                    container = container
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            if (isWide) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(horizontal = spacing.md, vertical = spacing.sm)
                        .testTag("tool_two_pane_layout"),
                    horizontalArrangement = Arrangement.spacedBy(spacing.md)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(spacing.sm)
                    ) {
                        ToolHeaderCard(tool = tool, isEnglish = isEnglish)
                        if (tool.isStub) {
                            StubNoticeCard(tool = tool, isEnglish = isEnglish)
                        }
                        WorkspaceReadinessCard(
                            readiness = readiness,
                            notificationDeniedOnce = notificationDeniedOnce,
                            onRequestNotifications = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            }
                        )
                        InputSection(
                            tool = tool,
                            state = state,
                            vm = vm,
                            container = container,
                            pickers = pickers,
                            isEnglish = isEnglish
                        )
                        SpecializedPreviews(
                            tool = tool,
                            state = state,
                            vm = vm,
                            container = container,
                            isEnglish = isEnglish
                        )
                        Spacer(modifier = Modifier.height(spacing.lg))
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(spacing.sm)
                    ) {
                        AiToolGatewayCard(
                            tool = tool,
                            gatewayUrl = settings.aiGatewayUrl,
                            hasUploadConsent = settings.aiUploadConsent,
                            onOpenSettings = onOpenSettings
                        )
                        PdfToolCapabilityCards(
                            toolId = tool.id,
                            group = tool.group,
                            paramValues = state.paramValues,
                            onOpenPdfStudio = onOpenPdfStudio
                        )
                        ConverterToolCapabilityCards(
                            toolId = tool.id,
                            group = tool.group,
                            selectedUris = state.selectedUris,
                            container = container,
                            isEnglish = isEnglish,
                            onOpenUniversalConverter = onOpenUniversalConverter
                        )
                        ToolParameterPanel(
                            params = tool.params,
                            paramValues = state.paramValues,
                            onParamChange = vm::setParam,
                            validators = validators,
                            isEnglish = isEnglish
                        )
                        RunButtonSection(
                            tool = tool,
                            state = state,
                            readiness = readiness,
                            showUploadConsent = { showUploadConsentDialog = true },
                            onExecute = { triggerExecution() },
                            scope = scope,
                            container = container
                        )
                        ToolProgressView(
                            state = progressState,
                            callbacks = ProgressCallbacks(
                                onCancel = vm::cancel,
                                onRetry = { vm.retry(isEnglish) },
                                jobId = state.activeJobId ?: state.lastJobId,
                                onViewJobCenter = onOpenJobCenter,
                                onTryProvider = { providerId -> vm.retryWithProvider(providerId, isEnglish) }
                            )
                        )
                        if (doneResult != null) {
                            DetailedResultView(
                                toolId = tool.id,
                                toolGroup = tool.group,
                                result = doneResult,
                                state = state,
                                vm = vm,
                                context = context,
                                container = container,
                                settings = settings,
                                safSaveLauncher = safSaveLauncher,
                                copiedToast = copiedToast,
                                scope = scope,
                                onOpenJobCenter = onOpenJobCenter
                            )
                        }
                        Spacer(modifier = Modifier.height(spacing.lg))
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = HariMuThemeTokens.layout.formMaxWidth)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = spacing.md, vertical = spacing.sm),
                        verticalArrangement = Arrangement.spacedBy(spacing.sm)
                    ) {
                        ToolHeaderCard(tool = tool, isEnglish = isEnglish)
                        if (tool.isStub) {
                            StubNoticeCard(tool = tool, isEnglish = isEnglish)
                        }
                        WorkspaceReadinessCard(
                            readiness = readiness,
                            notificationDeniedOnce = notificationDeniedOnce,
                            onRequestNotifications = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            }
                        )
                        AiToolGatewayCard(
                            tool = tool,
                            gatewayUrl = settings.aiGatewayUrl,
                            hasUploadConsent = settings.aiUploadConsent,
                            onOpenSettings = onOpenSettings
                        )
                        PdfToolCapabilityCards(
                            toolId = tool.id,
                            group = tool.group,
                            paramValues = state.paramValues,
                            onOpenPdfStudio = onOpenPdfStudio
                        )
                        ConverterToolCapabilityCards(
                            toolId = tool.id,
                            group = tool.group,
                            selectedUris = state.selectedUris,
                            container = container,
                            isEnglish = isEnglish,
                            onOpenUniversalConverter = onOpenUniversalConverter
                        )
                        InputSection(
                            tool = tool,
                            state = state,
                            vm = vm,
                            container = container,
                            pickers = pickers,
                            isEnglish = isEnglish
                        )
                        SpecializedPreviews(
                            tool = tool,
                            state = state,
                            vm = vm,
                            container = container,
                            isEnglish = isEnglish
                        )
                        ToolParameterPanel(
                            params = tool.params,
                            paramValues = state.paramValues,
                            onParamChange = vm::setParam,
                            validators = validators,
                            isEnglish = isEnglish
                        )
                        ToolProgressView(
                            state = progressState,
                            callbacks = ProgressCallbacks(
                                onCancel = vm::cancel,
                                onRetry = { vm.retry(isEnglish) },
                                jobId = state.activeJobId ?: state.lastJobId,
                                onViewJobCenter = onOpenJobCenter,
                                onTryProvider = { providerId -> vm.retryWithProvider(providerId, isEnglish) }
                            )
                        )
                        if (doneResult != null) {
                            DetailedResultView(
                                toolId = tool.id,
                                toolGroup = tool.group,
                                result = doneResult,
                                state = state,
                                vm = vm,
                                context = context,
                                container = container,
                                settings = settings,
                                safSaveLauncher = safSaveLauncher,
                                copiedToast = copiedToast,
                                scope = scope,
                                onOpenJobCenter = onOpenJobCenter
                            )
                        }
                        Spacer(modifier = Modifier.height(spacing.lg))
                    }
                }
            }
        }
    }

    if (showModelDialog) {
        val spec = tool.requiresModel
        if (spec != null) {
            ModelDownloadDialog(
                modelName = spec.name,
                modelSizeLabel = spec.sizeLabel,
                onConfirmDownload = {
                    showModelDialog = false
                    scope.launch {
                        runCatching { container.modelManager.downloadModel(spec) }
                            .onSuccess {
                                isModelDownloaded = container.modelManager.isDownloaded(spec.id)
                                triggerExecution(skipModelCheck = true)
                            }
                            .onFailure { err ->
                                Toast.makeText(
                                    context,
                                    err.localizedMessage ?: "Download unavailable",
                                    Toast.LENGTH_LONG
                                ).show()
                                triggerExecution(skipModelCheck = true)
                            }
                    }
                },
                onDismiss = {
                    showModelDialog = false
                    triggerExecution(skipModelCheck = true)
                }
            )
        }
    }

    if (showUploadConsentDialog) {
        UploadConsentDialog(
            onConfirm = {
                showUploadConsentDialog = false
                scope.launch {
                    container.settings.setAiUploadConsent(true)
                    triggerExecution()
                }
            },
            onDismiss = { showUploadConsentDialog = false },
            isEnglish = isEnglish,
            gatewayUrl = settings.aiGatewayUrl,
            // Fase 11, S-6: tool API langsung menampilkan provider sebenarnya.
            directDestination = tool.consentDestination,
            // Fase 13, U-06: sebut juga destinasi fallback yang mungkin
            // menerima data saat ProviderChain memilih provider lain.
            fallbackDestinations = fallbackDestinationLabels(tool.id, tool.consentDestination)
        )
    }
}

private fun checkNotificationPermission(context: Context): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    } else {
        true
    }
