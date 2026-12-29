package Sawari.com.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ElectricRickshaw
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import Sawari.com.R
import Sawari.com.model.BookingCategory
import Sawari.com.model.VehicleType
import Sawari.com.ui.i18n.LocalSawariStrings
import Sawari.com.ui.i18n.SawariLanguage
import Sawari.com.ui.i18n.localizedName
import Sawari.com.ui.i18n.localizedTagline
import Sawari.com.ui.i18n.tr
import Sawari.com.ui.theme.CharcoalSurface
import Sawari.com.ui.theme.ElevatedCard
import Sawari.com.ui.theme.GlassBorder
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import Sawari.com.ui.theme.LocalSawariPalette
import Sawari.com.ui.theme.ObsidianBg
import Sawari.com.ui.theme.OnAmberText
import Sawari.com.ui.theme.SawariAmber
import Sawari.com.ui.theme.SawariAmberBright
import Sawari.com.ui.theme.SawariCoral
import Sawari.com.ui.theme.SawariEmerald
import Sawari.com.ui.theme.SawariEmeraldBright
import Sawari.com.ui.theme.TextPrimary
import Sawari.com.ui.theme.TextSecondary
import Sawari.com.ui.theme.sawariTextFieldColors
import Sawari.com.util.ImageCompressor

@Composable
fun Sawari3DGlassCard(
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    accentColor: Color = SawariAmber,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val palette = LocalSawariPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 0.98f else 1f,
        animationSpec = spring(),
        label = "card_scale"
    )

    val cornerDp = palette.cardCornerRadiusDp.dp
    val cardShape = RoundedCornerShape(cornerDp)
    val isNeon = palette.hasNeonGlow
    val glowAccent = if (highlighted) accentColor else palette.neonBorderPrimary

    val borderBrush = when {
        isNeon && highlighted -> Brush.linearGradient(
            listOf(accentColor, palette.neonBorderSecondary.copy(alpha = 0.85f), accentColor)
        )
        isNeon -> Brush.linearGradient(
            listOf(
                palette.glassBorder,
                palette.neonBorderPrimary.copy(alpha = 0.28f),
                palette.glassBorder
            )
        )
        highlighted -> Brush.linearGradient(listOf(accentColor, accentColor.copy(alpha = 0.65f)))
        else -> Brush.linearGradient(listOf(GlassBorder, GlassBorder.copy(alpha = 0.85f)))
    }

    val borderWidth = when {
        isNeon && highlighted -> 1.75.dp
        isNeon -> 1.1.dp
        highlighted -> 1.75.dp
        else -> palette.cardBorderWidthDp.dp
    }

    val neonGlowModifier = if (isNeon && highlighted) {
        Modifier.drawBehind {
            val radiusPx = cornerDp.toPx()
            drawRoundRect(
                color = glowAccent.copy(alpha = 0.16f),
                topLeft = Offset(-2.5.dp.toPx(), -2.5.dp.toPx()),
                size = Size(size.width + 5.dp.toPx(), size.height + 5.dp.toPx()),
                cornerRadius = CornerRadius(radiusPx + 2.5.dp.toPx(), radiusPx + 2.5.dp.toPx()),
                style = Stroke(width = 3.5.dp.toPx())
            )
        }
    } else {
        Modifier
    }

    val cardElevation = when {
        isNeon && highlighted -> 10.dp
        isNeon -> 3.dp
        highlighted -> 6.dp
        else -> 2.dp
    }

    Surface(
        modifier = modifier
            .scale(scale)
            .then(neonGlowModifier)
            .then(
                if (isNeon && highlighted) {
                    Modifier.shadow(
                        elevation = cardElevation,
                        shape = cardShape,
                        ambientColor = glowAccent.copy(alpha = 0.55f),
                        spotColor = glowAccent.copy(alpha = 0.55f)
                    )
                } else Modifier
            )
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
                } else Modifier
            ),
        shape = cardShape,
        color = CharcoalSurface,
        shadowElevation = if (isNeon) 0.dp else cardElevation,
        border = BorderStroke(borderWidth, borderBrush)
    ) {
        Box(
            modifier = Modifier.background(
                Brush.verticalGradient(
                    colors = listOf(
                        when {
                            isNeon && highlighted -> accentColor.copy(alpha = 0.12f)
                            isNeon -> Color.White.copy(alpha = 0.025f)
                            highlighted -> accentColor.copy(alpha = 0.06f)
                            else -> Color.Transparent
                        },
                        Color.Transparent
                    )
                )
            )
        ) {
            content()
        }
    }
}

