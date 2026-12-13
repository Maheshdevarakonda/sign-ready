package com.signready.app.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CaptureRequest
import android.net.Uri
import android.provider.Settings
import android.util.Range
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.camera2.interop.Camera2Interop
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.signready.app.ai.MediaPipeLandmarkEngine
import com.signready.app.data.model.SignItem
import com.signready.app.ui.components.LandmarkOverlay
import com.signready.app.ui.components.OfflineStatusBadge
import com.signready.app.ui.components.SignTypeChip
import com.signready.app.ui.theme.AmberContainer
import com.signready.app.ui.theme.BorderOutline
import com.signready.app.ui.theme.InkDark
import com.signready.app.ui.theme.OnAmberContainer
import com.signready.app.ui.theme.RetryContainer
import com.signready.app.ui.theme.RetryOrange
import com.signready.app.ui.theme.SuccessContainer
import com.signready.app.ui.theme.SuccessGreen
import com.signready.app.ui.theme.TealPrimary
import com.signready.app.ui.viewmodel.PracticeOutcome
import com.signready.app.ui.viewmodel.PracticeUiState
import java.util.concurrent.Executors

@Composable
fun PracticeScreen(
    uiState: PracticeUiState,
    showSkeletonOverlay: Boolean,
    onSelectSign: (String) -> Unit,
    onStartCapture: () -> Unit,
    onRunBackupSimulation: (Boolean) -> Unit,
    onRetry: () -> Unit,
    onNextSign: () -> Unit,
    onOpenResult: () -> Unit,
    onCameraLandmarks: (com.signready.app.ai.FrameLandmarks) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var useBackupFlow by remember { mutableStateOf(false) }
    var useFrontCamera by remember { mutableStateOf(true) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (!granted) {
            useBackupFlow = false
        }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0B1416))
    ) {
        if (hasCameraPermission && !useBackupFlow) {
            CameraPreviewWithLandmarks(
                useFrontCamera = useFrontCamera,
                onLandmarks = onCameraLandmarks,
                modifier = Modifier.fillMaxSize()
            )
            if (showSkeletonOverlay) {
                LandmarkOverlay(
                    landmarks = uiState.liveLandmarks,
                    modifier = Modifier.fillMaxSize()
                )
            }
        } else if (useBackupFlow) {
            // Backup Guided Practice Stage (works without camera permission)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF102226))
            ) {
                if (showSkeletonOverlay) {
                    LandmarkOverlay(
                        landmarks = uiState.liveLandmarks,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                if (uiState.liveLandmarks == null && !uiState.isCapturing) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PanTool,
                            contentDescription = null,
                            tint = Color(0xFF5EEAD4),
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = "Guided Practice Mode",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        Text(
                            text = "Tap Practice Sign below to preview the hand skeleton and run the on-device coach without a camera.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFCBD5E1)
                        )
                    }
                }
            }
        } else {
            // Camera Permission Denied Recovery Card
            CameraPermissionFallbackCard(
                onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                onOpenAppSettings = {
                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", context.packageName, null)
                    }
                    context.startActivity(intent)
                },
                onUseBackupMode = { useBackupFlow = true },
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 20.dp)
            )
        }

        // Top Overlay: Target Sign Card + Sign Switcher Strip
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OfflineStatusBadge(
                    offlineStatus = uiState.offlineStatus,
                    compact = true
                )
                if (hasCameraPermission && !useBackupFlow) {
                    Surface(
                        color = Color(0xCC0F172A),
                        shape = CircleShape
                    ) {
                        IconButton(
                            onClick = { useFrontCamera = !useFrontCamera },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Cameraswitch,
                                contentDescription = "Switch camera",
                                tint = Color.White
                            )
                        }
                    }
                } else if (useBackupFlow && hasCameraPermission) {
                    OutlinedButton(
                        onClick = { useBackupFlow = false },
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.6f))
                    ) {
                        Text("Use Camera", color = Color.White)
                    }
                }
            }

            // Target Sign Header Card
            uiState.targetSign?.let { sign ->
                TargetSignCard(
                    sign = sign,
                    handsDetectedNow = uiState.handsDetectedNow,
                    isBackupMode = useBackupFlow
                )
            }

            // Quick horizontal vocabulary selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                uiState.signs.forEach { sign ->
                    val selected = sign.id == uiState.targetSign?.id
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectSign(sign.id) },
                        label = {
                            Text(
                                text = sign.displayName,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color(0xD9FFFFFF),
                            labelColor = InkDark,
                            selectedContainerColor = TealPrimary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }

        // Bottom Controls: Outcome Feedback OR 1.5s Capture Trigger
        if (hasCameraPermission || useBackupFlow) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val outcome = uiState.outcome
                if (outcome != null) {
                    OutcomeFeedbackCard(
                        outcome = outcome,
                        onRetry = onRetry,
                        onNextSign = onNextSign,
                        onOpenResult = onOpenResult
                    )
                } else {
                    CaptureControlsCard(
                        isCapturing = uiState.isCapturing,
                        isClassifying = uiState.isClassifying,
                        captureProgress = uiState.captureProgress,
                        isBackupMode = useBackupFlow,
                        onStartCapture = {
                            if (useBackupFlow) onRunBackupSimulation(false) else onStartCapture()
                        },
                        onTestUnsure = { onRunBackupSimulation(true) }
                    )
                }
            }
        }
    }
}

