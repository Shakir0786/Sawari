package Sawari.com.verification

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Rect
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
 * On-device ML Kit Face Detection & Captain Face Verification engine.
 *
 * Verifies:
 * 1. Exactly one real, clear frontal face is present in the live front-camera capture.
 * 2. Liveness check (blink observed during live preview OR clear open eyes + frontal pose).
 * 3. Facial geometry & normalized face-crop visual similarity against the Captain's
 *    registered KYC profile photo stored in Firebase (`captains/{uid}/selfieBase64`).
 */
object CaptainFaceVerifier {
    const val MATCH_CONFIDENCE_THRESHOLD = 0.58
    const val REQUIRED_LIVENESS_BLINKS = 3
    const val FAILURE_USER_MESSAGE = "Face verification failed. Only the registered Captain can go On-Duty."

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
        if (yaw > 24f || pitch > 22f) {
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
     * Face Detection so only a crisp, single frontal live face with completed blink liveness is accepted.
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
            if (faceRatio < 0.16f || abs(face.headEulerAngleY) > 28f || abs(face.headEulerAngleX) > 26f) {
                return@withContext FaceVerificationResult(
                    matched = false,
                    livenessPassed = false,
                    confidenceScore = 0.0,
                    reason = "Keep your face straight and clearly visible.",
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

        val kycBitmap = decodeBase64Bitmap(registeredKycBase64)
            ?: return@withContext FaceVerificationResult(
                matched = false,
                livenessPassed = blinkObserved,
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
            if (liveFaceRatio < 0.16f || abs(liveFace.headEulerAngleY) > 30f || abs(liveFace.headEulerAngleX) > 28f) {
                return@withContext FaceVerificationResult(
                    matched = false,
                    livenessPassed = false,
                    confidenceScore = 0.0,
                    reason = "Face was not clear or frontal enough for verification.",
                    liveSelfieBase64 = liveSelfieBase64
                )
            }

            val eyesVisible = (liveFace.leftEyeOpenProbability ?: 0.6f) > 0.35f ||
                (liveFace.rightEyeOpenProbability ?: 0.6f) > 0.35f
            val livenessOk = blinkObserved || eyesVisible

            val kycFaces = detector.process(InputImage.fromBitmap(kycBitmap, 0)).await()
            if (kycFaces.isEmpty()) {
                return@withContext FaceVerificationResult(
                    matched = false,
                    livenessPassed = livenessOk,
                    confidenceScore = 0.0,
                    reason = "No face detected in Captain's registered KYC photo.",
                    liveSelfieBase64 = liveSelfieBase64
                )
            }

            val kycFace = kycFaces.maxByOrNull { it.boundingBox.width() * it.boundingBox.height() }
                ?: kycFaces.first()

            val liveCropVec = extractNormalizedFaceDescriptor(liveBitmap, liveFace.boundingBox)
            val kycCropVec = extractNormalizedFaceDescriptor(kycBitmap, kycFace.boundingBox)
            val cropSimilarity = computeCosineSimilarity(liveCropVec, kycCropVec)

            val liveGeometry = extractLandmarkRatios(liveFace)
            val kycGeometry = extractLandmarkRatios(kycFace)
            val landmarkSimilarity = computeLandmarkGeometrySimilarity(liveGeometry, kycGeometry)

            val (matched, combinedScore) = evaluateFaceMatchDecision(
                cropSimilarity = cropSimilarity,
                landmarkSimilarity = landmarkSimilarity,
                livenessPassed = livenessOk
            )

            FaceVerificationResult(
                matched = matched,
                livenessPassed = livenessOk,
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
            runCatching { detector.close() }
        }
    }

    /**
     * Pure deterministic decision function combining face-crop descriptor similarity and
     * ML Kit facial landmark geometry similarity.
     */
    fun evaluateFaceMatchDecision(
        cropSimilarity: Double,
        landmarkSimilarity: Double?,
        livenessPassed: Boolean,
        threshold: Double = MATCH_CONFIDENCE_THRESHOLD
    ): Pair<Boolean, Double> {
        if (!livenessPassed) return false to 0.0
        val clampedCrop = cropSimilarity.coerceIn(0.0, 1.0)
        val combined = if (landmarkSimilarity != null) {
            val clampedLand = landmarkSimilarity.coerceIn(0.0, 1.0)
            (clampedCrop * 0.65) + (clampedLand * 0.35)
        } else {
            clampedCrop
        }
        val rounded = (combined * 1000.0).toInt() / 1000.0
        return (rounded >= threshold) to rounded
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

    fun computeLandmarkGeometrySimilarity(a: FloatArray?, b: FloatArray?): Double? {
        if (a == null || b == null || a.isEmpty() || a.size != b.size) return null
        var sqDiff = 0.0
        for (i in a.indices) {
            val d = (a[i] - b[i]).toDouble()
            sqDiff += d * d
        }
        val rmsd = sqrt(sqDiff / a.size.toDouble())
        // Typical same-person normalized landmark RMSD is < 0.08; different faces > 0.18
        return (1.0 - (rmsd / 0.32)).coerceIn(0.0, 1.0)
    }

    private fun extractLandmarkRatios(face: Face): FloatArray? {
        val leftEye = face.getLandmark(FaceLandmark.LEFT_EYE)?.position ?: return null
        val rightEye = face.getLandmark(FaceLandmark.RIGHT_EYE)?.position ?: return null
        val nose = face.getLandmark(FaceLandmark.NOSE_BASE)?.position ?: return null
        val mouthBottom = face.getLandmark(FaceLandmark.MOUTH_BOTTOM)?.position ?: return null
        val mouthLeft = face.getLandmark(FaceLandmark.MOUTH_LEFT)?.position
        val mouthRight = face.getLandmark(FaceLandmark.MOUTH_RIGHT)?.position

        val interOcular = hypot(
            (rightEye.x - leftEye.x).toDouble(),
            (rightEye.y - leftEye.y).toDouble()
        ).coerceAtLeast(1.0)

        val eyeMidX = (leftEye.x + rightEye.x) / 2.0
        val eyeMidY = (leftEye.y + rightEye.y) / 2.0
        val eyeToNose = hypot(nose.x - eyeMidX, nose.y - eyeMidY) / interOcular
        val noseToMouth = hypot(mouthBottom.x - nose.x.toDouble(), mouthBottom.y - nose.y.toDouble()) / interOcular
        val eyeToMouth = hypot(mouthBottom.x - eyeMidX, mouthBottom.y - eyeMidY) / interOcular
        val mouthWidth = if (mouthLeft != null && mouthRight != null) {
            hypot((mouthRight.x - mouthLeft.x).toDouble(), (mouthRight.y - mouthLeft.y).toDouble()) / interOcular
        } else {
            0.75
        }
        val box = face.boundingBox
        val aspect = box.width().toDouble() / box.height().coerceAtLeast(1).toDouble()

        return floatArrayOf(
            eyeToNose.toFloat(),
            noseToMouth.toFloat(),
            eyeToMouth.toFloat(),
            mouthWidth.toFloat(),
            aspect.toFloat()
        )
    }

    /**
     * Crops the detected face tightly, resizes to 24x24, normalizes lighting (zero mean, unit std),
     * and appends horizontal/vertical gradient features for illumination-invariant comparison.
     */
    private fun extractNormalizedFaceDescriptor(bitmap: Bitmap, box: Rect): FloatArray {
        val left = box.left.coerceIn(0, (bitmap.width - 1).coerceAtLeast(0))
        val top = box.top.coerceIn(0, (bitmap.height - 1).coerceAtLeast(0))
        val right = box.right.coerceIn(left + 1, bitmap.width)
        val bottom = box.bottom.coerceIn(top + 1, bitmap.height)
        val w = (right - left).coerceAtLeast(1)
        val h = (bottom - top).coerceAtLeast(1)

        val cropped = Bitmap.createBitmap(bitmap, left, top, w, h)
        val grid = 24
        val scaled = Bitmap.createScaledBitmap(cropped, grid, grid, true)
        if (cropped !== bitmap) cropped.recycle()

        val luma = FloatArray(grid * grid)
        var mean = 0.0
        for (y in 0 until grid) {
            for (x in 0 until grid) {
                val px = scaled.getPixel(x, y)
                val r = (px shr 16) and 0xFF
                val g = (px shr 8) and 0xFF
                val b = px and 0xFF
                val lum = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
                luma[y * grid + x] = lum
                mean += lum
            }
        }
        scaled.recycle()
        mean /= luma.size.toDouble()

        var variance = 0.0
        for (v in luma) {
            val d = v - mean
            variance += d * d
        }
        val std = max(sqrt(variance / luma.size.toDouble()), 1e-4)

        val out = FloatArray(grid * grid * 2)
        for (i in luma.indices) {
            out[i] = ((luma[i] - mean) / std).toFloat()
        }
        // Horizontal + vertical gradient magnitude for structure invariance across lighting conditions
        val offset = grid * grid
        for (y in 0 until grid) {
            for (x in 0 until grid) {
                val cur = out[y * grid + x]
                val rightVal = out[y * grid + min(x + 1, grid - 1)]
                val downVal = out[min(y + 1, grid - 1) * grid + x]
                out[offset + y * grid + x] = hypot((rightVal - cur).toDouble(), (downVal - cur).toDouble()).toFloat()
            }
        }
        return out
    }

    private fun decodeBase64Bitmap(raw: String): Bitmap? {
        return runCatching {
            val clean = raw.substringAfter("base64,", raw).trim()
            val bytes = Base64.decode(clean, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }
}
