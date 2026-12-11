package Sawari.com.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import Sawari.com.R
import Sawari.com.ui.components.Sawari3DGlassCard
import Sawari.com.ui.i18n.LocalSawariStrings
import Sawari.com.ui.i18n.SawariLanguage
import Sawari.com.ui.i18n.SawariLanguageTogglePill
import Sawari.com.ui.theme.CharcoalSurface
import Sawari.com.ui.theme.GlassBorder
import Sawari.com.ui.theme.LocalSawariPalette
import Sawari.com.ui.theme.OnAmberText
import Sawari.com.ui.theme.SawariAmber
import Sawari.com.ui.theme.SawariAmberBright
import Sawari.com.ui.theme.SawariAmberDark
import Sawari.com.ui.theme.SawariEmerald
import Sawari.com.ui.theme.TextPrimary
import Sawari.com.ui.theme.TextSecondary

@Composable
fun LandingScreen(
    language: SawariLanguage = SawariLanguage.ENGLISH,
    onToggleLanguage: () -> Unit = {},
    onUserSignUp: () -> Unit,
    onUserLogin: () -> Unit,
    onCaptainSignUp: () -> Unit,
    onCaptainLogin: () -> Unit
) {
    val strings = LocalSawariStrings.current
    val palette = LocalSawariPalette.current
    val onEmeraldText = if (palette.isDark) Color(0xFF04101A) else Color.White

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(palette.heroGradientStart, palette.heroGradientMid, palette.heroGradientEnd)
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Top bar: Brand (weighted so it never squeezes buttons) + Language Toggle + Non-Wrapping Admin Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier.size(46.dp),
                        shape = RoundedCornerShape(13.dp),
                        color = Color(0xFFF3F3F3),
                        border = BorderStroke(1.dp, GlassBorder),
                        shadowElevation = 2.dp
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.app_icon_sawari),
                            contentDescription = "Sawari Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Sawari",
                            style = MaterialTheme.typography.headlineSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = strings.appTagline,
                            style = MaterialTheme.typography.labelMedium,
                            color = SawariEmerald,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                SawariLanguageTogglePill(
                    language = language,
                    onToggle = onToggleLanguage,
                    compact = true
                )
            }

            // Hero 3D Card
            val heroShape = RoundedCornerShape(if (palette.hasNeonGlow) 20.dp else 28.dp)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .then(
                        if (palette.hasNeonGlow) {
                            Modifier.shadow(
                                elevation = 16.dp,
                                shape = heroShape,
                                ambientColor = palette.neonGlowColor,
                                spotColor = palette.neonGlowColor
                            )
                        } else Modifier
                    ),
                shape = heroShape,
                color = CharcoalSurface,
                border = if (palette.hasNeonGlow) {
                    BorderStroke(
                        2.dp,
                        Brush.linearGradient(listOf(palette.neonBorderPrimary, palette.neonBorderSecondary))
                    )
                } else {
                    BorderStroke(1.dp, GlassBorder)
                },
                shadowElevation = if (palette.hasNeonGlow) 0.dp else 18.dp
            ) {
                Box {
                    Image(
                        painter = painterResource(id = R.drawable.img_sawari_hero),
                        contentDescription = "Bijnor District Hero Visual",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color(0xCC111827))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(20.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = SawariEmerald.copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocationOn,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = strings.geoFencedBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = strings.instantHyperlocalRides,
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Text(
                text = strings.chooseYourMode,
                style = MaterialTheme.typography.titleMedium,
                color = TextSecondary,
                modifier = Modifier.padding(top = 4.dp)
            )

            // Prominent 3D Card 1: User Sign Up & Login
            Sawari3DGlassCard(
                highlighted = true,
                accentColor = SawariAmber,
                onClick = onUserSignUp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("user_role_button")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    Brush.linearGradient(listOf(SawariAmber, SawariAmber.copy(alpha = 0.8f)))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = strings.passengerUserTitle,
                                tint = OnAmberText,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.passengerUserTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = strings.passengerUserSubtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onUserSignUp,
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("user_signup_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SawariAmber,
                                contentColor = OnAmberText
                            )
                        ) {
                            Text(
                                text = strings.signUp,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Surface(
                            onClick = onUserLogin,
                            shape = RoundedCornerShape(14.dp),
                            color = CharcoalSurface,
                            border = BorderStroke(1.5.dp, SawariAmber),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("user_login_button")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.login,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = SawariAmberBright,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Spacer(Modifier.width(5.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = SawariAmberBright,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Prominent 3D Card 2: Captain Sign Up & Login
            Sawari3DGlassCard(
                highlighted = true,
                accentColor = SawariEmerald,
                onClick = onCaptainSignUp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("captain_role_button")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    Brush.linearGradient(listOf(SawariEmerald, SawariEmerald.copy(alpha = 0.82f)))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DirectionsCar,
                                contentDescription = strings.captainPartnerTitle,
                                tint = onEmeraldText,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.captainPartnerTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = strings.captainPartnerSubtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onCaptainSignUp,
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("captain_signup_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SawariEmerald,
                                contentColor = onEmeraldText
                            )
                        ) {
                            Text(
                                text = strings.signUp,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Surface(
                            onClick = onCaptainLogin,
                            shape = RoundedCornerShape(14.dp),
                            color = CharcoalSurface,
                            border = BorderStroke(1.5.dp, SawariEmerald),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("captain_login_button")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.login,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = SawariEmerald,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Spacer(Modifier.width(5.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = SawariEmerald,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
