package Sawari.com.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import Sawari.com.geo.BijnorGeoFence
import Sawari.com.geo.GeoPoint
import Sawari.com.geo.OsrmRouteResult
import Sawari.com.model.FareSettings
import Sawari.com.model.RideStatus
import Sawari.com.model.SawariCaptain
import Sawari.com.model.SawariRide
import Sawari.com.model.VehicleType
import Sawari.com.ui.i18n.LocalSawariStrings
import Sawari.com.ui.i18n.localizedName
import Sawari.com.ui.i18n.tr
import Sawari.com.ui.theme.CharcoalSurface
import Sawari.com.ui.theme.ElevatedCard
import Sawari.com.ui.theme.GlassBorder
import Sawari.com.ui.theme.ObsidianBg
import Sawari.com.ui.theme.SawariAmberDark
import Sawari.com.ui.theme.SawariBlue
import Sawari.com.ui.theme.SawariCoral
import Sawari.com.ui.theme.SawariCoralSurface
import Sawari.com.ui.theme.SawariEmerald
import Sawari.com.ui.theme.TextPrimary
import Sawari.com.ui.theme.TextSecondary
import Sawari.com.viewmodel.PinSelectionMode
import kotlinx.coroutines.delay
import java.util.Locale

private val DropActionYellow = Color(0xFFFACC15)
private val DropActionYellowInk = Color(0xFF0F172A)
private val OtpSubmitBlue = Color(0xFF1D6CE0)
private val OtpDarkStrip = Color(0xFF1E293B)
private val PerfectPickupBannerGreen = Color(0xFF10B981)
private val StartRideGreen = Color(0xFF059669)
private val CompleteRideCrimson = Color(0xFFD91E2A)

