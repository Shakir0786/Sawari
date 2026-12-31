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
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraFront
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.RemoveRedEye
import androidx.compose.material.icons.rounded.VerifiedUser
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import Sawari.com.ui.i18n.LocalSawariStrings
import Sawari.com.ui.i18n.tr
import Sawari.com.ui.theme.CharcoalSurface
import Sawari.com.ui.theme.ElevatedCard
import Sawari.com.ui.theme.GlassBorder
import Sawari.com.ui.theme.ObsidianBg
import Sawari.com.ui.theme.SawariAmber
import Sawari.com.ui.theme.SawariAmberBright
import Sawari.com.ui.theme.SawariCoral
import Sawari.com.ui.theme.SawariEmerald
import Sawari.com.ui.theme.SawariEmeraldBright
import Sawari.com.ui.theme.SawariEmeraldSurface
import Sawari.com.ui.theme.TextPrimary
import Sawari.com.ui.theme.TextSecondary
import Sawari.com.util.ImageCompressor
import Sawari.com.verification.BlinkLivenessState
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

private enum class LiveSelfieMode {
    ON_DUTY_VERIFY,
    KYC_ENROLL_CAPTURE
}

/**
 * Mandatory On-Duty Live Front-Camera Selfie & Hands-Free Automatic Blink-Liveness Verification dialog.
 *
 * Automatically captures once the Captain's face is aligned inside the green oval guide and
 * 3 natural eye blinks are detected—no manual capture button required.
 */
@Composable
fun OnDutySelfieVerificationDialog(
    captainName: String,
    registeredKycSelfieBase64: String,
    onVerificationFinished: (FaceVerificationResult) -> Unit,
    onDismiss: () -> Unit
) {
    LiveBlinkSelfieCameraDialog(
        mode = LiveSelfieMode.ON_DUTY_VERIFY,
        captainName = captainName,
        registeredKycSelfieBase64 = registeredKycSelfieBase64,
        onVerificationFinished = onVerificationFinished,
        onKycSelfieCaptured = {},
        onDismiss = onDismiss
    )
}

/**
 * Hands-Free Live Front-Camera Selfie Capture dialog for Captain KYC Signup & Re-KYC uploads.
 *
 * Strictly uses live front camera with green oval alignment + 3-blink liveness auto-capture
 * and on-device ML Kit face validation (gallery uploads are disabled).
 */
@Composable
fun CaptainLiveSelfieCaptureDialog(
    captainName: String,
    onSelfieCaptured: (base64: String) -> Unit,
    onDismiss: () -> Unit
) {
    LiveBlinkSelfieCameraDialog(
        mode = LiveSelfieMode.KYC_ENROLL_CAPTURE,
        captainName = captainName,
        registeredKycSelfieBase64 = "",
        onVerificationFinished = {},
        onKycSelfieCaptured = onSelfieCaptured,
        onDismiss = onDismiss
    )
}

/**
 * Shared hands-free CameraX + ML Kit Live Blink-Liveness Auto-Capture Dialog.
 *
 * Uses `PreviewView.ImplementationMode.COMPATIBLE` (TextureView) inside the full-screen Compose
 * Dialog and binds only two lightweight CameraX streams (`Preview` + 640x480 `ImageAnalysis`)
 * with strict `unbindAll()` cleanup on disposal, eliminating Camera2 5000ms session timeouts on
 * emulators and LIMITED/LEGACY hardware front cameras.
 */
