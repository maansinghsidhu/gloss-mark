package com.northfield.glossmark.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.common.util.concurrent.ListenableFuture
import com.northfield.glossmark.R
import com.northfield.glossmark.domain.AiWalkaroundAnalysis
import com.northfield.glossmark.ui.GlossMarkAction
import com.northfield.glossmark.ui.GlossMarkUiState
import com.northfield.glossmark.ui.theme.TabularMetricStyle
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun AiInspectorSheet(
    state: GlossMarkUiState,
    onDismiss: () -> Unit,
    onOpenCamera: () -> Unit,
    onAction: (GlossMarkAction) -> Unit,
) {
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 4),
    ) { uris ->
        if (uris.isNotEmpty()) {
            onAction(GlossMarkAction.SetPhotos(uris))
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = Modifier
            .semantics { testTagsAsResourceId = true }
            .testTag("ai_inspector_sheet"),
    ) {
        Column(
            modifier = Modifier
                .semantics { testTagsAsResourceId = true }
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(text = stringResource(R.string.ai_sheet_title), style = MaterialTheme.typography.titleLarge)
            Text(
                text = stringResource(R.string.ai_sheet_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("ai_pick_photos_button"),
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(
                        " " + stringResource(R.string.ai_photos_count, state.capturedPhotoUris.size),
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
                OutlinedButton(
                    onClick = onOpenCamera,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("ai_launch_camera_button"),
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(" " + stringResource(R.string.action_torch_cam), modifier = Modifier.padding(start = 6.dp))
                }
            }

            Button(
                onClick = { onAction(GlossMarkAction.RunAiAnalysis) },
                enabled = !state.aiAnalyzing,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("run_ai_analysis_button"),
            ) {
                if (state.aiAnalyzing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Text(" " + stringResource(R.string.ai_analyzing_progress), modifier = Modifier.padding(start = 8.dp))
                } else {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null)
                    Text(" " + stringResource(R.string.ai_analyze_cta), modifier = Modifier.padding(start = 8.dp))
                }
            }

            state.activeInspection.aiAnalysis?.let { analysis ->
                AiAnalysisResultCard(
                    analysis = analysis,
                    onApply = {
                        onAction(GlossMarkAction.ApplyAiToQuote(analysis))
                        onDismiss()
                    },
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiAnalysisResultCard(
    analysis: AiWalkaroundAnalysis,
    onApply: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ai_analysis_result_card"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "${analysis.recommendedStage} • ${analysis.estimatedHours} hrs",
                style = TabularMetricStyle.copy(
                    fontSize = MaterialTheme.typography.titleMedium.fontSize,
                    color = MaterialTheme.colorScheme.primary,
                ),
            )
            Text(
                text = analysis.sourceLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                analysis.damageTags.forEach { tag ->
                    AssistChip(onClick = { }, label = { Text(tag, style = MaterialTheme.typography.labelSmall) })
                }
            }
            if (analysis.clearcoatCaution.isNotBlank()) {
                Text(
                    text = analysis.clearcoatCaution,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
            if (analysis.customerCareNotes.isNotBlank()) {
                Text(text = analysis.customerCareNotes, style = MaterialTheme.typography.bodyMedium)
            }
            OutlinedButton(
                onClick = onApply,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("apply_ai_to_quote_button"),
            ) {
                Text(stringResource(R.string.ai_apply_to_quote))
            }
        }
    }
}

@Composable
fun CameraInspectionScreen(
    initialTorchEnabled: Boolean,
    onBack: () -> Unit,
    onPhotoCaptured: (Uri) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED,
        )
    }
    var torchOn by rememberSaveable(initialTorchEnabled) { mutableStateOf(initialTorchEnabled) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted -> hasCameraPermission = granted }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) permissionLauncher.launch(Manifest.permission.CAMERA)
    }
    LaunchedEffect(torchOn, boundCamera) { boundCamera?.cameraControl?.enableTorch(torchOn) }
    DisposableEffect(Unit) { onDispose { boundCamera?.cameraControl?.enableTorch(false) } }

    Box(modifier = Modifier.fillMaxSize().testTag("camera_inspection_screen")) {
        if (hasCameraPermission) {
            AndroidView(
                factory = { ctx ->
                    val previewView = PreviewView(ctx)
                    val cameraProviderFuture: ListenableFuture<ProcessCameraProvider> = ProcessCameraProvider.getInstance(ctx)
                    cameraProviderFuture.addListener(
                        {
                            runCatching {
                                val cameraProvider: ProcessCameraProvider = cameraProviderFuture.get()
                                val preview = Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
                                val capture = ImageCapture.Builder().build()
                                imageCapture = capture
                                cameraProvider.unbindAll()
                                val camera = cameraProvider.bindToLifecycle(
                                    lifecycleOwner,
                                    CameraSelector.DEFAULT_BACK_CAMERA,
                                    preview,
                                    capture,
                                )
                                boundCamera = camera
                                camera.cameraControl.enableTorch(torchOn)
                            }.onFailure {
                                onShowMessage("Camera preview unavailable on this device.")
                            }
                        },
                        ContextCompat.getMainExecutor(ctx),
                    )
                    previewView
                },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            CameraPermissionRationale(onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) })
        }

        CameraTopControls(torchOn = torchOn, onBack = onBack, onToggleTorch = { torchOn = !torchOn })

        if (hasCameraPermission) {
            Button(
                onClick = {
                    val capture = imageCapture ?: return@Button
                    val photoDir = File(context.cacheDir, "walkaround_photos").apply { mkdirs() }
                    val file = File(photoDir, "panel-${System.currentTimeMillis()}.jpg")
                    val outputOptions = ImageCapture.OutputFileOptions.Builder(file).build()
                    capture.takePicture(
                        outputOptions,
                        ContextCompat.getMainExecutor(context),
                        object : ImageCapture.OnImageSavedCallback {
                            override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                onPhotoCaptured(Uri.fromFile(file))
                                onBack()
                            }

                            override fun onError(exception: ImageCaptureException) {
                                onShowMessage("Capture failed: ${exception.message}")
                            }
                        },
                    )
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 24.dp)
                    .heightIn(min = 52.dp)
                    .testTag("camera_capture_button"),
            ) {
                Icon(Icons.Default.CameraAlt, contentDescription = null)
                Text(" " + stringResource(R.string.camera_capture_cta), modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}

@Composable
private fun CameraPermissionRationale(onRequestPermission: () -> Unit) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(text = stringResource(R.string.camera_rationale_title), style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.camera_rationale_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = onRequestPermission, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.camera_grant_permission))
            }
        }
    }
}

@Composable
private fun CameraTopControls(
    torchOn: Boolean,
    onBack: () -> Unit,
    onToggleTorch: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp).testTag("camera_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close camera")
            }
        }
        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)) {
            IconButton(onClick = onToggleTorch, modifier = Modifier.size(48.dp).testTag("camera_torch_toggle")) {
                Icon(
                    imageVector = if (torchOn) Icons.Default.FlashlightOn else Icons.Default.FlashlightOff,
                    contentDescription = if (torchOn) "Turn garage flashlight off" else "Turn garage flashlight on",
                    tint = if (torchOn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}
