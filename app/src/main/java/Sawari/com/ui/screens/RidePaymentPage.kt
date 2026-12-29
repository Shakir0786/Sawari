package Sawari.com.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.KeyboardType
import Sawari.com.geo.BijnorGeoFence
import Sawari.com.model.BijnorLocation
import Sawari.com.model.BookingCategory
import Sawari.com.model.FareSettings
import Sawari.com.model.MAX_PASSENGER_TIP_INR
import Sawari.com.model.clampPassengerTipInr
import Sawari.com.model.OperationsSettings
import Sawari.com.model.SawariUser
import Sawari.com.model.UserPromo
import Sawari.com.model.calculateBonusAndMainWalletDeduction
import Sawari.com.model.calculateWalletPaymentSplit
import Sawari.com.ui.components.TransparentFareBreakdownCard
import Sawari.com.ui.theme.sawariTextFieldColors
import Sawari.com.ui.i18n.LocalSawariStrings
import Sawari.com.ui.i18n.SawariLanguage
import Sawari.com.ui.i18n.localizedName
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
import Sawari.com.ui.theme.SawariCoral
import Sawari.com.ui.theme.SawariEmerald
import Sawari.com.ui.theme.SawariEmeraldBright
import Sawari.com.ui.theme.SawariEmeraldSurface
import Sawari.com.ui.theme.SubtleDivider
import Sawari.com.ui.theme.TextPrimary
import Sawari.com.ui.theme.TextSecondary

/**
 * Dedicated Ride Payment & Confirmation page opened after selecting a vehicle and tapping "Book Now".
 * Houses Promo Code entry/selection, Wallet payment toggle, fare summary, and the final confirm booking CTA.
 */
