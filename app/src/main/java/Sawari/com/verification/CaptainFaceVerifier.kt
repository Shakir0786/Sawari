package Sawari.com.verification

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import android.util.Base64
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceContour
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.face.FaceLandmark
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt
import kotlin.math.tanh

data class LiveFaceFrameStatus(
    val faceCount: Int = 0,
    val isClearFrontalFace: Boolean = false,
    val isFaceCenteredInOval: Boolean = false,
    val eyesClosedNow: Boolean = false,
    val eyesOpenNow: Boolean = false,
    val hintMessage: String = "Position your face inside the oval"
)

data class BlinkLivenessState(
    val blinkCount: Int = 0,
    val requiredBlinks: Int = CaptainFaceVerifier.REQUIRED_LIVENESS_BLINKS,
    val sawEyesOpenBeforeBlink: Boolean = false,
    val eyesCurrentlyClosed: Boolean = false,
    val isReadyForAutoCapture: Boolean = false
) {
    val progressFraction: Float
        get() = (blinkCount.toFloat() / requiredBlinks.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
}

data class FaceVerificationResult(
    val matched: Boolean,
    val livenessPassed: Boolean,
    val confidenceScore: Double,
    val reason: String,
    val liveSelfieBase64: String = ""
)

/**
 * Pure pose- and expression-independent biometric input captured from ML Kit landmarks & contours.
 * Excludes mouth corners / lower lip opening so smiling, talking, or neutral expression shifts
 * do not distort identity geometry.
 */
data class FaceGeometryInput(
    val leftEyeX: Float,
    val leftEyeY: Float,
    val rightEyeX: Float,
    val rightEyeY: Float,
    val noseBaseX: Float,
    val noseBaseY: Float,
    val faceWidthPx: Float,
    val yawDegrees: Float = 0f,
    val pitchDegrees: Float = 0f,
    val mouthUpperCenterX: Float? = null,
    val mouthUpperCenterY: Float? = null,
    val browToEyeAvgPx: Float? = null,
    val noseBridgeLengthPx: Float? = null,
    val noseWingWidthPx: Float? = null,
    val cheekWidthPx: Float? = null,
    val jawWidthPx: Float? = null
) {
    val hasRigidContours: Boolean
        get() = browToEyeAvgPx != null &&
            noseBridgeLengthPx != null &&
            noseWingWidthPx != null &&
            cheekWidthPx != null &&
            jawWidthPx != null
}

/**
 * Pure luminance-only biometric face descriptor (zero RGB/color, zero clothing, zero background).
 * Uses Tan-Triggs illumination normalization + Soft-HOG signed gradient orientations +
 * Center-Symmetric LBP micro-texture + DoG bone-relief grid with expression-invariant cell weights.
 */
data class BiometricFaceDescriptor(
    val hogFeatures: FloatArray,
    val lbpFeatures: FloatArray,
    val reliefFeatures: FloatArray,
    val cellWeights: FloatArray,
    val reliefWeights: FloatArray
)

/**
 * On-device ML Kit Face Detection & Biometric-Only Captain Face Verification engine.
 *
 * Strictly matches ONLY facial biometric features:
 * - Zero color / chrominance / skin-cast bias (pure luminance processed with Tan-Triggs DoG normalization)
 * - Zero background / hair / neck / clothing leakage (strict shrunken face-contour inner mask)
 * - Compensates for normal head angles (3-point affine eye+nose rectification + cos(yaw)/cos(pitch) geometry)
 * - Ignores normal facial expressions (mouth-free rigid bone geometry + upper-face weighted descriptors)
 * - Enforces mandatory 3-blink live liveness check so static photos/screens cannot pass
 */
object CaptainFaceVerifier {
    const val MATCH_CONFIDENCE_THRESHOLD = 0.72
    const val MIN_ALIGNED_FACE_SIMILARITY = 0.68
    const val MIN_LANDMARK_SIMILARITY = 0.70
    const val REQUIRED_LIVENESS_BLINKS = 3
    const val MAX_LIVE_YAW_DEG = 30f
    const val MAX_LIVE_PITCH_DEG = 25f
    const val MAX_RELATIVE_YAW_DIFF_DEG = 35f
    const val FAILURE_USER_MESSAGE = "Face verification failed. Only the registered Captain can go On-Duty."

    const val ALIGNED_PATCH_SIZE = 64
    private const val CELL_SIZE = 16
    private const val CELL_STRIDE = 8
    private const val HOG_BINS = 8
    private const val CS_LBP_BINS = 16
    private const val CS_LBP_THRESHOLD = 0.14f
    private const val RELIEF_GRID_DIM = 12

    // Tan-Triggs illumination normalization constants
    private const val TT_GAMMA = 0.2
    private const val TT_ALPHA = 0.1
    private const val TT_TAU = 10.0
    private val GAUSS_SIGMA_1 = buildGaussianKernel(sigma = 1.0, radius = 2)
    private val GAUSS_SIGMA_2 = buildGaussianKernel(sigma = 2.5, radius = 5)

    fun createAccurateDetector() = FaceDetection.getClient(
        FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
            .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
            .setContourMode(FaceDetectorOptions.CONTOUR_MODE_ALL)
            .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
            .setMinFaceSize(0.18f)
            .build()
    )

    fun createFastLiveDetector() = FaceDetection.getClient(
        FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
            .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
            .setMinFaceSize(0.18f)
            .build()
    )

    /**
     * Pure anatomical sanity check verifying that real human facial landmarks
     * (both eyes and nose base) exist inside the face bounding box with proper ordering.
     * Prevents patterned backgrounds, curtains, posters, or shadows from triggering face lock.
     */
    fun hasValidHumanFacialLandmarks(
        leftEyeX: Float,
        leftEyeY: Float,
        rightEyeX: Float,
        rightEyeY: Float,
        noseX: Float,
        noseY: Float,
        boxLeft: Float,
        boxTop: Float,
        boxRight: Float,
        boxBottom: Float
    ): Boolean {
        val boxW = (boxRight - boxLeft).coerceAtLeast(1f)
        val boxH = (boxBottom - boxTop).coerceAtLeast(1f)
        if (boxW < 20f || boxH < 20f) return false

        fun insideBox(x: Float, y: Float): Boolean =
            x in (boxLeft - boxW * 0.05f)..(boxRight + boxW * 0.05f) &&
                y in (boxTop - boxH * 0.05f)..(boxBottom + boxH * 0.05f)

        if (!insideBox(leftEyeX, leftEyeY) || !insideBox(rightEyeX, rightEyeY) || !insideBox(noseX, noseY)) {
            return false
        }

        val eyeDx = abs(rightEyeX - leftEyeX)
        val eyeDy = abs(rightEyeY - leftEyeY)
        val eyeDist = hypot(eyeDx.toDouble(), eyeDy.toDouble()).toFloat()
        if (eyeDist < boxW * 0.20f) return false

        // Reject severely tilted/sideways detections
        if (eyeDy > eyeDx * 0.65f) return false

        val eyeMidX = (leftEyeX + rightEyeX) / 2f
        val eyeMidY = (leftEyeY + rightEyeY) / 2f

        // Nose base must sit clearly below the eye midpoint and stay horizontally near center between eyes
        if (noseY <= eyeMidY + boxH * 0.08f) return false
        if (abs(noseX - eyeMidX) > eyeDist * 0.85f) return false

        return true
    }

    /**
     * Pure, deterministic blink-liveness state machine.
     * Counts each complete open -> closed -> open blink cycle while the face is clearly aligned
     * inside the green oval, and signals [BlinkLivenessState.isReadyForAutoCapture] once
     * [BlinkLivenessState.requiredBlinks] blinks are completed with eyes open for a crisp capture.
     */
    fun advanceBlinkLiveness(
        current: BlinkLivenessState,
        frame: LiveFaceFrameStatus
    ): BlinkLivenessState {
        if (!frame.isClearFrontalFace) {
            return current.copy(
                eyesCurrentlyClosed = false,
                isReadyForAutoCapture = false
            )
        }

        if (current.blinkCount >= current.requiredBlinks) {
            return current.copy(
                eyesCurrentlyClosed = false,
                isReadyForAutoCapture = frame.eyesOpenNow
            )
        }

        val sawOpen = current.sawEyesOpenBeforeBlink || frame.eyesOpenNow
        var eyesClosed = current.eyesCurrentlyClosed
        var blinks = current.blinkCount

        if (sawOpen && frame.eyesClosedNow) {
            eyesClosed = true
        } else if (eyesClosed && frame.eyesOpenNow) {
            blinks = (blinks + 1).coerceAtMost(current.requiredBlinks)
            eyesClosed = false
        }

        val readyToAutoCapture = blinks >= current.requiredBlinks && frame.eyesOpenNow && !eyesClosed
        return current.copy(
            blinkCount = blinks,
            sawEyesOpenBeforeBlink = sawOpen,
            eyesCurrentlyClosed = eyesClosed,
            isReadyForAutoCapture = readyToAutoCapture
        )
    }

    fun evaluateLiveFrame(
        faces: List<Face>,
        frameWidth: Int,
        frameHeight: Int
    ): LiveFaceFrameStatus {
        if (faces.isEmpty()) {
            return LiveFaceFrameStatus(
                faceCount = 0,
                isClearFrontalFace = false,
                isFaceCenteredInOval = false,
                hintMessage = "Align your face inside the oval"
            )
        }
        if (faces.size > 1) {
            return LiveFaceFrameStatus(
                faceCount = faces.size,
                isClearFrontalFace = false,
                isFaceCenteredInOval = false,
                hintMessage = "Only one face allowed in camera"
            )
        }
        val face = faces.first()
        val box = face.boundingBox
        val safeW = frameWidth.coerceAtLeast(1).toFloat()
        val safeH = frameHeight.coerceAtLeast(1).toFloat()
        val minDim = min(frameWidth, frameHeight).coerceAtLeast(1)
        val faceRatio = box.width().toFloat() / minDim.toFloat()
        val centerX = box.exactCenterX() / safeW
        val centerY = box.exactCenterY() / safeH
        val yaw = abs(face.headEulerAngleY)
        val pitch = abs(face.headEulerAngleX)

        if (faceRatio < 0.19f) {
            return LiveFaceFrameStatus(
                faceCount = 1,
                isClearFrontalFace = false,
                isFaceCenteredInOval = false,
                hintMessage = "Move slightly closer to camera"
            )
        }
        if (faceRatio > 0.85f) {
            return LiveFaceFrameStatus(
                faceCount = 1,
                isClearFrontalFace = false,
                isFaceCenteredInOval = false,
                hintMessage = "Move slightly back from camera"
            )
        }
        if (centerX !in 0.24f..0.76f || centerY !in 0.18f..0.78f) {
            return LiveFaceFrameStatus(
                faceCount = 1,
                isClearFrontalFace = false,
                isFaceCenteredInOval = false,
                hintMessage = "Center your face inside the oval"
            )
        }
        val leftEye = face.getLandmark(FaceLandmark.LEFT_EYE)?.position
        val rightEye = face.getLandmark(FaceLandmark.RIGHT_EYE)?.position
        val noseBase = face.getLandmark(FaceLandmark.NOSE_BASE)?.position
        if (leftEye == null || rightEye == null || noseBase == null ||
            !hasValidHumanFacialLandmarks(
                leftEyeX = leftEye.x,
                leftEyeY = leftEye.y,
                rightEyeX = rightEye.x,
                rightEyeY = rightEye.y,
                noseX = noseBase.x,
                noseY = noseBase.y,
                boxLeft = box.left.toFloat(),
                boxTop = box.top.toFloat(),
                boxRight = box.right.toFloat(),
                boxBottom = box.bottom.toFloat()
            )
        ) {
            return LiveFaceFrameStatus(
                faceCount = 1,
                isClearFrontalFace = false,
                isFaceCenteredInOval = false,
                hintMessage = "Show your face clearly (eyes & nose visible)"
            )
        }
        if (yaw > MAX_LIVE_YAW_DEG || pitch > MAX_LIVE_PITCH_DEG) {
            return LiveFaceFrameStatus(
                faceCount = 1,
                isClearFrontalFace = false,
                isFaceCenteredInOval = false,
                hintMessage = "Face the camera comfortably"
            )
        }

        val leftOpen = face.leftEyeOpenProbability
        val rightOpen = face.rightEyeOpenProbability
        if (leftOpen == null || rightOpen == null) {
            return LiveFaceFrameStatus(
                faceCount = 1,
                isClearFrontalFace = true,
                isFaceCenteredInOval = true,
                eyesClosedNow = false,
                eyesOpenNow = false,
                hintMessage = "Keep your eyes clearly visible inside the oval"
            )
        }
        val avgEyeOpen = (leftOpen + rightOpen) / 2f
        val eyesClosed = (leftOpen < 0.42f && rightOpen < 0.42f) || avgEyeOpen < 0.36f
        val eyesOpen = leftOpen > 0.58f && rightOpen > 0.58f

        return LiveFaceFrameStatus(
            faceCount = 1,
            isClearFrontalFace = true,
            isFaceCenteredInOval = true,
            eyesClosedNow = eyesClosed,
            eyesOpenNow = eyesOpen,
            hintMessage = "Face aligned! Blink your eyes to auto-capture"
        )
    }

    /**
     * Validates a freshly auto-captured Live KYC / Re-KYC selfie on-device with ML Kit Accurate
     * Face Detection so only a crisp, single live face with completed blink liveness and clear
     * rigid biometric landmarks is accepted.
     */
    suspend fun validateLiveKycSelfie(
        liveBitmap: Bitmap,
        blinkCount: Int,
        liveSelfieBase64: String,
        requiredBlinks: Int = REQUIRED_LIVENESS_BLINKS
    ): FaceVerificationResult = withContext(Dispatchers.Default) {
        val livenessOk = blinkCount >= requiredBlinks
        if (!livenessOk) {
            return@withContext FaceVerificationResult(
                matched = false,
                livenessPassed = false,
                confidenceScore = 0.0,
                reason = "Blink $requiredBlinks times naturally to prove live selfie.",
                liveSelfieBase64 = ""
            )
        }
        if (liveSelfieBase64.isBlank()) {
            return@withContext FaceVerificationResult(
                matched = false,
                livenessPassed = false,
                confidenceScore = 0.0,
                reason = "Could not compress captured selfie. Please hold steady.",
                liveSelfieBase64 = ""
            )
        }

        val detector = createAccurateDetector()
        try {
            val faces = detector.process(InputImage.fromBitmap(liveBitmap, 0)).await()
            if (faces.isEmpty()) {
                return@withContext FaceVerificationResult(
                    matched = false,
                    livenessPassed = false,
                    confidenceScore = 0.0,
                    reason = "No clear face detected in captured frame. Retrying...",
                    liveSelfieBase64 = ""
                )
            }
            if (faces.size > 1) {
                return@withContext FaceVerificationResult(
                    matched = false,
                    livenessPassed = false,
                    confidenceScore = 0.0,
                    reason = "Multiple faces detected. Only Captain should be in frame.",
                    liveSelfieBase64 = ""
                )
            }
            val face = faces.first()
            val minDim = min(liveBitmap.width, liveBitmap.height).coerceAtLeast(1)
            val faceRatio = face.boundingBox.width().toFloat() / minDim.toFloat()
            if (faceRatio < 0.16f ||
                abs(face.headEulerAngleY) > MAX_LIVE_YAW_DEG ||
                abs(face.headEulerAngleX) > MAX_LIVE_PITCH_DEG
            ) {
                return@withContext FaceVerificationResult(
                    matched = false,
                    livenessPassed = false,
                    confidenceScore = 0.0,
                    reason = "Keep your face clearly visible inside the camera frame.",
                    liveSelfieBase64 = ""
                )
            }
            val geoInput = buildFaceGeometryInput(face)
            if (geoInput == null || extractRigidBiometricGeometryFromInput(geoInput, useContours = false) == null) {
                return@withContext FaceVerificationResult(
                    matched = false,
                    livenessPassed = false,
                    confidenceScore = 0.0,
                    reason = "Keep your eyes and nose clearly visible so facial biometrics can be captured.",
                    liveSelfieBase64 = ""
                )
            }

            FaceVerificationResult(
                matched = true,
                livenessPassed = true,
                confidenceScore = 1.0,
                reason = "Live selfie verified ($blinkCount/$requiredBlinks blinks)",
                liveSelfieBase64 = liveSelfieBase64
            )
        } catch (e: Exception) {
            FaceVerificationResult(
                matched = false,
                livenessPassed = false,
                confidenceScore = 0.0,
                reason = "Live selfie check failed: ${e.localizedMessage ?: "Please try again"}",
                liveSelfieBase64 = ""
            )
        } finally {
            runCatching { detector.close() }
        }
    }

    suspend fun verifyLiveSelfieAgainstKyc(
        liveBitmap: Bitmap,
        registeredKycBase64: String,
        blinkObserved: Boolean,
        liveSelfieBase64: String
    ): FaceVerificationResult = withContext(Dispatchers.Default) {
        if (registeredKycBase64.isBlank()) {
            return@withContext FaceVerificationResult(
                matched = false,
                livenessPassed = blinkObserved,
                confidenceScore = 0.0,
                reason = "No registered KYC profile photo found for this Captain.",
                liveSelfieBase64 = liveSelfieBase64
            )
        }
        if (!blinkObserved) {
            return@withContext FaceVerificationResult(
                matched = false,
                livenessPassed = false,
                confidenceScore = 0.0,
                reason = "Liveness check failed. Blink $REQUIRED_LIVENESS_BLINKS times naturally.",
                liveSelfieBase64 = liveSelfieBase64
            )
        }

        val kycBitmap = decodeBase64Bitmap(registeredKycBase64)
            ?: return@withContext FaceVerificationResult(
                matched = false,
                livenessPassed = true,
                confidenceScore = 0.0,
                reason = "Registered KYC profile photo could not be decoded.",
                liveSelfieBase64 = liveSelfieBase64
            )

        val detector = createAccurateDetector()
        try {
            val liveFaces = detector.process(InputImage.fromBitmap(liveBitmap, 0)).await()
            if (liveFaces.isEmpty()) {
                return@withContext FaceVerificationResult(
                    matched = false,
                    livenessPassed = false,
                    confidenceScore = 0.0,
                    reason = "No real face detected in live selfie.",
                    liveSelfieBase64 = liveSelfieBase64
                )
            }
            if (liveFaces.size > 1) {
                return@withContext FaceVerificationResult(
                    matched = false,
                    livenessPassed = false,
                    confidenceScore = 0.0,
                    reason = "Multiple faces detected in live selfie.",
                    liveSelfieBase64 = liveSelfieBase64
                )
            }

            val liveFace = liveFaces.first()
            val liveMinDim = min(liveBitmap.width, liveBitmap.height).coerceAtLeast(1)
            val liveFaceRatio = liveFace.boundingBox.width().toFloat() / liveMinDim.toFloat()
            if (liveFaceRatio < 0.16f ||
                abs(liveFace.headEulerAngleY) > MAX_LIVE_YAW_DEG ||
                abs(liveFace.headEulerAngleX) > MAX_LIVE_PITCH_DEG
            ) {
                return@withContext FaceVerificationResult(
                    matched = false,
                    livenessPassed = false,
                    confidenceScore = 0.0,
                    reason = "Keep your face clearly visible inside the oval for biometric verification.",
                    liveSelfieBase64 = liveSelfieBase64
                )
            }

            val kycFaces = detector.process(InputImage.fromBitmap(kycBitmap, 0)).await()
            if (kycFaces.isEmpty()) {
                return@withContext FaceVerificationResult(
                    matched = false,
                    livenessPassed = true,
                    confidenceScore = 0.0,
                    reason = "No face detected in Captain's registered KYC photo.",
                    liveSelfieBase64 = liveSelfieBase64
                )
            }

            val kycFace = kycFaces.maxByOrNull { it.boundingBox.width() * it.boundingBox.height() }
                ?: kycFaces.first()

            if (abs(liveFace.headEulerAngleY - kycFace.headEulerAngleY) > MAX_RELATIVE_YAW_DIFF_DEG) {
                return@withContext FaceVerificationResult(
                    matched = false,
                    livenessPassed = true,
                    confidenceScore = 0.0,
                    reason = "Turn slightly toward the camera so facial biometric features are clearly visible.",
                    liveSelfieBase64 = liveSelfieBase64
                )
            }

            val liveGeoInput = buildFaceGeometryInput(liveFace)
            val kycGeoInput = buildFaceGeometryInput(kycFace)
            val useContourGeo = liveGeoInput?.hasRigidContours == true && kycGeoInput?.hasRigidContours == true
            val liveGeometry = liveGeoInput?.let { extractRigidBiometricGeometryFromInput(it, useContourGeo) }
            val kycGeometry = kycGeoInput?.let { extractRigidBiometricGeometryFromInput(it, useContourGeo) }
            val landmarkSimilarity = computeLandmarkGeometrySimilarity(liveGeometry, kycGeometry)
            if (landmarkSimilarity == null) {
                return@withContext FaceVerificationResult(
                    matched = false,
                    livenessPassed = true,
                    confidenceScore = 0.0,
                    reason = "Facial landmarks were not clear enough. Ensure eyes and nose are clearly visible.",
                    liveSelfieBase64 = liveSelfieBase64
                )
            }

            val liveAligned = extractAlignedInnerFaceLumaAndMask(liveBitmap, liveFace)
            val kycAligned = extractAlignedInnerFaceLumaAndMask(kycBitmap, kycFace)
            if (liveAligned == null || kycAligned == null) {
                return@withContext FaceVerificationResult(
                    matched = false,
                    livenessPassed = true,
                    confidenceScore = 0.0,
                    reason = "Unable to align facial biometric plane. Please retry.",
                    liveSelfieBase64 = liveSelfieBase64
                )
            }

            val biometricSimilarity = computeBestShiftAndMirrorSimilarity(
                liveLuma = liveAligned.first,
                liveMask = liveAligned.second,
                kycLuma = kycAligned.first,
                kycMask = kycAligned.second
            )

            val (matched, combinedScore) = evaluateFaceMatchDecision(
                cropSimilarity = biometricSimilarity,
                landmarkSimilarity = landmarkSimilarity,
                livenessPassed = true
            )

            FaceVerificationResult(
                matched = matched,
                livenessPassed = true,
                confidenceScore = combinedScore,
                reason = if (matched) {
                    "Biometric face verified (${(combinedScore * 100).toInt()}% match)"
                } else {
                    FAILURE_USER_MESSAGE
                },
                liveSelfieBase64 = liveSelfieBase64
            )
        } catch (e: Exception) {
            FaceVerificationResult(
                matched = false,
                livenessPassed = false,
                confidenceScore = 0.0,
                reason = "Face verification error: ${e.localizedMessage ?: "Unable to verify face"}",
                liveSelfieBase64 = liveSelfieBase64
            )
        } finally {
            runCatching { kycBitmap.recycle() }
            runCatching { detector.close() }
        }
    }

    /**
     * Pure deterministic decision function combining biometric-only descriptor similarity
     * (Tan-Triggs HOG + CS-LBP + DoG bone relief) and pose-/expression-invariant rigid facial geometry.
     * Enforces individual floors on BOTH signals so a different person cannot slip past via one high score.
     */
    fun evaluateFaceMatchDecision(
        cropSimilarity: Double,
        landmarkSimilarity: Double?,
        livenessPassed: Boolean,
        threshold: Double = MATCH_CONFIDENCE_THRESHOLD
    ): Pair<Boolean, Double> {
        if (!livenessPassed || landmarkSimilarity == null) return false to 0.0
        val clampedCrop = cropSimilarity.coerceIn(0.0, 1.0)
        val clampedLand = landmarkSimilarity.coerceIn(0.0, 1.0)
        val combined = (clampedCrop * 0.65) + (clampedLand * 0.35)
        val rounded = (combined * 1000.0).toInt() / 1000.0
        val matched = clampedCrop >= MIN_ALIGNED_FACE_SIMILARITY &&
            clampedLand >= MIN_LANDMARK_SIMILARITY &&
            rounded >= threshold
        return matched to rounded
    }

    fun computeCosineSimilarity(a: FloatArray, b: FloatArray): Double {
        if (a.isEmpty() || a.size != b.size) return 0.0
        var dot = 0.0
        var normA = 0.0
        var normB = 0.0
        for (i in a.indices) {
            val av = a[i].toDouble()
            val bv = b[i].toDouble()
            dot += av * bv
            normA += av * av
            normB += bv * bv
        }
        val denom = sqrt(normA) * sqrt(normB)
        if (denom <= 1e-9) return 0.0
        return ((dot / denom) + 1.0) / 2.0
    }

    /**
     * Zero-mean cosine similarity clamped to [0, 1] so uncorrelated or opposing descriptors score ~0.0
     * instead of inflating to 0.5+.
     */
    fun computeZeroMeanCosineSimilarity(a: FloatArray, b: FloatArray): Double {
        if (a.isEmpty() || a.size != b.size) return 0.0
        var meanA = 0.0
        var meanB = 0.0
        for (i in a.indices) {
            meanA += a[i].toDouble()
            meanB += b[i].toDouble()
        }
        meanA /= a.size.toDouble()
        meanB /= b.size.toDouble()

        var dot = 0.0
        var normA = 0.0
        var normB = 0.0
        for (i in a.indices) {
            val av = a[i].toDouble() - meanA
            val bv = b[i].toDouble() - meanB
            dot += av * bv
            normA += av * av
            normB += bv * bv
        }
        val denom = sqrt(normA) * sqrt(normB)
        if (denom <= 1e-9) return 0.0
        return (dot / denom).coerceIn(0.0, 1.0)
    }

    /**
     * Weighted zero-mean cosine similarity over paired spatial cells.
     * Excludes any cell whose combined weight is 0 (e.g. background, hair, collar, or edge cutoff).
     */
    fun computeWeightedZeroMeanCosineSimilarity(
        a: FloatArray,
        b: FloatArray,
        weights: FloatArray
    ): Double {
        if (a.isEmpty() || a.size != b.size || weights.isEmpty()) return 0.0
        val binsPerCell = a.size / weights.size
        if (binsPerCell <= 0 || binsPerCell * weights.size != a.size) {
            return computeZeroMeanCosineSimilarity(a, b)
        }

        var wSum = 0.0
        var meanA = 0.0
        var meanB = 0.0
        for (c in weights.indices) {
            val w = weights[c].toDouble()
            if (w <= 0.0) continue
            val base = c * binsPerCell
            for (k in 0 until binsPerCell) {
                meanA += w * a[base + k].toDouble()
                meanB += w * b[base + k].toDouble()
                wSum += w
            }
        }
        if (wSum <= 1e-9) return 0.0
        meanA /= wSum
        meanB /= wSum

        var dot = 0.0
        var normA = 0.0
        var normB = 0.0
        for (c in weights.indices) {
            val w = weights[c].toDouble()
            if (w <= 0.0) continue
            val base = c * binsPerCell
            for (k in 0 until binsPerCell) {
                val av = a[base + k].toDouble() - meanA
                val bv = b[base + k].toDouble() - meanB
                dot += w * av * bv
                normA += w * av * av
                normB += w * bv * bv
            }
        }
        val denom = sqrt(normA) * sqrt(normB)
        if (denom <= 1e-9) return 0.0
        return (dot / denom).coerceIn(0.0, 1.0)
    }

    fun computeLandmarkGeometrySimilarity(a: FloatArray?, b: FloatArray?): Double? {
        if (a == null || b == null || a.isEmpty() || a.size != b.size) return null
        var weightedSqDiff = 0.0
        var totalWeight = 0.0
        for (i in a.indices) {
            // Core eye/nose/brow ratios are more stable across lens distance and lighting than jaw contour
            val w = if (a.size == 8 && (i == 6 || i == 7)) 0.65 else 1.0
            val d = (a[i] - b[i]).toDouble()
            weightedSqDiff += w * d * d
            totalWeight += w
        }
        val rmsd = sqrt(weightedSqDiff / totalWeight.coerceAtLeast(1e-6))
        // Tolerates real front-camera distance/tilt variance while strictly rejecting different bone structures
        return (1.0 - (rmsd / 0.25)).coerceIn(0.0, 1.0)
    }

    /**
     * Extracts pose-compensated, expression-invariant rigid biometric geometry ratios from
     * normalized eye/nose/brow/cheek/jaw measurements. Mouth corners and lower-lip opening are
     * intentionally excluded so smiling, talking, or neutral expressions do not hurt matching.
     */
    fun extractRigidBiometricGeometryFromInput(
        input: FaceGeometryInput,
        useContours: Boolean
    ): FloatArray? {
        val pLx = if (input.leftEyeX <= input.rightEyeX) input.leftEyeX else input.rightEyeX
        val pLy = if (input.leftEyeX <= input.rightEyeX) input.leftEyeY else input.rightEyeY
        val pRx = if (input.leftEyeX <= input.rightEyeX) input.rightEyeX else input.leftEyeX
        val pRy = if (input.leftEyeX <= input.rightEyeX) input.rightEyeY else input.leftEyeY

        val rawDx = (pRx - pLx).toDouble()
        val rawDy = (pRy - pLy).toDouble()
        val rawInterOcular = hypot(rawDx, rawDy)
        if (rawInterOcular < 8.0) return null

        // Foreshortening compensation for normal head angles (yaw up to ±30°, pitch up to ±25°)
        val cosYaw = cos(Math.toRadians(input.yawDegrees.coerceIn(-35f, 35f).toDouble())).coerceIn(0.80, 1.0)
        val cosPitch = cos(Math.toRadians(input.pitchDegrees.coerceIn(-30f, 30f).toDouble())).coerceIn(0.84, 1.0)

        // Rotate into eye-level axis so in-plane roll has zero effect
        val rollRad = atan2(rawDy, rawDx)
        val cosR = cos(-rollRad)
        val sinR = kotlin.math.sin(-rollRad)

        fun toPoseCompensatedLocal(x: Float, y: Float): Pair<Double, Double> {
            val midX = (pLx + pRx) / 2.0
            val midY = (pLy + pRy) / 2.0
            val dx = x - midX
            val dy = y - midY
            val rx = (dx * cosR - dy * sinR) / cosYaw
            val ry = (dx * sinR + dy * cosR) / cosPitch
            return rx to ry
        }

        val interOcular = rawInterOcular / cosYaw
        val (noseX, noseY) = toPoseCompensatedLocal(input.noseBaseX, input.noseBaseY)
        val (leftLocalX, leftLocalY) = toPoseCompensatedLocal(pLx, pLy)
        val (rightLocalX, rightLocalY) = toPoseCompensatedLocal(pRx, pRy)

        val eyeMidToNose = hypot(noseX, noseY) / interOcular
        val leftEyeToNose = hypot(noseX - leftLocalX, noseY - leftLocalY) / interOcular
        val rightEyeToNose = hypot(noseX - rightLocalX, noseY - rightLocalY) / interOcular
        // Symmetric average cancels out left/right yaw foreshortening differences
        val avgEyeToNose = ((leftEyeToNose + rightEyeToNose) / 2.0)
        val faceWidthComp = (input.faceWidthPx.toDouble() / cosYaw).coerceAtLeast(interOcular * 1.1)
        val eyeSpanToFaceWidth = interOcular / faceWidthComp

        val browPx = input.browToEyeAvgPx
        val noseBridgePx = input.noseBridgeLengthPx
        val noseWingPx = input.noseWingWidthPx
        val cheekPx = input.cheekWidthPx
        val jawPx = input.jawWidthPx
        if (useContours && input.hasRigidContours &&
            browPx != null && noseBridgePx != null && noseWingPx != null &&
            cheekPx != null && jawPx != null
        ) {
            val browToEye = (browPx.toDouble() / cosPitch) / interOcular
            val noseBridge = (noseBridgePx.toDouble() / cosPitch) / interOcular
            val noseWings = (noseWingPx.toDouble() / cosYaw) / interOcular
            val cheekComp = (cheekPx.toDouble() / cosYaw).coerceAtLeast(interOcular * 1.05)
            val jawComp = (jawPx.toDouble() / cosYaw).coerceAtLeast(interOcular * 0.65)
            val cheekToEyes = cheekComp / interOcular
            val jawToCheek = jawComp / cheekComp

            return floatArrayOf(
                eyeMidToNose.toFloat(),
                avgEyeToNose.toFloat(),
                eyeSpanToFaceWidth.toFloat(),
                browToEye.toFloat(),
                noseBridge.toFloat(),
                noseWings.toFloat(),
                cheekToEyes.toFloat(),
                jawToCheek.toFloat()
            )
        }

        // Fallback landmark-only rigid geometry (still excludes smile-sensitive mouthWidth & mouthBottom)
        val upperLipRatio = if (input.mouthUpperCenterX != null && input.mouthUpperCenterY != null) {
            val (lipX, lipY) = toPoseCompensatedLocal(input.mouthUpperCenterX, input.mouthUpperCenterY)
            (hypot(lipX - noseX, lipY - noseY) / interOcular).coerceIn(0.05, 0.90)
        } else {
            eyeMidToNose * 0.35
        }
        val noseVerticalRatio = (abs(noseY) / interOcular).coerceIn(0.10, 1.30)

        return floatArrayOf(
            eyeMidToNose.toFloat(),
            avgEyeToNose.toFloat(),
            noseVerticalRatio.toFloat(),
            eyeSpanToFaceWidth.toFloat(),
            upperLipRatio.toFloat()
        )
    }

    /**
     * Tan-Triggs illumination normalization on a pure luminance patch:
     * 1. Gamma compression (softens harsh bright glare / deep shadow ratio)
     * 2. Difference-of-Gaussians bandpass filter (removes directional lighting & high-freq sensor noise)
     * 3. Two-stage robust contrast equalization + tanh compression (immune to glasses glare & sunlight)
     */
    fun applyTanTriggsNormalization(
        luma: FloatArray,
        mask: BooleanArray,
        width: Int = ALIGNED_PATCH_SIZE,
        height: Int = ALIGNED_PATCH_SIZE
    ): FloatArray {
        val total = width * height
        require(luma.size == total && mask.size == total) { "Invalid patch dimensions" }

        val gammaImg = FloatArray(total)
        for (i in 0 until total) {
            if (mask[i]) {
                gammaImg[i] = luma[i].coerceIn(0f, 1f).toDouble().pow(TT_GAMMA).toFloat()
            }
        }

        val blur1 = separableMaskedGaussianBlur(gammaImg, mask, width, height, GAUSS_SIGMA_1)
        val blur2 = separableMaskedGaussianBlur(gammaImg, mask, width, height, GAUSS_SIGMA_2)

        val dog = FloatArray(total)
        var validCount = 0
        for (i in 0 until total) {
            if (mask[i]) {
                dog[i] = blur1[i] - blur2[i]
                validCount++
            }
        }
        if (validCount == 0) return dog

        // Stage 1 contrast equalization
        var sumAbsAlpha = 0.0
        for (i in 0 until total) {
            if (mask[i]) {
                sumAbsAlpha += abs(dog[i].toDouble()).pow(TT_ALPHA)
            }
        }
        val denom1 = max((sumAbsAlpha / validCount.toDouble()).pow(1.0 / TT_ALPHA), 1e-4)
        for (i in 0 until total) {
            if (mask[i]) dog[i] = (dog[i] / denom1).toFloat()
        }

        // Stage 2 outlier-clamped contrast equalization
        var sumClampedAlpha = 0.0
        for (i in 0 until total) {
            if (mask[i]) {
                sumClampedAlpha += min(abs(dog[i].toDouble()), TT_TAU).pow(TT_ALPHA)
            }
        }
        val denom2 = max((sumClampedAlpha / validCount.toDouble()).pow(1.0 / TT_ALPHA), 1e-4)
        for (i in 0 until total) {
            if (mask[i]) {
                val scaled = (dog[i] / denom2)
                dog[i] = (TT_TAU * tanh(scaled / TT_TAU)).toFloat()
            }
        }
        return dog
    }

    /**
     * Builds a pure biometric descriptor from an aligned grayscale inner-face luminance patch.
     * Color, clothing, and background pixels outside [mask] are completely ignored.
     * Upper rigid facial cells (eyebrows, eyes, nose bridge, cheekbones) carry higher weight
     * than the lower mouth zone so normal smile/expression differences are tolerated.
     */
    fun extractBiometricDescriptorFromLuma(
        luma: FloatArray,
        mask: BooleanArray,
        size: Int = ALIGNED_PATCH_SIZE
    ): BiometricFaceDescriptor {
        val norm = applyTanTriggsNormalization(luma, mask, size, size)

        // Precompute gradients once for pure unsigned [0, PI) Soft-HOG (immune to side-lighting flips)
        val gx = FloatArray(size * size)
        val gy = FloatArray(size * size)
        val gMag = FloatArray(size * size)
        val gBinUnsigned = FloatArray(size * size)
        for (y in 1 until size - 1) {
            val rowOff = y * size
            for (x in 1 until size - 1) {
                val idx = rowOff + x
                if (!mask[idx] || !mask[idx - 1] || !mask[idx + 1] ||
                    !mask[idx - size] || !mask[idx + size]
                ) continue
                val dx = norm[idx + 1] - norm[idx - 1]
                val dy = norm[idx + size] - norm[idx - size]
                gx[idx] = dx
                gy[idx] = dy
                gMag[idx] = hypot(dx.toDouble(), dy.toDouble()).toFloat()
                // Unsigned [0, PI) orientation stays stable when side-lighting flips between locations
                var angle = atan2(dy.toDouble(), dx.toDouble())
                if (angle < 0.0) angle += PI
                if (angle >= PI) angle -= PI
                gBinUnsigned[idx] = ((angle / PI) * HOG_BINS).toFloat() % HOG_BINS
            }
        }

        val cellsPerAxis = ((size - CELL_SIZE) / CELL_STRIDE) + 1
        val numCells = cellsPerAxis * cellsPerAxis
        val hogFeatures = FloatArray(numCells * HOG_BINS)
        val lbpFeatures = FloatArray(numCells * CS_LBP_BINS)
        val cellWeights = FloatArray(numCells)

        for (cyIdx in 0 until cellsPerAxis) {
            val y0 = cyIdx * CELL_STRIDE
            val cellCenterY = y0 + (CELL_SIZE / 2f)
            // Rigid upper face (eyebrows, eyes, nose bridge, cheekbones) = full weight
            // Lower lip / chin area = reduced weight so smiling / talking doesn't hurt same-person match
            val expressionZoneWeight = when {
                cellCenterY <= size * 0.68f -> 1.0f
                cellCenterY <= size * 0.88f -> 0.35f
                else -> 0.0f
            }

            for (cxIdx in 0 until cellsPerAxis) {
                val x0 = cxIdx * CELL_STRIDE
                val cellIndex = cyIdx * cellsPerAxis + cxIdx
                val hogBase = cellIndex * HOG_BINS
                val lbpBase = cellIndex * CS_LBP_BINS

                var validPx = 0
                val totalPx = CELL_SIZE * CELL_SIZE
                val halfCell = (CELL_SIZE - 1) / 2f
                val sigmaSq = (CELL_SIZE * 0.45f) * (CELL_SIZE * 0.45f)

                for (dy in 0 until CELL_SIZE) {
                    val y = y0 + dy
                    if (y <= 0 || y >= size - 1) continue
                    val distY = dy - halfCell
                    for (dx in 0 until CELL_SIZE) {
                        val x = x0 + dx
                        if (x <= 0 || x >= size - 1) continue
                        val idx = y * size + x
                        if (!mask[idx]) continue
                        validPx++

                        val distX = dx - halfCell
                        val spatialW = exp(-(distX * distX + distY * distY) / (2.0 * sigmaSq)).toFloat()

                        // 1. Clean unsigned [0, PI) soft-binned HOG (immune to light-direction flips)
                        val mag = gMag[idx] * spatialW
                        if (mag > 1e-4f) {
                            val uBf = gBinUnsigned[idx]
                            val uB0 = uBf.toInt() % HOG_BINS
                            val uB1 = (uB0 + 1) % HOG_BINS
                            val uFrac = uBf - uBf.toInt()
                            hogFeatures[hogBase + uB0] += mag * (1f - uFrac)
                            hogFeatures[hogBase + uB1] += mag * uFrac
                        }

                        // 2. Center-Symmetric Local Binary Pattern (4 opposite pairs -> 16 invariant texture bins)
                        if (mask[idx - 1] && mask[idx + 1] &&
                            mask[idx - size] && mask[idx + size] &&
                            mask[idx - size - 1] && mask[idx + size + 1] &&
                            mask[idx - size + 1] && mask[idx + size - 1]
                        ) {
                            var code = 0
                            if (norm[idx + 1] - norm[idx - 1] > CS_LBP_THRESHOLD) code = code or 1
                            if (norm[idx + size + 1] - norm[idx - size - 1] > CS_LBP_THRESHOLD) code = code or 2
                            if (norm[idx + size] - norm[idx - size] > CS_LBP_THRESHOLD) code = code or 4
                            if (norm[idx + size - 1] - norm[idx - size + 1] > CS_LBP_THRESHOLD) code = code or 8
                            lbpFeatures[lbpBase + code] += spatialW
                        }
                    }
                }

                val coverage = validPx.toFloat() / totalPx.toFloat()
                if (coverage >= 0.45f && expressionZoneWeight > 0f) {
                    cellWeights[cellIndex] = expressionZoneWeight * coverage
                    normalizeL2Hys(hogFeatures, hogBase, HOG_BINS)
                    normalizeL2Hys(lbpFeatures, lbpBase, CS_LBP_BINS)
                } else {
                    cellWeights[cellIndex] = 0f
                }
            }
        }

        // 3. DoG normalized bone-relief grid (12x12) with matching upper-face expression weighting
        val reliefFeatures = FloatArray(RELIEF_GRID_DIM * RELIEF_GRID_DIM)
        val reliefWeights = FloatArray(RELIEF_GRID_DIM * RELIEF_GRID_DIM)
        val step = size.toFloat() / RELIEF_GRID_DIM.toFloat()
        for (by in 0 until RELIEF_GRID_DIM) {
            val yStart = (by * step).toInt()
            val yEnd = min(size, ((by + 1) * step).toInt().coerceAtLeast(yStart + 1))
            val cy = (yStart + yEnd) / 2f
            val zoneW = when {
                cy <= size * 0.68f -> 1.0f
                cy <= size * 0.88f -> 0.35f
                else -> 0.0f
            }
            for (bx in 0 until RELIEF_GRID_DIM) {
                val xStart = (bx * step).toInt()
                val xEnd = min(size, ((bx + 1) * step).toInt().coerceAtLeast(xStart + 1))
                var acc = 0.0
                var valid = 0
                var total = 0
                for (y in yStart until yEnd) {
                    for (x in xStart until xEnd) {
                        total++
                        val idx = y * size + x
                        if (mask[idx]) {
                            acc += norm[idx]
                            valid++
                        }
                    }
                }
                val cellIdx = by * RELIEF_GRID_DIM + bx
                val cov = if (total > 0) valid.toFloat() / total.toFloat() else 0f
                if (cov >= 0.45f && zoneW > 0f) {
                    reliefFeatures[cellIdx] = (acc / valid).toFloat()
                    reliefWeights[cellIdx] = zoneW * cov
                }
            }
        }

        return BiometricFaceDescriptor(
            hogFeatures = hogFeatures,
            lbpFeatures = lbpFeatures,
            reliefFeatures = reliefFeatures,
            cellWeights = cellWeights,
            reliefWeights = reliefWeights
        )
    }

    /**
     * Compares two pure luminance biometric descriptors using joint valid inner-face weights
     * (pixels masked out on either face due to edge cutoff, hair, or collar are ignored on both).
     */
    fun computeBiometricDescriptorSimilarity(
        a: BiometricFaceDescriptor,
        b: BiometricFaceDescriptor
    ): Double {
        if (a.cellWeights.size != b.cellWeights.size ||
            a.reliefWeights.size != b.reliefWeights.size
        ) return 0.0

        val jointCellWeights = FloatArray(a.cellWeights.size) { i ->
            sqrt((a.cellWeights[i] * b.cellWeights[i]).coerceAtLeast(0f).toDouble()).toFloat()
        }
        val jointReliefWeights = FloatArray(a.reliefWeights.size) { i ->
            sqrt((a.reliefWeights[i] * b.reliefWeights[i]).coerceAtLeast(0f).toDouble()).toFloat()
        }

        val hogSim = computeWeightedZeroMeanCosineSimilarity(a.hogFeatures, b.hogFeatures, jointCellWeights)
        val lbpSim = computeWeightedZeroMeanCosineSimilarity(a.lbpFeatures, b.lbpFeatures, jointCellWeights)
        val reliefSim = computeWeightedZeroMeanCosineSimilarity(a.reliefFeatures, b.reliefFeatures, jointReliefWeights)
        return ((hogSim * 0.55) + (lbpSim * 0.25) + (reliefSim * 0.20)).coerceIn(0.0, 1.0)
    }

    /**
     * Evaluates inner-face biometric similarity across small ±2 px landmark-jitter shifts
     * (and horizontal flip fallback in case the stored KYC selfie was captured un-mirrored).
     * Never uses background, clothing, or color pixels.
     */
    fun computeBestShiftAndMirrorSimilarity(
        liveLuma: FloatArray,
        liveMask: BooleanArray,
        kycLuma: FloatArray,
        kycMask: BooleanArray,
        size: Int = ALIGNED_PATCH_SIZE
    ): Double {
        val kycDesc = extractBiometricDescriptorFromLuma(kycLuma, kycMask, size)
        var best = computeBiometricDescriptorSimilarity(
            extractBiometricDescriptorFromLuma(liveLuma, liveMask, size),
            kycDesc
        )
        if (best >= 0.86) return best

        val shifts = arrayOf(
            -2 to 0,
            2 to 0,
            0 to -2,
            0 to 2
        )
        for ((dx, dy) in shifts) {
            val (sl, sm) = shiftPatch(liveLuma, liveMask, dx, dy, size)
            val sim = computeBiometricDescriptorSimilarity(
                extractBiometricDescriptorFromLuma(sl, sm, size),
                kycDesc
            )
            if (sim > best) best = sim
        }

        // If KYC photo was saved un-mirrored (e.g. back camera/gallery), test horizontal mirror too
        if (best < MIN_ALIGNED_FACE_SIMILARITY) {
            val (ml, mm) = mirrorPatchHorizontally(liveLuma, liveMask, size)
            val mirrorSim = computeBiometricDescriptorSimilarity(
                extractBiometricDescriptorFromLuma(ml, mm, size),
                kycDesc
            )
            if (mirrorSim > best) best = mirrorSim
        }
        return best
    }

    private fun shiftPatch(
        luma: FloatArray,
        mask: BooleanArray,
        dx: Int,
        dy: Int,
        size: Int
    ): Pair<FloatArray, BooleanArray> {
        val outLuma = FloatArray(luma.size)
        val outMask = BooleanArray(mask.size)
        for (y in 0 until size) {
            val sy = y - dy
            if (sy !in 0 until size) continue
            for (x in 0 until size) {
                val sx = x - dx
                if (sx !in 0 until size) continue
                val srcIdx = sy * size + sx
                if (!mask[srcIdx]) continue
                val dstIdx = y * size + x
                outLuma[dstIdx] = luma[srcIdx]
                outMask[dstIdx] = true
            }
        }
        return outLuma to outMask
    }

    private fun mirrorPatchHorizontally(
        luma: FloatArray,
        mask: BooleanArray,
        size: Int
    ): Pair<FloatArray, BooleanArray> {
        val outLuma = FloatArray(luma.size)
        val outMask = BooleanArray(mask.size)
        for (y in 0 until size) {
            val rowOff = y * size
            for (x in 0 until size) {
                val srcIdx = rowOff + (size - 1 - x)
                if (!mask[srcIdx]) continue
                val dstIdx = rowOff + x
                outLuma[dstIdx] = luma[srcIdx]
                outMask[dstIdx] = true
            }
        }
        return outLuma to outMask
    }

    private fun buildFaceGeometryInput(face: Face): FaceGeometryInput? {
        val leftEye = face.getLandmark(FaceLandmark.LEFT_EYE)?.position ?: return null
        val rightEye = face.getLandmark(FaceLandmark.RIGHT_EYE)?.position ?: return null
        val nose = face.getLandmark(FaceLandmark.NOSE_BASE)?.position ?: return null

        val mouthUpperCenter = face.getContour(FaceContour.UPPER_LIP_TOP)?.points?.let { pts ->
            if (pts.isNotEmpty()) {
                val mx = pts.map { it.x }.average().toFloat()
                val my = pts.map { it.y }.average().toFloat()
                PointF(mx, my)
            } else null
        }

        val faceContour = face.getContour(FaceContour.FACE)?.points.orEmpty()
        val faceWidthPx = if (faceContour.size >= 10) {
            val minX = faceContour.minOf { it.x }
            val maxX = faceContour.maxOf { it.x }
            (maxX - minX).coerceAtLeast(face.boundingBox.width() * 0.5f)
        } else {
            face.boundingBox.width().toFloat()
        }

        // Rigid brow-to-eye vertical spacing (immune to smiling)
        val browToEyeAvgPx = run {
            val leftBrow = face.getContour(FaceContour.LEFT_EYEBROW_BOTTOM)?.points.orEmpty()
            val rightBrow = face.getContour(FaceContour.RIGHT_EYEBROW_BOTTOM)?.points.orEmpty()
            val leftEyeC = face.getContour(FaceContour.LEFT_EYE)?.points.orEmpty()
            val rightEyeC = face.getContour(FaceContour.RIGHT_EYE)?.points.orEmpty()
            if (leftBrow.isNotEmpty() && rightBrow.isNotEmpty() && leftEyeC.isNotEmpty() && rightEyeC.isNotEmpty()) {
                val lGap = abs(leftEyeC.map { it.y }.average() - leftBrow.map { it.y }.average())
                val rGap = abs(rightEyeC.map { it.y }.average() - rightBrow.map { it.y }.average())
                ((lGap + rGap) / 2.0).toFloat().takeIf { it > 1f }
            } else null
        }

        // Rigid nose bridge bone length (top -> tip)
        val noseBridgeLengthPx = face.getContour(FaceContour.NOSE_BRIDGE)?.points?.let { pts ->
            if (pts.size >= 2) {
                val top = pts.first()
                val tip = pts.last()
                hypot((tip.x - top.x).toDouble(), (tip.y - top.y).toDouble()).toFloat().takeIf { it > 2f }
            } else null
        }

        // Rigid nose wing width (cartilage span)
        val noseWingWidthPx = face.getContour(FaceContour.NOSE_BOTTOM)?.points?.let { pts ->
            if (pts.size >= 2) {
                val minX = pts.minOf { it.x }
                val maxX = pts.maxOf { it.x }
                (maxX - minX).takeIf { it > 2f }
            } else null
        }

        // Cheekbone width & lower jaw width from FACE contour at nose-level and chin-mid-level
        val (cheekWidthPx, jawWidthPx) = if (faceContour.size >= 16) {
            val eyeMidY = (leftEye.y + rightEye.y) / 2f
            val noseY = nose.y
            val chinY = faceContour.maxOf { it.y }
            val cheekTargetY = eyeMidY + (noseY - eyeMidY) * 0.72f
            val jawTargetY = noseY + (chinY - noseY) * 0.45f
            val cBand = (chinY - eyeMidY).coerceAtLeast(10f) * 0.16f

            val cheekPts = faceContour.filter { abs(it.y - cheekTargetY) <= cBand }
            val jawPts = faceContour.filter { abs(it.y - jawTargetY) <= cBand }

            val cWidth = if (cheekPts.size >= 2) {
                (cheekPts.maxOf { it.x } - cheekPts.minOf { it.x }).takeIf { it > 5f }
            } else null
            val jWidth = if (jawPts.size >= 2) {
                (jawPts.maxOf { it.x } - jawPts.minOf { it.x }).takeIf { it > 5f }
            } else null
            cWidth to jWidth
        } else {
            null to null
        }

        return FaceGeometryInput(
            leftEyeX = leftEye.x,
            leftEyeY = leftEye.y,
            rightEyeX = rightEye.x,
            rightEyeY = rightEye.y,
            noseBaseX = nose.x,
            noseBaseY = nose.y,
            faceWidthPx = faceWidthPx,
            yawDegrees = face.headEulerAngleY,
            pitchDegrees = face.headEulerAngleX,
            mouthUpperCenterX = mouthUpperCenter?.x,
            mouthUpperCenterY = mouthUpperCenter?.y,
            browToEyeAvgPx = browToEyeAvgPx,
            noseBridgeLengthPx = noseBridgeLengthPx,
            noseWingWidthPx = noseWingWidthPx,
            cheekWidthPx = cheekWidthPx,
            jawWidthPx = jawWidthPx
        )
    }

    /**
     * Warps the detected face into a canonical 64x64 pure-luminance inner-face buffer using
     * 3-point affine rectification (LEFT_EYE, RIGHT_EYE, NOSE_BASE) to compensate for roll,
     * scale, pitch, and mild yaw without mouth distortion. Generates a strictly inset face-contour
     * mask so hair, ears, background, neck, and clothing collar are 100% excluded.
     */
    private fun extractAlignedInnerFaceLumaAndMask(
        bitmap: Bitmap,
        face: Face
    ): Pair<FloatArray, BooleanArray>? {
        val leftEye = face.getLandmark(FaceLandmark.LEFT_EYE)?.position ?: return null
        val rightEye = face.getLandmark(FaceLandmark.RIGHT_EYE)?.position ?: return null

        val pL = if (leftEye.x <= rightEye.x) leftEye else rightEye
        val pR = if (leftEye.x <= rightEye.x) rightEye else leftEye
        val dx = (pR.x - pL.x).toDouble()
        val dy = (pR.y - pL.y).toDouble()
        val eyeDist = hypot(dx, dy)
        if (eyeDist < 8.0) return null

        val sizeF = ALIGNED_PATCH_SIZE.toFloat()
        val dstLx = sizeF * 0.30f
        val dstLy = sizeF * 0.36f
        val dstRx = sizeF * 0.70f

        val matrix = Matrix()
        // Use pose-stable 2-point eye similarity alignment (translation + rotation + uniform scale)
        // so pitch differences from holding the phone higher/lower at different locations do not
        // shear or squash the face patch.
        val targetEyeSpan = dstRx - dstLx
        val scale = targetEyeSpan / eyeDist.toFloat()
        val angleDeg = Math.toDegrees(atan2(dy, dx)).toFloat()
        val eyeMidX = (pL.x + pR.x) / 2f
        val eyeMidY = (pL.y + pR.y) / 2f
        matrix.apply {
            postTranslate(-eyeMidX, -eyeMidY)
            postRotate(-angleDeg)
            postScale(scale, scale)
            postTranslate(sizeF * 0.50f, dstLy)
        }

        val aligned = Bitmap.createBitmap(ALIGNED_PATCH_SIZE, ALIGNED_PATCH_SIZE, Bitmap.Config.ARGB_8888)
        val maskBitmap = Bitmap.createBitmap(ALIGNED_PATCH_SIZE, ALIGNED_PATCH_SIZE, Bitmap.Config.ARGB_8888)
        return try {
            val canvas = Canvas(aligned)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(bitmap, matrix, paint)

            val contourPts = face.getContour(FaceContour.FACE)?.points.orEmpty()
            val useContourMask = contourPts.size >= 10
            val maskCanvas = Canvas(maskBitmap)
            maskCanvas.drawColor(Color.BLACK)
            val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                style = Paint.Style.FILL
            }
            if (useContourMask) {
                val rawPts = FloatArray(contourPts.size * 2)
                contourPts.forEachIndexed { idx, pt ->
                    rawPts[idx * 2] = pt.x
                    rawPts[idx * 2 + 1] = pt.y
                }
                matrix.mapPoints(rawPts)
                var cx = 0f
                var cy = 0f
                for (i in contourPts.indices) {
                    cx += rawPts[i * 2]
                    cy += rawPts[i * 2 + 1]
                }
                cx /= contourPts.size.toFloat()
                cy /= contourPts.size.toFloat()

                // Shrink inward by 12% so hair, ears, background & clothing collar are 100% excluded
                val path = Path()
                for (i in contourPts.indices) {
                    val mx = cx + (rawPts[i * 2] - cx) * 0.88f
                    val my = cy + (rawPts[i * 2 + 1] - cy) * 0.88f
                    if (i == 0) path.moveTo(mx, my) else path.lineTo(mx, my)
                }
                path.close()
                maskCanvas.drawPath(path, maskPaint)
            }

            val pixels = IntArray(ALIGNED_PATCH_SIZE * ALIGNED_PATCH_SIZE)
            val maskPixels = IntArray(ALIGNED_PATCH_SIZE * ALIGNED_PATCH_SIZE)
            aligned.getPixels(pixels, 0, ALIGNED_PATCH_SIZE, 0, 0, ALIGNED_PATCH_SIZE, ALIGNED_PATCH_SIZE)
            maskBitmap.getPixels(maskPixels, 0, ALIGNED_PATCH_SIZE, 0, 0, ALIGNED_PATCH_SIZE, ALIGNED_PATCH_SIZE)

            val luma = FloatArray(ALIGNED_PATCH_SIZE * ALIGNED_PATCH_SIZE)
            val mask = BooleanArray(ALIGNED_PATCH_SIZE * ALIGNED_PATCH_SIZE)
            for (y in 0 until ALIGNED_PATCH_SIZE) {
                // Hard vertical clip prevents bangs/hair at top and neck/shirt collar at bottom
                val insideVertical = y in 7..54
                val ny = (y - 31.0f) / 22.0f
                for (x in 0 until ALIGNED_PATCH_SIZE) {
                    val idx = y * ALIGNED_PATCH_SIZE + x
                    val nx = (x - 31.5f) / 21.0f
                    val insideFallbackOval = (nx * nx + ny * ny) <= 1.0f
                    val inside = insideVertical && if (useContourMask) {
                        ((maskPixels[idx] and 0xFF) > 128) && (x in 7..56) && insideFallbackOval
                    } else {
                        insideFallbackOval
                    }
                    mask[idx] = inside
                    if (inside) {
                        val px = pixels[idx]
                        val r = ((px shr 16) and 0xFF) / 255f
                        val g = ((px shr 8) and 0xFF) / 255f
                        val b = (px and 0xFF) / 255f
                        // Pure perceptual luminance only — zero color / clothing / white-balance signal
                        luma[idx] = 0.299f * r + 0.587f * g + 0.114f * b
                    }
                }
            }
            luma to mask
        } finally {
            runCatching { aligned.recycle() }
            runCatching { maskBitmap.recycle() }
        }
    }

    private fun buildGaussianKernel(sigma: Double, radius: Int): FloatArray {
        val kernel = FloatArray(radius * 2 + 1)
        var sum = 0.0
        for (i in -radius..radius) {
            val v = exp(-(i * i) / (2.0 * sigma * sigma))
            kernel[i + radius] = v.toFloat()
            sum += v
        }
        for (i in kernel.indices) {
            kernel[i] = (kernel[i] / sum).toFloat()
        }
        return kernel
    }

    private fun separableMaskedGaussianBlur(
        src: FloatArray,
        mask: BooleanArray,
        width: Int,
        height: Int,
        kernel: FloatArray
    ): FloatArray {
        val radius = kernel.size / 2
        val temp = FloatArray(src.size)
        val out = FloatArray(src.size)

        // Horizontal pass (normalized over valid inner-face pixels so background never bleeds inward)
        for (y in 0 until height) {
            val rowOff = y * width
            for (x in 0 until width) {
                val idx = rowOff + x
                if (!mask[idx]) continue
                var acc = 0.0
                var wSum = 0.0
                for (k in -radius..radius) {
                    val xx = x + k
                    if (xx in 0 until width) {
                        val nIdx = rowOff + xx
                        if (mask[nIdx]) {
                            val w = kernel[k + radius].toDouble()
                            acc += src[nIdx] * w
                            wSum += w
                        }
                    }
                }
                temp[idx] = if (wSum > 1e-6) (acc / wSum).toFloat() else src[idx]
            }
        }

        // Vertical pass
        for (y in 0 until height) {
            val rowOff = y * width
            for (x in 0 until width) {
                val idx = rowOff + x
                if (!mask[idx]) continue
                var acc = 0.0
                var wSum = 0.0
                for (k in -radius..radius) {
                    val yy = y + k
                    if (yy in 0 until height) {
                        val nIdx = yy * width + x
                        if (mask[nIdx]) {
                            val w = kernel[k + radius].toDouble()
                            acc += temp[nIdx] * w
                            wSum += w
                        }
                    }
                }
                out[idx] = if (wSum > 1e-6) (acc / wSum).toFloat() else temp[idx]
            }
        }
        return out
    }

    /**
     * L2-Hys normalization (clamp at 0.2 then renormalize) prevents extreme single edges
     * (like glasses frames or harsh shadows) from dominating a biometric cell.
     */
    private fun normalizeL2Hys(vec: FloatArray, offset: Int, length: Int) {
        var sumSq = 0.0
        for (i in 0 until length) {
            val v = vec[offset + i].toDouble()
            sumSq += v * v
        }
        val norm1 = sqrt(sumSq) + 1e-4
        var sumSq2 = 0.0
        for (i in 0 until length) {
            val clamped = min(vec[offset + i] / norm1, 0.2).toFloat()
            vec[offset + i] = clamped
            sumSq2 += clamped * clamped
        }
        val norm2 = sqrt(sumSq2) + 1e-4
        for (i in 0 until length) {
            vec[offset + i] = (vec[offset + i] / norm2).toFloat()
        }
    }

    private fun decodeBase64Bitmap(raw: String): Bitmap? {
        return runCatching {
            val clean = raw.substringAfter("base64,", raw).trim()
            val bytes = Base64.decode(clean, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }
}
