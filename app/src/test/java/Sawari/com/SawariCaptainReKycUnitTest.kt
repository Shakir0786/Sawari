package Sawari.com

import Sawari.com.model.CaptainKycUiStatus
import Sawari.com.model.KycDocumentType
import Sawari.com.model.KycRequest
import Sawari.com.model.KycStatus
import Sawari.com.model.SawariCaptain
import Sawari.com.model.VEHICLE_SUBTYPE_LOW_SPEED_EV
import Sawari.com.model.parseRequestedKycDocItems
import Sawari.com.model.resolveCaptainKycUiSummary
import Sawari.com.model.sanitizeFirebaseKycDocKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SawariCaptainReKycUnitTest {

    @Test
    fun `known document aliases resolve to canonical KycDocumentType`() {
        assertEquals(KycDocumentType.AADHAAR_FRONT, KycDocumentType.fromRawOrNull("aadhaarFrontBase64"))
        assertEquals(KycDocumentType.AADHAAR_FRONT, KycDocumentType.fromRawOrNull("aadhar_front"))
        assertEquals(KycDocumentType.AADHAAR_BACK, KycDocumentType.fromRawOrNull("AADHAAR-BACK"))
        assertEquals(KycDocumentType.PAN_CARD, KycDocumentType.fromRawOrNull("pan"))
        assertEquals(KycDocumentType.DL_FRONT, KycDocumentType.fromRawOrNull("driving_license"))
        assertEquals(KycDocumentType.RC_PHOTO, KycDocumentType.fromRawOrNull("vehicle_rc"))
        assertEquals(KycDocumentType.EV_PURCHASE_BILL, KycDocumentType.fromRawOrNull("ev_bill"))
        assertEquals(KycDocumentType.SELFIE, KycDocumentType.fromRawOrNull("live_selfie"))
        assertNull(KycDocumentType.fromRawOrNull("police_verification"))
    }

    @Test
    fun `parseRequestedKycDocItems supports known and custom admin document IDs`() {
        val docs = parseRequestedKycDocItems(
            rawDocIds = listOf("aadhaar_front", "aadhaarFrontBase64", "dl", "police_verification"),
            isLowSpeedEv = false,
            fallbackWhenEmptyAndRequired = false
        )
        assertEquals(3, docs.size)
        assertEquals("aadhaar_front", docs[0].docId)
        assertEquals(KycDocumentType.AADHAAR_FRONT, docs[0].knownType)
        assertEquals("dl_front", docs[1].docId)
        assertEquals(KycDocumentType.DL_FRONT, docs[1].knownType)
        assertEquals("police_verification", docs[2].docId)
        assertNull(docs[2].knownType)
        assertEquals("Police Verification", docs[2].displayTitle)
        assertEquals("insurance_copy", sanitizeFirebaseKycDocKey("Insurance Copy!"))
    }

    @Test
    fun `approved captain without re-kyc shows verified and hides upload button`() {
        val captain = SawariCaptain(
            id = "9999999999",
            userId = "9999999999",
            name = "Ravi",
            kycStatus = KycStatus.APPROVED.wireValue
        )
        val summary = resolveCaptainKycUiSummary(captain = captain, kycRequest = null)
        assertEquals(CaptainKycUiStatus.VERIFIED, summary.status)
        assertEquals("Approved", summary.badgeLabel)
        assertFalse(summary.showReUploadButton)
        assertTrue(summary.requestedDocs.isEmpty())
    }

    @Test
    fun `admin re-kyc request makes upload button visible with exact requested doc IDs`() {
        val captain = SawariCaptain(
            id = "9999999999",
            userId = "9999999999",
            name = "Ravi",
            kycStatus = KycStatus.APPROVED.wireValue,
            reKycRequired = true,
            reKycStatus = "requested",
            reKycRequestedDocs = listOf("aadhaar_front", "rc_photo", "insurance_certificate"),
            reKycReason = "Aadhaar front image is blurry, please re-upload."
        )
        val summary = resolveCaptainKycUiSummary(captain = captain, kycRequest = null)
        assertEquals(CaptainKycUiStatus.RE_KYC_REQUESTED, summary.status)
        assertTrue(summary.showReUploadButton)
        assertEquals(3, summary.requestedDocs.size)
        assertEquals(listOf("aadhaar_front", "rc_photo", "insurance_certificate"), summary.requestedDocs.map { it.docId })
        assertEquals("Aadhaar front image is blurry, please re-upload.", summary.adminReason)
    }

    @Test
    fun `re-kyc request on kyc_requests node also triggers upload button for low speed EV`() {
        val captain = SawariCaptain(
            id = "8888888888",
            userId = "8888888888",
            vehicleSubType = VEHICLE_SUBTYPE_LOW_SPEED_EV,
            kycStatus = KycStatus.APPROVED.wireValue
        )
        val kyc = KycRequest(
            id = "8888888888",
            captainId = "8888888888",
            vehicleSubType = VEHICLE_SUBTYPE_LOW_SPEED_EV,
            status = KycStatus.APPROVED.wireValue,
            reKycRequired = true,
            reKycStatus = "requested"
        )
        val summary = resolveCaptainKycUiSummary(captain = captain, kycRequest = kyc)
        assertEquals(CaptainKycUiStatus.RE_KYC_REQUESTED, summary.status)
        assertTrue(summary.showReUploadButton)
        assertTrue(summary.requestedDocs.any { it.knownType == KycDocumentType.EV_PURCHASE_BILL })
        assertFalse(summary.requestedDocs.any { it.knownType == KycDocumentType.DL_FRONT })
    }

    @Test
    fun `submitted re-kyc transitions to pending review and hides upload button`() {
        val captain = SawariCaptain(
            id = "9999999999",
            userId = "9999999999",
            kycStatus = KycStatus.APPROVED.wireValue,
            reKycRequired = false,
            reKycStatus = "submitted",
            reKycRequestedDocs = listOf("aadhaar_front")
        )
        val summary = resolveCaptainKycUiSummary(captain = captain, kycRequest = null)
        assertEquals(CaptainKycUiStatus.RE_KYC_SUBMITTED, summary.status)
        assertEquals("Pending Review", summary.badgeLabel)
        assertFalse(summary.showReUploadButton)
    }
}
