package Sawari.com.notifications

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsBike
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import Sawari.com.MainActivity
import Sawari.com.model.INCOMING_RIDE_ALERT_TIMEOUT_SECONDS
import Sawari.com.model.VehicleType
import Sawari.com.ui.components.NoInternetBlockingOverlay
import Sawari.com.ui.i18n.LocalSawariStrings
import Sawari.com.ui.i18n.SawariLanguage
import Sawari.com.ui.i18n.localizedName
import Sawari.com.ui.i18n.stringsFor
import Sawari.com.ui.i18n.tr
import Sawari.com.ui.theme.CharcoalSurface
import Sawari.com.ui.theme.ElevatedCard
import Sawari.com.ui.theme.GlassBorder
import Sawari.com.ui.theme.ObsidianBg
import Sawari.com.ui.theme.SawariAmber
import Sawari.com.ui.theme.SawariAmberBright
import Sawari.com.ui.theme.SawariCoral
import Sawari.com.ui.theme.SawariEmerald
import Sawari.com.ui.theme.SawariEmeraldBright
import Sawari.com.ui.theme.SawariTheme
import Sawari.com.ui.theme.SubtleDivider
import Sawari.com.ui.theme.TextPrimary
import Sawari.com.ui.theme.TextSecondary
import Sawari.com.util.InternetConnectionStatus
import Sawari.com.util.SawariNetworkMonitor
import com.google.firebase.FirebaseApp
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.delay
import java.util.Locale

/**
 * Full-screen incoming ride alert Activity for online Captains.
 *
 * Wakes the screen and renders over the lock screen via `showWhenLocked` + `turnScreenOn`.
 * Monitors `dispatch_requests/{dispatchId}` in real time so if the passenger cancels or another
 * Captain claims the ride, it immediately stops the loud ringtone + vibration and closes cleanly.
 */
class IncomingRideAlertActivity : ComponentActivity() {

