package Sawari.com.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import Sawari.com.geo.BijnorGeoFence
import Sawari.com.geo.GeoPoint
import Sawari.com.model.RideStatus
import Sawari.com.model.SawariRide
import Sawari.com.safety.SAFETY_ALERT_KML_BOUNDARY_EXIT
import Sawari.com.safety.SAFETY_ALERT_LONG_STOP
import Sawari.com.safety.SAFETY_ALERT_ROUTE_DEVIATION
import Sawari.com.safety.SAFETY_CHECK_AUTO_ESCALATION_SECONDS
import Sawari.com.safety.SAFETY_TRIGGER_CAPTAIN
import Sawari.com.safety.SAFETY_TRIGGER_PASSENGER
import Sawari.com.safety.SafetyRadarEngine
import Sawari.com.safety.SafetyRadarTrackerState
import Sawari.com.ui.i18n.LocalSawariStrings
import Sawari.com.ui.theme.CharcoalSurface
import Sawari.com.ui.theme.GlassBorder
import Sawari.com.ui.theme.SawariAmber
import Sawari.com.ui.theme.SawariEmerald
import Sawari.com.ui.theme.TextPrimary
import Sawari.com.ui.theme.TextSecondary
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.delay

private val SafetyCrimson = Color(0xFFDC2626)
private val WhatsAppGreen = Color(0xFF16A34A)

/**
 * Periodically monitors live GPS during an active ONGOING ride against:
 *  - Planned route (> 500m deviation)
 *  - Configured KML Bijnor District boundary exit
 *  - Unusual long stationary stop (< 20m movement for > 3 minutes)
 *
 * Displays the high-visibility "Safety Radar Check" dialog with a 30-second auto-escalation timer.
 */
