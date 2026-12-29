package Sawari.com.ui.screens

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import Sawari.com.model.SAWARI_SUPPORT_EMAIL
import Sawari.com.model.SawariCaptain
import Sawari.com.model.SawariRide
import Sawari.com.model.SawariUser
import Sawari.com.model.SupportChatMessage
import Sawari.com.model.SupportComplaint
import Sawari.com.ui.components.Base64ImageThumbnail
import Sawari.com.ui.components.FullScreenBase64ViewerDialog
import Sawari.com.ui.components.Sawari3DGlassCard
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
import Sawari.com.ui.theme.SawariCoral
import Sawari.com.ui.theme.SawariEmerald
import Sawari.com.ui.theme.SubtleDivider
import Sawari.com.ui.theme.TextPrimary
import Sawari.com.ui.theme.TextSecondary
import Sawari.com.ui.theme.sawariTextFieldColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun playSoftSupportChime() {
    runCatching {
        val toneGen = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 55)
        toneGen.startTone(ToneGenerator.TONE_PROP_BEEP, 160)
    }
}

fun openSawariSupportEmail(context: Context, subject: String = "Sawari Support Request") {
    val mailIntent = Intent(Intent.ACTION_SENDTO).apply {
        data = Uri.parse("mailto:$SAWARI_SUPPORT_EMAIL")
        putExtra(Intent.EXTRA_EMAIL, arrayOf(SAWARI_SUPPORT_EMAIL))
        putExtra(Intent.EXTRA_SUBJECT, subject)
    }
    runCatching {
        context.startActivity(mailIntent)
    }.onFailure {
        Toast.makeText(
            context,
            "Email us at $SAWARI_SUPPORT_EMAIL",
            Toast.LENGTH_LONG
        ).show()
    }
}

fun formatDurationFromMs(durationMs: Long): String {
    if (durationMs <= 0L) return "0m"
    val days = durationMs / 86_400_000L
    val hours = (durationMs % 86_400_000L) / 3_600_000L
    val mins = (durationMs % 3_600_000L) / 60_000L
    return buildString {
        if (days > 0L) append("${days}d ")
        if (hours > 0L || days > 0L) append("${hours}h ")
        append("${mins}m")
    }.trim()
}

@Composable
fun SupportUnreadChimeEffect(unreadCount: Int) {
    var previousCount by remember { mutableIntStateOf(unreadCount) }
    LaunchedEffect(unreadCount) {
        if (unreadCount > previousCount) {
            playSoftSupportChime()
        }
        previousCount = unreadCount
    }
}

/**
 * Full-screen strict lock screen shown whenever a User or Captain has isSuspended == true
 * (and has no ongoing ride in progress). Completely blocks all booking/online/wallet/pass
 * features and leaves ONLY Admin Support / Ticket Chat accessible.
 */
