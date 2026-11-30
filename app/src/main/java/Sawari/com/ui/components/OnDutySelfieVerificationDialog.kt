package Sawari.com.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraFront
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size as ComposeSize
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import Sawari.com.ui.theme.CharcoalSurface
import Sawari.com.ui.theme.GlassBorder
import Sawari.com.ui.theme.ObsidianBg
import Sawari.com.ui.theme.SawariAmber
import Sawari.com.ui.theme.SawariAmberBright
import Sawari.com.ui.theme.SawariBlue
import Sawari.com.ui.theme.SawariCoral
import Sawari.com.ui.theme.SawariEmerald
import Sawari.com.ui.theme.TextPrimary
import Sawari.com.ui.theme.TextSecondary
import Sawari.com.util.ImageCompressor
import Sawari.com.verification.CaptainFaceVerifier
import Sawari.com.verification.FaceVerificationResult
import Sawari.com.verification.LiveFaceFrameStatus
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Mandatory On-Duty Live Front-Camera Selfie & Automatic ML Kit Face Verification dialog.
 *
 * Uses `PreviewView.ImplementationMode.COMPATIBLE` (TextureView) inside the full-screen Compose
 * Dialog and binds only two lightweight CameraX streams (`Preview` + 640x480 `ImageAnalysis`)
 * with strict `unbindAll()` cleanup on disposal, eliminating Camera2 5000ms session timeouts on
 * emulators and LIMITED/LEGACY hardware front cameras. Gallery uploads are strictly disabled.
 */
