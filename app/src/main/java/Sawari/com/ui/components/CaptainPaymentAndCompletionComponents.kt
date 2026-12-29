package Sawari.com.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import Sawari.com.geo.BijnorGeoFence
import Sawari.com.model.OperationsSettings
import Sawari.com.model.RideCompletionOutcome
import Sawari.com.model.SawariRide
import Sawari.com.model.calculateRideSettlement
import Sawari.com.model.formatSignedInr
import Sawari.com.ui.i18n.LocalSawariStrings
import Sawari.com.ui.i18n.tr
import Sawari.com.ui.theme.CharcoalSurface
import Sawari.com.ui.theme.ElevatedCard
import Sawari.com.ui.theme.GlassBorder
import Sawari.com.ui.theme.ObsidianBg
import Sawari.com.ui.theme.SawariAmber
import Sawari.com.ui.theme.SawariAmberBright
import Sawari.com.ui.theme.SawariBlue
import Sawari.com.ui.theme.SawariCoral
import Sawari.com.ui.theme.SawariCoralSurface
import Sawari.com.ui.theme.SawariEmerald
import Sawari.com.ui.theme.TextPrimary
import Sawari.com.ui.theme.TextSecondary
import Sawari.com.util.SawariPaymentQrGenerator

private val PayActionYellow = Color(0xFFFACC15)
private val PayActionYellowInk = Color(0xFF0F172A)
private val PayFareEmerald = Color(0xFF009E60)
private val PayDarkButton = Color(0xFF111827)
private val PayStampBlue = Color(0xFF1D6CE0)
private val UnselectedStarGray = Color(0xFFD1D5DB)