@Composable
fun AccountSuspendedLockScreen(
    isCaptain: Boolean,
    accountName: String,
    suspendReason: String,
    pausedDutyPassRemainingMs: Long = 0L,
    complaints: List<SupportComplaint>,
    activeTicketId: String?,
    activeMessages: List<SupportChatMessage>,
    currentUid: String,
    isBusy: Boolean,
    onCompressUri: (Context, Uri, (String) -> Unit) -> Unit,
    onOpenTicket: (SupportComplaint) -> Unit,
    onCloseTicket: () -> Unit,
    onStartAppealChat: () -> Unit,
    onSendChatMessage: (String, String, String) -> Unit,
    onMarkRead: (String) -> Unit,
    onLogout: () -> Unit
) {
    val activeTicket = remember(complaints, activeTicketId) {
        complaints.firstOrNull { it.id == activeTicketId }
    }
    val totalUnread = remember(complaints, isCaptain) {
        complaints.sumOf { if (isCaptain) it.unreadForCaptain else it.unreadForUser }
    }
    SupportUnreadChimeEffect(unreadCount = totalUnread)

    if (activeTicket != null) {
        SupportTicketChatScreen(
            ticket = activeTicket,
            messages = activeMessages,
            isCaptain = isCaptain,
            currentUid = currentUid,
            currentName = accountName,
            isBusy = isBusy,
            onCompressUri = onCompressUri,
            onSendMessage = { text, imgB64 -> onSendChatMessage(activeTicket.id, text, imgB64) },
            onMarkRead = { onMarkRead(activeTicket.id) },
            onBack = onCloseTicket
        )
        return
    }

    val context = LocalContext.current
    val strings = LocalSawariStrings.current
    val fmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Sawari3DGlassCard(highlighted = true, accentColor = SawariCoral) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = SawariCoral.copy(alpha = 0.2f),
                    border = BorderStroke(1.5.dp, SawariCoral)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Block,
                        contentDescription = strings.tr("Suspended", "निलंबित"),
                        tint = SawariCoral,
                        modifier = Modifier
                            .padding(14.dp)
                            .size(40.dp)
                    )
                }
                Text(
                    text = strings.tr("Account Temporarily Suspended", "खाता अस्थायी रूप से निलंबित"),
                    style = MaterialTheme.typography.headlineSmall,
                    color = SawariCoral,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = if (isCaptain) {
                        strings.tr(
                            "Hi ${accountName.ifBlank { "Captain" }}, your Captain account is temporarily restricted. Going online, ride acceptance, wallet, and Duty Pass actions are locked until Admin reviews and unsuspends your account.",
                            "नमस्ते ${accountName.ifBlank { "कैप्टन" }}, आपका कैप्टन खाता अस्थायी रूप से प्रतिबंधित है। जब तक एडमिन समीक्षा करके खाता चालू नहीं करते, तब तक ऑनलाइन जाना, राइड लेना, वॉलेट और ड्यूटी पास लॉक रहेंगे।"
                        )
                    } else {
                        strings.tr(
                            "Hi ${accountName.ifBlank { "Rider" }}, your Sawari account is temporarily restricted. Ride booking and other app features are locked until Admin reviews and unsuspends your account.",
                            "नमस्ते ${accountName.ifBlank { "यात्री" }}, आपका सवारी खाता अस्थायी रूप से प्रतिबंधित है। एडमिन द्वारा समीक्षा होने तक राइड बुकिंग और अन्य सुविधाएं लॉक रहेंगी।"
                        )
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SawariCoral.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, SawariCoral.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = strings.tr("SUSPENSION REASON", "निलंबन का कारण"),
                            style = MaterialTheme.typography.labelSmall,
                            color = SawariCoral,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = suspendReason.ifBlank { strings.tr("Policy review by Sawari Admin.", "सवारी एडमिन द्वारा नीति समीक्षा।") },
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                if (isCaptain) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SawariAmber.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, SawariAmber.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("suspended_duty_pass_paused_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PauseCircle,
                                contentDescription = strings.tr("Duty Pass Paused", "ड्यूटी पास रुका हुआ"),
                                tint = SawariAmber,
                                modifier = Modifier.size(28.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.tr(
                                        "Duty Pass Paused (Remaining time saved)",
                                        "ड्यूटी पास रुका हुआ है (शेष समय सुरक्षित है)"
                                    ),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = SawariAmberBright,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (pausedDutyPassRemainingMs > 0L) {
                                        strings.tr(
                                            "Saved Pass Time: ${formatDurationFromMs(pausedDutyPassRemainingMs)} — countdown is frozen and will resume automatically when unsuspended.",
                                            "बचा हुआ पास समय: ${formatDurationFromMs(pausedDutyPassRemainingMs)} — टाइमर रुका है और खाता चालू होते ही फिर शुरू हो जाएगा।"
                                        )
                                    } else {
                                        strings.tr(
                                            "Your Duty Pass timer is frozen during suspension so no paid time is lost.",
                                            "निलंबन के दौरान आपका ड्यूटी पास टाइमर रुका हुआ है ताकि आपका कोई समय बर्बाद न हो।"
                                        )
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        // ONLY Admin Support / Ticket Chat is allowed while suspended
        Sawari3DGlassCard(highlighted = true, accentColor = SawariEmerald) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.SupportAgent,
                            contentDescription = null,
                            tint = SawariEmerald,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = strings.tr("Admin Support Chat (Available)", "एडमिन सपोर्ट चैट (उपलब्ध)"),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (totalUnread > 0) {
                        UnreadRedBadge(count = totalUnread)
                    }
                }
                Text(
                    text = strings.tr(
                        "Only Admin Support Chat is accessible while suspended. Message our team to explain your side or submit proof.",
                        "निलंबन के दौरान केवल एडमिन सपोर्ट चैट उपलब्ध है। अपना पक्ष रखने या प्रमाण भेजने के लिए हमारी टीम को संदेश भेजें।"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                Button(
                    onClick = onStartAppealChat,
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SawariEmerald,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("suspended_chat_admin_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onSecondary
                        )
                    } else {
                        Icon(Icons.Rounded.SupportAgent, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.tr("Chat with Admin Support", "एडमिन सपोर्ट से चैट करें"), fontWeight = FontWeight.Bold)
                    }
                }

                OutlinedButton(
                    onClick = {
                        val roleLabel = if (isCaptain) "Captain" else "Passenger"
                        openSawariSupportEmail(context, "Sawari Account Appeal ($roleLabel)")
                    },
                    border = BorderStroke(1.dp, SawariAmber.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("suspended_email_support_button")
                ) {
                    Icon(
                        Icons.Rounded.Email,
                        contentDescription = strings.tr("Email Support", "ईमेल सपोर्ट"),
                        tint = SawariAmberBright,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${strings.tr("Email", "ईमेल")}: $SAWARI_SUPPORT_EMAIL",
                        color = SawariAmberBright,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (complaints.isNotEmpty()) {
                    HorizontalDivider(color = SubtleDivider)
                    Text(
                        text = strings.tr(
                            "Your Active & Past Tickets (${complaints.size})",
                            "आपके सक्रिय और पुराने टिकट (${complaints.size})"
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = SawariAmberBright,
                        fontWeight = FontWeight.Bold
                    )
                    complaints.forEach { ticket ->
                        val unread = if (isCaptain) ticket.unreadForCaptain else ticket.unreadForUser
                        SupportTicketListItemCard(
                            ticket = ticket,
                            unreadCount = unread,
                            dateText = if (ticket.createdAt > 0L) fmt.format(Date(ticket.createdAt)) else "",
                            onClick = { onOpenTicket(ticket) }
                        )
                    }
                }
            }
        }

        OutlinedButton(
            onClick = onLogout,
            border = BorderStroke(1.dp, GlassBorder),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("suspended_logout_button")
        ) {
            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(strings.tr("Switch Account / Logout", "खाता बदलें / लॉगआउट"), color = TextSecondary)
        }
    }
}

/**
 * Full "Help & Support / My Tickets" screen for both Users and Captains.
 * Includes My Tickets list, Ride Complaint creator with duplicate prevention & snapshot,
 * and transitions directly into SupportTicketChatScreen when a ticket is opened.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SupportCenterScreen(
    isCaptain: Boolean,
    user: SawariUser? = null,
    captain: SawariCaptain? = null,
    pastRides: List<SawariRide>,
    preselectedRide: SawariRide?,
    complaints: List<SupportComplaint>,
    activeTicketId: String?,
    activeMessages: List<SupportChatMessage>,
    isBusy: Boolean,
    onCompressUri: (Context, Uri, (String) -> Unit) -> Unit,
    onSubmitComplaint: (SawariRide?, String, String, String) -> Unit,
    onOpenTicket: (SupportComplaint) -> Unit,
    onCloseTicket: () -> Unit,
    onSendChatMessage: (String, String, String) -> Unit,
    onMarkRead: (String) -> Unit,
    onClearPreselectedRide: () -> Unit,
    onBack: () -> Unit
) {
    val currentUid = if (isCaptain) captain?.userId.orEmpty() else user?.userId.orEmpty()
    val currentName = if (isCaptain) captain?.name.orEmpty() else user?.name.orEmpty()

    val activeTicket = remember(complaints, activeTicketId) {
        complaints.firstOrNull { it.id == activeTicketId }
    }
    val totalUnread = remember(complaints, isCaptain) {
        complaints.sumOf { if (isCaptain) it.unreadForCaptain else it.unreadForUser }
    }
    SupportUnreadChimeEffect(unreadCount = totalUnread)

    if (activeTicket != null) {
        SupportTicketChatScreen(
            ticket = activeTicket,
            messages = activeMessages,
            isCaptain = isCaptain,
            currentUid = currentUid,
            currentName = currentName,
            isBusy = isBusy,
            onCompressUri = onCompressUri,
            onSendMessage = { text, img -> onSendChatMessage(activeTicket.id, text, img) },
            onMarkRead = { onMarkRead(activeTicket.id) },
            onBack = onCloseTicket
        )
        return
    }

    BackHandler(onBack = onBack)

    val strings = LocalSawariStrings.current
    val isHindi = strings.language == SawariLanguage.HINDI
    var selectedTab by remember(preselectedRide?.id) {
        mutableIntStateOf(if (preselectedRide != null) 1 else 0)
    }
    var selectedRide by remember(preselectedRide?.id) { mutableStateOf(preselectedRide) }
    val reasons = remember(isCaptain, isHindi) {
        if (isCaptain) {
            if (isHindi) {
                listOf(
                    "यात्री ने पैसे देने से मना किया",
                    "यात्री का दुर्व्यवहार / गाली-गलौज",
                    "गलत पिकअप / यात्री नहीं आया",
                    "प्रोमो वॉलेट / भुगतान समस्या",
                    "ड्यूटी पास सक्रिय करने की समस्या",
                    "अन्य समस्या"
                )
            } else {
                listOf(
                    "Passenger Refused to Pay",
                    "Passenger Misbehavior / Abuse",
                    "Wrong Pickup / No-Show Dispute",
                    "Promo Wallet / Payout Issue",
                    "Duty Pass Activation Issue",
                    "Other Issue"
                )
            }
        } else {
            if (isHindi) {
                listOf(
                    "अधिक किराया वसूली / किराया विवाद",
                    "कैप्टन का असभ्य या असुरक्षित व्यवहार",
                    "गलत रास्ता लिया गया",
                    "कैप्टन ने राइड रद्द करने को कहा",
                    "वेटिंग शुल्क विवाद",
                    "वाहन में सामान छूट गया",
                    "अन्य समस्या"
                )
            } else {
                listOf(
                    "Overcharging / Fare Dispute",
                    "Rude or Unsafe Captain Behavior",
                    "Wrong Route Taken",
                    "Captain Asked to Cancel",
                    "Waiting Charge Dispute",
                    "Lost Item in Vehicle",
                    "Other Issue"
                )
            }
        }
    }
    var selectedReason by remember(reasons) { mutableStateOf(reasons.first()) }
    var description by remember { mutableStateOf("") }
    var proofBase64 by remember { mutableStateOf("") }
    var previewProof by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val proofPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onCompressUri(context, uri) { compressed ->
                proofBase64 = compressed
            }
        }
    }

    val fmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Surface(color = CharcoalSurface, border = BorderStroke(1.dp, GlassBorder)) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        onClearPreselectedRide()
                        onBack()
                    }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back, tint = TextPrimary)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.tr("Help & Support", "सहायता और सपोर्ट"),
                            style = MaterialTheme.typography.titleLarge,
                            color = SawariAmberBright,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isCaptain) {
                                strings.tr("Captain Support & Ride Complaints", "कैप्टन सपोर्ट और राइड शिकायतें")
                            } else {
                                strings.tr("Passenger Support & Ride Complaints", "यात्री सपोर्ट और राइड शिकायतें")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                    if (totalUnread > 0) {
                        UnreadRedBadge(count = totalUnread)
                    }
                }
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = CharcoalSurface,
                    contentColor = SawariAmber
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(strings.tr("My Tickets (${complaints.size})", "मेरे टिकट (${complaints.size})"), fontWeight = FontWeight.SemiBold)
                                if (totalUnread > 0) UnreadRedBadge(count = totalUnread)
                            }
                        },
                        modifier = Modifier.testTag("support_my_tickets_tab")
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text(strings.tr("Report Issue", "समस्या दर्ज करें"), fontWeight = FontWeight.SemiBold) },
                        modifier = Modifier.testTag("support_report_issue_tab")
                    )
                }
                Surface(
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, GlassBorder),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .height(48.dp)
                        .clickable {
                            val roleLabel = if (isCaptain) "Captain" else "Passenger"
                            openSawariSupportEmail(context, "Sawari $roleLabel Support")
                        }
                        .testTag("support_email_contact_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Email,
                            contentDescription = strings.tr("Email Support", "ईमेल सपोर्ट"),
                            tint = SawariAmberBright,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.tr("Email Support", "ईमेल सपोर्ट"),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                            Text(
                                text = SAWARI_SUPPORT_EMAIL,
                                style = MaterialTheme.typography.labelLarge,
                                color = SawariAmberBright,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        if (selectedTab == 0) {
            if (complaints.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Sawari3DGlassCard {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = SawariAmber, modifier = Modifier.size(44.dp))
                            Text(
                                strings.tr("No Support Tickets Yet", "अभी कोई सपोर्ट टिकट नहीं है"),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                strings.tr(
                                    "Need help with a ride, fare, or safety issue? Raise a complaint ticket and chat live with Sawari Admin.",
                                    "राइड, किराए या सुरक्षा से जुड़ी सहायता चाहिए? शिकायत टिकट बनाएं और सवारी एडमिन से लाइव चैट करें।"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Button(
                                onClick = { selectedTab = 1 },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SawariAmber,
                                    contentColor = OnAmberText
                                ),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text(strings.tr("Report an Issue", "समस्या दर्ज करें"), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(complaints, key = { it.id }) { ticket ->
                        val unread = if (isCaptain) ticket.unreadForCaptain else ticket.unreadForUser
                        SupportTicketListItemCard(
                            ticket = ticket,
                            unreadCount = unread,
                            dateText = if (ticket.createdAt > 0L) fmt.format(Date(ticket.createdAt)) else "",
                            onClick = { onOpenTicket(ticket) }
                        )
                    }
                }
            }
        } else {
            // Report Issue Composer
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Sawari3DGlassCard(highlighted = true, accentColor = SawariAmber) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = strings.tr(
                                "1. Select Disputed Ride (Snapshot Attached Automatically)",
                                "1. विवादित राइड चुनें (विवरण स्वतः जुड़ जाएगा)"
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            color = SawariAmberBright,
                            fontWeight = FontWeight.Bold
                        )
                        if (pastRides.isEmpty()) {
                            Text(
                                strings.tr(
                                    "No past rides found yet. You can still submit a General Support Ticket below.",
                                    "अभी कोई पुरानी राइड नहीं मिली। आप नीचे सामान्य सहायता टिकट दर्ज कर सकते हैं।"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = selectedRide == null,
                                    onClick = { selectedRide = null },
                                    label = { Text(strings.tr("General Support", "सामान्य सहायता")) }
                                )
                                pastRides.take(8).forEach { ride ->
                                    val isSel = selectedRide?.id == ride.id
                                    FilterChip(
                                        selected = isSel,
                                        onClick = { selectedRide = ride },
                                        label = {
                                            Text(
                                                "₹${ride.fareInr} • ${ride.dropAddress.take(18)}",
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    )
                                }
                            }
                        }

                        selectedRide?.let { r ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ElevatedCard,
                                border = BorderStroke(1.dp, SawariEmerald.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = strings.tr(
                                            "Attached Ride Snapshot (#${r.id.takeLast(6).uppercase()})",
                                            "संलग्न राइड विवरण (#${r.id.takeLast(6).uppercase()})"
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = SawariEmerald,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text("${r.pickupAddress} -> ${r.dropAddress}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                    Text(
                                        text = "${strings.tr("Paid", "भुगतान")}: ₹${r.fareInr} (${strings.tr("Total", "कुल")} ₹${r.totalRideFareInr}) • ${r.paymentMethod.ifBlank { "CASH" }}" +
                                            if (r.promoCode.isNotBlank()) " • ${strings.tr("Promo", "प्रोमो")}: ${r.promoCode}" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SawariAmberBright
                                    )
                                    Text(
                                        text = if (isCaptain) "${strings.tr("Passenger", "यात्री")}: ${r.passengerName} (${r.passengerPhone})"
                                        else "${strings.tr("Captain", "कैप्टन")}: ${r.captainName} (${r.captainVehicleNumber})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                Sawari3DGlassCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = strings.tr("2. Select Issue Reason", "2. समस्या का कारण चुनें"),
                            style = MaterialTheme.typography.titleSmall,
                            color = SawariAmberBright,
                            fontWeight = FontWeight.Bold
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            reasons.forEach { r ->
                                FilterChip(
                                    selected = selectedReason == r,
                                    onClick = { selectedReason = r },
                                    label = { Text(r) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it.take(600) },
                            label = { Text(strings.tr("Describe what happened", "क्या हुआ, विस्तार से लिखें")) },
                            placeholder = {
                                Text(
                                    strings.tr(
                                        "Share clear details so Admin can resolve this quickly...",
                                        "पूरी जानकारी लिखें ताकि एडमिन जल्दी समाधान कर सके..."
                                    )
                                )
                            },
                            minLines = 3,
                            maxLines = 5,
                            shape = RoundedCornerShape(14.dp),
                            colors = sawariTextFieldColors(focusedBorderColor = SawariAmber),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("support_description_input")
                        )

                        Text(
                            text = strings.tr("3. Optional Photo Proof (Compressed Base64)", "3. वैकल्पिक फ़ोटो प्रमाण (संपीड़ित)"),
                            style = MaterialTheme.typography.labelLarge,
                            color = TextSecondary
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    proofPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                border = BorderStroke(1.dp, SawariAmber),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("support_pick_proof_button")
                            ) {
                                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = SawariAmber, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (proofBase64.isBlank()) strings.tr("Attach Photo Proof", "फ़ोटो प्रमाण जोड़ें") else strings.tr("Change Proof", "फ़ोटो बदलें"),
                                    color = SawariAmber
                                )
                            }
                            if (proofBase64.isNotBlank()) {
                                Base64ImageThumbnail(
                                    base64 = proofBase64,
                                    contentDescription = strings.tr("Complaint Proof", "शिकायत प्रमाण"),
                                    onClick = { previewProof = true },
                                    modifier = Modifier.size(54.dp)
                                )
                                IconButton(onClick = { proofBase64 = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = strings.tr("Remove Proof", "फ़ोटो हटाएं"), tint = SawariCoral)
                                }
                            }
                        }

                        Button(
                            onClick = {
                                onSubmitComplaint(selectedRide, selectedReason, description, proofBase64)
                                description = ""
                                proofBase64 = ""
                            },
                            enabled = description.trim().isNotEmpty() && !isBusy,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SawariEmerald,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("support_submit_complaint_button")
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(
                                    Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onSecondary
                                )
                            } else {
                                Icon(Icons.Rounded.ReportProblem, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(strings.tr("Submit Complaint & Open Live Chat", "शिकायत दर्ज करें और लाइव चैट खोलें"), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    if (previewProof && proofBase64.isNotBlank()) {
        FullScreenBase64ViewerDialog(
            title = strings.tr("Complaint Photo Proof", "शिकायत फ़ोटो प्रमाण"),
            base64 = proofBase64,
            onDismiss = { previewProof = false }
        )
    }
}

@Composable
fun SupportTicketListItemCard(
    ticket: SupportComplaint,
    unreadCount: Int,
    dateText: String,
    onClick: () -> Unit
) {
    val strings = LocalSawariStrings.current
    Sawari3DGlassCard(
        highlighted = unreadCount > 0 || ticket.isOpen,
        accentColor = if (unreadCount > 0) SawariCoral else if (ticket.isOpen) SawariAmber else SawariEmerald
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(14.dp)
                .testTag("support_ticket_card_${ticket.id}"),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = ticket.ticketNumber,
                        style = MaterialTheme.typography.titleSmall,
                        color = SawariAmberBright,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Surface(
                        shape = CircleShape,
                        color = if (ticket.isOpen) SawariAmber.copy(alpha = 0.18f) else SawariEmerald.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, if (ticket.isOpen) SawariAmber else SawariEmerald)
                    ) {
                        Text(
                            text = if (ticket.isOpen) strings.tr("OPEN", "खुला") else strings.tr("RESOLVED", "समाधान हुआ"),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (ticket.isOpen) SawariAmberBright else SawariEmerald,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                if (unreadCount > 0) {
                    UnreadRedBadge(count = unreadCount)
                }
            }
            Text(
                text = ticket.reason.ifBlank { strings.tr("Support Request", "सहायता अनुरोध") },
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold
            )
            if (ticket.pickupAddress.isNotBlank()) {
                val routeText = if (ticket.dropAddress.isNotBlank()) {
                    "${ticket.pickupAddress} -> ${ticket.dropAddress}"
                } else {
                    ticket.pickupAddress
                }
                Text(
                    text = routeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (ticket.lastMessagePreview.isNotBlank()) {
                Text(
                    text = ticket.lastMessagePreview,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (dateText.isNotBlank()) {
                Text(dateText, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
        }
    }
}

/**
 * Live Support Ticket Chat Screen (used by both User and Captain, including from the Suspended Lock Screen).
 * Supports text + Base64 photo attachments, ride summary snapshot, and tap-to-zoom images.
 */
@Composable
fun SupportTicketChatScreen(
    ticket: SupportComplaint,
    messages: List<SupportChatMessage>,
    isCaptain: Boolean,
    currentUid: String,
    currentName: String,
    isBusy: Boolean,
    onCompressUri: (Context, Uri, (String) -> Unit) -> Unit,
    onSendMessage: (String, String) -> Unit,
    onMarkRead: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val strings = LocalSawariStrings.current
    var textInput by remember { mutableStateOf("") }
    var pendingImageBase64 by remember { mutableStateOf("") }
    var zoomImage by remember { mutableStateOf<Pair<String, String>?>(null) }
    val listState = rememberLazyListState()
    val timeFmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onCompressUri(context, uri) { b64 ->
                pendingImageBase64 = b64
            }
        }
    }

    LaunchedEffect(ticket.id, messages.size) {
        onMarkRead()
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Header
        Surface(color = CharcoalSurface, border = BorderStroke(1.dp, GlassBorder)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back, tint = TextPrimary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${ticket.ticketNumber} • ${strings.tr("Admin Support Chat", "एडमिन सपोर्ट चैट")}",
                        style = MaterialTheme.typography.titleMedium,
                        color = SawariAmberBright,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = ticket.reason.ifBlank { strings.tr("Support Inquiry", "सहायता पूछताछ") },
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = if (ticket.isOpen) SawariAmber.copy(alpha = 0.18f) else SawariEmerald.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, if (ticket.isOpen) SawariAmber else SawariEmerald)
                ) {
                    Text(
                        text = if (ticket.isOpen) strings.tr("OPEN", "खुला") else strings.tr("RESOLVED", "समाधान हुआ"),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (ticket.isOpen) SawariAmberBright else SawariEmerald,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Ride Summary Snapshot Card
        Surface(
            color = ElevatedCard,
            border = BorderStroke(1.dp, GlassBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (ticket.rideId == "ACCOUNT_SUPPORT" || ticket.rideId.isBlank()) {
                            strings.tr("Account Support Ticket", "खाता सहायता टिकट")
                        } else {
                            "${strings.tr("Ride", "राइड")} #${ticket.rideId.takeLast(6).uppercase()}"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = SawariEmerald,
                        fontWeight = FontWeight.Bold
                    )
                    if (ticket.rideDate > 0L) {
                        Text(
                            text = timeFmt.format(Date(ticket.rideDate)),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
                if (ticket.pickupAddress.isNotBlank()) {
                    val loc = if (ticket.dropAddress.isNotBlank()) "${ticket.pickupAddress} -> ${ticket.dropAddress}" else ticket.pickupAddress
                    Text(loc, style = MaterialTheme.typography.bodySmall, color = TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                if (ticket.totalFare > 0L || ticket.finalPaidFare > 0L) {
                    Text(
                        text = "${strings.tr("Paid", "भुगतान")}: ₹${ticket.finalPaidFare} (${strings.tr("Total", "कुल")} ₹${ticket.totalFare}) • ${ticket.paymentMethod.ifBlank { "CASH" }}" +
                            if (ticket.promoCodeUsed.isNotBlank()) " • ${strings.tr("Promo", "प्रोमो")}: ${ticket.promoCodeUsed}" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = SawariAmberBright
                    )
                }
                if (ticket.proofImageBase64.isNotBlank()) {
                    TextButton(
                        onClick = { zoomImage = "${strings.tr("Attached Proof", "संलग्न प्रमाण")} (${ticket.ticketNumber})" to ticket.proofImageBase64 },
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text(strings.tr("View Attached Initial Proof Image ->", "संलग्न प्रमाण फ़ोटो देखें ->"), color = SawariAmber, style = MaterialTheme.typography.labelSmall)
                    }
                }
                if (!ticket.isOpen) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SawariEmerald.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, SawariEmerald.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SawariEmerald, modifier = Modifier.size(16.dp))
                            Text(
                                text = "${strings.tr("Resolved", "समाधान हुआ")}: ${ticket.closingNote.ifBlank { strings.tr("Closed by Sawari Admin.", "सवारी एडमिन द्वारा बंद किया गया।") }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SawariEmerald,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // Messages Feed
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = strings.tr(
                                "No messages yet. Send a message or photo attachment to Sawari Admin below.",
                                "अभी कोई संदेश नहीं है। नीचे सवारी एडमिन को संदेश या फ़ोटो भेजें।"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            } else {
                items(messages, key = { it.id }) { msg ->
                    val expectedMineRole = if (isCaptain) "captain" else "user"
                    val isMine = msg.senderRole.equals(expectedMineRole, ignoreCase = true)
                    SupportChatBubble(
                        message = msg,
                        isMine = isMine,
                        timeText = if (msg.createdAt > 0L) timeFmt.format(Date(msg.createdAt)) else "",
                        onZoomImage = { b64 -> zoomImage = "${strings.tr("Chat Photo", "चैट फ़ोटो")} (${msg.senderName})" to b64 }
                    )
                }
            }
        }

        // Bottom Input Bar (with Photo Attachment + Send)
        if (ticket.isOpen) {
            Surface(color = CharcoalSurface, border = BorderStroke(1.dp, GlassBorder)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (pendingImageBase64.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Base64ImageThumbnail(
                                base64 = pendingImageBase64,
                                contentDescription = strings.tr("Pending Photo", "फ़ोटो तैयार"),
                                onClick = { zoomImage = strings.tr("Attachment Preview", "अटैचमेंट पूर्वावलोकन") to pendingImageBase64 },
                                modifier = Modifier.size(54.dp)
                            )
                            Text(strings.tr("Photo ready to send", "फ़ोटो भेजने के लिए तैयार"), style = MaterialTheme.typography.labelMedium, color = SawariEmerald, modifier = Modifier.weight(1f))
                            IconButton(onClick = { pendingImageBase64 = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = strings.tr("Remove Photo", "फ़ोटो हटाएं"), tint = SawariCoral)
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = {
                                imagePicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !isBusy,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("support_chat_attach_photo_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                contentDescription = strings.tr("Attach Photo", "फ़ोटो जोड़ें"),
                                tint = SawariAmber
                            )
                        }
                        OutlinedTextField(
                            value = textInput,
                            onValueChange = { textInput = it.take(500) },
                            placeholder = { Text(strings.tr("Message Sawari Admin...", "सवारी एडमिन को संदेश लिखें...")) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = sawariTextFieldColors(focusedBorderColor = SawariAmber),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("support_chat_text_input")
                        )
                        Button(
                            onClick = {
                                val t = textInput.trim()
                                val img = pendingImageBase64
                                if (t.isNotEmpty() || img.isNotEmpty()) {
                                    onSendMessage(t, img)
                                    textInput = ""
                                    pendingImageBase64 = ""
                                }
                            },
                            enabled = (textInput.isNotBlank() || pendingImageBase64.isNotBlank()) && !isBusy,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SawariEmerald,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            ),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp),
                            modifier = Modifier
                                .height(50.dp)
                                .testTag("support_chat_send_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = strings.tr("Send", "भेजें"), modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        } else {
            Surface(color = CharcoalSurface, border = BorderStroke(1.dp, GlassBorder), modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = strings.tr("This ticket has been resolved and chat is closed.", "यह टिकट हल हो चुका है और चैट बंद कर दी गई है।"),
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }
    }

    zoomImage?.let { (title, b64) ->
        FullScreenBase64ViewerDialog(title = title, base64 = b64, onDismiss = { zoomImage = null })
    }
}

@Composable
fun SupportChatBubble(
    message: SupportChatMessage,
    isMine: Boolean,
    timeText: String,
    onZoomImage: (String) -> Unit
) {
    val strings = LocalSawariStrings.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (isMine) SawariAmber.copy(alpha = 0.22f) else ElevatedCard,
            border = BorderStroke(1.dp, if (isMine) SawariAmber else GlassBorder),
            modifier = Modifier.fillMaxWidth(0.84f)
        ) {
            Column(
                modifier = Modifier.padding(11.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isMine) strings.tr("You", "आप") else "${message.senderName.ifBlank { message.senderRole.uppercase() }} (${message.senderRole.uppercase()})",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isMine) SawariAmberBright else SawariEmerald,
                        fontWeight = FontWeight.Bold
                    )
                    if (timeText.isNotBlank()) {
                        Text(timeText, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                }
                if (message.imageBase64.isNotBlank()) {
                    Base64ImageThumbnail(
                        base64 = message.imageBase64,
                        contentDescription = "Chat Attachment",
                        onClick = { onZoomImage(message.imageBase64) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                    )
                }
                if (message.text.isNotBlank()) {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                }
            }
        }
    }
}

@Composable
fun UnreadRedBadge(count: Int, modifier: Modifier = Modifier) {
    Surface(
        shape = CircleShape,
        color = SawariCoral,
        modifier = modifier
    ) {
        Text(
            text = if (count > 99) "99+" else count.toString(),
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}
