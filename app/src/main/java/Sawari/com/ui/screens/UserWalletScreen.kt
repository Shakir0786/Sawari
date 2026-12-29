package Sawari.com.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import Sawari.com.model.AdMobInterfaceSettings
import Sawari.com.model.ReferralSettings
import Sawari.com.model.SawariUser
import Sawari.com.model.UserWalletTopUpRequest
import Sawari.com.model.UserWalletTransaction
import Sawari.com.model.formatWalletInr
import Sawari.com.ui.components.Sawari3DGlassCard
import Sawari.com.ui.components.SawariAdMobBannerCard
import Sawari.com.ui.i18n.LocalSawariStrings
import Sawari.com.ui.theme.CharcoalSurface
import Sawari.com.ui.theme.ElevatedCard
import Sawari.com.ui.theme.GlassBorder
import Sawari.com.ui.theme.ObsidianBg
import Sawari.com.ui.theme.SawariAmber
import Sawari.com.ui.theme.SawariAmberBright
import Sawari.com.ui.theme.SawariAmberSurface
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

private enum class WalletLedgerFilter {
    ALL,
    CREDITS,
    DEBITS
}

/**
 * Live 1-second countdown card for the User's Time-Limited Locked Welcome Bonus.
 * Renders NOTHING once the bonus is unlocked, 0, or expired (strict auto-expiry rule).
 */
@Composable
fun LockedWelcomeBonusBannerCard(
    user: SawariUser,
    onExpired: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (user.lockedBonusBalance <= 0L || user.hasCompletedFirstRide || user.lockedBonusExpiresAt <= 0L) {
        return
    }

    var nowMillis by remember(user.lockedBonusExpiresAt, user.lockedBonusBalance) {
        mutableLongStateOf(System.currentTimeMillis())
    }
    var expiryNotified by remember(user.lockedBonusExpiresAt, user.lockedBonusBalance) {
        mutableStateOf(false)
    }

    LaunchedEffect(user.lockedBonusExpiresAt, user.lockedBonusBalance, user.hasCompletedFirstRide) {
        while (true) {
            val current = System.currentTimeMillis()
            nowMillis = current
            if (current >= user.lockedBonusExpiresAt) {
                if (!expiryNotified) {
                    expiryNotified = true
                    onExpired()
                }
                break
            }
            delay(1000L)
        }
    }

    if (!user.hasActiveLockedBonus(nowMillis)) {
        return
    }

    val remainingMs = user.lockedBonusRemainingMs(nowMillis)
    val countdownLabel = formatWalletCountdown(remainingMs)
    val isHindi = LocalSawariStrings.current.language == Sawari.com.ui.i18n.SawariLanguage.HINDI

    Sawari3DGlassCard(
        highlighted = true,
        accentColor = SawariAmber,
        modifier = modifier
            .fillMaxWidth()
            .testTag("locked_welcome_bonus_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = if (isHindi) "लॉक्ड वेलकम बोनस" else "Locked Welcome Bonus",
                        tint = SawariAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isHindi) "लॉक्ड वेलकम बोनस" else "Locked Welcome Bonus",
                        style = MaterialTheme.typography.titleSmall,
                        color = SawariAmberBright,
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = SawariAmber.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, SawariAmber.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = SawariAmberBright,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = countdownLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = SawariAmberBright,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.testTag("locked_welcome_bonus_countdown")
                        )
                    }
                }
            }
            Text(
                text = if (isHindi) {
                    "₹${user.lockedBonusBalance} वेलकम बोनस लॉक है — इसे अनलॉक करने के लिए $countdownLabel के अंदर अपनी पहली सवारी पूरी करें!"
                } else {
                    "₹${user.lockedBonusBalance} Welcome Bonus Locked — Complete your 1st ride in $countdownLabel to unlock!"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = if (isHindi) {
                    "जब तक टाइमर खत्म होने से पहले आपकी पहली सवारी पूरी नहीं होती, लॉक्ड बोनस का उपयोग नहीं किया जा सकता।"
                } else {
                    "Usable Wallet Balance cannot draw from locked bonus until your 1st ride is completed before the timer expires."
                },
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }
    }
}

