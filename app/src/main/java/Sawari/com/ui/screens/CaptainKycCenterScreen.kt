package Sawari.com.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import Sawari.com.model.CaptainKycUiStatus
import Sawari.com.model.KycDocumentType
import Sawari.com.model.KycRequest
import Sawari.com.model.RequestedKycDocItem
import Sawari.com.model.SawariCaptain
import Sawari.com.model.VehicleType
import Sawari.com.model.resolveCaptainKycUiSummary
import Sawari.com.ui.components.Base64ImageThumbnail
import Sawari.com.ui.components.CaptainLiveSelfieCaptureDialog
import Sawari.com.ui.components.Sawari3DGlassCard
import Sawari.com.ui.i18n.LocalSawariStrings
import Sawari.com.ui.i18n.SawariLanguage
import Sawari.com.ui.i18n.localizedName
import Sawari.com.ui.i18n.tr
import Sawari.com.ui.theme.CharcoalSurface
import Sawari.com.ui.theme.ElevatedCard
import Sawari.com.ui.theme.GlassBorder
import Sawari.com.ui.theme.ObsidianBg
import Sawari.com.ui.theme.OnAmberText
import Sawari.com.ui.theme.SawariAmber
import Sawari.com.ui.theme.SawariAmberBright
import Sawari.com.ui.theme.SawariAmberDark
import Sawari.com.ui.theme.SawariAmberSurface
import Sawari.com.ui.theme.SawariBlue
import Sawari.com.ui.theme.SawariBlueSurface
import Sawari.com.ui.theme.SawariCoral
import Sawari.com.ui.theme.SawariCoralSurface
import Sawari.com.ui.theme.SawariEmerald
import Sawari.com.ui.theme.SawariEmeraldBright
import Sawari.com.ui.theme.SawariEmeraldSurface
import Sawari.com.ui.theme.TextPrimary
import Sawari.com.ui.theme.TextSecondary
import java.io.File

/**
 * Captain KYC & Documents Screen:
 * - Displays real-time KYC verification status (Approved / Verified, Pending Review,
 *   Re-KYC Requested by Admin, or Rejected).
 * - Displays Captain's submitted ID details and uploaded KYC documents.
 * - Whenever Admin requests specific KYC documents again (`reKycRequired = true` or
 *   `reKycRequestedDocs`), reveals a prominent "Upload Requested KYC Documents" button
 *   allowing the Captain to capture/pick and upload ONLY the exact document ID(s) requested.
 */