@Composable
private fun TargetSignCard(
    sign: SignItem,
    handsDetectedNow: Int,
    isBackupMode: Boolean
) {
    Surface(
        color = Color(0xEBFFFFFF),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, BorderOutline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Practice sign",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = sign.displayName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = TealPrimary
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    SignTypeChip(
                        isDynamic = sign.isDynamic,
                        requiresTwoHands = sign.requiresTwoHands
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isBackupMode) {
                            "Guided simulator"
                        } else if (handsDetectedNow == 0) {
                            "No hand seen"
                        } else {
                            "$handsDetectedNow hand${if (handsDetectedNow > 1) "s" else ""} ready"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (handsDetectedNow > 0 || isBackupMode) SuccessGreen else RetryOrange,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Text(
                text = sign.description,
                style = MaterialTheme.typography.bodyMedium,
                color = InkDark
            )
        }
    }
}

@Composable
private fun CaptureControlsCard(
    isCapturing: Boolean,
    isClassifying: Boolean,
    captureProgress: Float,
    isBackupMode: Boolean,
    onStartCapture: () -> Unit,
    onTestUnsure: () -> Unit
) {
    Surface(
        color = Color(0xEBFFFFFF),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, BorderOutline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(64.dp)
            ) {
                CircularProgressIndicator(
                    progress = { if (isCapturing || isClassifying) captureProgress else 0f },
                    modifier = Modifier.fillMaxSize(),
                    color = TealPrimary,
                    trackColor = BorderOutline,
                    strokeWidth = 6.dp
                )
                Text(
                    text = if (isCapturing) "${(captureProgress * 1.5f).let { "%.1fs".format(it) }}" else "1.5s",
                    style = MaterialTheme.typography.labelMedium,
                    color = InkDark,
                    fontWeight = FontWeight.Bold
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = onStartCapture,
                    enabled = !isCapturing && !isClassifying,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayCircle,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when {
                            isClassifying -> "Checking sign..."
                            isCapturing -> "Hold steady..."
                            isBackupMode -> "Run Guided Sign"
                            else -> "Practice Sign (1.5s)"
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                if (isBackupMode && !isCapturing && !isClassifying) {
                    OutlinedButton(
                        onClick = onTestUnsure,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Preview \"Not Sure\" Retry State", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun OutcomeFeedbackCard(
    outcome: PracticeOutcome,
    onRetry: () -> Unit,
    onNextSign: () -> Unit,
    onOpenResult: () -> Unit
) {
    val bgColor = when {
        outcome.isUnsure -> AmberContainer
        outcome.isMatch -> SuccessContainer
        else -> RetryContainer
    }
    val accentColor = when {
        outcome.isUnsure -> OnAmberContainer
        outcome.isMatch -> SuccessGreen
        else -> RetryOrange
    }
    val statusIcon = when {
        outcome.isUnsure -> Icons.AutoMirrored.Rounded.HelpOutline
        outcome.isMatch -> Icons.Rounded.CheckCircle
        else -> Icons.Rounded.SwapHoriz
    }
    val headline = when {
        outcome.isUnsure -> "Not sure, try again"
        outcome.isMatch -> "Matched: ${outcome.predictedSign?.displayName ?: outcome.targetSign.displayName}"
        else -> "Detected: ${outcome.predictedSign?.displayName ?: "Another sign"}"
    }

    Surface(
        color = Color(0xF5FFFFFF),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = bgColor,
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = statusIcon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = headline,
                            style = MaterialTheme.typography.titleMedium,
                            color = accentColor
                        )
                        if (!outcome.isUnsure) {
                            Text(
                                text = "Confidence: ${(outcome.confidence * 100).toInt()}%",
                                style = MaterialTheme.typography.bodySmall,
                                color = accentColor,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            // One corrective cue
            Text(
                text = "Coach tip: ${outcome.correctiveCue}",
                style = MaterialTheme.typography.bodyLarge,
                color = InkDark,
                fontWeight = FontWeight.Medium
            )

            // Top-3 close alternatives when confident
            if (!outcome.isUnsure && outcome.top3.size > 1) {
                Text(
                    text = "Top matches: " + outcome.top3.joinToString(" • ") { (sign, score) ->
                        "${sign.displayName} ${(score * 100).toInt()}%"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onRetry,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Try Again")
                }
                Button(
                    onClick = onNextSign,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                ) {
                    Text("Next Sign")
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(Icons.Rounded.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }

            OutlinedButton(
                onClick = onOpenResult,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Open Full Result Screen")
            }
        }
    }
}

@Composable
private fun CameraPermissionFallbackCard(
    onRequestPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onUseBackupMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, BorderOutline)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Rounded.VideocamOff,
                contentDescription = null,
                tint = TealPrimary,
                modifier = Modifier.size(44.dp)
            )
            Text(
                text = "Camera Access Needed",
                style = MaterialTheme.typography.headlineMedium,
                color = InkDark
            )
            Text(
                text = "Sign Ready uses your camera locally on this phone to watch your hand shape. No video ever leaves your device.",
                style = MaterialTheme.typography.bodyMedium
            )
            Button(
                onClick = onRequestPermission,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
            ) {
                Text("Allow Camera Access")
            }
            OutlinedButton(
                onClick = onUseBackupMode,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, TealPrimary)
            ) {
                Text("Continue Without Camera (Guided Mode)", color = TealPrimary)
            }
            OutlinedButton(
                onClick = onOpenAppSettings,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Open Phone App Settings")
            }
        }
    }
}

@Suppress("UnsafeOptInUsageError")
@Composable
private fun CameraPreviewWithLandmarks(
    useFrontCamera: Boolean,
    onLandmarks: (com.signready.app.ai.FrameLandmarks) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val landmarkEngine = remember(context) { MediaPipeLandmarkEngine(context) }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose {
            analysisExecutor.shutdown()
            landmarkEngine.close()
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            PreviewView(ctx).apply {
                scaleType = PreviewView.ScaleType.FILL_CENTER
            }
        },
        update = { previewView ->
            val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
            cameraProviderFuture.addListener({
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }

                val analysisBuilder = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)

                Camera2Interop.Extender(analysisBuilder).setCaptureRequestOption(
                    CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE,
                    Range(30, 30)
                )

                val imageAnalysis = analysisBuilder.build().also { analysis ->
                    analysis.setAnalyzer(analysisExecutor) { imageProxy ->
                        try {
                            val landmarks = landmarkEngine.detect(
                                imageProxy = imageProxy,
                                mirrorHorizontally = useFrontCamera
                            )
                            onLandmarks(landmarks)
                        } finally {
                            imageProxy.close()
                        }
                    }
                }

                val selector = if (useFrontCamera) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }

                runCatching {
                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        selector,
                        preview,
                        imageAnalysis
                    )
                }
            }, ContextCompat.getMainExecutor(context))
        }
    )
}
