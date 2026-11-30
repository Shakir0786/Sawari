package Sawari.com.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import Sawari.com.model.ReferralSettings
import Sawari.com.model.SawariUser
import Sawari.com.model.UserWalletTransaction
import Sawari.com.model.formatWalletInr
import Sawari.com.ui.components.Sawari3DGlassCard
import Sawari.com.ui.i18n.LocalSawariStrings
import Sawari.com.ui.theme.CharcoalSurface
import Sawari.com.ui.theme.ElevatedCard
import Sawari.com.ui.theme.GlassBorder
import Sawari.com.ui.theme.ObsidianBg
import Sawari.com.ui.theme.SawariAmber
import Sawari.com.ui.theme.SawariAmberBright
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
                        contentDescription = "Locked Welcome Bonus",
                        tint = SawariAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Locked Welcome Bonus",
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
                text = "₹${user.lockedBonusBalance} Welcome Bonus Locked — Complete your 1st ride in $countdownLabel to unlock!",
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Usable Wallet Balance cannot draw from locked bonus until your 1st ride is completed before the timer expires.",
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
 * Usable INR balance, locked welcome bonus countdown, referral bonus info, and filterable ledger.
 */
@Composable
fun UserWalletTabContent(
    user: SawariUser,
    transactions: List<UserWalletTransaction>,
    referralSettings: ReferralSettings = ReferralSettings(),
    onWelcomeBonusExpired: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val fmt = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }
    var selectedFilter by remember { mutableStateOf(WalletLedgerFilter.ALL) }

    val totalCredits = remember(transactions) {
        transactions.filter { it.direction.equals("CREDIT", ignoreCase = true) }.sumOf { it.exactAmount }
    }
    val totalDebits = remember(transactions) {
        transactions.filter { it.direction.equals("DEBIT", ignoreCase = true) }.sumOf { it.exactAmount }
    }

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
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Usable Wallet Balance Hero Card
        Sawari3DGlassCard(highlighted = true, accentColor = SawariEmerald) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = null,
                        tint = SawariEmerald,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Usable Sawari Wallet Balance",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary
                    )
                }
                Text(
                    text = user.formattedWalletBalance,
                    style = MaterialTheme.typography.displaySmall,
                    color = SawariEmerald,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.testTag("user_usable_wallet_balance")
                )
                Text(
                    text = "Toggle 'Pay using Wallet' on the Book Ride screen to deduct directly from this balance. Instant auto-refund if cancelled before OTP.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                HorizontalDivider(color = GlassBorder, modifier = Modifier.padding(vertical = 4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    WalletMiniStat(
                        label = "Total Credited",
                        value = "+${formatWalletInr(totalCredits)}",
                        color = SawariEmerald,
                        modifier = Modifier.weight(1f)
                    )
                    WalletMiniStat(
                        label = "Total Spent",
                        value = "-${formatWalletInr(totalDebits)}",
                        color = SawariCoral,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Time-Limited Locked Welcome Bonus Card (strictly auto-hidden once unlocked or expired)
        LockedWelcomeBonusBannerCard(
            user = user,
            onExpired = onWelcomeBonusExpired
        )

        // Refer & Earn hint card (shown only when Passenger Refer & Earn is ON)
        if (referralSettings.passengerReferralEnabled) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CharcoalSurface,
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CardGiftcard,
                        contentDescription = null,
                        tint = SawariAmberBright,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Your Referral Mobile ID: ${user.phone}",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Share your 10-digit mobile number with friends signing up on Sawari to earn ₹${referralSettings.effectivePassengerRewardInr} Wallet Bonus when they finish their 1st ride.",
                            style = MaterialTheme.typography.labelSmall,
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
                text = "Wallet Transaction Ledger (${filteredTransactions.size})",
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
                label = { Text("All", fontWeight = FontWeight.Bold) },
                modifier = Modifier.testTag("wallet_filter_all")
            )
            FilterChip(
                selected = selectedFilter == WalletLedgerFilter.CREDITS,
                onClick = { selectedFilter = WalletLedgerFilter.CREDITS },
                label = { Text("Credits", fontWeight = FontWeight.Bold) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = SawariEmeraldSurface,
                    selectedLabelColor = SawariEmeraldBright
                ),
                modifier = Modifier.testTag("wallet_filter_credit")
            )
            FilterChip(
                selected = selectedFilter == WalletLedgerFilter.DEBITS,
                onClick = { selectedFilter = WalletLedgerFilter.DEBITS },
                label = { Text("Debits", fontWeight = FontWeight.Bold) },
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
                    text = "No wallet entries match this filter yet. Welcome bonuses, referral credits, ride payments, and refunds appear here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            filteredTransactions.forEach { tx ->
                val badgeColor = when {
                    tx.direction.equals("CREDIT", ignoreCase = true) -> SawariEmerald
                    tx.direction.equals("DEBIT", ignoreCase = true) -> SawariCoral
                    tx.direction.equals("LOCKED", ignoreCase = true) -> SawariAmber
                    else -> TextSecondary
                }
                val formattedAmount = formatWalletInr(tx.exactAmount)
                val amountPrefix = when (tx.direction.uppercase()) {
                    "CREDIT" -> "+$formattedAmount"
                    "DEBIT" -> "-$formattedAmount"
                    "LOCKED" -> formattedAmount
                    else -> formattedAmount
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CharcoalSurface,
                    border = BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wallet_tx_${tx.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = tx.title.ifBlank { "Wallet Transaction" },
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            if (tx.description.isNotBlank()) {
                                Text(
                                    text = tx.description,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = badgeColor.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        text = tx.direction.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = badgeColor,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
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
                        }
                        Spacer(Modifier.width(10.dp))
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
}

@Composable
private fun WalletMiniStat(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ElevatedCard,
        border = BorderStroke(1.dp, GlassBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = color,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
        }
    }
}

/**
 * Standalone wrapper preserved for deep-link / AppRole.USER_WALLET compatibility.
 */
@Composable
fun UserWalletScreen(
    user: SawariUser,
    transactions: List<UserWalletTransaction>,
    referralSettings: ReferralSettings = ReferralSettings(),
    onWelcomeBonusExpired: () -> Unit,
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
            referralSettings = referralSettings,
            onWelcomeBonusExpired = onWelcomeBonusExpired,
            modifier = Modifier.weight(1f)
        )
    }
}