@Composable
fun CaptainKycCenterScreen(
    captain: SawariCaptain,
    kycRequest: KycRequest?,
    isBusy: Boolean,
    onCompressUri: (Context, Uri, (String) -> Unit) -> Unit,
    onSubmitReKycDocuments: (
        uploadedDocs: Map<String, String>,
        updatedIdNumbers: Map<String, String>,
        onSuccess: () -> Unit
    ) -> Unit,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit,
    isLocked: Boolean = false,
    onLogout: (() -> Unit)? = null
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val strings = LocalSawariStrings.current
    val kycSummary = remember(captain, kycRequest) {
        resolveCaptainKycUiSummary(captain = captain, kycRequest = kycRequest)
    }

    val uploadedDocs = remember(captain.userId, kycSummary.requestedDocs) {
        mutableStateMapOf<String, String>()
    }
    val editedIdNumbers = remember(captain.userId, kycRequest?.updatedAt) {
        mutableStateMapOf<String, String>().apply {
            kycRequest?.aadhaarNumber?.takeIf { it.isNotBlank() }?.let { put("aadhaarNumber", it) }
            kycRequest?.panNumber?.ifBlank { captain.panNumber }?.takeIf { it.isNotBlank() }?.let { put("panNumber", it) }
            kycRequest?.dlNumber?.takeIf { it.isNotBlank() }?.let { put("dlNumber", it) }
            kycRequest?.vehicleNumber?.ifBlank { captain.vehicleNumber }?.takeIf { it.isNotBlank() }?.let { put("vehicleNumber", it) }
            kycRequest?.chassisNumber?.ifBlank { captain.chassisNumber }?.takeIf { it.isNotBlank() }?.let { put("chassisNumber", it) }
        }
    }

    var activePickerDocId by remember { mutableStateOf<String?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var showLiveSelfieDialog by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val targetDocId = activePickerDocId
        if (uri != null && !targetDocId.isNullOrBlank()) {
            onCompressUri(context, uri) { compressedBase64 ->
                uploadedDocs[targetDocId] = compressedBase64
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val targetDocId = activePickerDocId
        val capturedUri = pendingCameraUri
        if (success && capturedUri != null && !targetDocId.isNullOrBlank()) {
            onCompressUri(context, capturedUri) { compressedBase64 ->
                uploadedDocs[targetDocId] = compressedBase64
            }
        }
    }

    fun launchCameraForDoc(docId: String) {
        runCatching {
            val file = File.createTempFile("rekyc_${docId}_", ".jpg", context.cacheDir)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            activePickerDocId = docId
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        }.onFailure {
            if (docId.equals(KycDocumentType.SELFIE.wireKey, ignoreCase = true)) {
                onShowMessage(strings.tr("Unable to open camera. Live Selfie requires camera capture.", "कैमरा नहीं खुल सका। लाइव सेल्फी के लिए कैमरा आवश्यक है।"))
            } else {
                onShowMessage(strings.tr("Unable to open camera. Please use Gallery instead.", "कैमरा नहीं खुल सका। कृपया गैलरी का उपयोग करें।"))
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val docId = activePickerDocId
        if (granted && !docId.isNullOrBlank()) {
            launchCameraForDoc(docId)
        } else if (docId.equals(KycDocumentType.SELFIE.wireKey, ignoreCase = true)) {
            onShowMessage(strings.tr("Camera permission is required to capture your Live Selfie.", "लाइव सेल्फी लेने के लिए कैमरा अनुमति आवश्यक है।"))
        } else {
            onShowMessage(strings.tr("Camera permission denied. You can upload from Gallery instead.", "कैमरा अनुमति अस्वीकृत। आप गैलरी से अपलोड कर सकते हैं।"))
        }
    }

    fun requestCameraCapture(docId: String) {
        if (docId.equals(KycDocumentType.SELFIE.wireKey, ignoreCase = true)) {
            showLiveSelfieDialog = true
            return
        }
        activePickerDocId = docId
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            launchCameraForDoc(docId)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun requestGalleryPick(docId: String) {
        if (docId.equals(KycDocumentType.SELFIE.wireKey, ignoreCase = true)) {
            requestCameraCapture(docId)
            return
        }
        activePickerDocId = docId
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    val statusColor = when (kycSummary.status) {
        CaptainKycUiStatus.VERIFIED -> SawariEmerald
        CaptainKycUiStatus.PENDING, CaptainKycUiStatus.RE_KYC_SUBMITTED -> SawariAmberDark
        CaptainKycUiStatus.RE_KYC_REQUESTED, CaptainKycUiStatus.REJECTED -> SawariCoral
    }
    val statusSurface = when (kycSummary.status) {
        CaptainKycUiStatus.VERIFIED -> SawariEmeraldSurface
        CaptainKycUiStatus.PENDING, CaptainKycUiStatus.RE_KYC_SUBMITTED -> SawariAmberSurface
        CaptainKycUiStatus.RE_KYC_REQUESTED, CaptainKycUiStatus.REJECTED -> SawariCoralSurface
    }
    val statusIcon = when (kycSummary.status) {
        CaptainKycUiStatus.VERIFIED -> Icons.Rounded.VerifiedUser
        CaptainKycUiStatus.PENDING, CaptainKycUiStatus.RE_KYC_SUBMITTED -> Icons.Rounded.HourglassTop
        CaptainKycUiStatus.RE_KYC_REQUESTED, CaptainKycUiStatus.REJECTED -> Icons.Rounded.ErrorOutline
    }
    val localizedBadgeLabel = when (kycSummary.status) {
        CaptainKycUiStatus.VERIFIED -> strings.tr("Approved", "स्वीकृत")
        CaptainKycUiStatus.PENDING -> strings.tr("Pending", "लंबित")
        CaptainKycUiStatus.RE_KYC_REQUESTED -> strings.tr("Re-KYC Required", "Re-KYC आवश्यक")
        CaptainKycUiStatus.RE_KYC_SUBMITTED -> strings.tr("Pending Review", "समीक्षा बाकी")
        CaptainKycUiStatus.REJECTED -> strings.tr("Rejected", "अस्वीकृत")
    }
    val localizedHeadline = when (kycSummary.status) {
        CaptainKycUiStatus.VERIFIED -> strings.tr("KYC Verified & Approved", "KYC सत्यापित एवं स्वीकृत")
        CaptainKycUiStatus.PENDING -> strings.tr("KYC Pending Approval", "KYC स्वीकृति लंबित")
        CaptainKycUiStatus.RE_KYC_REQUESTED -> strings.tr("Admin Requested KYC Documents", "एडमिन ने KYC दस्तावेज़ माँगे हैं")
        CaptainKycUiStatus.RE_KYC_SUBMITTED -> strings.tr("Re-KYC Documents Submitted", "Re-KYC दस्तावेज़ सबमिट हो गए")
        CaptainKycUiStatus.REJECTED -> strings.tr("KYC Verification Rejected", "KYC सत्यापन अस्वीकृत")
    }
    val localizedDescription = when (kycSummary.status) {
        CaptainKycUiStatus.VERIFIED -> strings.tr("Your identity and vehicle documents are verified by Sawari Admin.", "आपके पहचान और वाहन दस्तावेज़ सवारी एडमिन द्वारा सत्यापित हैं।")
        CaptainKycUiStatus.PENDING -> strings.tr("Your submitted documents are currently under Admin verification.", "आपके जमा किए गए दस्तावेज़ अभी एडमिन सत्यापन के अधीन हैं।")
        CaptainKycUiStatus.RE_KYC_REQUESTED -> strings.tr("Please upload the requested document(s) below so Admin can re-verify your Captain profile.", "कृपया नीचे माँगे गए दस्तावेज़ अपलोड करें ताकि एडमिन आपकी कैप्टन प्रोफ़ाइल फिर से सत्यापित कर सके।")
        CaptainKycUiStatus.RE_KYC_SUBMITTED -> strings.tr("Your updated KYC document(s) have been sent to Admin and are currently pending approval.", "आपके अपडेट किए गए KYC दस्तावेज़ एडमिन को भेज दिए गए हैं और अभी स्वीकृति की प्रतीक्षा में हैं।")
        CaptainKycUiStatus.REJECTED -> strings.tr("Your KYC documents were rejected. Please upload clear documents for review.", "आपके KYC दस्तावेज़ अस्वीकृत कर दिए गए थे। कृपया समीक्षा के लिए स्पष्ट दस्तावेज़ अपलोड करें।")
    }

    val standardDocsForVehicle = remember(captain.isLowSpeedEv, kycRequest?.isLowSpeedEv) {
        val isEv = captain.isLowSpeedEv || (kycRequest?.isLowSpeedEv == true)
        if (isEv) {
            listOf(
                KycDocumentType.AADHAAR_FRONT,
                KycDocumentType.AADHAAR_BACK,
                KycDocumentType.PAN_CARD,
                KycDocumentType.EV_PURCHASE_BILL,
                KycDocumentType.CAPTAIN_WITH_EV,
                KycDocumentType.SELFIE
            )
        } else {
            listOf(
                KycDocumentType.AADHAAR_FRONT,
                KycDocumentType.AADHAAR_BACK,
                KycDocumentType.PAN_CARD,
                KycDocumentType.DL_FRONT,
                KycDocumentType.DL_BACK,
                KycDocumentType.RC_PHOTO,
                KycDocumentType.SELFIE
            )
        }
    }
    val requestedKeySet = remember(kycSummary.requestedDocs) {
        kycSummary.requestedDocs.map { it.docId }.toSet()
    }

    Scaffold(
        containerColor = ObsidianBg,
        topBar = {
            Surface(
                color = CharcoalSurface,
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .statusBarsPadding()
                        .fillMaxWidth()
                        .padding(
                            start = if (isLocked) 16.dp else 8.dp,
                            end = 8.dp,
                            top = 8.dp,
                            bottom = 8.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!isLocked) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("captain_kyc_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = strings.back,
                                tint = TextPrimary
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (kycSummary.showReUploadButton) {
                                strings.tr("KYC Re-Upload", "KYC री-अपलोड")
                            } else {
                                strings.tr("Captain KYC & Documents", "कैप्टन KYC और दस्तावेज़")
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${captain.name.ifBlank { strings.tr("Captain", "कैप्टन") }} • ${VehicleType.fromRaw(captain.vehicleType).localizedName(strings.language)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = statusSurface,
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.5f)),
                        modifier = Modifier.padding(end = if (isLocked && onLogout != null) 4.dp else 8.dp)
                    ) {
                        Text(
                            text = localizedBadgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = statusColor,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                .testTag("captain_kyc_status_pill")
                        )
                    }
                    if (isLocked && onLogout != null) {
                        IconButton(
                            onClick = onLogout,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("captain_kyc_logout_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = strings.logout,
                                tint = SawariCoral
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
                .testTag("captain_kyc_center_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Primary KYC Status Hero Card
            item(key = "kyc_status_hero") {
                Sawari3DGlassCard(
                    highlighted = true,
                    accentColor = statusColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("captain_kyc_status_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(statusSurface),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = statusIcon,
                                    contentDescription = localizedBadgeLabel,
                                    tint = statusColor,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = localizedHeadline,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = statusColor,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = localizedDescription,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }

                        if (kycSummary.adminReason.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = statusSurface.copy(alpha = 0.75f),
                                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = strings.tr("Admin Note", "एडमिन नोट"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = statusColor,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = kycSummary.adminReason,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary
                                    )
                                }
                            }
                        }

                        // Notice stays concise; requested upload card(s) appear directly below without extra toggles.
                    }
                }
            }

            // 2. Targeted Admin Re-KYC Upload Form — ONLY requested document(s)/selfie are shown
            if (kycSummary.showReUploadButton) {

                items(
                    items = kycSummary.requestedDocs,
                    key = { "rekyc_item_${it.docId}" }
                ) { reqDoc ->
                    RequestedKycDocUploadCard(
                        item = reqDoc,
                        uploadedBase64 = uploadedDocs[reqDoc.docId].orEmpty(),
                        idFieldValue = reqDoc.optionalIdFieldKey?.let { editedIdNumbers[it].orEmpty() }.orEmpty(),
                        onIdFieldValueChange = { newVal ->
                            reqDoc.optionalIdFieldKey?.let { key -> editedIdNumbers[key] = newVal }
                        },
                        isBusy = isBusy,
                        onPickGallery = { requestGalleryPick(reqDoc.docId) },
                        onCaptureCamera = { requestCameraCapture(reqDoc.docId) }
                    )
                }

                item(key = "rekyc_submit_action") {
                    val uploadedCount = kycSummary.requestedDocs.count { !uploadedDocs[it.docId].isNullOrBlank() }
                    val totalRequired = kycSummary.requestedDocs.size
                    val allReady = totalRequired > 0 && uploadedCount == totalRequired

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = strings.tr(
                                "Uploaded $uploadedCount of $totalRequired requested document(s)",
                                "$totalRequired माँगे गए दस्तावेज़ों में से $uploadedCount अपलोड किए गए"
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (allReady) SawariEmeraldBright else TextSecondary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Button(
                            onClick = {
                                if (!allReady) {
                                    onShowMessage(
                                        strings.tr(
                                            "Please upload all $totalRequired requested document(s) first.",
                                            "कृपया पहले सभी $totalRequired माँगे गए दस्तावेज़ अपलोड करें।"
                                        )
                                    )
                                } else {
                                    val docsPayload = kycSummary.requestedDocs.associate { item ->
                                        item.docId to uploadedDocs[item.docId].orEmpty()
                                    }
                                    val idPayload = kycSummary.requestedDocs
                                        .mapNotNull { it.optionalIdFieldKey }
                                        .distinct()
                                        .mapNotNull { key ->
                                            val value = editedIdNumbers[key]?.trim().orEmpty()
                                            if (value.isNotBlank()) key to value else null
                                        }
                                        .toMap()
                                    onSubmitReKycDocuments(docsPayload, idPayload) {
                                        uploadedDocs.clear()
                                    }
                                }
                            },
                            enabled = !isBusy && allReady,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SawariEmerald,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("captain_kyc_submit_reupload_button")
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(
                                text = strings.tr("Submit for Verification", "सत्यापन के लिए सबमिट करें"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 3. Captain Registered ID Summary Card (ONLY shown when KYC is fully Verified; hidden during re-upload & pending review)
            if (kycSummary.status == CaptainKycUiStatus.VERIFIED) {
                item(key = "kyc_id_details") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = CharcoalSurface,
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Badge,
                                    contentDescription = strings.tr("Identity Details", "पहचान विवरण"),
                                    tint = SawariBlue,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = strings.tr("Registered Identity & Vehicle Details", "पंजीकृत पहचान और वाहन विवरण"),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            HorizontalDivider(color = GlassBorder)
                            KycDetailRow(strings.tr("Captain Name", "कैप्टन नाम"), captain.name.ifBlank { kycRequest?.name.orEmpty().ifBlank { "—" } })
                            KycDetailRow(strings.tr("Phone", "फ़ोन"), captain.phone.ifBlank { captain.userId })
                            KycDetailRow(strings.tr("Vehicle Number", "वाहन नंबर"), captain.vehicleNumber.ifBlank { kycRequest?.vehicleNumber.orEmpty().ifBlank { "—" } })
                            KycDetailRow(strings.tr("Aadhaar Number", "आधार नंबर"), maskAadhaarNumber(kycRequest?.aadhaarNumber.orEmpty()))
                            val panVal = kycRequest?.panNumber?.ifBlank { captain.panNumber }.orEmpty()
                            if (panVal.isNotBlank()) {
                                KycDetailRow(strings.tr("PAN Number", "पैन नंबर"), panVal)
                            }
                            val dlVal = kycRequest?.dlNumber.orEmpty()
                            if (dlVal.isNotBlank()) {
                                KycDetailRow(strings.tr("Driving Licence", "ड्राइविंग लाइसेंस"), dlVal)
                            }
                            val chassisVal = kycRequest?.chassisNumber?.ifBlank { captain.chassisNumber }.orEmpty()
                            if (chassisVal.isNotBlank()) {
                                KycDetailRow(strings.tr("EV Chassis Number", "EV चेसिस नंबर"), chassisVal)
                            }
                        }
                    }
                }
            }

            // 4. Verified Documents Overview (ONLY shown when KYC is fully approved; never shows 'Pending', 'Not Uploaded', or already-submitted docs during re-upload/pending states)
            val verifiedSubmittedDocs = if (kycSummary.status == CaptainKycUiStatus.VERIFIED) {
                standardDocsForVehicle.filter { docType ->
                    docType.readExistingBase64(kycRequest = kycRequest, captain = captain).isNotBlank()
                }
            } else {
                emptyList()
            }

            if (verifiedSubmittedDocs.isNotEmpty()) {
                item(key = "kyc_docs_overview_header") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Description,
                            contentDescription = strings.tr("Verified Documents", "सत्यापित दस्तावेज़"),
                            tint = SawariEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = strings.tr("Verified KYC Documents", "सत्यापित KYC दस्तावेज़"),
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                items(
                    items = verifiedSubmittedDocs,
                    key = { "doc_preview_${it.wireKey}" }
                ) { docType ->
                    val base64 = docType.readExistingBase64(kycRequest = kycRequest, captain = captain)
                    val localizedDocTitle = docType.localizedTitle(strings.language)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CharcoalSurface,
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Base64ImageThumbnail(
                                base64 = base64,
                                contentDescription = localizedDocTitle,
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = localizedDocTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "ID: ${docType.wireKey}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Surface(
                                shape = CircleShape,
                                color = SawariEmeraldSurface,
                                border = BorderStroke(1.dp, SawariEmerald.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = strings.tr("Verified", "सत्यापित"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SawariEmerald,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    if (showLiveSelfieDialog) {
        CaptainLiveSelfieCaptureDialog(
            captainName = captain.name.ifBlank { strings.tr("Captain", "कैप्टन") },
            onSelfieCaptured = { base64 ->
                uploadedDocs[KycDocumentType.SELFIE.wireKey] = base64
                showLiveSelfieDialog = false
                onShowMessage(strings.tr("Live selfie verified & attached automatically!", "लाइव सेल्फी सत्यापित होकर अपने आप जुड़ गई!"))
            },
            onDismiss = { showLiveSelfieDialog = false }
        )
    }
}

@Composable
private fun RequestedKycDocUploadCard(
    item: RequestedKycDocItem,
    uploadedBase64: String,
    idFieldValue: String,
    onIdFieldValueChange: (String) -> Unit,
    isBusy: Boolean,
    onPickGallery: () -> Unit,
    onCaptureCamera: () -> Unit
) {
    val strings = LocalSawariStrings.current
    val isUploaded = uploadedBase64.isNotBlank()
    val localizedTitle = item.knownType?.localizedTitle(strings.language) ?: item.displayTitle
    val localizedSubtitle = item.knownType?.localizedSubtitle(strings.language) ?: strings.tr(
        item.subtitle,
        "एडमिन द्वारा माँगा गया (ID: ${item.docId})"
    )
    val localizedOptLabel = item.knownType?.localizedIdLabel(strings.language) ?: item.optionalIdLabel
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CharcoalSurface,
        border = BorderStroke(
            1.25.dp,
            if (isUploaded) SawariEmerald.copy(alpha = 0.65f) else SawariAmber.copy(alpha = 0.65f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("captain_rekyc_doc_card_${item.docId}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = localizedTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = localizedSubtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = CircleShape,
                    color = if (isUploaded) SawariEmeraldSurface else SawariCoralSurface
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isUploaded) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = strings.tr("Selected", "चयनित"),
                                tint = SawariEmerald,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = if (isUploaded) strings.tr("Ready", "तैयार") else strings.tr("Required", "आवश्यक"),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isUploaded) SawariEmeraldBright else SawariCoral,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            if (!item.optionalIdFieldKey.isNullOrBlank() && !localizedOptLabel.isNullOrBlank()) {
                OutlinedTextField(
                    value = idFieldValue,
                    onValueChange = onIdFieldValueChange,
                    label = { Text("$localizedOptLabel (${strings.tr("Optional", "वैकल्पिक")})") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SawariAmber,
                        unfocusedBorderColor = GlassBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            AnimatedVisibility(visible = isUploaded) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Base64ImageThumbnail(
                        base64 = uploadedBase64,
                        contentDescription = localizedTitle,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Text(
                        text = strings.tr(
                            "Document image attached. You can retake or replace it anytime before submitting.",
                            "दस्तावेज़ की फ़ोटो जुड़ गई है। सबमिट करने से पहले आप इसे कभी भी बदल सकते हैं।"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = SawariEmeraldBright,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            val isLiveSelfieDoc = item.docId.equals(KycDocumentType.SELFIE.wireKey, ignoreCase = true)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!isLiveSelfieDoc) {
                    OutlinedButton(
                        onClick = onPickGallery,
                        enabled = !isBusy,
                        border = BorderStroke(1.dp, SawariBlue.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("captain_rekyc_gallery_${item.docId}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = strings.tr("Choose from Gallery", "गैलरी से चुनें"),
                            tint = SawariBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = strings.tr("Gallery", "गैलरी"),
                            style = MaterialTheme.typography.labelLarge,
                            color = SawariBlue,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                Button(
                    onClick = onCaptureCamera,
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isLiveSelfieDoc) SawariEmeraldSurface else SawariBlueSurface,
                        contentColor = if (isLiveSelfieDoc) SawariEmeraldBright else SawariBlue
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (isLiveSelfieDoc) SawariEmerald.copy(alpha = 0.55f) else SawariBlue.copy(alpha = 0.45f)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("captain_rekyc_camera_${item.docId}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = if (isLiveSelfieDoc) {
                            strings.tr("Capture Live Selfie", "लाइव सेल्फी लें")
                        } else {
                            strings.tr("Capture with Camera", "कैमरा से लें")
                        },
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isLiveSelfieDoc) {
                            strings.tr("Capture Live Selfie", "लाइव सेल्फी लें")
                        } else {
                            strings.tr("Camera", "कैमरा")
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun KycDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = TextPrimary,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun maskAadhaarNumber(raw: String): String {
    val digits = raw.filter { it.isDigit() }
    if (digits.isBlank()) return "—"
    return if (digits.length >= 4) "XXXX XXXX ${digits.takeLast(4)}" else digits
}

internal fun KycDocumentType.localizedTitle(language: SawariLanguage): String =
    if (language == SawariLanguage.HINDI) {
        when (this) {
            KycDocumentType.AADHAAR_FRONT -> "आधार कार्ड (सामने)"
            KycDocumentType.AADHAAR_BACK -> "आधार कार्ड (पीछे)"
            KycDocumentType.PAN_CARD -> "पैन कार्ड"
            KycDocumentType.DL_FRONT -> "ड्राइविंग लाइसेंस (सामने)"
            KycDocumentType.DL_BACK -> "ड्राइविंग लाइसेंस (पीछे)"
            KycDocumentType.RC_PHOTO -> "वाहन RC / पंजीकरण"
            KycDocumentType.EV_PURCHASE_BILL -> "EV खरीद बिल / चालान"
            KycDocumentType.CAPTAIN_WITH_EV -> "वाहन के साथ कैप्टन की फ़ोटो"
            KycDocumentType.SELFIE -> "कैप्टन लाइव सेल्फी"
        }
    } else {
        displayTitle
    }

internal fun KycDocumentType.localizedSubtitle(language: SawariLanguage): String =
    if (language == SawariLanguage.HINDI) {
        when (this) {
            KycDocumentType.AADHAAR_FRONT -> "आधार कार्ड के सामने की साफ़ फ़ोटो"
            KycDocumentType.AADHAAR_BACK -> "पते सहित आधार कार्ड के पीछे की साफ़ फ़ोटो"
            KycDocumentType.PAN_CARD -> "असली पैन कार्ड की साफ़ फ़ोटो"
            KycDocumentType.DL_FRONT -> "वैध ड्राइविंग लाइसेंस के सामने की साफ़ फ़ोटो"
            KycDocumentType.DL_BACK -> "ड्राइविंग लाइसेंस के पीछे की साफ़ फ़ोटो"
            KycDocumentType.RC_PHOTO -> "वाहन पंजीकरण प्रमाणपत्र (RC) की साफ़ फ़ोटो"
            KycDocumentType.EV_PURCHASE_BILL -> "लो-स्पीड EV खरीद बिल की साफ़ फ़ोटो"
            KycDocumentType.CAPTAIN_WITH_EV -> "वाहन के पास खड़े कैप्टन की फ़ोटो"
            KycDocumentType.SELFIE -> "कैप्टन की साफ़ फ्रंट सेल्फी"
        }
    } else {
        subtitle
    }

internal fun KycDocumentType.localizedIdLabel(language: SawariLanguage): String? =
    if (language == SawariLanguage.HINDI) {
        when (this) {
            KycDocumentType.AADHAAR_FRONT, KycDocumentType.AADHAAR_BACK -> "आधार नंबर (12 अंक)"
            KycDocumentType.PAN_CARD -> "पैन कार्ड नंबर"
            KycDocumentType.DL_FRONT, KycDocumentType.DL_BACK -> "ड्राइविंग लाइसेंस नंबर"
            KycDocumentType.RC_PHOTO -> "वाहन पंजीकरण नंबर"
            KycDocumentType.EV_PURCHASE_BILL -> "EV चेसिस नंबर"
            KycDocumentType.CAPTAIN_WITH_EV, KycDocumentType.SELFIE -> null
        }
    } else {
        optionalIdLabel
    }