private fun formatWalletCountdown(remainingMs: Long): String {
    val totalSec = (remainingMs / 1000L).coerceAtLeast(0L)
    val days = totalSec / 86_400L
    val hours = (totalSec % 86_400L) / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return if (days > 0L) {
        String.format(Locale.US, "%dd %02dh %02dm %02ds", days, hours, mins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d:%02d", hours, mins, secs)
    }
}

/**
 * Passenger Wallet experience embedded inside the 4-tab Wallet tab:
 * Usable INR balance, instant Razorpay Add Money, locked welcome bonus countdown, referral bonus info, and filterable ledger.
 */
@Composable
fun UserWalletTabContent(
    user: SawariUser,
    transactions: List<UserWalletTransaction>,
    topUpRequests: List<UserWalletTopUpRequest> = emptyList(),
    referralSettings: ReferralSettings = ReferralSettings(),
    adMobSettings: AdMobInterfaceSettings? = null,
    isBusy: Boolean = false,
    onWelcomeBonusExpired: () -> Unit = {},
    onPayAddMoneyWithRazorpay: (amount: Long, onDone: () -> Unit) -> Unit = { _, _ -> },
    onShowMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    @Suppress("UNUSED_EXPRESSION")
    topUpRequests
    @Suppress("UNUSED_EXPRESSION")
    onShowMessage

    val isHindi = LocalSawariStrings.current.language == Sawari.com.ui.i18n.SawariLanguage.HINDI
    val fmt = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }
    var selectedFilter by remember { mutableStateOf(WalletLedgerFilter.ALL) }

    // Razorpay Add Money bottom sheet state
    var showAddMoneySheet by remember { mutableStateOf(false) }
    var addMoneyAmountInput by remember { mutableStateOf("200") }

    val filteredTransactions = remember(transactions, selectedFilter) {
        when (selectedFilter) {
            WalletLedgerFilter.ALL -> transactions
            WalletLedgerFilter.CREDITS -> transactions.filter { it.direction.equals("CREDIT", ignoreCase = true) }
            WalletLedgerFilter.DEBITS -> transactions.filter { it.direction.equals("DEBIT", ignoreCase = true) }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Compact Main Sawari Wallet Card + Instant Razorpay Add Money CTA
        Sawari3DGlassCard(highlighted = true, accentColor = SawariEmerald) {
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(SawariEmeraldSurface),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                tint = SawariEmeraldBright,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = if (isHindi) "मुख्य सवारी वॉलेट" else "Main Sawari Wallet",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = user.formattedWalletBalance,
                                style = MaterialTheme.typography.headlineSmall,
                                color = SawariEmeraldBright,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.testTag("user_usable_wallet_balance")
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = SawariEmeraldSurface,
                        border = BorderStroke(1.dp, SawariEmerald.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = if (isHindi) "रेज़रपे इंस्टेंट" else "Razorpay Instant",
                            style = MaterialTheme.typography.labelSmall,
                            color = SawariEmeraldBright,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Button(
                    onClick = { showAddMoneySheet = true },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SawariEmerald,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("user_wallet_add_money_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isHindi) "पैसे जोड़ें" else "Add Money",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        // Compact Dedicated Separate Bonus Wallet Card (Non-Withdrawable • Ride Booking Only)
        Sawari3DGlassCard(
            highlighted = true,
            accentColor = SawariAmber,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("user_bonus_wallet_card")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(SawariAmberSurface),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CardGiftcard,
                            contentDescription = "Bonus Wallet",
                            tint = SawariAmberBright,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (isHindi) "बोनस वॉलेट" else "Bonus Wallet",
                            style = MaterialTheme.typography.titleSmall,
                            color = SawariAmberBright,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = if (isHindi) "केवल राइड बुकिंग के लिए • निकासी नहीं" else "Ride booking only • Non-withdrawable",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }

                Spacer(Modifier.width(8.dp))

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = user.formattedBonusWalletBalance,
                        style = MaterialTheme.typography.titleLarge,
                        color = SawariAmberBright,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.testTag("user_bonus_wallet_balance")
                    )
                    Surface(
                        shape = CircleShape,
                        color = SawariAmberSurface,
                        border = BorderStroke(1.dp, SawariAmber.copy(alpha = 0.55f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = SawariAmberBright,
                                modifier = Modifier.size(10.dp)
                            )
                            Text(
                                text = if (isHindi) "निकासी नहीं" else "No Withdraw",
                                style = MaterialTheme.typography.labelSmall,
                                color = SawariAmberBright,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Firebase-Gated Wallet Banner Ad directly below Bonus Wallet card
        if (adMobSettings?.canShowWalletBanner == true) {
            SawariAdMobBannerCard(
                settings = adMobSettings,
                isEnabled = true,
                adUnitIdOverride = adMobSettings.effectiveWalletBannerAdUnitId,
                testTagPrefix = "user_wallet_admob_banner"
            )
        }

        // Time-Limited Locked Welcome Bonus Card (strictly auto-hidden once unlocked or expired)
        LockedWelcomeBonusBannerCard(
            user = user,
            onExpired = onWelcomeBonusExpired
        )

        // Refer & Earn hint card (shown only when Passenger Refer & Earn is ON)
        if (referralSettings.passengerReferralEnabled) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = CharcoalSurface,
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(SawariAmberSurface),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CardGiftcard,
                            contentDescription = null,
                            tint = SawariAmberBright,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = if (isHindi) "आपका रेफरल मोबाइल ID: ${user.phone}" else "Your Referral Mobile ID: ${user.phone}",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isHindi) {
                                "सवारी पर साइन अप करने वाले दोस्तों के साथ अपना 10-अंकों का मोबाइल नंबर शेयर करें और उनकी पहली सवारी पूरी होने पर ₹${referralSettings.effectivePassengerRewardInr} बोनस वॉलेट इनाम पाएं।"
                            } else {
                                "Share your 10-digit mobile number with friends signing up on Sawari to earn ₹${referralSettings.effectivePassengerRewardInr} Bonus Wallet reward when they finish their 1st ride."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        // Ledger Header + Filter Chips
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.History,
                contentDescription = null,
                tint = SawariEmerald,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (isHindi) {
                    "वॉलेट लेन-देन इतिहास (${filteredTransactions.size})"
                } else {
                    "Wallet Transaction Ledger (${filteredTransactions.size})"
                },
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedFilter == WalletLedgerFilter.ALL,
                onClick = { selectedFilter = WalletLedgerFilter.ALL },
                label = { Text(if (isHindi) "सभी" else "All", fontWeight = FontWeight.Bold) },
                modifier = Modifier.testTag("wallet_filter_all")
            )
            FilterChip(
                selected = selectedFilter == WalletLedgerFilter.CREDITS,
                onClick = { selectedFilter = WalletLedgerFilter.CREDITS },
                label = { Text(if (isHindi) "जमा (Credits)" else "Credits", fontWeight = FontWeight.Bold) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = SawariEmeraldSurface,
                    selectedLabelColor = SawariEmeraldBright
                ),
                modifier = Modifier.testTag("wallet_filter_credit")
            )
            FilterChip(
                selected = selectedFilter == WalletLedgerFilter.DEBITS,
                onClick = { selectedFilter = WalletLedgerFilter.DEBITS },
                label = { Text(if (isHindi) "कटे (Debits)" else "Debits", fontWeight = FontWeight.Bold) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = SawariCoralSurface,
                    selectedLabelColor = SawariCoral
                ),
                modifier = Modifier.testTag("wallet_filter_debit")
            )
        }

        if (filteredTransactions.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CharcoalSurface,
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wallet_ledger_empty")
            ) {
                Text(
                    text = if (isHindi) {
                        "इस फ़िल्टर में अभी कोई वॉलेट एंट्री नहीं है। रेज़रपे डिपॉजिट, वेलकम बोनस, रेफरल क्रेडिट और राइड पेमेंट यहाँ दिखेंगे।"
                    } else {
                        "No wallet entries match this filter yet. Razorpay deposits, welcome bonuses, referral credits, and ride payments appear here."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            filteredTransactions.forEach { tx ->
                val isCredit = tx.direction.equals("CREDIT", ignoreCase = true)
                val isDebit = tx.direction.equals("DEBIT", ignoreCase = true)
                val isLocked = tx.direction.equals("LOCKED", ignoreCase = true)
                val badgeColor = when {
                    isCredit -> SawariEmeraldBright
                    isDebit -> SawariCoral
                    isLocked -> SawariAmberBright
                    else -> TextSecondary
                }
                val badgeBg = when {
                    isCredit -> SawariEmeraldSurface
                    isDebit -> SawariCoralSurface
                    isLocked -> SawariAmberSurface
                    else -> ElevatedCard
                }
                val directionIcon = when {
                    isCredit -> Icons.Rounded.ArrowDownward
                    isDebit -> Icons.Rounded.ArrowUpward
                    else -> Icons.Rounded.Lock
                }
                val formattedAmount = formatWalletInr(tx.exactAmount)
                val amountPrefix = when (tx.direction.uppercase()) {
                    "CREDIT" -> "+$formattedAmount"
                    "DEBIT" -> "-$formattedAmount"
                    "LOCKED" -> formattedAmount
                    else -> formattedAmount
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CharcoalSurface,
                    border = BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wallet_tx_${tx.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(badgeBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = directionIcon,
                                contentDescription = tx.direction,
                                tint = badgeColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = tx.title.ifBlank { if (isHindi) "वॉलेट लेन-देन" else "Wallet Transaction" },
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            if (tx.description.isNotBlank()) {
                                Text(
                                    text = tx.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            if (tx.createdAt > 0L) {
                                Text(
                                    text = fmt.format(Date(tx.createdAt)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }
                        Text(
                            text = amountPrefix,
                            style = MaterialTheme.typography.titleMedium,
                            color = badgeColor,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
    }

    if (showAddMoneySheet) {
        UserWalletAddMoneySheet(
            amountInput = addMoneyAmountInput,
            isBusy = isBusy,
            onAmountChange = { addMoneyAmountInput = it },
            onPayWithRazorpay = { amount ->
                showAddMoneySheet = false
                onPayAddMoneyWithRazorpay(amount) {
                    selectedFilter = WalletLedgerFilter.ALL
                }
            },
            onDismiss = { showAddMoneySheet = false }
        )
    }
}

/**
 * Standalone wrapper preserved for deep-link / AppRole.USER_WALLET compatibility.
 */
@Composable
fun UserWalletScreen(
    user: SawariUser,
    transactions: List<UserWalletTransaction>,
    topUpRequests: List<UserWalletTopUpRequest> = emptyList(),
    referralSettings: ReferralSettings = ReferralSettings(),
    adMobSettings: AdMobInterfaceSettings? = null,
    isBusy: Boolean = false,
    onWelcomeBonusExpired: () -> Unit,
    onPayAddMoneyWithRazorpay: (amount: Long, onDone: () -> Unit) -> Unit = { _, _ -> },
    onShowMessage: (String) -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalSawariStrings.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("user_wallet_back_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back, tint = TextPrimary)
            }
            Column {
                Text(
                    text = strings.mySawariWallet,
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = strings.mySawariWalletSubtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
        }

        UserWalletTabContent(
            user = user,
            transactions = transactions,
            topUpRequests = topUpRequests,
            referralSettings = referralSettings,
            adMobSettings = adMobSettings,
            isBusy = isBusy,
            onWelcomeBonusExpired = onWelcomeBonusExpired,
            onPayAddMoneyWithRazorpay = onPayAddMoneyWithRazorpay,
            onShowMessage = onShowMessage,
            modifier = Modifier.weight(1f)
        )
    }
}