@Composable
fun OnDutySelfieVerificationDialog(
    captainName: String,
    registeredKycSelfieBase64: String,
    onVerificationFinished: (FaceVerificationResult) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionDeniedPermanently by remember { mutableStateOf(false) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (!granted) permissionDeniedPermanently = true
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var liveStatus by remember { mutableStateOf(LiveFaceFrameStatus()) }
    var sawEyesOpen by remember { mutableStateOf(false) }
    var blinkObserved by remember { mutableStateOf(false) }
    var isVerifying by remember { mutableStateOf(false) }
    var isCameraReady by remember { mutableStateOf(false) }
    var inlineError by remember { mutableStateOf<String?>(null) }

    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }
    var boundCameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }

    val isDisposed = remember { AtomicBoolean(false) }
    val captureRequested = remember { AtomicBoolean(false) }
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    val liveFaceDetector = remember { CaptainFaceVerifier.createFastLiveDetector() }

    fun verifyCapturedBitmap(bitmap: Bitmap) {
        if (isDisposed.get()) return
        scope.launch {
            val compressedB64 = withContext(Dispatchers.Default) {
                ImageCompressor.compressBitmapToBase64(bitmap).getOrDefault("")
            }
            val outcome = CaptainFaceVerifier.verifyLiveSelfieAgainstKyc(
                liveBitmap = bitmap,
                registeredKycBase64 = registeredKycSelfieBase64,
                blinkObserved = blinkObserved,
                liveSelfieBase64 = compressedB64
            )
            if (!isDisposed.get()) {
                isVerifying = false
                onVerificationFinished(outcome)
            }
        }
    }

    fun captureAndVerify() {
        if (isVerifying || isDisposed.get()) return
        isVerifying = true
        inlineError = null
        captureRequested.set(true)

        // Fallback: if ImageAnalysis hasn't delivered a frame within 900ms, capture directly from TextureView preview
        scope.launch {
            delay(900L)
            if (isDisposed.get()) return@launch
            if (captureRequested.compareAndSet(true, false)) {
                val previewBitmap = runCatching { previewViewRef?.bitmap }.getOrNull()
                if (previewBitmap != null) {
                    verifyCapturedBitmap(previewBitmap)
                } else {
                    isVerifying = false
                    inlineError = "Front camera is still warming up. Please wait a second and tap again."
                }
            }
        }
    }

    // Bind CameraX cleanly after PreviewView is attached and permission is granted,
    // using only 2 lightweight streams (Preview + 640x480 ImageAnalysis) + COMPATIBLE TextureView mode.
    DisposableEffect(hasCameraPermission, previewViewRef, lifecycleOwner) {
        val pv = previewViewRef
        if (!hasCameraPermission || pv == null) {
            onDispose { }
        } else {
            val mainExecutor = ContextCompat.getMainExecutor(context)
            val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
            var activeAnalysis: ImageAnalysis? = null

            cameraProviderFuture.addListener({
                if (isDisposed.get()) return@addListener
                runCatching {
                    val cameraProvider = cameraProviderFuture.get()
                    if (isDisposed.get()) {
                        runCatching { cameraProvider.unbindAll() }
                        return@addListener
                    }
                    boundCameraProvider = cameraProvider

                    val compactResolution = ResolutionSelector.Builder()
                        .setResolutionStrategy(
                            ResolutionStrategy(
                                Size(640, 480),
                                ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                            )
                        )
                        .build()

                    val preview = Preview.Builder()
                        .setResolutionSelector(compactResolution)
                        .build()
                        .also { it.surfaceProvider = pv.surfaceProvider }

                    val analysis = ImageAnalysis.Builder()
                        .setResolutionSelector(compactResolution)
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                    activeAnalysis = analysis

                    analysis.setAnalyzer(cameraExecutor) { proxy ->
                        if (isDisposed.get()) {
                            proxy.close()
                            return@setAnalyzer
                        }

                        // If Captain tapped "Capture Live Selfie", grab this live front-camera frame immediately
                        if (captureRequested.compareAndSet(true, false)) {
                            val rotation = proxy.imageInfo.rotationDegrees
                            val capturedBitmap = runCatching {
                                val raw = proxy.toBitmap()
                                rotateAndMirrorFrontBitmap(raw, rotation)
                            }.getOrNull()
                            proxy.close()
                            mainExecutor.execute {
                                if (isDisposed.get()) return@execute
                                if (capturedBitmap != null) {
                                    verifyCapturedBitmap(capturedBitmap)
                                } else {
                                    val fallback = runCatching { pv.bitmap }.getOrNull()
                                    if (fallback != null) {
                                        verifyCapturedBitmap(fallback)
                                    } else {
                                        isVerifying = false
                                        inlineError = "Failed to capture live camera frame. Please try again."
                                    }
                                }
                            }
                            return@setAnalyzer
                        }

                        analyzeCameraFrame(
                            proxy = proxy,
                            detector = liveFaceDetector,
                            isDisposed = isDisposed,
                            onResult = { status ->
                                mainExecutor.execute {
                                    if (isDisposed.get()) return@execute
                                    liveStatus = status
                                    if (status.isClearFrontalFace) {
                                        if (status.eyesOpenNow) sawEyesOpen = true
                                        if (sawEyesOpen && status.eyesClosedNow) {
                                            blinkObserved = true
                                        }
                                    }
                                }
                            }
                        )
                    }

                    val selector = when {
                        cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) ->
                            CameraSelector.DEFAULT_FRONT_CAMERA
                        cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) ->
                            CameraSelector.DEFAULT_BACK_CAMERA
                        else -> throw IllegalStateException("No camera available on this device.")
                    }

                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        selector,
                        preview,
                        analysis
                    )
                    isCameraReady = true
                    inlineError = null
                }.onFailure { err ->
                    isCameraReady = false
                    inlineError = "Unable to open front camera: ${err.localizedMessage ?: "Please retry"}"
                }
            }, mainExecutor)

            onDispose {
                runCatching { activeAnalysis?.clearAnalyzer() }
                runCatching { boundCameraProvider?.unbindAll() }
                boundCameraProvider = null
                isCameraReady = false
            }
        }
    }

    // Strict teardown order: mark disposed -> unbind camera -> close ML Kit detector -> shut down executor
    DisposableEffect(Unit) {
        onDispose {
            isDisposed.set(true)
            captureRequested.set(false)
            runCatching { boundCameraProvider?.unbindAll() }
            boundCameraProvider = null
            runCatching { liveFaceDetector.close() }
            runCatching { cameraExecutor.shutdownNow() }
        }
    }

    val strings = Sawari.com.ui.i18n.LocalSawariStrings.current

    Dialog(
        onDismissRequest = { if (!isVerifying) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = !isVerifying,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            color = ObsidianBg,
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = SawariEmerald.copy(alpha = 0.16f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraFront,
                                contentDescription = "Live Selfie Verification",
                                tint = SawariEmerald,
                                modifier = Modifier.padding(10.dp).size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = strings.selfieVerificationTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Live front camera only • Verifying $captainName",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                    IconButton(
                        onClick = { if (!isVerifying) onDismiss() },
                        modifier = Modifier.testTag("onduty_selfie_close_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = TextPrimary)
                    }
                }

                // Live Front Camera Viewport — strictly clamped inside remaining height so bottom CTA is never clipped
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    if (!hasCameraPermission) {
                        Sawari3DGlassCard(highlighted = true, accentColor = SawariAmber) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CameraFront,
                                    contentDescription = null,
                                    tint = SawariAmberBright,
                                    modifier = Modifier.size(44.dp)
                                )
                                Text(
                                    text = strings.frontCameraRequired,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = strings.selfieSecurityNote,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    textAlign = TextAlign.Center
                                )
                                Button(
                                    onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SawariEmerald,
                                        contentColor = MaterialTheme.colorScheme.onSecondary
                                    ),
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Text(strings.grantCameraPermission, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        val previewWidth = minOf(maxWidth, maxHeight * 0.78f).coerceAtLeast(180.dp)
                        val previewHeight = minOf(maxHeight, previewWidth / 0.75f).coerceAtLeast(200.dp)
                        Box(
                            modifier = Modifier
                                .width(previewWidth)
                                .height(previewHeight)
                                .clip(RoundedCornerShape(24.dp))
                                .background(Color.Black)
                        ) {
                            AndroidView(
                                factory = { ctx ->
                                    PreviewView(ctx).apply {
                                        // COMPATIBLE (TextureView) avoids SurfaceView session deadlocks inside Compose Dialogs
                                        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                                        scaleType = PreviewView.ScaleType.FILL_CENTER
                                    }.also { pv ->
                                        previewViewRef = pv
                                    }
                                },
                                modifier = Modifier.fillMaxSize()
                            )

                            // Face alignment oval guide
                            val guideColor = when {
                                liveStatus.isClearFrontalFace && blinkObserved -> SawariEmerald
                                liveStatus.isClearFrontalFace -> SawariBlue
                                else -> SawariAmber
                            }
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val ovalW = size.width * 0.66f
                                val ovalH = size.height * 0.56f
                                val topLeft = Offset((size.width - ovalW) / 2f, (size.height - ovalH) / 2.2f)
                                drawOval(
                                    color = guideColor,
                                    topLeft = topLeft,
                                    size = ComposeSize(ovalW, ovalH),
                                    style = Stroke(width = 6.dp.toPx())
                                )
                            }

                            // Live Liveness Status Pill
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = CharcoalSurface.copy(alpha = 0.94f),
                                border = BorderStroke(1.dp, guideColor),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (blinkObserved) Icons.Rounded.CheckCircle else Icons.Rounded.FaceRetouchingNatural,
                                        contentDescription = null,
                                        tint = guideColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = when {
                                            isVerifying -> strings.matchingFaceWithKyc
                                            !isCameraReady -> strings.startingFrontCamera
                                            liveStatus.isClearFrontalFace && blinkObserved -> strings.livenessVerifiedTapBelow
                                            else -> liveStatus.hintMessage
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom Controls & Security Notice — pinned cleanly with generous bottom padding
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    inlineError?.let { err ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SawariCoral.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, SawariCoral.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Warning, contentDescription = null, tint = SawariCoral, modifier = Modifier.size(18.dp))
                                Text(err, style = MaterialTheme.typography.labelMedium, color = SawariCoral)
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CharcoalSurface,
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = strings.selfieSecurityNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }

                    Button(
                        onClick = ::captureAndVerify,
                        enabled = hasCameraPermission && isCameraReady && !isVerifying,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SawariEmerald,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("onduty_selfie_capture_verify_button")
                    ) {
                        if (isVerifying) {
                            CircularProgressIndicator(
                                Modifier.size(22.dp),
                                color = MaterialTheme.colorScheme.onSecondary,
                                strokeWidth = 2.5.dp
                            )
                            Spacer(Modifier.size(10.dp))
                            Text(strings.verifyingCaptainFace, fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Rounded.CameraFront, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.size(8.dp))
                            Text(
                                text = strings.captureSelfieGoOnDuty,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalGetImage::class)
private fun analyzeCameraFrame(
    proxy: ImageProxy,
    detector: com.google.mlkit.vision.face.FaceDetector,
    isDisposed: AtomicBoolean,
    onResult: (LiveFaceFrameStatus) -> Unit
) {
    if (isDisposed.get()) {
        proxy.close()
        return
    }
    val mediaImage = proxy.image
    if (mediaImage == null) {
        proxy.close()
        return
    }
    val rotation = proxy.imageInfo.rotationDegrees
    val input = InputImage.fromMediaImage(mediaImage, rotation)
    val frameW = if (rotation == 90 || rotation == 270) proxy.height else proxy.width
    val frameH = if (rotation == 90 || rotation == 270) proxy.width else proxy.height

    runCatching {
        detector.process(input)
            .addOnSuccessListener { faces ->
                if (!isDisposed.get()) {
                    onResult(CaptainFaceVerifier.evaluateLiveFrame(faces, frameW, frameH))
                }
            }
            .addOnCompleteListener {
                proxy.close()
            }
    }.onFailure {
        proxy.close()
    }
}

private fun rotateAndMirrorFrontBitmap(source: Bitmap, rotationDegrees: Int): Bitmap {
    val matrix = Matrix().apply {
        if (rotationDegrees != 0) postRotate(rotationDegrees.toFloat())
        postScale(-1f, 1f) // Mirror front camera horizontally
    }
    return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
}
