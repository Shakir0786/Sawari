package Sawari.com.ui.components

import android.speech.tts.TextToSpeech
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pin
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import Sawari.com.geo.BijnorGeoFence
import Sawari.com.geo.GeoPoint
import Sawari.com.geo.MercatorMapProjection
import Sawari.com.geo.OsrmRouteResult
import Sawari.com.model.SawariCaptain
import Sawari.com.model.SawariRide
import Sawari.com.model.VehicleType
import Sawari.com.ui.i18n.LocalSawariStrings
import Sawari.com.ui.i18n.SawariLanguage
import Sawari.com.ui.i18n.tr
import Sawari.com.ui.theme.CharcoalSurface
import Sawari.com.ui.theme.ElevatedCard
import Sawari.com.ui.theme.GlassBorder
import Sawari.com.ui.theme.OnAmberText
import Sawari.com.ui.theme.SawariAmber
import Sawari.com.ui.theme.SawariAmberDark
import Sawari.com.ui.theme.SawariBlue
import Sawari.com.ui.theme.SawariCoral
import Sawari.com.ui.theme.SawariEmerald
import Sawari.com.ui.theme.TextPrimary
import Sawari.com.ui.theme.TextSecondary
import Sawari.com.viewmodel.PinSelectionMode
import java.util.Locale

private val PickupActionYellow = Color(0xFFFACC15)
private val PickupActionYellowInk = Color(0xFF0F172A)
private val PickupArrivedBlue = Color(0xFF1D6CE0)
private val NavDirectionTeal = Color(0xFF065F5B)
private val NavReCentreBlue = Color(0xFF2563EB)

