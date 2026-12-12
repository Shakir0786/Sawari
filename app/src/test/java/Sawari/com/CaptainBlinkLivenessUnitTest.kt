package Sawari.com

import Sawari.com.verification.BlinkLivenessState
import Sawari.com.verification.CaptainFaceVerifier
import Sawari.com.verification.LiveFaceFrameStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CaptainBlinkLivenessUnitTest {

    private val alignedEyesOpen = LiveFaceFrameStatus(
        faceCount = 1,
        isClearFrontalFace = true,
        isFaceCenteredInOval = true,
        eyesClosedNow = false,
        eyesOpenNow = true
    )

    private val alignedEyesClosed = LiveFaceFrameStatus(
        faceCount = 1,
        isClearFrontalFace = true,
        isFaceCenteredInOval = true,
        eyesClosedNow = true,
        eyesOpenNow = false
    )

    private val faceMissingOrMisaligned = LiveFaceFrameStatus(
        faceCount = 0,
        isClearFrontalFace = false,
        isFaceCenteredInOval = false,
        eyesClosedNow = false,
        eyesOpenNow = false
    )

    @Test
    fun threeNaturalBlinks_triggerAutoCaptureWhenEyesReopen() {
        var state = BlinkLivenessState()

        // Initial open eyes detected
        state = CaptainFaceVerifier.advanceBlinkLiveness(state, alignedEyesOpen)
        assertEquals(0, state.blinkCount)
        assertFalse(state.isReadyForAutoCapture)

        // Blink 1: closed -> open
        state = CaptainFaceVerifier.advanceBlinkLiveness(state, alignedEyesClosed)
        assertEquals(0, state.blinkCount)
        assertFalse(state.isReadyForAutoCapture)

        state = CaptainFaceVerifier.advanceBlinkLiveness(state, alignedEyesOpen)
        assertEquals(1, state.blinkCount)
        assertFalse(state.isReadyForAutoCapture)

        // Blink 2: closed -> open
        state = CaptainFaceVerifier.advanceBlinkLiveness(state, alignedEyesClosed)
        state = CaptainFaceVerifier.advanceBlinkLiveness(state, alignedEyesOpen)
        assertEquals(2, state.blinkCount)
        assertFalse(state.isReadyForAutoCapture)

        // Blink 3: closed (must wait until eyes reopen before auto-capturing)
        state = CaptainFaceVerifier.advanceBlinkLiveness(state, alignedEyesClosed)
        assertEquals(2, state.blinkCount)
        assertFalse(state.isReadyForAutoCapture)

        // Eyes reopen -> 3rd blink complete & ready for crisp open-eye auto-capture
        state = CaptainFaceVerifier.advanceBlinkLiveness(state, alignedEyesOpen)
        assertEquals(3, state.blinkCount)
        assertEquals(1f, state.progressFraction, 0.001f)
        assertTrue(state.isReadyForAutoCapture)
    }

    @Test
    fun staticPhotoWithOpenEyes_neverTriggersAutoCapture() {
        var state = BlinkLivenessState()
        repeat(40) {
            state = CaptainFaceVerifier.advanceBlinkLiveness(state, alignedEyesOpen)
        }
        assertEquals(0, state.blinkCount)
        assertFalse(state.isReadyForAutoCapture)
    }

    @Test
    fun misalignedFace_blocksAutoCaptureAndResetsPartialBlink() {
        var state = BlinkLivenessState()
        state = CaptainFaceVerifier.advanceBlinkLiveness(state, alignedEyesOpen)
        state = CaptainFaceVerifier.advanceBlinkLiveness(state, alignedEyesClosed)
        assertTrue(state.eyesCurrentlyClosed)

        // Face leaves green oval mid-blink
        state = CaptainFaceVerifier.advanceBlinkLiveness(state, faceMissingOrMisaligned)
        assertFalse(state.eyesCurrentlyClosed)
        assertFalse(state.isReadyForAutoCapture)
        assertEquals(0, state.blinkCount)

        // Returning with open eyes should NOT count the interrupted blink
        state = CaptainFaceVerifier.advanceBlinkLiveness(state, alignedEyesOpen)
        assertEquals(0, state.blinkCount)
        assertFalse(state.isReadyForAutoCapture)
    }

    @Test
    fun closedEyesWithoutPriorOpenEyes_doesNotCountFalseBlink() {
        var state = BlinkLivenessState()
        state = CaptainFaceVerifier.advanceBlinkLiveness(state, alignedEyesClosed)
        state = CaptainFaceVerifier.advanceBlinkLiveness(state, alignedEyesOpen)
        assertEquals(0, state.blinkCount)
        assertFalse(state.isReadyForAutoCapture)
    }
}
