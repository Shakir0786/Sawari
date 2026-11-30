package Sawari.com.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Commute
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import Sawari.com.geo.BijnorGeoFence
import Sawari.com.geo.BijnorRoutingService
import Sawari.com.geo.GeoPoint
import Sawari.com.model.BookingCategory
import Sawari.com.model.CaptainActiveOrderKind
import Sawari.com.model.CaptainActiveOrderLock
import Sawari.com.model.CaptainBatteryState
import Sawari.com.model.DispatchRequest
import Sawari.com.model.MIN_CAPTAIN_BATTERY_PERCENT_FOR_ORDERS
import Sawari.com.model.ParcelDeliveryCompletionResult
import Sawari.com.model.ParcelDeliveryOrder
import Sawari.com.model.RentalOutstationBooking
import Sawari.com.model.SawariFeatureConfig
import Sawari.com.model.SawariRide
import Sawari.com.model.ScheduledRideBooking
import Sawari.com.model.ServiceBookingStatus
import Sawari.com.model.VehicleType
import Sawari.com.model.formatIndianDialNumber
import Sawari.com.model.formatSignedInr
import Sawari.com.model.computeCaptainDailyGoalProgress
import Sawari.com.model.rankLiveDemandHotspots
import Sawari.com.ui.components.BijnorDistrictMapView
import Sawari.com.ui.components.OtpInputField
import Sawari.com.ui.components.Sawari3DGlassCard
import Sawari.com.ui.theme.CharcoalSurface
import Sawari.com.ui.theme.ElevatedCard
import Sawari.com.ui.theme.GlassBorder
import Sawari.com.ui.theme.ObsidianBg
import Sawari.com.ui.theme.OnAmberText
import Sawari.com.ui.theme.SawariAmber
import Sawari.com.ui.theme.SawariAmberDark
import Sawari.com.ui.theme.SawariAmberSurface
import Sawari.com.ui.theme.SawariBlue
import Sawari.com.ui.theme.SawariBlueSurface
import Sawari.com.ui.theme.SawariCoral
import Sawari.com.ui.theme.SawariCoralSurface
import Sawari.com.ui.theme.SawariEmerald
import Sawari.com.ui.theme.SawariEmeraldBright
import Sawari.com.ui.theme.SawariEmeraldSurface
import Sawari.com.ui.theme.TextPrimary
import Sawari.com.ui.theme.TextSecondary
import Sawari.com.util.launchMapNavigation
import Sawari.com.util.navigateToHotspotInMaps
import Sawari.com.viewmodel.PinSelectionMode
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Captain Home card combining:
 * 1) Daily Earnings Goal tracker (persisted per captain in Firebase RTDB with editable target)
 * 2) Live High-Demand Areas across Bijnor combining Firebase hotspots + live dispatch counts + 1-tap Navigation
 */