@Composable
fun CaptainGoToPickupZoneView(
    captain: SawariCaptain,
    ride: SawariRide,
    cleanPickupLabel: String,
    pickupRoute: OsrmRouteResult?,
    distanceToPickupMeters: Double,
    isWithinPickupProximity: Boolean,
    formattedDistanceAway: String,
    isSatellite: Boolean,
    isBusy: Boolean,
    showQuickMessagePrompt: Boolean,
    activeMessagesCount: Int,
    onOpenDrawer: () -> Unit,
    onOpenOrderOptions: () -> Unit,
    onToggleSatellite: () -> Unit,
    onRequestGpsCenter: () -> Unit,
    onOpenSos: () -> Unit,
    onLaunchInAppNavigation: () -> Unit,
    onSendQuickMessage: (String) -> Unit,
    onDismissQuickMessage: () -> Unit,
    onOpenFullChat: () -> Unit,
    onArrivedAtPickup: () -> Unit,
    onOpenOtpModal: () -> Unit,
    onOpenCancelDialog: () -> Unit,
    fareBreakdownContent: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalSawariStrings.current
    val defaultQuickMsg = strings.tr(
        "I'll be there soon. Kindly wait for me",
        "मैं जल्द ही पहुँच रहा हूँ। कृपया प्रतीक्षा करें"
    )
    var quickMessageDraft by rememberSaveable(ride.id) {
        mutableStateOf(defaultQuickMsg)
    }
    var showExtraRideDetails by rememberSaveable(ride.id) { mutableStateOf(false) }
    var recenterSeq by remember { mutableIntStateOf(0) }
    var recenterTarget by remember { mutableStateOf<GeoPoint?>(null) }

    val captainPoint = remember(captain.lat, captain.lng) {
        GeoPoint(captain.lat, captain.lng)
    }
    val pickupPoint = remember(ride.pickupLat, ride.pickupLng) {
        GeoPoint(ride.pickupLat, ride.pickupLng)
    }
    val bearingDeg = remember(captain.lat, captain.lng, ride.pickupLat, ride.pickupLng) {
        BijnorGeoFence.calculateBearingDegrees(
            captain.lat,
            captain.lng,
            ride.pickupLat,
            ride.pickupLng
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CharcoalSurface)
    ) {
        // Top Header: Menu | Go to Pickup Zone | Call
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
                        .testTag("captain_pickup_menu_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = strings.tr("Open Captain Menu", "कैप्टन मेनू खोलें"),
                        tint = TextPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Text(
                    text = if (isWithinPickupProximity) {
                        strings.tr("Inside the Pickup Zone", "पिकअप ज़ोन के अंदर")
                    } else {
                        strings.tr("Go to Pickup Zone", "पिकअप ज़ोन पर जाएं")
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                        .testTag("captain_go_to_pickup_zone_title")
                )

                SawariPhoneMessageCircleButton(
                    onClick = onOpenOrderOptions,
                    testTag = "captain_pickup_order_options_button"
                )
            }
        }

        // Map Area + Floating Action Overlay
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
                cameraFocusTarget = recenterTarget,
                cameraFocusZoom = 15.6,
                cameraFocusSeq = recenterSeq,
                showDistrictBanner = false,
                showDefaultMapControls = false,
                showTileAttribution = false,
                showPickupHereBadge = true,
                dashedRoute = true,
                modifier = Modifier.fillMaxSize()
            )

            // Right-side Recenter + SOS circular buttons
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 14.dp, bottom = if (showQuickMessagePrompt) 22.dp else 74.dp),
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
                        .testTag("pickup_zone_recenter_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.MyLocation,
                            contentDescription = strings.tr("Center on Captain Location", "कैप्टन लोकेशन पर केंद्रित करें"),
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
                        .testTag("pickup_zone_sos_button")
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

            // Floating Yellow "▲ Go to pickup" Pill
            Surface(
                onClick = onLaunchInAppNavigation,
                shape = CircleShape,
                color = PickupActionYellow,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp)
                    .heightIn(min = 48.dp)
                    .testTag("captain_go_to_pickup_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Navigation,
                        contentDescription = null,
                        tint = PickupActionYellowInk,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = strings.tr("Go to pickup", "पिकअप पर जाएं"),
                        style = MaterialTheme.typography.titleSmall,
                        color = PickupActionYellowInk,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        // Bottom Sheet: Screen 1 ("Send message to customer") -> Screen 2 (Customer Card + Arrived)
        AnimatedContent(
            targetState = showQuickMessagePrompt,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "pickup_bottom_sheet_transition"
        ) { showingQuickPrompt ->
            if (showingQuickPrompt) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .imePadding()
                ) {
                    Surface(
                        color = CharcoalSurface,
                        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                        border = BorderStroke(1.dp, GlassBorder),
                        shadowElevation = 18.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 18.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 20.dp, vertical = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(PickupArrivedBlue),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ChatBubble,
                                    contentDescription = strings.tr("Customer Quick Message", "ग्राहक त्वरित संदेश"),
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Text(
                                text = strings.tr("Send message to customer", "ग्राहक को संदेश भेजें"),
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = ElevatedCard,
                                    border = BorderStroke(1.dp, GlassBorder),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 14.dp)
                                    ) {
                                        BasicTextField(
                                            value = quickMessageDraft,
                                            onValueChange = { quickMessageDraft = it },
                                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                                color = TextPrimary,
                                                fontWeight = FontWeight.Medium
                                            ),
                                            cursorBrush = SolidColor(SawariBlue),
                                            maxLines = 2,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("quick_message_input")
                                        )
                                    }
                                }

                                Surface(
                                    onClick = {
                                        val finalMsg = quickMessageDraft.trim()
                                            .ifBlank { defaultQuickMsg }
                                        onSendQuickMessage(finalMsg)
                                        onDismissQuickMessage()
                                    },
                                    shape = CircleShape,
                                    color = PickupActionYellow,
                                    shadowElevation = 6.dp,
                                    modifier = Modifier
                                        .size(52.dp)
                                        .testTag("quick_message_send_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Send,
                                            contentDescription = strings.tr("Send quick message to customer", "ग्राहक को त्वरित संदेश भेजें"),
                                            tint = PickupActionYellowInk,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Circular Close 'X' button sitting cleanly on top-right edge of the prompt
                    Surface(
                        onClick = onDismissQuickMessage,
                        shape = CircleShape,
                        color = CharcoalSurface,
                        border = BorderStroke(1.dp, GlassBorder),
                        shadowElevation = 8.dp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(end = 16.dp)
                            .size(48.dp)
                            .testTag("quick_message_close_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = strings.tr("Close quick message prompt", "त्वरित संदेश बंद करें"),
                                tint = TextPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            } else {
                // Screen 2: Customer Pickup Card + "Message customer" + "➔ Arrived"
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
                                    text = cleanPickupLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = strings.tr(
                                            "$formattedDistanceAway away • ₹${ride.effectiveCaptainEarningInr}",
                                            "$formattedDistanceAway दूर • ₹${ride.effectiveCaptainEarningInr}"
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SawariEmerald,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (ride.extraTipInr > 0L) {
                                        Surface(
                                            shape = CircleShape,
                                            color = SawariEmerald.copy(alpha = 0.14f)
                                        ) {
                                            Text(
                                                text = strings.tr("Extra +₹${ride.extraTipInr}", "अतिरिक्त +₹${ride.extraTipInr}"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = SawariEmerald,
                                                fontWeight = FontWeight.ExtraBold,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.width(10.dp))

                            // Compact location badge thumbnail on the right (tappable to expand ride fare/OTP/cancel)
                            Surface(
                                onClick = { showExtraRideDetails = !showExtraRideDetails },
                                shape = RoundedCornerShape(12.dp),
                                color = ElevatedCard,
                                border = BorderStroke(1.dp, GlassBorder),
                                modifier = Modifier
                                    .size(width = 76.dp, height = 58.dp)
                                    .testTag("pickup_zone_details_toggle")
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.LocationOn,
                                            contentDescription = strings.tr("Toggle ride details", "राइड विवरण देखें/छुपाएं"),
                                            tint = SawariEmerald,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = if (showExtraRideDetails) strings.tr("Hide", "छुपाएं") else strings.tr("Info", "विवरण"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextPrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Icon(
                                                imageVector = if (showExtraRideDetails) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                                                contentDescription = null,
                                                tint = TextSecondary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (showExtraRideDetails) {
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
                                        onClick = onOpenOtpModal,
                                        enabled = !isBusy,
                                        border = BorderStroke(1.dp, SawariAmber),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("pickup_zone_otp_shortcut")
                                    ) {
                                        Icon(Icons.Rounded.Pin, contentDescription = null, tint = SawariAmberDark, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(strings.tr("Enter OTP", "ओटीपी दर्ज करें"), color = TextPrimary, fontWeight = FontWeight.Bold)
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
                                        Text(strings.tr("Cancel Ride", "राइड रद्द करें"), color = SawariCoral, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        // Outlined "💬 Message customer" Button
                        OutlinedButton(
                            onClick = onOpenFullChat,
                            border = BorderStroke(1.dp, GlassBorder),
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("captain_message_customer_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChatBubble,
                                contentDescription = null,
                                tint = PickupArrivedBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (activeMessagesCount > 0) {
                                    strings.tr("Message customer ($activeMessagesCount)", "ग्राहक को संदेश भेजें ($activeMessagesCount)")
                                } else {
                                    strings.tr("Message customer", "ग्राहक को संदेश भेजें")
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        // Full-Width Slide-to-Confirm "➔ Arrived" Slider
                        SawariSwipeActionSlider(
                            text = if (isWithinPickupProximity) {
                                strings.tr("Arrived", "पिकअप पर पहुंचे")
                            } else {
                                strings.tr("Arrived ($formattedDistanceAway)", "पहुंचे ($formattedDistanceAway)")
                            },
                            enabled = isWithinPickupProximity && !isBusy,
                            trackColor = PickupArrivedBlue,
                            onConfirmed = onArrivedAtPickup,
                            testTag = "captain_arrived_pickup_button"
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SawariSwipeActionSlider(
    text: String,
    enabled: Boolean,
    trackColor: Color,
    onConfirmed: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val thumbSizeDp = 44.dp
    val trackPaddingDp = 5.dp
    val thumbSizePx = with(density) { thumbSizeDp.toPx() }
    val trackPaddingPx = with(density) { trackPaddingDp.toPx() }

    var trackWidthPx by remember { mutableIntStateOf(0) }
    val dragOffsetPx = remember { Animatable(0f) }
    var triggered by remember(text, enabled) { mutableStateOf(false) }

    val maxDragPx = (trackWidthPx.toFloat() - thumbSizePx - trackPaddingPx * 2f).coerceAtLeast(1f)
    val progress = (dragOffsetPx.value / maxDragPx).coerceIn(0f, 1f)

    Surface(
        shape = CircleShape,
        color = if (enabled) trackColor else ElevatedCard,
        border = if (enabled) null else BorderStroke(1.dp, GlassBorder),
        shadowElevation = if (enabled) 6.dp else 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .onSizeChanged { trackWidthPx = it.width }
            .semantics {
                if (enabled) {
                    onClick(label = text) {
                        onConfirmed()
                        true
                    }
                }
            }
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(trackPaddingDp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium,
                color = if (enabled) Color.White.copy(alpha = (1f - progress * 0.7f).coerceIn(0.25f, 1f)) else TextSecondary,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 52.dp)
            )

            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset { IntOffset(dragOffsetPx.value.roundToInt(), 0) }
                    .size(thumbSizeDp)
                    .clip(CircleShape)
                    .background(
                        if (enabled) Color.White.copy(alpha = 0.25f)
                        else CharcoalSurface
                    )
                    .pointerInput(enabled, maxDragPx) {
                        if (!enabled) return@pointerInput
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                if (!triggered && dragOffsetPx.value >= maxDragPx * 0.65f) {
                                    triggered = true
                                    scope.launch {
                                        dragOffsetPx.animateTo(maxDragPx, spring())
                                        onConfirmed()
                                        dragOffsetPx.snapTo(0f)
                                        triggered = false
                                    }
                                } else {
                                    scope.launch {
                                        dragOffsetPx.animateTo(0f, spring())
                                    }
                                }
                            },
                            onDragCancel = {
                                scope.launch {
                                    dragOffsetPx.animateTo(0f, spring())
                                }
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                if (!triggered) {
                                    val target = (dragOffsetPx.value + dragAmount).coerceIn(0f, maxDragPx)
                                    scope.launch {
                                        dragOffsetPx.snapTo(target)
                                        if (target >= maxDragPx * 0.88f && !triggered) {
                                            triggered = true
                                            onConfirmed()
                                            dragOffsetPx.snapTo(0f)
                                            triggered = false
                                        }
                                    }
                                }
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = text,
                    tint = if (enabled) Color.White else TextSecondary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
fun CaptainInAppNavigationOverlay(
    captain: SawariCaptain,
    ride: SawariRide,
    cleanPickupLabel: String,
    pickupRoute: OsrmRouteResult?,
    distanceToPickupMeters: Double,
    isWithinPickupProximity: Boolean,
    isSatellite: Boolean,
    onToggleSatellite: () -> Unit,
    onRequestGpsCenter: () -> Unit,
    onOpenSos: () -> Unit,
    onOpenChat: () -> Unit,
    onCloseNavigation: () -> Unit,
    modifier: Modifier = Modifier,
    destinationPointOverride: GeoPoint? = null,
    destinationLabelOverride: String? = null,
    voiceDestinationWord: String = "pickup",
    arrivalBannerText: String = "You have reached the location \uD83D\uDE4C"
) {
    BackHandler {
        onCloseNavigation()
    }

    val context = LocalContext.current
    val strings = LocalSawariStrings.current
    val resolvedArrivalBanner = if (arrivalBannerText == "You have reached the location \uD83D\uDE4C" && strings.language == SawariLanguage.HINDI) {
        "आप लोकेशन पर पहुँच गए हैं \uD83D\uDE4C"
    } else {
        arrivalBannerText
    }
    var isVoiceMuted by rememberSaveable { mutableStateOf(false) }
    var ttsReady by remember { mutableStateOf(false) }
    val tts = remember(context) {
        var instance: TextToSpeech? = null
        runCatching {
            instance = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    runCatching { instance?.language = Locale.ENGLISH }
                    ttsReady = true
                }
            }
        }
        instance
    }

    DisposableEffect(tts) {
        onDispose {
            runCatching {
                tts?.stop()
                tts?.shutdown()
            }
        }
    }

    val captainPoint = remember(captain.lat, captain.lng) {
        GeoPoint(captain.lat, captain.lng)
    }
    val pickupPoint = destinationPointOverride ?: remember(ride.pickupLat, ride.pickupLng) {
        GeoPoint(ride.pickupLat, ride.pickupLng)
    }
    val effectiveDestinationLabel = destinationLabelOverride ?: cleanPickupLabel
    val nextNavPoint = remember(pickupRoute, captainPoint, pickupPoint) {
        val pts = pickupRoute?.points.orEmpty()
        pts.drop(1).firstOrNull() ?: pickupPoint
    }
    val bearingDeg = remember(captainPoint, nextNavPoint) {
        BijnorGeoFence.calculateBearingDegrees(
            captainPoint.latitude,
            captainPoint.longitude,
            nextNavPoint.latitude,
            nextNavPoint.longitude
        )
    }
    val headingInstruction = remember(captainPoint, nextNavPoint) {
        BijnorGeoFence.formatNavigationHeadingInstruction(
            captainPoint.latitude,
            captainPoint.longitude,
            nextNavPoint.latitude,
            nextNavPoint.longitude
        )
    }

    val vehicleType = remember(captain.vehicleType, ride.vehicleType) {
        VehicleType.fromRaw(captain.vehicleType.ifBlank { ride.vehicleType })
    }
    val etaMinutes = remember(distanceToPickupMeters, pickupRoute?.durationMinutes, vehicleType) {
        BijnorGeoFence.calculatePickupNavEtaMinutes(
            straightDistanceMeters = distanceToPickupMeters,
            osrmDurationMinutes = pickupRoute?.durationMinutes,
            vehicleType = vehicleType
        )
    }
    val displayRoadKm = remember(distanceToPickupMeters, pickupRoute?.distanceKm) {
        val osrmKm = pickupRoute?.distanceKm ?: 0.0
        val roadKm = if (osrmKm > 0.0 && distanceToPickupMeters > 400.0) {
            osrmKm
        } else {
            (distanceToPickupMeters / 1000.0).coerceAtLeast(0.1)
        }
        String.format(Locale.US, "%.1f km", roadKm)
    }
    val arrivalClockText = remember(etaMinutes) {
        BijnorGeoFence.formatNavigationEtaClock(etaMinutes)
    }

    var focusSeq by remember { mutableIntStateOf(1) }
    var focusTarget by remember { mutableStateOf<GeoPoint?>(captainPoint) }
    var focusZoom by remember { mutableStateOf(16.6) }

    LaunchedEffect(isWithinPickupProximity) {
        if (isWithinPickupProximity) {
            focusTarget = pickupPoint
            focusZoom = 17.6
            focusSeq += 1
        }
    }

    var lastSpokenAnnouncement by remember { mutableStateOf("") }
    LaunchedEffect(ttsReady, isVoiceMuted, isWithinPickupProximity, headingInstruction) {
        if (!ttsReady || isVoiceMuted) return@LaunchedEffect
        val announcement = if (isWithinPickupProximity) {
            "You have reached the $voiceDestinationWord location"
        } else {
            "$headingInstruction towards $voiceDestinationWord"
        }
        if (announcement != lastSpokenAnnouncement) {
            lastSpokenAnnouncement = announcement
            runCatching {
                tts?.speak(announcement, TextToSpeech.QUEUE_FLUSH, null, "sawari_nav_${System.currentTimeMillis()}")
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CharcoalSurface)
            .testTag("captain_in_app_navigation_overlay")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Live Full-Screen Navigation Map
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
                    cameraFocusTarget = focusTarget,
                    cameraFocusZoom = focusZoom,
                    cameraFocusSeq = focusSeq,
                    showDistrictBanner = false,
                    showDefaultMapControls = false,
                    showTileAttribution = false,
                    useRedDestinationPinForPickup = true,
                    dashedRoute = false,
                    routeZeroMinTag = if (isWithinPickupProximity) strings.tr("0 min", "0 मि") else null,
                    modifier = Modifier.fillMaxSize()
                )

                // Screen 3: Deep Teal Turn-by-Turn Header Banner
                if (!isWithinPickupProximity) {
                    Surface(
                        color = NavDirectionTeal,
                        shape = RoundedCornerShape(16.dp),
                        shadowElevation = 8.dp,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .statusBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .fillMaxWidth()
                            .testTag("captain_nav_direction_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowUpward,
                                contentDescription = headingInstruction,
                                tint = Color.White,
                                modifier = Modifier
                                    .size(32.dp)
                                    .rotate(bearingDeg.toFloat())
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = headingInstruction,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = effectiveDestinationLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.82f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Voice Mute / Unmute Button (top-right, clear of banner)
                Surface(
                    onClick = {
                        isVoiceMuted = !isVoiceMuted
                        if (isVoiceMuted) {
                            runCatching { tts?.stop() }
                        }
                    },
                    shape = CircleShape,
                    color = CharcoalSurface.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, GlassBorder),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(
                            top = if (isWithinPickupProximity) 16.dp else 106.dp,
                            end = 14.dp
                        )
                        .size(48.dp)
                        .testTag("captain_nav_mute_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isVoiceMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = if (isVoiceMuted) strings.tr("Unmute Voice Guidance", "वॉइस गाइडेंस चालू करें") else strings.tr("Mute Voice Guidance", "वॉइस गाइडेंस बंद करें"),
                            tint = TextPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // Bottom-left "Re-centre" Pill (visible while navigating to pickup)
                if (!isWithinPickupProximity) {
                    Surface(
                        onClick = {
                            focusTarget = captainPoint
                            focusZoom = 16.8
                            focusSeq += 1
                            onRequestGpsCenter()
                        },
                        shape = CircleShape,
                        color = CharcoalSurface.copy(alpha = 0.96f),
                        border = BorderStroke(1.dp, GlassBorder),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 14.dp, bottom = 16.dp)
                            .heightIn(min = 48.dp)
                            .testTag("captain_nav_recenter_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NearMe,
                                contentDescription = null,
                                tint = NavReCentreBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = strings.tr("Re-centre", "पुनः केंद्रित करें"),
                                style = MaterialTheme.typography.labelLarge,
                                color = NavReCentreBlue,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Bottom-right Circular SOS Button
                Surface(
                    onClick = onOpenSos,
                    shape = CircleShape,
                    color = CharcoalSurface.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, GlassBorder),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 14.dp, bottom = 16.dp)
                        .size(48.dp)
                        .testTag("captain_nav_sos_button")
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

            // Bottom Navigation Bar: Screen 3 (ETA + Chat + X) vs Screen 4 ("You have reached..." + "Close Maps")
            Surface(
                color = CharcoalSurface,
                border = BorderStroke(1.dp, GlassBorder),
                shadowElevation = 18.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                AnimatedContent(
                    targetState = isWithinPickupProximity,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "nav_bottom_bar_arrival"
                ) { arrived ->
                    if (!arrived) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = strings.tr("$etaMinutes min", "$etaMinutes मिनट"),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = SawariAmberDark,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                                Text(
                                    text = "$displayRoadKm • $arrivalClockText",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    onClick = onOpenChat,
                                    shape = CircleShape,
                                    color = PickupArrivedBlue,
                                    shadowElevation = 4.dp,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("captain_nav_chat_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.ChatBubble,
                                            contentDescription = strings.tr("Message Customer", "ग्राहक को संदेश भेजें"),
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                Surface(
                                    onClick = onCloseNavigation,
                                    shape = CircleShape,
                                    color = CharcoalSurface,
                                    border = BorderStroke(1.2.dp, GlassBorder),
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("captain_nav_close_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = strings.tr("Exit Navigation", "नेविगेशन बंद करें"),
                                            tint = TextPrimary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        // Screen 4: Reached Pickup Location Bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = resolvedArrivalBanner,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp)
                                    .testTag("captain_nav_arrived_text")
                            )

                            Button(
                                onClick = onCloseNavigation,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PickupActionYellow,
                                    contentColor = PickupActionYellowInk
                                ),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("captain_nav_close_maps_button")
                            ) {
                                Text(
                                    text = strings.tr("Close Maps", "मैप बंद करें"),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
