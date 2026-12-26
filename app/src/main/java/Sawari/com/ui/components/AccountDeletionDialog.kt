package Sawari.com.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import Sawari.com.model.ACCOUNT_DELETION_REASON_OPTIONS
import Sawari.com.model.AccountDeletionRequest
import Sawari.com.ui.i18n.LocalSawariStrings
import Sawari.com.ui.i18n.SawariLanguage
import Sawari.com.ui.theme.CharcoalSurface
import Sawari.com.ui.theme.ElevatedCard
import Sawari.com.ui.theme.GlassBorder
import Sawari.com.ui.theme.SawariAmberDark
import Sawari.com.ui.theme.SawariAmberSurface
import Sawari.com.ui.theme.SawariCoral
import Sawari.com.ui.theme.SawariCoralSurface
import Sawari.com.ui.theme.TextPrimary
import Sawari.com.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DeleteAccountRequestDialog(
    isCaptain: Boolean,
    existingRequest: AccountDeletionRequest?,
    isBusy: Boolean,
    onSubmitRequest: (reasonCode: String, reasonText: String, customDetails: String, onDone: () -> Unit) -> Unit,
    onCancelRequest: (onDone: () -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    val isHindi = LocalSawariStrings.current.language == SawariLanguage.HINDI
    val isPending = existingRequest?.status.equals("pending", ignoreCase = true)

    var selectedReasonCode by remember { mutableStateOf("") }
    var customReason by remember { mutableStateOf("") }
    var inlineError by remember { mutableStateOf<String?>(null) }

    val selectedOption = remember(selectedReasonCode) {
        ACCOUNT_DELETION_REASON_OPTIONS.firstOrNull { it.code == selectedReasonCode }
    }
    val isOtherSelected = selectedReasonCode == "other"
    val canSubmit = !isBusy && when {
        selectedOption == null -> customReason.trim().length >= 3
        isOtherSelected -> customReason.trim().length >= 3
        else -> true
    }

    val titleText = if (isHindi) {
        if (isCaptain) "कैप्टन अकाउंट डिलीट करें" else "अकाउंट डिलीट करें"
    } else {
        if (isCaptain) "Delete Captain Account" else "Delete Account"
    }

    Dialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = CharcoalSurface,
            border = BorderStroke(1.dp, GlassBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .heightIn(max = 680.dp)
                .testTag("delete_account_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isPending) SawariAmberSurface else SawariCoralSurface),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPending) Icons.Rounded.HourglassTop else Icons.Rounded.DeleteForever,
                            contentDescription = titleText,
                            tint = if (isPending) SawariAmberDark else SawariCoral,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = titleText,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = if (isPending) {
                                if (isHindi) "अनुरोध एडमिन समीक्षा में है" else "Request under Admin review"
                            } else {
                                if (isHindi) "कारण चुनें या लिखें और अनुरोध भेजें" else "Select or type a reason to send request"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }

                if (isPending && existingRequest != null) {
                    val dateLabel = remember(existingRequest.requestedAt) {
                        if (existingRequest.requestedAt > 0L) {
                            SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
                                .format(Date(existingRequest.requestedAt))
                        } else {
                            ""
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = SawariAmberSurface,
                        border = BorderStroke(1.dp, SawariAmberDark.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (isHindi) "डिलीट अनुरोध पेंडिंग है" else "Deletion Request Pending",
                                style = MaterialTheme.typography.titleSmall,
                                color = SawariAmberDark,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = if (isHindi) {
                                    "एडमिन आपके अनुरोध को स्वीकार करते ही आपका अकाउंट और उससे जुड़ा सारा डेटा हमेशा के लिए डिलीट कर देंगे।"
                                } else {
                                    "Once Admin approves this request, your account and all associated data will be permanently deleted."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                            val shownReason = listOf(existingRequest.reasonText, existingRequest.customDetails)
                                .map { it.trim() }
                                .filter { it.isNotBlank() }
                                .distinct()
                                .joinToString(" — ")
                            if (shownReason.isNotBlank()) {
                                Text(
                                    text = (if (isHindi) "कारण: " else "Reason: ") + shownReason,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (dateLabel.isNotBlank()) {
                                Text(
                                    text = (if (isHindi) "अनुरोध समय: " else "Requested: ") + dateLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TextButton(
                            onClick = onDismiss,
                            enabled = !isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("delete_account_close_button")
                        ) {
                            Text(
                                text = if (isHindi) "बंद करें" else "Close",
                                color = TextSecondary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        OutlinedButton(
                            onClick = { onCancelRequest(onDismiss) },
                            enabled = !isBusy,
                            border = BorderStroke(1.dp, SawariCoral.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier
                                .weight(1.4f)
                                .height(48.dp)
                                .testTag("delete_account_cancel_request_button")
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(
                                    color = SawariCoral,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Text(
                                    text = if (isHindi) "अनुरोध रद्द करें" else "Cancel Request",
                                    color = SawariCoral,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SawariCoralSurface,
                            border = BorderStroke(1.dp, SawariCoral.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Warning,
                                    contentDescription = null,
                                    tint = SawariCoral,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (isHindi) {
                                        "एडमिन अप्रूवल के बाद आपका प्रोफाइल, राइड हिस्ट्री, वॉलेट, दस्तावेज़ और सारा डेटा हमेशा के लिए मिट जाएगा।"
                                    } else {
                                        "Once deleted by Admin, your profile, rides, wallet, documents, and all linked data will be permanently erased."
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextPrimary
                                )
                            }
                        }

                        Text(
                            text = if (isHindi) "अकाउंट डिलीट करने का कारण चुनें" else "Choose a reason",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )

                        ACCOUNT_DELETION_REASON_OPTIONS.forEach { option ->
                            val isSelected = selectedReasonCode == option.code
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) SawariCoralSurface else ElevatedCard,
                                border = BorderStroke(
                                    if (isSelected) 1.5.dp else 1.dp,
                                    if (isSelected) SawariCoral.copy(alpha = 0.7f) else GlassBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !isBusy) {
                                        selectedReasonCode = option.code
                                        inlineError = null
                                    }
                                    .testTag("delete_reason_${option.code}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isSelected) {
                                            Icons.Rounded.CheckCircle
                                        } else {
                                            Icons.Rounded.RadioButtonUnchecked
                                        },
                                        contentDescription = null,
                                        tint = if (isSelected) SawariCoral else TextSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = if (isHindi) option.labelHi else option.labelEn,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = customReason,
                            onValueChange = {
                                customReason = it.take(300)
                                inlineError = null
                            },
                            enabled = !isBusy,
                            label = {
                                Text(
                                    if (isOtherSelected || selectedOption == null) {
                                        if (isHindi) "अपना कारण लिखें *" else "Type your reason *"
                                    } else {
                                        if (isHindi) "अतिरिक्त जानकारी (वैकल्पिक)" else "Additional details (optional)"
                                    }
                                )
                            },
                            placeholder = {
                                Text(
                                    if (isHindi) {
                                        "कृपया बताएं आप अकाउंट क्यों डिलीट करना चाहते हैं..."
                                    } else {
                                        "Tell us why you want to delete your account..."
                                    }
                                )
                            },
                            minLines = 2,
                            maxLines = 4,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = SawariCoral,
                                unfocusedBorderColor = GlassBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("delete_account_reason_input")
                        )

                        inlineError?.let { err ->
                            Text(
                                text = err,
                                style = MaterialTheme.typography.labelSmall,
                                color = SawariCoral,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TextButton(
                            onClick = onDismiss,
                            enabled = !isBusy,
                            modifier = Modifier
                                .weight(0.9f)
                                .height(48.dp)
                                .testTag("delete_account_dismiss_button")
                        ) {
                            Text(
                                text = if (isHindi) "रद्द करें" else "Cancel",
                                color = TextSecondary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Button(
                            onClick = {
                                val trimmedCustom = customReason.trim()
                                val finalCode = when {
                                    selectedOption != null -> selectedOption.code
                                    else -> "custom"
                                }
                                val finalLabel = when {
                                    selectedOption != null -> selectedOption.labelEn
                                    trimmedCustom.isNotBlank() -> trimmedCustom
                                    else -> ""
                                }
                                if (finalLabel.isBlank() || (isOtherSelected && trimmedCustom.length < 3)) {
                                    inlineError = if (isHindi) {
                                        "कृपया कारण चुनें या कम से कम 3 अक्षरों में लिखें।"
                                    } else {
                                        "Please select a reason or type at least 3 characters."
                                    }
                                    return@Button
                                }
                                onSubmitRequest(finalCode, finalLabel, trimmedCustom, onDismiss)
                            },
                            enabled = canSubmit,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SawariCoral,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier
                                .weight(1.4f)
                                .height(48.dp)
                                .testTag("delete_account_submit_button")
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
                                text = if (isHindi) "अनुरोध भेजें" else "Send Request",
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
