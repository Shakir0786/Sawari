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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.History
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
    WITHDRAWAL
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .then(if (!embedded) Modifier.statusBarsPadding().navigationBarsPadding() else Modifier)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = if (embedded) 16.dp else 20.dp, vertical = if (embedded) 14.dp else 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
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
                        style = MaterialTheme.typography.headlineSmall,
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

        // 1. TOP HERO CARD: Total Wallet Balance + Add Money (Left) & Withdrawal (Right)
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
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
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
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isNegativeBalance) SawariCoralSurface else SawariEmeraldSurface),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                tint = balanceAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = "Total Wallet Balance",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextSecondary,
                            fontWeight = FontWeight.Bold
                        )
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
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Text(
                    text = captain.formattedPromoWalletBalance,
                    style = MaterialTheme.typography.displayMedium,
                    color = balanceAccent,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.testTag("captain_promo_wallet_balance")
                )

                if (isNegativeBalance) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SawariCoralSurface,
                        border = BorderStroke(1.dp, SawariCoral.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("captain_negative_wallet_warning")
                    ) {
                        Text(
                            text = "Negative Balance Due: Add Money instantly via Razorpay to clear your negative balance (₹0 or positive) before going On-Duty.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SawariCoral,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                // Prominent Top Action Buttons: Add Money (Left) + Withdrawal (Right)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showAddMoneySheet = true },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        border = BorderStroke(1.5.dp, SawariAmber),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SawariAmberBright),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 52.dp)
                            .testTag("captain_wallet_add_money_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddCircle,
                            contentDescription = "Add Money",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = "Add Money",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Button(
                        onClick = { showWithdrawalSheet = true },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SawariEmerald,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 52.dp)
                            .testTag("captain_wallet_withdrawal_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalance,
                            contentDescription = "Withdrawal",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = "Withdrawal",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 2. TWO SELECTABLE HISTORY CARDS: Add Money History & Withdrawal History
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            WalletHistorySelectorCard(
                title = "Add Money History",
                count = addMoneyEntries.size,
                icon = Icons.Rounded.ArrowDownward,
                accentColor = SawariEmeraldBright,
                accentSurface = SawariEmeraldSurface,
                selected = selectedHistory == CaptainWalletHistorySection.ADD_MONEY,
                onClick = { selectedHistory = CaptainWalletHistorySection.ADD_MONEY },
                modifier = Modifier
                    .weight(1f)
                    .testTag("captain_wallet_add_money_history_card")
            )

            WalletHistorySelectorCard(
                title = "Withdrawal History",
                count = withdrawalTransactions.size,
                icon = Icons.Rounded.ArrowUpward,
                accentColor = SawariAmberBright,
                accentSurface = SawariAmberSurface,
                selected = selectedHistory == CaptainWalletHistorySection.WITHDRAWAL,
                onClick = { selectedHistory = CaptainWalletHistorySection.WITHDRAWAL },
                modifier = Modifier
                    .weight(1f)
                    .testTag("captain_wallet_withdrawal_history_card")
            )
        }

        // 3. FILTERED TRANSACTION HISTORY FOR THE CURRENTLY SELECTED CARD ONLY
        val isAddMoneyTab = selectedHistory == CaptainWalletHistorySection.ADD_MONEY
        val sectionTitle = if (isAddMoneyTab) {
            "Add Money History (${addMoneyEntries.size})"
        } else {
            "Withdrawal History (${withdrawalTransactions.size})"
        }
        val sectionAccent = if (isAddMoneyTab) SawariEmeraldBright else SawariAmberBright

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

        if (isAddMoneyTab) {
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
        } else {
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
        shape = RoundedCornerShape(18.dp),
        color = if (selected) accentSurface else CharcoalSurface,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) accentColor else GlassBorder
        ),
        shadowElevation = if (selected) 6.dp else 0.dp,
        modifier = modifier.defaultMinSize(minHeight = 104.dp)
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
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(if (selected) accentColor.copy(alpha = 0.2f) else ElevatedCard),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected) accentColor else TextSecondary,
                        modifier = Modifier.size(13.dp)
                    )
                }
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Selected",
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (selected) TextPrimary else TextSecondary,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$count ${if (count == 1) "record" else "records"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) accentColor else TextSecondary,
                    fontWeight = FontWeight.Bold
                )
            }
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
