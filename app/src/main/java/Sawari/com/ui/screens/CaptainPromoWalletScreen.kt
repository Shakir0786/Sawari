package Sawari.com.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import Sawari.com.model.DutyPassPlan
import Sawari.com.model.OperationsSettings
import Sawari.com.model.PromoTransaction
import Sawari.com.model.SawariCaptain
import Sawari.com.model.WalletTopUpRequest
import Sawari.com.model.formatWalletInr
import Sawari.com.ui.components.Sawari3DGlassCard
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class CaptainWalletHistorySection {
    ADD_MONEY,
    WITHDRAWAL,
    BONUS_WALLET
}

private data class AddMoneyHistoryEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val amountDisplay: String,
    val status: String,
    val isFakeProof: Boolean = false,
    val rejectionReason: String = "",
    val createdAt: Long = 0L
)

@Composable
fun CaptainPromoWalletScreen(
    captain: SawariCaptain,
    dutyPassPlans: List<DutyPassPlan> = emptyList(),
    transactions: List<PromoTransaction>,
    topUpRequests: List<WalletTopUpRequest>,
    operationsSettings: OperationsSettings = OperationsSettings(),
    isBusy: Boolean,
    onPayTopUpWithRazorpay: (Long, () -> Unit) -> Unit,
    onBuyDutyPassFromWallet: (DutyPassPlan) -> Unit = {},
    onRequestPayout: (String, Long, () -> Unit) -> Unit,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit,
    embedded: Boolean = false
) {
    if (!embedded) {
        BackHandler(onBack = onBack)
    }

    @Suppress("UNUSED_EXPRESSION")
    dutyPassPlans
    @Suppress("UNUSED_EXPRESSION")
    onBuyDutyPassFromWallet
    @Suppress("UNUSED_EXPRESSION")
    onShowMessage

    val fmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    // Selected history card state (Add Money History vs Withdrawal History)
    var selectedHistory by remember { mutableStateOf(CaptainWalletHistorySection.ADD_MONEY) }

    // Modal bottom sheets for Razorpay Add Money and Withdrawal
    var showAddMoneySheet by remember { mutableStateOf(false) }
    var showWithdrawalSheet by remember { mutableStateOf(false) }

    // Add Money state
    var topUpAmountText by remember { mutableStateOf("200") }

    // Withdrawal form state
    var captainUpiId by remember { mutableStateOf("") }
    var withdrawAmountText by remember { mutableStateOf("") }
    val minWithdrawal = operationsSettings.minCaptainWithdrawalInr.coerceAtLeast(1L)

    // Deduplicated Add Money History (Razorpay instant credits + legacy records, no screenshots)
    val addMoneyEntries = remember(topUpRequests, transactions) {
        val reqIds = topUpRequests.map { it.id }.toSet()
        val reqUtrs = topUpRequests.mapNotNull { it.utrNumber.takeIf { s -> s.isNotBlank() } }.toSet()
        val fromRequests = topUpRequests.map { req ->
            val refLabel = when {
                req.utrNumber.startsWith("pay_", ignoreCase = true) -> "Razorpay ID: ${req.utrNumber}"
                req.utrNumber.isNotBlank() -> "Ref: ${req.utrNumber}"
                else -> "Razorpay Deposit"
            }
            AddMoneyHistoryEntry(
                id = "req_${req.id}",
                title = "Wallet Add Money",
                subtitle = refLabel,
                amountDisplay = "+₹${req.amount}",
                status = req.status,
                isFakeProof = req.isFakeProof,
                rejectionReason = req.rejectionReason,
                createdAt = req.createdAt
            )
        }
        val fromTx = transactions.filter { tx ->
            val typeUpper = tx.type.uppercase(Locale.ROOT)
            val descLower = tx.description.lowercase(Locale.ROOT)
            val isTopUpTx = typeUpper.contains("TOPUP") ||
                typeUpper.contains("TOP_UP") ||
                typeUpper.contains("ADD_MONEY") ||
                typeUpper.contains("DEPOSIT") ||
                (tx.direction.equals("CREDIT", ignoreCase = true) &&
                    (descLower.contains("top-up") || descLower.contains("top up") || descLower.contains("add money") || descLower.contains("deposit")))
            isTopUpTx && tx.id !in reqIds && tx.referenceId !in reqIds && tx.referenceId !in reqUtrs
        }.map { tx ->
            AddMoneyHistoryEntry(
                id = "tx_${tx.id}",
                title = tx.description.ifBlank { "Wallet Add Money" },
                subtitle = if (tx.referenceId.isNotBlank()) "ID: ${tx.referenceId}" else "Razorpay Credit",
                amountDisplay = "+${formatWalletInr(tx.exactAmount)}",
                status = tx.status,
                createdAt = tx.createdAt
            )
        }
        (fromRequests + fromTx).sortedByDescending { it.createdAt }
    }

    // Withdrawal History from Captain Wallet transactions
    val withdrawalTransactions = remember(transactions) {
        transactions.filter { tx ->
            val typeUpper = tx.type.uppercase(Locale.ROOT)
            val descLower = tx.description.lowercase(Locale.ROOT)
            typeUpper.contains("WITHDRAW") ||
                typeUpper.contains("PAYOUT") ||
                (tx.direction.equals("DEBIT", ignoreCase = true) &&
                    (descLower.contains("withdraw") || descLower.contains("payout")))
        }.sortedByDescending { it.createdAt }
    }

    // Bonus Wallet History (Referral Bonus credits + Duty Pass redemptions using Bonus Wallet)
    val bonusWalletTransactions = remember(transactions) {
        transactions.filter { tx ->
            val typeUpper = tx.type.uppercase(Locale.ROOT)
            val descLower = tx.description.lowercase(Locale.ROOT)
            typeUpper.contains("REFERRAL_BONUS") ||
                typeUpper.contains("BONUS") ||
                descLower.contains("bonus wallet") ||
                (typeUpper.contains("DUTY_PASS_REDEEM") && descLower.contains("bonus"))
        }.sortedByDescending { it.createdAt }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .then(if (!embedded) Modifier.statusBarsPadding().navigationBarsPadding() else Modifier)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = if (embedded) 14.dp else 18.dp, vertical = if (embedded) 10.dp else 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!embedded) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("promo_wallet_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Column {
                    Text(
                        text = "Captain Wallet",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Instant Razorpay top-up & UPI withdrawals",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
        }

        // 1. COMPACT MAIN WALLET CARD: Balance + Add Money (Left) & Withdrawal (Right)
        val isNegativeBalance = captain.hasNegativeWalletBalance
        val balanceAccent = if (isNegativeBalance) SawariCoral else SawariEmeraldBright
        Sawari3DGlassCard(
            highlighted = true,
            accentColor = if (isNegativeBalance) SawariCoral else SawariEmerald,
            modifier = Modifier.fillMaxWidth()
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isNegativeBalance) SawariCoralSurface else SawariEmeraldSurface),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                tint = balanceAccent,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = "Main Wallet",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = captain.formattedPromoWalletBalance,
                                style = MaterialTheme.typography.headlineSmall,
                                color = balanceAccent,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.testTag("captain_promo_wallet_balance")
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = SawariEmeraldSurface,
                        border = BorderStroke(1.dp, SawariEmerald.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "Razorpay Instant",
                            style = MaterialTheme.typography.labelSmall,
                            color = SawariEmeraldBright,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                if (isNegativeBalance) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SawariCoralSurface,
                        border = BorderStroke(1.dp, SawariCoral.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("captain_negative_wallet_warning")
                    ) {
                        Text(
                            text = "Negative Balance Due: Add Money via Razorpay to clear balance before going On-Duty.",
                            style = MaterialTheme.typography.labelSmall,
                            color = SawariCoral,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                // Action Buttons: Add Money (Left) + Withdrawal (Right)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showAddMoneySheet = true },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        border = BorderStroke(1.5.dp, SawariAmber),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SawariAmberBright),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("captain_wallet_add_money_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddCircle,
                            contentDescription = "Add Money",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Add Money",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Button(
                        onClick = { showWithdrawalSheet = true },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SawariEmerald,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("captain_wallet_withdrawal_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalance,
                            contentDescription = "Withdrawal",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Withdrawal",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 1B. COMPACT DEDICATED BONUS WALLET CARD (Non-Withdrawable • Duty Pass Only)
        Sawari3DGlassCard(
            highlighted = true,
            accentColor = SawariAmber,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("captain_bonus_wallet_card")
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
                            text = "Bonus Wallet",
                            style = MaterialTheme.typography.titleSmall,
                            color = SawariAmberBright,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Duty Pass only • Non-withdrawable",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(Modifier.width(8.dp))

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = captain.formattedBonusWalletBalance,
                        style = MaterialTheme.typography.titleLarge,
                        color = SawariAmberBright,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.testTag("captain_bonus_wallet_balance")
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
                                text = "No Withdraw",
                                style = MaterialTheme.typography.labelSmall,
                                color = SawariAmberBright,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        // 2. COMPACT SELECTABLE HISTORY TABS: Add Money, Withdrawal & Bonus Log
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WalletHistorySelectorCard(
                title = "Add Money",
                count = addMoneyEntries.size,
                icon = Icons.Rounded.ArrowDownward,
                accentColor = SawariEmeraldBright,
                accentSurface = SawariEmeraldSurface,
                selected = selectedHistory == CaptainWalletHistorySection.ADD_MONEY,
                onClick = { selectedHistory = CaptainWalletHistorySection.ADD_MONEY },
                modifier = Modifier.testTag("captain_wallet_add_money_history_card")
            )

            WalletHistorySelectorCard(
                title = "Withdrawal",
                count = withdrawalTransactions.size,
                icon = Icons.Rounded.ArrowUpward,
                accentColor = SawariAmberBright,
                accentSurface = SawariAmberSurface,
                selected = selectedHistory == CaptainWalletHistorySection.WITHDRAWAL,
                onClick = { selectedHistory = CaptainWalletHistorySection.WITHDRAWAL },
                modifier = Modifier.testTag("captain_wallet_withdrawal_history_card")
            )

            WalletHistorySelectorCard(
                title = "Bonus Log",
                count = bonusWalletTransactions.size,
                icon = Icons.Rounded.CardGiftcard,
                accentColor = SawariAmber,
                accentSurface = SawariAmberSurface,
                selected = selectedHistory == CaptainWalletHistorySection.BONUS_WALLET,
                onClick = { selectedHistory = CaptainWalletHistorySection.BONUS_WALLET },
                modifier = Modifier.testTag("captain_wallet_bonus_history_card")
            )
        }

        // 3. FILTERED TRANSACTION HISTORY FOR THE CURRENTLY SELECTED CARD ONLY
        val sectionTitle = when (selectedHistory) {
            CaptainWalletHistorySection.ADD_MONEY -> "Add Money History (${addMoneyEntries.size})"
            CaptainWalletHistorySection.WITHDRAWAL -> "Withdrawal History (${withdrawalTransactions.size})"
            CaptainWalletHistorySection.BONUS_WALLET -> "Bonus Wallet History (${bonusWalletTransactions.size})"
        }
        val sectionAccent = when (selectedHistory) {
            CaptainWalletHistorySection.ADD_MONEY -> SawariEmeraldBright
            CaptainWalletHistorySection.WITHDRAWAL -> SawariAmberBright
            CaptainWalletHistorySection.BONUS_WALLET -> SawariAmber
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.History,
                contentDescription = null,
                tint = sectionAccent,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = sectionTitle,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.testTag("captain_wallet_active_history_heading")
            )
        }

        if (selectedHistory == CaptainWalletHistorySection.ADD_MONEY) {
            if (addMoneyEntries.isEmpty()) {
                WalletHistoryEmptyCard(
                    title = "No Add Money History Yet",
                    subtitle = "Tap Add Money above to deposit funds instantly into your Captain Wallet via Razorpay.",
                    testTag = "captain_add_money_history_empty"
                )
            } else {
                addMoneyEntries.forEach { entry ->
                    val statusColor = when {
                        entry.isFakeProof || entry.status.equals("rejected", ignoreCase = true) -> SawariCoral
                        entry.status.equals("approved", ignoreCase = true) ||
                            entry.status.equals("completed", ignoreCase = true) ||
                            entry.status.equals("paid", ignoreCase = true) -> SawariEmeraldBright
                        else -> SawariAmberBright
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CharcoalSurface,
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("captain_add_money_item_${entry.id}")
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
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(SawariEmeraldSurface),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowDownward,
                                            contentDescription = null,
                                            tint = SawariEmeraldBright,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = entry.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = entry.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = entry.amountDisplay,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = SawariEmeraldBright,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = statusColor.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        text = if (entry.isFakeProof) "REJECTED" else entry.status.ifBlank { "COMPLETED" }.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = statusColor,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                    )
                                }
                                if (entry.createdAt > 0L) {
                                    Text(
                                        text = fmt.format(Date(entry.createdAt)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                            }

                            if (entry.status.equals("rejected", ignoreCase = true) && entry.rejectionReason.isNotBlank()) {
                                Text(
                                    text = "Reason: ${entry.rejectionReason}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SawariCoral,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        } else if (selectedHistory == CaptainWalletHistorySection.WITHDRAWAL) {
            if (withdrawalTransactions.isEmpty()) {
                WalletHistoryEmptyCard(
                    title = "No Withdrawal History Yet",
                    subtitle = "Tap Withdrawal above to transfer your Captain Wallet balance to your UPI ID.",
                    testTag = "captain_withdrawal_history_empty"
                )
            } else {
                withdrawalTransactions.forEach { tx ->
                    val statusColor = when (tx.status.lowercase(Locale.ROOT)) {
                        "paid", "completed", "approved" -> SawariEmeraldBright
                        "rejected", "failed" -> SawariCoral
                        else -> SawariAmberBright
                    }
                    val cleanDescription = tx.description
                        .replace("Weekly Payout Request", "Wallet Withdrawal", ignoreCase = true)
                        .ifBlank { "Wallet Withdrawal" }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CharcoalSurface,
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("captain_withdrawal_item_${tx.id}")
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
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(SawariAmberSurface),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowUpward,
                                            contentDescription = null,
                                            tint = SawariAmberBright,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Text(
                                        text = cleanDescription,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "-${formatWalletInr(tx.exactAmount)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = SawariCoral,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = statusColor.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        text = tx.status.ifBlank { "PENDING" }.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = statusColor,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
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
                    }
                }
            }
        } else {
            if (bonusWalletTransactions.isEmpty()) {
                WalletHistoryEmptyCard(
                    title = "No Bonus Wallet Activity Yet",
                    subtitle = "Referral rewards credit here after your referred Captain completes their 1st ride within 15 days. Use Bonus Wallet to buy Duty Passes.",
                    testTag = "captain_bonus_history_empty"
                )
            } else {
                bonusWalletTransactions.forEach { tx ->
                    val isCredit = tx.direction.equals("CREDIT", ignoreCase = true)
                    val amountColor = if (isCredit) SawariEmeraldBright else SawariAmberBright
                    val amountPrefix = if (isCredit) "+" else "-"
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CharcoalSurface,
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("captain_bonus_item_${tx.id}")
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
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(SawariAmberSurface),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CardGiftcard,
                                            contentDescription = null,
                                            tint = SawariAmberBright,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Text(
                                        text = tx.description.ifBlank { "Bonus Wallet Activity" },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "$amountPrefix${formatWalletInr(tx.exactAmount)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = amountColor,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = SawariAmberSurface,
                                    border = BorderStroke(1.dp, SawariAmber.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        text = if (isCredit) "BONUS CREDIT" else "DUTY PASS USED",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SawariAmberBright,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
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
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
    }

    // Withdrawal Modal Bottom Sheet
    if (showWithdrawalSheet) {
        CaptainWithdrawalBottomSheet(
            captain = captain,
            captainUpiId = captainUpiId,
            onCaptainUpiIdChange = { captainUpiId = it },
            withdrawAmountText = withdrawAmountText,
            onWithdrawAmountTextChange = { withdrawAmountText = it },
            minWithdrawal = minWithdrawal,
            isBusy = isBusy,
            onSubmitWithdrawal = { upi, amount ->
                onRequestPayout(upi, amount) {
                    withdrawAmountText = ""
                    showWithdrawalSheet = false
                    selectedHistory = CaptainWalletHistorySection.WITHDRAWAL
                }
            },
            onDismiss = { showWithdrawalSheet = false }
        )
    }

    // Automated Razorpay Add Money Modal Bottom Sheet
    if (showAddMoneySheet) {
        CaptainAddMoneyBottomSheet(
            topUpAmountText = topUpAmountText,
            onTopUpAmountTextChange = { topUpAmountText = it },
            onPayWithRazorpay = { amount ->
                showAddMoneySheet = false
                onPayTopUpWithRazorpay(amount) {
                    selectedHistory = CaptainWalletHistorySection.ADD_MONEY
                }
            },
            isBusy = isBusy,
            onDismiss = { showAddMoneySheet = false }
        )
    }
}

@Composable
private fun WalletHistorySelectorCard(
    title: String,
    count: Int,
    icon: ImageVector,
    accentColor: Color,
    accentSurface: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accentSurface else CharcoalSurface,
        border = BorderStroke(
            width = if (selected) 1.6.dp else 1.dp,
            color = if (selected) accentColor else GlassBorder
        ),
        shadowElevation = if (selected) 4.dp else 0.dp,
        modifier = modifier.defaultMinSize(minWidth = 82.dp, minHeight = 54.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(21.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (selected) accentColor.copy(alpha = 0.22f) else ElevatedCard),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected) accentColor else TextSecondary,
                        modifier = Modifier.size(12.dp)
                    )
                }
                Text(
                    text = "$count",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) accentColor else TextPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    softWrap = false
                )
            }

            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) TextPrimary else TextSecondary,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun WalletHistoryEmptyCard(
    title: String,
    subtitle: String,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = CharcoalSurface,
        border = BorderStroke(1.dp, GlassBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(ElevatedCard),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(26.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}
