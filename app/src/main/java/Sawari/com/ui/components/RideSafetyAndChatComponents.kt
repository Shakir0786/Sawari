package Sawari.com.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import Sawari.com.model.FareSettings
import Sawari.com.model.RideChatMessage
import Sawari.com.model.RideStatus
import Sawari.com.model.SawariRide
import Sawari.com.ui.i18n.LocalSawariStrings
import Sawari.com.ui.i18n.SawariLanguage
import Sawari.com.ui.i18n.tr
import Sawari.com.ui.theme.CharcoalSurface
import Sawari.com.ui.theme.ElevatedCard
import Sawari.com.ui.theme.GlassBorder
import Sawari.com.ui.theme.ObsidianBg
import Sawari.com.ui.theme.OnAmberText
import Sawari.com.ui.theme.SawariAmber
import Sawari.com.ui.theme.SawariAmberBright
import Sawari.com.ui.theme.SawariAmberDark
import Sawari.com.ui.theme.SawariCoral
import Sawari.com.ui.theme.SawariEmerald
import Sawari.com.ui.theme.TextPrimary
import Sawari.com.ui.theme.TextSecondary
import Sawari.com.ui.theme.sawariTextFieldColors
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

val USER_CANCEL_REASONS = listOf(
    "Taking too long",
    "Plan changed",
    "Booked by mistake",
    "Captain asked to cancel",
    "Captain unreachable"
)

val USER_CANCEL_REASONS_HI = listOf(
    "बहुत समय लग रहा है",
    "प्लान बदल गया",
    "गलती से बुक हो गया",
    "कैप्टन ने रद्द करने को कहा",
    "कैप्टन से संपर्क नहीं हो रहा"
)

val CAPTAIN_CANCEL_REASONS = listOf(
    "User unreachable",
    "Taking too long",
    "Pickup location too far",
    "Vehicle issue",
    "Plan changed"
)

val CAPTAIN_CANCEL_REASONS_HI = listOf(
    "यात्री से संपर्क नहीं हो रहा",
    "बहुत समय लग रहा है",
    "पिकअप लोकेशन बहुत दूर है",
    "वाहन में समस्या है",
    "प्लान बदल गया"
)

val QUICK_RIDE_CHAT_PRESETS = listOf(
    "I have arrived",
    "Coming in 2 mins",
    "Please call me",
    "Where are you?"
)

val QUICK_RIDE_CHAT_PRESETS_HI = listOf(
    "मैं पहुँच गया हूँ",
    "2 मिनट में आ रहा हूँ",
    "कृपया मुझे कॉल करें",
    "आप कहाँ हैं?"
)

private fun formatMmSs(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    val mins = safe / 60L
    val secs = safe % 60L
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}

/**
 * Live 3-minute free waiting countdown + automatic overtime charge ticker
 * displayed on both User and Captain screens once the Captain taps "Arrived at Pickup".
 */