    private var dispatchId: String = ""
    private var dispatchListener: ValueEventListener? = null
    private val rtdb by lazy { FirebaseDatabase.getInstance(SAWARI_RTDB_URL) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        runCatching {
            if (FirebaseApp.getApps(applicationContext).isEmpty()) {
                FirebaseApp.initializeApp(applicationContext)
            }
        }
        configureLockScreenWakeUp()

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                handleRejectAndFinish()
            }
        })

        bindIntentAndRender(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        detachDispatchObserver()
        bindIntentAndRender(intent)
    }

    private fun configureLockScreenWakeUp() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            km?.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    private fun bindIntentAndRender(src: Intent) {
        dispatchId = src.getStringExtra(EXTRA_DISPATCH_ID).orEmpty()
        val pickupAddress = src.getStringExtra(EXTRA_PICKUP).orEmpty().ifBlank { "Bijnor Pickup" }
        val dropAddress = src.getStringExtra(EXTRA_DROP).orEmpty().ifBlank { "Bijnor Drop" }
        val vehicleTypeRaw = src.getStringExtra(EXTRA_VEHICLE_TYPE).orEmpty()
        val distanceKm = src.getDoubleExtra(EXTRA_DISTANCE_KM, 0.0)
        val totalFareInr = src.getLongExtra(EXTRA_TOTAL_FARE, 0L)
        val platformFeeInr = src.getLongExtra(EXTRA_PLATFORM_FEE, 0L).coerceAtLeast(0L)
        val captainEarningExtra = src.getLongExtra(EXTRA_CAPTAIN_EARNING, 0L)
        val captainEarningInr = if (captainEarningExtra > 0L) captainEarningExtra else (totalFareInr - platformFeeInr).coerceAtLeast(0L)
        val discountInr = src.getLongExtra(EXTRA_DISCOUNT, 0L)
        val promoCode = src.getStringExtra(EXTRA_PROMO_CODE).orEmpty()
        val walletPaid = src.getLongExtra(EXTRA_WALLET_PAID, 0L)
        val cashToPay = src.getLongExtra(EXTRA_CASH_TO_PAY, totalFareInr)
        val passengerName = src.getStringExtra(EXTRA_PASSENGER_NAME).orEmpty().ifBlank { "Sawari Passenger" }
        val extraTipInr = src.getLongExtra(EXTRA_TIP_INR, 0L).coerceAtLeast(0L)

        if (dispatchId.isNotBlank()) {
            RideAlertSoundController.startAlert(applicationContext, dispatchId)
            observeDispatchForCancellation(dispatchId)
        }

        val prefs = applicationContext.getSharedPreferences(
            Sawari.com.viewmodel.SawariViewModel.SESSION_PREFS_NAME,
            Context.MODE_PRIVATE
        )
        val alertTheme = Sawari.com.model.resolveDeviceAppTheme(
            adminDefaultTheme = Sawari.com.model.SawariAppTheme.fromWireValue(
                prefs.getString(Sawari.com.viewmodel.SawariViewModel.PREF_APP_THEME, null)
            ),
            localOverrideTheme = Sawari.com.model.SawariAppTheme.fromWireValueOrNull(
                prefs.getString(Sawari.com.viewmodel.SawariViewModel.PREF_LOCAL_THEME_OVERRIDE, null)
            )
        )

        val alertLanguage = SawariLanguage.fromCode(
            prefs.getString("sawari_app_language", SawariLanguage.ENGLISH.code)
        )

        setContent {
            val appCtx = applicationContext
            val statusFlow = remember(appCtx) { SawariNetworkMonitor.observeStatus(appCtx) }
            val observedStatus by statusFlow.collectAsStateWithLifecycle(
                initialValue = SawariNetworkMonitor.currentStatus(appCtx)
            )
            var manualStatus by remember { mutableStateOf<InternetConnectionStatus?>(null) }
            LaunchedEffect(observedStatus) { manualStatus = null }
            val effectiveStatus = manualStatus ?: observedStatus

            SawariTheme(appTheme = alertTheme) {
                CompositionLocalProvider(LocalSawariStrings provides stringsFor(alertLanguage)) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        IncomingRideAlertContent(
                            pickupAddress = pickupAddress,
                            dropAddress = dropAddress,
                            vehicleType = VehicleType.fromRaw(vehicleTypeRaw),
                            distanceKm = distanceKm,
                            totalFareInr = totalFareInr,
                            captainEarningInr = captainEarningInr,
                            platformFeeInr = platformFeeInr,
                            discountInr = discountInr,
                            promoCode = promoCode,
                            walletPaidAmount = walletPaid,
                            cashToPayInr = cashToPay,
                            passengerName = passengerName,
                            extraTipInr = extraTipInr,
                            onAccept = {
                                if (SawariNetworkMonitor.isOnline(appCtx)) {
                                    handleAcceptAndFinish()
                                } else {
                                    manualStatus = SawariNetworkMonitor.currentStatus(appCtx)
                                }
                            },
                            onReject = { handleRejectAndFinish() },
                            onTimeout = { handleRejectAndFinish() }
                        )

                        if (!effectiveStatus.isOnline) {
                            NoInternetBlockingOverlay(
                                status = effectiveStatus,
                                language = alertLanguage,
                                onRetryCheck = {
                                    manualStatus = SawariNetworkMonitor.currentStatus(appCtx)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    private fun observeDispatchForCancellation(id: String) {
        if (id.startsWith("fcm_")) return
        val ref = rtdb.getReference("dispatch_requests").child(id)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val exists = snapshot.exists()
                val claimedBy = snapshot.child("claimedBy").value?.toString().orEmpty()
                if (!exists || claimedBy.isNotBlank()) {
                    RideAlertSoundController.stopAlert(applicationContext)
                    if (!isFinishing && !isDestroyed) {
                        finish()
                    }
                }
            }

            override fun onCancelled(error: DatabaseError) {
                // Keep alert active until user responds or 30s timeout expires
            }
        }
        dispatchListener = listener
        ref.addValueEventListener(listener)
    }

    private fun detachDispatchObserver() {
        val id = dispatchId
        val listener = dispatchListener
        if (id.isNotBlank() && listener != null) {
            runCatching {
                rtdb.getReference("dispatch_requests").child(id).removeEventListener(listener)
            }
        }
        dispatchListener = null
    }

    private fun handleAcceptAndFinish() {
        RideAlertSoundController.stopAlert(applicationContext)
        SawariNotificationHelper.cancelIncomingRideNotification(applicationContext)
        val launchMain = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(SawariNotificationHelper.EXTRA_RIDE_ALERT_ACTION, SawariNotificationHelper.ACTION_ACCEPT_RIDE)
            putExtra(SawariNotificationHelper.EXTRA_DISPATCH_ID, dispatchId)
        }
        runCatching { startActivity(launchMain) }
        finish()
    }

    private fun handleRejectAndFinish() {
        RideAlertSoundController.stopAlert(applicationContext)
        SawariNotificationHelper.cancelIncomingRideNotification(applicationContext)
        if (dispatchId.isNotBlank()) {
            val launchMain = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(SawariNotificationHelper.EXTRA_RIDE_ALERT_ACTION, SawariNotificationHelper.ACTION_REJECT_RIDE)
                putExtra(SawariNotificationHelper.EXTRA_DISPATCH_ID, dispatchId)
            }
            runCatching { startActivity(launchMain) }
        }
        finish()
    }

    override fun onDestroy() {
        detachDispatchObserver()
        RideAlertSoundController.stopAlert(applicationContext)
        super.onDestroy()
    }

    companion object {
        private const val SAWARI_RTDB_URL = "https://sawari-d41ac-default-rtdb.firebaseio.com"

        private const val EXTRA_DISPATCH_ID = "extra_dispatch_id"
        private const val EXTRA_PICKUP = "extra_pickup"
        private const val EXTRA_DROP = "extra_drop"
        private const val EXTRA_VEHICLE_TYPE = "extra_vehicle_type"
        private const val EXTRA_DISTANCE_KM = "extra_distance_km"
        private const val EXTRA_TOTAL_FARE = "extra_total_fare"
        private const val EXTRA_PLATFORM_FEE = "extra_platform_fee"
        private const val EXTRA_CAPTAIN_EARNING = "extra_captain_earning"
        private const val EXTRA_DISCOUNT = "extra_discount"
        private const val EXTRA_PROMO_CODE = "extra_promo_code"
        private const val EXTRA_WALLET_PAID = "extra_wallet_paid"
        private const val EXTRA_CASH_TO_PAY = "extra_cash_to_pay"
        private const val EXTRA_PASSENGER_NAME = "extra_passenger_name"
        private const val EXTRA_TIP_INR = "extra_tip_inr"

        fun createIntent(
            context: Context,
            dispatchId: String,
            pickupAddress: String,
            dropAddress: String,
            vehicleType: String,
            distanceKm: Double,
            totalFareInr: Long,
            discountInr: Long,
            promoCode: String,
            walletPaidAmount: Long,
            cashToPayInr: Long,
            passengerName: String,
            platformFeeInr: Long = 0L,
            captainEarningInr: Long = (totalFareInr - platformFeeInr).coerceAtLeast(0L),
            extraTipInr: Long = 0L
        ): Intent = Intent(context, IncomingRideAlertActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_DISPATCH_ID, dispatchId)
            putExtra(EXTRA_PICKUP, pickupAddress)
            putExtra(EXTRA_DROP, dropAddress)
            putExtra(EXTRA_VEHICLE_TYPE, vehicleType)
            putExtra(EXTRA_DISTANCE_KM, distanceKm)
            putExtra(EXTRA_TOTAL_FARE, totalFareInr)
            putExtra(EXTRA_PLATFORM_FEE, platformFeeInr)
            putExtra(EXTRA_CAPTAIN_EARNING, captainEarningInr)
            putExtra(EXTRA_DISCOUNT, discountInr)
            putExtra(EXTRA_PROMO_CODE, promoCode)
            putExtra(EXTRA_WALLET_PAID, walletPaidAmount)
            putExtra(EXTRA_CASH_TO_PAY, cashToPayInr)
            putExtra(EXTRA_PASSENGER_NAME, passengerName)
            putExtra(EXTRA_TIP_INR, extraTipInr)
        }
    }
}