@Composable
fun CaptainRidePaymentCollectionScreen(
    ride: SawariRide,
    operationsSettings: OperationsSettings,
    isBusy: Boolean,
    onCollectCash: () -> Unit,
    onRequestRazorpayPayment: (Long, (String?) -> Unit) -> Unit = { _, cb -> cb(null) },
    onOpenSupport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalSawariStrings.current
    val cashDue = ride.effectiveCashToPayInr
    var showOkayGotItCoachmark by rememberSaveable(ride.id) { mutableStateOf(true) }
    var isQrGenerated by rememberSaveable(ride.id) { mutableStateOf(false) }
    var gatewayQrPayload by rememberSaveable(ride.id) { mutableStateOf<String?>(null) }

    val qrBitmap = remember(ride.id, cashDue, gatewayQrPayload) {
        if (cashDue > 0L) {
            val payload = SawariPaymentQrGenerator.buildRazorpayGatewayQrPayload(
                referenceId = ride.id,
                amountInr = cashDue,
                gatewayQrPayload = gatewayQrPayload
            )
            SawariPaymentQrGenerator.generateQrBitmap(payload, sizePx = 540)
        } else {
            null
        }
    }

    if (isQrGenerated) {
        BackHandler {
            isQrGenerated = false
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CharcoalSurface)
            .testTag("captain_payments_screen")
    ) {
        AnimatedContent(
            targetState = isQrGenerated && cashDue > 0L,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "captain_payment_qr_switch"
        ) { showingQr ->
            if (!showingQr) {
                // Screenshot 3: Payments Overview ("Generate QR Code" vs "Collect Cash")
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    // Header: Payments | Help
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.tr("Payments", "भुगतान"),
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        SawariHelpPillButton(
                            onClick = onOpenSupport,
                            testTag = "payments_help_button"
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = if (cashDue > 0L) {
                                strings.tr("Estimated Order Fare", "अनुमानित ऑर्डर किराया")
                            } else {
                                strings.tr("Ride Already Paid Online", "राइड का ऑनलाइन भुगतान हो चुका है")
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )

                        Spacer(Modifier.height(6.dp))

                        Text(
                            text = if (cashDue > 0L) "₹$cashDue.0" else "₹${ride.totalRideFareInr}.0",
                            style = MaterialTheme.typography.displaySmall,
                            color = PayFareEmerald,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("payments_estimated_fare_text")
                        )

                        if (ride.discountInr > 0L || ride.walletPaidAmount > 0L || ride.extraTipInr > 0L) {
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                shape = CircleShape,
                                color = ElevatedCard,
                                border = BorderStroke(1.dp, GlassBorder)
                            ) {
                                val metaParts = buildList {
                                    if (ride.extraTipInr > 0L) add(strings.tr("Includes +₹${ride.extraTipInr} Tip", "+₹${ride.extraTipInr} टिप शामिल"))
                                    if (ride.walletPaidAmount > 0L) add(strings.tr("Wallet -₹${ride.walletPaidAmount}", "वॉलेट -₹${ride.walletPaidAmount}"))
                                    if (ride.discountInr > 0L) add(strings.tr("Promo -₹${ride.discountInr}", "प्रोमो -₹${ride.discountInr}"))
                                }.joinToString(" • ")
                                Text(
                                    text = metaParts,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                        }

                        if (cashDue > 0L) {
                            Spacer(Modifier.height(34.dp))

                            Text(
                                text = strings.tr("QR Code", "क्यूआर कोड"),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = strings.tr("Generate your QR code below", "नीचे अपना क्यूआर कोड बनाएं"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )

                            Spacer(Modifier.height(16.dp))

                            // Frosted/blurred QR preview card with centered dark "Generate QR Code" pill
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, GlassBorder),
                                shadowElevation = 4.dp,
                                modifier = Modifier.size(210.dp)
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (qrBitmap != null) {
                                        Image(
                                            bitmap = qrBitmap.asImageBitmap(),
                                            contentDescription = null,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(14.dp)
                                                .blur(8.dp)
                                                .alpha(0.32f)
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color.White.copy(alpha = 0.45f))
                                    )
                                    Surface(
                                        onClick = {
                                            isQrGenerated = true
                                            onRequestRazorpayPayment(cashDue) { dynamicPayload ->
                                                if (!dynamicPayload.isNullOrBlank()) {
                                                    gatewayQrPayload = dynamicPayload
                                                }
                                            }
                                        },
                                        enabled = !isBusy,
                                        shape = CircleShape,
                                        color = PayDarkButton,
                                        shadowElevation = 6.dp,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("captain_generate_qr_button")
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                                        ) {
                                            Text(
                                                text = strings.tr("Generate QR Code", "क्यूआर कोड बनाएं"),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = PayActionYellow,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            Spacer(Modifier.height(24.dp))
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = SawariEmerald.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, SawariEmerald.copy(alpha = 0.4f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = SawariEmerald
                                    )
                                    Text(
                                        text = strings.tr(
                                            "Paid via Sawari Wallet / Online. Tap below to complete order.",
                                            "सवारी वॉलेट / ऑनलाइन से भुगतान हो गया है। ऑर्डर पूरा करने के लिए नीचे टैप करें।"
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    // Bottom "Collect Cash" button
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        OutlinedButton(
                            onClick = onCollectCash,
                            enabled = !isBusy,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.2.dp, GlassBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = CharcoalSurface,
                                contentColor = TextPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("captain_collect_amount_button")
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(
                                    color = PayFareEmerald,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(22.dp)
                                )
                            } else {
                                Text(
                                    text = if (cashDue > 0L) strings.tr("Collect Cash", "नकद लें") else strings.tr("Complete Order", "ऑर्डर पूरा करें"),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            } else {
                // Screenshot 4: Generated QR Code + Wait for Payment Confirmation
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .testTag("captain_qr_generated_screen")
                ) {
                    // Header: ← Payment | Help
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { isQrGenerated = false },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("payment_qr_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = strings.tr("Back to Payments", "भुगतान पर वापस"),
                                    tint = TextPrimary
                                )
                            }
                            Text(
                                text = strings.tr("Payment", "भुगतान"),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        SawariHelpPillButton(
                            onClick = onOpenSupport,
                            modifier = Modifier.padding(end = 8.dp),
                            testTag = "payment_qr_help_button"
                        )
                    }

                    HorizontalDivider(color = GlassBorder)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 24.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = strings.tr("Amount to be Collected", "वसूल की जाने वाली राशि"),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextSecondary,
                            fontWeight = FontWeight.Medium
                        )

                        Spacer(Modifier.height(6.dp))

                        Text(
                            text = "₹$cashDue.0",
                            style = MaterialTheme.typography.displaySmall,
                            color = PayFareEmerald,
                            fontWeight = FontWeight.ExtraBold
                        )

                        Spacer(Modifier.height(26.dp))

                        Text(
                            text = strings.tr("Razorpay Gateway QR", "रेज़रपे गेटवे क्यूआर"),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (!gatewayQrPayload.isNullOrBlank()) {
                                strings.tr(
                                    "Ask customer to scan this Razorpay QR or pay in Sawari App",
                                    "ग्राहक से यह रेज़रपे क्यूआर स्कैन करने या सवारी ऐप में भुगतान करने को कहें"
                                )
                            } else {
                                strings.tr(
                                    "Ask customer to pay ₹$cashDue via Razorpay in their Sawari App",
                                    "ग्राहक से सवारी ऐप में रेज़रपे द्वारा ₹$cashDue भुगतान करने को कहें"
                                )
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )

                        Spacer(Modifier.height(18.dp))

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, GlassBorder),
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .size(228.dp)
                                .testTag("captain_ride_payment_qr_card")
                        ) {
                            if (qrBitmap != null) {
                                Image(
                                    bitmap = qrBitmap.asImageBitmap(),
                                    contentDescription = strings.tr(
                                        "Razorpay gateway payment QR code for ₹$cashDue",
                                        "₹$cashDue के लिए रेज़रपे भुगतान क्यूआर कोड"
                                    ),
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(12.dp)
                                )
                            } else {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.QrCode2,
                                        contentDescription = strings.tr("Razorpay Payment QR", "रेज़रपे भुगतान क्यूआर"),
                                        tint = PayDarkButton,
                                        modifier = Modifier.size(120.dp)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(16.dp))

                        Surface(
                            shape = CircleShape,
                            color = SawariEmerald.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, SawariEmerald.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = strings.tr("Secured by Razorpay Payment Gateway", "रेज़रपे पेमेंट गेटवे द्वारा सुरक्षित"),
                                style = MaterialTheme.typography.labelSmall,
                                color = SawariEmerald,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }

                        Spacer(Modifier.height(16.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            CircularProgressIndicator(
                                color = PayFareEmerald,
                                strokeWidth = 2.2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = strings.tr("Wait for Razorpay payment confirmation", "रेज़रपे भुगतान पुष्टि की प्रतीक्षा करें"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Spacer(Modifier.height(18.dp))

                        TextButton(
                            onClick = { isQrGenerated = false },
                            enabled = !isBusy,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("captain_pay_with_cash_instead_button")
                        ) {
                            Text(
                                text = strings.tr("Collect Cash instead", "इसके बजाय नकद लें"),
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // Screenshot 2: "Okay, Got It" Coachmark Scrim Overlay
        if (cashDue > 0L && showOkayGotItCoachmark && !isQrGenerated) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.78f))
                    .padding(horizontal = 24.dp)
                    .testTag("payments_okay_got_it_overlay"),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.widthIn(max = 360.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White,
                        shadowElevation = 10.dp,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 28.dp, vertical = 14.dp)
                        ) {
                            Text(
                                text = strings.tr("Estimated Order Fare", "अनुमानित ऑर्डर किराया"),
                                style = MaterialTheme.typography.titleSmall,
                                color = Color(0xFF1F2937),
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "₹$cashDue.0",
                                style = MaterialTheme.typography.headlineLarge,
                                color = PayFareEmerald,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    Canvas(
                        modifier = Modifier
                            .width(2.dp)
                            .height(44.dp)
                    ) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.9f),
                            start = Offset(size.width / 2f, 0f),
                            end = Offset(size.width / 2f, size.height),
                            strokeWidth = 3f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                        )
                    }

                    Text(
                        text = strings.tr(
                            "You need to collect this amount from the customer",
                            "आपको ग्राहक से यह राशि वसूल करनी है"
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(6.dp))

                    Button(
                        onClick = { showOkayGotItCoachmark = false },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PayActionYellow,
                            contentColor = PayActionYellowInk
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 26.dp, vertical = 12.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("payments_okay_got_it_button")
                    ) {
                        Text(
                            text = strings.tr("Okay, Got It", "ठीक है, समझ गया"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CaptainOrderCompleteScreen(
    completedRideBill: RideCompletionOutcome,
    isBusy: Boolean,
    onDone: (selectedStars: Int) -> Unit,
    onOpenSupport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalSawariStrings.current
    var selectedStars by rememberSaveable(completedRideBill.ride.id) { mutableIntStateOf(0) }
    val ride = completedRideBill.ride

    BackHandler {
        if (!isBusy) {
            onDone(selectedStars)
        }
    }

    val isOnlineSettled = completedRideBill.isOnlineSettled || completedRideBill.cashToCollectInr == 0L
    val totalWalletCredited = completedRideBill.walletCreditedInr + completedRideBill.promoCreditedInr
    val distanceDurationText = remember(
        ride.distanceKm,
        ride.rideStartedAt,
        ride.updatedAt,
        ride.etaMinutes
    ) {
        BijnorGeoFence.formatRideDistanceAndDurationLabel(
            distanceKm = ride.distanceKm,
            rideStartedAt = ride.rideStartedAt,
            completedAt = ride.updatedAt,
            fallbackEtaMinutes = ride.etaMinutes
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("captain_order_complete_screen")
    ) {
        // Header: Order Complete | Help
        Surface(
            color = CharcoalSurface,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.tr("Order Complete", "ऑर्डर पूरा हुआ"),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                SawariHelpPillButton(
                    onClick = onOpenSupport,
                    testTag = "order_complete_help_button"
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Card 1: Amount Collected + Circular Stamp + Green Checkmark Earnings Breakdown
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CharcoalSurface,
                border = BorderStroke(1.dp, GlassBorder),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("captain_completed_ride_net_earning_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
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
                                text = if (isOnlineSettled) {
                                    strings.tr("Amount Collected\nOnline", "ऑनलाइन प्राप्त\nराशि")
                                } else {
                                    strings.tr("Amount Collected\nin Cash", "नकद प्राप्त\nराशि")
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = if (isOnlineSettled) {
                                    "₹${ride.totalOnlineOrWalletPaidInr.coerceAtLeast(ride.totalRideFareInr)} • $distanceDurationText"
                                } else {
                                    "₹${completedRideBill.cashToCollectInr} • $distanceDurationText"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        SawariVerifiedStampBadge(
                            label = if (isOnlineSettled) strings.tr("ONLINE PAID", "ऑनलाइन भुगतान") else strings.tr("SAWARI VERIFIED", "सवारी सत्यापित")
                        )
                    }

                    HorizontalDivider(color = GlassBorder)

                    // Real breakdown check rows
                    if (isOnlineSettled) {
                        OrderCompleteCheckRow(
                            text = strings.tr("+₹$totalWalletCredited Wallet Credit received", "+₹$totalWalletCredited वॉलेट में प्राप्त")
                        )
                    } else {
                        OrderCompleteCheckRow(
                            text = strings.tr("₹${completedRideBill.captainNetRideEarningInr} Net Ride Earning", "₹${completedRideBill.captainNetRideEarningInr} शुद्ध राइड कमाई")
                        )
                    }

                    val totalTip = ride.extraTipInr + ride.tipInr
                    if (totalTip > 0L) {
                        OrderCompleteCheckRow(
                            text = strings.tr("₹$totalTip Extra Tip received", "₹$totalTip अतिरिक्त टिप मिली")
                        )
                    }

                    if (ride.waitingChargeInr > 0L) {
                        OrderCompleteCheckRow(
                            text = strings.tr("₹${ride.waitingChargeInr} Waiting Fare received", "₹${ride.waitingChargeInr} वेटिंग किराया मिला")
                        )
                    }

                    if (!isOnlineSettled && completedRideBill.platformFeeAdjustedInr > 0L) {
                        Text(
                            text = strings.tr(
                                "Fee & Commission adjusted: -₹${completedRideBill.platformFeeAdjustedInr} • Wallet Balance: ${formatSignedInr(completedRideBill.newCaptainWalletBalance)}",
                                "शुल्क और कमीशन समायोजन: -₹${completedRideBill.platformFeeAdjustedInr} • वॉलेट बैलेंस: ${formatSignedInr(completedRideBill.newCaptainWalletBalance)}"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = SawariBlue,
                            fontWeight = FontWeight.SemiBold
                        )
                    } else if (isOnlineSettled && completedRideBill.sawariRetainedInr > 0L) {
                        Text(
                            text = strings.tr(
                                "Platform fee adjusted: ₹${completedRideBill.sawariRetainedInr} • Wallet Balance: ${formatSignedInr(completedRideBill.newCaptainWalletBalance)}",
                                "प्लेटफ़ॉर्म शुल्क समायोजित: ₹${completedRideBill.sawariRetainedInr} • वॉलेट बैलेंस: ${formatSignedInr(completedRideBill.newCaptainWalletBalance)}"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = SawariBlue,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (completedRideBill.challengeRewardGranted) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SawariEmerald.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, SawariEmerald)
                        ) {
                            Text(
                                text = strings.tr(
                                    "Ride Challenge Completed! 24-Hour Free Duty Pass Credited!",
                                    "राइड चैलेंज पूरा हुआ! 24-घंटे का मुफ़्त ड्यूटी पास मिला!"
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = SawariEmerald,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    if (completedRideBill.autoOffDutyTriggered) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SawariCoralSurface,
                            border = BorderStroke(1.dp, SawariCoral)
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Warning,
                                    contentDescription = null,
                                    tint = SawariCoral,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = strings.tr(
                                        "Auto Off-Duty: Wallet (${formatSignedInr(completedRideBill.newCaptainWalletBalance)}) below ${formatSignedInr(completedRideBill.maxNegativeLimitInr)} limit. Top up to go On-Duty.",
                                        "ऑटो ऑफ-ड्यूटी: वॉलेट (${formatSignedInr(completedRideBill.newCaptainWalletBalance)}) ${formatSignedInr(completedRideBill.maxNegativeLimitInr)} सीमा से कम है। ऑन-ड्यूटी जाने के लिए रिचार्ज करें।"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SawariCoral,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    if (completedRideBill.emergencyEnded) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SawariCoralSurface,
                            border = BorderStroke(1.dp, SawariCoral)
                        ) {
                            Text(
                                text = strings.tr(
                                    "Emergency End Trip logged for Admin review (${ride.emergencyEndReason.ifBlank { "Early termination" }}).",
                                    "आपातकालीन ट्रिप समाप्ति एडमिन समीक्षा के लिए दर्ज (${ride.emergencyEndReason.ifBlank { "असमय समाप्ति" }})।"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = SawariCoral,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }

            // Card 2: Rate your Customer (5 large stars matching Screenshot 5)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CharcoalSurface,
                border = BorderStroke(1.dp, GlassBorder),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("captain_rate_customer_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = strings.tr("Rate your Customer", "ग्राहक को रेटिंग दें"),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextSecondary,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (star in 1..5) {
                            val selected = star <= selectedStars
                            IconButton(
                                onClick = { selectedStars = star },
                                modifier = Modifier
                                    .size(52.dp)
                                    .testTag("order_complete_star_$star")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = strings.tr("Rate $star stars", "$star स्टार रेटिंग दें"),
                                    tint = if (selected) SawariAmber else UnselectedStarGray,
                                    modifier = Modifier.size(40.dp)
                                )
                            }
                        }
                    }

                    if (ride.passengerName.isNotBlank()) {
                        Text(
                            text = ride.passengerName,
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (totalWalletCredited > 0L) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SawariEmerald.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, SawariEmerald.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalanceWallet,
                            contentDescription = null,
                            tint = SawariEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = strings.tr("₹$totalWalletCredited Credited to Wallet", "₹$totalWalletCredited वॉलेट में जमा"),
                            style = MaterialTheme.typography.labelLarge,
                            color = SawariEmerald,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Bottom Pinned Bright Yellow "Done" Button matching Screenshot 5
        Surface(
            color = CharcoalSurface,
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Button(
                    onClick = { onDone(selectedStars) },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PayActionYellow,
                        contentColor = PayActionYellowInk
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("order_complete_done_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            color = PayActionYellowInk,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(22.dp)
                        )
                    } else {
                        Text(
                            text = strings.tr("Done", "हो गया"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SawariHelpPillButton(
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val strings = LocalSawariStrings.current
    OutlinedButton(
        onClick = onClick,
        shape = CircleShape,
        border = BorderStroke(1.dp, GlassBorder),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = Icons.Rounded.SupportAgent,
            contentDescription = strings.tr("Help", "सहायता"),
            tint = TextPrimary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = strings.tr("Help", "सहायता"),
            style = MaterialTheme.typography.labelLarge,
            color = TextPrimary,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun OrderCompleteCheckRow(
    text: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = PayFareEmerald,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun SawariVerifiedStampBadge(
    label: String
) {
    Box(
        modifier = Modifier
            .size(72.dp)
            .rotate(-14f),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radiusOuter = size.minDimension / 2f - 2f
            val radiusInner = radiusOuter - 8f
            drawCircle(
                color = PayStampBlue.copy(alpha = 0.85f),
                radius = radiusOuter,
                style = Stroke(width = 3f)
            )
            drawCircle(
                color = PayStampBlue.copy(alpha = 0.55f),
                radius = radiusInner,
                style = Stroke(width = 1.5f)
            )
        }
        Surface(
            color = PayStampBlue,
            shape = RoundedCornerShape(4.dp)
        ) {
            Text(
                text = label,
                color = Color.White,
                fontSize = 8.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
            )
        }
    }
}
