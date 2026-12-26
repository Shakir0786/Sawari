package Sawari.com

import Sawari.com.verification.CaptainFaceVerifier
import Sawari.com.verification.FaceGeometryInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.cos
import kotlin.math.exp

/**
 * Pure JVM unit tests verifying that CaptainFaceVerifier strictly compares facial biometric
 * structure while ignoring clothing/background outside the inner face mask, lighting & shadow
 * shifts, normal head-angle changes, and expression (smile/mouth) differences.
 */
class CaptainFaceVerifierBiometricUnitTest {

    private fun buildInnerFaceMask(size: Int = CaptainFaceVerifier.ALIGNED_PATCH_SIZE): BooleanArray {
        val mask = BooleanArray(size * size)
        for (y in 0 until size) {
            val insideVertical = y in 6..55
            val ny = (y - 31.0f) / 23.0f
            for (x in 0 until size) {
                val nx = (x - 31.5f) / 22.0f
                mask[y * size + x] = insideVertical && (nx * nx + ny * ny) <= 1.0f
            }
        }
        return mask
    }

    /**
     * Generates a synthetic pure-luminance inner-face structure (brows, eye sockets, nose bridge,
     * cheekbones, mouth line) parameterized by biometric proportions so we can test both
     * same-person variations and genuinely different people.
     */
    private fun generateSyntheticFace(
        eyeY: Double = 23.0,
        eyeSpread: Double = 12.5,
        noseLen: Double = 16.0,
        noseWidth: Double = 4.5,
        browOffset: Double = 5.5,
        mouthY: Double = 47.0,
        mouthWidth: Double = 9.0,
        size: Int = CaptainFaceVerifier.ALIGNED_PATCH_SIZE,
        baseBrightness: Double = 0.55,
        contrast: Double = 1.0,
        shadowRampX: Double = 0.0,
        outerBackgroundValue: Double = 0.2
    ): FloatArray {
        val luma = FloatArray(size * size)
        val cx = 31.5
        val mask = buildInnerFaceMask(size)
        for (y in 0 until size) {
            for (x in 0 until size) {
                val idx = y * size + x
                if (!mask[idx]) {
                    // Simulate completely different clothing / background colors outside the face
                    luma[idx] = outerBackgroundValue.toFloat()
                    continue
                }
                val leftEye = exp(-(((x - (cx - eyeSpread)) * (x - (cx - eyeSpread))) / 10.0 + ((y - eyeY) * (y - eyeY)) / 4.5))
                val rightEye = exp(-(((x - (cx + eyeSpread)) * (x - (cx + eyeSpread))) / 10.0 + ((y - eyeY) * (y - eyeY)) / 4.5))
                val leftBrow = exp(-(((x - (cx - eyeSpread)) * (x - (cx - eyeSpread))) / 18.0 + ((y - (eyeY - browOffset)) * (y - (eyeY - browOffset))) / 2.2))
                val rightBrow = exp(-(((x - (cx + eyeSpread)) * (x - (cx + eyeSpread))) / 18.0 + ((y - (eyeY - browOffset)) * (y - (eyeY - browOffset))) / 2.2))
                val noseBridge = exp(-(((x - cx) * (x - cx)) / 4.0 + ((y - (eyeY + noseLen * 0.45)) * (y - (eyeY + noseLen * 0.45))) / (noseLen * 2.0)))
                val nostrils = exp(-(((x - (cx - noseWidth)) * (x - (cx - noseWidth))) / 3.0 + ((y - (eyeY + noseLen)) * (y - (eyeY + noseLen))) / 3.0)) +
                    exp(-(((x - (cx + noseWidth)) * (x - (cx + noseWidth))) / 3.0 + ((y - (eyeY + noseLen)) * (y - (eyeY + noseLen))) / 3.0))
                val mouth = exp(-(((x - cx) * (x - cx)) / (mouthWidth * 2.5) + ((y - mouthY) * (y - mouthY)) / 2.0))

                val structure = (
                    0.26 * noseBridge -
                        0.32 * (leftEye + rightEye) -
                        0.22 * (leftBrow + rightBrow) -
                        0.18 * nostrils -
                        0.20 * mouth
                    ) * contrast
                val lighting = baseBrightness + shadowRampX * ((x - cx) / 32.0)
                luma[idx] = (lighting + structure).coerceIn(0.02, 0.98).toFloat()
            }
        }
        return luma
    }