@Composable
fun RidePaymentPage(
    user: SawariUser,
    pickupLocation: BijnorLocation,
    dropLocation: BijnorLocation,
    distanceKm: Double,
    selectedBookingCategory: BookingCategory,
    selectedSeatsCount: Int,
    fareSettings: FareSettings,
    operationsSettings: OperationsSettings,
    userPromos: List<UserPromo>,
    selectedPromo: UserPromo?,
    promoCodeInput: String,
    useWallet: Boolean,
    selectedExtraTipInr: Long = 0L,
    isBusy: Boolean,
    onPromoCodeInputChange: (String) -> Unit,
    onSelectPromo: (UserPromo, Long?) -> Unit,
    onApplyPromoCode: (String, Long?) -> Unit,
    onClearPromo: () -> Unit,
    onToggleUseWallet: (Boolean) -> Unit,
    onExtraTipChange: (Long) -> Unit = {},
    onConfirmBookRide: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val userStrings = LocalSawariStrings.current
    val livePlatformFeeInr = operationsSettings.effectivePlatformFeeInr
    val effectiveSeats = if (selectedBookingCategory.isSharing) {
        selectedSeatsCount.coerceIn(1, selectedBookingCategory.maxSeats)
    } else 1
    val safeExtraTipInr = clampPassengerTipInr(selectedExtraTipInr)

    val originalFare = remember(selectedBookingCategory, distanceKm, effectiveSeats, fareSettings) {
        BijnorGeoFence.calculateSlabFareInr(
            category = selectedBookingCategory,
            distanceKm = distanceKm,
            seatsCount = effectiveSeats,
            fareSettings = fareSettings
        )
    }
    val appliedDiscount = remember(originalFare, selectedPromo) {
        selectedPromo?.calculateDiscount(originalFare) ?: 0L
    }
    val finalPayableFare = (originalFare - appliedDiscount).coerceAtLeast(0L) + livePlatformFeeInr + safeExtraTipInr
    val totalUsableWallet = user.totalRideUsableWalletBalance
    val walletSplit = remember(finalPayableFare, totalUsableWallet, useWallet) {
        calculateWalletPaymentSplit(
            payableFareInr = finalPayableFare,
            usableWalletBalanceInr = totalUsableWallet,
            useWallet = useWallet
        )
    }
    val walletPaidInr = walletSplit.first
    val cashToPayInr = walletSplit.second
    val bonusMainBreakdown = remember(walletPaidInr, user.bonusWalletBalance, user.walletBalance) {
        calculateBonusAndMainWalletDeduction(
            amountToDeductInr = walletPaidInr,
            bonusWalletBalanceInr = user.bonusWalletBalance,
            mainWalletBalanceInr = user.walletBalance
        )
    }
    val activePromos = remember(userPromos) { userPromos.filter { it.isActive } }

    val detailedFareBreakdown = remember(
        selectedBookingCategory,
        distanceKm,
        effectiveSeats,
        fareSettings,
        livePlatformFeeInr,
        appliedDiscount,
        safeExtraTipInr
    ) {
        BijnorGeoFence.calculateDetailedSlabFare(
            category = selectedBookingCategory,
            distanceKm = distanceKm,
            seatsCount = effectiveSeats,
            fareSettings = fareSettings,
            waitingChargeInr = 0L,
            platformFeeInr = livePlatformFeeInr,
            discountInr = appliedDiscount,
            extraTipInr = safeExtraTipInr
        )
    }

    val cleanPickup = remember(pickupLocation) {
        BijnorGeoFence.sanitizeLocationLabel(
            rawLabel = pickupLocation.displayName,
            lat = pickupLocation.lat,
            lng = pickupLocation.lng,
            isPickup = true
        )
    }
    val cleanDrop = remember(dropLocation) {
        BijnorGeoFence.sanitizeLocationLabel(
            rawLabel = dropLocation.displayName,
            lat = dropLocation.lat,
            lng = dropLocation.lng,
            isPickup = false
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .testTag("ride_payment_page")
    ) {
        // Payment Page Header Bar
        Surface(
            color = CharcoalSurface,
            border = BorderStroke(1.dp, GlassBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("ride_payment_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = userStrings.back,
                        tint = TextPrimary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = userStrings.tr("Payment", "भुगतान"),
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = buildString {
                            append(selectedBookingCategory.localizedName(userStrings.language))
                            if (selectedBookingCategory.isSharing) {
                                append(" • $effectiveSeats ${userStrings.seatsLabel}")
                            }
                            append(" • $distanceKm km")
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = SawariEmeraldBright,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = SawariAmberSurface,
                    border = BorderStroke(1.dp, SawariAmber.copy(alpha = 0.55f)),
                    modifier = Modifier.padding(end = 8.dp)
                ) {
                    Text(
                        text = "₹$finalPayableFare",
                        style = MaterialTheme.typography.titleMedium,
                        color = SawariAmberBright,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Scrollable Payment Content (Route Summary + Promo Code + Wallet Selection + Fare Summary)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Visual Pickup -> Drop Route Card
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
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(SawariEmerald)
                        )
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .height(26.dp)
                                .background(SubtleDivider)
                        )
                        Box(
                            modifier = Modifier
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(SawariAmber)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = userStrings.tr("PICKUP", "पिकअप"),
                                style = MaterialTheme.typography.labelSmall,
                                color = SawariEmeraldBright,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = cleanPickup,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = userStrings.tr("DROP", "ड्रॉप"),
                                style = MaterialTheme.typography.labelSmall,
                                color = SawariAmberBright,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = cleanDrop,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 1. Promo Code Section
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = CharcoalSurface,
                border = BorderStroke(1.1.dp, if (appliedDiscount > 0L) SawariEmerald else GlassBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ride_payment_promo_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (appliedDiscount > 0L) SawariEmeraldSurface else SawariAmberSurface),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalOffer,
                                    contentDescription = null,
                                    tint = if (appliedDiscount > 0L) SawariEmeraldBright else SawariAmberBright,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = userStrings.offersAndPromoCodes,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (selectedPromo != null) {
                            TextButton(
                                onClick = {
                                    onClearPromo()
                                    onPromoCodeInputChange("")
                                },
                                modifier = Modifier.testTag("clear_promo_button")
                            ) {
                                Text(
                                    text = userStrings.removeAction,
                                    color = SawariCoral,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }

                    if (activePromos.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            activePromos.forEach { promo ->
                                val isSelected = selectedPromo?.id == promo.id
                                Surface(
                                    onClick = {
                                        if (isSelected) {
                                            onClearPromo()
                                        } else {
                                            onSelectPromo(promo, originalFare)
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) SawariEmerald.copy(alpha = 0.2f) else CharcoalSurface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) SawariEmerald else SawariAmber.copy(alpha = 0.55f)
                                    ),
                                    modifier = Modifier.testTag("user_offer_chip_${promo.code}")
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                        Text(
                                            text = promo.code,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (isSelected) SawariEmerald else SawariAmberBright,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        val minLabel = userStrings.tr("Min", "न्यूनतम")
                                        Text(
                                            text = promo.summaryLabel() + if (promo.minRideFare > 0L) " • $minLabel ₹${promo.minRideFare}" else "",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = promoCodeInput,
                            onValueChange = { onPromoCodeInputChange(it.uppercase().replace(" ", "").take(20)) },
                            placeholder = { Text(userStrings.enterPromoPlaceholder) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = sawariTextFieldColors(
                                focusedBorderColor = SawariAmberDark,
                                containerColor = CharcoalSurface
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("user_promo_code_input")
                        )
                        Button(
                            onClick = { onApplyPromoCode(promoCodeInput, originalFare) },
                            enabled = promoCodeInput.isNotBlank() && !isBusy,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SawariAmber,
                                contentColor = OnAmberText
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("apply_promo_code_button")
                        ) {
                            Text(userStrings.applyAction, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (selectedPromo != null) {
                        if (appliedDiscount > 0L) {
                            Text(
                                text = userStrings.tr(
                                    "Code ${selectedPromo.code} applied! You save ₹$appliedDiscount on this ride.",
                                    "कोड ${selectedPromo.code} लागू हो गया! इस राइड पर ₹$appliedDiscount की बचत।"
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = SawariEmerald,
                                fontWeight = FontWeight.SemiBold
                            )
                        } else if (originalFare < selectedPromo.minRideFare) {
                            Text(
                                text = userStrings.tr(
                                    "Code ${selectedPromo.code} requires minimum ride fare of ₹${selectedPromo.minRideFare}.",
                                    "कोड ${selectedPromo.code} के लिए न्यूनतम किराया ₹${selectedPromo.minRideFare} होना चाहिए।"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = SawariAmberBright
                            )
                        }
                    }
                }
            }

            // 2. Wallet Selection Section (Main Wallet + Non-Withdrawable Bonus Wallet)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = CharcoalSurface,
                border = BorderStroke(
                    1.2.dp,
                    if (useWallet && totalUsableWallet > 0L) SawariEmerald else GlassBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = totalUsableWallet > 0L && !isBusy) {
                        onToggleUseWallet(!useWallet)
                    }
                    .testTag("ride_payment_wallet_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(SawariEmeraldSurface),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                tint = SawariEmeraldBright,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = userStrings.tr("Payment Method", "भुगतान का तरीका"),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = useWallet && totalUsableWallet > 0L,
                            onCheckedChange = { checked ->
                                if (totalUsableWallet > 0L) onToggleUseWallet(checked)
                            },
                            enabled = totalUsableWallet > 0L && !isBusy,
                            colors = CheckboxDefaults.colors(
                                checkedColor = SawariEmerald,
                                uncheckedColor = TextSecondary,
                                checkmarkColor = Color.White
                            ),
                            modifier = Modifier.testTag("use_wallet_checkbox")
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${userStrings.payUsingWalletPrefix} (${userStrings.availableLabel}: ₹$totalUsableWallet)",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (totalUsableWallet > 0L) TextPrimary else TextSecondary,
                                fontWeight = FontWeight.Bold
                            )
                            if (user.bonusWalletBalance > 0L) {
                                Text(
                                    text = userStrings.tr(
                                        "Bonus Wallet: ₹${user.bonusWalletBalance} (Used First) • Main Wallet: ₹${user.walletBalance}",
                                        "बोनस वॉलेट: ₹${user.bonusWalletBalance} (पहले उपयोग) • मुख्य वॉलेट: ₹${user.walletBalance}"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SawariAmberBright,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.testTag("ride_payment_bonus_breakdown")
                                )
                            }
                            Text(
                                text = if (totalUsableWallet > 0L) {
                                    userStrings.walletInstantDeductionNote
                                } else {
                                    userStrings.noUsableWalletNote
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SawariEmeraldSurface.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, SawariEmerald.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Payments,
                                contentDescription = null,
                                tint = SawariEmerald,
                                modifier = Modifier.size(16.dp)
                            )
                            val walletSplitText = when {
                                bonusMainBreakdown.bonusDeductedInr > 0L && bonusMainBreakdown.mainDeductedInr > 0L ->
                                    userStrings.tr(
                                        "Bonus ₹${bonusMainBreakdown.bonusDeductedInr} + Main ₹${bonusMainBreakdown.mainDeductedInr}",
                                        "बोनस ₹${bonusMainBreakdown.bonusDeductedInr} + मुख्य ₹${bonusMainBreakdown.mainDeductedInr}"
                                    )
                                bonusMainBreakdown.bonusDeductedInr > 0L ->
                                    userStrings.tr(
                                        "Bonus Wallet ₹${bonusMainBreakdown.bonusDeductedInr}",
                                        "बोनस वॉलेट ₹${bonusMainBreakdown.bonusDeductedInr}"
                                    )
                                else ->
                                    userStrings.tr("Wallet ₹$walletPaidInr", "वॉलेट ₹$walletPaidInr")
                            }
                            Text(
                                text = when {
                                    walletPaidInr > 0L && cashToPayInr == 0L ->
                                        userStrings.tr("Full ₹$walletPaidInr via $walletSplitText", "पूर्ण ₹$walletPaidInr ($walletSplitText)")
                                    walletPaidInr > 0L ->
                                        userStrings.tr(
                                            "$walletSplitText • Cash / UPI to Captain: ₹$cashToPayInr",
                                            "$walletSplitText • कैप्टन को नकद / UPI: ₹$cashToPayInr"
                                        )
                                    else ->
                                        userStrings.tr(
                                            "Pay ₹$cashToPayInr via Cash / UPI directly to Captain",
                                            "कैप्टन को सीधे नकद / UPI से ₹$cashToPayInr दें"
                                        )
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // 2.5 Optional Extra Money for Faster Captain Pickup
            var showCustomExtraInput by remember { mutableStateOf(false) }
            var customExtraText by remember { mutableStateOf("") }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = CharcoalSurface,
                border = BorderStroke(
                    1.2.dp,
                    if (safeExtraTipInr > 0L) SawariEmerald else GlassBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ride_payment_extra_money_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(SawariEmeraldSurface),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.TrendingUp,
                                    contentDescription = null,
                                    tint = SawariEmeraldBright,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = userStrings.tr("Add Extra Money (Faster Pickup)", "अतिरिक्त राशि जोड़ें (तेज़ पिकअप)"),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = userStrings.tr("100% goes to your Captain for quick accept", "100% राशि जल्दी बुकिंग के लिए कैप्टन को जाती है"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }
                        if (safeExtraTipInr > 0L) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = SawariEmeraldSurface,
                                border = BorderStroke(1.dp, SawariEmerald.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = "+₹$safeExtraTipInr",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = SawariEmeraldBright,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val extraPresets = listOf(0L to "₹0", 10L to "+₹10", 20L to "+₹20", 30L to "+₹30", 50L to "+₹50")
                        extraPresets.forEach { (amount, label) ->
                            val isSelected = !showCustomExtraInput && safeExtraTipInr == amount
                            Surface(
                                onClick = {
                                    showCustomExtraInput = false
                                    customExtraText = ""
                                    onExtraTipChange(amount)
                                },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) SawariEmerald else ElevatedCard,
                                border = BorderStroke(1.dp, if (isSelected) SawariEmerald else GlassBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("prebook_extra_chip_$amount")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isSelected) Color.White else TextPrimary,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    TextButton(
                        onClick = { showCustomExtraInput = !showCustomExtraInput },
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                        modifier = Modifier.testTag("prebook_extra_custom_toggle")
                    ) {
                        Text(
                            text = if (showCustomExtraInput) {
                                userStrings.tr("Hide Custom Amount", "कस्टम राशि छुपाएं")
                            } else {
                                userStrings.tr("+ Enter Custom Extra (up to ₹$MAX_PASSENGER_TIP_INR)", "+ कस्टम राशि दर्ज करें (अधिकतम ₹$MAX_PASSENGER_TIP_INR)")
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = SawariAmberBright,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (showCustomExtraInput) {
                        OutlinedTextField(
                            value = customExtraText,
                            onValueChange = { raw ->
                                val digits = raw.filter { it.isDigit() }.take(3)
                                customExtraText = digits
                                val parsed = (digits.toLongOrNull() ?: 0L).coerceIn(0L, MAX_PASSENGER_TIP_INR)
                                onExtraTipChange(parsed)
                            },
                            label = {
                                Text(
                                    userStrings.tr(
                                        "Custom Extra Amount (Max ₹$MAX_PASSENGER_TIP_INR)",
                                        "कस्टम अतिरिक्त राशि (अधिकतम ₹$MAX_PASSENGER_TIP_INR)"
                                    )
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = sawariTextFieldColors(
                                focusedBorderColor = SawariEmerald,
                                containerColor = CharcoalSurface
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("prebook_extra_custom_input")
                        )
                    }
                }
            }

            // 3. Fare Breakdown Summary
            TransparentFareBreakdownCard(
                detail = detailedFareBreakdown,
                promoCode = selectedPromo?.code.orEmpty(),
                walletPaidInr = walletPaidInr,
                cashToPayInr = cashToPayInr
            )
        }

        // Pinned Primary Confirmation Button at Bottom
        Surface(
            color = CharcoalSurface,
            border = BorderStroke(1.dp, GlassBorder),
            shadowElevation = 10.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Button(
                    onClick = onConfirmBookRide,
                    enabled = operationsSettings.acceptingNewRideBookings && !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("book_sawari_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SawariAmber,
                        contentColor = OnAmberText
                    )
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(Modifier.size(22.dp), color = OnAmberText)
                    } else {
                        Text(
                            text = when {
                                !operationsSettings.acceptingNewRideBookings -> userStrings.bookingsPausedButton
                                walletPaidInr > 0L && cashToPayInr == 0L ->
                                    "${userStrings.bookSawariPrefix} • ₹$walletPaidInr (${userStrings.walletPaidTag})"
                                walletPaidInr > 0L ->
                                    "${userStrings.bookSawariPrefix} • ₹$walletPaidInr + ₹$cashToPayInr"
                                appliedDiscount > 0L ->
                                    "${userStrings.bookSawariPrefix} • ₹$finalPayableFare (-₹$appliedDiscount)"
                                else ->
                                    "${userStrings.bookSawariPrefix} • ₹$finalPayableFare"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