@Composable
private fun LiveBlinkSelfieCameraDialog(
    mode: LiveSelfieMode,
    captainName: String,
    registeredKycSelfieBase64: String,
    onVerificationFinished: (FaceVerificationResult) -> Unit,
    onKycSelfieCaptured: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val strings = LocalSawariStrings.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var liveStatus by remember { mutableStateOf(LiveFaceFrameStatus()) }
    var blinkState by remember { mutableStateOf(BlinkLivenessState()) }
    var isVerifying by remember { mutableStateOf(false) }
    var showCaptureFlash by remember { mutableStateOf(false) }
    var isCameraReady by remember { mutableStateOf(false) }
    var inlineError by remember { mutableStateOf<String?>(null) }

    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }
    var boundCameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }

    val isDisposed = remember { AtomicBoolean(false) }
    val captureRequested = remember { AtomicBoolean(false) }
    val autoCaptureTriggered = remember { AtomicBoolean(false) }
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    val liveFaceDetector = remember { CaptainFaceVerifier.createFastLiveDetector() }

    fun resetForAutoRetry(message: String) {
        if (isDisposed.get()) return
        inlineError = message
        blinkState = BlinkLivenessState()
        isVerifying = false
        showCaptureFlash = false
        captureRequested.set(false)
        autoCaptureTriggered.set(false)
    }

    fun verifyCapturedBitmap(bitmap: Bitmap, completedBlinks: Int) {
        if (isDisposed.get()) return
        scope.launch {
            val compressedB64 = withContext(Dispatchers.Default) {
                ImageCompressor.compressBitmapToBase64(bitmap).getOrDefault("")
            }
            when (mode) {
                LiveSelfieMode.ON_DUTY_VERIFY -> {
                    val outcome = CaptainFaceVerifier.verifyLiveSelfieAgainstKyc(
                        liveBitmap = bitmap,
                        registeredKycBase64 = registeredKycSelfieBase64,
                        blinkObserved = completedBlinks >= CaptainFaceVerifier.REQUIRED_LIVENESS_BLINKS,
                        liveSelfieBase64 = compressedB64
                    )
                    if (!isDisposed.get()) {
                        isVerifying = false
                        showCaptureFlash = false
                        onVerificationFinished(outcome)
                    }
                }
                LiveSelfieMode.KYC_ENROLL_CAPTURE -> {
                    val outcome = CaptainFaceVerifier.validateLiveKycSelfie(
                        liveBitmap = bitmap,
                        blinkCount = completedBlinks,
                        liveSelfieBase64 = compressedB64
                    )
                    if (!isDisposed.get()) {
                        if (outcome.matched && outcome.liveSelfieBase64.isNotBlank()) {
                            isVerifying = false
                            showCaptureFlash = false
                            onKycSelfieCaptured(outcome.liveSelfieBase64)
                        } else {
                            resetForAutoRetry(outcome.reason)
                        }
                    }
                }
            }
        }
    }

    fun triggerAutoCapture(completedBlinks: Int) {
        if (isVerifying || isDisposed.get()) return
        isVerifying = true
        showCaptureFlash = true
        inlineError = null
        captureRequested.set(true)

        scope.launch {
            delay(180L)
            if (!isDisposed.get()) showCaptureFlash = false
        }

        // Fallback: if ImageAnalysis hasn't delivered a frame within 900ms, capture directly from TextureView preview
        scope.launch {
            delay(900L)
            if (isDisposed.get()) return@launch
            if (captureRequested.compareAndSet(true, false)) {
                val previewBitmap = runCatching { previewViewRef?.bitmap }.getOrNull()
                if (previewBitmap != null) {
                    verifyCapturedBitmap(previewBitmap, completedBlinks)
                } else {
                    resetForAutoRetry(
                        strings.tr(
                            "Camera frame unavailable. Hold steady and blink again.",
                            "कैमरा फ़्रेम उपलब्ध नहीं है। स्थिर रहें और फिर से पलक झपकाएं।"
                        )
                    )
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
            var isFrontCamera = true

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

                        // Grab live camera frame immediately once auto-capture is triggered
                        if (captureRequested.compareAndSet(true, false)) {
                            val rotation = proxy.imageInfo.rotationDegrees
                            val capturedBitmap = runCatching {
                                val raw = proxy.toBitmap()
                                rotateAndMirrorBitmap(raw, rotation, mirrorHorizontal = isFrontCamera)
                            }.getOrNull()
                            proxy.close()
                            mainExecutor.execute {
                                if (isDisposed.get()) return@execute
                                val blinksDone = blinkState.blinkCount
                                if (capturedBitmap != null) {
                                    verifyCapturedBitmap(capturedBitmap, blinksDone)
                                } else {
                                    val fallback = runCatching { pv.bitmap }.getOrNull()
                                    if (fallback != null) {
                                        verifyCapturedBitmap(fallback, blinksDone)
                                    } else {
                                        resetForAutoRetry(
                                            strings.tr(
                                                "Failed to capture live frame. Please blink again.",
                                                "लाइव फ़ोटो कैप्चर नहीं हो सकी। कृपया फिर से पलक झपकाएं।"
                                            )
                                        )
                                    }
                                }
                            }
                            return@setAnalyzer
                        }

                        // Skip live detection while verification is actively running
                        if (autoCaptureTriggered.get()) {
                            proxy.close()
                            return@setAnalyzer
                        }

                        analyzeCameraFrame(
                            proxy = proxy,
                            detector = liveFaceDetector,
                            isDisposed = isDisposed,
                            onResult = { status ->
                                mainExecutor.execute {
                                    if (isDisposed.get() || autoCaptureTriggered.get()) return@execute
                                    inlineError = null
                                    liveStatus = status
                                    val nextBlink = CaptainFaceVerifier.advanceBlinkLiveness(blinkState, status)
                                    blinkState = nextBlink
                                    if (nextBlink.isReadyForAutoCapture && autoCaptureTriggered.compareAndSet(false, true)) {
                                        triggerAutoCapture(nextBlink.blinkCount)
                                    }
                                }
                            },
                            onError = { err ->
                                mainExecutor.execute {
                                    if (isDisposed.get() || autoCaptureTriggered.get()) return@execute
                                    if (inlineError == null) {
                                        inlineError = err.localizedMessage ?: strings.tr(
                                            "Preparing face detection...",
                                            "फेस डिटेक्शन तैयार हो रहा है..."
                                        )
                                    }
                                }
                            }
                        )
                    }

                    val useFront = cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)
                    isFrontCamera = useFront
                    val selector = when {
                        useFront -> CameraSelector.DEFAULT_FRONT_CAMERA
                        cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) ->
                            CameraSelector.DEFAULT_BACK_CAMERA
                        else -> throw IllegalStateException(
                            strings.tr("No camera available on this device.", "इस डिवाइस पर कोई कैमरा उपलब्ध नहीं है।")
                        )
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
                    inlineError = strings.tr(
                        "Unable to open front camera: ${err.localizedMessage ?: "Please retry"}",
                        "फ्रंट कैमरा खोलने में समस्या: ${err.localizedMessage ?: "कृपया पुनः प्रयास करें"}"
                    )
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
            autoCaptureTriggered.set(false)
            runCatching { boundCameraProvider?.unbindAll() }
            boundCameraProvider = null
            runCatching { liveFaceDetector.close() }
            runCatching { cameraExecutor.shutdownNow() }
        }
    }

    val isFaceLockedGreen = isCameraReady && (liveStatus.isClearFrontalFace || isVerifying)
    val animatedGuideColor by animateColorAsState(
        targetValue = if (isFaceLockedGreen) SawariEmerald else SawariAmber,
        animationSpec = tween(durationMillis = 220),
        label = "selfieGuideColor"
    )
    val animatedBlinkProgress by animateFloatAsState(
        targetValue = if (isVerifying) 1f else blinkState.progressFraction,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "blinkProgressArc"
    )
    val pulseTransition = rememberInfiniteTransition(label = "greenPulse")
    val greenGlowAlpha by pulseTransition.animateFloat(
        initialValue = 0.20f,
        targetValue = 0.48f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "greenGlowAlpha"
    )

    val requiredBlinks = blinkState.requiredBlinks
    val remainingBlinks = (requiredBlinks - blinkState.blinkCount).coerceAtLeast(0)
    val localizedCaptainName = captainName.ifBlank { strings.tr("Captain", "कैप्टन") }
    val headerTitle = if (mode == LiveSelfieMode.ON_DUTY_VERIFY) {
        strings.selfieVerificationTitle
    } else {
        strings.tr("Live Captain Selfie", "लाइव कैप्टन सेल्फी")
    }
    val headerSubtitle = if (mode == LiveSelfieMode.ON_DUTY_VERIFY) {
        strings.tr(
            "Auto-capture liveness • Verifying $localizedCaptainName",
            "ऑटो-कैप्चर लाइवनेस • $localizedCaptainName की जांच"
        )
    } else {
        strings.tr(
            "Auto-capture liveness • $localizedCaptainName KYC",
            "ऑटो-कैप्चर लाइवनेस • $localizedCaptainName KYC"
        )
    }

    val primaryGuidanceText = when {
        isVerifying -> if (mode == LiveSelfieMode.ON_DUTY_VERIFY) {
            strings.matchingFaceWithKyc
        } else {
            strings.tr("Auto-captured! Verifying live selfie...", "फ़ोटो कैप्चर हो गई! लाइव सेल्फी जांची जा रही है...")
        }
        !isCameraReady -> strings.startingFrontCamera
        !liveStatus.isClearFrontalFace -> liveStatus.hintMessage
        blinkState.blinkCount == 0 -> strings.tr(
            "Face visible! Blink $requiredBlinks times",
            "चेहरा दिख रहा है! $requiredBlinks बार पलक झपकाएं"
        )
        remainingBlinks == 1 -> strings.tr(
            "Almost done! Blink 1 last time",
            "बस हो गया! 1 बार और पलक झपकाएं"
        )
        remainingBlinks > 1 -> strings.tr(
            "Blink ${blinkState.blinkCount}/$requiredBlinks done! Blink $remainingBlinks more times",
            "${blinkState.blinkCount}/$requiredBlinks पलक पूरी! $remainingBlinks बार और झपकाएं"
        )
        else -> strings.tr("Hold steady • Auto-capturing...", "स्थिर रहें • ऑटो-कैप्चर हो रहा है...")
    }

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
                    .padding(horizontal = 16.dp, vertical = 10.dp),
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
                                contentDescription = headerTitle,
                                tint = SawariEmerald,
                                modifier = Modifier
                                    .padding(9.dp)
                                    .size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = headerTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = headerSubtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = { if (!isVerifying) onDismiss() },
                        modifier = Modifier.testTag("onduty_selfie_close_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.close, tint = TextPrimary)
                    }
                }

                // Live Front Camera Viewport with Green Line Oval + Blink Sweep Arc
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
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                ) {
                                    Text(strings.grantCameraPermission, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        val previewWidth = minOf(maxWidth, maxHeight * 0.78f).coerceAtLeast(180.dp)
                        val previewHeight = minOf(maxHeight, previewWidth / 0.74f).coerceAtLeast(210.dp)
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

                            // Green alignment oval + live pulsing glow + sweeping blink-progress green ring
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val ovalW = size.width * 0.68f
                                val ovalH = size.height * 0.58f
                                val ovalTopLeft = Offset(
                                    x = (size.width - ovalW) / 2f,
                                    y = (size.height - ovalH) / 2.25f
                                )
                                val ovalSize = ComposeSize(ovalW, ovalH)

                                // Outer emerald glow halo when face is clearly visible in green zone
                                if (isFaceLockedGreen) {
                                    drawOval(
                                        color = SawariEmerald.copy(alpha = greenGlowAlpha),
                                        topLeft = Offset(ovalTopLeft.x - 5.dp.toPx(), ovalTopLeft.y - 5.dp.toPx()),
                                        size = ComposeSize(ovalW + 10.dp.toPx(), ovalH + 10.dp.toPx()),
                                        style = Stroke(width = 10.dp.toPx())
                                    )
                                }

                                // Base alignment line (Amber when aligning -> Bright Green when face is properly visible)
                                drawOval(
                                    color = animatedGuideColor.copy(alpha = if (isFaceLockedGreen) 0.55f else 0.90f),
                                    topLeft = ovalTopLeft,
                                    size = ovalSize,
                                    style = Stroke(width = 4.5.dp.toPx())
                                )

                                // Bright sweeping Green Liveness Arc filling as blinks complete (33% -> 66% -> 100%)
                                val sweepAngle = if (isFaceLockedGreen && animatedBlinkProgress == 0f) {
                                    360f
                                } else {
                                    animatedBlinkProgress * 360f
                                }
                                if (isFaceLockedGreen && sweepAngle > 0f) {
                                    drawArc(
                                        color = if (animatedBlinkProgress > 0f) SawariEmeraldBright else SawariEmerald,
                                        startAngle = -90f,
                                        sweepAngle = sweepAngle,
                                        useCenter = false,
                                        topLeft = ovalTopLeft,
                                        size = ovalSize,
                                        style = Stroke(
                                            width = if (animatedBlinkProgress > 0f) 7.dp.toPx() else 5.dp.toPx(),
                                            cap = StrokeCap.Round
                                        )
                                    )
                                }
                            }

                            // Brief emerald shutter flash when auto-capture fires
                            if (showCaptureFlash) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(SawariEmerald.copy(alpha = 0.28f))
                                )
                            }

                            // Top live badge showing Green Lock / Hands-Free Auto-Capture status
                            Surface(
                                shape = CircleShape,
                                color = CharcoalSurface.copy(alpha = 0.90f),
                                border = BorderStroke(1.dp, animatedGuideColor.copy(alpha = 0.85f)),
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isFaceLockedGreen) Icons.Rounded.VerifiedUser else Icons.Rounded.FaceRetouchingNatural,
                                        contentDescription = null,
                                        tint = animatedGuideColor,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = when {
                                            isVerifying -> strings.tr("AUTO-CAPTURED", "ऑटो-कैप्चर पूरा")
                                            isFaceLockedGreen -> strings.tr("FACE LOCKED • AUTO-CAPTURE ON", "चेहरा लॉक • ऑटो-कैप्चर चालू")
                                            else -> strings.tr("ALIGN FACE IN FRAME", "चेहरा फ़्रेम में रखें")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isFaceLockedGreen) SawariEmeraldBright else SawariAmberBright,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            // Bottom overlay live instruction pill inside preview
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = CharcoalSurface.copy(alpha = 0.94f),
                                border = BorderStroke(1.dp, animatedGuideColor),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(horizontal = 12.dp, vertical = 12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (isVerifying) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            color = SawariEmeraldBright,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(
                                            imageVector = if (isFaceLockedGreen) Icons.Rounded.RemoveRedEye else Icons.Rounded.FaceRetouchingNatural,
                                            contentDescription = null,
                                            tint = animatedGuideColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Text(
                                        text = primaryGuidanceText,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Hands-Free Blink Progress & Auto-Verification Footer (NO manual capture button)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(bottom = 8.dp),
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
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Warning,
                                    contentDescription = null,
                                    tint = SawariCoral,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = err,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SawariCoral
                                )
                            }
                        }
                    }

                    // 3-Blink Liveness Progress Pills
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("live_selfie_blink_progress"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (step in 1..requiredBlinks) {
                            val completed = blinkState.blinkCount >= step || isVerifying
                            val isActive = !completed && isFaceLockedGreen && blinkState.blinkCount == step - 1
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = when {
                                    completed -> SawariEmeraldSurface
                                    isActive -> CharcoalSurface
                                    else -> ElevatedCard
                                },
                                border = BorderStroke(
                                    width = if (completed || isActive) 1.5.dp else 1.dp,
                                    color = when {
                                        completed -> SawariEmerald
                                        isActive -> SawariEmerald.copy(alpha = 0.65f)
                                        else -> GlassBorder
                                    }
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = if (completed) Icons.Rounded.CheckCircle else Icons.Rounded.RemoveRedEye,
                                        contentDescription = strings.tr("Blink $step", "पलक $step"),
                                        tint = when {
                                            completed -> SawariEmeraldBright
                                            isActive -> SawariEmerald
                                            else -> TextSecondary
                                        },
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = strings.tr("Blink $step", "पलक $step"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (completed) SawariEmeraldBright else TextPrimary,
                                        fontWeight = if (completed || isActive) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    // Hands-Free Auto-Capture Info Strip
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isFaceLockedGreen) SawariEmeraldSurface else CharcoalSurface,
                        border = BorderStroke(
                            1.dp,
                            if (isFaceLockedGreen) SawariEmerald.copy(alpha = 0.65f) else GlassBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("live_selfie_auto_status")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (isVerifying) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = SawariEmeraldBright,
                                    strokeWidth = 2.4.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = if (isFaceLockedGreen) SawariEmeraldBright else SawariAmberBright,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = when {
                                        isVerifying -> if (mode == LiveSelfieMode.ON_DUTY_VERIFY) {
                                            strings.verifyingCaptainFace
                                        } else {
                                            strings.tr("Verifying Live Selfie...", "लाइव सेल्फी जांची जा रही है...")
                                        }
                                        isFaceLockedGreen -> strings.tr(
                                            "Hands-Free Auto-Capture Active (${blinkState.blinkCount}/$requiredBlinks blinks)",
                                            "हैंड्स-फ़्री ऑटो-कैप्चर चालू (${blinkState.blinkCount}/$requiredBlinks पलक)"
                                        )
                                        else -> strings.tr(
                                            "Hands-Free Auto-Capture • No button click needed",
                                            "हैंड्स-फ़्री ऑटो-कैप्चर • बटन दबाने की ज़रूरत नहीं"
                                        )
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isFaceLockedGreen) SawariEmeraldBright else TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isVerifying) {
                                        strings.tr(
                                            "Live blink liveness verified. Checking clarity & identity...",
                                            "लाइव पलक जांच सफल। स्पष्टता और पहचान जांची जा रही है..."
                                        )
                                    } else {
                                        strings.tr(
                                            "Keep face inside green ring & blink $requiredBlinks times naturally. Photo captures automatically.",
                                            "चेहरा हरे घेरे में रखें और स्वाभाविक रूप से $requiredBlinks बार पलक झपकाएं। फ़ोटो अपने आप कैप्चर होगी।"
                                        )
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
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
    onResult: (LiveFaceFrameStatus) -> Unit,
    onError: (Exception) -> Unit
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
            .addOnFailureListener { err ->
                if (!isDisposed.get()) {
                    onError(err)
                }
            }
            .addOnCompleteListener {
                proxy.close()
            }
    }.onFailure { err ->
        proxy.close()
        if (!isDisposed.get() && err is Exception) {
            onError(err)
        }
    }
}

private fun rotateAndMirrorBitmap(
    source: Bitmap,
    rotationDegrees: Int,
    mirrorHorizontal: Boolean
): Bitmap {
    val matrix = Matrix().apply {
        if (rotationDegrees != 0) postRotate(rotationDegrees.toFloat())
        if (mirrorHorizontal) postScale(-1f, 1f)
    }
    return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
}
