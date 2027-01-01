package Sawari.com.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CameraAlt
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import java.io.File
import Sawari.com.geo.BijnorGeoFence
import Sawari.com.geo.BijnorRoutingService
import Sawari.com.geo.GeoPoint
import Sawari.com.model.BookingCategory
import Sawari.com.model.CaptainActiveOrderKind
import Sawari.com.model.CaptainActiveOrderLock
import Sawari.com.model.CaptainBatteryState
import Sawari.com.model.DispatchRequest
import Sawari.com.model.MIN_CAPTAIN_BATTERY_PERCENT_FOR_ORDERS
import Sawari.com.model.OperationsSettings
import Sawari.com.model.ParcelDeliveryCompletionResult
import Sawari.com.model.ParcelDeliveryOrder
import Sawari.com.model.RentalOutstationBooking
import Sawari.com.model.SawariFeatureConfig
import Sawari.com.model.SawariRide
import Sawari.com.model.ScheduledRideBooking
import Sawari.com.model.ServiceBookingStatus
import Sawari.com.model.VehicleType
import Sawari.com.model.calculateServiceOrderSettlement
import Sawari.com.model.formatIndianDialNumber
import Sawari.com.model.formatSignedInr
import Sawari.com.model.computeCaptainDailyGoalProgress
import Sawari.com.model.rankLiveDemandHotspots
import Sawari.com.util.SawariPaymentQrGenerator
import Sawari.com.ui.components.BijnorDistrictMapView
import Sawari.com.ui.components.OtpInputField
import Sawari.com.ui.components.Sawari3DGlassCard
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
import Sawari.com.util.ImageCompressor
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
    val strings = LocalSawariStrings.current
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
                    text = strings.tr("Set Daily Earnings Goal", "दैनिक कमाई लक्ष्य सेट करें"),
                    color = TextPrimary,
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = strings.tr(
                            "Choose how much you want to earn today. Sawari tracks your progress automatically.",
                            "चुनें कि आप आज कितना कमाना चाहते हैं। सवारी आपकी प्रगति अपने आप ट्रैक करता है।"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = goalInput,
                        onValueChange = { goalInput = it.filter { ch -> ch.isDigit() }.take(5) },
                        label = { Text(strings.tr("Daily Target (₹)", "दैनिक लक्ष्य (₹)")) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("captain_daily_goal_input")
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(500L, 800L, 1200L, 1500L).forEach { preset ->
                            FilterChip(
                                selected = goalInput == preset.toString(),
                                onClick = { goalInput = preset.toString() },
                                label = { Text("₹$preset", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false) }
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
                    Text(strings.tr("Save Goal", "लक्ष्य सहेजें"), fontWeight = FontWeight.ExtraBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditGoalDialog = false }) {
                    Text(strings.cancel, color = TextSecondary)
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
                        contentDescription = strings.tr("Daily Earnings Goal", "दैनिक कमाई लक्ष्य"),
                        tint = if (goalProgress.isGoalReached) SawariEmerald else SawariAmberDark,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = strings.tr("Today's Earnings Goal", "आज की कमाई का लक्ष्य"),
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                TextButton(
                    onClick = { showEditGoalDialog = true },
                    modifier = Modifier.testTag("captain_edit_goal_button")
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = strings.tr("Edit Goal", "लक्ष्य बदलें"), tint = SawariBlue, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.tr("Edit Goal", "लक्ष्य बदलें"), color = SawariBlue, fontWeight = FontWeight.Bold)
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
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    softWrap = false
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (goalProgress.isGoalReached) {
                        strings.tr("Goal Reached! (${goalProgress.todayCompletedRides} rides)", "लक्ष्य पूरा! (${goalProgress.todayCompletedRides} सवारी)")
                    } else {
                        strings.tr("₹${goalProgress.remainingInr} left • ${goalProgress.todayCompletedRides} rides", "₹${goalProgress.remainingInr} बाकी • ${goalProgress.todayCompletedRides} सवारी")
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (goalProgress.isGoalReached) SawariEmeraldBright else TextSecondary,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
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
                    contentDescription = strings.tr("High Demand Areas", "अधिक माँग वाले क्षेत्र"),
                    tint = SawariCoral,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = strings.tr("High-Demand Hotspots (Live)", "हाई-डिमांड हॉटस्पॉट (लाइव)"),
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
                                        val localizedBadge = when (spot.demandBadge.uppercase(Locale.ROOT)) {
                                            "SURGE" -> strings.tr("SURGE", "सर्ज")
                                            "HIGH" -> strings.tr("HIGH", "अधिक माँग")
                                            "BUSY" -> strings.tr("BUSY", "व्यस्त")
                                            else -> strings.tr(spot.demandBadge, "सामान्य")
                                        }
                                        Text(
                                            text = if (spot.liveOpenRequestsNearby > 0) {
                                                "$localizedBadge • ${spot.liveOpenRequestsNearby} ${strings.tr("Live", "लाइव")}"
                                            } else {
                                                localizedBadge
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = badgeColor,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "${spot.config.areaNote.ifBlank { strings.tr("High rider demand", "यात्रियों की अधिक माँग") }} • ${spot.config.peakHoursHint}",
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
                                    contentDescription = strings.tr("Navigate to ${spot.config.name}", "${spot.config.name} पर नेविगेट करें"),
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
    scheduledEnabled: Boolean = true,
    parcelEnabled: Boolean = true,
    rentalEnabled: Boolean = true,
    onOpenServiceOrders: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalSawariStrings.current
    val activeLabels = buildList {
        if (scheduledEnabled) add(strings.tr("Scheduled", "शेड्यूल्ड"))
        if (parcelEnabled) add(strings.tr("Parcel", "पार्सल"))
        if (rentalEnabled) add(strings.tr("Rental", "रेंटल"))
    }
    if (activeLabels.isEmpty()) return

    val activeCountLabels = buildList {
        if (scheduledEnabled) add(strings.tr("$openScheduledCount Scheduled", "$openScheduledCount शेड्यूल्ड"))
        if (parcelEnabled) add(strings.tr("$openParcelCount Parcel", "$openParcelCount पार्सल"))
        if (rentalEnabled) add(strings.tr("$openRentalCount Rental", "$openRentalCount रेंटल"))
    }
    val totalOpen = (if (scheduledEnabled) openScheduledCount else 0) +
        (if (parcelEnabled) openParcelCount else 0) +
        (if (rentalEnabled) openRentalCount else 0)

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
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (totalOpen > 0) SawariEmeraldSurface else SawariBlueSurface),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocalShipping,
                    contentDescription = strings.tr("Extra Earning Orders", "अतिरिक्त कमाई ऑर्डर"),
                    tint = if (totalOpen > 0) SawariEmerald else SawariBlue,
                    modifier = Modifier.size(21.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = activeLabels.joinToString(" • "),
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (totalOpen > 0) {
                        activeCountLabels.joinToString(" • ")
                    } else {
                        strings.tr(
                            "View & accept ${activeLabels.joinToString(", ").lowercase()} orders",
                            "${activeLabels.joinToString(", ")} ऑर्डर देखें और स्वीकार करें"
                        )
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (totalOpen > 0) SawariEmeraldBright else TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                shape = CircleShape,
                color = if (totalOpen > 0) SawariEmerald else SawariBlue
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = strings.tr("Open Extra Orders", "अतिरिक्त ऑर्डर खोलें"),
                    tint = Color.White,
                    modifier = Modifier
                        .padding(7.dp)
                        .size(16.dp)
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
    operationsSettings: OperationsSettings = OperationsSettings(),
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
    onCompressUri: (Context, Uri, (String) -> Unit) -> Unit = { _, _, _ -> },
    onDismissParcelSettlement: () -> Unit = {},
    onShowLockedMessage: (String) -> Unit = {},
    onAcceptScheduled: (String) -> Unit,
    onCompleteScheduled: (String) -> Unit,
    onCompleteScheduledWithPayment: (bookingId: String, isOnlineQr: Boolean) -> Unit = { id, _ -> onCompleteScheduled(id) },
    onAcceptParcel: (String) -> Unit,
    onMarkParcelPickedUp: (String) -> Unit,
    onVerifyParcelPickupOtp: (orderId: String, enteredOtp: String, pickupPhotoBase64: String, onResult: (Result<Unit>) -> Unit) -> Unit = { id, _, _, cb ->
        onMarkParcelPickedUp(id)
        cb(Result.success(Unit))
    },
    onMarkParcelDelivered: (orderId: String, dropPhotoBase64: String) -> Unit,
    onMarkParcelDeliveredOnlineQr: (orderId: String, dropPhotoBase64: String) -> Unit = { _, _ -> },
    onAcceptRental: (String) -> Unit,
    onCompleteRental: (String) -> Unit,
    onCompleteRentalWithPayment: (bookingId: String, isOnlineQr: Boolean) -> Unit = { id, _ -> onCompleteRental(id) },
    onBack: () -> Unit
) {
    val strings = LocalSawariStrings.current
    val lockedNonRideKind = activeOrderLock?.kind?.takeIf { it != CaptainActiveOrderKind.REGULAR_RIDE }
    val isStrictLockedToActiveOrder = activeOrderLock != null && lockedNonRideKind != null

    BackHandler {
        if (lockedNonRideKind != null) {
            onShowLockedMessage(
                strings.tr(
                    "Please complete your active ${lockedNonRideKind.label} first.",
                    "कृपया पहले अपना सक्रिय ${lockedNonRideKind.localizedLabel(strings.language)} पूरा करें।"
                )
            )
        } else {
            onBack()
        }
    }
    val context = LocalContext.current
    val dateFmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }
    val routingService = remember { BijnorRoutingService() }

    val enabledTabIndices = remember(
        featureConfig.scheduledRidesEnabled,
        featureConfig.parcelDeliveryEnabled,
        featureConfig.rentalsOutstationEnabled
    ) {
        buildList {
            if (featureConfig.scheduledRidesEnabled) add(0)
            if (featureConfig.parcelDeliveryEnabled) add(1)
            if (featureConfig.rentalsOutstationEnabled) add(2)
        }
    }
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) } // 0 = Scheduled, 1 = Parcels, 2 = Rentals
    LaunchedEffect(enabledTabIndices, isStrictLockedToActiveOrder) {
        if (!isStrictLockedToActiveOrder && enabledTabIndices.isNotEmpty() && selectedTab !in enabledTabIndices) {
            selectedTab = enabledTabIndices.first()
        }
    }
    val effectiveTab = when {
        lockedNonRideKind != null -> lockedNonRideKind.serviceTabIndex ?: selectedTab
        enabledTabIndices.isNotEmpty() && selectedTab !in enabledTabIndices -> enabledTabIndices.first()
        else -> selectedTab
    }
    var cashConfirmParcel by remember { mutableStateOf<ParcelDeliveryOrder?>(null) }
    var paymentConfirmScheduled by remember { mutableStateOf<ScheduledRideBooking?>(null) }
    var paymentConfirmRental by remember { mutableStateOf<RentalOutstationBooking?>(null) }
    var otpVerifyParcel by remember { mutableStateOf<ParcelDeliveryOrder?>(null) }
    var parcelOtpInput by remember(otpVerifyParcel?.id) { mutableStateOf("") }
    var parcelOtpError by remember(otpVerifyParcel?.id) { mutableStateOf<String?>(null) }
    var pickupParcelPhotoBase64 by remember(otpVerifyParcel?.id) { mutableStateOf("") }
    var dropParcelPhotoBase64 by remember(cashConfirmParcel?.id) { mutableStateOf("") }
    var dropPhotoError by remember(cashConfirmParcel?.id) { mutableStateOf<String?>(null) }
    var activeParcelCameraSlot by remember { mutableStateOf("") } // "pickup" or "drop"

    val pickupCameraUri = remember {
        val file = File(context.cacheDir, "parcel_pickup_capture.jpg")
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }
    val dropCameraUri = remember {
        val file = File(context.cacheDir, "parcel_drop_capture.jpg")
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }
    val parcelTakePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            val slot = activeParcelCameraSlot
            val targetUri = if (slot == "drop") dropCameraUri else pickupCameraUri
            onCompressUri(context, targetUri) { compressed ->
                if (slot == "drop") {
                    dropParcelPhotoBase64 = compressed
                    dropPhotoError = null
                } else {
                    pickupParcelPhotoBase64 = compressed
                    parcelOtpError = null
                }
            }
        }
    }
    val parcelCameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val targetUri = if (activeParcelCameraSlot == "drop") dropCameraUri else pickupCameraUri
            parcelTakePictureLauncher.launch(targetUri)
        } else {
            if (activeParcelCameraSlot == "drop") {
                dropPhotoError = strings.tr(
                    "Camera permission is required to capture parcel Drop photo.",
                    "पार्सल ड्रॉप फ़ोटो लेने के लिए कैमरा अनुमति आवश्यक है।"
                )
            } else {
                parcelOtpError = strings.tr(
                    "Camera permission is required to capture parcel Pickup photo.",
                    "पार्सल पिकअप फ़ोटो लेने के लिए कैमरा अनुमति आवश्यक है।"
                )
            }
        }
    }
    fun launchParcelPhotoCamera(slot: String) {
        activeParcelCameraSlot = slot
        val targetUri = if (slot == "drop") dropCameraUri else pickupCameraUri
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            parcelTakePictureLauncher.launch(targetUri)
        } else {
            parcelCameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val canAcceptAnotherOrder = activeOrderLock == null && batteryState.canReceiveNewOrders
    val blockedAcceptLabel = when {
        activeOrderLock != null -> strings.tr("Complete Active Order First", "पहले सक्रिय ऑर्डर पूरा करें")
        batteryState.isLowBatteryBlocked -> strings.tr("Low Battery (<$MIN_CAPTAIN_BATTERY_PERCENT_FOR_ORDERS%)", "कम बैटरी (<$MIN_CAPTAIN_BATTERY_PERCENT_FOR_ORDERS%)")
        else -> ""
    }
    val lockedOrderId = activeOrderLock?.orderId
    val orderedScheduled = remember(scheduledRides, captainUid, isStrictLockedToActiveOrder, lockedOrderId) {
        if (isStrictLockedToActiveOrder && lockedOrderId != null) {
            scheduledRides.filter { it.id == lockedOrderId && it.assignedCaptainUid == captainUid }
        } else {
            scheduledRides.sortedByDescending { it.assignedCaptainUid == captainUid }
        }
    }
    val orderedParcels = remember(parcels, captainUid, isStrictLockedToActiveOrder, lockedOrderId) {
        if (isStrictLockedToActiveOrder && lockedOrderId != null) {
            parcels.filter { it.id == lockedOrderId && it.captainUid == captainUid }
        } else {
            parcels.sortedByDescending { it.captainUid == captainUid }
        }
    }
    val orderedRentals = remember(rentals, captainUid, isStrictLockedToActiveOrder, lockedOrderId) {
        if (isStrictLockedToActiveOrder && lockedOrderId != null) {
            rentals.filter { it.id == lockedOrderId && it.captainUid == captainUid }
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
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back, tint = TextPrimary)
                    }
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = strings.tr("Order In Progress", "ऑर्डर प्रगति पर है"),
                        tint = SawariAmberDark,
                        modifier = Modifier
                            .padding(end = 10.dp)
                            .size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (lockedNonRideKind != null) {
                            strings.tr("Active ${lockedNonRideKind.label}", "सक्रिय ${lockedNonRideKind.localizedLabel(strings.language)}")
                        } else {
                            strings.tr("Extra Earning Orders", "अतिरिक्त कमाई ऑर्डर")
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = if (isStrictLockedToActiveOrder) {
                            strings.tr(
                                "Complete this order first • Other features & ride search locked",
                                "पहले यह ऑर्डर पूरा करें • अन्य सेवाएँ व राइड खोज लॉक हैं"
                            )
                        } else {
                            val enabledNames = buildList {
                                if (featureConfig.scheduledRidesEnabled) add(strings.tr("Scheduled Rides", "शेड्यूल्ड राइड"))
                                if (featureConfig.parcelDeliveryEnabled) add(strings.tr("Local Parcels", "लोकल पार्सल"))
                                if (featureConfig.rentalsOutstationEnabled) add(strings.tr("Rentals", "रेंटल"))
                            }
                            if (enabledNames.isNotEmpty()) {
                                strings.tr("Accept ${enabledNames.joinToString(", ")}", "${enabledNames.joinToString(", ")} स्वीकार करें")
                            } else {
                                strings.tr("Extra services paused", "अतिरिक्त सेवाएँ रुकी हैं")
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isStrictLockedToActiveOrder) SawariAmberDark else TextSecondary
                    )
                }
            }
        }

        // 3 Compact Single-Line Filter Tabs (hidden when strictly locked to an active order)
        if (!isStrictLockedToActiveOrder) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val tabItems = buildList {
                    if (featureConfig.scheduledRidesEnabled) {
                        add(Triple(0, "${strings.tr("Scheduled", "शेड्यूल्ड")} (${scheduledRides.size})", Triple(Icons.Rounded.Schedule, SawariAmberDark, SawariAmberSurface)))
                    }
                    if (featureConfig.parcelDeliveryEnabled) {
                        add(Triple(1, "${strings.tr("Parcels", "पार्सल")} (${parcels.size})", Triple(Icons.Rounded.LocalShipping, SawariEmeraldBright, SawariEmeraldSurface)))
                    }
                    if (featureConfig.rentalsOutstationEnabled) {
                        add(Triple(2, "${strings.tr("Rentals", "रेंटल")} (${rentals.size})", Triple(Icons.Rounded.Commute, SawariBlue, SawariBlueSurface)))
                    }
                }
                val tabTagByIndex = mapOf(
                    0 to "captain_orders_tab_scheduled",
                    1 to "captain_orders_tab_parcels",
                    2 to "captain_orders_tab_rentals"
                )
                tabItems.forEach { (tabIdx, label, style) ->
                    val (icon, accent, surface) = style
                    val isSelected = effectiveTab == tabIdx
                    Surface(
                        onClick = { selectedTab = tabIdx },
                        shape = CircleShape,
                        color = if (isSelected) surface else CharcoalSurface,
                        border = BorderStroke(
                            width = if (isSelected) 1.3.dp else 1.dp,
                            color = if (isSelected) accent.copy(alpha = 0.7f) else GlassBorder
                        ),
                        modifier = Modifier.testTag(tabTagByIndex[tabIdx] ?: "captain_orders_tab_$tabIdx")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (isSelected) accent else TextSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) accent else TextSecondary,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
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
                        contentDescription = strings.tr("Active Order Lock", "सक्रिय ऑर्डर लॉक"),
                        tint = SawariAmberDark,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = strings.tr("${activeOrderLock.summaryTitle} in progress", "${activeOrderLock.kind.localizedLabel(strings.language)} प्रगति पर है"),
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = strings.tr(
                                "Please complete this ${activeOrderLock.kind.label} first. New orders stay locked until completion.",
                                "कृपया पहले यह ${activeOrderLock.kind.localizedLabel(strings.language)} पूरा करें। पूरा होने तक नए ऑर्डर लॉक रहेंगे।"
                            ),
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
                        contentDescription = strings.tr("Low Battery Warning", "कम बैटरी चेतावनी"),
                        tint = SawariCoral,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = strings.tr(
                                "Low Battery (${batteryState.levelPercent}%) — New Orders Paused",
                                "कम बैटरी (${batteryState.levelPercent}%) — नए ऑर्डर रुके हैं"
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = SawariCoral,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = strings.tr(
                                "Charge to $MIN_CAPTAIN_BATTERY_PERCENT_FOR_ORDERS%+ or plug in a charger to accept new bookings. Active orders can still be completed.",
                                "नई बुकिंग लेने के लिए कम से कम $MIN_CAPTAIN_BATTERY_PERCENT_FOR_ORDERS%+ चार्ज करें या चार्जर लगाएँ। सक्रिय ऑर्डर पूरे किए जा सकते हैं।"
                            ),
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
                                strings.tr("Exact Pickup & Drop Map Pins", "सटीक पिकअप और ड्रॉप मैप पिन")
                            } else {
                                strings.tr("Pickup → Drop Route", "पिकअप → ड्रॉप रूट")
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
                            EmptyServiceOrdersCard(strings.tr("No open Scheduled Rides right now.", "अभी कोई खुली शेड्यूल्ड सवारी उपलब्ध नहीं है।"))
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
                                            text = if (booking.scheduledForMillis > 0L) dateFmt.format(Date(booking.scheduledForMillis)) else strings.tr("Scheduled", "शेड्यूल्ड"),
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
                                    Text("${BookingCategory.fromRaw(booking.bookingCategory, booking.vehicleType).localizedName(strings.language)} • ${booking.passengerName}", style = MaterialTheme.typography.labelLarge, color = TextPrimary, fontWeight = FontWeight.Bold)
                                    Text("${strings.tr("Pickup", "पिकअप")}: ${booking.pickupAddress}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    Text("${strings.tr("Drop", "ड्रॉप")}: ${booking.dropAddress}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                    if (booking.notes.isNotBlank()) {
                                        Text("${strings.tr("Note", "नोट")}: ${booking.notes}", style = MaterialTheme.typography.labelSmall, color = SawariBlue)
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
                                                Icon(Icons.Rounded.Navigation, contentDescription = strings.tr("Navigate to Pickup", "पिकअप पर नेविगेट करें"), tint = SawariBlue, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(strings.tr("Pickup Map", "पिकअप मैप"), color = SawariBlue, fontWeight = FontWeight.Bold)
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
                                                Icon(Icons.Rounded.Navigation, contentDescription = strings.tr("Navigate to Drop", "ड्रॉप पर नेविगेट करें"), tint = SawariCoral, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(strings.tr("Drop Map", "ड्रॉप मैप"), color = SawariCoral, fontWeight = FontWeight.Bold)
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
                                                Icon(Icons.Rounded.Call, contentDescription = strings.tr("Call Passenger", "यात्री को कॉल करें"), tint = SawariEmerald, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(strings.tr("Call", "कॉल"), color = SawariEmerald, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                        Button(
                                            onClick = {
                                                if (isMine) {
                                                    paymentConfirmScheduled = booking
                                                } else {
                                                    onAcceptScheduled(booking.id)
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
                                                .testTag("scheduled_action_button_${booking.id}")
                                        ) {
                                            Text(
                                                text = when {
                                                    isMine -> strings.tr("Collect Payment & Complete (₹${booking.estimatedFareInr})", "भुगतान लें व पूरा करें (₹${booking.estimatedFareInr})")
                                                    !canAcceptAnotherOrder -> blockedAcceptLabel
                                                    else -> strings.tr("Accept Scheduled Ride", "शेड्यूल्ड राइड स्वीकार करें")
                                                },
                                                fontWeight = FontWeight.ExtraBold,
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

                1 -> {
                    if (!featureConfig.parcelDeliveryEnabled || orderedParcels.isEmpty()) {
                        item(key = "empty_parcels") {
                            EmptyServiceOrdersCard(strings.tr("No open Parcel Delivery orders right now.", "अभी कोई खुला पार्सल डिलीवरी ऑर्डर नहीं है।"))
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
                                        Text("${parcel.itemCategory} • ${VehicleType.fromRaw(parcel.vehicleType).localizedName(strings.language)} • ${parcel.effectiveWeightLabel}", style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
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
                                                    text = strings.tr("Exact Map Pin", "सटीक मैप पिन"),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = SawariEmeraldBright,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                            }
                                        }
                                    }
                                    Text("${strings.tr("Pickup", "पिकअप")}: ${parcel.pickupAddress}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    Text("${strings.tr("Drop", "ड्रॉप")}: ${parcel.dropAddress}", style = MaterialTheme.typography.bodySmall, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                                    if (parcel.dimensionsLabel.isNotBlank()) {
                                        Text(
                                            text = "${strings.tr("Size", "आकार")}: ${parcel.dimensionsLabel} • ${String.format(Locale.US, "%.1f", parcel.distanceKm)} ${strings.tr("km", "किमी")}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SawariAmberDark,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text("${strings.tr("Sender", "भेजने वाला")}: ${parcel.senderName} • ${strings.tr("Receiver", "प्राप्तकर्ता")}: ${parcel.receiverName}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    if (parcel.instructions.isNotBlank()) {
                                        Text("${strings.tr("Note", "नोट")}: ${parcel.instructions}", style = MaterialTheme.typography.labelSmall, color = SawariBlue)
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (parcel.isPaidOnline) SawariEmeraldSurface else ElevatedCard,
                                        border = BorderStroke(1.dp, SawariEmerald.copy(alpha = if (parcel.isPaidOnline) 0.65f else 0.35f)),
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
                                                text = if (parcel.isPaidOnline) {
                                                    strings.tr(
                                                        "✓ Paid Online (${parcel.paymentMethodDisplayLabel}) • Do NOT collect cash",
                                                        "✓ ऑनलाइन भुगतान हो चुका (${parcel.paymentMethodDisplayLabel}) • नकद न लें"
                                                    )
                                                } else {
                                                    strings.tr("Bill (Cash or Razorpay Online)", "बिल (नकद या रेज़रपे ऑनलाइन)")
                                                },
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (parcel.isPaidOnline) SawariEmeraldBright else TextSecondary,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.weight(1f)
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
                                                    contentDescription = if (isPickedUp) strings.tr("Navigate to Drop", "ड्रॉप पर नेविगेट करें") else strings.tr("Navigate to Pickup", "पिकअप पर नेविगेट करें"),
                                                    tint = if (isPickedUp) SawariCoral else SawariBlue,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    text = if (isPickedUp) strings.tr("Navigate to Drop (Map)", "ड्रॉप पर जाएँ (मैप)") else strings.tr("Navigate to Pickup (Map)", "पिकअप पर जाएँ (मैप)"),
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
                                                    contentDescription = if (isPickedUp) strings.tr("Pickup Map", "पिकअप मैप") else strings.tr("Drop Map", "ड्रॉप मैप"),
                                                    tint = TextSecondary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.width(3.dp))
                                                Text(
                                                    text = if (isPickedUp) strings.tr("Pickup", "पिकअप") else strings.tr("Drop", "ड्रॉप"),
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
                                                    Icon(Icons.Rounded.Call, contentDescription = strings.tr("Call", "कॉल"), tint = SawariEmerald, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(if (parcel.status == ServiceBookingStatus.PICKED_UP.wireValue) strings.tr("Receiver", "प्राप्तकर्ता") else strings.tr("Sender", "भेजने वाला"), color = SawariEmerald, fontWeight = FontWeight.Bold)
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
                                                        pickupParcelPhotoBase64 = ""
                                                    }
                                                    else -> {
                                                        cashConfirmParcel = parcel
                                                        dropParcelPhotoBase64 = ""
                                                        dropPhotoError = null
                                                    }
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
                                                    !isMine -> strings.tr("Accept Parcel (₹${parcel.fareInr})", "पार्सल लें (₹${parcel.fareInr})")
                                                    parcel.status == ServiceBookingStatus.ACCEPTED.wireValue -> strings.tr("Pickup Photo & OTP", "पिकअप फ़ोटो व OTP")
                                                    else -> strings.tr("Drop Photo • Deliver (₹${parcel.fareInr})", "ड्रॉप फ़ोटो • डिलीवर (₹${parcel.fareInr})")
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
                                    text = strings.tr("Parcel Delivery History (${parcelHistory.size})", "पार्सल डिलीवरी इतिहास (${parcelHistory.size})"),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "${strings.tr("Delivered", "डिलीवर")}: ${parcelHistory.count { it.status == ServiceBookingStatus.DELIVERED.wireValue || it.status == ServiceBookingStatus.COMPLETED.wireValue }}",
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
                                            text = "${histParcel.itemCategory} • ${VehicleType.fromRaw(histParcel.vehicleType).localizedName(strings.language)} • ${histParcel.effectiveWeightLabel}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Surface(shape = CircleShape, color = statusColor.copy(alpha = 0.16f)) {
                                            Text(
                                                text = if (isCancelled) strings.tr("CANCELLED", "रद्द") else "+₹$netEarning • ${strings.tr("DELIVERED", "डिलीवर")}",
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
                                    Text("${strings.tr("Pickup", "पिकअप")}: ${histParcel.pickupAddress}", style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${strings.tr("Drop", "ड्रॉप")}: ${histParcel.dropAddress}", style = MaterialTheme.typography.bodySmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (!isCancelled) {
                                        val paymentSummary = if (histParcel.isPaidOnline) {
                                            val cut = histParcel.sawariCommissionInr.coerceAtLeast(0L)
                                            val credit = histParcel.captainOnlineCreditInr.takeIf { it > 0L } ?: netEarning
                                            strings.tr(
                                                "${histParcel.paymentMethodDisplayLabel}: ₹${histParcel.fareInr} • Sawari Cut: ₹$cut • Wallet Credit: +₹$credit",
                                                "${histParcel.paymentMethodDisplayLabel}: ₹${histParcel.fareInr} • सवारी कटौती: ₹$cut • वॉलेट क्रेडिट: +₹$credit"
                                            )
                                        } else {
                                            strings.tr(
                                                "Cash Collected: ₹${histParcel.fareInr} • Wallet Debit: -₹$baseFare • Net Earning: ₹$netEarning",
                                                "नकद प्राप्त: ₹${histParcel.fareInr} • वॉलेट कटौती: -₹$baseFare • शुद्ध कमाई: ₹$netEarning"
                                            )
                                        }
                                        Text(
                                            text = paymentSummary,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SawariEmeraldBright,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = "${strings.tr("Sender", "भेजने वाला")}: ${histParcel.senderName} • ${strings.tr("Receiver", "प्राप्तकर्ता")}: ${histParcel.receiverName}",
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
                            EmptyServiceOrdersCard(strings.tr("No open Rental or Outstation bookings right now.", "अभी कोई खुली रेंटल या आउटस्टेशन बुकिंग नहीं है।"))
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
                                    Text("${VehicleType.fromRaw(booking.vehicleType).localizedName(strings.language)} • ${booking.passengerName}", style = MaterialTheme.typography.labelLarge, color = SawariBlue, fontWeight = FontWeight.Bold)
                                    Text("${strings.tr("Pickup", "पिकअप")}: ${booking.pickupAddress}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    if (booking.dropAddress.isNotBlank()) {
                                        Text("${strings.tr("Drop", "ड्रॉप")}: ${booking.dropAddress}", style = MaterialTheme.typography.bodySmall, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                                    }
                                    if (booking.notes.isNotBlank()) {
                                        Text("${strings.tr("Note", "नोट")}: ${booking.notes}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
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
                                            Icon(Icons.Rounded.Navigation, contentDescription = strings.tr("Navigate to Pickup", "पिकअप पर नेविगेट करें"), tint = SawariBlue, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(strings.tr("Navigate to Pickup (Map)", "पिकअप पर जाएँ (मैप)"), color = SawariBlue, fontWeight = FontWeight.Bold)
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
                                                Icon(Icons.Rounded.Call, contentDescription = strings.tr("Call Passenger", "यात्री को कॉल करें"), tint = SawariEmerald, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(strings.tr("Call", "कॉल"), color = SawariEmerald, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                        Button(
                                            onClick = {
                                                if (isMine) {
                                                    paymentConfirmRental = booking
                                                } else {
                                                    onAcceptRental(booking.id)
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
                                                .testTag("rental_action_button_${booking.id}")
                                        ) {
                                            Text(
                                                text = when {
                                                    isMine -> strings.tr("Collect Payment & Complete (₹${booking.fareInr})", "भुगतान लें व पूरा करें (₹${booking.fareInr})")
                                                    !canAcceptAnotherOrder -> blockedAcceptLabel
                                                    else -> strings.tr("Accept Booking (₹${booking.fareInr})", "बुकिंग स्वीकार करें (₹${booking.fareInr})")
                                                },
                                                fontWeight = FontWeight.ExtraBold,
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
            }
        }
    }

    val confirmParcel = cashConfirmParcel
    if (confirmParcel != null) {
        val dropPreviewBmp = remember(dropParcelPhotoBase64) {
            if (dropParcelPhotoBase64.isNotBlank()) ImageCompressor.decodeBase64ToBitmap(dropParcelPhotoBase64) else null
        }
        val onlinePreview = remember(confirmParcel.fareInr, operationsSettings) {
            calculateServiceOrderSettlement(
                fareInr = confirmParcel.fareInr,
                isOnlinePayment = true,
                operationsSettings = operationsSettings,
                paymentGateway = if (confirmParcel.isPaidOnline) confirmParcel.onlinePaymentGateway else "RAZORPAY"
            )
        }
        val cashPreview = remember(confirmParcel.fareInr, operationsSettings) {
            calculateServiceOrderSettlement(
                fareInr = confirmParcel.fareInr,
                isOnlinePayment = false,
                operationsSettings = operationsSettings
            )
        }
        val qrBitmap = remember(confirmParcel.id, confirmParcel.fareInr, confirmParcel.isPaidOnline) {
            if (!confirmParcel.isPaidOnline && confirmParcel.fareInr > 0L) {
                val payload = SawariPaymentQrGenerator.buildRazorpayGatewayQrPayload(
                    referenceId = "PARCEL_${confirmParcel.id}",
                    amountInr = confirmParcel.fareInr
                )
                SawariPaymentQrGenerator.generateQrBitmap(payload, sizePx = 400)
            } else null
        }

        AlertDialog(
            onDismissRequest = {
                cashConfirmParcel = null
                dropPhotoError = null
            },
            containerColor = CharcoalSurface,
            title = {
                Text(
                    text = if (confirmParcel.isPaidOnline) {
                        strings.tr("Drop Photo & Online Credit", "ड्रॉप फ़ोटो और ऑनलाइन क्रेडिट")
                    } else {
                        strings.tr("Drop Photo • Razorpay / Cash Delivery", "ड्रॉप फ़ोटो • रेज़रपे / नकद डिलीवरी")
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = SawariEmeraldBright,
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "${confirmParcel.itemCategory} • ${VehicleType.fromRaw(confirmParcel.vehicleType).localizedName(strings.language)} • ${String.format(Locale.US, "%.1f", confirmParcel.distanceKm)} ${strings.tr("km", "किमी")}",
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
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (confirmParcel.isPaidOnline) {
                                    strings.tr("Paid Online (${confirmParcel.paymentMethodDisplayLabel})", "ऑनलाइन भुगतान पूर्ण (${confirmParcel.paymentMethodDisplayLabel})")
                                } else {
                                    strings.tr("Total Parcel Bill", "कुल पार्सल बिल")
                                },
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

                    // Mandatory Drop / Delivery Parcel Photo Capture Card
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ElevatedCard,
                        border = BorderStroke(
                            1.25.dp,
                            if (dropParcelPhotoBase64.isNotBlank()) SawariEmerald else SawariAmber
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("parcel_drop_photo_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.tr("1. Parcel Drop Photo (Mandatory)", "1. पार्सल ड्रॉप फ़ोटो (अनिवार्य)"),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (dropParcelPhotoBase64.isNotBlank()) SawariEmeraldBright else SawariAmberDark,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                if (dropParcelPhotoBase64.isNotBlank()) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = strings.tr("Drop Photo Captured", "ड्रॉप फ़ोटो ली गई"),
                                        tint = SawariEmeraldBright,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            if (dropPreviewBmp != null) {
                                Image(
                                    bitmap = dropPreviewBmp.asImageBitmap(),
                                    contentDescription = strings.tr("Captured Parcel Drop Photo", "पार्सल ड्रॉप फ़ोटो"),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(130.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                            } else {
                                Text(
                                    text = strings.tr(
                                        "Capture a live Drop photo of the parcel before completing delivery (required for both Cash and Online orders).",
                                        "डिलीवरी पूरी करने से पहले पार्सल की लाइव ड्रॉप फ़ोटो खींचें (नकद और ऑनलाइन दोनों के लिए ज़रूरी)।"
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            OutlinedButton(
                                onClick = { launchParcelPhotoCamera("drop") },
                                enabled = !isBusy,
                                border = BorderStroke(1.dp, if (dropParcelPhotoBase64.isNotBlank()) SawariEmerald else SawariAmber),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("capture_parcel_drop_photo_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CameraAlt,
                                    contentDescription = strings.tr("Take Drop Photo", "ड्रॉप फ़ोटो लें"),
                                    tint = if (dropParcelPhotoBase64.isNotBlank()) SawariEmeraldBright else SawariAmber,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (dropParcelPhotoBase64.isNotBlank()) {
                                        strings.tr("Retake Drop Photo", "ड्रॉप फ़ोटो दोबारा लें")
                                    } else {
                                        strings.tr("Take Parcel Drop Photo", "पार्सल ड्रॉप फ़ोटो लें")
                                    },
                                    color = if (dropParcelPhotoBase64.isNotBlank()) SawariEmeraldBright else SawariAmber,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    if (confirmParcel.isPaidOnline) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SawariEmeraldSurface,
                            border = BorderStroke(1.dp, SawariEmerald),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = strings.tr(
                                        "Customer already paid Online — Do NOT collect Cash!",
                                        "ग्राहक ने ऑनलाइन भुगतान कर दिया है — नकद न लें!"
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = SawariEmeraldBright,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = strings.tr(
                                        "As soon as Drop photo is submitted, +₹${onlinePreview.captainOnlineCreditInr} will be credited to your Captain Wallet (Sawari cut: ₹${onlinePreview.sawariDeductionInr}).",
                                        "ड्रॉप फ़ोटो सबमिट होते ही आपके कैप्टन वॉलेट में +₹${onlinePreview.captainOnlineCreditInr} जुड़ जाएँगे (सवारी कटौती: ₹${onlinePreview.sawariDeductionInr})।"
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary
                                )
                            }
                        }
                    } else {
                        if (qrBitmap != null) {
                            ServiceOrderGatewayAndEarningsCard(
                                qrBitmap = qrBitmap,
                                amountInr = confirmParcel.fareInr,
                                onlinePreview = onlinePreview,
                                cashPreview = cashPreview
                            )
                        }
                    }

                    if (!dropPhotoError.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SawariCoralSurface,
                            border = BorderStroke(1.dp, SawariCoral),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = dropPhotoError.orEmpty(),
                                style = MaterialTheme.typography.labelMedium,
                                color = SawariCoral,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    // Dual Settlement Buttons inside scrollable area so both fit cleanly on compact screens
                    if (confirmParcel.isPaidOnline) {
                        Button(
                            onClick = {
                                if (dropParcelPhotoBase64.isBlank()) {
                                    dropPhotoError = strings.tr("Parcel Drop photo is required.", "पार्सल ड्रॉप फ़ोटो लेना ज़रूरी है।")
                                    return@Button
                                }
                                val idToDeliver = confirmParcel.id
                                val photoToSave = dropParcelPhotoBase64
                                cashConfirmParcel = null
                                dropParcelPhotoBase64 = ""
                                dropPhotoError = null
                                onMarkParcelDelivered(idToDeliver, photoToSave)
                            },
                            enabled = dropParcelPhotoBase64.isNotBlank() && !isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = SawariEmerald, contentColor = MaterialTheme.colorScheme.onSecondary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("confirm_parcel_online_prepaid_deliver_button")
                        ) {
                            Text(
                                text = strings.tr(
                                    "Complete & Credit +₹${onlinePreview.captainOnlineCreditInr}",
                                    "पूरा करें व +₹${onlinePreview.captainOnlineCreditInr} पाएँ"
                                ),
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    } else {
                        Button(
                            onClick = {
                                if (dropParcelPhotoBase64.isBlank()) {
                                    dropPhotoError = strings.tr("Parcel Drop photo is required.", "पार्सल ड्रॉप फ़ोटो लेना ज़रूरी है।")
                                    return@Button
                                }
                                val idToDeliver = confirmParcel.id
                                val photoToSave = dropParcelPhotoBase64
                                cashConfirmParcel = null
                                dropParcelPhotoBase64 = ""
                                dropPhotoError = null
                                onMarkParcelDelivered(idToDeliver, photoToSave)
                            },
                            enabled = dropParcelPhotoBase64.isNotBlank() && !isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = SawariEmerald, contentColor = MaterialTheme.colorScheme.onSecondary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("confirm_parcel_cash_deliver_button")
                        ) {
                            Text(
                                text = strings.tr(
                                    "Collect ₹${confirmParcel.fareInr} Cash & Deliver",
                                    "₹${confirmParcel.fareInr} नकद लें व डिलीवर करें"
                                ),
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(
                    onClick = {
                        cashConfirmParcel = null
                        dropPhotoError = null
                    },
                    modifier = Modifier.testTag("cancel_parcel_cash_deliver_button")
                ) {
                    Text(strings.close, color = TextSecondary)
                }
            }
        )
    }

    val confirmScheduled = paymentConfirmScheduled
    if (confirmScheduled != null) {
        ServiceOrderPaymentDialog(
            title = strings.tr("Scheduled Ride Payment", "शेड्यूल्ड राइड भुगतान"),
            subtitle = "${BookingCategory.fromRaw(confirmScheduled.bookingCategory, confirmScheduled.vehicleType).localizedName(strings.language)} • ${confirmScheduled.passengerName}",
            orderId = "SCHED_${confirmScheduled.id}",
            amountInr = confirmScheduled.estimatedFareInr,
            isAlreadyPaidOnline = confirmScheduled.isPaidOnline,
            paymentMethodLabel = confirmScheduled.paymentMethodDisplayLabel,
            operationsSettings = operationsSettings,
            isBusy = isBusy,
            testTagPrefix = "scheduled_pay",
            onConfirmCash = {
                val id = confirmScheduled.id
                paymentConfirmScheduled = null
                onCompleteScheduledWithPayment(id, false)
            },
            onConfirmOnlineQr = {
                val id = confirmScheduled.id
                paymentConfirmScheduled = null
                onCompleteScheduledWithPayment(id, true)
            },
            onDismiss = { paymentConfirmScheduled = null }
        )
    }

    val confirmRental = paymentConfirmRental
    if (confirmRental != null) {
        ServiceOrderPaymentDialog(
            title = strings.tr("Rental / Outstation Payment", "रेंटल / आउटस्टेशन भुगतान"),
            subtitle = "${confirmRental.packageTitle} • ${confirmRental.passengerName}",
            orderId = "RENT_${confirmRental.id}",
            amountInr = confirmRental.fareInr,
            isAlreadyPaidOnline = confirmRental.isPaidOnline,
            paymentMethodLabel = confirmRental.paymentMethodDisplayLabel,
            operationsSettings = operationsSettings,
            isBusy = isBusy,
            testTagPrefix = "rental_pay",
            onConfirmCash = {
                val id = confirmRental.id
                paymentConfirmRental = null
                onCompleteRentalWithPayment(id, false)
            },
            onConfirmOnlineQr = {
                val id = confirmRental.id
                paymentConfirmRental = null
                onCompleteRentalWithPayment(id, true)
            },
            onDismiss = { paymentConfirmRental = null }
        )
    }

    if (completedParcelSettlement != null) {
        val isOnline = completedParcelSettlement.isOnlineSettled
        AlertDialog(
            onDismissRequest = onDismissParcelSettlement,
            containerColor = CharcoalSurface,
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = strings.tr("Order Completed", "ऑर्डर पूरा हुआ"),
                            tint = SawariEmeraldBright,
                            modifier = Modifier.size(26.dp)
                        )
                        Text(
                            text = strings.tr("${completedParcelSettlement.serviceTitle} Completed!", "${completedParcelSettlement.serviceTitle} पूरा हुआ!"),
                            style = MaterialTheme.typography.titleMedium,
                            color = SawariEmeraldBright,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (isOnline) SawariBlueSurface else SawariAmberSurface
                    ) {
                        Text(
                            text = "${strings.tr("Payment", "भुगतान")}: ${completedParcelSettlement.paymentMethodLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isOnline) SawariBlue else SawariAmberDark,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Prominent Hero Banner: Exact Net Earning on this order
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SawariEmeraldSurface,
                        border = BorderStroke(1.5.dp, SawariEmerald),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = strings.tr("Your Net Earning on This Order", "इस ऑर्डर पर आपकी शुद्ध कमाई"),
                                style = MaterialTheme.typography.labelMedium,
                                color = SawariEmeraldBright,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "₹${completedParcelSettlement.captainNetEarningInr}",
                                style = MaterialTheme.typography.headlineMedium,
                                color = SawariEmeraldBright,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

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
                                Text(strings.tr("Total Bill", "कुल बिल"), style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                Text(
                                    text = "₹${completedParcelSettlement.totalFareInr}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            if (isOnline) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(strings.tr("Sawari Fee + Commission", "सवारी शुल्क + कमीशन"), style = MaterialTheme.typography.bodySmall, color = SawariCoral)
                                    Text(
                                        text = "-₹${completedParcelSettlement.sawariCommissionInr}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = SawariCoral,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(strings.tr("Captain Wallet Credit", "कैप्टन वॉलेट क्रेडिट"), style = MaterialTheme.typography.bodySmall, color = SawariEmeraldBright)
                                    Text(
                                        text = "+₹${completedParcelSettlement.walletCreditedInr}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = SawariEmeraldBright,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            } else {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(strings.tr("Cash Collected", "नकद लिया"), style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    Text(
                                        text = "₹${completedParcelSettlement.cashCollectedInr}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(strings.tr("Sawari Fee + Commission (Wallet Debit)", "सवारी शुल्क + कमीशन (वॉलेट कटौती)"), style = MaterialTheme.typography.bodySmall, color = SawariCoral)
                                    Text(
                                        text = "-₹${completedParcelSettlement.baseFareDeductedInr}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = SawariCoral,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                            HorizontalDivider(color = GlassBorder)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(strings.tr("Updated Wallet Balance", "अपडेट किया गया वॉलेट बैलेंस"), style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                                Text(
                                    text = formatSignedInr(completedParcelSettlement.projectedCaptainWalletBalanceInr),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (completedParcelSettlement.projectedCaptainWalletBalanceInr >= 0L) SawariEmeraldBright else SawariCoral,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }

                    if (completedParcelSettlement.autoOffDutyTriggered) {
                        Text(
                            text = strings.tr(
                                "Auto Off-Duty triggered: Wallet balance (${formatSignedInr(completedParcelSettlement.projectedCaptainWalletBalanceInr)}) dropped below ${formatSignedInr(completedParcelSettlement.maxNegativeLimitInr)}. Top up to go On-Duty again.",
                                "ऑटो ऑफ़-ड्यूटी लागू: वॉलेट बैलेंस (${formatSignedInr(completedParcelSettlement.projectedCaptainWalletBalanceInr)}) सीमा ${formatSignedInr(completedParcelSettlement.maxNegativeLimitInr)} से कम हो गया। फिर ऑन-ड्यूटी होने के लिए पैसे जोड़ें।"
                            ),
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
                    Text(strings.tr("Done", "हो गया"), fontWeight = FontWeight.ExtraBold)
                }
            }
        )
    }

    val verifyParcel = otpVerifyParcel
    if (verifyParcel != null) {
        val pickupPreviewBmp = remember(pickupParcelPhotoBase64) {
            if (pickupParcelPhotoBase64.isNotBlank()) ImageCompressor.decodeBase64ToBitmap(pickupParcelPhotoBase64) else null
        }
        AlertDialog(
            onDismissRequest = {
                otpVerifyParcel = null
                parcelOtpError = null
            },
            containerColor = CharcoalSurface,
            title = {
                Text(
                    text = strings.tr("Pickup Photo & OTP", "पिकअप फ़ोटो व OTP"),
                    color = TextPrimary,
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = strings.tr(
                            "${verifyParcel.itemCategory} • First capture live Pickup photo of the parcel, then enter 4-digit OTP from ${verifyParcel.senderName.ifBlank { "Customer" }}.",
                            "${verifyParcel.itemCategory} • पहले पार्सल की लाइव पिकअप फ़ोटो खींचें, फिर ${verifyParcel.senderName.ifBlank { "ग्राहक" }} से 4-अंकों का OTP डालें।"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    // Step 1: Mandatory Pickup Parcel Photo Capture Card
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ElevatedCard,
                        border = BorderStroke(
                            1.25.dp,
                            if (pickupParcelPhotoBase64.isNotBlank()) SawariEmerald else SawariAmber
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("parcel_pickup_photo_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.tr("1. Parcel Pickup Photo (Mandatory)", "1. पार्सल पिकअप फ़ोटो (अनिवार्य)"),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (pickupParcelPhotoBase64.isNotBlank()) SawariEmeraldBright else SawariAmberDark,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                if (pickupParcelPhotoBase64.isNotBlank()) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = strings.tr("Pickup Photo Captured", "पिकअप फ़ोटो ली गई"),
                                        tint = SawariEmeraldBright,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            if (pickupPreviewBmp != null) {
                                Image(
                                    bitmap = pickupPreviewBmp.asImageBitmap(),
                                    contentDescription = strings.tr("Captured Parcel Pickup Photo", "पार्सल पिकअप फ़ोटो"),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(130.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                            }
                            OutlinedButton(
                                onClick = { launchParcelPhotoCamera("pickup") },
                                enabled = !isBusy,
                                border = BorderStroke(1.dp, if (pickupParcelPhotoBase64.isNotBlank()) SawariEmerald else SawariAmber),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("capture_parcel_pickup_photo_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CameraAlt,
                                    contentDescription = strings.tr("Take Pickup Photo", "पिकअप फ़ोटो लें"),
                                    tint = if (pickupParcelPhotoBase64.isNotBlank()) SawariEmeraldBright else SawariAmber,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (pickupParcelPhotoBase64.isNotBlank()) {
                                        strings.tr("Retake Pickup Photo", "पिकअप फ़ोटो दोबारा लें")
                                    } else {
                                        strings.tr("Take Parcel Pickup Photo", "पार्सल पिकअप फ़ोटो लें")
                                    },
                                    color = if (pickupParcelPhotoBase64.isNotBlank()) SawariEmeraldBright else SawariAmber,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Step 2: 4-Digit Pickup OTP
                    Text(
                        text = strings.tr("2. Enter 4-Digit Pickup OTP", "2. 4-अंकों का पिकअप OTP दर्ज करें"),
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    OtpInputField(
                        otpValue = parcelOtpInput,
                        onOtpChange = {
                            parcelOtpInput = it
                            parcelOtpError = null
                        },
                        expectedLength = 4,
                        label = strings.tr("Enter 4-Digit Parcel OTP", "4-अंकों का पार्सल OTP डालें"),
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
                        if (pickupParcelPhotoBase64.isBlank()) {
                            parcelOtpError = strings.tr("Please capture parcel Pickup photo first.", "पहले पार्सल की पिकअप फ़ोटो खींचें।")
                            return@Button
                        }
                        onVerifyParcelPickupOtp(verifyParcel.id, parcelOtpInput, pickupParcelPhotoBase64) { result ->
                            if (result.isSuccess) {
                                otpVerifyParcel = null
                                parcelOtpInput = ""
                                pickupParcelPhotoBase64 = ""
                                parcelOtpError = null
                            } else {
                                parcelOtpError = result.exceptionOrNull()?.localizedMessage
                                    ?.takeIf { it.isNotBlank() }
                                    ?: strings.tr("Invalid OTP", "अमान्य OTP")
                            }
                        }
                    },
                    enabled = parcelOtpInput.length == 4 && pickupParcelPhotoBase64.isNotBlank() && !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = SawariEmerald, contentColor = MaterialTheme.colorScheme.onSecondary),
                    modifier = Modifier.testTag("confirm_parcel_otp_button")
                ) {
                    Text(strings.tr("Verify & Start Parcel", "सत्यापित करें व पार्सल शुरू करें"), fontWeight = FontWeight.ExtraBold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        otpVerifyParcel = null
                        parcelOtpError = null
                    }
                ) {
                    Text(strings.cancel, color = TextSecondary)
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

@Composable
private fun ServiceOrderGatewayAndEarningsCard(
    qrBitmap: android.graphics.Bitmap,
    amountInr: Long,
    onlinePreview: Sawari.com.model.ServiceOrderSettlementBreakdown,
    cashPreview: Sawari.com.model.ServiceOrderSettlementBreakdown
) {
    val strings = LocalSawariStrings.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ElevatedCard,
        border = BorderStroke(1.25.dp, SawariBlue.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = strings.tr("Online Payment (Razorpay) • ₹$amountInr", "ऑनलाइन भुगतान (रेज़रपे) • ₹$amountInr"),
                style = MaterialTheme.typography.labelLarge,
                color = SawariBlue,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = strings.tr(
                    "Customer can pay via 'Pay Online (Razorpay)' in their Sawari App or pay ₹$amountInr Cash",
                    "ग्राहक अपने सवारी ऐप में 'ऑनलाइन भुगतान (रेज़रपे)' से पे कर सकते हैं या ₹$amountInr नकद दें"
                ),
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.White,
                modifier = Modifier.size(168.dp)
            ) {
                Image(
                    bitmap = qrBitmap.asImageBitmap(),
                    contentDescription = strings.tr("Razorpay Gateway Payment QR Code for ₹$amountInr", "₹$amountInr के लिए रेज़रपे QR कोड"),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp)
                )
            }
            Text(
                text = strings.tr("Secured by Razorpay Payment Gateway", "रेज़रपे पेमेंट गेटवे द्वारा सुरक्षित"),
                style = MaterialTheme.typography.labelSmall,
                color = SawariEmeraldBright,
                fontWeight = FontWeight.Bold
            )

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CharcoalSurface,
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = strings.tr("Your Earnings on This Order:", "इस ऑर्डर पर आपको कितना मिलेगा:"),
                        style = MaterialTheme.typography.labelMedium,
                        color = SawariAmberDark,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            text = strings.tr("Online Razorpay (Cut ₹${onlinePreview.sawariDeductionInr})", "ऑनलाइन रेज़रपे (कटौती ₹${onlinePreview.sawariDeductionInr})"),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Text(
                            text = "${strings.tr("Wallet", "वॉलेट")} +₹${onlinePreview.captainOnlineCreditInr}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SawariEmeraldBright,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            text = strings.tr("Cash (Wallet Debit -₹${cashPreview.captainCashDebitInr})", "नकद (वॉलेट कटौती -₹${cashPreview.captainCashDebitInr})"),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Text(
                            text = "${strings.tr("Net", "शुद्ध")} ₹${cashPreview.captainNetEarningInr}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SawariEmeraldBright,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ServiceOrderPaymentDialog(
    title: String,
    subtitle: String,
    orderId: String,
    amountInr: Long,
    isAlreadyPaidOnline: Boolean,
    paymentMethodLabel: String,
    operationsSettings: OperationsSettings,
    isBusy: Boolean,
    testTagPrefix: String,
    onConfirmCash: () -> Unit,
    onConfirmOnlineQr: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalSawariStrings.current
    val onlinePreview = remember(amountInr, operationsSettings) {
        calculateServiceOrderSettlement(
            fareInr = amountInr,
            isOnlinePayment = true,
            operationsSettings = operationsSettings,
            paymentGateway = "RAZORPAY"
        )
    }
    val cashPreview = remember(amountInr, operationsSettings) {
        calculateServiceOrderSettlement(
            fareInr = amountInr,
            isOnlinePayment = false,
            operationsSettings = operationsSettings
        )
    }
    val qrBitmap = remember(orderId, amountInr, isAlreadyPaidOnline) {
        if (!isAlreadyPaidOnline && amountInr > 0L) {
            val payload = SawariPaymentQrGenerator.buildRazorpayGatewayQrPayload(
                referenceId = orderId,
                amountInr = amountInr
            )
            SawariPaymentQrGenerator.generateQrBitmap(payload, sizePx = 400)
        } else null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CharcoalSurface,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = SawariEmeraldBright,
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = subtitle,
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
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isAlreadyPaidOnline) {
                                strings.tr("Paid Online ($paymentMethodLabel)", "ऑनलाइन भुगतान पूर्ण ($paymentMethodLabel)")
                            } else {
                                strings.tr("Total Bill", "कुल बिल")
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "₹$amountInr",
                            style = MaterialTheme.typography.headlineSmall,
                            color = SawariEmeraldBright,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                if (qrBitmap != null) {
                    ServiceOrderGatewayAndEarningsCard(
                        qrBitmap = qrBitmap,
                        amountInr = amountInr,
                        onlinePreview = onlinePreview,
                        cashPreview = cashPreview
                    )
                }

                Button(
                    onClick = onConfirmCash,
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SawariEmerald,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("${testTagPrefix}_cash_button")
                ) {
                    Text(
                        text = if (isAlreadyPaidOnline) {
                            strings.tr(
                                "Complete & Credit +₹${onlinePreview.captainOnlineCreditInr}",
                                "पूरा करें व +₹${onlinePreview.captainOnlineCreditInr} पाएँ"
                            )
                        } else {
                            strings.tr(
                                "Collect ₹$amountInr Cash & Complete",
                                "₹$amountInr नकद लें व पूरा करें"
                            )
                        },
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("${testTagPrefix}_close_button")
            ) {
                Text(strings.close, color = TextSecondary)
            }
        }
    )
}

internal fun CaptainActiveOrderKind.localizedLabel(language: SawariLanguage): String =
    if (language == SawariLanguage.HINDI) {
        when (this) {
            CaptainActiveOrderKind.REGULAR_RIDE -> "राइड"
            CaptainActiveOrderKind.PARCEL -> "पार्सल डिलीवरी"
            CaptainActiveOrderKind.SCHEDULED_RIDE -> "शेड्यूल्ड राइड"
            CaptainActiveOrderKind.RENTAL_OUTSTATION -> "रेंटल / आउटस्टेशन"
        }
    } else {
        label
    }