@Composable
fun ActiveRideSafetyRadarMonitor(
    activeRide: SawariRide?,
    isCaptain: Boolean,
    liveVehicleLocation: GeoPoint?,
    plannedRoutePoints: List<GeoPoint>,
    onEscalateAlert: (ride: SawariRide, alertType: String, triggeredBy: String, lat: Double, lng: Double) -> Unit,
    onLogSafe: (ride: SawariRide, alertType: String, triggeredBy: String, lat: Double, lng: Double) -> Unit
) {
    val context = LocalContext.current
    val currentLiveLocation by rememberUpdatedState(liveVehicleLocation)
    val currentRoutePoints by rememberUpdatedState(plannedRoutePoints)
    val currentOnEscalate by rememberUpdatedState(onEscalateAlert)
    val currentOnLogSafe by rememberUpdatedState(onLogSafe)

    var deviceGpsPoint by remember { mutableStateOf<GeoPoint?>(null) }
    var trackerState by remember(activeRide?.id) {
        mutableStateOf(SafetyRadarTrackerState(rideId = activeRide?.id.orEmpty()))
    }
    var pendingAlertType by remember(activeRide?.id) { mutableStateOf<String?>(null) }
    var pendingAlertCoords by remember(activeRide?.id) { mutableStateOf<GeoPoint?>(null) }
    var pendingDetailNote by remember(activeRide?.id) { mutableStateOf("") }

    val isOngoingRide = activeRide != null && activeRide.status == RideStatus.ONGOING.wireValue
    val triggeredBy = if (isCaptain) SAFETY_TRIGGER_CAPTAIN else SAFETY_TRIGGER_PASSENGER

    // Periodic live GPS sampling & safety radar evaluation every 5 seconds while ride is ONGOING
    LaunchedEffect(activeRide?.id, isOngoingRide) {
        if (!isOngoingRide || activeRide == null) {
            pendingAlertType = null
            return@LaunchedEffect
        }
        val fusedClient = runCatching { LocationServices.getFusedLocationProviderClient(context) }.getOrNull()
        while (true) {
            val hasPerm = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED

            if (hasPerm && fusedClient != null) {
                runCatching {
                    fusedClient.lastLocation.addOnSuccessListener { loc ->
                        if (loc != null && loc.latitude != 0.0 && loc.longitude != 0.0) {
                            deviceGpsPoint = GeoPoint(loc.latitude, loc.longitude)
                        }
                    }
                }
            }

            // Prefer live captain/vehicle telemetry, fallback to device GPS, fallback to pickup
            val samplePoint = currentLiveLocation
                ?: deviceGpsPoint
                ?: GeoPoint(activeRide.pickupLat, activeRide.pickupLng)

            if (pendingAlertType == null) {
                val eval = SafetyRadarEngine.evaluateSample(
                    rideId = activeRide.id,
                    currentPoint = samplePoint,
                    plannedRoute = currentRoutePoints,
                    pickupPoint = GeoPoint(activeRide.pickupLat, activeRide.pickupLng),
                    dropPoint = GeoPoint(activeRide.dropLat, activeRide.dropLng),
                    nowMs = System.currentTimeMillis(),
                    previousState = trackerState
                )
                trackerState = eval.nextState
                if (eval.triggeredAlertType != null) {
                    pendingAlertType = eval.triggeredAlertType
                    pendingAlertCoords = samplePoint
                    pendingDetailNote = when (eval.triggeredAlertType) {
                        SAFETY_ALERT_KML_BOUNDARY_EXIT ->
                            "Vehicle moved outside the Sawari KML service area boundary."
                        SAFETY_ALERT_ROUTE_DEVIATION ->
                            "Vehicle is ${BijnorGeoFence.formatDistanceMeters(eval.deviationMeters)} off the planned route."
                        SAFETY_ALERT_LONG_STOP ->
                            "Vehicle has been stationary for ${(eval.stationaryDurationMs / 60_000L).coerceAtLeast(3L)}+ minutes mid-ride."
                        else -> ""
                    }
                }
            }
            delay(5_000L)
        }
    }

    val activePendingType = pendingAlertType
    if (isOngoingRide && activeRide != null && activePendingType != null) {
        val alertPoint = pendingAlertCoords
            ?: currentLiveLocation
            ?: deviceGpsPoint
            ?: GeoPoint(activeRide.pickupLat, activeRide.pickupLng)

        SafetyRadarCheckDialog(
            alertType = activePendingType,
            detailNote = pendingDetailNote,
            onConfirmSafe = {
                trackerState = SafetyRadarEngine.recordSafeConfirmation(
                    state = trackerState,
                    alertType = activePendingType,
                    currentPoint = alertPoint,
                    nowMs = System.currentTimeMillis()
                )
                currentOnLogSafe(
                    activeRide,
                    activePendingType,
                    triggeredBy,
                    alertPoint.latitude,
                    alertPoint.longitude
                )
                pendingAlertType = null
            },
            onNeedHelpOrTimeout = {
                trackerState = SafetyRadarEngine.recordSafeConfirmation(
                    state = trackerState,
                    alertType = activePendingType,
                    currentPoint = alertPoint,
                    nowMs = System.currentTimeMillis()
                )
                currentOnEscalate(
                    activeRide,
                    activePendingType,
                    triggeredBy,
                    alertPoint.latitude,
                    alertPoint.longitude
                )
                pendingAlertType = null
            }
        )
    }
}

@Composable
fun SafetyRadarCheckDialog(
    alertType: String,
    detailNote: String,
    onConfirmSafe: () -> Unit,
    onNeedHelpOrTimeout: () -> Unit
) {
    var remainingSeconds by remember(alertType) {
        mutableIntStateOf(SAFETY_CHECK_AUTO_ESCALATION_SECONDS)
    }
    var actionTaken by remember(alertType) { mutableStateOf(false) }

    LaunchedEffect(alertType) {
        while (remainingSeconds > 0 && !actionTaken) {
            delay(1_000L)
            remainingSeconds -= 1
        }
        if (!actionTaken) {
            actionTaken = true
            onNeedHelpOrTimeout()
        }
    }

    val progress = (remainingSeconds.toFloat() / SAFETY_CHECK_AUTO_ESCALATION_SECONDS.toFloat())
        .coerceIn(0f, 1f)

    AlertDialog(
        onDismissRequest = { /* Mandatory explicit safety choice or 30s auto-escalation */ },
        containerColor = CharcoalSurface,
        icon = {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(SafetyCrimson.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Radar,
                    contentDescription = "Safety Radar Check",
                    tint = SafetyCrimson,
                    modifier = Modifier.size(34.dp)
                )
            }
        },
        title = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = SafetyCrimson,
                    contentColor = Color.White
                ) {
                    Text(
                        text = alertType.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = "Safety Radar Check",
                    style = MaterialTheme.typography.titleLarge,
                    color = SafetyCrimson,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Unusual route change or stop detected. Are you safe?",
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                if (detailNote.isNotBlank()) {
                    Text(
                        text = detailNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SafetyCrimson.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, SafetyCrimson.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Auto-alerting Admin in ${remainingSeconds}s if no response",
                            style = MaterialTheme.typography.labelMedium,
                            color = SafetyCrimson,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.testTag("safety_radar_countdown_text")
                        )
                        LinearProgressIndicator(
                            progress = { progress },
                            color = SafetyCrimson,
                            trackColor = SafetyCrimson.copy(alpha = 0.22f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape)
                        )
                    }
                }
                Button(
                    onClick = {
                        if (!actionTaken) {
                            actionTaken = true
                            onNeedHelpOrTimeout()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SafetyCrimson,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("safety_radar_need_help_button")
                ) {
                    Icon(Icons.Rounded.Warning, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Need Help", fontWeight = FontWeight.ExtraBold)
                }
                OutlinedButton(
                    onClick = {
                        if (!actionTaken) {
                            actionTaken = true
                            onConfirmSafe()
                        }
                    },
                    border = BorderStroke(1.5.dp, SawariEmerald),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SawariEmerald),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("safety_radar_yes_safe_button")
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Yes, I'm Safe", fontWeight = FontWeight.ExtraBold)
                }
            }
        },
        confirmButton = {}
    )
}