@Composable
fun CaptainMeetCustomerView(
    captain: SawariCaptain,
    ride: SawariRide,
    cleanPickupLabel: String,
    fareSettings: FareSettings,
    pickupRoute: OsrmRouteResult?,
    isSatellite: Boolean,
    isBusy: Boolean,
    activeMessagesCount: Int,
    onOpenDrawer: () -> Unit,
    onOpenOrderOptions: () -> Unit,
    onToggleSatellite: () -> Unit,
    onRequestGpsCenter: () -> Unit,
    onOpenSos: () -> Unit,
    onLaunchInAppNavigation: () -> Unit,
    onOpenFullChat: () -> Unit,
    onStartRideSlideConfirmed: () -> Unit,
    onOpenCancelDialog: () -> Unit,
    fareBreakdownContent: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalSawariStrings.current
    var showExtraDetails by rememberSaveable(ride.id) { mutableStateOf(false) }
    var recenterSeq by remember { mutableIntStateOf(0) }
    var recenterTarget by remember { mutableStateOf<GeoPoint?>(null) }

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(ride.id, ride.arrivedAtPickupAt) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val freeWaitMinutes = fareSettings.freeWaitingMinutes.coerceAtLeast(1L)
    val freeWaitWindowMs = freeWaitMinutes * 60_000L
    val arrivedAt = if (ride.arrivedAtPickupAt > 0L) ride.arrivedAtPickupAt else nowMillis
    val elapsedMs = (nowMillis - arrivedAt).coerceAtLeast(0L)
    val remainingMs = (freeWaitWindowMs - elapsedMs).coerceAtLeast(0L)
    val isChargeableWait = elapsedMs > freeWaitWindowMs
    val timerDisplayText = if (!isChargeableWait) {
        val totalSec = remainingMs / 1000L
        String.format(Locale.US, "%02d:%02d", totalSec / 60L, totalSec % 60L)
    } else {
        val extraMins = ((elapsedMs - freeWaitWindowMs) / 60_000L) + 1L
        val chargeInr = extraMins * fareSettings.waitingChargePerMinuteInr.coerceAtLeast(1L)
        "+₹$chargeInr"
    }

    val captainPoint = remember(captain.lat, captain.lng) { GeoPoint(captain.lat, captain.lng) }
    val pickupPoint = remember(ride.pickupLat, ride.pickupLng) { GeoPoint(ride.pickupLat, ride.pickupLng) }
    val bearingDeg = remember(captain.lat, captain.lng, ride.pickupLat, ride.pickupLng) {
        BijnorGeoFence.calculateBearingDegrees(captain.lat, captain.lng, ride.pickupLat, ride.pickupLng)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CharcoalSurface)
            .testTag("captain_meet_customer_screen")
    ) {
        // Header: ≡ | Meet the Customer | 📞
        Surface(
            color = CharcoalSurface,
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .statusBarsPadding()
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onOpenDrawer,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("meet_customer_menu_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = strings.tr("Open Captain Menu", "कैप्टन मेनू खोलें"),
                        tint = TextPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Text(
                    text = strings.tr("Meet the Customer", "ग्राहक से मिलें"),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                        .testTag("meet_customer_header_title")
                )

                SawariPhoneMessageCircleButton(
                    onClick = onOpenOrderOptions,
                    testTag = "meet_customer_order_options_button"
                )
            }
        }

        // Map with Pickup Geofence Circle + "Pick up here" + Recenter/SOS + "Go to pickup"
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            BijnorDistrictMapView(
                pickupLatLng = pickupPoint,
                dropLatLng = null,
                routePoints = pickupRoute?.points.orEmpty(),
                onlineCaptains = emptyList(),
                isSatellite = isSatellite,
                pinMode = PinSelectionMode.NONE,
                interactivePins = false,
                onToggleSatellite = onToggleSatellite,
                onPinMoved = { _, _ -> },
                onRequestGpsCenter = onRequestGpsCenter,
                activeCaptainLocation = captainPoint,
                activeCaptainBearingDeg = bearingDeg,
                cameraFocusTarget = recenterTarget ?: pickupPoint,
                cameraFocusZoom = 17.0,
                cameraFocusSeq = recenterSeq.coerceAtLeast(1),
                showDistrictBanner = false,
                showDefaultMapControls = false,
                showTileAttribution = false,
                showPickupHereBadge = true,
                showPickupGeofenceCircle = true,
                dashedRoute = false,
                modifier = Modifier.fillMaxSize()
            )

            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 14.dp, bottom = 74.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    onClick = {
                        recenterTarget = captainPoint
                        recenterSeq += 1
                        onRequestGpsCenter()
                    },
                    shape = CircleShape,
                    color = CharcoalSurface.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, GlassBorder),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("meet_customer_recenter_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.MyLocation,
                            contentDescription = strings.tr("Center Location", "लोकेशन केंद्रित करें"),
                            tint = SawariBlue,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Surface(
                    onClick = onOpenSos,
                    shape = CircleShape,
                    color = CharcoalSurface.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, GlassBorder),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("meet_customer_sos_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = strings.tr("Emergency SOS Alert", "आपातकालीन SOS अलर्ट"),
                            tint = SawariCoral,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Surface(
                onClick = onLaunchInAppNavigation,
                shape = CircleShape,
                color = DropActionYellow,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp)
                    .heightIn(min = 48.dp)
                    .testTag("meet_customer_go_to_pickup_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Navigation,
                        contentDescription = null,
                        tint = DropActionYellowInk,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = strings.tr("Go to pickup", "पिकअप पर जाएं"),
                        style = MaterialTheme.typography.titleSmall,
                        color = DropActionYellowInk,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        // Bottom Sheet: Wait Timer Card + Customer Info + Green "➔ Start Ride" Swipe Slider
        Surface(
            color = CharcoalSurface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            border = BorderStroke(1.dp, GlassBorder),
            shadowElevation = 18.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Wait Timer Card matching Screenshot 2
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("meet_customer_wait_timer_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = strings.tr("Wait Timer", "वेट टाइमर"),
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = timerDisplayText,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isChargeableWait) SawariEmerald else SawariAmberDark,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(16.dp)
                            )
                            Text(
                                text = strings.tr(
                                    "After $freeWaitMinutes minutes, you will get extra charge for waiting",
                                    "$freeWaitMinutes मिनट के बाद इंतज़ार का अतिरिक्त शुल्क मिलेगा"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 3
                            )
                        }
                    }
                }

                // Customer Name + Pickup Address + Info Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = ride.passengerName.ifBlank { strings.tr("Passenger", "यात्री") },
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = cleanPickupLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(Modifier.width(10.dp))

                    Surface(
                        onClick = { showExtraDetails = !showExtraDetails },
                        shape = RoundedCornerShape(12.dp),
                        color = ElevatedCard,
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier
                            .size(width = 74.dp, height = 54.dp)
                            .testTag("meet_customer_details_toggle")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = strings.tr("Toggle details", "विवरण देखें/छुपाएं"),
                                tint = SawariEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (showExtraDetails) strings.tr("Hide", "छुपाएं") else strings.tr("Info", "विवरण"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Icon(
                                    imageVector = if (showExtraDetails) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                                    contentDescription = null,
                                    tint = TextSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }

                if (showExtraDetails) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        fareBreakdownContent()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onOpenFullChat,
                                border = BorderStroke(1.dp, GlassBorder),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Rounded.ChatBubble, contentDescription = null, tint = SawariBlue, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (activeMessagesCount > 0) strings.tr("Chat ($activeMessagesCount)", "चैट ($activeMessagesCount)") else strings.tr("Chat", "चैट"),
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            OutlinedButton(
                                onClick = onOpenCancelDialog,
                                enabled = !isBusy,
                                border = BorderStroke(1.dp, SawariCoral),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("captain_cancel_ride_button")
                            ) {
                                Text(strings.tr("Cancel", "रद्द करें"), color = SawariCoral, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Green "➔ Start Ride" Swipe Slider matching Screenshot 2
                SawariSwipeActionSlider(
                    text = strings.tr("Start Ride", "राइड शुरू करें"),
                    enabled = !isBusy,
                    trackColor = StartRideGreen,
                    onConfirmed = onStartRideSlideConfirmed,
                    testTag = "captain_start_ride_slider"
                )
            }
        }
    }
}

@Composable
fun CaptainEnterRideOtpScreen(
    ride: SawariRide,
    otpValue: String,
    otpErrorMessage: String?,
    isBusy: Boolean,
    onOtpChange: (String) -> Unit,
    onOpenOrderOptions: () -> Unit,
    onSubmitOtp: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler {
        onBack()
    }

    val strings = LocalSawariStrings.current
    val vehicleLabel = remember(ride.vehicleType, strings.language) {
        VehicleType.fromRaw(ride.vehicleType).localizedName(strings.language)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CharcoalSurface)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("captain_enter_otp_screen")
    ) {
        // Top Header: ← | Start Ride | 📞
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("otp_screen_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = strings.back,
                        tint = TextPrimary
                    )
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = strings.tr("Start Ride", "राइड शुरू करें"),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            }

            SawariPhoneMessageCircleButton(
                onClick = onOpenOrderOptions,
                testTag = "otp_screen_order_options_button"
            )
        }

        // Order ID + Vehicle Badge & Customer Name Dark Strip matching Screenshot 3
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0F172A))
        ) {
            Text(
                text = strings.tr("Order ID: ${ride.id}", "ऑर्डर आईडी: ${ride.id}"),
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.9f),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(OtpDarkStrip)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.14f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TwoWheeler,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = vehicleLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = ride.passengerName.ifBlank { strings.tr("Passenger", "यात्री") },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Center OTP 4-Box Display
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = strings.tr("Enter OTP", "ओटीपी दर्ज करें"),
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary,
                fontWeight = FontWeight.ExtraBold
            )

            Spacer(Modifier.height(22.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (i in 0 until 4) {
                    val char = otpValue.getOrNull(i)?.toString().orEmpty()
                    val isFocused = otpValue.length == i
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ElevatedCard)
                            .border(
                                width = if (isFocused) 2.dp else 1.2.dp,
                                color = when {
                                    !otpErrorMessage.isNullOrBlank() -> SawariCoral
                                    isFocused -> TextPrimary
                                    else -> GlassBorder
                                },
                                shape = RoundedCornerShape(12.dp)
                            )
                            .testTag("captain_otp_box_$i"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = char,
                            style = MaterialTheme.typography.headlineSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            Text(
                text = strings.tr("Please ask customer for OTP", "कृपया ग्राहक से ओटीपी पूछें"),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )

            if (!otpErrorMessage.isNullOrBlank()) {
                Spacer(Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SawariCoralSurface,
                    border = BorderStroke(1.dp, SawariCoral),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("captain_ride_otp_error")
                ) {
                    Text(
                        text = otpErrorMessage,
                        style = MaterialTheme.typography.labelMedium,
                        color = SawariCoral,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            if (isBusy) {
                Spacer(Modifier.height(14.dp))
                CircularProgressIndicator(
                    modifier = Modifier.size(28.dp),
                    color = OtpSubmitBlue,
                    strokeWidth = 3.dp
                )
            }
        }

        // Custom Numeric Keypad matching Screenshot 3
        Surface(
            color = ObsidianBg,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9")
                )
                rows.forEach { rowDigits ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowDigits.forEach { digit ->
                            Surface(
                                onClick = {
                                    if (!isBusy && otpValue.length < 4) {
                                        onOtpChange(otpValue + digit)
                                    }
                                },
                                shape = RoundedCornerShape(24.dp),
                                color = CharcoalSurface,
                                shadowElevation = 1.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .testTag("otp_keypad_$digit")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = digit,
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom row: Backspace | 0 | Blue Return/Submit
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = {
                            if (!isBusy && otpValue.isNotEmpty()) {
                                onOtpChange(otpValue.dropLast(1))
                            }
                        },
                        shape = RoundedCornerShape(24.dp),
                        color = ElevatedCard,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("otp_keypad_backspace")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                contentDescription = strings.tr("Backspace", "मिटाएं"),
                                tint = TextPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            if (!isBusy && otpValue.length < 4) {
                                onOtpChange(otpValue + "0")
                            }
                        },
                        shape = RoundedCornerShape(24.dp),
                        color = CharcoalSurface,
                        shadowElevation = 1.dp,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("otp_keypad_0")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "0",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Medium,
                                color = TextPrimary
                            )
                        }
                    }

                    val canSubmit = otpValue.length == 4 && !isBusy
                    Surface(
                        onClick = { if (canSubmit) onSubmitOtp() },
                        enabled = canSubmit,
                        shape = RoundedCornerShape(24.dp),
                        color = if (canSubmit) OtpSubmitBlue else OtpSubmitBlue.copy(alpha = 0.45f),
                        shadowElevation = if (canSubmit) 4.dp else 0.dp,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("confirm_ride_otp_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardReturn,
                                contentDescription = strings.tr("Verify OTP and Start Ride", "ओटीपी सत्यापित कर राइड शुरू करें"),
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CaptainGoToDropView(
    captain: SawariCaptain,
    ride: SawariRide,
    cleanDropLabel: String,
    dropRoutePoints: List<GeoPoint>,
    liveSpeedKmh: Int,
    isSatellite: Boolean,
    isBusy: Boolean,
    showUseMapsPrompt: Boolean,
    activeMessagesCount: Int,
    onOpenDrawer: () -> Unit,
    onOpenOrderOptions: () -> Unit,
    onToggleSatellite: () -> Unit,
    onRequestGpsCenter: () -> Unit,
    onOpenSos: () -> Unit,
    onDismissUseMapsPrompt: () -> Unit,
    onOpenDropNavigation: () -> Unit,
    onOpenFullChat: () -> Unit,
    onReachedDropLocation: () -> Unit,
    onProceedToPayment: () -> Unit,
    onEmergencyEndTrip: () -> Unit,
    fareBreakdownContent: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalSawariStrings.current
    val isReachedDrop = ride.status == RideStatus.REACHED_DROP.wireValue
    var showDropDetails by rememberSaveable(ride.id) { mutableStateOf(false) }
    var recenterSeq by remember { mutableIntStateOf(0) }
    var recenterTarget by remember { mutableStateOf<GeoPoint?>(null) }

    val captainPoint = remember(captain.lat, captain.lng) { GeoPoint(captain.lat, captain.lng) }
    val dropPoint = remember(ride.dropLat, ride.dropLng) { GeoPoint(ride.dropLat, ride.dropLng) }
    val bearingDeg = remember(captain.lat, captain.lng, ride.dropLat, ride.dropLng) {
        BijnorGeoFence.calculateBearingDegrees(captain.lat, captain.lng, ride.dropLat, ride.dropLng)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CharcoalSurface)
            .testTag("captain_go_to_drop_screen")
    ) {
        // Header: ≡ | Go to drop | 📞
        Surface(
            color = CharcoalSurface,
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .statusBarsPadding()
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onOpenDrawer,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("go_to_drop_menu_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = strings.tr("Open Captain Menu", "कैप्टन मेनू खोलें"),
                        tint = TextPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Text(
                    text = if (isReachedDrop) strings.tr("At Drop Location", "ड्रॉप लोकेशन पर") else strings.tr("Go to drop", "ड्रॉप पर जाएं"),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                        .testTag("go_to_drop_header_title")
                )

                SawariPhoneMessageCircleButton(
                    onClick = onOpenOrderOptions,
                    testTag = "go_to_drop_order_options_button"
                )
            }
        }

        // Map with Speedometer Badge + Red Drop Pin ("Drop location")
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            BijnorDistrictMapView(
                pickupLatLng = GeoPoint(ride.pickupLat, ride.pickupLng),
                dropLatLng = dropPoint,
                routePoints = dropRoutePoints,
                onlineCaptains = emptyList(),
                isSatellite = isSatellite,
                pinMode = PinSelectionMode.NONE,
                interactivePins = false,
                onToggleSatellite = onToggleSatellite,
                onPinMoved = { _, _ -> },
                onRequestGpsCenter = onRequestGpsCenter,
                activeCaptainLocation = captainPoint,
                activeCaptainBearingDeg = bearingDeg,
                cameraFocusTarget = recenterTarget,
                cameraFocusZoom = 15.6,
                cameraFocusSeq = recenterSeq,
                showDistrictBanner = false,
                showDefaultMapControls = false,
                showTileAttribution = false,
                useRedDestinationPinForDrop = true,
                dropBadgeLabel = strings.tr("Drop location", "ड्रॉप लोकेशन"),
                dashedRoute = false,
                modifier = Modifier.fillMaxSize()
            )

            // Yellow Circular Speedometer Badge (top-left) matching Screenshot 4
            Surface(
                shape = CircleShape,
                color = DropActionYellow,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(14.dp)
                    .size(56.dp)
                    .testTag("captain_speedometer_badge")
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "$liveSpeedKmh",
                        style = MaterialTheme.typography.titleMedium,
                        color = DropActionYellowInk,
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 18.sp
                    )
                    Text(
                        text = strings.tr("km/h", "किमी/घं"),
                        style = MaterialTheme.typography.labelSmall,
                        color = DropActionYellowInk,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (!showUseMapsPrompt) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 14.dp, bottom = 74.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        onClick = {
                            recenterTarget = captainPoint
                            recenterSeq += 1
                            onRequestGpsCenter()
                        },
                        shape = CircleShape,
                        color = CharcoalSurface.copy(alpha = 0.96f),
                        border = BorderStroke(1.dp, GlassBorder),
                        shadowElevation = 6.dp,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.MyLocation,
                                contentDescription = strings.tr("Center Location", "लोकेशन केंद्रित करें"),
                                tint = SawariBlue,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = onOpenSos,
                        shape = CircleShape,
                        color = CharcoalSurface.copy(alpha = 0.96f),
                        border = BorderStroke(1.dp, GlassBorder),
                        shadowElevation = 6.dp,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = strings.tr("Emergency SOS", "आपातकालीन SOS"),
                                tint = SawariCoral,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                if (!isReachedDrop) {
                    Surface(
                        onClick = onOpenDropNavigation,
                        shape = CircleShape,
                        color = DropActionYellow,
                        shadowElevation = 8.dp,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 14.dp)
                            .heightIn(min = 48.dp)
                            .testTag("go_to_drop_nav_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Navigation,
                                contentDescription = null,
                                tint = DropActionYellowInk,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = strings.tr("Go to drop", "ड्रॉप पर जाएं"),
                                style = MaterialTheme.typography.titleSmall,
                                color = DropActionYellowInk,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }

        // Bottom Sheet: Screen 4 ("Perfect Pick-up! + Use Sawari Maps") OR Normal Drop Controls
        AnimatedContent(
            targetState = showUseMapsPrompt && !isReachedDrop,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "drop_bottom_sheet_transition"
        ) { showingPrompt ->
            if (showingPrompt) {
                Surface(
                    color = PerfectPickupBannerGreen,
                    shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
                    shadowElevation = 18.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Green "Perfect Pick-up!" celebratory strip
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.tr("Perfect Pick-up! \uD83C\uDF89", "सटीक पिकअप! \uD83C\uDF89"),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = strings.tr(
                                        "You started the ride at the right location",
                                        "आपने सही लोकेशन से राइड शुरू की है"
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.94f)
                                )
                            }
                        }

                        // White/Surface Card: "Use Sawari Maps"
                        Surface(
                            color = CharcoalSurface,
                            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .navigationBarsPadding()
                                    .padding(horizontal = 20.dp, vertical = 22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(SawariBlue.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Map,
                                        contentDescription = null,
                                        tint = SawariBlue,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }

                                Text(
                                    text = strings.tr("Use Sawari Maps", "सवारी मैप्स का उपयोग करें"),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )

                                Text(
                                    text = strings.tr(
                                        "For Maximum earnings, please follow the route suggested by Sawari.",
                                        "अधिकतम कमाई के लिए कृपया सवारी द्वारा सुझाए गए मार्ग का पालन करें।"
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                    textAlign = TextAlign.Center
                                )

                                Spacer(Modifier.height(4.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = onDismissUseMapsPrompt,
                                        border = BorderStroke(1.dp, GlassBorder),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 50.dp)
                                            .testTag("go_to_drop_no_thanks_button")
                                    ) {
                                        Text(
                                            text = strings.tr("No, thanks", "नहीं, धन्यवाद"),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }

                                    Button(
                                        onClick = {
                                            onDismissUseMapsPrompt()
                                            onOpenDropNavigation()
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = DropActionYellow,
                                            contentColor = DropActionYellowInk
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 50.dp)
                                            .testTag("go_to_drop_open_maps_button")
                                    ) {
                                        Text(
                                            text = strings.tr("Go To Maps", "मैप खोलें"),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Active Drop Controls Sheet
                Surface(
                    color = CharcoalSurface,
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    border = BorderStroke(1.dp, GlassBorder),
                    shadowElevation = 18.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = ride.passengerName.ifBlank { strings.tr("Passenger", "यात्री") },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = strings.tr("Drop: $cleanDropLabel", "ड्रॉप: $cleanDropLabel"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(Modifier.width(10.dp))

                            Surface(
                                onClick = { showDropDetails = !showDropDetails },
                                shape = RoundedCornerShape(12.dp),
                                color = ElevatedCard,
                                border = BorderStroke(1.dp, GlassBorder),
                                modifier = Modifier
                                    .size(width = 74.dp, height = 52.dp)
                                    .testTag("drop_details_toggle")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = if (showDropDetails) strings.tr("Hide", "छुपाएं") else strings.tr("Info", "विवरण"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Icon(
                                        imageVector = if (showDropDetails) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                                        contentDescription = null,
                                        tint = TextSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        if (showDropDetails) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 220.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                fareBreakdownContent()
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = onOpenFullChat,
                                        border = BorderStroke(1.dp, GlassBorder),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.ChatBubble, contentDescription = null, tint = SawariBlue, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = if (activeMessagesCount > 0) strings.tr("Chat ($activeMessagesCount)", "चैट ($activeMessagesCount)") else strings.tr("Chat", "चैट"),
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = onEmergencyEndTrip,
                                        enabled = !isBusy,
                                        border = BorderStroke(1.dp, SawariCoral),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("captain_emergency_end_button")
                                    ) {
                                        Text(strings.tr("End Trip", "ट्रिप समाप्त करें"), color = SawariCoral, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        SawariSwipeActionSlider(
                            text = strings.tr("Complete Ride", "राइड पूरी करें"),
                            enabled = !isBusy,
                            trackColor = CompleteRideCrimson,
                            onConfirmed = onProceedToPayment,
                            testTag = "captain_complete_ride_button"
                        )
                    }
                }
            }
        }
    }
}
