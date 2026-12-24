package Sawari.com.verification

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.util.Base64
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.face.FaceLandmark
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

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
 * On-device ML Kit Face Detection & Strict Captain Face Verification engine.
 *
 * Verifies:
 * 1. Exactly one real, clear frontal face is present in the live front-camera capture.
 * 2. Live 3-blink liveness check passed during live preview.
 * 3. Strict eye-aligned inner-face structural match (local illumination-normalized luma,
 *    signed horizontal/vertical edge gradients, inner-face chrominance) AND ML Kit
 *    landmark facial geometry ratios against the Captain's registered Sign-Up / KYC selfie.
 */
object CaptainFaceVerifier {
    const val MATCH_CONFIDENCE_THRESHOLD = 0.76
    const val MIN_ALIGNED_FACE_SIMILARITY = 0.72
    const val MIN_LANDMARK_SIMILARITY = 0.72
    const val REQUIRED_LIVENESS_BLINKS = 3
    const val FAILURE_USER_MESSAGE = "Face verification failed. Only the registered Captain can go On-Duty."
    private const val ALIGNED_PATCH_SIZE = 64

    private class AlignedFaceDescriptor(
        val lumaGrid: FloatArray,
        val signedGradGrid: FloatArray,
        val chromaGrid: FloatArray
    )

    fun createAccurateDetector() = FaceDetection.getClient(
        FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
            .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
            .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
            .setMinFaceSize(0.18f)
            .build()
    )

