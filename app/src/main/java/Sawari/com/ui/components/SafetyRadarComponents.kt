package Sawari.com.ui.components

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
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import Sawari.com.geo.BijnorGeoFence
import Sawari.com.model.SawariRide
import Sawari.com.safety.SafetyRadarEngine
import Sawari.com.ui.i18n.LocalSawariStrings
import Sawari.com.ui.i18n.tr
import Sawari.com.ui.theme.CharcoalSurface
import Sawari.com.ui.theme.GlassBorder
import Sawari.com.ui.theme.SawariAmber
import Sawari.com.ui.theme.TextPrimary
import Sawari.com.ui.theme.TextSecondary

private val SafetyCrimson = Color(0xFFDC2626)
private val WhatsAppGreen = Color(0xFF16A34A)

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
                text = strings.tr("Safety Shield / SOS", "सुरक्षा कवच / SOS"),
                style = MaterialTheme.typography.titleLarge,
                color = SafetyCrimson,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = strings.tr(
                        "Live GPS active near $areaName • Ride ${ride.id.takeLast(8).uppercase()}",
                        "$areaName के पास लाइव GPS सक्रिय • राइड ${ride.id.takeLast(8).uppercase()}"
                    ),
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
                        text = strings.tr("Trigger Emergency SOS to Admin", "एडमिन को आपातकालीन SOS भेजें"),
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
                        text = strings.tr("Share Live Ride via WhatsApp", "WhatsApp पर लाइव राइड शेयर करें"),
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
                            Text(strings.tr("Helpline", "हेल्पलाइन"), fontWeight = FontWeight.ExtraBold, maxLines = 1)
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