/**
 * One-Tap Safety Shield / SOS Quick Action Menu for both Passenger and Captain Active Ride screens.
 */
@Composable
fun SafetyShieldSosMenuDialog(
    ride: SawariRide,
    isCaptain: Boolean,
    latitude: Double,
    longitude: Double,
    adminHelplinePhone: String = "",
    isBusy: Boolean = false,
    onTriggerEmergencySosToAdmin: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalSawariStrings.current
    val cleanHelpline = adminHelplinePhone.trim().takeIf { it.isNotBlank() && it != "+919999999999" }.orEmpty()
    val areaName = remember(latitude, longitude) {
        BijnorGeoFence.resolveNearestAreaName(latitude, longitude)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CharcoalSurface,
        icon = {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(SafetyCrimson.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = "Safety Shield / SOS",
                    tint = SafetyCrimson,
                    modifier = Modifier.size(32.dp)
                )
            }
        },
        title = {
            Text(
                text = "Safety Shield / SOS",
                style = MaterialTheme.typography.titleLarge,
                color = SafetyCrimson,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Live GPS active near $areaName • Ride ${ride.id.takeLast(8).uppercase()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                // Primary Option A: Trigger Emergency SOS to Admin
                Button(
                    onClick = {
                        onTriggerEmergencySosToAdmin()
                        onDismiss()
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SafetyCrimson,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("safety_shield_trigger_sos_button")
                ) {
                    Icon(Icons.Rounded.Warning, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Trigger Emergency SOS to Admin",
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Primary Option B: Share Live Ride via WhatsApp
                Button(
                    onClick = {
                        val shareText = SafetyRadarEngine.buildWhatsAppLiveRideMessage(
                            ride = ride,
                            latitude = latitude,
                            longitude = longitude,
                            isCaptain = isCaptain
                        )
                        SafetyRadarEngine.openWhatsAppLiveRideShare(context, shareText)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WhatsAppGreen,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("safety_shield_share_whatsapp_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Share Live Ride via WhatsApp",
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                HorizontalDivider(color = GlassBorder)

                // Quick emergency phone dialers
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { SafetyRadarEngine.openPhoneDialer(context, "112") },
                        border = BorderStroke(1.2.dp, SafetyCrimson.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SafetyCrimson),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("sos_call_112_button")
                    ) {
                        Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("112", fontWeight = FontWeight.ExtraBold, maxLines = 1)
                    }
                    if (cleanHelpline.isNotBlank()) {
                        OutlinedButton(
                            onClick = { SafetyRadarEngine.openPhoneDialer(context, cleanHelpline) },
                            border = BorderStroke(1.2.dp, SawariAmber),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            modifier = Modifier
                                .weight(1.3f)
                                .height(48.dp)
                                .testTag("sos_call_helpline_button")
                        ) {
                            Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp), tint = SawariAmber)
                            Spacer(Modifier.width(4.dp))
                            Text("Helpline", fontWeight = FontWeight.ExtraBold, maxLines = 1)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel, color = TextSecondary)
            }
        }
    )
}
