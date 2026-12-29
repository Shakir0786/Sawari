package Sawari.com.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import Sawari.com.model.SawariAppTheme
import Sawari.com.ui.i18n.LocalSawariStrings
import Sawari.com.ui.i18n.SawariLanguage
import Sawari.com.ui.theme.CharcoalSurface
import Sawari.com.ui.theme.ElevatedCard
import Sawari.com.ui.theme.GlassBorder
import Sawari.com.ui.theme.OnAmberText
import Sawari.com.ui.theme.SawariAmber
import Sawari.com.ui.theme.SawariAmberBright
import Sawari.com.ui.theme.SawariAmberDark
import Sawari.com.ui.theme.SawariAmberSurface
import Sawari.com.ui.theme.SawariEmerald
import Sawari.com.ui.theme.SawariEmeraldBright
import Sawari.com.ui.theme.SawariEmeraldSurface
import Sawari.com.ui.theme.SawariThemeState
import Sawari.com.ui.theme.SubtleDivider
import Sawari.com.ui.theme.TextMuted
import Sawari.com.ui.theme.TextPrimary
import Sawari.com.ui.theme.TextSecondary
import Sawari.com.ui.theme.paletteFor

/**
 * Per-device App Visual Theme Studio dialog shared by both Passenger and Captain apps.
 * Selections apply strictly to this device (SharedPreferences) and never affect other users.
 * Choosing "Use Admin Default" restores automatic live sync with Admin's global theme.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SawariThemeStudioDialog(
    activeAppTheme: SawariAppTheme,
    adminDefaultTheme: SawariAppTheme,
    localThemeOverride: SawariAppTheme?,
    onSelectLocalTheme: (SawariAppTheme) -> Unit,
    onResetToAdminDefault: () -> Unit,
    onDismiss: () -> Unit
) {
    val isHindi = LocalSawariStrings.current.language == SawariLanguage.HINDI
    val currentPalette = SawariThemeState.currentPalette
    val isFollowingAdminDefault = localThemeOverride == null
    val outerBorderBrush = if (currentPalette.hasNeonGlow) {
        Brush.linearGradient(
            listOf(currentPalette.neonBorderPrimary, currentPalette.neonBorderSecondary)
        )
    } else {
        Brush.linearGradient(listOf(GlassBorder, GlassBorder))
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .widthIn(max = 560.dp)
                .testTag("theme_studio_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = CharcoalSurface,
            border = BorderStroke(
                width = if (currentPalette.hasNeonGlow) 1.5.dp else 1.dp,
                brush = outerBorderBrush
            ),
            shadowElevation = 14.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SawariAmberSurface,
                        border = BorderStroke(1.dp, SawariAmber.copy(alpha = 0.45f)),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = if (isHindi) "थीम स्टूडियो" else "Theme Studio",
                                tint = SawariAmber,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (isHindi) "ऐप थीम स्टूडियो" else "App Visual Theme Studio",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Surface(
                                shape = CircleShape,
                                color = SawariAmberSurface,
                                border = BorderStroke(1.dp, SawariAmber.copy(alpha = 0.55f))
                            ) {
                                Text(
                                    text = activeAppTheme.badgeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = SawariAmberBright,
                                    fontSize = 10.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhoneAndroid,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (isHindi) {
                                    "सिर्फ आपके फोन पर लागू होगा — किसी और पर नहीं"
                                } else {
                                    "Applies only on your phone — never affects others"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 2
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("theme_studio_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = if (isHindi) "बंद करें" else "Close",
                            tint = TextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = SubtleDivider)
                Spacer(modifier = Modifier.height(12.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Admin Default (Auto-Sync) Card
                    val adminThemeName = if (isHindi) {
                        adminDefaultTheme.hindiDisplayName
                    } else {
                        adminDefaultTheme.displayName
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(onClick = onResetToAdminDefault)
                            .testTag("theme_option_admin_default"),
                        shape = RoundedCornerShape(18.dp),
                        color = if (isFollowingAdminDefault) {
                            SawariEmeraldSurface.copy(alpha = 0.72f)
                        } else {
                            ElevatedCard
                        },
                        border = BorderStroke(
                            width = if (isFollowingAdminDefault) 1.5.dp else 1.dp,
                            color = if (isFollowingAdminDefault) SawariEmerald else GlassBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isFollowingAdminDefault) {
                                    SawariEmerald.copy(alpha = 0.18f)
                                } else {
                                    SawariAmberSurface
                                },
                                modifier = Modifier.size(46.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.AdminPanelSettings,
                                        contentDescription = null,
                                        tint = if (isFollowingAdminDefault) SawariEmerald else SawariAmberDark,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isHindi) "एडमिन डिफ़ॉल्ट थीम (ऑटो)" else "Admin Default Theme (Auto)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = TextPrimary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (isHindi) {
                                        "एडमिन लाइव थीम: $adminThemeName"
                                    } else {
                                        "Follows Admin's live theme: $adminThemeName"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isFollowingAdminDefault) SawariEmeraldBright else TextSecondary
                                )
                            }

                            if (isFollowingAdminDefault) {
                                Surface(
                                    shape = CircleShape,
                                    color = SawariEmerald,
                                    modifier = Modifier.heightIn(min = 34.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = Color(0xFF042214),
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = if (isHindi) "चालू" else "LIVE",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFF042214)
                                        )
                                    }
                                }
                            } else {
                                OutlinedButton(
                                    onClick = onResetToAdminDefault,
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, SawariAmber),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("theme_reset_default_button")
                                ) {
                                    Text(
                                        text = if (isHindi) "डिफ़ॉल्ट" else "Reset",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = SawariAmberBright
                                    )
                                }
                            }
                        }
                    }

                    // 5 Visual Themes Section
                    Text(
                        text = if (isHindi) {
                            "अपनी पसंद की थीम चुनें (सिर्फ इस फोन के लिए)"
                        } else {
                            "Choose Your Personal Theme (This Device Only)"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextMuted,
                        modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                    )

                    SawariAppTheme.entries.forEach { theme ->
                        val isPersonalSelected = localThemeOverride == theme
                        val isLiveViaAdmin = isFollowingAdminDefault && adminDefaultTheme == theme
                        val isHighlighted = isPersonalSelected || isLiveViaAdmin
                        val previewPalette = paletteFor(theme)

                        ThemeStudioOptionCard(
                            theme = theme,
                            isHindi = isHindi,
                            isPersonalSelected = isPersonalSelected,
                            isLiveViaAdmin = isLiveViaAdmin,
                            isAdminCurrentTheme = adminDefaultTheme == theme,
                            isHighlighted = isHighlighted,
                            previewPalette = previewPalette,
                            onApply = { onSelectLocalTheme(theme) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("theme_studio_done_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SawariAmber,
                        contentColor = OnAmberText
                    )
                ) {
                    Text(
                        text = if (isHindi) "ठीक है (Done)" else "Done",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThemeStudioOptionCard(
    theme: SawariAppTheme,
    isHindi: Boolean,
    isPersonalSelected: Boolean,
    isLiveViaAdmin: Boolean,
    isAdminCurrentTheme: Boolean,
    isHighlighted: Boolean,
    previewPalette: Sawari.com.ui.theme.SawariThemePalette,
    onApply: () -> Unit
) {
    val cardBorderBrush = when {
        isPersonalSelected -> Brush.linearGradient(
            listOf(SawariAmber, previewPalette.neonBorderSecondary)
        )
        isLiveViaAdmin -> Brush.linearGradient(
            listOf(SawariEmerald, SawariEmerald)
        )
        else -> Brush.linearGradient(listOf(GlassBorder, GlassBorder))
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onApply)
            .testTag("theme_option_${theme.wireValue}"),
        shape = RoundedCornerShape(18.dp),
        color = when {
            isPersonalSelected -> SawariAmberSurface.copy(alpha = 0.42f)
            isLiveViaAdmin -> SawariEmeraldSurface.copy(alpha = 0.32f)
            else -> ElevatedCard
        },
        border = BorderStroke(
            width = if (isHighlighted) 1.6.dp else 1.dp,
            brush = cardBorderBrush
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Mini Visual Theme Preview Emblem (matches Admin Visual Theme Studio)
            ThemePreviewEmblem(previewPalette = previewPalette)

            // Theme Details
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isHindi) theme.hindiDisplayName else theme.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = previewPalette.sawariAmberSurface,
                        border = BorderStroke(0.8.dp, previewPalette.sawariAmber.copy(alpha = 0.65f))
                    ) {
                        Text(
                            text = theme.badgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = previewPalette.sawariAmberBright,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }

                    if (isAdminCurrentTheme) {
                        Surface(
                            shape = CircleShape,
                            color = SawariEmeraldSurface,
                            border = BorderStroke(0.8.dp, SawariEmerald.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = if (isHindi) "एडमिन डिफ़ॉल्ट" else "ADMIN LIVE",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = SawariEmeraldBright,
                                fontSize = 9.sp,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(5.dp))

                Text(
                    text = theme.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    lineHeight = 16.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Action / Live Status Pill
            if (isPersonalSelected) {
                Surface(
                    shape = CircleShape,
                    color = SawariEmerald,
                    modifier = Modifier.heightIn(min = 36.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF042214),
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (isHindi) "चालू" else "LIVE",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF042214)
                        )
                    }
                }
            } else {
                OutlinedButton(
                    onClick = onApply,
                    shape = CircleShape,
                    border = BorderStroke(
                        1.dp,
                        if (isLiveViaAdmin) SawariEmerald else GlassBorder
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("theme_apply_${theme.wireValue}")
                ) {
                    Text(
                        text = if (isHindi) "लगाएं" else "Apply",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isLiveViaAdmin) SawariEmeraldBright else TextPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemePreviewEmblem(
    previewPalette: Sawari.com.ui.theme.SawariThemePalette
) {
    val emblemBorderBrush = if (previewPalette.hasNeonGlow) {
        Brush.linearGradient(
            listOf(previewPalette.neonBorderPrimary, previewPalette.neonBorderSecondary)
        )
    } else {
        Brush.linearGradient(
            listOf(previewPalette.sawariAmber.copy(alpha = 0.65f), previewPalette.sawariEmerald.copy(alpha = 0.65f))
        )
    }

    Box(
        modifier = Modifier
            .size(54.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(previewPalette.obsidianBg)
            .border(
                width = if (previewPalette.hasNeonGlow) 2.dp else 1.4.dp,
                brush = emblemBorderBrush,
                shape = RoundedCornerShape(15.dp)
            )
            .padding(7.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(previewPalette.charcoalSurface)
                .padding(horizontal = 6.dp, vertical = 6.dp)
        ) {
            // Top two color dots
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(previewPalette.sawariAmber)
                )
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(previewPalette.sawariEmerald)
                )
            }

            // Bottom accent gradient bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .align(Alignment.BottomCenter)
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                previewPalette.sawariAmber,
                                previewPalette.neonBorderSecondary
                            )
                        )
                    )
            )
        }
    }
}
