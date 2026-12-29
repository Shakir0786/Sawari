package Sawari.com.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import Sawari.com.model.MAX_USER_WALLET_TOPUP_INR
import Sawari.com.model.MIN_USER_WALLET_TOPUP_INR
import Sawari.com.ui.theme.CharcoalSurface
import Sawari.com.ui.theme.ElevatedCard
import Sawari.com.ui.theme.GlassBorder
import Sawari.com.ui.theme.SawariCoral
import Sawari.com.ui.theme.SawariEmerald
import Sawari.com.ui.theme.SawariEmeraldBright
import Sawari.com.ui.theme.SawariEmeraldSurface
import Sawari.com.ui.theme.TextPrimary
import Sawari.com.ui.theme.TextSecondary
import Sawari.com.ui.theme.sawariTextFieldColors

private val USER_WALLET_QUICK_AMOUNTS = listOf(50L, 100L, 200L, 500L, 1000L)

/**
 * Automated Razorpay Modal Bottom Sheet for Passenger / User Wallet Add Money:
 * Choose amount (₹50–₹10,000) and pay instantly via Razorpay Checkout (UPI, Cards, NetBanking).
 * Wallet credits automatically — zero screenshot upload or manual Admin approval required.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserWalletAddMoneySheet(
    amountInput: String,
    isBusy: Boolean,
    onAmountChange: (String) -> Unit,
    onPayWithRazorpay: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val isHindi = Sawari.com.ui.i18n.LocalSawariStrings.current.language == Sawari.com.ui.i18n.SawariLanguage.HINDI
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val parsedAmount = amountInput.filter { it.isDigit() }.toLongOrNull() ?: 0L
    val isValidAmount = parsedAmount in MIN_USER_WALLET_TOPUP_INR..MAX_USER_WALLET_TOPUP_INR
    val canProceed = isValidAmount && !isBusy

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CharcoalSurface,
        contentColor = TextPrimary,
        modifier = Modifier.testTag("user_add_money_bottom_sheet")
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
                            imageVector = Icons.Rounded.AccountBalanceWallet,
                            contentDescription = null,
                            tint = SawariEmeraldBright,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = if (isHindi) "रेज़रपे से पैसे जोड़ें" else "Add Money via Razorpay",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = if (isHindi) {
                                "तुरंत क्रेडिट • न्यूनतम ₹$MIN_USER_WALLET_TOPUP_INR • अधिकतम ₹$MAX_USER_WALLET_TOPUP_INR"
                            } else {
                                "Instant credit • Min ₹$MIN_USER_WALLET_TOPUP_INR • Max ₹$MAX_USER_WALLET_TOPUP_INR"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("user_add_money_close_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = TextSecondary)
                }
            }

            // Quick amount selector pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                USER_WALLET_QUICK_AMOUNTS.forEach { preset ->
                    val selected = parsedAmount == preset
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) SawariEmeraldSurface else ElevatedCard,
                        border = BorderStroke(
                            1.2.dp,
                            if (selected) SawariEmerald else GlassBorder
                        ),
                        modifier = Modifier
                            .clickable(enabled = !isBusy) { onAmountChange(preset.toString()) }
                            .testTag("user_add_money_preset_$preset")
                    ) {
                        Text(
                            text = "₹$preset",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) SawariEmeraldBright else TextPrimary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = amountInput,
                onValueChange = { raw -> onAmountChange(raw.filter { it.isDigit() }.take(5)) },
                label = { Text(if (isHindi) "राशि डालें (₹)" else "Enter Amount (₹)") },
                placeholder = { Text(if (isHindi) "जैसे 200" else "e.g. 200") },
                prefix = { Text("₹ ", fontWeight = FontWeight.Bold, color = SawariEmeraldBright) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = sawariTextFieldColors(
                    focusedBorderColor = SawariEmerald,
                    containerColor = ElevatedCard
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("user_add_money_amount_input")
            )

            if (amountInput.isNotBlank() && !isValidAmount) {
                Text(
                    text = if (parsedAmount < MIN_USER_WALLET_TOPUP_INR) {
                        if (isHindi) "न्यूनतम राशि ₹$MIN_USER_WALLET_TOPUP_INR है।" else "Minimum Add Money amount is ₹$MIN_USER_WALLET_TOPUP_INR."
                    } else {
                        if (isHindi) "अधिकतम राशि ₹$MAX_USER_WALLET_TOPUP_INR है।" else "Maximum Add Money amount is ₹$MAX_USER_WALLET_TOPUP_INR."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = SawariCoral,
                    fontWeight = FontWeight.SemiBold
                )
            }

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
                            text = if (isHindi) "तुरंत वॉलेट क्रेडिट" else "Instant Wallet Credit",
                            style = MaterialTheme.typography.labelLarge,
                            color = SawariEmeraldBright,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = if (isHindi) {
                                "रेज़रपे पर UPI, डेबिट/क्रेडिट कार्ड या नेटबैंकिंग से सुरक्षित भुगतान करें। बैलेंस तुरंत जुड़ जाएगा।"
                            } else {
                                "Pay securely via UPI, Debit/Credit Card, or NetBanking on Razorpay. Balance credits immediately."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = "Razorpay Secured",
                        tint = SawariEmeraldBright,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Button(
                onClick = { onPayWithRazorpay(parsedAmount) },
                enabled = canProceed,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SawariEmerald,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("user_add_money_pay_razorpay_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        color = Color.White,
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
                        text = if (isValidAmount) {
                            if (isHindi) "रेज़रपे से ₹$parsedAmount दें" else "Pay ₹$parsedAmount via Razorpay"
                        } else {
                            if (isHindi) "रेज़रपे से भुगतान करें" else "Pay via Razorpay"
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