@Composable
fun PickupWaitingTimerBanner(
    ride: SawariRide,
    fareSettings: FareSettings,
    modifier: Modifier = Modifier
) {
    if (ride.arrivedAtPickupAt <= 0L) return
    val strings = LocalSawariStrings.current

    var nowMillis by remember(ride.id, ride.arrivedAtPickupAt) {
        mutableLongStateOf(System.currentTimeMillis())
    }
    LaunchedEffect(ride.id, ride.arrivedAtPickupAt, ride.status) {
        while (ride.status == RideStatus.ACCEPTED.wireValue) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val freeMinutes = if (ride.freeWaitingMinutes > 0L) ride.freeWaitingMinutes else fareSettings.freeWaitingMinutes
    val ratePerMin = if (ride.arrivedAtPickupAt > 0L) ride.waitingChargeRatePerMin else fareSettings.waitingChargePerMinuteInr

    if (ride.status == RideStatus.ONGOING.wireValue || ride.status == RideStatus.COMPLETED.wireValue) {
        if (ride.waitingChargeInr <= 0L) return
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = SawariAmber.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, SawariAmber.copy(alpha = 0.55f)),
            modifier = modifier.fillMaxWidth().testTag("waiting_charge_locked_banner")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Timer, contentDescription = null, tint = SawariAmber, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = strings.tr("Waiting Charge Included", "वेटिंग शुल्क शामिल"),
                        style = MaterialTheme.typography.labelLarge,
                        color = SawariAmberBright,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "+₹${ride.waitingChargeInr}",
                    style = MaterialTheme.typography.titleSmall,
                    color = SawariAmberBright,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
        return
    }

    val remainingFreeSecs = ride.freeWaitingRemainingSeconds(nowMillis, freeMinutes)
    val overtimeSecs = ride.paidWaitingOvertimeSeconds(nowMillis, freeMinutes)
    val liveChargeInr = ride.calculateLiveWaitingCharge(nowMillis, freeMinutes, ratePerMin)
    val inOvertime = overtimeSecs > 0L
    val accent = if (inOvertime) SawariCoral else SawariEmerald

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.15f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
        modifier = modifier.fillMaxWidth().testTag("pickup_waiting_timer_banner")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Timer, contentDescription = "Waiting Timer", tint = accent, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = if (inOvertime) {
                            strings.tr("Paid Waiting (+${formatMmSs(overtimeSecs)})", "पेड वेटिंग (+${formatMmSs(overtimeSecs)})")
                        } else {
                            strings.tr("Captain Arrived • Free Waiting", "कैप्टन पहुँच गए • मुफ़्त प्रतीक्षा")
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = accent,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (inOvertime) {
                            strings.tr(
                                "Auto-adding ₹$ratePerMin/min until OTP starts ride",
                                "OTP से राइड शुरू होने तक ₹$ratePerMin/मिनट जुड़ रहा है"
                            )
                        } else {
                            strings.tr(
                                "₹$ratePerMin/min applies after ${freeMinutes}m free window",
                                "${freeMinutes} मिनट बाद ₹$ratePerMin/मिनट वेटिंग शुल्क लगेगा"
                            )
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = accent.copy(alpha = 0.22f),
                border = BorderStroke(1.dp, accent)
            ) {
                Text(
                    text = if (inOvertime) "+₹$liveChargeInr" else formatMmSs(remainingFreeSecs),
                    style = MaterialTheme.typography.titleMedium,
                    color = accent,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

/**
 * Cancellation Reason Selector Dialog shared by both User and Captain before OTP verification.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CancelRideReasonDialog(
    isCaptain: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirmCancel: (String) -> Unit
) {
    val strings = LocalSawariStrings.current
    val isHindi = strings.language == SawariLanguage.HINDI
    val reasons = if (isCaptain) {
        if (isHindi) CAPTAIN_CANCEL_REASONS_HI else CAPTAIN_CANCEL_REASONS
    } else {
        if (isHindi) USER_CANCEL_REASONS_HI else USER_CANCEL_REASONS
    }
    var selectedReason by remember(isHindi, isCaptain) { mutableStateOf(reasons.first()) }
    var customReason by remember { mutableStateOf("") }

    val effectiveReason = customReason.trim().ifBlank { selectedReason }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CharcoalSurface,
        title = {
            Text(
                text = if (isCaptain) {
                    strings.tr("Cancel Ride (Captain)", "राइड रद्द करें (कैप्टन)")
                } else {
                    strings.tr("Cancel Ride", "राइड रद्द करें")
                },
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isCaptain) {
                        strings.tr(
                            "Select a reason. The passenger will be notified immediately and auto-reassigned to another nearby Captain.",
                            "कारण चुनें। यात्री को तुरंत सूचना मिलेगी और नजदीकी अन्य कैप्टन को राइड मिल जाएगी।"
                        )
                    } else {
                        strings.tr(
                            "Select a quick reason before cancelling. Your Captain will be notified immediately.",
                            "रद्द करने से पहले कारण चुनें। आपके कैप्टन को तुरंत सूचना दी जाएगी।"
                        )
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    reasons.forEach { option ->
                        FilterChip(
                            selected = selectedReason == option && customReason.isBlank(),
                            onClick = {
                                selectedReason = option
                                customReason = ""
                            },
                            label = { Text(option) }
                        )
                    }
                }
                OutlinedTextField(
                    value = customReason,
                    onValueChange = { customReason = it.take(120) },
                    label = { Text(strings.tr("Other reason (optional)", "अन्य कारण (वैकल्पिक)")) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = sawariTextFieldColors(focusedBorderColor = SawariCoral),
                    modifier = Modifier.fillMaxWidth().testTag("cancel_reason_custom_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmCancel(effectiveReason) },
                enabled = effectiveReason.isNotBlank() && !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = SawariCoral, contentColor = Color.White),
                modifier = Modifier.testTag("confirm_cancel_ride_reason_button")
            ) {
                Text(strings.tr("Confirm Cancel", "रद्द करने की पुष्टि करें"), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.tr("Keep Ride", "राइड जारी रखें"), color = TextSecondary)
            }
        }
    )
}

/**
 * Lightweight Live Pre-Set Ride Chat Dialog synced in real time via rides/{rideId}/messages.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RideQuickChatDialog(
    otherPartyName: String,
    currentRole: String, // "USER" or "CAPTAIN"
    messages: List<RideChatMessage>,
    onSendMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalSawariStrings.current
    val isHindi = strings.language == SawariLanguage.HINDI
    var draft by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val timeFmt = remember { SimpleDateFormat("hh:mm a", Locale.getDefault()) }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CharcoalSurface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.ChatBubble, contentDescription = null, tint = SawariAmber, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Column {
                        val fallbackOther = if (currentRole == "USER") {
                            strings.tr("Captain", "कैप्टन")
                        } else {
                            strings.tr("Passenger", "यात्री")
                        }
                        Text(
                            text = "${strings.tr("Ride Chat", "राइड चैट")} • ${otherPartyName.ifBlank { fallbackOther }}",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.tr("1-tap quick messages synced live", "1-टैप लाइव संदेश"),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = strings.tr("Close Chat", "चैट बंद करें"), tint = TextSecondary)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Message history list
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ObsidianBg,
                    border = BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 140.dp, max = 220.dp)
                ) {
                    if (messages.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = strings.tr(
                                    "Tap a quick message below to coordinate pickup.",
                                    "पिकअप के लिए नीचे दिए गए त्वरित संदेश पर टैप करें।"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(messages, key = { it.id.ifBlank { "${it.createdAt}_${it.text}" } }) { msg ->
                                val isMine = msg.senderRole.equals(currentRole, ignoreCase = true)
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(
                                            topStart = 12.dp,
                                            topEnd = 12.dp,
                                            bottomStart = if (isMine) 12.dp else 4.dp,
                                            bottomEnd = if (isMine) 4.dp else 12.dp
                                        ),
                                        color = if (isMine) SawariAmber else ElevatedCard,
                                        border = if (isMine) null else BorderStroke(1.dp, GlassBorder)
                                    ) {
                                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                            Text(
                                                text = msg.text,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = if (isMine) OnAmberText else TextPrimary,
                                                fontWeight = if (isMine) FontWeight.SemiBold else FontWeight.Normal
                                            )
                                            if (msg.createdAt > 0L) {
                                                Text(
                                                    text = timeFmt.format(Date(msg.createdAt)),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isMine) OnAmberText.copy(alpha = 0.72f) else TextSecondary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 1-tap quick preset messages
                Text(strings.tr("Quick Replies", "त्वरित संदेश"), style = MaterialTheme.typography.labelSmall, color = SawariAmberBright)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QUICK_RIDE_CHAT_PRESETS.forEachIndexed { idx, presetKey ->
                        val displayPreset = if (isHindi) QUICK_RIDE_CHAT_PRESETS_HI.getOrElse(idx) { presetKey } else presetKey
                        Surface(
                            onClick = { onSendMessage(displayPreset) },
                            shape = CircleShape,
                            color = SawariEmerald.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, SawariEmerald.copy(alpha = 0.55f)),
                            modifier = Modifier.testTag("quick_chat_${presetKey.lowercase().replace(" ", "_")}")
                        ) {
                            Text(
                                text = displayPreset,
                                style = MaterialTheme.typography.labelMedium,
                                color = SawariEmerald,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                // Optional custom short reply
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it.take(180) },
                        placeholder = { Text(strings.tr("Type a short message...", "संदेश लिखें...")) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = sawariTextFieldColors(focusedBorderColor = SawariAmberDark),
                        modifier = Modifier.weight(1f).testTag("ride_chat_input")
                    )
                    IconButton(
                        onClick = {
                            if (draft.isNotBlank()) {
                                onSendMessage(draft.trim())
                                draft = ""
                            }
                        },
                        enabled = draft.isNotBlank(),
                        modifier = Modifier
                            .size(48.dp)
                            .background(
                                if (draft.isNotBlank()) SawariAmber else ElevatedCard,
                                CircleShape
                            )
                            .testTag("ride_chat_send_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = strings.tr("Send Message", "संदेश भेजें"),
                            tint = if (draft.isNotBlank()) OnAmberText else TextSecondary
                        )
                    }
                }
            }
        },
        confirmButton = {
            OutlinedButton(onClick = onDismiss) {
                Text(strings.tr("Close", "बंद करें"), color = TextPrimary)
            }
        }
    )
}