@Composable
private fun IncomingRideAlertContent(
    pickupAddress: String,
    dropAddress: String,
    vehicleType: VehicleType,
    distanceKm: Double,
    totalFareInr: Long,
    captainEarningInr: Long,
    platformFeeInr: Long,
    discountInr: Long,
    promoCode: String,
    walletPaidAmount: Long,
    cashToPayInr: Long,
    passengerName: String,
    extraTipInr: Long = 0L,
    onAccept: () -> Unit,
    onReject: () -> Unit,
    onTimeout: () -> Unit
) {
    val strings = LocalSawariStrings.current
    var secondsLeft by remember { mutableIntStateOf(INCOMING_RIDE_ALERT_TIMEOUT_SECONDS) }

    LaunchedEffect(Unit) {
        while (secondsLeft > 0) {
            delay(1000L)
            secondsLeft -= 1
        }
        onTimeout()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Urgent Header + Live Countdown Ring
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = SawariAmber.copy(alpha = 0.2f),
                        border = BorderStroke(1.5.dp, SawariAmber)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = strings.tr("Incoming Ride Alert", "नई राइड अलर्ट"),
                            tint = SawariAmberBright,
                            modifier = Modifier.padding(10.dp).size(26.dp)
                        )
                    }
                    Column {
                        Text(
                            text = strings.tr("INCOMING SAWARI RIDE", "नई सवारी राइड आई है"),
                            style = MaterialTheme.typography.titleMedium,
                            color = SawariAmberBright,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "${vehicleType.localizedName(strings.language)} • $passengerName",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = SawariCoral.copy(alpha = 0.14f),
                    border = BorderStroke(2.dp, SawariCoral)
                ) {
                    Text(
                        text = "${secondsLeft}${strings.tr("s", "से")}",
                        style = MaterialTheme.typography.titleLarge,
                        color = SawariCoral,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .testTag("fullscreen_ride_countdown")
                    )
                }
            }

            // Center Ride Details & Fare Breakdown Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = CharcoalSurface,
                border = BorderStroke(1.5.dp, GlassBorder),
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = strings.tr("YOUR EARNING", "आपकी कमाई"),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "₹$captainEarningInr",
                                style = MaterialTheme.typography.displaySmall,
                                color = SawariEmeraldBright,
                                fontWeight = FontWeight.ExtraBold
                            )
                            if (extraTipInr > 0L) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = SawariEmerald.copy(alpha = 0.18f),
                                    border = BorderStroke(1.dp, SawariEmerald.copy(alpha = 0.5f)),
                                    modifier = Modifier.padding(top = 4.dp)
                                ) {
                                    Text(
                                        text = strings.tr("Extra +₹$extraTipInr Added", "एक्स्ट्रा +₹$extraTipInr जुड़ा"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = SawariEmeraldBright,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ElevatedCard,
                            border = BorderStroke(1.dp, GlassBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DirectionsBike,
                                    contentDescription = null,
                                    tint = SawariAmberBright,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "${String.format(Locale.US, "%.1f", distanceKm)} km",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = SubtleDivider)

                    // Pickup
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MyLocation,
                            contentDescription = strings.pickupPoint,
                            tint = SawariEmerald,
                            modifier = Modifier.padding(top = 2.dp).size(22.dp)
                        )
                        Column {
                            Text(
                                text = strings.tr("PICKUP", "पिकअप"),
                                style = MaterialTheme.typography.labelSmall,
                                color = SawariEmeraldBright,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = pickupAddress,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Drop
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = strings.dropDestination,
                            tint = SawariCoral,
                            modifier = Modifier.padding(top = 2.dp).size(22.dp)
                        )
                        Column {
                            Text(
                                text = strings.tr("DROP-OFF", "ड्रॉप-ऑफ़"),
                                style = MaterialTheme.typography.labelSmall,
                                color = SawariCoral,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = dropAddress,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    HorizontalDivider(color = SubtleDivider)

                    // Transparent Earning & Platform Fee Breakdown
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ElevatedCard,
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = strings.yourEarningLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "₹$captainEarningInr",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SawariEmeraldBright,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (platformFeeInr > 0L) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = strings.platformFeeUserPaid,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                    Text(
                                        text = "+ ₹$platformFeeInr",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            if (discountInr > 0L) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${strings.promoDiscountLabel} (${promoCode.ifBlank { "Sawari" }})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                    Text(
                                        text = strings.tr("-₹$discountInr (Wallet credit)", "-₹$discountInr (वॉलेट क्रेडिट)"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SawariEmeraldBright,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            if (walletPaidAmount > 0L) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = strings.paidViaWalletLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                    Text(
                                        text = strings.tr("₹$walletPaidAmount (Online/Wallet)", "₹$walletPaidAmount (ऑनलाइन/वॉलेट)"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SawariEmeraldBright,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            HorizontalDivider(color = SubtleDivider)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (cashToPayInr == 0L && walletPaidAmount > 0L) {
                                        "${strings.totalToCollectLabel} (${strings.walletPaidTag})"
                                    } else {
                                        strings.totalToCollectLabel
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "₹$cashToPayInr",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = SawariAmberBright,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            if (platformFeeInr > 0L && cashToPayInr > 0L) {
                                Text(
                                    text = strings.tr(
                                        "₹$platformFeeInr Platform Fee is collected from the user and adjusted from your wallet—your full earning stays with you.",
                                        "₹$platformFeeInr प्लेटफ़ॉर्म शुल्क यात्री से लेकर आपके वॉलेट से समायोजित होता है — आपकी पूरी कमाई आपके पास रहती है।"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Action Buttons (Accept / Reject)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = onAccept,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SawariEmerald,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .testTag("fullscreen_accept_ride_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.size(10.dp))
                    Text(
                        text = strings.acceptRide.uppercase(Locale.getDefault()),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                OutlinedButton(
                    onClick = onReject,
                    border = BorderStroke(1.5.dp, SawariCoral),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("fullscreen_reject_ride_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = SawariCoral,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(
                        text = strings.rejectRide.uppercase(Locale.getDefault()),
                        style = MaterialTheme.typography.titleSmall,
                        color = SawariCoral,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