    @Test
    fun backgroundAndClothingChangesOutsideInnerFaceMask_haveZeroEffect() {
        val mask = buildInnerFaceMask()
        val faceDarkBg = generateSyntheticFace(outerBackgroundValue = 0.05)
        val faceBrightBg = generateSyntheticFace(outerBackgroundValue = 0.98)

        val descA = CaptainFaceVerifier.extractBiometricDescriptorFromLuma(faceDarkBg, mask)
        val descB = CaptainFaceVerifier.extractBiometricDescriptorFromLuma(faceBrightBg, mask)
        val sim = CaptainFaceVerifier.computeBiometricDescriptorSimilarity(descA, descB)

        assertEquals(1.0, sim, 0.0001)
    }

    @Test
    fun severeLightingAndDirectionalShadowChanges_stillMatchSamePerson() {
        val mask = buildInnerFaceMask()
        val normalIndoor = generateSyntheticFace(baseBrightness = 0.55, contrast = 1.0, shadowRampX = 0.0)
        val dimSideLit = generateSyntheticFace(baseBrightness = 0.30, contrast = 0.70, shadowRampX = 0.22)
        val brightSunlit = generateSyntheticFace(baseBrightness = 0.74, contrast = 1.25, shadowRampX = -0.18)

        val descNormal = CaptainFaceVerifier.extractBiometricDescriptorFromLuma(normalIndoor, mask)
        val descDim = CaptainFaceVerifier.extractBiometricDescriptorFromLuma(dimSideLit, mask)
        val descBright = CaptainFaceVerifier.extractBiometricDescriptorFromLuma(brightSunlit, mask)

        val simDim = CaptainFaceVerifier.computeBiometricDescriptorSimilarity(descNormal, descDim)
        val simBright = CaptainFaceVerifier.computeBiometricDescriptorSimilarity(descNormal, descBright)

        assertTrue("Expected dim side-lit same face >= 0.85, got $simDim", simDim >= 0.85)
        assertTrue("Expected bright sunlit same face >= 0.85, got $simBright", simBright >= 0.85)
    }

    @Test
    fun smilingOrExpressionChangeInLowerFace_stillMatchesSamePerson() {
        val mask = buildInnerFaceMask()
        val neutral = generateSyntheticFace(mouthY = 47.0, mouthWidth = 8.0)
        val smiling = generateSyntheticFace(mouthY = 49.5, mouthWidth = 14.0)

        val descNeutral = CaptainFaceVerifier.extractBiometricDescriptorFromLuma(neutral, mask)
        val descSmiling = CaptainFaceVerifier.extractBiometricDescriptorFromLuma(smiling, mask)
        val sim = CaptainFaceVerifier.computeBiometricDescriptorSimilarity(descNeutral, descSmiling)

        assertTrue("Expected same face smiling vs neutral >= 0.85, got $sim", sim >= 0.85)
    }

    @Test
    fun genuinelyDifferentBiometricFace_failsDescriptorThreshold() {
        val mask = buildInnerFaceMask()
        val personA = generateSyntheticFace(eyeY = 22.0, eyeSpread = 11.5, noseLen = 14.5, noseWidth = 4.0, browOffset = 5.0)
        val personB = generateSyntheticFace(eyeY = 26.0, eyeSpread = 15.5, noseLen = 19.0, noseWidth = 7.0, browOffset = 8.0)

        val descA = CaptainFaceVerifier.extractBiometricDescriptorFromLuma(personA, mask)
        val descB = CaptainFaceVerifier.extractBiometricDescriptorFromLuma(personB, mask)
        val sim = CaptainFaceVerifier.computeBiometricDescriptorSimilarity(descA, descB)

        assertTrue("Expected different person biometric similarity < 0.72, got $sim", sim < CaptainFaceVerifier.MIN_ALIGNED_FACE_SIMILARITY)
    }

