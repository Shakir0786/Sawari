package Sawari.com.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.ElectricRickshaw
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocalTaxi
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import Sawari.com.geo.BijnorGeoFence
import Sawari.com.model.BijnorLocation
import Sawari.com.model.BookingCategory
import Sawari.com.model.DispatchRequest
import Sawari.com.model.VehicleType
import Sawari.com.model.splitLocationTitleAndAddress
import Sawari.com.ui.i18n.LocalSawariStrings
import Sawari.com.ui.i18n.localizedName
import Sawari.com.ui.i18n.tr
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
import Sawari.com.ui.theme.SawariEmeraldBright
import Sawari.com.ui.theme.SawariEmeraldSurface
import Sawari.com.ui.theme.SubtleDivider
import Sawari.com.ui.theme.TextPrimary
import Sawari.com.ui.theme.TextSecondary
import java.util.Locale

const val CAPTAIN_ORDER_TIMEOUT_MS = 30_000L

@Composable
fun CaptainOrderQueueHeaderBar(
    orderCount: Int,
    isOnline: Boolean,
    isBusy: Boolean,
    stayInLocalOnly: Boolean,
    goToDestination: BijnorLocation?,
    onToggleDuty: (Boolean) -> Unit,
    onToggleStayIn: () -> Unit,
    onOpenGoToPicker: () -> Unit,
    onClearGoTo: () -> Unit,
    showMapToggle: Boolean = false,
    isMapViewVisible: Boolean = false,
    onToggleMapView: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalSawariStrings.current
    Surface(
        color = CharcoalSurface,
        border = BorderStroke(1.dp, GlassBorder),
        modifier = modifier
            .fillMaxWidth()
            .testTag("captain_order_queue_header")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (orderCount == 1) strings.tr("1 Order", "1 ऑर्डर") else strings.tr("$orderCount Orders", "$orderCount ऑर्डर"),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.testTag("captain_orders_count_title")
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (showMapToggle) {
                        Surface(
                            onClick = onToggleMapView,
                            shape = CircleShape,
                            color = if (isMapViewVisible) SawariAmberSurface else ElevatedCard,
                            border = BorderStroke(
                                1.dp,
                                if (isMapViewVisible) SawariAmber else GlassBorder
                            ),
                            modifier = Modifier
                                .height(38.dp)
                                .testTag("captain_toggle_map_orders_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Map,
                                    contentDescription = strings.tr("Toggle Map", "मैप बदलें"),
                                    tint = if (isMapViewVisible) SawariAmberBright else TextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (isMapViewVisible) strings.tr("Orders", "ऑर्डर") else strings.tr("Map", "मैप"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isMapViewVisible) SawariAmberBright else TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = { if (!isBusy) onToggleDuty(!isOnline) },
                        enabled = !isBusy,
                        shape = CircleShape,
                        color = if (isOnline) SawariEmerald else ElevatedCard,
                        border = BorderStroke(
                            1.2.dp,
                            if (isOnline) SawariEmerald else SawariCoral.copy(alpha = 0.65f)
                        ),
                        modifier = Modifier
                            .height(38.dp)
                            .testTag("captain_orders_duty_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (isOnline) strings.dutyOnShort else strings.dutyOffShort,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isOnline) Color.White else SawariCoral,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false
                            )
                            Icon(
                                imageVector = if (isOnline) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                                contentDescription = if (isOnline) strings.tr("Duty On Sound Active", "ड्यूटी चालू आवाज़ सक्रिय") else strings.tr("Duty Off", "ड्यूटी बंद"),
                                tint = if (isOnline) Color.White else SawariCoral,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // "Go To" & "Stay In" Quick Filter Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val goToActive = goToDestination != null
                Surface(
                    onClick = onOpenGoToPicker,
                    shape = CircleShape,
                    color = if (goToActive) SawariAmberSurface else ElevatedCard,
                    border = BorderStroke(
                        1.dp,
                        if (goToActive) SawariAmber else GlassBorder
                    ),
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .height(42.dp)
                        .testTag("captain_filter_go_to_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = strings.tr("Go To filter", "गो टू फ़िल्टर"),
                            tint = if (goToActive) SawariAmberBright else TextPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (goToDestination != null) {
                                "${strings.tr("Go To", "गंतव्य")}: ${goToDestination.displayName.substringBefore(",").trim()}"
                            } else {
                                strings.tr("Go To", "गंतव्य चुनें")
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = if (goToActive) SawariAmberBright else TextPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (goToDestination != null) {
                            IconButton(
                                onClick = onClearGoTo,
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = strings.tr("Clear Go To", "गंतव्य हटाएं"),
                                    tint = SawariCoral,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }

                Surface(
                    onClick = onToggleStayIn,
                    shape = CircleShape,
                    color = if (stayInLocalOnly) SawariEmeraldSurface else ElevatedCard,
                    border = BorderStroke(
                        1.dp,
                        if (stayInLocalOnly) SawariEmerald else GlassBorder
                    ),
                    modifier = Modifier
                        .height(42.dp)
                        .testTag("captain_filter_stay_in_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MyLocation,
                            contentDescription = strings.tr("Stay In local radius", "पास के क्षेत्र में रहें"),
                            tint = if (stayInLocalOnly) SawariEmeraldBright else TextPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (stayInLocalOnly) strings.tr("Stay In (≤3km)", "नज़दीक (≤3km)") else strings.tr("Stay In", "नज़दीकी क्षेत्र"),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (stayInLocalOnly) SawariEmeraldBright else TextPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CaptainIncomingOrderQueuePanel(
    eligibleDispatches: List<Pair<DispatchRequest, Double>>,
    selectedDispatchId: String?,
    onSelectDispatch: (String) -> Unit,
    orderFirstSeenAtMs: Map<String, Long>,
    nowMillis: Long,
    isBusy: Boolean,
    onAcceptDispatch: (DispatchRequest) -> Unit,
    onRejectDispatch: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeEntry = eligibleDispatches.firstOrNull { it.first.id == selectedDispatchId }
        ?: eligibleDispatches.firstOrNull()
    val selectedOrder = activeEntry?.first ?: return
    val pickupDistKm = activeEntry.second

    val firstSeenMs = orderFirstSeenAtMs[selectedOrder.id] ?: nowMillis
    val elapsedMs = (nowMillis - firstSeenMs).coerceIn(0L, CAPTAIN_ORDER_TIMEOUT_MS)
    val remainingProgress = (1f - (elapsedMs.toFloat() / CAPTAIN_ORDER_TIMEOUT_MS.toFloat())).coerceIn(0f, 1f)
    val remainingSeconds = (((CAPTAIN_ORDER_TIMEOUT_MS - elapsedMs) + 999L) / 1000L).coerceIn(0L, 30L)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
    ) {
        // Left Vertical Order Queue Rail (with live countdown rings and +₹ extra badges)
        LazyColumn(
            modifier = Modifier
                .width(74.dp)
                .fillMaxHeight()
                .testTag("captain_order_queue_rail"),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            itemsIndexed(
                items = eligibleDispatches,
                key = { _, pair -> pair.first.id }
            ) { index, (req, _) ->
                val itemSeen = orderFirstSeenAtMs[req.id] ?: nowMillis
                val itemElapsed = (nowMillis - itemSeen).coerceIn(0L, CAPTAIN_ORDER_TIMEOUT_MS)
                val itemProgress = (1f - (itemElapsed.toFloat() / CAPTAIN_ORDER_TIMEOUT_MS.toFloat())).coerceIn(0f, 1f)
                OrderQueueRailItem(
                    orderIndex = index + 1,
                    extraTipInr = req.extraTipInr,
                    isSelected = req.id == selectedOrder.id,
                    remainingProgress = itemProgress,
                    onClick = { onSelectDispatch(req.id) },
                    modifier = Modifier.testTag("order_queue_rail_item_${req.id}")
                )
            }
        }

        // Right Selected Incoming Ride Card
        IncomingOrderDetailCard(
            request = selectedOrder,
            pickupDistanceKm = pickupDistKm,
            remainingProgress = remainingProgress,
            remainingSeconds = remainingSeconds.toInt(),
            isBusy = isBusy,
            onAccept = { onAcceptDispatch(selectedOrder) },
            onReject = { onRejectDispatch(selectedOrder.id) },
            modifier = Modifier
                .weight(1f)
                .testTag("captain_selected_order_card")
        )
    }
}

@Composable
private fun OrderQueueRailItem(
    orderIndex: Int,
    extraTipInr: Long,
    isSelected: Boolean,
    remainingProgress: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) ElevatedCard else CharcoalSurface.copy(alpha = 0.72f),
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = when {
                isSelected && extraTipInr > 0L -> SawariEmerald
                isSelected -> SawariAmber
                else -> GlassBorder
            }
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier.size(34.dp),
                contentAlignment = Alignment.Center
            ) {
                CountdownArcRing(
                    progress = remainingProgress,
                    activeColor = if (extraTipInr > 0L) SawariEmerald else SawariCoral,
                    trackColor = GlassBorder,
                    strokeWidth = 3.dp,
                    modifier = Modifier.fillMaxSize()
                )
                Text(
                    text = "$orderIndex",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelected) TextPrimary else TextSecondary,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            if (extraTipInr > 0L) {
                Text(
                    text = "+₹$extraTipInr",
                    style = MaterialTheme.typography.labelLarge,
                    color = SawariEmeraldBright,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun IncomingOrderDetailCard(
    request: DispatchRequest,
    pickupDistanceKm: Double,
    remainingProgress: Float,
    remainingSeconds: Int,
    isBusy: Boolean,
    onAccept: () -> Unit,
    onReject: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalSawariStrings.current
    val category = remember(request.bookingCategory, request.vehicleType) {
        BookingCategory.fromRaw(request.bookingCategory, request.vehicleType)
    }
    val vehicleType = remember(request.vehicleType) {
        VehicleType.fromRaw(request.vehicleType)
    }
    val cleanPickup = remember(request.id, request.pickupAddress, request.pickupLat, request.pickupLng) {
        BijnorGeoFence.sanitizeLocationLabel(request.pickupAddress, request.pickupLat, request.pickupLng, true)
    }
    val cleanDrop = remember(request.id, request.dropAddress, request.dropLat, request.dropLng) {
        BijnorGeoFence.sanitizeLocationLabel(request.dropAddress, request.dropLat, request.dropLng, false)
    }
    val (pickupTitle, pickupSubtitle) = remember(cleanPickup) { splitLocationTitleAndAddress(cleanPickup) }
    val (dropTitle, dropSubtitle) = remember(cleanDrop) { splitLocationTitleAndAddress(cleanDrop) }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = CharcoalSurface,
        border = BorderStroke(
            1.4.dp,
            if (request.extraTipInr > 0L) SawariEmerald.copy(alpha = 0.7f) else GlassBorder
        ),
        shadowElevation = 8.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Row: Vehicle Badge Pill + Net Captain Earning Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, GlassBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = vehicleIconFor(vehicleType),
                            contentDescription = category.localizedName(strings.language),
                            tint = TextPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (category.isSharing) {
                                "${category.localizedName(strings.language)} • ${request.seatsCount}${strings.tr("S", " सीट")}"
                            } else {
                                category.localizedName(strings.language)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = SawariEmeraldSurface,
                    border = BorderStroke(1.dp, SawariEmerald.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = strings.tr("Earn ₹${request.effectiveCaptainEarningInr}", "कमाई ₹${request.effectiveCaptainEarningInr}"),
                        style = MaterialTheme.typography.labelMedium,
                        color = SawariEmeraldBright,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            // Prominent "Extra ₹X" Highlight Headline when passenger boosted the ride
            if (request.extraTipInr > 0L) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = TextPrimary)) {
                            append(strings.tr("Extra ", "एक्स्ट्रा "))
                        }
                        withStyle(SpanStyle(color = SawariEmeraldBright)) {
                            append("₹${request.extraTipInr}")
                        }
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.testTag("order_card_extra_headline")
                )
            }

            // Vertical Pickup -> Drop Route Timeline
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.padding(top = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(TextPrimary)
                    )
                    Box(
                        modifier = Modifier
                            .width(2.dp)
                            .height(54.dp)
                            .background(TextSecondary.copy(alpha = 0.45f))
                    )
                    Canvas(modifier = Modifier.size(10.dp)) {
                        val path = Path().apply {
                            moveTo(0f, 0f)
                            lineTo(size.width, 0f)
                            lineTo(size.width / 2f, size.height)
                            close()
                        }
                        drawPath(path = path, color = TextPrimary)
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Pickup Leg
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "${String.format(Locale.US, "%.1f", pickupDistanceKm)} km",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = TextPrimary, fontWeight = FontWeight.ExtraBold)) {
                                    append(pickupTitle)
                                }
                                withStyle(SpanStyle(color = TextSecondary, fontWeight = FontWeight.Normal)) {
                                    append(" - $pickupSubtitle")
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Drop Leg
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "${String.format(Locale.US, "%.1f", request.distanceKm)} km",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = TextPrimary, fontWeight = FontWeight.ExtraBold)) {
                                    append(dropTitle)
                                }
                                withStyle(SpanStyle(color = TextSecondary, fontWeight = FontWeight.Normal)) {
                                    append(" - $dropSubtitle")
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Compact Fare / Cash / Wallet Summary Strip
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ElevatedCard,
                border = BorderStroke(1.dp, SubtleDivider),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (request.effectiveCashToPayInr == 0L && request.walletPaidAmount > 0L) {
                            strings.tr("Wallet Paid • ₹0 Cash", "वॉलेट से भुगतान • ₹0 नकद")
                        } else {
                            strings.tr("Collect ₹${request.effectiveCashToPayInr} Cash", "₹${request.effectiveCashToPayInr} नकद लें")
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = SawariAmberBright,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "${remainingSeconds}${strings.tr("s", "से")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SawariCoral,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Bottom Action Row: Circular '-' Decline Countdown Button + Bright Amber 'Accept' Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .clickable(enabled = !isBusy, onClick = onReject)
                        .testTag("reject_ride_button")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = ElevatedCard,
                        modifier = Modifier.fillMaxSize()
                    ) {}
                    CountdownArcRing(
                        progress = remainingProgress,
                        activeColor = SawariCoral,
                        trackColor = GlassBorder,
                        strokeWidth = 3.dp,
                        modifier = Modifier.fillMaxSize()
                    )
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = strings.tr("Decline order", "ऑर्डर अस्वीकार करें"),
                        tint = TextPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Button(
                    onClick = onAccept,
                    enabled = !isBusy,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SawariAmber,
                        contentColor = OnAmberText
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("accept_ride_button")
                ) {
                    Text(
                        text = strings.acceptRide,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
private fun CountdownArcRing(
    progress: Float,
    activeColor: Color,
    trackColor: Color,
    strokeWidth: Dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val strokePx = strokeWidth.toPx()
        drawCircle(
            color = trackColor,
            style = Stroke(width = strokePx)
        )
        drawArc(
            color = activeColor,
            startAngle = -90f,
            sweepAngle = (360f * progress.coerceIn(0f, 1f)),
            useCenter = false,
            style = Stroke(width = strokePx, cap = StrokeCap.Round)
        )
    }
}

@Composable
fun GoToDestinationPickerDialog(
    currentTarget: BijnorLocation?,
    onSelectTarget: (BijnorLocation?) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalSawariStrings.current
    val hubs = remember { BijnorGeoFence.GO_TO_HUB_LOCATIONS }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CharcoalSurface,
        title = {
            Text(
                text = strings.tr("Go To Destination (Bijnor)", "गंतव्य चुनें (बिजनौर)"),
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = strings.tr(
                        "Only show orders headed towards your selected Bijnor destination.",
                        "केवल आपके चुने हुए बिजनौर गंतव्य की ओर जाने वाले ऑर्डर दिखाएं।"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                HorizontalDivider(color = SubtleDivider)
                hubs.forEach { loc ->
                    val isSelected = currentTarget?.displayName == loc.displayName
                    Surface(
                        onClick = {
                            onSelectTarget(loc)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) SawariAmberSurface else ElevatedCard,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) SawariAmber else GlassBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("go_to_hub_${loc.displayName}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = if (isSelected) SawariAmberBright else SawariBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = loc.displayName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isSelected) SawariAmberBright else TextPrimary,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (currentTarget != null) {
                OutlinedButton(
                    onClick = {
                        onSelectTarget(null)
                        onDismiss()
                    },
                    border = BorderStroke(1.dp, SawariCoral)
                ) {
                    Text(strings.tr("Clear Filter", "फ़िल्टर हटाएं"), color = SawariCoral, fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.close, color = TextSecondary)
            }
        }
    )
}

private fun vehicleIconFor(type: VehicleType) = when (type) {
    VehicleType.BIKE -> Icons.Rounded.TwoWheeler
    VehicleType.AUTO -> Icons.Rounded.LocalTaxi
    VehicleType.E_RICKSHAW -> Icons.Rounded.ElectricRickshaw
    VehicleType.MINI_CAB -> Icons.Rounded.DirectionsCar
    VehicleType.MINI_TRUCK -> Icons.Rounded.LocalShipping
}
