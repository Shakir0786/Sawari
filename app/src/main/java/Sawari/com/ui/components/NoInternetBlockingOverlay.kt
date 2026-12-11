package Sawari.com.ui.components

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import Sawari.com.ui.i18n.SawariLanguage
import Sawari.com.ui.theme.LocalSawariPalette
import Sawari.com.ui.theme.OnAmberText
import Sawari.com.ui.theme.SawariAmber
import Sawari.com.ui.theme.SawariCoral
import Sawari.com.ui.theme.SawariCoralSurface
import Sawari.com.ui.theme.TextMuted
import Sawari.com.ui.theme.TextPrimary
import Sawari.com.ui.theme.TextSecondary
import Sawari.com.util.InternetConnectionStatus
import Sawari.com.util.SawariNetworkMonitor

/**
 * Unbypassable full-screen mandatory internet gate rendered above every Sawari screen
 * whenever live validated internet is unavailable.
 *
 * Anti-fraud guarantees:
 * - Intercepts all touch/pointer input so no buttons underneath can be tapped offline.
 * - Intercepts hardware/gesture Back presses via [BackHandler] so it cannot be dismissed.
 * - Automatically unlocks the instant validated internet is restored.
 * - Keeps an Emergency 112 dialer link accessible since voice calls work without mobile data.
 */
@Composable
fun NoInternetBlockingOverlay(
    status: InternetConnectionStatus,
    language: SawariLanguage = SawariLanguage.ENGLISH,
    onRetryCheck: () -> Unit
) {
    // Strictly block Back navigation while offline so no screen can be accessed without internet
    BackHandler(enabled = true) { /* Intentionally blocked until live internet is restored */ }

    val context = LocalContext.current
    val palette = LocalSawariPalette.current
    val isHindi = language == SawariLanguage.HINDI

    val pulseTransition = rememberInfiniteTransition(label = "offline_pulse")
    val iconScale by pulseTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "offline_icon_scale"
    )

    val statusPillText = when (status) {
        InternetConnectionStatus.NO_INTERNET_ACCESS -> if (isHindi) {
            "वाई-फ़ाई / नेटवर्क जुड़ा है, पर इंटरनेट नहीं चल रहा"
        } else {
            "Connected without live internet"
        }
        else -> if (isHindi) {
            "ऑफ़लाइन • मोबाइल डेटा या वाई-फ़ाई बंद है"
        } else {
            "Offline • Mobile Data or Wi-Fi is off"
        }
    }

    val titleText = if (isHindi) {
        "इंटरनेट कनेक्शन ज़रूरी है"
    } else {
        "Internet Connection Required"
    }

    val descriptionText = if (isHindi) {
        "सवारी ऐप बिना लाइव इंटरनेट के किसी भी स्क्रीन पर नहीं चलेगी। सुरक्षित राइड ट्रैकिंग, OTP और पेमेंट वेरिफिकेशन के लिए कृपया मोबाइल डेटा या वाई-फ़ाई चालू करें।"
    } else {
        "Sawari cannot be used offline on any screen. Live internet is strictly required for GPS safety tracking, OTP verification, and tamper-proof payments. Turn on Mobile Data or Wi-Fi to continue."
    }

    val openSettingsLabel = if (isHindi) "इंटरनेट सेटिंग्स खोलें" else "Turn On Internet"
    val retryLabel = if (isHindi) "दोबारा चेक करें" else "Check Again"
    val autoUnlockHint = if (isHindi) {
        "इंटरनेट चालू होते ही ऐप अपने आप खुल जाएगी"
    } else {
        "App unlocks automatically the instant internet returns"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        palette.heroGradientStart,
                        palette.heroGradientMid,
                        palette.heroGradientEnd
                    )
                )
            )
            // Consume every touch event so nothing beneath this lock screen is clickable
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 24.dp)
            .testTag("no_internet_blocking_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Sawari3DGlassCard(
            highlighted = true,
            accentColor = SawariCoral,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = SawariCoralSurface,
                    border = BorderStroke(1.5.dp, SawariCoral.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .size(82.dp)
                        .scale(iconScale)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.WifiOff,
                            contentDescription = "No Internet Connection",
                            tint = SawariCoral,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = SawariCoralSurface,
                    border = BorderStroke(1.dp, SawariCoral.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            tint = SawariCoral,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = statusPillText,
                            style = MaterialTheme.typography.labelSmall,
                            color = SawariCoral,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Text(
                    text = titleText,
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = descriptionText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(4.dp))

                Button(
                    onClick = { SawariNetworkMonitor.openInternetSettings(context) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("offline_open_settings_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SawariAmber,
                        contentColor = OnAmberText
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = openSettingsLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                OutlinedButton(
                    onClick = onRetryCheck,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("offline_retry_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, SawariCoral.copy(alpha = 0.6f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = retryLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = autoUnlockHint,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextMuted,
                    textAlign = TextAlign.Center
                )

                // Voice emergency dialer stays reachable even without mobile data for rider/captain safety
                TextButton(
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_DIAL, Uri.parse("tel:112")).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                            )
                        }
                    },
                    modifier = Modifier.testTag("offline_emergency_112_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Call,
                        contentDescription = "Emergency 112",
                        tint = SawariCoral,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isHindi) "आपातकाल? 112 पर कॉल करें" else "Emergency? Call 112",
                        style = MaterialTheme.typography.labelMedium,
                        color = SawariCoral,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
