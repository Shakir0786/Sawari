package Sawari.com.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import Sawari.com.model.MIN_CAPTAIN_WALLET_TOPUP_INR
import Sawari.com.model.SawariCaptain
import Sawari.com.ui.theme.CharcoalSurface
import Sawari.com.ui.theme.GlassBorder
import Sawari.com.ui.theme.OnAmberText
import Sawari.com.ui.theme.SawariAmber
import Sawari.com.ui.theme.SawariAmberBright
import Sawari.com.ui.theme.SawariAmberSurface
import Sawari.com.ui.theme.SawariCoral
import Sawari.com.ui.theme.SawariEmerald
import Sawari.com.ui.theme.SawariEmeraldBright
import Sawari.com.ui.theme.SawariEmeraldSurface
import Sawari.com.ui.theme.TextPrimary
import Sawari.com.ui.theme.TextSecondary
import Sawari.com.ui.i18n.LocalSawariStrings
import Sawari.com.ui.i18n.tr
import Sawari.com.ui.theme.sawariTextFieldColors

/**
 * Clean UPI Withdrawal modal bottom sheet opened from the Captain Wallet top Withdrawal button.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CaptainWithdrawalBottomSheet(
    captain: SawariCaptain,
    captainUpiId: String,
    onCaptainUpiIdChange: (String) -> Unit,
    withdrawAmountText: String,
    onWithdrawAmountTextChange: (String) -> Unit,
    minWithdrawal: Long,
    isBusy: Boolean,
    onSubmitWithdrawal: (String, Long) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalSawariStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val parsedAmount = withdrawAmountText.toLongOrNull() ?: 0L
    val isBelowMin = parsedAmount in 1L until minWithdrawal
    val exceedsBalance = parsedAmount > captain.promoWalletBalance
    val canSubmit = captainUpiId.trim().contains("@") &&
        captainUpiId.trim().length >= 5 &&
        parsedAmount >= minWithdrawal &&
        parsedAmount <= captain.promoWalletBalance &&
        !isBusy

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CharcoalSurface,
        modifier = Modifier.testTag("captain_withdrawal_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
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
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(SawariEmeraldSurface),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalance,
                            contentDescription = null,
                            tint = SawariEmerald,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = strings.tr("Withdraw to UPI", "UPI में निकासी करें"),
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "${strings.tr("Withdrawable Main Wallet", "निकासी योग्य मुख्य वॉलेट")}: ${captain.formattedPromoWalletBalance}",
                            style = MaterialTheme.typography.labelMedium,
                            color = SawariEmerald,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (captain.bonusWalletBalance > 0L) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SawariAmberSurface,
                    border = BorderStroke(1.dp, SawariAmber.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("withdrawal_bonus_non_withdrawable_notice")
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = SawariAmberBright,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = strings.tr(
                                "Bonus Wallet (${captain.formattedBonusWalletBalance}) is non-withdrawable and can only be used to buy Duty Passes.",
                                "बोनस वॉलेट (${captain.formattedBonusWalletBalance}) निकाला नहीं जा सकता और इसका उपयोग केवल ड्यूटी पास खरीदने के लिए किया जा सकता है।"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = SawariAmberBright,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            HorizontalDivider(color = GlassBorder)

            OutlinedTextField(
                value = captainUpiId,
                onValueChange = onCaptainUpiIdChange,
                label = { Text(strings.tr("Your UPI ID", "आपकी UPI आईडी")) },
                placeholder = { Text(strings.tr("e.g. name@ybl or 9876543210@paytm", "जैसे name@ybl या 9876543210@paytm")) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = sawariTextFieldColors(focusedBorderColor = SawariEmerald),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wallet_payout_upi_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = withdrawAmountText,
                    onValueChange = { onWithdrawAmountTextChange(it.filter { ch -> ch.isDigit() }.take(6)) },
                    label = { Text(strings.tr("Withdrawal Amount (₹)", "निकासी राशि (₹)")) },
                    placeholder = { Text("${strings.tr("Max", "अधिकतम")} ₹${captain.promoWalletBalance.coerceAtLeast(0L)}") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = sawariTextFieldColors(focusedBorderColor = SawariEmerald),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("wallet_payout_amount_input")
                )
                OutlinedButton(
                    onClick = { onWithdrawAmountTextChange(captain.promoWalletBalance.coerceAtLeast(0L).toString()) },
                    enabled = captain.promoWalletBalance > 0L,
                    border = BorderStroke(1.dp, SawariEmerald),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 54.dp)
                ) {
                    Text(strings.tr("Max", "अधिकतम"), color = SawariEmerald, fontWeight = FontWeight.Bold)
                }
            }

            Text(
                text = when {
                    exceedsBalance -> strings.tr(
                        "Amount exceeds available wallet balance (${captain.formattedPromoWalletBalance}).",
                        "राशि उपलब्ध वॉलेट बैलेंस (${captain.formattedPromoWalletBalance}) से अधिक है।"
                    )
                    isBelowMin -> strings.tr(
                        "Minimum withdrawal limit is ₹$minWithdrawal.",
                        "न्यूनतम निकासी सीमा ₹$minWithdrawal है।"
                    )
                    else -> strings.tr(
                        "Minimum withdrawal: ₹$minWithdrawal • Amount is sent directly to your UPI ID.",
                        "न्यूनतम निकासी: ₹$minWithdrawal • राशि सीधे आपकी UPI आईडी पर भेजी जाती है।"
                    )
                },
                style = MaterialTheme.typography.labelMedium,
                color = if (isBelowMin || exceedsBalance) SawariCoral else TextSecondary,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.testTag("wallet_min_withdrawal_note")
            )

            Button(
                onClick = { onSubmitWithdrawal(captainUpiId, parsedAmount) },
                enabled = canSubmit,
                colors = ButtonDefaults.buttonColors(
                    containerColor = SawariEmerald,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("wallet_request_payout_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onSecondary
                    )
                } else {
                    Text(
                        text = if (parsedAmount > 0L) {
                            strings.tr("Withdraw ₹$parsedAmount", "₹$parsedAmount निकालें")
                        } else {
                            strings.tr("Submit Withdrawal", "निकासी सबमिट करें")
                        },
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
        }
    }
}

/**
 * Automated Razorpay Add Money modal bottom sheet for Captain Wallet.
 * Instant automated wallet credit upon Razorpay Checkout success — no UTR, screenshot, or manual Admin approval required.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun CaptainAddMoneyBottomSheet(
    topUpAmountText: String,
    onTopUpAmountTextChange: (String) -> Unit,
    onPayWithRazorpay: (Long) -> Unit,
    isBusy: Boolean,
    onDismiss: () -> Unit
) {
    val strings = LocalSawariStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val quickTopUpAmounts = remember { listOf(200L, 300L, 500L, 1000L) }

    val parsedAmount = topUpAmountText.toLongOrNull() ?: 0L
    val isBelowMin = topUpAmountText.isNotEmpty() && parsedAmount < MIN_CAPTAIN_WALLET_TOPUP_INR
    val isAmountValid = parsedAmount in MIN_CAPTAIN_WALLET_TOPUP_INR..50_000L

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CharcoalSurface,
        modifier = Modifier.testTag("captain_add_money_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(SawariEmeraldSurface),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddCircle,
                        contentDescription = null,
                        tint = SawariEmeraldBright
                    )
                }
                Column {
                    Text(
                        text = strings.tr("Add Money via Razorpay", "रेज़रपे से पैसे जोड़ें"),
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = strings.tr(
                            "Instant credit • UPI, Cards & NetBanking • Min ₹$MIN_CAPTAIN_WALLET_TOPUP_INR",
                            "तुरंत क्रेडिट • UPI, कार्ड और नेटबैंकिंग • न्यूनतम ₹$MIN_CAPTAIN_WALLET_TOPUP_INR"
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                }
            }

            HorizontalDivider(color = GlassBorder)

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                quickTopUpAmounts.forEach { preset ->
                    FilterChip(
                        selected = parsedAmount == preset,
                        onClick = { onTopUpAmountTextChange(preset.toString()) },
                        label = { Text("₹$preset", fontWeight = FontWeight.Bold) },
                        modifier = Modifier.testTag("wallet_topup_chip_$preset")
                    )
                }
            }

            OutlinedTextField(
                value = topUpAmountText,
                onValueChange = { raw -> onTopUpAmountTextChange(raw.filter { it.isDigit() }.take(6)) },
                label = {
                    Text(
                        strings.tr(
                            "Top-Up Amount (Min ₹$MIN_CAPTAIN_WALLET_TOPUP_INR)",
                            "टॉप-अप राशि (न्यूनतम ₹$MIN_CAPTAIN_WALLET_TOPUP_INR)"
                        )
                    )
                },
                placeholder = {
                    Text(
                        strings.tr(
                            "Enter amount ≥ ₹$MIN_CAPTAIN_WALLET_TOPUP_INR",
                            "₹$MIN_CAPTAIN_WALLET_TOPUP_INR या अधिक राशि डालें"
                        )
                    )
                },
                prefix = { Text("₹ ", fontWeight = FontWeight.Bold, color = SawariEmeraldBright) },
                isError = isBelowMin,
                supportingText = {
                    if (isBelowMin) {
                        Text(
                            text = strings.tr(
                                "Minimum wallet top-up is ₹$MIN_CAPTAIN_WALLET_TOPUP_INR",
                                "न्यूनतम वॉलेट टॉप-अप ₹$MIN_CAPTAIN_WALLET_TOPUP_INR है"
                            ),
                            color = SawariCoral,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.testTag("wallet_topup_min_error")
                        )
                    } else {
                        Text(
                            text = strings.tr(
                                "Wallet updates automatically right after Razorpay payment succeeds.",
                                "रेज़रपे भुगतान सफल होते ही वॉलेट अपने आप अपडेट हो जाता है।"
                            ),
                            color = TextSecondary
                        )
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = sawariTextFieldColors(focusedBorderColor = SawariEmerald),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wallet_topup_amount_input")
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SawariEmeraldSurface,
                border = BorderStroke(1.dp, SawariEmerald.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = SawariEmeraldBright,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = strings.tr("Instant Automated Credit", "तुरंत ऑटोमैटिक क्रेडिट"),
                            style = MaterialTheme.typography.labelLarge,
                            color = SawariEmeraldBright,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = strings.tr(
                                "Secured by Razorpay Checkout. No screenshot upload or manual approval needed.",
                                "रेज़रपे चेकआउट द्वारा सुरक्षित। स्क्रीनशॉट या मैन्युअल स्वीकृति की आवश्यकता नहीं।"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = strings.tr("Razorpay Secured", "रेज़रपे सुरक्षित"),
                        tint = SawariEmeraldBright,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Button(
                onClick = { onPayWithRazorpay(parsedAmount) },
                enabled = isAmountValid && !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("wallet_topup_razorpay_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SawariAmber,
                    contentColor = OnAmberText
                )
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        color = OnAmberText,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Payments,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isAmountValid) {
                            strings.tr("Pay ₹$parsedAmount via Razorpay", "रेज़रपे से ₹$parsedAmount भुगतान करें")
                        } else {
                            strings.tr("Pay ₹$MIN_CAPTAIN_WALLET_TOPUP_INR+ via Razorpay", "रेज़रपे से ₹$MIN_CAPTAIN_WALLET_TOPUP_INR+ भुगतान करें")
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
        }
    }
}