@Composable
fun CaptainDemandAndGoalCard(
    captainRides: List<SawariRide>,
    openDispatchRequests: List<DispatchRequest>,
    featureConfig: SawariFeatureConfig,
    savedDailyGoalInr: Long?,
    onSaveDailyGoal: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showEditGoalDialog by remember { mutableStateOf(false) }

    val startOfTodayMillis = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    val effectiveGoalInr = savedDailyGoalInr ?: featureConfig.defaultCaptainDailyGoalInr
    val goalProgress = remember(captainRides, effectiveGoalInr, startOfTodayMillis) {
        computeCaptainDailyGoalProgress(
            captainRides = captainRides,
            goalInr = effectiveGoalInr,
            startOfTodayMillis = startOfTodayMillis
        )
    }

    val liveHotspots = remember(featureConfig.activeDemandHotspots, openDispatchRequests) {
        rankLiveDemandHotspots(
            hotspots = featureConfig.activeDemandHotspots,
            openRequests = openDispatchRequests
        ).take(4)
    }

    if (showEditGoalDialog) {
        var goalInput by remember { mutableStateOf(effectiveGoalInr.toString()) }
        AlertDialog(
            onDismissRequest = { showEditGoalDialog = false },
            containerColor = CharcoalSurface,
            title = {
                Text(
                    text = "Set Daily Earnings Goal",
                    color = TextPrimary,
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Choose how much you want to earn today. Sawari tracks your progress automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = goalInput,
                        onValueChange = { goalInput = it.filter { ch -> ch.isDigit() }.take(5) },
                        label = { Text("Daily Target (₹)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("captain_daily_goal_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(500L, 800L, 1200L, 1500L).forEach { preset ->
                            FilterChip(
                                selected = goalInput == preset.toString(),
                                onClick = { goalInput = preset.toString() },
                                label = { Text("₹$preset", fontWeight = FontWeight.Bold) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = goalInput.toLongOrNull() ?: effectiveGoalInr
                        onSaveDailyGoal(parsed.coerceIn(100L, 20_000L))
                        showEditGoalDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SawariAmber, contentColor = OnAmberText),
                    modifier = Modifier.testTag("captain_save_goal_button")
                ) {
                    Text("Save Goal", fontWeight = FontWeight.ExtraBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditGoalDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    Sawari3DGlassCard(
        highlighted = true,
        accentColor = if (goalProgress.isGoalReached) SawariEmerald else SawariAmber,
        modifier = modifier
            .fillMaxWidth()
            .testTag("captain_demand_and_goal_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Section A: Daily Earnings Goal Tracker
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
                        imageVector = Icons.Rounded.TrendingUp,
                        contentDescription = "Daily Earnings Goal",
                        tint = if (goalProgress.isGoalReached) SawariEmerald else SawariAmberDark,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Today's Earnings Goal",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                TextButton(
                    onClick = { showEditGoalDialog = true },
                    modifier = Modifier.testTag("captain_edit_goal_button")
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit Goal", tint = SawariBlue, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Edit Goal", color = SawariBlue, fontWeight = FontWeight.Bold)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = "₹${goalProgress.todayEarningsInr} / ₹${goalProgress.goalInr}",
                    style = MaterialTheme.typography.titleLarge,
                    color = if (goalProgress.isGoalReached) SawariEmerald else SawariAmberDark,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = if (goalProgress.isGoalReached) {
                        "Goal Reached! (${goalProgress.todayCompletedRides} rides)"
                    } else {
                        "₹${goalProgress.remainingInr} to go • ${goalProgress.todayCompletedRides} rides"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (goalProgress.isGoalReached) SawariEmeraldBright else TextSecondary,
                    fontWeight = FontWeight.SemiBold
                )
            }

            LinearProgressIndicator(
                progress = { goalProgress.progressFraction },
                color = if (goalProgress.isGoalReached) SawariEmerald else SawariAmber,
                trackColor = GlassBorder,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape)
            )

            HorizontalDivider(color = GlassBorder)

            // Section B: Live High-Demand Areas across Bijnor
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocalFireDepartment,
                    contentDescription = "High Demand Areas",
                    tint = SawariCoral,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "High-Demand Hotspots (Live)",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                liveHotspots.forEach { spot ->
                    val badgeColor = when (spot.demandBadge) {
                        "SURGE" -> SawariCoral
                        "HIGH" -> SawariAmberDark
                        "BUSY" -> SawariBlue
                        else -> SawariEmerald
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ElevatedCard,
                        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("captain_hotspot_${spot.config.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = spot.config.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Surface(shape = CircleShape, color = badgeColor.copy(alpha = 0.16f)) {
                                        Text(
                                            text = if (spot.liveOpenRequestsNearby > 0) {
                                                "${spot.demandBadge} • ${spot.liveOpenRequestsNearby} Live"
                                            } else {
                                                spot.demandBadge
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = badgeColor,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "${spot.config.areaNote.ifBlank { "High rider demand" }} • ${spot.config.peakHoursHint}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            IconButton(
                                onClick = {
                                    navigateToHotspotInMaps(
                                        context = context,
                                        lat = spot.config.lat,
                                        lng = spot.config.lng,
                                        label = spot.config.name
                                    )
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(SawariBlueSurface)
                                    .testTag("captain_hotspot_nav_${spot.config.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Navigation,
                                    contentDescription = "Navigate to ${spot.config.name}",
                                    tint = SawariBlue,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact Captain Home entry card showing open Scheduled Rides, Parcel Deliveries, and Rentals/Outstation.
 */
@Composable
fun CaptainServiceOrdersBanner(
    openScheduledCount: Int,
    openParcelCount: Int,
    openRentalCount: Int,
    onOpenServiceOrders: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalOpen = openScheduledCount + openParcelCount + openRentalCount
    Surface(
        onClick = onOpenServiceOrders,
        shape = RoundedCornerShape(16.dp),
        color = CharcoalSurface,
        border = BorderStroke(
            1.25.dp,
            if (totalOpen > 0) SawariEmerald.copy(alpha = 0.65f) else SawariBlue.copy(alpha = 0.45f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("captain_open_service_orders_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (totalOpen > 0) SawariEmeraldSurface else SawariBlueSurface),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocalShipping,
                    contentDescription = "Extra Earning Orders",
                    tint = if (totalOpen > 0) SawariEmerald else SawariBlue,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "Scheduled • Parcel • Rental Orders",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = if (totalOpen > 0) {
                        "$openScheduledCount Scheduled • $openParcelCount Parcel • $openRentalCount Rental waiting"
                    } else {
                        "Tap to view & accept high-fare scheduled, parcel & outstation orders"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (totalOpen > 0) SawariEmeraldBright else TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                shape = CircleShape,
                color = if (totalOpen > 0) SawariEmerald else SawariBlue
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "Open Extra Orders",
                    tint = Color.White,
                    modifier = Modifier
                        .padding(8.dp)
                        .size(18.dp)
                )
            }
        }
    }
}

/**
 * Captain 3-tab hub to accept & manage Scheduled Rides, Local Parcel Deliveries, and Rentals/Outstation bookings.
 */
@Composable
fun CaptainServiceOrdersScreen(
    captainUid: String,
    featureConfig: SawariFeatureConfig,
    scheduledRides: List<ScheduledRideBooking>,
    parcels: List<ParcelDeliveryOrder>,
    parcelHistory: List<ParcelDeliveryOrder> = emptyList(),
    rentals: List<RentalOutstationBooking>,
    isBusy: Boolean,
    initialTab: Int = 0,
    activeOrderLock: CaptainActiveOrderLock? = null,
    batteryState: CaptainBatteryState = CaptainBatteryState(),
    completedParcelSettlement: ParcelDeliveryCompletionResult? = null,
    isSatellite: Boolean = false,
    onToggleSatellite: () -> Unit = {},
    captainLocation: GeoPoint? = null,
    onRequestCaptainGps: () -> Unit = {},
    onDismissParcelSettlement: () -> Unit = {},
    onShowLockedMessage: (String) -> Unit = {},
    onAcceptScheduled: (String) -> Unit,
    onCompleteScheduled: (String) -> Unit,
    onAcceptParcel: (String) -> Unit,
    onMarkParcelPickedUp: (String) -> Unit,
    onVerifyParcelPickupOtp: (orderId: String, enteredOtp: String, onResult: (Result<Unit>) -> Unit) -> Unit = { id, _, cb ->
        onMarkParcelPickedUp(id)
        cb(Result.success(Unit))
    },
    onMarkParcelDelivered: (String) -> Unit,
    onAcceptRental: (String) -> Unit,
    onCompleteRental: (String) -> Unit,
    onBack: () -> Unit
) {
    val lockedNonRideKind = activeOrderLock?.kind?.takeIf { it != CaptainActiveOrderKind.REGULAR_RIDE }
    val isStrictLockedToActiveOrder = activeOrderLock != null && lockedNonRideKind != null

    BackHandler {
        if (isStrictLockedToActiveOrder) {
            onShowLockedMessage("Please complete your active ${lockedNonRideKind!!.label} first.")
        } else {
            onBack()
        }
    }
    val context = LocalContext.current
    val dateFmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }
    val routingService = remember { BijnorRoutingService() }

    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) } // 0 = Scheduled, 1 = Parcels, 2 = Rentals
    val effectiveTab = if (isStrictLockedToActiveOrder) {
        lockedNonRideKind!!.serviceTabIndex ?: selectedTab
    } else {
        selectedTab
    }
    var cashConfirmParcel by remember { mutableStateOf<ParcelDeliveryOrder?>(null) }
    var otpVerifyParcel by remember { mutableStateOf<ParcelDeliveryOrder?>(null) }
    var parcelOtpInput by remember(otpVerifyParcel?.id) { mutableStateOf("") }
    var parcelOtpError by remember(otpVerifyParcel?.id) { mutableStateOf<String?>(null) }

    val canAcceptAnotherOrder = activeOrderLock == null && batteryState.canReceiveNewOrders
    val blockedAcceptLabel = when {
        activeOrderLock != null -> "Complete Active Order First"
        batteryState.isLowBatteryBlocked -> "Low Battery (<$MIN_CAPTAIN_BATTERY_PERCENT_FOR_ORDERS%)"
        else -> ""
    }
    val orderedScheduled = remember(scheduledRides, captainUid, isStrictLockedToActiveOrder, activeOrderLock?.orderId) {
        if (isStrictLockedToActiveOrder) {
            scheduledRides.filter { it.id == activeOrderLock?.orderId && it.assignedCaptainUid == captainUid }
        } else {
            scheduledRides.sortedByDescending { it.assignedCaptainUid == captainUid }
        }
    }
    val orderedParcels = remember(parcels, captainUid, isStrictLockedToActiveOrder, activeOrderLock?.orderId) {
        if (isStrictLockedToActiveOrder) {
            parcels.filter { it.id == activeOrderLock?.orderId && it.captainUid == captainUid }
        } else {
            parcels.sortedByDescending { it.captainUid == captainUid }
        }
    }
    val orderedRentals = remember(rentals, captainUid, isStrictLockedToActiveOrder, activeOrderLock?.orderId) {
        if (isStrictLockedToActiveOrder) {
            rentals.filter { it.id == activeOrderLock?.orderId && it.captainUid == captainUid }
        } else {
            rentals.sortedByDescending { it.captainUid == captainUid }
        }
    }

    val activeMineParcel = remember(orderedParcels, captainUid) {
        orderedParcels.firstOrNull { it.captainUid == captainUid }
    }
    val activeMineScheduled = remember(orderedScheduled, captainUid) {
        orderedScheduled.firstOrNull { it.assignedCaptainUid == captainUid }
    }
    val activeMineRental = remember(orderedRentals, captainUid) {
        orderedRentals.firstOrNull { it.captainUid == captainUid }
    }
    val activeMapPins = remember(effectiveTab, activeMineParcel, activeMineScheduled, activeMineRental) {
        when {
            effectiveTab == 1 && activeMineParcel != null -> {
                val pGeo = if (activeMineParcel.hasExactPickupPin()) {
                    GeoPoint(activeMineParcel.pickupLat, activeMineParcel.pickupLng)
                } else {
                    BijnorGeoFence.resolveKnownLocationPoint(activeMineParcel.pickupAddress)
                }
                val dGeo = if (activeMineParcel.hasExactDropPin()) {
                    GeoPoint(activeMineParcel.dropLat, activeMineParcel.dropLng)
                } else {
                    BijnorGeoFence.resolveKnownLocationPoint(activeMineParcel.dropAddress)
                }
                Triple(
                    pGeo,
                    dGeo,
                    if (activeMineParcel.status == ServiceBookingStatus.PICKED_UP.wireValue) "Navigate to Drop" else "Navigate to Pickup"
                )
            }
            effectiveTab == 0 && activeMineScheduled != null -> {
                val pGeo = if (activeMineScheduled.pickupLat != 0.0 && activeMineScheduled.pickupLng != 0.0) {
                    GeoPoint(activeMineScheduled.pickupLat, activeMineScheduled.pickupLng)
                } else {
                    BijnorGeoFence.resolveKnownLocationPoint(activeMineScheduled.pickupAddress)
                }
                val dGeo = if (activeMineScheduled.dropLat != 0.0 && activeMineScheduled.dropLng != 0.0) {
                    GeoPoint(activeMineScheduled.dropLat, activeMineScheduled.dropLng)
                } else {
                    BijnorGeoFence.resolveKnownLocationPoint(activeMineScheduled.dropAddress)
                }
                Triple(pGeo, dGeo, "Navigate to Pickup")
            }
            effectiveTab == 2 && activeMineRental != null -> {
                val pGeo = BijnorGeoFence.resolveKnownLocationPoint(activeMineRental.pickupAddress)
                    ?: BijnorGeoFence.DISTRICT_CENTER
                val dGeo = if (activeMineRental.dropAddress.isNotBlank()) {
                    BijnorGeoFence.resolveKnownLocationPoint(activeMineRental.dropAddress)
                } else {
                    null
                }
                Triple(pGeo, dGeo, "Navigate to Pickup")
            }
            else -> Triple(null, null, "")
        }
    }
    val activePickupGeo = activeMapPins.first
    val activeDropGeo = activeMapPins.second
    var activeRoutePoints by remember { mutableStateOf<List<GeoPoint>>(emptyList()) }
    LaunchedEffect(activePickupGeo, activeDropGeo) {
        activeRoutePoints = if (activePickupGeo != null && activeDropGeo != null) {
            routingService.fetchRoute(
                pickupLat = activePickupGeo.latitude,
                pickupLng = activePickupGeo.longitude,
                dropLat = activeDropGeo.latitude,
                dropLng = activeDropGeo.longitude
            ).points
        } else {
            emptyList()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Surface(color = CharcoalSurface, shadowElevation = 2.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (isStrictLockedToActiveOrder) 16.dp else 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isStrictLockedToActiveOrder) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("captain_service_orders_back")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Order In Progress",
                        tint = SawariAmberDark,
                        modifier = Modifier
                            .padding(end = 10.dp)
                            .size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isStrictLockedToActiveOrder) {
                            "Active ${lockedNonRideKind!!.label}"
                        } else {
                            "Extra Earning Orders"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = if (isStrictLockedToActiveOrder) {
                            "Complete this order first • Other features & ride search locked"
                        } else {
                            "Accept Scheduled Rides, Local Parcels & Rentals"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isStrictLockedToActiveOrder) SawariAmberDark else TextSecondary
                    )
                }
            }
        }

        // 3 Filter Tabs (hidden when strictly locked to an active order)
        if (!isStrictLockedToActiveOrder) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    label = { Text("Scheduled (${scheduledRides.size})", fontWeight = FontWeight.Bold, maxLines = 1) },
                    leadingIcon = { Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SawariAmberSurface,
                        selectedLabelColor = SawariAmberDark
                    ),
                    modifier = Modifier.testTag("captain_orders_tab_scheduled")
                )
                FilterChip(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    label = { Text("Parcels (${parcels.size})", fontWeight = FontWeight.Bold, maxLines = 1) },
                    leadingIcon = { Icon(Icons.Rounded.LocalShipping, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SawariEmeraldSurface,
                        selectedLabelColor = SawariEmeraldBright
                    ),
                    modifier = Modifier.testTag("captain_orders_tab_parcels")
                )
                FilterChip(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    label = { Text("Rentals (${rentals.size})", fontWeight = FontWeight.Bold, maxLines = 1) },
                    leadingIcon = { Icon(Icons.Rounded.Commute, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SawariBlueSurface,
                        selectedLabelColor = SawariBlue
                    ),
                    modifier = Modifier.testTag("captain_orders_tab_rentals")
                )
            }
        } else {
            Spacer(Modifier.height(8.dp))
        }

        if (activeOrderLock != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SawariAmberSurface,
                border = BorderStroke(1.25.dp, SawariAmber.copy(alpha = 0.75f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .testTag("service_orders_active_lock_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Active Order Lock",
                        tint = SawariAmberDark,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "${activeOrderLock.summaryTitle} in progress",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Please complete this ${activeOrderLock.kind.label} first. New orders stay locked until completion.",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        if (batteryState.isLowBatteryBlocked) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SawariCoralSurface,
                border = BorderStroke(1.25.dp, SawariCoral.copy(alpha = 0.7f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .testTag("service_orders_low_battery_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BatteryAlert,
                        contentDescription = "Low Battery Warning",
                        tint = SawariCoral,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Low Battery (${batteryState.levelPercent}%) — New Orders Paused",
                            style = MaterialTheme.typography.labelLarge,
                            color = SawariCoral,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Charge to $MIN_CAPTAIN_BATTERY_PERCENT_FOR_ORDERS%+ or plug in a charger to accept new bookings. Active orders can still be completed.",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        if (activePickupGeo != null || activeDropGeo != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .height(205.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clipToBounds()
                    .testTag("captain_service_active_route_map")
            ) {
                BijnorDistrictMapView(
                    pickupLatLng = activePickupGeo,
                    dropLatLng = activeDropGeo,
                    routePoints = activeRoutePoints,
                    onlineCaptains = emptyList(),
                    isSatellite = isSatellite,
                    pinMode = PinSelectionMode.NONE,
                    interactivePins = false,
                    onToggleSatellite = onToggleSatellite,
                    onPinMoved = { _, _ -> },
                    onRequestGpsCenter = onRequestCaptainGps,
                    activeCaptainLocation = captainLocation,
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CharcoalSurface.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, SawariEmerald.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = SawariEmeraldBright,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (activeMineParcel != null && activeMineParcel.hasExactPickupPin() && activeMineParcel.hasExactDropPin()) {
                                "Exact Pickup & Drop Map Pins"
                            } else {
                                "Pickup → Drop Route"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("captain_service_orders_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (effectiveTab) {
                0 -> {
                    if (!featureConfig.scheduledRidesEnabled || orderedScheduled.isEmpty()) {
                        item(key = "empty_sched") {
                            EmptyServiceOrdersCard("No open Scheduled Rides right now.")
                        }
                    } else {
                        items(orderedScheduled, key = { it.id }) { booking ->
                            val isMine = booking.assignedCaptainUid == captainUid
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = CharcoalSurface,
                                border = BorderStroke(1.dp, if (isMine) SawariEmerald else SawariAmber.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = if (booking.scheduledForMillis > 0L) dateFmt.format(Date(booking.scheduledForMillis)) else "Scheduled",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = SawariAmberDark,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = "₹${booking.estimatedFareInr}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = SawariEmerald,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                    Text("${BookingCategory.fromRaw(booking.bookingCategory, booking.vehicleType).displayName} • ${booking.passengerName}", style = MaterialTheme.typography.labelLarge, color = TextPrimary, fontWeight = FontWeight.Bold)
                                    Text("Pickup: ${booking.pickupAddress}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    Text("Drop: ${booking.dropAddress}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                    if (booking.notes.isNotBlank()) {
                                        Text("Note: ${booking.notes}", style = MaterialTheme.typography.labelSmall, color = SawariBlue)
                                    }

                                    if (isMine) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = {
                                                    launchMapNavigation(
                                                        context = context,
                                                        lat = booking.pickupLat,
                                                        lng = booking.pickupLng,
                                                        fallbackAddress = booking.pickupAddress,
                                                        label = "Scheduled Pickup"
                                                    )
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("scheduled_nav_pickup_${booking.id}")
                                            ) {
                                                Icon(Icons.Rounded.Navigation, contentDescription = "Navigate to Pickup", tint = SawariBlue, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Pickup Map", color = SawariBlue, fontWeight = FontWeight.Bold)
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    launchMapNavigation(
                                                        context = context,
                                                        lat = booking.dropLat,
                                                        lng = booking.dropLng,
                                                        fallbackAddress = booking.dropAddress,
                                                        label = "Scheduled Drop"
                                                    )
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("scheduled_nav_drop_${booking.id}")
                                            ) {
                                                Icon(Icons.Rounded.Navigation, contentDescription = "Navigate to Drop", tint = SawariCoral, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Drop Map", color = SawariCoral, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }

                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (isMine && booking.passengerPhone.isNotBlank()) {
                                            OutlinedButton(
                                                onClick = {
                                                    val dialNum = formatIndianDialNumber(booking.passengerPhone)
                                                    if (dialNum.isNotBlank()) {
                                                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$dialNum")))
                                                    }
                                                },
                                                modifier = Modifier.height(48.dp)
                                            ) {
                                                Icon(Icons.Rounded.Call, contentDescription = "Call Passenger", tint = SawariEmerald, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Call", color = SawariEmerald, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                        Button(
                                            onClick = { if (isMine) onCompleteScheduled(booking.id) else onAcceptScheduled(booking.id) },
                                            enabled = !isBusy && (isMine || canAcceptAnotherOrder),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (isMine) SawariEmerald else SawariAmber,
                                                contentColor = if (isMine) MaterialTheme.colorScheme.onSecondary else OnAmberText
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                        ) {
                                            Text(
                                                text = when {
                                                    isMine -> "Mark Completed"
                                                    !canAcceptAnotherOrder -> blockedAcceptLabel
                                                    else -> "Accept Scheduled Ride"
                                                },
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    if (!featureConfig.parcelDeliveryEnabled || orderedParcels.isEmpty()) {
                        item(key = "empty_parcels") {
                            EmptyServiceOrdersCard("No open Parcel Delivery orders right now.")
                        }
                    } else {
                        items(orderedParcels, key = { it.id }) { parcel ->
                            val isMine = parcel.captainUid == captainUid
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = CharcoalSurface,
                                border = BorderStroke(1.dp, if (isMine) SawariEmerald else SawariBlue.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("${parcel.itemCategory} • ${parcel.effectiveVehicleDisplayName} • ${parcel.effectiveWeightLabel}", style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                                        Text("₹${parcel.fareInr}", style = MaterialTheme.typography.titleMedium, color = SawariEmerald, fontWeight = FontWeight.ExtraBold)
                                    }
                                    if (parcel.hasExactPickupPin() && parcel.hasExactDropPin()) {
                                        Surface(
                                            shape = CircleShape,
                                            color = SawariEmeraldSurface
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.LocationOn,
                                                    contentDescription = null,
                                                    tint = SawariEmeraldBright,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = "Exact Map Pin",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = SawariEmeraldBright,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                            }
                                        }
                                    }
                                    Text("Pickup: ${parcel.pickupAddress}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    Text("Drop: ${parcel.dropAddress}", style = MaterialTheme.typography.bodySmall, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                                    if (parcel.dimensionsLabel.isNotBlank()) {
                                        Text(
                                            text = "Size: ${parcel.dimensionsLabel} • ${String.format(Locale.US, "%.1f", parcel.distanceKm)} km",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SawariAmberDark,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text("Sender: ${parcel.senderName} • Receiver: ${parcel.receiverName}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    if (parcel.instructions.isNotBlank()) {
                                        Text("Note: ${parcel.instructions}", style = MaterialTheme.typography.labelSmall, color = SawariBlue)
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = ElevatedCard,
                                        border = BorderStroke(1.dp, SawariEmerald.copy(alpha = 0.35f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Total Cash to Collect",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = TextSecondary,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "₹${parcel.fareInr}",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = SawariEmeraldBright,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }

                                    if (isMine) {
                                        val isPickedUp = parcel.status == ServiceBookingStatus.PICKED_UP.wireValue
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = {
                                                    if (isPickedUp) {
                                                        launchMapNavigation(
                                                            context = context,
                                                            lat = parcel.dropLat,
                                                            lng = parcel.dropLng,
                                                            fallbackAddress = parcel.dropAddress,
                                                            label = "Parcel Drop"
                                                        )
                                                    } else {
                                                        launchMapNavigation(
                                                            context = context,
                                                            lat = parcel.pickupLat,
                                                            lng = parcel.pickupLng,
                                                            fallbackAddress = parcel.pickupAddress,
                                                            label = "Parcel Pickup"
                                                        )
                                                    }
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("parcel_navigate_primary_${parcel.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Navigation,
                                                    contentDescription = if (isPickedUp) "Navigate to Drop" else "Navigate to Pickup",
                                                    tint = if (isPickedUp) SawariCoral else SawariBlue,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    text = if (isPickedUp) "Navigate to Drop (Map)" else "Navigate to Pickup (Map)",
                                                    color = if (isPickedUp) SawariCoral else SawariBlue,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    if (isPickedUp) {
                                                        launchMapNavigation(
                                                            context = context,
                                                            lat = parcel.pickupLat,
                                                            lng = parcel.pickupLng,
                                                            fallbackAddress = parcel.pickupAddress,
                                                            label = "Parcel Pickup"
                                                        )
                                                    } else {
                                                        launchMapNavigation(
                                                            context = context,
                                                            lat = parcel.dropLat,
                                                            lng = parcel.dropLng,
                                                            fallbackAddress = parcel.dropAddress,
                                                            label = "Parcel Drop"
                                                        )
                                                    }
                                                },
                                                modifier = Modifier
                                                    .height(48.dp)
                                                    .testTag("parcel_navigate_secondary_${parcel.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.LocationOn,
                                                    contentDescription = if (isPickedUp) "Pickup Map" else "Drop Map",
                                                    tint = TextSecondary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.width(3.dp))
                                                Text(
                                                    text = if (isPickedUp) "Pickup" else "Drop",
                                                    color = TextSecondary,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }

                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (isMine) {
                                            val phoneToCall = if (parcel.status == ServiceBookingStatus.PICKED_UP.wireValue) {
                                                parcel.receiverPhone
                                            } else {
                                                parcel.senderPhone
                                            }
                                            if (phoneToCall.isNotBlank()) {
                                                OutlinedButton(
                                                    onClick = {
                                                        val dialNum = formatIndianDialNumber(phoneToCall)
                                                        if (dialNum.isNotBlank()) {
                                                            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$dialNum")))
                                                        }
                                                    },
                                                    modifier = Modifier.height(48.dp)
                                                ) {
                                                    Icon(Icons.Rounded.Call, contentDescription = "Call", tint = SawariEmerald, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(if (parcel.status == ServiceBookingStatus.PICKED_UP.wireValue) "Receiver" else "Sender", color = SawariEmerald, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                        Button(
                                            onClick = {
                                                when {
                                                    !isMine -> onAcceptParcel(parcel.id)
                                                    parcel.status == ServiceBookingStatus.ACCEPTED.wireValue -> {
                                                        otpVerifyParcel = parcel
                                                        parcelOtpInput = ""
                                                        parcelOtpError = null
                                                    }
                                                    else -> cashConfirmParcel = parcel
                                                }
                                            },
                                            enabled = !isBusy && (isMine || canAcceptAnotherOrder),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (isMine) SawariEmerald else SawariAmber,
                                                contentColor = if (isMine) MaterialTheme.colorScheme.onSecondary else OnAmberText
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("parcel_action_button_${parcel.id}")
                                        ) {
                                            Text(
                                                text = when {
                                                    !isMine && !canAcceptAnotherOrder -> blockedAcceptLabel
                                                    !isMine -> "Accept Parcel (₹${parcel.fareInr})"
                                                    parcel.status == ServiceBookingStatus.ACCEPTED.wireValue -> "Arrived • Enter Pickup OTP"
                                                    else -> "Collect ₹${parcel.fareInr} & Deliver"
                                                },
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (!isStrictLockedToActiveOrder && parcelHistory.isNotEmpty()) {
                        item(key = "captain_parcel_history_header") {
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Parcel Delivery History (${parcelHistory.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "Delivered: ${parcelHistory.count { it.status == ServiceBookingStatus.DELIVERED.wireValue || it.status == ServiceBookingStatus.COMPLETED.wireValue }}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SawariEmeraldBright,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        items(parcelHistory, key = { "history_${it.id}" }) { histParcel ->
                            val isCancelled = histParcel.status == ServiceBookingStatus.CANCELLED.wireValue
                            val statusColor = if (isCancelled) SawariCoral else SawariEmerald
                            val baseFare = if (histParcel.baseFareDeductedInr > 0L) {
                                histParcel.baseFareDeductedInr
                            } else {
                                histParcel.effectiveBaseFareInr(featureConfig.parcelSettings)
                            }
                            val netEarning = if (histParcel.captainEarningInr > 0L) {
                                histParcel.captainEarningInr
                            } else {
                                histParcel.effectiveCaptainEarningInr(featureConfig.parcelSettings)
                            }
                            val ts = maxOf(histParcel.updatedAt, histParcel.createdAt)
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = CharcoalSurface,
                                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("service_orders_parcel_history_${histParcel.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${histParcel.itemCategory} • ${histParcel.effectiveVehicleDisplayName} • ${histParcel.effectiveWeightLabel}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Surface(shape = CircleShape, color = statusColor.copy(alpha = 0.16f)) {
                                            Text(
                                                text = if (isCancelled) "CANCELLED" else "+₹$netEarning • DELIVERED",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = statusColor,
                                                fontWeight = FontWeight.ExtraBold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    if (ts > 0L) {
                                        Text(
                                            text = dateFmt.format(Date(ts)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                    }
                                    Text("Pickup: ${histParcel.pickupAddress}", style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("Drop: ${histParcel.dropAddress}", style = MaterialTheme.typography.bodySmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (!isCancelled) {
                                        Text(
                                            text = "Cash Collected: ₹${histParcel.fareInr} • Base Fee: -₹$baseFare • Net Earning: ₹$netEarning",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SawariEmeraldBright,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = "Sender: ${histParcel.senderName} • Receiver: ${histParcel.receiverName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                else -> {
                    if (!featureConfig.rentalsOutstationEnabled || orderedRentals.isEmpty()) {
                        item(key = "empty_rentals") {
                            EmptyServiceOrdersCard("No open Rental or Outstation bookings right now.")
                        }
                    } else {
                        items(orderedRentals, key = { it.id }) { booking ->
                            val isMine = booking.captainUid == captainUid
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = CharcoalSurface,
                                border = BorderStroke(1.dp, if (isMine) SawariEmerald else SawariBlue.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(booking.packageTitle, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                                        Text("₹${booking.fareInr}", style = MaterialTheme.typography.titleMedium, color = SawariEmerald, fontWeight = FontWeight.ExtraBold)
                                    }
                                    Text("${VehicleType.fromRaw(booking.vehicleType).displayName} • ${booking.passengerName}", style = MaterialTheme.typography.labelLarge, color = SawariBlue, fontWeight = FontWeight.Bold)
                                    Text("Pickup: ${booking.pickupAddress}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    if (booking.dropAddress.isNotBlank()) {
                                        Text("Drop: ${booking.dropAddress}", style = MaterialTheme.typography.bodySmall, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                                    }
                                    if (booking.notes.isNotBlank()) {
                                        Text("Note: ${booking.notes}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    }

                                    if (isMine && booking.pickupAddress.isNotBlank()) {
                                        OutlinedButton(
                                            onClick = {
                                                launchMapNavigation(
                                                    context = context,
                                                    lat = 0.0,
                                                    lng = 0.0,
                                                    fallbackAddress = booking.pickupAddress,
                                                    label = "Rental Pickup"
                                                )
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("rental_nav_pickup_${booking.id}")
                                        ) {
                                            Icon(Icons.Rounded.Navigation, contentDescription = "Navigate to Pickup", tint = SawariBlue, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Navigate to Pickup (Map)", color = SawariBlue, fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (isMine && booking.passengerPhone.isNotBlank()) {
                                            OutlinedButton(
                                                onClick = {
                                                    val dialNum = formatIndianDialNumber(booking.passengerPhone)
                                                    if (dialNum.isNotBlank()) {
                                                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$dialNum")))
                                                    }
                                                },
                                                modifier = Modifier.height(48.dp)
                                            ) {
                                                Icon(Icons.Rounded.Call, contentDescription = "Call Passenger", tint = SawariEmerald, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Call", color = SawariEmerald, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                        Button(
                                            onClick = { if (isMine) onCompleteRental(booking.id) else onAcceptRental(booking.id) },
                                            enabled = !isBusy && (isMine || canAcceptAnotherOrder),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (isMine) SawariEmerald else SawariAmber,
                                                contentColor = if (isMine) MaterialTheme.colorScheme.onSecondary else OnAmberText
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                        ) {
                                            Text(
                                                text = when {
                                                    isMine -> "Mark Trip Completed"
                                                    !canAcceptAnotherOrder -> blockedAcceptLabel
                                                    else -> "Accept Booking (₹${booking.fareInr})"
                                                },
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val confirmParcel = cashConfirmParcel
    if (confirmParcel != null) {
        AlertDialog(
            onDismissRequest = { cashConfirmParcel = null },
            containerColor = CharcoalSurface,
            title = {
                Text(
                    text = "Confirm Cash Collection & Delivery",
                    style = MaterialTheme.typography.titleMedium,
                    color = SawariEmeraldBright,
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "${confirmParcel.itemCategory} • ${confirmParcel.effectiveVehicleDisplayName} • ${String.format(Locale.US, "%.1f", confirmParcel.distanceKm)} km",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SawariEmeraldSurface,
                        border = BorderStroke(1.25.dp, SawariEmerald.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Total Cash to Collect",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "₹${confirmParcel.fareInr}",
                                style = MaterialTheme.typography.headlineSmall,
                                color = SawariEmeraldBright,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                    Text(
                        text = "Please collect ₹${confirmParcel.fareInr} in cash from the customer before confirming parcel delivery.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val idToDeliver = confirmParcel.id
                        cashConfirmParcel = null
                        onMarkParcelDelivered(idToDeliver)
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = SawariEmerald, contentColor = MaterialTheme.colorScheme.onSecondary),
                    modifier = Modifier.testTag("confirm_parcel_cash_deliver_button")
                ) {
                    Text("Cash Collected & Deliver", fontWeight = FontWeight.ExtraBold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { cashConfirmParcel = null },
                    modifier = Modifier.testTag("cancel_parcel_cash_deliver_button")
                ) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    if (completedParcelSettlement != null) {
        AlertDialog(
            onDismissRequest = onDismissParcelSettlement,
            containerColor = CharcoalSurface,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Parcel Delivered",
                        tint = SawariEmeraldBright,
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = "Parcel Delivered!",
                        style = MaterialTheme.typography.titleLarge,
                        color = SawariEmeraldBright,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ElevatedCard,
                        border = BorderStroke(1.dp, SawariEmerald.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Cash Collected", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                Text(
                                    text = "₹${completedParcelSettlement.cashCollectedInr}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Platform Base Fare (Wallet Debit)", style = MaterialTheme.typography.bodySmall, color = SawariCoral)
                                Text(
                                    text = "-₹${completedParcelSettlement.baseFareDeductedInr}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = SawariCoral,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            HorizontalDivider(color = GlassBorder)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    text = "Your Net Earning",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = SawariEmeraldBright,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "₹${completedParcelSettlement.captainNetEarningInr}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = SawariEmeraldBright,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SawariEmeraldSurface,
                        border = BorderStroke(1.dp, SawariEmerald.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Congratulations! Your net earning for this parcel delivery is ₹${completedParcelSettlement.captainNetEarningInr}.",
                            style = MaterialTheme.typography.labelLarge,
                            color = SawariEmeraldBright,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }

                    if (completedParcelSettlement.autoOffDutyTriggered) {
                        Text(
                            text = "Auto Off-Duty triggered: Wallet balance (${formatSignedInr(completedParcelSettlement.projectedCaptainWalletBalanceInr)}) dropped below ${formatSignedInr(completedParcelSettlement.maxNegativeLimitInr)}. Top up to go On-Duty again.",
                            style = MaterialTheme.typography.labelSmall,
                            color = SawariCoral,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = onDismissParcelSettlement,
                    colors = ButtonDefaults.buttonColors(containerColor = SawariEmerald, contentColor = MaterialTheme.colorScheme.onSecondary),
                    modifier = Modifier.testTag("parcel_settlement_done_button")
                ) {
                    Text("Done", fontWeight = FontWeight.ExtraBold)
                }
            }
        )
    }

    val verifyParcel = otpVerifyParcel
    if (verifyParcel != null) {
        AlertDialog(
            onDismissRequest = {
                otpVerifyParcel = null
                parcelOtpError = null
            },
            containerColor = CharcoalSurface,
            title = {
                Text(
                    text = "Enter Parcel Pickup OTP",
                    color = TextPrimary,
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${verifyParcel.itemCategory} • ${verifyParcel.senderName.ifBlank { "Customer" }} se 4-digit OTP pooch kar dalein.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    OtpInputField(
                        otpValue = parcelOtpInput,
                        onOtpChange = {
                            parcelOtpInput = it
                            parcelOtpError = null
                        },
                        expectedLength = 4,
                        label = "Enter 4-Digit Parcel OTP",
                        testTag = "captain_parcel_otp_input"
                    )
                    if (!parcelOtpError.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SawariCoralSurface,
                            border = BorderStroke(1.dp, SawariCoral),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("captain_parcel_otp_error")
                        ) {
                            Text(
                                text = parcelOtpError.orEmpty(),
                                style = MaterialTheme.typography.labelMedium,
                                color = SawariCoral,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onVerifyParcelPickupOtp(verifyParcel.id, parcelOtpInput) { result ->
                            if (result.isSuccess) {
                                otpVerifyParcel = null
                                parcelOtpInput = ""
                                parcelOtpError = null
                            } else {
                                parcelOtpError = result.exceptionOrNull()?.localizedMessage
                                    ?.takeIf { it.isNotBlank() }
                                    ?: "Invalid OTP"
                            }
                        }
                    },
                    enabled = parcelOtpInput.length == 4 && !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = SawariEmerald, contentColor = MaterialTheme.colorScheme.onSecondary),
                    modifier = Modifier.testTag("confirm_parcel_otp_button")
                ) {
                    Text("Verify & Start Parcel", fontWeight = FontWeight.ExtraBold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        otpVerifyParcel = null
                        parcelOtpError = null
                    }
                ) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun EmptyServiceOrdersCard(message: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CharcoalSurface,
        border = BorderStroke(1.dp, GlassBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(30.dp))
            Text(message, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
    }
}