@Composable
fun Vehicle3DAvatar(
    vehicleType: VehicleType,
    modifier: Modifier = Modifier
) {
    val palette = LocalSawariPalette.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.linearGradient(
                    if (palette.isDark) {
                        listOf(ElevatedCard, CharcoalSurface)
                    } else {
                        listOf(ElevatedCard, GlassBorder.copy(alpha = 0.45f))
                    }
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        when (vehicleType) {
            VehicleType.BIKE -> Image(
                painter = painterResource(id = R.drawable.img_vehicle_bike),
                contentDescription = "3D Bike",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            VehicleType.AUTO -> Image(
                painter = painterResource(id = R.drawable.img_vehicle_auto),
                contentDescription = "3D Auto",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            VehicleType.MINI_CAB -> Image(
                painter = painterResource(id = R.drawable.img_vehicle_cab),
                contentDescription = "3D Mini Cab",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            VehicleType.E_RICKSHAW -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                listOf(SawariEmerald.copy(alpha = 0.22f), ElevatedCard)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ElectricRickshaw,
                        contentDescription = "3D E-Rickshaw",
                        tint = SawariEmerald,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
            VehicleType.MINI_TRUCK -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                listOf(SawariAmber.copy(alpha = 0.25f), ElevatedCard)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalShipping,
                        contentDescription = "3D Mini-Truck",
                        tint = SawariAmber,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun BookingCategoryFareCard(
    category: BookingCategory,
    fareInr: Long?,
    etaMinutes: Long?,
    selected: Boolean,
    seatsCount: Int = 1,
    originalFareInr: Long? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalSawariStrings.current
    val isHi = strings.language == SawariLanguage.HINDI
    val seatCountDisplay = if (category.isSharing) {
        if (selected && seatsCount > 1) "$seatsCount" else "1-${category.maxSeats}"
    } else {
        "${category.maxSeats}"
    }
    val arrivalTimeText = remember(etaMinutes) {
        etaMinutes?.let { mins ->
            val arrivalMillis = System.currentTimeMillis() + (mins.coerceAtLeast(1L) * 60_000L)
            SimpleDateFormat("h:mm a", Locale.ENGLISH).format(Date(arrivalMillis)).lowercase(Locale.ENGLISH)
        }
    }
    val pickupWaitMins = remember(category) {
        when (category) {
            BookingCategory.BIKE_TAXI -> 2
            BookingCategory.AUTO_SHARING, BookingCategory.AUTO_FULL -> 3
            BookingCategory.E_RICKSHAW_SHARING, BookingCategory.E_RICKSHAW_FULL -> 3
            BookingCategory.CAR_TAXI -> 4
        }
    }
    Sawari3DGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("booking_category_card_${category.name.lowercase()}"),
        highlighted = selected,
        accentColor = SawariAmber,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Vehicle3DAvatar(
                vehicleType = category.captainVehicleType,
                modifier = Modifier.size(58.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = category.localizedName(strings.language),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = seatCountDisplay,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (category == BookingCategory.BIKE_TAXI) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = SawariEmerald.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = strings.tr("FASTEST", "सबसे तेज़"),
                                style = MaterialTheme.typography.labelSmall,
                                color = SawariEmeraldBright,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                maxLines = 1
                            )
                        }
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = category.localizedTagline(strings.language),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (etaMinutes != null && arrivalTimeText != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (isHi) {
                            "$pickupWaitMins मि. दूर • ड्रॉप $arrivalTimeText"
                        } else {
                            "$pickupWaitMins mins away • Drop $arrivalTimeText"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (fareInr != null) "₹$fareInr" else "—",
                    style = MaterialTheme.typography.titleLarge,
                    color = if (selected) SawariAmberBright else TextPrimary,
                    fontWeight = FontWeight.ExtraBold
                )
                if (fareInr != null && originalFareInr != null && originalFareInr > fareInr) {
                    Text(
                        text = "₹$originalFareInr",
                        style = MaterialTheme.typography.labelSmall.copy(
                            textDecoration = TextDecoration.LineThrough
                        ),
                        color = TextSecondary
                    )
                }
                if (fareInr != null && category.isSharing && selected) {
                    Text(
                        text = if (isHi) {
                            "$seatsCount ${if (seatsCount == 1) strings.seatLabel else strings.seatsLabel} कुल"
                        } else {
                            if (seatsCount == 1) "1 seat total" else "$seatsCount seats total"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = SawariAmberBright
                    )
                }
            }
        }
    }
}

@Composable
fun VehicleFareCard(
    vehicleType: VehicleType,
    fareInr: Long?,
    etaMinutes: Long?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Sawari3DGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("vehicle_card_${vehicleType.name.lowercase()}"),
        highlighted = selected,
        accentColor = SawariAmber,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Vehicle3DAvatar(
                vehicleType = vehicleType,
                modifier = Modifier.size(58.dp)
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = vehicleType.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = CircleShape,
                        color = SawariEmerald.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = vehicleType.seats,
                            style = MaterialTheme.typography.labelSmall,
                            color = SawariEmerald,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (etaMinutes != null) "$etaMinutes min • ${vehicleType.tagline}" else vehicleType.tagline,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (fareInr != null) "₹$fareInr" else "—",
                    style = MaterialTheme.typography.titleLarge,
                    color = if (selected) SawariAmberBright else TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun OtpInputField(
    otpValue: String,
    onOtpChange: (String) -> Unit,
    expectedLength: Int = 6,
    label: String = LocalSawariStrings.current.enter6DigitOtp,
    testTag: String = "otp_input"
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = otpValue,
            onValueChange = { raw ->
                val digits = raw.filter { it.isDigit() }.take(expectedLength)
                onOtpChange(digits)
            },
            label = { Text(label) },
            placeholder = { Text("0".repeat(expectedLength)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            colors = sawariTextFieldColors(focusedBorderColor = SawariAmber),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        )
    }
}

@Composable
fun Base64ImageThumbnail(
    base64: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val bitmap = remember(base64) { ImageCompressor.decodeBase64ToBitmap(base64) }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(ElevatedCard)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val strings = Sawari.com.ui.i18n.LocalSawariStrings.current
            Text(
                text = if (strings.language == Sawari.com.ui.i18n.SawariLanguage.HINDI) "फ़ोटो नहीं" else "No Photo",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }
    }
}

@Composable
fun FullScreenBase64ViewerDialog(
    title: String,
    base64: String,
    onDismiss: () -> Unit
) {
    val bitmap = remember(base64) { ImageCompressor.decodeBase64ToBitmap(base64) }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = CharcoalSurface,
            border = BorderStroke(1.dp, GlassBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    val strings = Sawari.com.ui.i18n.LocalSawariStrings.current
                    IconButton(onClick = onDismiss) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = if (strings.language == Sawari.com.ui.i18n.SawariLanguage.HINDI) "प्रीव्यू बंद करें" else "Close Preview",
                            tint = TextPrimary
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(ObsidianBg),
                    contentAlignment = Alignment.Center
                ) {
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = title,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        val strings = Sawari.com.ui.i18n.LocalSawariStrings.current
                        Text(
                            if (strings.language == Sawari.com.ui.i18n.SawariLanguage.HINDI) "इमेज उपलब्ध नहीं है" else "Image unavailable",
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun UpiQrMatrixGraphic(
    seedText: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.size(168.dp),
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        shadowElevation = 6.dp
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp)
        ) {
            val grid = 15
            val cell = size.width / grid
            val hash = seedText.hashCode()
            for (r in 0 until grid) {
                for (c in 0 until grid) {
                    val isFinder = (r < 4 && c < 4) || (r < 4 && c >= grid - 4) || (r >= grid - 4 && c < 4)
                    val isDot = isFinder || (((r * 31 + c * 17 + hash) and 3) == 0)
                    if (isDot) {
                        drawRect(
                            color = Color(0xFF0A0D14),
                            topLeft = Offset(c * cell, r * cell),
                            size = Size(cell * 0.88f, cell * 0.88f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SosEmergencyDialog(
    lat: Double,
    lng: Double,
    adminHelplinePhone: String = "",
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalSawariStrings.current
    val cleanHelpline = adminHelplinePhone.trim().takeIf { it.isNotBlank() && it != "+919999999999" }.orEmpty()
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CharcoalSurface,
        titleContentColor = SawariCoral,
        textContentColor = TextPrimary,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Warning,
                contentDescription = "SOS Emergency",
                tint = SawariCoral,
                modifier = Modifier.size(36.dp)
            )
        },
        title = {
            Text(
                text = strings.sosTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (strings.language == SawariLanguage.HINDI) {
                        "नीचे आपातकालीन सहायता चुनें। लाइव लोकेशन सक्रिय है: ${Sawari.com.geo.BijnorGeoFence.resolveNearestAreaName(lat, lng)}।"
                    } else {
                        "Confirm emergency assistance below. Live location sharing is active in ${Sawari.com.geo.BijnorGeoFence.resolveNearestAreaName(lat, lng)}."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )

                Button(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:112")))
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SawariCoral, contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("sos_call_112_button")
                ) {
                    Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.callPolice112, fontWeight = FontWeight.Bold)
                }

                if (cleanHelpline.isNotBlank()) {
                    Button(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleanHelpline")))
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SawariAmber, contentColor = OnAmberText),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("sos_call_helpline_button")
                    ) {
                        Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.callSawariHelpline, fontWeight = FontWeight.Bold)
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