    fun createFastLiveDetector() = FaceDetection.getClient(
        FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_NONE)
            .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
            .setMinFaceSize(0.18f)
            .build()
    )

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
        if (centerX !in 0.22f..0.78f || centerY !in 0.18f..0.82f) {
            return LiveFaceFrameStatus(
                faceCount = 1,
                isClearFrontalFace = false,
                isFaceCenteredInOval = false,
                hintMessage = "Center your face inside the oval"
            )
        }
        if (yaw > 22f || pitch > 20f) {
            return LiveFaceFrameStatus(
                faceCount = 1,
                isClearFrontalFace = false,
                isFaceCenteredInOval = false,
                hintMessage = "Look straight ahead into the camera"
            )
        }

        val leftOpen = face.leftEyeOpenProbability
        val rightOpen = face.rightEyeOpenProbability
        val avgEyeOpen = when {
            leftOpen != null && rightOpen != null -> (leftOpen + rightOpen) / 2f
            leftOpen != null -> leftOpen
            rightOpen != null -> rightOpen
            else -> 0.75f
        }
        val eyesClosed = (leftOpen != null && rightOpen != null && leftOpen < 0.42f && rightOpen < 0.42f) ||
            (avgEyeOpen < 0.36f)
        val eyesOpen = (leftOpen != null && rightOpen != null && leftOpen > 0.58f && rightOpen > 0.58f) ||
            (leftOpen == null && rightOpen == null && avgEyeOpen > 0.65f)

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
     * Face Detection so only a crisp, single frontal live face with completed blink liveness and
     * clear facial landmarks is accepted.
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
            if (faceRatio < 0.16f || abs(face.headEulerAngleY) > 24f || abs(face.headEulerAngleX) > 22f) {
                return@withContext FaceVerificationResult(
                    matched = false,
                    livenessPassed = false,
                    confidenceScore = 0.0,
                    reason = "Keep your face straight and clearly visible.",
                    liveSelfieBase64 = ""
                )
            }
            if (extractLandmarkRatios(face) == null) {
                return@withContext FaceVerificationResult(
                    matched = false,
                    livenessPassed = false,
                    confidenceScore = 0.0,
                    reason = "Keep eyes, nose & mouth clearly visible in good lighting.",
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
        var livePatch: Bitmap? = null
        var kycPatch: Bitmap? = null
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
            if (liveFaceRatio < 0.16f || abs(liveFace.headEulerAngleY) > 25f || abs(liveFace.headEulerAngleX) > 22f) {
                return@withContext FaceVerificationResult(
                    matched = false,
                    livenessPassed = false,
                    confidenceScore = 0.0,
                    reason = "Face was not clear or frontal enough for verification.",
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

            val liveGeometry = extractLandmarkRatios(liveFace)
            val kycGeometry = extractLandmarkRatios(kycFace)
            val landmarkSimilarity = computeLandmarkGeometrySimilarity(liveGeometry, kycGeometry)
            if (landmarkSimilarity == null) {
                return@withContext FaceVerificationResult(
                    matched = false,
                    livenessPassed = true,
                    confidenceScore = 0.0,
                    reason = "Facial landmarks were not clear enough. Ensure good lighting and look straight at the camera.",
                    liveSelfieBase64 = liveSelfieBase64
                )
            }

            livePatch = extractEyeAlignedFacePatch(liveBitmap, liveFace)
            kycPatch = extractEyeAlignedFacePatch(kycBitmap, kycFace)
            if (livePatch == null || kycPatch == null) {
                return@withContext FaceVerificationResult(
                    matched = false,
                    livenessPassed = true,
                    confidenceScore = 0.0,
                    reason = "Unable to align eyes for strict face comparison. Please retry in good lighting.",
                    liveSelfieBase64 = liveSelfieBase64
                )
            }

            val alignedSimilarity = computeAlignedPatchSimilarity(
                extractAlignedPatchFeatures(livePatch),
                extractAlignedPatchFeatures(kycPatch)
            )

            val (matched, combinedScore) = evaluateFaceMatchDecision(
                cropSimilarity = alignedSimilarity,
                landmarkSimilarity = landmarkSimilarity,
                livenessPassed = true
            )

            FaceVerificationResult(
                matched = matched,
                livenessPassed = true,
                confidenceScore = combinedScore,
                reason = if (matched) {
                    "Face verified (${(combinedScore * 100).toInt()}% match)"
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
            runCatching { livePatch?.recycle() }
            runCatching { kycPatch?.recycle() }
            runCatching { kycBitmap.recycle() }
            runCatching { detector.close() }
        }
    }

    /**
     * Pure deterministic decision function combining eye-aligned face descriptor similarity and
     * ML Kit facial landmark geometry similarity. Enforces individual floors on BOTH signals so
     * a different face cannot slip past via a single high component.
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
        // Map [-1, 1] cosine similarity into [0, 1]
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

    fun computeLandmarkGeometrySimilarity(a: FloatArray?, b: FloatArray?): Double? {
        if (a == null || b == null || a.isEmpty() || a.size != b.size) return null
        var sqDiff = 0.0
        for (i in a.indices) {
            val d = (a[i] - b[i]).toDouble()
            sqDiff += d * d
        }
        val rmsd = sqrt(sqDiff / a.size.toDouble())
        // Strict normalized landmark RMSD scale: same face typically < 0.045; different faces > 0.08
        return (1.0 - (rmsd / 0.20)).coerceIn(0.0, 1.0)
    }

    private fun extractLandmarkRatios(face: Face): FloatArray? {
        val leftEye = face.getLandmark(FaceLandmark.LEFT_EYE)?.position ?: return null
        val rightEye = face.getLandmark(FaceLandmark.RIGHT_EYE)?.position ?: return null
        val nose = face.getLandmark(FaceLandmark.NOSE_BASE)?.position ?: return null
        val mouthBottom = face.getLandmark(FaceLandmark.MOUTH_BOTTOM)?.position ?: return null
        val mouthLeft = face.getLandmark(FaceLandmark.MOUTH_LEFT)?.position ?: return null
        val mouthRight = face.getLandmark(FaceLandmark.MOUTH_RIGHT)?.position ?: return null

        val pL = if (leftEye.x <= rightEye.x) leftEye else rightEye
        val pR = if (leftEye.x <= rightEye.x) rightEye else leftEye
        val interOcular = hypot((pR.x - pL.x).toDouble(), (pR.y - pL.y).toDouble())
        if (interOcular < 8.0) return null

        val mL = if (mouthLeft.x <= mouthRight.x) mouthLeft else mouthRight
        val mR = if (mouthLeft.x <= mouthRight.x) mouthRight else mouthLeft

        val eyeMidX = (pL.x + pR.x) / 2.0
        val eyeMidY = (pL.y + pR.y) / 2.0
        val mouthMidX = (mL.x + mR.x) / 2.0
        val mouthMidY = (mL.y + mR.y) / 2.0

        val eyeToNose = hypot(nose.x - eyeMidX, nose.y - eyeMidY) / interOcular
        val noseToMouthBottom = hypot(mouthBottom.x - nose.x.toDouble(), mouthBottom.y - nose.y.toDouble()) / interOcular
        val noseToMouthCenter = hypot(mouthMidX - nose.x.toDouble(), mouthMidY - nose.y.toDouble()) / interOcular
        val eyeToMouthBottom = hypot(mouthBottom.x - eyeMidX, mouthBottom.y - eyeMidY) / interOcular
        val mouthWidth = hypot((mR.x - mL.x).toDouble(), (mR.y - mL.y).toDouble()) / interOcular
        val leftEyeToNose = hypot((nose.x - pL.x).toDouble(), (nose.y - pL.y).toDouble()) / interOcular
        val rightEyeToNose = hypot((nose.x - pR.x).toDouble(), (nose.y - pR.y).toDouble()) / interOcular
        val leftEyeToMouth = hypot((mL.x - pL.x).toDouble(), (mL.y - pL.y).toDouble()) / interOcular
        val rightEyeToMouth = hypot((mR.x - pR.x).toDouble(), (mR.y - pR.y).toDouble()) / interOcular

        return floatArrayOf(
            eyeToNose.toFloat(),
            noseToMouthBottom.toFloat(),
            noseToMouthCenter.toFloat(),
            eyeToMouthBottom.toFloat(),
            mouthWidth.toFloat(),
            leftEyeToNose.toFloat(),
            rightEyeToNose.toFloat(),
            leftEyeToMouth.toFloat(),
            rightEyeToMouth.toFloat()
        )
    }

    /**
     * Warps the detected face into a canonical 64x64 eye-aligned inner-face patch
     * (eyes pinned at (0.30*W, 0.34*H) and (0.70*W, 0.34*H)), removing head tilt,
     * framing scale differences, hair, and background clutter.
     */
    private fun extractEyeAlignedFacePatch(bitmap: Bitmap, face: Face): Bitmap? {
        val leftEye = face.getLandmark(FaceLandmark.LEFT_EYE)?.position ?: return null
        val rightEye = face.getLandmark(FaceLandmark.RIGHT_EYE)?.position ?: return null
        val pL = if (leftEye.x <= rightEye.x) leftEye else rightEye
        val pR = if (leftEye.x <= rightEye.x) rightEye else leftEye

        val dx = (pR.x - pL.x).toDouble()
        val dy = (pR.y - pL.y).toDouble()
        val eyeDist = hypot(dx, dy)
        if (eyeDist < 8.0) return null

        val targetEyeSpan = ALIGNED_PATCH_SIZE * 0.40f
        val scale = targetEyeSpan / eyeDist.toFloat()
        val angleDeg = Math.toDegrees(atan2(dy, dx)).toFloat()
        val eyeMidX = (pL.x + pR.x) / 2f
        val eyeMidY = (pL.y + pR.y) / 2f

        val matrix = Matrix().apply {
            postTranslate(-eyeMidX, -eyeMidY)
            postRotate(-angleDeg)
            postScale(scale, scale)
            postTranslate(ALIGNED_PATCH_SIZE * 0.50f, ALIGNED_PATCH_SIZE * 0.34f)
        }

        val aligned = Bitmap.createBitmap(ALIGNED_PATCH_SIZE, ALIGNED_PATCH_SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(aligned)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(bitmap, matrix, paint)
        return aligned
    }

    private fun extractAlignedPatchFeatures(patch: Bitmap): AlignedFaceDescriptor {
        val size = ALIGNED_PATCH_SIZE
        val pixels = IntArray(size * size)
        patch.getPixels(pixels, 0, size, 0, 0, size, size)

        val luma = FloatArray(size * size)
        val rg = FloatArray(size * size)
        val bg = FloatArray(size * size)
        val mask = BooleanArray(size * size)

        for (y in 0 until size) {
            val ny = (y - 34.0f) / 28.0f
            for (x in 0 until size) {
                val nx = (x - 31.5f) / 26.0f
                val idx = y * size + x
                val inside = (nx * nx + ny * ny) <= 1.0f
                mask[idx] = inside
                if (inside) {
                    val px = pixels[idx]
                    val r = ((px shr 16) and 0xFF) / 255f
                    val g = ((px shr 8) and 0xFF) / 255f
                    val b = (px and 0xFF) / 255f
                    luma[idx] = 0.299f * r + 0.587f * g + 0.114f * b
                    rg[idx] = r - g
                    bg[idx] = b - g
                }
            }
        }

        // Local 7x7 contrast normalization removes directional lighting bias while preserving facial features
        val normLuma = FloatArray(size * size)
        var sumSq = 0.0
        var count = 0
        for (y in 0 until size) {
            val y0 = max(0, y - 3)
            val y1 = min(size - 1, y + 3)
            for (x in 0 until size) {
                val idx = y * size + x
                if (!mask[idx]) continue
                val x0 = max(0, x - 3)
                val x1 = min(size - 1, x + 3)
                var localSum = 0.0
                var localCount = 0
                for (yy in y0..y1) {
                    val rowOff = yy * size
                    for (xx in x0..x1) {
                        val nIdx = rowOff + xx
                        if (mask[nIdx]) {
                            localSum += luma[nIdx]
                            localCount++
                        }
                    }
                }
                val diff = luma[idx] - (localSum / localCount.coerceAtLeast(1)).toFloat()
                normLuma[idx] = diff
                sumSq += diff * diff
                count++
            }
        }
        val lumaScale = max(sqrt(sumSq / count.coerceAtLeast(1)), 1e-4).toFloat()
        for (i in normLuma.indices) {
            if (mask[i]) normLuma[i] /= lumaScale
        }

        // 1. 16x16 masked local-contrast luma grid
        val lumaGridDim = 16
        val block = size / lumaGridDim
        val lumaGrid = FloatArray(lumaGridDim * lumaGridDim)
        for (by in 0 until lumaGridDim) {
            for (bx in 0 until lumaGridDim) {
                var acc = 0.0
                var c = 0
                for (dy in 0 until block) {
                    for (dx in 0 until block) {
                        val idx = (by * block + dy) * size + (bx * block + dx)
                        if (mask[idx]) {
                            acc += normLuma[idx]
                            c++
                        }
                    }
                }
                lumaGrid[by * lumaGridDim + bx] = if (c > 0) (acc / c).toFloat() else 0f
            }
        }

        // 2. 16x16x2 signed horizontal & vertical edge gradients (direction + sign, not unsigned magnitude)
        val signedGradGrid = FloatArray(lumaGridDim * lumaGridDim * 2)
        val gradOffset = lumaGridDim * lumaGridDim
        for (by in 0 until lumaGridDim) {
            for (bx in 0 until lumaGridDim) {
                var accGx = 0.0
                var accGy = 0.0
                var c = 0
                for (dy in 0 until block) {
                    val y = by * block + dy
                    val ym = max(0, y - 1)
                    val yp = min(size - 1, y + 1)
                    for (dx in 0 until block) {
                        val x = bx * block + dx
                        val xm = max(0, x - 1)
                        val xp = min(size - 1, x + 1)
                        val idx = y * size + x
                        if (mask[idx] && mask[y * size + xm] && mask[y * size + xp] &&
                            mask[ym * size + x] && mask[yp * size + x]
                        ) {
                            accGx += normLuma[y * size + xp] - normLuma[y * size + xm]
                            accGy += normLuma[yp * size + x] - normLuma[ym * size + x]
                            c++
                        }
                    }
                }
                val cellIdx = by * lumaGridDim + bx
                if (c > 0) {
                    signedGradGrid[cellIdx] = (accGx / c).toFloat()
                    signedGradGrid[gradOffset + cellIdx] = (accGy / c).toFloat()
                }
            }
        }

        // 3. 8x8x2 inner-face chrominance descriptor
        val chromaDim = 8
        val cBlock = size / chromaDim
        val chromaGrid = FloatArray(chromaDim * chromaDim * 2)
        val chromaOffset = chromaDim * chromaDim
        for (by in 0 until chromaDim) {
            for (bx in 0 until chromaDim) {
                var accRg = 0.0
                var accBg = 0.0
                var c = 0
                for (dy in 0 until cBlock) {
                    for (dx in 0 until cBlock) {
                        val idx = (by * cBlock + dy) * size + (bx * cBlock + dx)
                        if (mask[idx]) {
                            accRg += rg[idx]
                            accBg += bg[idx]
                            c++
                        }
                    }
                }
                val cellIdx = by * chromaDim + bx
                if (c > 0) {
                    chromaGrid[cellIdx] = (accRg / c).toFloat()
                    chromaGrid[chromaOffset + cellIdx] = (accBg / c).toFloat()
                }
            }
        }

        return AlignedFaceDescriptor(
            lumaGrid = lumaGrid,
            signedGradGrid = signedGradGrid,
            chromaGrid = chromaGrid
        )
    }

    private fun computeAlignedPatchSimilarity(
        a: AlignedFaceDescriptor,
        b: AlignedFaceDescriptor
    ): Double {
        val lumaSim = computeZeroMeanCosineSimilarity(a.lumaGrid, b.lumaGrid)
        val gradSim = computeZeroMeanCosineSimilarity(a.signedGradGrid, b.signedGradGrid)
        val chromaSim = computeZeroMeanCosineSimilarity(a.chromaGrid, b.chromaGrid)
        return ((lumaSim * 0.35) + (gradSim * 0.50) + (chromaSim * 0.15)).coerceIn(0.0, 1.0)
    }

    private fun decodeBase64Bitmap(raw: String): Bitmap? {
        return runCatching {
            val clean = raw.substringAfter("base64,", raw).trim()
            val bytes = Base64.decode(clean, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }
}
