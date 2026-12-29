package Sawari.com.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import Sawari.com.geo.BijnorGeoFence
import Sawari.com.geo.FareBreakdownDetail
import Sawari.com.model.BijnorLocation
import Sawari.com.model.FAV_TAG_HOME
import Sawari.com.model.FAV_TAG_OTHER
import Sawari.com.model.FAV_TAG_WORK
import Sawari.com.model.FavoriteLocation
import Sawari.com.model.MAX_PASSENGER_TIP_INR
import Sawari.com.ui.i18n.LocalSawariStrings
import Sawari.com.ui.theme.CharcoalSurface
import Sawari.com.ui.theme.ElevatedCard
import Sawari.com.ui.theme.GlassBorder
import Sawari.com.ui.theme.OnAmberText
import Sawari.com.ui.theme.SawariAmber
import Sawari.com.ui.theme.SawariAmberBright
import Sawari.com.ui.theme.SawariAmberDark
import Sawari.com.ui.theme.SawariAmberSurface
import Sawari.com.ui.theme.SawariBlue
import Sawari.com.ui.theme.SawariCoral
import Sawari.com.ui.theme.SawariEmerald
import Sawari.com.ui.theme.SawariEmeraldSurface
import Sawari.com.ui.theme.SubtleDivider
import Sawari.com.ui.theme.TextPrimary
import Sawari.com.ui.theme.TextSecondary
import Sawari.com.ui.theme.sawariTextFieldColors