    @Test
    fun rigidBiometricGeometry_ignoresMildYawAndPitchAnglesAndRejectsDifferentPerson() {
        val frontal = FaceGeometryInput(
            leftEyeX = 100f, leftEyeY = 120f,
            rightEyeX = 180f, rightEyeY = 120f,
            noseBaseX = 140f, noseBaseY = 165f,
            faceWidthPx = 150f,
            yawDegrees = 0f,
            pitchDegrees = 0f,
            browToEyeAvgPx = 22f,
            noseBridgeLengthPx = 42f,
            noseWingWidthPx = 36f,
            cheekWidthPx = 142f,
            jawWidthPx = 108f
        )

        val yawRad = Math.toRadians(22.0)
        val pitchRad = Math.toRadians(15.0)
        val cosY = cos(yawRad).toFloat()
        val cosP = cos(pitchRad).toFloat()
        val samePersonAngled = FaceGeometryInput(
            leftEyeX = 140f - 40f * cosY, leftEyeY = 120f,
            rightEyeX = 140f + 40f * cosY, rightEyeY = 120f,
            noseBaseX = 140f, noseBaseY = 120f + 45f * cosP,
            faceWidthPx = 150f * cosY,
            yawDegrees = 22f,
            pitchDegrees = 15f,
            browToEyeAvgPx = 22f * cosP,
            noseBridgeLengthPx = 42f * cosP,
            noseWingWidthPx = 36f * cosY,
            cheekWidthPx = 142f * cosY,
            jawWidthPx = 108f * cosY
        )

        val differentPerson = FaceGeometryInput(
            leftEyeX = 100f, leftEyeY = 120f,
            rightEyeX = 180f, rightEyeY = 120f,
            noseBaseX = 140f, noseBaseY = 182f,
            faceWidthPx = 182f,
            yawDegrees = 0f,
            pitchDegrees = 0f,
            browToEyeAvgPx = 31f,
            noseBridgeLengthPx = 58f,
            noseWingWidthPx = 50f,
            cheekWidthPx = 176f,
            jawWidthPx = 148f
        )

        val geoFrontal = CaptainFaceVerifier.extractRigidBiometricGeometryFromInput(frontal, useContours = true)
        val geoAngled = CaptainFaceVerifier.extractRigidBiometricGeometryFromInput(samePersonAngled, useContours = true)
        val geoOther = CaptainFaceVerifier.extractRigidBiometricGeometryFromInput(differentPerson, useContours = true)

        assertNotNull(geoFrontal)
        assertNotNull(geoAngled)
        assertNotNull(geoOther)

        val sameSim = CaptainFaceVerifier.computeLandmarkGeometrySimilarity(geoFrontal, geoAngled)!!
        val otherSim = CaptainFaceVerifier.computeLandmarkGeometrySimilarity(geoFrontal, geoOther)!!

        assertTrue("Expected same person angled geometry >= 0.95, got $sameSim", sameSim >= 0.95)
        assertTrue("Expected different person geometry < 0.72, got $otherSim", otherSim < CaptainFaceVerifier.MIN_LANDMARK_SIMILARITY)

        val (samePass, _) = CaptainFaceVerifier.evaluateFaceMatchDecision(0.88, sameSim, livenessPassed = true)
        val (otherPass, _) = CaptainFaceVerifier.evaluateFaceMatchDecision(0.88, otherSim, livenessPassed = true)
        assertTrue(samePass)
        assertFalse(otherPass)
    }

    @Test
    fun oppositeSideLightingAndSmallJitter_stillMatchesSamePerson() {
        val mask = buildInnerFaceMask()
        val kycIndoor = generateSyntheticFace(baseBrightness = 0.55, contrast = 1.0, shadowRampX = 0.24)
        val liveOutdoor = generateSyntheticFace(
            eyeY = 25.0, // simulates 2px vertical landmark jitter
            baseBrightness = 0.70,
            contrast = 0.85,
            shadowRampX = -0.26
        )

        val sim = CaptainFaceVerifier.computeBestShiftAndMirrorSimilarity(
            liveLuma = liveOutdoor,
            liveMask = mask,
            kycLuma = kycIndoor,
            kycMask = mask
        )
        assertTrue("Expected same face across opposite lighting + 2px jitter >= 0.75, got $sim", sim >= 0.75)
    }

    @Test
    fun unmirroredGalleryKycVsMirroredLiveSelfie_stillMatchesSamePerson() {
        val mask = buildInnerFaceMask()
        val kyc = generateSyntheticFace(shadowRampX = 0.10)
        // Slightly asymmetric face mirrored horizontally
        val size = CaptainFaceVerifier.ALIGNED_PATCH_SIZE
        val mirrored = FloatArray(size * size)
        val mirroredMask = BooleanArray(size * size)
        for (y in 0 until size) {
            for (x in 0 until size) {
                val srcIdx = y * size + (size - 1 - x)
                val dstIdx = y * size + x
                mirrored[dstIdx] = kyc[srcIdx]
                mirroredMask[dstIdx] = mask[srcIdx]
            }
        }
        val sim = CaptainFaceVerifier.computeBestShiftAndMirrorSimilarity(
            liveLuma = mirrored,
            liveMask = mirroredMask,
            kycLuma = kyc,
            kycMask = mask
        )
        assertTrue("Expected mirrored selfie vs un-mirrored KYC >= 0.85, got $sim", sim >= 0.85)
    }
}
