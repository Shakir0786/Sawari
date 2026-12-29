package Sawari.com.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import Sawari.com.model.CaptainDutyPassEntry
import Sawari.com.model.DutyPassPlan
import Sawari.com.model.GlobalFreePassCampaign
import Sawari.com.model.MIN_CAPTAIN_WALLET_TOPUP_INR
import Sawari.com.model.SawariCaptain
import Sawari.com.model.calculateBonusAndMainWalletDeduction
import Sawari.com.ui.components.Sawari3DGlassCard
import Sawari.com.ui.i18n.LocalSawariStrings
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
import Sawari.com.ui.theme.SawariCoral
import Sawari.com.ui.theme.SawariCoralSurface
import Sawari.com.ui.theme.SawariEmerald
import Sawari.com.ui.theme.SawariEmeraldBright
import Sawari.com.ui.theme.SawariEmeraldSurface
import Sawari.com.ui.theme.TextPrimary
import Sawari.com.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CaptainDutyPassScreen(
    captain: SawariCaptain,
    allPlans: List<DutyPassPlan>,
    globalFreePassCampaign: GlobalFreePassCampaign,
    isBusy: Boolean,
    onActivateFreeTrial: (DutyPassPlan) -> Unit,
    onActivatePassFromWallet: (DutyPassPlan) -> Unit,
    onAutoActivateQueuedPass: () -> Unit = {},
    onOpenPromoWallet: () -> Unit,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalSawariStrings.current

    val activePlans = remember(allPlans) { allPlans.filter { it.isActive } }
    var selectedPlanId by remember { mutableStateOf<String?>(null) }
    var pendingConfirmPlan by remember { mutableStateOf<DutyPassPlan?>(null) }

    LaunchedEffect(activePlans, captain.freeTrialUsed) {
        val currentValid = activePlans.firstOrNull {
            it.id == selectedPlanId && !(it.isFreeTrial && captain.freeTrialUsed)
        }
        if (currentValid == null) {
            selectedPlanId = activePlans.firstOrNull { !(it.isFreeTrial && captain.freeTrialUsed) }?.id
                ?: activePlans.firstOrNull()?.id
        }
    }

    val selectedPlan = activePlans.firstOrNull { it.id == selectedPlanId }

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    // Automatically activate the next queued standby pass as soon as the current active pass expires
    val needsAutoActivation = captain.needsQueuedPassAutoActivation(nowMillis)
    LaunchedEffect(
        captain.userId,
        captain.dutyPassExpiresAt,
        captain.activeDutyPass?.expiresAt,
        captain.queuedDutyPasses.size,
        captain.dutyPassPaused,
        needsAutoActivation
    ) {
        if (needsAutoActivation) {
            onAutoActivateQueuedPass()
        }
    }

    val hasValidPass = captain.hasValidDutyPass(nowMillis)
    val activePassEntry = remember(captain.activeDutyPass, captain.dutyPassExpiresAt, captain.dutyPassPaused, captain.dutyPassRemainingMs, nowMillis) {
        captain.effectiveActiveDutyPass(nowMillis)
    }
    val queuedPasses = remember(captain.queuedDutyPasses) { captain.sortedQueuedDutyPasses }
    val dateTimeFmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    val liveCountdownText = remember(
        captain.dutyPassExpiresAt,
        captain.activeDutyPass?.expiresAt,
        captain.dutyPassPaused,
        captain.dutyPassRemainingMs,
        nowMillis,
        strings.language
    ) {
        val diff = captain.effectiveDutyPassRemainingMs(nowMillis)
        if (captain.dutyPassPaused) {
            val d = diff / 86_400_000L
            val h = (diff % 86_400_000L) / 3_600_000L
            val m = (diff % 3_600_000L) / 60_000L
            strings.tr(
                "Paused by Admin (${d}d ${h}h ${m}m saved)",
                "एडमिन द्वारा रोका गया (${d}दि ${h}घं ${m}मि सुरक्षित)"
            )
        } else if (diff <= 0L) {
            strings.tr("No Active Duty Pass", "कोई सक्रिय ड्यूटी पास नहीं")
        } else {
            val d = diff / 86_400_000L
            val h = (diff % 86_400_000L) / 3_600_000L
            val m = (diff % 3_600_000L) / 60_000L
            val s = (diff % 60_000L) / 1000L
            if (d > 0L) {
                strings.tr("${d}d ${h}h ${m}m ${s}s", "${d}दि ${h}घं ${m}मि ${s}से")
            } else {
                strings.tr("${h}h ${m}m ${s}s", "${h}घं ${m}मि ${s}से")
            }
        }
    }

    val willQueueNewPurchase = hasValidPass || captain.dutyPassPaused

    // Confirmation dialog before any Duty Pass wallet deduction or free trial activation
    pendingConfirmPlan?.let { planToConfirm ->
        DutyPassPurchaseConfirmDialog(
            plan = planToConfirm,
            captain = captain,
            willBeQueued = willQueueNewPurchase,
            nextQueuePosition = queuedPasses.size + 1,
            isBusy = isBusy,
            onConfirm = {
                pendingConfirmPlan = null
                if (planToConfirm.isFreeTrial) {
                    onActivateFreeTrial(planToConfirm)
                } else {
                    onActivatePassFromWallet(planToConfirm)
                }
            },
            onDismiss = { pendingConfirmPlan = null }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("duty_pass_back_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back, tint = TextPrimary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.dutyPassTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = strings.dutyPassSubtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Compact Captain Wallet Balance Card at the top
        Sawari3DGlassCard(highlighted = true, accentColor = SawariEmerald) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalanceWallet,
                            contentDescription = null,
                            tint = SawariEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = strings.tr("Usable Balance", "उपयोग योग्य बैलेंस"),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary,
                            maxLines = 1
                        )
                    }
                    Text(
                        text = "₹${captain.totalDutyPassUsableBalance}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = SawariEmerald,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.testTag("duty_pass_wallet_balance")
                    )
                    Text(
                        text = strings.tr(
                            "Main: ₹${captain.promoWalletBalance} • Bonus: ₹${captain.bonusWalletBalance}",
                            "मुख्य: ₹${captain.promoWalletBalance} • बोनस: ₹${captain.bonusWalletBalance}"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = SawariAmberBright,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("duty_pass_bonus_wallet_balance")
                    )
                    Text(
                        text = strings.tr("Bonus Wallet auto-used first", "बोनस वॉलेट पहले ऑटो-उपयोग होगा"),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = onOpenPromoWallet,
                    colors = ButtonDefaults.buttonColors(containerColor = SawariAmber, contentColor = OnAmberText),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("duty_pass_open_promo_wallet")
                ) {
                    Icon(Icons.Rounded.AddCircle, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = strings.tr("Add Money", "पैसे जोड़ें"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        val isCampaignActive = globalFreePassCampaign.isCurrentlyActive(nowMillis)

        // Global Free Pass Campaign Override Banner
        if (isCampaignActive) {
            Sawari3DGlassCard(highlighted = true, accentColor = SawariEmerald) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Campaign, contentDescription = null, tint = SawariEmerald)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = globalFreePassCampaign.title.ifBlank {
                                strings.tr("Global Free Pass Campaign Active", "ग्लोबल फ्री पास अभियान सक्रिय")
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = SawariEmerald,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Text(
                        text = strings.tr(
                            "All Duty Pass pricing is overridden to ₹0 FREE! You can go Online directly on your Captain Dashboard without paying.",
                            "सभी ड्यूटी पास ₹0 मुफ़्त हैं! आप बिना भुगतान किए सीधे कैप्टन डैशबोर्ड पर ऑनलाइन जा सकते हैं।"
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                    if (globalFreePassCampaign.endTimeMillis > 0L) {
                        Text(
                            text = strings.tr(
                                "Valid until: ${dateTimeFmt.format(Date(globalFreePassCampaign.endTimeMillis))}",
                                "मान्य तिथि: ${dateTimeFmt.format(Date(globalFreePassCampaign.endTimeMillis))}"
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = SawariAmberBright
                        )
                    }
                }
            }
        }

        // Prominent Currently Active Duty Pass Card
        val heroAccent = when {
            captain.dutyPassPaused -> SawariAmber
            hasValidPass || isCampaignActive -> SawariEmerald
            else -> SawariCoral
        }
        Sawari3DGlassCard(
            highlighted = hasValidPass || isCampaignActive || captain.dutyPassPaused,
            accentColor = heroAccent,
            modifier = Modifier.testTag("active_duty_pass_hero_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = heroAccent.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, heroAccent.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = when {
                                    captain.dutyPassPaused -> Icons.Rounded.Lock
                                    hasValidPass || isCampaignActive -> Icons.Rounded.Verified
                                    else -> Icons.Rounded.Timer
                                },
                                contentDescription = null,
                                tint = heroAccent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = when {
                                    captain.dutyPassPaused -> strings.tr("PAUSED", "रोका गया")
                                    isCampaignActive -> strings.tr("FREE CAMPAIGN", "मुफ़्त अभियान")
                                    hasValidPass -> strings.tr("ACTIVE PASS", "सक्रिय पास")
                                    else -> strings.tr("NO ACTIVE PASS", "कोई पास नहीं")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = heroAccent,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    if (queuedPasses.isNotEmpty()) {
                        Surface(
                            shape = CircleShape,
                            color = SawariAmberSurface,
                            border = BorderStroke(1.dp, SawariAmber.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = strings.tr("+${queuedPasses.size} Standby", "+${queuedPasses.size} स्टैंडबाय"),
                                style = MaterialTheme.typography.labelSmall,
                                color = SawariAmberDark,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = when {
                            captain.dutyPassPaused -> activePassEntry?.planName ?: strings.tr("Duty Pass Paused", "ड्यूटी पास रोका गया")
                            isCampaignActive -> globalFreePassCampaign.title.ifBlank { strings.tr("Global Free Duty Pass", "ग्लोबल फ्री ड्यूटी पास") }
                            hasValidPass -> activePassEntry?.planName ?: strings.tr("Active Duty Pass", "सक्रिय ड्यूटी पास")
                            else -> strings.tr("Duty Pass Inactive", "ड्यूटी पास निष्क्रिय")
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.ExtraBold
                    )

                    Text(
                        text = if (isCampaignActive) {
                            strings.tr(
                                "Online mode unlocked for free during campaign",
                                "अभियान के दौरान ऑनलाइन मोड मुफ़्त उपलब्ध है"
                            )
                        } else if (hasValidPass) {
                            strings.tr("Time remaining: $liveCountdownText", "शेष समय: $liveCountdownText")
                        } else {
                            liveCountdownText
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = if (hasValidPass || isCampaignActive) SawariEmeraldBright else if (captain.dutyPassPaused) SawariAmberDark else SawariCoral,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (hasValidPass && activePassEntry != null) {
                    HorizontalDivider(color = GlassBorder)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = strings.tr("Expires On", "समाप्ति तिथि"),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                            Text(
                                text = dateTimeFmt.format(Date(activePassEntry.expiresAt)),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SawariEmeraldSurface,
                            border = BorderStroke(1.dp, SawariEmerald.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = activePassEntry.formattedDuration(),
                                style = MaterialTheme.typography.labelMedium,
                                color = SawariEmeraldBright,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }

        // Visible Queued / Standby Duty Passes Section
        if (queuedPasses.isNotEmpty()) {
            Sawari3DGlassCard(
                highlighted = true,
                accentColor = SawariAmber,
                modifier = Modifier.testTag("queued_duty_passes_section")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = SawariAmberDark,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = strings.tr(
                                        "Queued Standby Passes (${queuedPasses.size})",
                                        "कतार में स्टैंडबाय पास (${queuedPasses.size})"
                                    ),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = strings.tr(
                                        "Auto-activates automatically in order when your active pass expires",
                                        "सक्रिय पास समाप्त होते ही क्रम से अपने आप चालू हो जाता है"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }

                    queuedPasses.forEachIndexed { index, queuedPass ->
                        QueuedDutyPassCard(
                            pass = queuedPass,
                            position = index + 1,
                            dateTimeFmt = dateTimeFmt
                        )
                    }
                }
            }
        } else if (hasValidPass) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CharcoalSurface,
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("queued_duty_passes_empty_hint")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.HourglassTop,
                        contentDescription = null,
                        tint = SawariAmberDark,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = strings.tr(
                            "Standby Queue (0) • Buy another pass below to queue it in standby — it will auto-activate right when your current pass expires.",
                            "स्टैंडबाय कतार (0) • नीचे एक और पास खरीदकर स्टैंडबाय में जोड़ें — वर्तमान पास समाप्त होते ही यह अपने आप चालू होगा।"
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                }
            }
        }

        // Dynamic Pass Plans from appConfig/dutyPassPlans
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = if (willQueueNewPurchase) {
                    strings.tr("Queue Another Duty Pass", "एक और ड्यूटी पास कतार में जोड़ें")
                } else {
                    strings.tr("Choose a Duty Pass Plan", "ड्यूटी पास प्लान चुनें")
                },
                style = MaterialTheme.typography.titleMedium,
                color = SawariAmberBright,
                fontWeight = FontWeight.Bold
            )
            if (willQueueNewPurchase) {
                Text(
                    text = strings.tr(
                        "Your active pass stays untouched — new purchases join the Standby Queue.",
                        "आपका सक्रिय पास सुरक्षित रहेगा — नई खरीद स्टैंडबाय कतार में जुड़ेगी।"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
        }

        if (activePlans.isEmpty()) {
            Sawari3DGlassCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.LocalOffer, contentDescription = null, tint = SawariAmber, modifier = Modifier.size(34.dp))
                    Text(
                        text = strings.tr("No active Duty Pass plans right now.", "अभी कोई सक्रिय ड्यूटी पास प्लान उपलब्ध नहीं है।"),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = strings.tr(
                            "Please check back shortly or contact Sawari Admin to activate your pass.",
                            "कृपया थोड़ी देर बाद देखें या पास सक्रिय करने के लिए सवारी एडमिन से संपर्क करें।"
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        } else {
            activePlans.forEach { plan ->
                val isTrialDisabled = plan.isFreeTrial && captain.freeTrialUsed
                val isSelected = selectedPlan?.id == plan.id && !isTrialDisabled
                val accent = if (plan.isFreeTrial) SawariEmerald else SawariAmber

                Surface(
                    onClick = {
                        if (isTrialDisabled) {
                            onShowMessage(
                                strings.tr(
                                    "Your one-time Free Trial has already been claimed.",
                                    "आपका एक-बार का मुफ़्त ट्रायल पहले ही उपयोग हो चुका है।"
                                )
                            )
                        } else {
                            selectedPlanId = plan.id
                        }
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = if (isSelected) accent.copy(alpha = 0.16f) else CharcoalSurface,
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) accent else GlassBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("duty_pass_plan_${plan.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = plan.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isTrialDisabled) TextSecondary else TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                if (plan.offerBadgeText.isNotBlank()) {
                                    Surface(
                                        shape = CircleShape,
                                        color = accent.copy(alpha = 0.2f),
                                        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
                                    ) {
                                        Text(
                                            text = plan.offerBadgeText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accent,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = strings.tr("Validity: ${plan.formattedDuration()}", "वैधता: ${plan.formattedDuration()}"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                            if (isTrialDisabled) {
                                Text(
                                    text = strings.tr("One-time Free Trial already used", "एक-बार का मुफ़्त ट्रायल पहले ही उपयोग हो चुका है"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SawariCoral
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            val campaignFree = globalFreePassCampaign.isCurrentlyActive(nowMillis)
                            if (campaignFree && plan.activePrice > 0L) {
                                Text(
                                    text = "₹${plan.activePrice}",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        textDecoration = TextDecoration.LineThrough
                                    ),
                                    color = TextSecondary
                                )
                            } else if (plan.hasDiscount && plan.originalPrice > 0L) {
                                Text(
                                    text = "₹${plan.originalPrice}",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        textDecoration = TextDecoration.LineThrough
                                    ),
                                    color = TextSecondary
                                )
                            }
                            Text(
                                text = if (campaignFree || plan.isFreeTrial) strings.tr("FREE", "मुफ़्त") else "₹${plan.activePrice}",
                                style = MaterialTheme.typography.headlineSmall,
                                color = if (isTrialDisabled) TextSecondary else if (campaignFree) SawariEmerald else accent,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }

        // Selected Plan Activation Section (confirmation dialog required before deduction)
        if (selectedPlan != null) {
            val isTrialDisabled = selectedPlan.isFreeTrial && captain.freeTrialUsed

            if (selectedPlan.isFreeTrial) {
                Sawari3DGlassCard(highlighted = !isTrialDisabled, accentColor = SawariEmerald) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Verified, contentDescription = null, tint = SawariEmerald)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = strings.tr("Instant Free Trial Activation", "तुरंत मुफ़्त ट्रायल सक्रियण"),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = if (isTrialDisabled) {
                                strings.tr(
                                    "You have already claimed your one-time Free Trial pass. Choose a paid plan above to activate from your wallet.",
                                    "आप अपना एक-बार का मुफ़्त ट्रायल पास पहले ही क्लेम कर चुके हैं। वॉलेट से सक्रिय करने के लिए ऊपर कोई सशुल्क प्लान चुनें।"
                                )
                            } else if (willQueueNewPurchase) {
                                strings.tr(
                                    "Claim ${selectedPlan.name} (${selectedPlan.formattedDuration()}) at ₹0 — it will be queued on standby until your active pass expires.",
                                    "${selectedPlan.name} (${selectedPlan.formattedDuration()}) को ₹0 में क्लेम करें — आपका सक्रिय पास समाप्त होने तक यह स्टैंडबाय कतार में रहेगा।"
                                )
                            } else {
                                strings.tr(
                                    "Activate ${selectedPlan.name} (${selectedPlan.formattedDuration()}) immediately at ₹0 — one-time offer per Captain.",
                                    "${selectedPlan.name} (${selectedPlan.formattedDuration()}) को ₹0 में तुरंत सक्रिय करें — प्रति कैप्टन एक-बार का ऑफ़र।"
                                )
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Button(
                            onClick = { pendingConfirmPlan = selectedPlan },
                            enabled = !isTrialDisabled && !isBusy && !captain.dutyPassPaused,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("activate_free_trial_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SawariEmerald, contentColor = MaterialTheme.colorScheme.onSecondary)
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(Modifier.size(20.dp), color = MaterialTheme.colorScheme.onSecondary)
                            } else {
                                Text(
                                    text = when {
                                        isTrialDisabled -> strings.tr("Free Trial Already Used", "मुफ़्त ट्रायल पहले ही उपयोग हो चुका")
                                        willQueueNewPurchase -> strings.tr("Activate Pass • Queue Free Trial", "पास सक्रिय करें • मुफ़्त ट्रायल कतार में जोड़ें")
                                        else -> strings.tr("Activate Free Trial Now", "अभी मुफ़्त ट्रायल सक्रिय करें")
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            } else {
                val paymentSplit = calculateBonusAndMainWalletDeduction(
                    amountToDeductInr = selectedPlan.activePrice,
                    bonusWalletBalanceInr = captain.bonusWalletBalance,
                    mainWalletBalanceInr = captain.promoWalletBalance.coerceAtLeast(0L)
                )
                val hasEnoughBalance = paymentSplit.remainingShortfallInr == 0L
                val balanceAfter = (captain.totalDutyPassUsableBalance - selectedPlan.activePrice).coerceAtLeast(0L)

                Sawari3DGlassCard(
                    highlighted = true,
                    accentColor = if (hasEnoughBalance) SawariEmerald else SawariCoral
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (hasEnoughBalance) Icons.Rounded.Bolt else Icons.Rounded.Warning,
                                contentDescription = null,
                                tint = if (hasEnoughBalance) SawariEmerald else SawariCoral
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (willQueueNewPurchase) {
                                    strings.tr("Queue Standby Pass from Wallet", "वॉलेट से स्टैंडबाय पास कतार में जोड़ें")
                                } else {
                                    strings.tr("Instant Wallet Activation", "तुरंत वॉलेट सक्रियण")
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ElevatedCard,
                            border = BorderStroke(1.dp, GlassBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(strings.tr("Selected Plan", "चयनित प्लान"), style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                    Text(
                                        "${selectedPlan.name} (${selectedPlan.formattedDuration()})",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(strings.tr("Activation Mode", "सक्रियण मोड"), style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                    Text(
                                        if (willQueueNewPurchase) {
                                            strings.tr("Standby Queue (#${queuedPasses.size + 1})", "स्टैंडबाय कतार (#${queuedPasses.size + 1})")
                                        } else {
                                            strings.tr("Activates Immediately", "तुरंत सक्रिय होगा")
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (willQueueNewPurchase) SawariAmberDark else SawariEmerald,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(strings.tr("Plan Price", "प्लान मूल्य"), style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                    Text(
                                        "₹${selectedPlan.activePrice}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = SawariAmberBright,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(strings.tr("Bonus Wallet (Used First)", "बोनस वॉलेट (पहले उपयोग)"), style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                    Text(
                                        "₹${captain.bonusWalletBalance}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = SawariAmberBright,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(strings.tr("Main Captain Wallet", "मुख्य कैप्टन वॉलेट"), style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                    Text(
                                        "₹${captain.promoWalletBalance}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (hasEnoughBalance) SawariEmerald else SawariCoral,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                if (hasEnoughBalance) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(strings.tr("Deduction Split", "कटौती विवरण"), style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                                        Text(
                                            when {
                                                paymentSplit.bonusDeductedInr > 0L && paymentSplit.mainDeductedInr > 0L ->
                                                    strings.tr(
                                                        "Bonus ₹${paymentSplit.bonusDeductedInr} + Main ₹${paymentSplit.mainDeductedInr}",
                                                        "बोनस ₹${paymentSplit.bonusDeductedInr} + मुख्य ₹${paymentSplit.mainDeductedInr}"
                                                    )
                                                paymentSplit.bonusDeductedInr > 0L ->
                                                    strings.tr(
                                                        "Bonus Wallet ₹${paymentSplit.bonusDeductedInr}",
                                                        "बोनस वॉलेट ₹${paymentSplit.bonusDeductedInr}"
                                                    )
                                                else ->
                                                    strings.tr(
                                                        "Main Wallet ₹${paymentSplit.mainDeductedInr}",
                                                        "मुख्य वॉलेट ₹${paymentSplit.mainDeductedInr}"
                                                    )
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = SawariAmberBright,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(strings.tr("Total Balance After Deduction", "कटौती के बाद कुल शेष राशि"), style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                                        Text(
                                            "₹$balanceAfter",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = SawariEmerald,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        if (!hasEnoughBalance) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SawariCoral.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, SawariCoral.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("insufficient_wallet_banner")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = strings.tr(
                                            "Insufficient Wallet Balance — Please add minimum ₹$MIN_CAPTAIN_WALLET_TOPUP_INR to your Captain Wallet to buy a Duty Pass",
                                            "वॉलेट बैलेंस अपर्याप्त है — ड्यूटी पास खरीदने के लिए कृपया अपने कैप्टन वॉलेट में कम से कम ₹$MIN_CAPTAIN_WALLET_TOPUP_INR जोड़ें"
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = SawariCoral,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Button(
                                        onClick = onOpenPromoWallet,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = SawariAmber,
                                            contentColor = OnAmberText
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("duty_pass_add_money_button")
                                    ) {
                                        Icon(Icons.Rounded.AddCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            strings.tr(
                                                "Add Money (Min ₹$MIN_CAPTAIN_WALLET_TOPUP_INR)",
                                                "पैसे जोड़ें (न्यूनतम ₹$MIN_CAPTAIN_WALLET_TOPUP_INR)"
                                            ),
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = { pendingConfirmPlan = selectedPlan },
                            enabled = hasEnoughBalance && !isBusy && !captain.dutyPassPaused,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("activate_pass_from_wallet_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SawariEmerald,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            )
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(Modifier.size(20.dp), color = MaterialTheme.colorScheme.onSecondary)
                            } else {
                                Icon(
                                    imageVector = if (willQueueNewPurchase) Icons.Rounded.Schedule else Icons.Rounded.Bolt,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (willQueueNewPurchase) {
                                        strings.tr(
                                            "Activate Pass • Queue Next (₹${selectedPlan.activePrice})",
                                            "पास सक्रिय करें • अगला कतार में जोड़ें (₹${selectedPlan.activePrice})"
                                        )
                                    } else {
                                        strings.tr(
                                            "Activate Pass (₹${selectedPlan.activePrice})",
                                            "पास सक्रिय करें (₹${selectedPlan.activePrice})"
                                        )
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        if (hasEnoughBalance) {
                            Text(
                                text = if (willQueueNewPurchase) {
                                    strings.tr(
                                        "You'll review and confirm before ₹${selectedPlan.activePrice} is deducted.",
                                        "₹${selectedPlan.activePrice} कटने से पहले आप समीक्षा और पुष्टि कर पाएंगे।"
                                    )
                                } else {
                                    strings.tr(
                                        "Instant activation after confirmation — No Admin approval required.",
                                        "पुष्टि के बाद तुरंत सक्रियण — एडमिन अनुमोदन की आवश्यकता नहीं।"
                                    )
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = SawariEmerald
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QueuedDutyPassCard(
    pass: CaptainDutyPassEntry,
    position: Int,
    dateTimeFmt: SimpleDateFormat
) {
    val strings = LocalSawariStrings.current
    val isNextUp = position == 1
    val badgeAccent = if (isNextUp) SawariAmberDark else SawariBlue
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ElevatedCard,
        border = BorderStroke(
            width = if (isNextUp) 1.5.dp else 1.dp,
            color = if (isNextUp) SawariAmber.copy(alpha = 0.65f) else GlassBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("queued_duty_pass_item_${pass.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isNextUp) SawariAmberSurface else SawariBlue.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, badgeAccent.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = if (isNextUp) strings.tr("#1 NEXT UP", "#1 अगला तैयार") else strings.tr("#$position QUEUED", "#$position कतार में"),
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeAccent,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = SawariAmberSurface,
                    border = BorderStroke(1.dp, SawariAmber.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.HourglassTop,
                            contentDescription = null,
                            tint = SawariAmberDark,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = strings.tr("STANDBY", "स्टैंडबाय"),
                            style = MaterialTheme.typography.labelSmall,
                            color = SawariAmberDark,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = pass.planName.ifBlank { strings.tr("${pass.durationHours}h Duty Pass", "${pass.durationHours} घंटे ड्यूटी पास") },
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    val purchasedLabel = if (pass.purchasedAt > 0L) {
                        strings.tr("Purchased ${dateTimeFmt.format(Date(pass.purchasedAt))}", "खरीदा गया ${dateTimeFmt.format(Date(pass.purchasedAt))}")
                    } else {
                        strings.tr("Ready on Standby", "स्टैंडबाय पर तैयार")
                    }
                    Text(
                        text = "${pass.formattedDuration()} • $purchasedLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
                Text(
                    text = if (pass.priceInr > 0L) "₹${pass.priceInr}" else strings.tr("FREE", "मुफ़्त"),
                    style = MaterialTheme.typography.titleMedium,
                    color = SawariEmerald,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            if (isNextUp) {
                Text(
                    text = strings.tr(
                        "Automatically activates as soon as your currently active pass expires.",
                        "आपका वर्तमान सक्रिय पास समाप्त होते ही यह अपने आप सक्रिय हो जाएगा।"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = SawariEmeraldBright,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

/**
 * Shared confirmation modal required before any Duty Pass wallet deduction or free trial activation
 * so captains cannot trigger accidental pass purchases.
 */
@Composable
fun DutyPassPurchaseConfirmDialog(
    plan: DutyPassPlan,
    captain: SawariCaptain,
    willBeQueued: Boolean,
    nextQueuePosition: Int,
    isBusy: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalSawariStrings.current
    val deductionAmount = if (plan.isFreeTrial) 0L else plan.activePrice
    val paymentSplit = calculateBonusAndMainWalletDeduction(
        amountToDeductInr = deductionAmount,
        bonusWalletBalanceInr = captain.bonusWalletBalance,
        mainWalletBalanceInr = captain.promoWalletBalance.coerceAtLeast(0L)
    )
    val bonusAfter = (captain.bonusWalletBalance - paymentSplit.bonusDeductedInr).coerceAtLeast(0L)
    val mainAfter = (captain.promoWalletBalance - paymentSplit.mainDeductedInr)

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        containerColor = CharcoalSurface,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.testTag("duty_pass_confirm_dialog"),
        icon = {
            Icon(
                imageVector = if (willBeQueued) Icons.Rounded.Schedule else Icons.Rounded.Bolt,
                contentDescription = null,
                tint = if (willBeQueued) SawariAmber else SawariEmerald,
                modifier = Modifier.size(30.dp)
            )
        },
        title = {
            Text(
                text = when {
                    plan.isFreeTrial -> strings.tr("Confirm Free Trial Pass", "मुफ़्त ट्रायल पास की पुष्टि करें")
                    willBeQueued -> strings.tr("Confirm Standby Pass Purchase", "स्टैंडबाय पास खरीद की पुष्टि करें")
                    else -> strings.tr("Confirm Duty Pass Activation", "ड्यूटी पास सक्रियण की पुष्टि करें")
                },
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(strings.tr("Pass Plan", "पास प्लान"), style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Text(
                                text = plan.name,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(strings.tr("Validity", "वैधता"), style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Text(
                                text = plan.formattedDuration(),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(strings.tr("Wallet Deduction", "वॉलेट कटौती"), style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Text(
                                text = if (deductionAmount == 0L) strings.tr("₹0 (FREE)", "₹0 (मुफ़्त)") else "₹$deductionAmount",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (deductionAmount == 0L) SawariEmerald else SawariCoral,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        if (deductionAmount > 0L) {
                            HorizontalDivider(color = GlassBorder)
                            if (paymentSplit.bonusDeductedInr > 0L) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(strings.tr("From Bonus Wallet", "बोनस वॉलेट से"), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    Text(
                                        text = strings.tr("-₹${paymentSplit.bonusDeductedInr} (Left: ₹$bonusAfter)", "-₹${paymentSplit.bonusDeductedInr} (शेष: ₹$bonusAfter)"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SawariAmberBright,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            if (paymentSplit.mainDeductedInr > 0L) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(strings.tr("From Main Wallet", "मुख्य वॉलेट से"), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    Text(
                                        text = strings.tr("-₹${paymentSplit.mainDeductedInr} (Left: ₹$mainAfter)", "-₹${paymentSplit.mainDeductedInr} (शेष: ₹$mainAfter)"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SawariEmerald,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (willBeQueued) SawariAmberSurface else SawariEmeraldSurface,
                    border = BorderStroke(
                        1.dp,
                        if (willBeQueued) SawariAmber.copy(alpha = 0.55f) else SawariEmerald.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (willBeQueued) {
                            strings.tr(
                                "Standby Queue (#$nextQueuePosition): You already have an active pass. This pass will be queued in standby and activate automatically when your current pass expires.",
                                "स्टैंडबाय कतार (#$nextQueuePosition): आपके पास पहले से एक सक्रिय पास है। यह पास स्टैंडबाय में रहेगा और वर्तमान पास समाप्त होते ही अपने आप सक्रिय हो जाएगा।"
                            )
                        } else {
                            strings.tr(
                                "Instant Activation: This pass will become active immediately once confirmed.",
                                "तुरंत सक्रियण: पुष्टि होते ही यह पास तुरंत सक्रिय हो जाएगा।"
                            )
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                if (deductionAmount > 0L) {
                    Text(
                        text = strings.tr(
                            "Confirm to deduct ₹$deductionAmount from your Captain Wallet.",
                            "अपने कैप्टन वॉलेट से ₹$deductionAmount काटने की पुष्टि करें।"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = !isBusy,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SawariEmerald, contentColor = MaterialTheme.colorScheme.onSecondary),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("duty_pass_confirm_proceed_button")
            ) {
                Text(
                    text = when {
                        deductionAmount == 0L -> strings.tr("Confirm Activation", "सक्रियण की पुष्टि करें")
                        willBeQueued -> strings.tr("Confirm & Queue (₹$deductionAmount)", "पुष्टि करें और कतार में जोड़ें (₹$deductionAmount)")
                        else -> strings.tr("Confirm & Pay ₹$deductionAmount", "पुष्टि करें और ₹$deductionAmount भुगतान करें")
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                enabled = !isBusy,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("duty_pass_confirm_cancel_button")
            ) {
                Text(strings.cancel, color = TextPrimary, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}
