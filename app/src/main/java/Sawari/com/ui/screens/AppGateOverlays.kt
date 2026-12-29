package Sawari.com.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import Sawari.com.BuildConfig
import Sawari.com.model.AppSettings
import Sawari.com.ui.components.Sawari3DGlassCard
import Sawari.com.ui.theme.ObsidianBg
import Sawari.com.ui.theme.SawariAmber
import Sawari.com.ui.theme.SawariCoral
import Sawari.com.ui.theme.SawariEmerald
import Sawari.com.ui.theme.TextPrimary
import Sawari.com.ui.theme.TextSecondary

@Composable
fun MaintenanceModeBlockingScreen(
    message: String
) {
    BackHandler(enabled = true) { /* Blocked while maintenance mode is enabled */ }
    val isHindi = Sawari.com.ui.i18n.LocalSawariStrings.current.language == Sawari.com.ui.i18n.SawariLanguage.HINDI

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Sawari3DGlassCard(highlighted = true, accentColor = SawariAmber) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Build,
                    contentDescription = if (isHindi) "मेंटेनेंस" else "Maintenance",
                    tint = SawariAmber,
                    modifier = Modifier.size(56.dp)
                )
                Text(
                    text = if (isHindi) "ऐप मेंटेनेंस में है" else "Under Maintenance",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = message.ifBlank {
                        if (isHindi) {
                            "सवारी ऐप में अभी सुधार कार्य चल रहा है। कृपया कुछ देर बाद फिर प्रयास करें।"
                        } else {
                            "Sawari is currently undergoing scheduled maintenance. Please check back shortly."
                        }
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun ForceUpdateBlockingScreen(
    settings: AppSettings,
    onShowMessage: (String) -> Unit
) {
    BackHandler(enabled = true) { /* Mandatory update cannot be bypassed */ }
    val context = LocalContext.current
    val isHindi = Sawari.com.ui.i18n.LocalSawariStrings.current.language == Sawari.com.ui.i18n.SawariLanguage.HINDI

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Sawari3DGlassCard(highlighted = true, accentColor = SawariCoral) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.SystemUpdate,
                    contentDescription = if (isHindi) "अपडेट आवश्यक" else "Update Required",
                    tint = SawariCoral,
                    modifier = Modifier.size(56.dp)
                )
                Text(
                    text = if (isHindi) "ऐप अपडेट आवश्यक है" else "Update Required",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (isHindi) {
                        "आगे बढ़ने के लिए सवारी का नया वर्ज़न (v${settings.requiredVersionName}) जरूरी है। आपका वर्तमान वर्ज़न v${BuildConfig.VERSION_NAME} है।"
                    } else {
                        "A newer version of Sawari (v${settings.requiredVersionName}) is required to continue. You are currently on v${BuildConfig.VERSION_NAME}."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = {
                        val url = settings.updateUrl.trim()
                        if (url.isBlank()) {
                            onShowMessage(
                                if (isHindi) "अपडेट लिंक अभी सेट नहीं है। कृपया सवारी सपोर्ट से संपर्क करें।"
                                else "Update link not configured yet. Please contact Sawari support."
                            )
                        } else {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            }.onFailure {
                                onShowMessage("Could not open update link. Please visit: $url")
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SawariEmerald,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("force_update_button")
                ) {
                    Text(if (isHindi) "अभी अपडेट करें" else "Update Now", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun AppVersionAndUpdateDialog(
    settings: AppSettings,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isHindi = Sawari.com.ui.i18n.LocalSawariStrings.current.language == Sawari.com.ui.i18n.SawariLanguage.HINDI
    val currentName = BuildConfig.VERSION_NAME
    val currentCode = BuildConfig.VERSION_CODE
    val latestName = settings.effectiveLatestVersionName()
    val latestCode = settings.effectiveLatestVersionCode()
    val updateAvailable = settings.hasUpdateAvailable(currentCode, currentName)

    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Sawari.com.ui.theme.CharcoalSurface,
        icon = {
            Icon(
                imageVector = if (updateAvailable) Icons.Rounded.SystemUpdate else androidx.compose.material.icons.Icons.Rounded.Build,
                contentDescription = if (isHindi) "ऐप वर्ज़न" else "App Version",
                tint = if (updateAvailable) SawariAmber else SawariEmerald,
                modifier = Modifier.size(34.dp)
            )
        },
        title = {
            Text(
                text = if (isHindi) "ऐप वर्ज़न और अपडेट" else "App Version & Update",
                color = TextPrimary,
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = (if (isHindi) "इंस्टॉल वर्ज़न: " else "Installed Version: ") + "v$currentName (Build $currentCode)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = (if (isHindi) "लेटेस्ट वर्ज़न: " else "Latest Version: ") + "v$latestName (Build $latestCode)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                androidx.compose.material3.Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (updateAvailable) Sawari.com.ui.theme.SawariAmberSurface else Sawari.com.ui.theme.SawariEmeraldSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (updateAvailable) {
                            if (isHindi) "नया अपडेट उपलब्ध है! बेहतर अनुभव के लिए अभी अपडेट करें।"
                            else "A new update is available! Update now for the latest features and fixes."
                        } else {
                            if (isHindi) "आप सवारी का लेटेस्ट वर्ज़न इस्तेमाल कर रहे हैं।"
                            else "You are using the latest version of Sawari."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (updateAvailable) Sawari.com.ui.theme.SawariAmberDark else SawariEmerald,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        },
        confirmButton = {
            if (updateAvailable) {
                Button(
                    onClick = {
                        val url = settings.updateUrl.trim()
                        if (url.isBlank()) {
                            onShowMessage(
                                if (isHindi) "अपडेट लिंक अभी सेट नहीं है। कृपया एडमिन सपोर्ट से संपर्क करें।"
                                else "Update link not configured yet. Please contact Sawari support."
                            )
                        } else {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            }.onFailure {
                                onShowMessage("Could not open update link. Please visit: $url")
                            }
                        }
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SawariEmerald,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("app_update_now_button")
                ) {
                    Text(if (isHindi) "अभी अपडेट करें" else "Update Now", fontWeight = FontWeight.Bold)
                }
            } else {
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SawariEmerald,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("app_version_ok_button")
                ) {
                    Text(if (isHindi) "ठीक है" else "OK", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            if (updateAvailable) {
                androidx.compose.material3.TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(if (isHindi) "बाद में" else "Later", color = TextSecondary)
                }
            }
        }
    )
}