@Composable
fun FavoriteLocationsBar(
    favorites: List<FavoriteLocation>,
    onSelectFavorite: (FavoriteLocation) -> Unit,
    onOpenSaveDialog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalSawariStrings.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strings.favoritesTitle,
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary,
                fontWeight = FontWeight.ExtraBold
            )
            Surface(
                onClick = onOpenSaveDialog,
                shape = RoundedCornerShape(10.dp),
                color = SawariAmberSurface,
                border = BorderStroke(1.dp, SawariAmber),
                modifier = Modifier.testTag("user_save_favorite_place_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddLocationAlt,
                        contentDescription = strings.savePlaceAction,
                        tint = SawariAmberDark,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = strings.savePlaceAction,
                        style = MaterialTheme.typography.labelSmall,
                        color = SawariAmberDark,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        if (favorites.isEmpty()) {
            Text(
                text = strings.noFavoritesHint,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        } else {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp),
                modifier = Modifier.testTag("user_favorites_row")
            ) {
                items(favorites, key = { it.id }) { fav ->
                    val icon = when (fav.normalizedTag) {
                        FAV_TAG_HOME -> Icons.Rounded.Home
                        FAV_TAG_WORK -> Icons.Rounded.Work
                        else -> Icons.Rounded.Place
                    }
                    val tint = when (fav.normalizedTag) {
                        FAV_TAG_HOME -> SawariEmerald
                        FAV_TAG_WORK -> SawariBlue
                        else -> SawariAmberDark
                    }
                    Surface(
                        onClick = { onSelectFavorite(fav) },
                        shape = RoundedCornerShape(12.dp),
                        color = ElevatedCard,
                        border = BorderStroke(1.dp, tint.copy(alpha = 0.45f)),
                        modifier = Modifier.testTag("favorite_chip_${fav.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(icon, contentDescription = fav.label, tint = tint, modifier = Modifier.size(16.dp))
                            Text(
                                text = fav.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SaveFavoriteLocationDialog(
    pickupLocation: BijnorLocation,
    dropLocation: BijnorLocation?,
    onSave: (label: String, address: String, lat: Double, lng: Double, tag: String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalSawariStrings.current
    var useDrop by remember { mutableStateOf(dropLocation != null) }
    var selectedTag by remember { mutableStateOf(FAV_TAG_HOME) }
    var customLabel by remember { mutableStateOf("") }

    val chosenPoint = if (useDrop && dropLocation != null) dropLocation else pickupLocation
    val cleanAddress = remember(chosenPoint) {
        BijnorGeoFence.sanitizeLocationLabel(
            rawLabel = chosenPoint.displayName,
            lat = chosenPoint.lat,
            lng = chosenPoint.lng,
            isPickup = !useDrop
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CharcoalSurface,
        title = {
            Text(
                text = strings.favoritesTitle,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (dropLocation != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = { useDrop = false },
                            shape = RoundedCornerShape(10.dp),
                            color = if (!useDrop) SawariEmeraldSurface else ElevatedCard,
                            border = BorderStroke(1.dp, if (!useDrop) SawariEmerald else GlassBorder),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = strings.savePickupAction,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (!useDrop) SawariEmerald else TextSecondary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                        Surface(
                            onClick = { useDrop = true },
                            shape = RoundedCornerShape(10.dp),
                            color = if (useDrop) SawariAmberSurface else ElevatedCard,
                            border = BorderStroke(1.dp, if (useDrop) SawariAmberDark else GlassBorder),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = strings.saveDropAction,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (useDrop) SawariAmberDark else TextSecondary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = cleanAddress,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        FAV_TAG_HOME to strings.homeTag,
                        FAV_TAG_WORK to strings.workTag,
                        FAV_TAG_OTHER to strings.otherTag
                    ).forEach { (tag, label) ->
                        val active = selectedTag == tag
                        Surface(
                            onClick = { selectedTag = tag },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) SawariAmber else ElevatedCard,
                            border = BorderStroke(1.dp, if (active) SawariAmberDark else GlassBorder),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("save_fav_tag_${tag.lowercase()}")
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) OnAmberText else TextPrimary,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = customLabel,
                    onValueChange = { customLabel = it.take(36) },
                    label = { Text(strings.favoriteLabelInputHint) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = sawariTextFieldColors(focusedBorderColor = SawariAmberDark),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_fav_label_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val resolvedLabel = customLabel.trim().ifBlank {
                        when (selectedTag) {
                            FAV_TAG_HOME -> strings.homeTag
                            FAV_TAG_WORK -> strings.workTag
                            else -> cleanAddress.take(26)
                        }
                    }
                    onSave(resolvedLabel, cleanAddress, chosenPoint.lat, chosenPoint.lng, selectedTag)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = SawariEmerald,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                ),
                modifier = Modifier.testTag("confirm_save_favorite_button")
            ) {
                Text(strings.save, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel, color = TextSecondary)
            }
        }
    )
}

@Composable
fun ManageFavoritesDialog(
    favorites: List<FavoriteLocation>,
    onSelect: (FavoriteLocation) -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalSawariStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CharcoalSurface,
        title = {
            Text(
                text = strings.favoritesTitle,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            if (favorites.isEmpty()) {
                Text(
                    text = strings.noFavoritesHint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    favorites.forEach { fav ->
                        Surface(
                            onClick = {
                                onSelect(fav)
                                onDismiss()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = ElevatedCard,
                            border = BorderStroke(1.dp, GlassBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = fav.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = fav.address,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { onDelete(fav.id) },
                                    modifier = Modifier.testTag("delete_fav_${fav.id}")
                                ) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete Favorite", tint = SawariCoral)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.close, color = SawariAmberDark, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
fun TransparentFareBreakdownCard(
    detail: FareBreakdownDetail,
    promoCode: String,
    walletPaidInr: Long,
    cashToPayInr: Long,
    modifier: Modifier = Modifier
) {
    val strings = LocalSawariStrings.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CharcoalSurface,
        border = BorderStroke(
            1.25.dp,
            if (detail.discountInr > 0L || walletPaidInr > 0L) SawariEmerald.copy(alpha = 0.65f) else GlassBorder
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("user_fare_summary_card")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ReceiptLong,
                    contentDescription = null,
                    tint = SawariAmberDark,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = strings.transparentFareTitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            // 1. Base Fare (Slab 1)
            val baseSubtitle = if (detail.seatsCount > 1) {
                "${strings.baseFareLabel} (≤${"%.0f".format(detail.slab1LimitKm)} km × ${detail.seatsCount} ${strings.seatsLabel})"
            } else {
                "${strings.baseFareLabel} (≤${"%.0f".format(detail.slab1LimitKm)} km)"
            }
            FareRow(label = baseSubtitle, value = "₹${detail.baseFareInr}")

            // 2. Per-Km Distance Charges (Slab 2 + Slab 3)
            if (detail.slab2Km > 0.0) {
                FareRow(
                    label = "${strings.distanceChargeLabel} (${"%.1f".format(detail.slab2Km)} km × ₹${formatRate(detail.slab2RatePerKm)}/km)",
                    value = "₹${detail.slab2ChargeInr}"
                )
            }
            if (detail.slab3Km > 0.0) {
                FareRow(
                    label = "${strings.longRangeLabel} (${"%.1f".format(detail.slab3Km)} km × ₹${formatRate(detail.slab3RatePerKm)}/km)",
                    value = "₹${detail.slab3ChargeInr}"
                )
            }
            if (detail.slab2Km <= 0.0 && detail.slab3Km <= 0.0) {
                FareRow(
                    label = "${strings.distanceChargeLabel} (${strings.withinBaseSlab})",
                    value = "₹0",
                    valueColor = TextSecondary
                )
            }

            if (detail.surgeChargeInr > 0L) {
                FareRow(label = strings.peakDemandSurge, value = "+ ₹${detail.surgeChargeInr}", valueColor = SawariAmberDark)
            }

            // 3. Waiting Fees
            FareRow(
                label = if (detail.waitingChargeInr > 0L) {
                    strings.waitingFeeLabel
                } else {
                    "${strings.waitingFeeLabel} (${strings.freeWaitingNote})"
                },
                value = if (detail.waitingChargeInr > 0L) "+ ₹${detail.waitingChargeInr}" else "₹0",
                valueColor = if (detail.waitingChargeInr > 0L) SawariAmberDark else TextSecondary
            )

            // 4. Platform Fee
            if (detail.platformFeeInr > 0L) {
                FareRow(
                    label = strings.platformFeeLabel,
                    value = "+ ₹${detail.platformFeeInr}",
                    labelColor = SawariBlue,
                    valueColor = SawariBlue
                )
            }

            // 5. Extra Tip to Captain (Priority Boost)
            if (detail.extraTipInr > 0L) {
                FareRow(
                    label = if (strings.language == Sawari.com.ui.i18n.SawariLanguage.HINDI) {
                        "कैप्टन के लिए अतिरिक्त राशि (Extra)"
                    } else {
                        "Extra Money to Captain"
                    },
                    value = "+ ₹${detail.extraTipInr}",
                    labelColor = SawariEmerald,
                    valueColor = SawariEmerald
                )
            }

            // 6. Promo Discount
            if (detail.discountInr > 0L) {
                FareRow(
                    label = if (promoCode.isNotBlank()) "${strings.promoDiscountLabel} ($promoCode)" else strings.promoDiscountLabel,
                    value = "-₹${detail.discountInr}",
                    labelColor = SawariEmerald,
                    valueColor = SawariEmerald
                )
            }

            // 6. Wallet Paid Split
            if (walletPaidInr > 0L) {
                FareRow(
                    label = strings.paidViaWalletLabel,
                    value = "-₹$walletPaidInr",
                    labelColor = SawariAmberBright,
                    valueColor = SawariAmberBright
                )
            }

            HorizontalDivider(color = SubtleDivider, modifier = Modifier.padding(vertical = 2.dp))

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = if (walletPaidInr > 0L) strings.cashUpiToPayCaptain else strings.totalPayableLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = if (cashToPayInr == 0L && walletPaidInr > 0L) "₹0 (${strings.walletPaidTag})" else "₹$cashToPayInr",
                    style = MaterialTheme.typography.titleMedium,
                    color = SawariEmerald,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            if (detail.platformFeeInr > 0L) {
                Text(
                    text = "${strings.platformFeeLabel}: ₹${detail.platformFeeInr} • " +
                        if (strings.language == Sawari.com.ui.i18n.SawariLanguage.HINDI) {
                            "किराये की 100% राशि सीधे कैप्टन को जाती है"
                        } else {
                            "100% of Ride Fare goes to Captain"
                        },
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
private fun FareRow(
    label: String,
    value: String,
    labelColor: Color = TextSecondary,
    valueColor: Color = TextPrimary
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = labelColor,
            modifier = Modifier.weight(1f),
            maxLines = 2
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = valueColor,
            fontWeight = FontWeight.Bold
        )
    }
}

private fun formatRate(rate: Double): String =
    if (rate % 1.0 == 0.0) rate.toInt().toString() else "%.1f".format(rate)

@Composable
fun PassengerAddTipSection(
    captainName: String,
    selectedTipInr: Long,
    onTipChange: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalSawariStrings.current
    var showCustomInput by remember { mutableStateOf(false) }
    var customTipText by remember { mutableStateOf("") }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ElevatedCard,
        border = BorderStroke(
            1.25.dp,
            if (selectedTipInr > 0L) SawariEmerald else GlassBorder
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("passenger_add_tip_section")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.VolunteerActivism,
                    contentDescription = null,
                    tint = SawariEmerald,
                    modifier = Modifier.size(18.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.addTipTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = if (captainName.isNotBlank()) "${strings.addTipSubtitle} ($captainName)" else strings.addTipSubtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
                if (selectedTipInr > 0L) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = SawariEmeraldSurface
                    ) {
                        Text(
                            text = "+₹$selectedTipInr",
                            style = MaterialTheme.typography.labelMedium,
                            color = SawariEmerald,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val presets = listOf(0L to strings.noTipLabel, 10L to "₹10", 20L to "₹20", 50L to "₹50")
                presets.forEach { (amount, label) ->
                    val isSelected = !showCustomInput && selectedTipInr == amount
                    Surface(
                        onClick = {
                            showCustomInput = false
                            customTipText = ""
                            onTipChange(amount)
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) SawariEmerald else CharcoalSurface,
                        border = BorderStroke(1.dp, if (isSelected) SawariEmerald else GlassBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("tip_chip_$amount")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSelected) MaterialTheme.colorScheme.onSecondary else TextPrimary,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = { showCustomInput = !showCustomInput },
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                    modifier = Modifier.testTag("tip_custom_toggle_button")
                ) {
                    Text(
                        text = if (showCustomInput) strings.hideCustomTip else "+ ${strings.customTipLabel}",
                        style = MaterialTheme.typography.labelMedium,
                        color = SawariAmberDark,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (showCustomInput) {
                OutlinedTextField(
                    value = customTipText,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(3)
                        customTipText = digits
                        val parsed = (digits.toLongOrNull() ?: 0L).coerceIn(0L, MAX_PASSENGER_TIP_INR)
                        onTipChange(parsed)
                    },
                    label = {
                        val maxLabel = if (strings.language == Sawari.com.ui.i18n.SawariLanguage.HINDI) "अधिकतम" else "Max"
                        Text("${strings.customTipLabel} ($maxLabel ₹$MAX_PASSENGER_TIP_INR)")
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = sawariTextFieldColors(focusedBorderColor = SawariEmerald),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tip_custom_amount_input")
                )
            }
        }
    }
}
