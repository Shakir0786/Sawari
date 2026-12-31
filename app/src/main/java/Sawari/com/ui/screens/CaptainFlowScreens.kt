package Sawari.com.ui.screens

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Looper
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import Sawari.com.geo.BijnorGeoFence
import Sawari.com.geo.BijnorRoutingService
import Sawari.com.geo.OsrmRouteResult
import Sawari.com.model.BijnorLocation
import Sawari.com.ui.components.CAPTAIN_ORDER_TIMEOUT_MS
import Sawari.com.ui.components.CaptainEnterRideOtpScreen
import Sawari.com.ui.components.CaptainGoToDropView
import Sawari.com.ui.components.CaptainGoToPickupZoneView
import Sawari.com.ui.components.CaptainInAppNavigationOverlay
import Sawari.com.ui.components.CaptainIncomingOrderQueuePanel
import Sawari.com.ui.components.CaptainMeetCustomerView
import Sawari.com.ui.components.CaptainOrderQueueHeaderBar
import Sawari.com.ui.components.GoToDestinationPickerDialog
import kotlin.math.roundToInt
import Sawari.com.ui.i18n.localizedName
import Sawari.com.ui.i18n.tr
import Sawari.com.model.ActiveCaptain
import Sawari.com.model.BANNER_TARGET_CAPTAIN
import Sawari.com.model.BannerAd
import Sawari.com.model.BookingCategory
import Sawari.com.model.CaptainMainTab
import Sawari.com.model.DispatchRequest
import Sawari.com.model.DutyPassPlan
import Sawari.com.model.FareSettings
import com.google.android.gms.ads.nativead.NativeAd
import Sawari.com.model.AdMobInterfaceSettings
import Sawari.com.model.GlobalFreePassCampaign
import Sawari.com.model.KycRequest
import Sawari.com.model.KycStatus
import Sawari.com.model.ParcelDeliveryOrder
import Sawari.com.model.PromoTransaction
import Sawari.com.model.RideChallenge
import Sawari.com.model.RideChatMessage
import Sawari.com.model.RideCompletionOutcome
import Sawari.com.model.RideStatus
import Sawari.com.model.SawariCaptain
import Sawari.com.model.SawariFeatureConfig
import Sawari.com.model.SawariRide
import Sawari.com.model.ServiceBookingStatus
import Sawari.com.model.UiState
import Sawari.com.model.UserNotificationItem
import Sawari.com.model.UserSpinState
import Sawari.com.model.VEHICLE_SUBTYPE_LOW_SPEED_EV
import Sawari.com.model.VEHICLE_SUBTYPE_STANDARD
import Sawari.com.model.VehicleType
import Sawari.com.model.WalletTopUpRequest
import Sawari.com.model.formatSignedInr
import Sawari.com.model.validateCaptainKycSubmission
import Sawari.com.ui.components.Base64ImageThumbnail
import Sawari.com.ui.components.BijnorDistrictMapView
import Sawari.com.ui.components.CancelRideReasonDialog
import Sawari.com.ui.components.CaptainCustomerChatScreen
import Sawari.com.ui.components.CaptainLiveSelfieCaptureDialog
import Sawari.com.ui.components.CaptainOrderCompleteScreen
import Sawari.com.ui.components.CaptainOrderOptionsScreen
import Sawari.com.ui.components.CaptainRidePaymentCollectionScreen
import Sawari.com.ui.components.FullScreenBase64ViewerDialog
import Sawari.com.ui.components.OnDutySelfieVerificationDialog
import Sawari.com.ui.components.OtpInputField
import Sawari.com.ui.components.SawariBannerAdSlot
import Sawari.com.ui.components.Sawari3DGlassCard
import androidx.compose.material.icons.rounded.Shield
import Sawari.com.safety.SAFETY_ALERT_SOS
import Sawari.com.safety.SAFETY_TRIGGER_CAPTAIN
import Sawari.com.ui.components.NotificationBellTopButton
import Sawari.com.ui.components.SafetyShieldSosMenuDialog
import Sawari.com.ui.components.SosEmergencyDialog
import Sawari.com.ui.components.UserNotificationSidebarOverlay
import Sawari.com.ui.components.Vehicle3DAvatar
import Sawari.com.util.AuthOtpQueueHelper
import Sawari.com.verification.FaceVerificationResult
import Sawari.com.ui.theme.CharcoalSurface
import Sawari.com.ui.theme.ElevatedCard
import Sawari.com.ui.theme.GlassBorder
import Sawari.com.ui.theme.InputBorderColor
import Sawari.com.ui.theme.ObsidianBg
import Sawari.com.ui.theme.OnAmberText
import Sawari.com.ui.theme.SawariAmber
import Sawari.com.ui.theme.SawariAmberBright
import Sawari.com.ui.theme.SawariAmberDark
import Sawari.com.ui.theme.SawariAmberSurface
import Sawari.com.ui.theme.SawariBlue
import Sawari.com.ui.theme.SawariCoral
import Sawari.com.ui.theme.SawariCoralSurface
import Sawari.com.ui.theme.SawariEmerald
import Sawari.com.ui.theme.SawariEmeraldBright
import Sawari.com.ui.theme.SawariEmeraldSurface
import Sawari.com.ui.theme.SubtleDivider
import Sawari.com.ui.theme.TextPrimary
import Sawari.com.ui.theme.TextSecondary
import Sawari.com.ui.theme.sawariTextFieldColors
import Sawari.com.geo.GeoPoint
import Sawari.com.viewmodel.AuthMode
import Sawari.com.viewmodel.DirectLoginPortalPrompt
import Sawari.com.viewmodel.PhoneAuthUiState
import Sawari.com.viewmodel.PinSelectionMode
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.delay
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CaptainAuthScreen(
    authMode: AuthMode,
    phoneAuthState: PhoneAuthUiState,
    isBusy: Boolean,
    referralSettings: Sawari.com.model.ReferralSettings = Sawari.com.model.ReferralSettings(),
    language: Sawari.com.ui.i18n.SawariLanguage = Sawari.com.ui.i18n.SawariLanguage.ENGLISH,
    onToggleLanguage: () -> Unit = {},
    onAuthModeChange: (AuthMode) -> Unit,
    onSubmitLogin: (Activity?, String) -> Unit,
    onClearLoginError: () -> Unit,
    onSwitchToUserLogin: () -> Unit = {},
    onRequestOtp: (Activity?, String, String, VehicleType, AuthMode, Boolean, String, String) -> Unit,
    onVerifyOtp: (String, AuthMode, String) -> Unit,
    onClearOtpError: () -> Unit = {},
    onChangePhone: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = Sawari.com.ui.i18n.LocalSawariStrings.current

    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    var name by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var referralCode by rememberSaveable { mutableStateOf("") }
    var selectedVehicle by remember { mutableStateOf(VehicleType.BIKE) }
    var isLowSpeedEv by rememberSaveable { mutableStateOf(false) }
    var otpInput by remember { mutableStateOf("") }
    var privacyAccepted by rememberSaveable { mutableStateOf(false) }
    val resolvedVehicleSubType = if (selectedVehicle == VehicleType.BIKE && isLowSpeedEv) {
        VEHICLE_SUBTYPE_LOW_SPEED_EV
    } else {
        VEHICLE_SUBTYPE_STANDARD
    }

    LaunchedEffect(phoneAuthState.otpSent, authMode) {
        if (!phoneAuthState.otpSent) {
            otpInput = ""
        }
    }

    LaunchedEffect(phoneAuthState.autoFilledCode) {
        val code = phoneAuthState.autoFilledCode
        if (!code.isNullOrBlank()) {
            otpInput = code.filter { it.isDigit() }.take(6)
        }
    }

    val isLogin = authMode == AuthMode.LOGIN

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back, tint = TextPrimary)
                }
                Text(
                    text = if (isLogin) strings.captainLoginTitle else strings.captainSignUpTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Sawari.com.ui.i18n.SawariLanguageTogglePill(
                language = language,
                onToggle = onToggleLanguage,
                compact = true,
                modifier = Modifier.testTag("captain_auth_language_toggle")
            )
        }

        // Sign Up / Login Toggle Tabs
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                onClick = { onAuthModeChange(AuthMode.SIGNUP) },
                shape = RoundedCornerShape(14.dp),
                color = if (!isLogin) SawariEmerald else CharcoalSurface,
                border = BorderStroke(1.dp, if (!isLogin) SawariEmerald else GlassBorder),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("captain_tab_signup")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = strings.signUp,
                        fontWeight = FontWeight.Bold,
                        color = if (!isLogin) ObsidianBg else TextPrimary
                    )
                }
            }
            Surface(
                onClick = { onAuthModeChange(AuthMode.LOGIN) },
                shape = RoundedCornerShape(14.dp),
                color = if (isLogin) SawariEmerald else CharcoalSurface,
                border = BorderStroke(1.dp, if (isLogin) SawariEmerald else GlassBorder),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("captain_tab_login")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = strings.login,
                        fontWeight = FontWeight.Bold,
                        color = if (isLogin) ObsidianBg else TextPrimary
                    )
                }
            }
        }

        Sawari3DGlassCard(highlighted = true, accentColor = SawariEmerald) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = if (isLogin) strings.welcomeBackCaptain else strings.registerSawariCaptain,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isLogin) strings.captainLoginDesc else strings.captainSignUpDesc,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )

                if (!isLogin) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        enabled = !phoneAuthState.otpSent && !isBusy,
                        label = { Text(strings.captainFullNameLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = sawariTextFieldColors(focusedBorderColor = SawariEmerald),
                        modifier = Modifier.fillMaxWidth().testTag("captain_name_input")
                    )
                }

                val hasLoginError = isLogin && (
                    phoneAuthState.loginPrompt != DirectLoginPortalPrompt.NONE ||
                        !phoneAuthState.loginErrorMessage.isNullOrBlank()
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { raw ->
                        phone = raw.filter { it.isDigit() }.take(10)
                        if (isLogin) onClearLoginError()
                    },
                    enabled = !phoneAuthState.otpSent && !isBusy,
                    isError = hasLoginError,
                    label = { Text(strings.mobileNumberLabel) },
                    prefix = { Text("+91 ", color = TextSecondary, fontWeight = FontWeight.Bold) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    colors = sawariTextFieldColors(focusedBorderColor = SawariEmerald),
                    modifier = Modifier.fillMaxWidth().testTag("captain_phone_input")
                )

                if (isLogin) {
                    AnimatedVisibility(visible = hasLoginError) {
                        val resolvedErrorText = when (phoneAuthState.loginPrompt) {
                            DirectLoginPortalPrompt.SIGN_UP -> strings.numberNotRegisteredError
                            DirectLoginPortalPrompt.GO_TO_USER_LOGIN -> strings.wrongPortalUseUserError
                            DirectLoginPortalPrompt.GO_TO_CAPTAIN_LOGIN -> strings.wrongPortalUseCaptainError
                            DirectLoginPortalPrompt.NONE -> phoneAuthState.loginErrorMessage.orEmpty()
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SawariCoralSurface,
                            border = BorderStroke(1.2.dp, SawariCoral.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("captain_login_error_banner")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Warning,
                                        contentDescription = null,
                                        tint = SawariCoral,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = resolvedErrorText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = SawariCoral,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                when (phoneAuthState.loginPrompt) {
                                    DirectLoginPortalPrompt.SIGN_UP -> {
                                        OutlinedButton(
                                            onClick = { onAuthModeChange(AuthMode.SIGNUP) },
                                            enabled = !isBusy,
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.2.dp, SawariEmerald),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                containerColor = SawariEmeraldSurface,
                                                contentColor = SawariEmeraldBright
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("captain_prompt_signup_button")
                                        ) {
                                            Text(
                                                text = strings.signUpNowAction,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    DirectLoginPortalPrompt.GO_TO_USER_LOGIN -> {
                                        OutlinedButton(
                                            onClick = onSwitchToUserLogin,
                                            enabled = !isBusy,
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.2.dp, SawariAmberDark),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                containerColor = SawariAmberSurface,
                                                contentColor = SawariAmberBright
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("captain_prompt_user_login_button")
                                        ) {
                                            Text(
                                                text = strings.goToUserLoginAction,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    else -> Unit
                                }
                            }
                        }
                    }

                    if (!phoneAuthState.otpSent) {
                        Button(
                            onClick = { onSubmitLogin(activity, phone) },
                            enabled = phone.length == 10 && !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("captain_login_submit_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SawariEmerald,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            )
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(
                                    Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onSecondary
                                )
                            } else {
                                Text(
                                    text = strings.submitLogin,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.newToSawariPrompt,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            TextButton(
                                onClick = { onAuthModeChange(AuthMode.SIGNUP) },
                                enabled = !isBusy,
                                modifier = Modifier.testTag("captain_switch_to_signup_link")
                            ) {
                                Text(
                                    text = strings.signUp,
                                    color = SawariEmerald,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SawariAmberSurface,
                            border = BorderStroke(1.2.dp, SawariAmber.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("captain_new_device_otp_banner")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = null,
                                            tint = SawariAmberBright,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = strings.newDeviceOtpTitle,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = SawariAmberBright,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    TextButton(
                                        onClick = onChangePhone,
                                        enabled = !isBusy
                                    ) {
                                        Text(strings.changeAction, color = SawariEmerald, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Text(
                                    text = strings.newDeviceOtpDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "${strings.otpSentPrefix} ${phoneAuthState.phoneNumber}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SawariAmberBright,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        OtpInputField(
                            otpValue = otpInput,
                            onOtpChange = {
                                otpInput = it
                                onClearOtpError()
                            },
                            testTag = "captain_login_otp_input"
                        )

                        AnimatedVisibility(visible = !phoneAuthState.otpErrorMessage.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SawariCoralSurface,
                                border = BorderStroke(1.dp, SawariCoral.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("captain_login_otp_error_banner")
                            ) {
                                Text(
                                    text = phoneAuthState.otpErrorMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SawariCoral,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }

                        val resendWait = phoneAuthState.resendSecondsRemaining
                        val isResendEnabled = !isBusy && resendWait == 0
                        val resendLabel = if (resendWait > 0) {
                            "${strings.resendAction} (${AuthOtpQueueHelper.formatOtpResendCountdown(resendWait)})"
                        } else {
                            strings.resendAction
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = {
                                    otpInput = ""
                                    onRequestOtp(
                                        activity,
                                        "",
                                        phone.ifBlank { phoneAuthState.phoneNumber },
                                        selectedVehicle,
                                        AuthMode.LOGIN,
                                        true,
                                        "",
                                        resolvedVehicleSubType
                                    )
                                },
                                enabled = isResendEnabled,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (isResendEnabled) GlassBorder else GlassBorder.copy(alpha = 0.45f)
                                ),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = TextPrimary,
                                    disabledContentColor = TextSecondary.copy(alpha = 0.75f)
                                ),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier
                                    .weight(1.15f)
                                    .height(50.dp)
                                    .testTag("captain_login_resend_otp_button")
                            ) {
                                Text(
                                    text = resendLabel,
                                    color = if (isResendEnabled) TextPrimary else TextSecondary.copy(alpha = 0.75f),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isResendEnabled) FontWeight.SemiBold else FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Button(
                                onClick = { onVerifyOtp(otpInput, AuthMode.LOGIN, "") },
                                enabled = otpInput.length == 6 && !isBusy,
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier
                                    .weight(1.35f)
                                    .height(50.dp)
                                    .testTag("captain_login_verify_otp_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SawariAmber,
                                    contentColor = OnAmberText
                                )
                            ) {
                                if (isBusy) {
                                    CircularProgressIndicator(Modifier.size(20.dp), color = OnAmberText)
                                } else {
                                    Text(
                                        text = strings.loginAndContinue,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Text(strings.selectVehicleCategory, style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                    val signupVehicles = remember {
                        VehicleType.entries.filterNot { it == VehicleType.MINI_TRUCK }
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        signupVehicles.chunked(2).forEach { rowVehicles ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowVehicles.forEach { vType ->
                                    val isSel = selectedVehicle == vType
                                    Surface(
                                        onClick = {
                                            if (!phoneAuthState.otpSent && !isBusy) {
                                                selectedVehicle = vType
                                                if (vType != VehicleType.BIKE) isLowSpeedEv = false
                                            }
                                        },
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (isSel) SawariEmerald.copy(alpha = 0.2f) else ElevatedCard,
                                        border = BorderStroke(1.5.dp, if (isSel) SawariEmerald else GlassBorder),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("captain_vehicle_${vType.name.lowercase()}")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Vehicle3DAvatar(vType, modifier = Modifier.size(46.dp))
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                text = vType.localizedName(strings.language),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isSel) SawariEmerald else TextPrimary,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                                repeat(2 - rowVehicles.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    // Low-Speed Electric Bike toggle (shown when Bike is selected)
                    if (selectedVehicle == VehicleType.BIKE) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isLowSpeedEv) SawariEmerald.copy(alpha = 0.12f) else ElevatedCard,
                            border = BorderStroke(1.dp, if (isLowSpeedEv) SawariEmerald else GlassBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !phoneAuthState.otpSent && !isBusy) {
                                    isLowSpeedEv = !isLowSpeedEv
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isLowSpeedEv,
                                    onCheckedChange = { if (!phoneAuthState.otpSent && !isBusy) isLowSpeedEv = it },
                                    enabled = !phoneAuthState.otpSent && !isBusy,
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = SawariEmerald,
                                        uncheckedColor = TextSecondary,
                                        checkmarkColor = Color.White
                                    ),
                                    modifier = Modifier.testTag("captain_low_speed_ev_checkbox")
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.lowSpeedEvTitle,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = strings.lowSpeedEvSubtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }

                    if (referralSettings.captainReferralEnabled) {
                        OutlinedTextField(
                            value = referralCode,
                            onValueChange = { raw -> referralCode = raw.filter { it.isDigit() }.take(10) },
                            enabled = !phoneAuthState.otpSent && !isBusy,
                            label = { Text(strings.referrerCaptainLabel) },
                            placeholder = { Text(strings.referrerCaptainPlaceholder) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            colors = sawariTextFieldColors(focusedBorderColor = SawariEmerald),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("captain_referral_input")
                        )
                    }

                    if (!phoneAuthState.otpSent) {
                        Sawari.com.ui.components.PrivacyPolicyConsentRow(
                            checked = privacyAccepted,
                            onCheckedChange = { privacyAccepted = it },
                            checkboxTestTag = "captain_privacy_policy_checkbox",
                            linkTestTag = "captain_privacy_policy_link"
                        )
                        val canRequest = phone.length == 10 && name.isNotBlank() && privacyAccepted && !isBusy
                        val submittedReferralCode = if (referralSettings.captainReferralEnabled) referralCode else ""
                        Button(
                            onClick = { onRequestOtp(activity, name, phone, selectedVehicle, authMode, false, submittedReferralCode, resolvedVehicleSubType) },
                            enabled = canRequest,
                            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("captain_send_otp_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SawariEmerald,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            )
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(
                                    Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onSecondary
                                )
                            } else {
                                Text(
                                    text = strings.sendSignupOtp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SawariAmber.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, SawariAmber.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${strings.otpSentPrefix} ${phoneAuthState.phoneNumber}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SawariAmberBright,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = onChangePhone,
                                    enabled = !isBusy
                                ) {
                                    Text(strings.changeAction, color = SawariEmerald)
                                }
                            }
                        }

                        OtpInputField(
                            otpValue = otpInput,
                            onOtpChange = {
                                otpInput = it
                                onClearOtpError()
                            },
                            testTag = "captain_otp_input"
                        )

                        AnimatedVisibility(visible = !phoneAuthState.otpErrorMessage.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SawariCoralSurface,
                                border = BorderStroke(1.dp, SawariCoral.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("captain_signup_otp_error_banner")
                            ) {
                                Text(
                                    text = phoneAuthState.otpErrorMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SawariCoral,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }

                        val resendWait = phoneAuthState.resendSecondsRemaining
                        val isResendEnabled = !isBusy && resendWait == 0
                        val resendLabel = if (resendWait > 0) {
                            "${strings.resendAction} (${AuthOtpQueueHelper.formatOtpResendCountdown(resendWait)})"
                        } else {
                            strings.resendAction
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = {
                                    otpInput = ""
                                    onRequestOtp(activity, name, phone.ifBlank { phoneAuthState.phoneNumber }, selectedVehicle, authMode, true, referralCode, resolvedVehicleSubType)
                                },
                                enabled = isResendEnabled,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (isResendEnabled) GlassBorder else GlassBorder.copy(alpha = 0.45f)
                                ),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = TextPrimary,
                                    disabledContentColor = TextSecondary.copy(alpha = 0.75f)
                                ),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier
                                    .weight(1.15f)
                                    .height(52.dp)
                                    .testTag("captain_signup_resend_otp_button")
                            ) {
                                Text(
                                    text = resendLabel,
                                    color = if (isResendEnabled) TextPrimary else TextSecondary.copy(alpha = 0.75f),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isResendEnabled) FontWeight.SemiBold else FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Button(
                                onClick = { onVerifyOtp(otpInput, authMode, name.trim()) },
                                enabled = otpInput.length == 6 && !isBusy,
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier
                                    .weight(1.35f)
                                    .height(52.dp)
                                    .testTag("captain_verify_otp_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = SawariAmber, contentColor = OnAmberText)
                            ) {
                                if (isBusy) CircularProgressIndicator(Modifier.size(20.dp), color = OnAmberText)
                                else Text(
                                    text = strings.verifyAndContinue,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CaptainKycScreen(
    captain: SawariCaptain,
    existingKyc: KycRequest?,
    isBusy: Boolean,
    onCompressUri: (Context, Uri, (String) -> Unit) -> Unit,
    onCompressBitmap: (android.graphics.Bitmap, (String) -> Unit) -> Unit,
    onSubmitKyc: (
        captainName: String,
        vehicleSubType: String,
        vehicleNumber: String,
        aadhaarNumber: String,
        panNumber: String,
        dlNumber: String,
        chassisNumber: String,
        aadhaarFront: String,
        aadhaarBack: String,
        panPhoto: String,
        dlFront: String,
        dlBack: String,
        rcPhoto: String,
        evPurchaseBill: String,
        captainWithEvPhoto: String,
        selfie: String
    ) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val captainVehicle = remember(captain.vehicleType) { VehicleType.fromRaw(captain.vehicleType) }
    val isCarTaxi = captainVehicle == VehicleType.MINI_CAB
    var isLowSpeedEv by remember(existingKyc, captain.vehicleSubType) {
        mutableStateOf(
            captainVehicle == VehicleType.BIKE &&
                (existingKyc?.isLowSpeedEv ?: captain.isLowSpeedEv)
        )
    }
    val effectiveSubType = if (captainVehicle == VehicleType.BIKE && isLowSpeedEv) {
        VEHICLE_SUBTYPE_LOW_SPEED_EV
    } else {
        VEHICLE_SUBTYPE_STANDARD
    }
    val isPanRequired = isCarTaxi || isLowSpeedEv

    var captainFullName by rememberSaveable(captain.userId) {
        mutableStateOf(captain.name.ifBlank { existingKyc?.name.orEmpty() })
    }
    LaunchedEffect(captain.name, existingKyc?.name) {
        if (captainFullName.isBlank()) {
            val loadedName = captain.name.ifBlank { existingKyc?.name.orEmpty() }
            if (loadedName.isNotBlank()) {
                captainFullName = loadedName
            }
        }
    }
    var vehicleNumber by remember(existingKyc) { mutableStateOf(existingKyc?.vehicleNumber ?: captain.vehicleNumber) }
    var aadhaarNumber by remember(existingKyc) { mutableStateOf(existingKyc?.aadhaarNumber.orEmpty()) }
    var panNumber by remember(existingKyc) { mutableStateOf(existingKyc?.panNumber ?: captain.panNumber) }
    var dlNumber by remember(existingKyc) { mutableStateOf(existingKyc?.dlNumber.orEmpty()) }
    var chassisNumber by remember(existingKyc) { mutableStateOf(existingKyc?.chassisNumber ?: captain.chassisNumber) }

    var aadhaarFront by remember(existingKyc) { mutableStateOf(existingKyc?.aadhaarFrontBase64.orEmpty()) }
    var aadhaarBack by remember(existingKyc) { mutableStateOf(existingKyc?.aadhaarBackBase64.orEmpty()) }
    var panPhoto by remember(existingKyc) { mutableStateOf(existingKyc?.panPhotoBase64.orEmpty()) }
    var dlFront by remember(existingKyc) { mutableStateOf(existingKyc?.dlFrontBase64.orEmpty()) }
    var dlBack by remember(existingKyc) { mutableStateOf(existingKyc?.dlBackBase64.orEmpty()) }
    var rcPhoto by remember(existingKyc) { mutableStateOf(existingKyc?.rcPhotoBase64.orEmpty()) }
    var evPurchaseBill by remember(existingKyc) { mutableStateOf(existingKyc?.evPurchaseBillBase64.orEmpty()) }
    var captainWithEvPhoto by remember(existingKyc) { mutableStateOf(existingKyc?.captainWithEvPhotoBase64.orEmpty()) }
    var selfie by remember(existingKyc) { mutableStateOf(existingKyc?.selfieBase64.orEmpty()) }

    var activeSlot by remember { mutableStateOf("") }
    var activeCameraSlot by remember { mutableStateOf("selfie") }
    var showLiveSelfieDialog by remember { mutableStateOf(false) }
    var previewDialogData by remember { mutableStateOf<Pair<String, String>?>(null) }

    fun assignSlot(slot: String, b64: String) {
        when (slot) {
            "aadhaar_front" -> aadhaarFront = b64
            "aadhaar_back" -> aadhaarBack = b64
            "pan" -> panPhoto = b64
            "dl_front" -> dlFront = b64
            "dl_back" -> dlBack = b64
            "rc" -> rcPhoto = b64
            "ev_bill" -> evPurchaseBill = b64
            "captain_with_ev" -> captainWithEvPhoto = b64
            "selfie" -> selfie = b64
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && activeSlot.isNotBlank()) {
            val slot = activeSlot
            onCompressUri(context, uri) { b64 -> assignSlot(slot, b64) }
        }
    }

    val cameraUri = remember {
        val file = File(context.cacheDir, "kyc_live_capture.jpg")
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            val targetSlot = activeCameraSlot
            onCompressUri(context, cameraUri) { b64 -> assignSlot(targetSlot, b64) }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            takePictureLauncher.launch(cameraUri)
        }
    }

    fun launchPhotoPicker(slot: String) {
        activeSlot = slot
        photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    fun launchLiveCameraFor(slot: String) {
        activeCameraSlot = slot
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            takePictureLauncher.launch(cameraUri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val kycValidationError = validateCaptainKycSubmission(
        vehicleType = captain.vehicleType,
        vehicleSubType = effectiveSubType,
        vehicleNumber = vehicleNumber,
        aadhaarNumber = aadhaarNumber,
        panNumber = panNumber,
        dlNumber = dlNumber,
        chassisNumber = chassisNumber,
        aadhaarFront = aadhaarFront,
        aadhaarBack = aadhaarBack,
        panPhoto = panPhoto,
        dlFront = dlFront,
        dlBack = dlBack,
        rcPhoto = rcPhoto,
        evPurchaseBill = evPurchaseBill,
        captainWithEvPhoto = captainWithEvPhoto,
        selfie = selfie,
        captainName = captainFullName
    )
    val allReady = kycValidationError == null

    val strings = Sawari.com.ui.i18n.LocalSawariStrings.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back, tint = TextPrimary)
            }
            Column {
                Text(strings.captainKycTitle, style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                Text(
                    text = "${captainVehicle.localizedName(strings.language)}${if (isLowSpeedEv) strings.tr(" • Low-Speed EV", " • लो-स्पीड ईवी") else ""}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SawariEmerald
                )
            }
        }

        if (existingKyc?.status == KycStatus.REJECTED.wireValue && existingKyc.rejectionReason.isNotBlank()) {
            Sawari3DGlassCard(highlighted = true, accentColor = SawariCoral) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(strings.previousSubmissionRejected, style = MaterialTheme.typography.labelLarge, color = SawariCoral)
                    Text("${strings.adminRejectionReason} ${existingKyc.rejectionReason}", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                }
            }
        }

        // Low-Speed Electric Bike toggle (available when Captain signed up for Bike)
        if (captainVehicle == VehicleType.BIKE) {
            Sawari3DGlassCard(highlighted = isLowSpeedEv, accentColor = SawariEmerald) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { isLowSpeedEv = !isLowSpeedEv }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = isLowSpeedEv,
                        onCheckedChange = { isLowSpeedEv = it },
                        colors = CheckboxDefaults.colors(
                            checkedColor = SawariEmerald,
                            uncheckedColor = TextSecondary,
                            checkmarkColor = Color.White
                        ),
                        modifier = Modifier.testTag("kyc_low_speed_ev_checkbox")
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.lowSpeedEvTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.lowSpeedEvSubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isLowSpeedEv) SawariEmerald else TextSecondary
                        )
                    }
                }
            }
        }

        // Captain Full Name (Confirmed & saved to /kyc_requests and /captains)
        Sawari3DGlassCard(highlighted = captainFullName.trim().length >= 2, accentColor = SawariEmerald) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = strings.captainFullNameLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = captainFullName,
                    onValueChange = { captainFullName = it.take(80) },
                    label = { Text(strings.captainFullNameLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = sawariTextFieldColors(focusedBorderColor = SawariEmerald),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kyc_captain_name_input")
                )
            }
        }

        // 1. Aadhaar Card (Required for all Captains)
        Sawari3DGlassCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(strings.aadhaarCardRequired, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = aadhaarNumber,
                    onValueChange = { aadhaarNumber = it.filter { ch -> ch.isDigit() }.take(12) },
                    label = { Text(strings.aadhaarNumberLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = sawariTextFieldColors(focusedBorderColor = SawariAmberDark),
                    modifier = Modifier.fillMaxWidth().testTag("kyc_aadhaar_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KycDocUploadTile(
                        label = strings.aadhaarFront,
                        base64 = aadhaarFront,
                        onPick = { launchPhotoPicker("aadhaar_front") },
                        onPreview = { previewDialogData = strings.aadhaarFront to aadhaarFront },
                        modifier = Modifier.weight(1f)
                    )
                    KycDocUploadTile(
                        label = strings.aadhaarBack,
                        base64 = aadhaarBack,
                        onPick = { launchPhotoPicker("aadhaar_back") },
                        onPreview = { previewDialogData = strings.aadhaarBack to aadhaarBack },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 2. PAN Card (Required for Car/Taxi and Low-Speed EV; Optional for standard Bike/Auto/E-Rickshaw)
        Sawari3DGlassCard(highlighted = isPanRequired && panPhoto.isNotBlank(), accentColor = SawariEmerald) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (isPanRequired) strings.panCardRequired else strings.panCardOptional,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = panNumber,
                    onValueChange = { panNumber = it.uppercase().filter { ch -> ch.isLetterOrDigit() }.take(10) },
                    label = { Text(if (isPanRequired) strings.panNumberRequired else strings.panNumberOptional) },
                    placeholder = { Text("ABCDE1234F") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = sawariTextFieldColors(focusedBorderColor = SawariAmberDark),
                    modifier = Modifier.fillMaxWidth().testTag("kyc_pan_input")
                )
                KycDocUploadTile(
                    label = strings.panCardPhoto,
                    base64 = panPhoto,
                    onPick = { launchPhotoPicker("pan") },
                    onPreview = { previewDialogData = strings.panCardPhoto to panPhoto },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // 3. Low-Speed EV Required Proof (Purchase Bill / Chassis No. + Live Photo of Captain with EV Bike)
        if (isLowSpeedEv) {
            Sawari3DGlassCard(highlighted = true, accentColor = SawariEmerald) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = strings.lowSpeedEvVerificationTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = SawariEmerald,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = chassisNumber,
                        onValueChange = { chassisNumber = it.uppercase().take(32) },
                        label = { Text(strings.evChassisLabel) },
                        placeholder = { Text(strings.tr("e.g. EVCH2025XXXXX", "उदा. EVCH2025XXXXX")) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = sawariTextFieldColors(focusedBorderColor = SawariEmerald),
                        modifier = Modifier.fillMaxWidth().testTag("kyc_ev_chassis_input")
                    )
                    KycDocUploadTile(
                        label = strings.evPurchaseBillLabel,
                        base64 = evPurchaseBill,
                        onPick = { launchPhotoPicker("ev_bill") },
                        onPreview = { previewDialogData = strings.evPurchaseBillLabel to evPurchaseBill },
                        modifier = Modifier.fillMaxWidth()
                    )

                    HorizontalDivider(color = SubtleDivider)
                    Text(
                        text = strings.liveCaptainEvPhotoTitle,
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    if (captainWithEvPhoto.isNotBlank()) {
                        Base64ImageThumbnail(
                            base64 = captainWithEvPhoto,
                            contentDescription = strings.liveCaptainEvPhotoTitle,
                            onClick = { previewDialogData = strings.liveCaptainEvPhotoTitle to captainWithEvPhoto },
                            modifier = Modifier.fillMaxWidth().height(145.dp)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { launchLiveCameraFor("captain_with_ev") },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SawariEmerald,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            ),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("kyc_captain_ev_camera_button")
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.captureWithEv)
                        }
                        OutlinedButton(
                            onClick = { launchPhotoPicker("captain_with_ev") },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("kyc_captain_ev_picker_button")
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.uploadAction, color = TextPrimary)
                        }
                    }
                }
            }
        }

        // 4. Driving License (Optional for Low-Speed EV)
        Sawari3DGlassCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (isLowSpeedEv) strings.dlOptional else strings.dlRequired,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isLowSpeedEv) TextSecondary else TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = dlNumber,
                    onValueChange = { dlNumber = it.uppercase().take(24) },
                    label = { Text(if (isLowSpeedEv) strings.dlOptional else strings.dlNumberLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = sawariTextFieldColors(focusedBorderColor = SawariAmberDark),
                    modifier = Modifier.fillMaxWidth().testTag("kyc_dl_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KycDocUploadTile(
                        label = if (isLowSpeedEv) strings.tr("DL Front (Opt.)", "डीएल फ्रंट (वैक.)") else strings.tr("DL Front", "डीएल फ्रंट"),
                        base64 = dlFront,
                        onPick = { launchPhotoPicker("dl_front") },
                        onPreview = { previewDialogData = strings.tr("DL Front", "डीएल फ्रंट") to dlFront },
                        modifier = Modifier.weight(1f)
                    )
                    KycDocUploadTile(
                        label = if (isLowSpeedEv) strings.tr("DL Back (Opt.)", "डीएल बैक (वैक.)") else strings.tr("DL Back", "डीएल बैक"),
                        base64 = dlBack,
                        onPick = { launchPhotoPicker("dl_back") },
                        onPreview = { previewDialogData = strings.tr("DL Back", "डीएल बैक") to dlBack },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 5. Vehicle Registration / Number Plate (Optional for Low-Speed EV)
        Sawari3DGlassCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (isLowSpeedEv) strings.rcOptional else strings.rcRequired,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isLowSpeedEv) TextSecondary else TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = vehicleNumber,
                    onValueChange = { vehicleNumber = it.uppercase().take(20) },
                    label = { Text(if (isLowSpeedEv) strings.rcOptional else strings.rcNumberLabel) },
                    placeholder = { Text(if (isLowSpeedEv) "" else "UP20AB1234") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = sawariTextFieldColors(focusedBorderColor = SawariAmberDark),
                    modifier = Modifier.fillMaxWidth().testTag("kyc_rc_input")
                )
                KycDocUploadTile(
                    label = if (isLowSpeedEv) strings.tr("RC Photo (Opt.)", "RC फ़ोटो (वैक.)") else strings.tr("RC Photo", "RC फ़ोटो"),
                    base64 = rcPhoto,
                    onPick = { launchPhotoPicker("rc") },
                    onPreview = { previewDialogData = strings.tr("RC Photo", "RC फ़ोटो") to rcPhoto },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // 6. Captain Live Selfie (Required — used for daily On-Duty Face Verification)
        Sawari3DGlassCard(highlighted = selfie.isNotBlank(), accentColor = SawariEmerald) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(strings.liveSelfieRequired, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                Text(
                    text = strings.liveSelfieHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                if (selfie.isNotBlank()) {
                    Base64ImageThumbnail(
                        base64 = selfie,
                        contentDescription = strings.liveSelfieRequired,
                        onClick = { previewDialogData = strings.liveSelfieRequired to selfie },
                        modifier = Modifier.fillMaxWidth().height(150.dp)
                    )
                }
                Button(
                    onClick = { showLiveSelfieDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = SawariAmber, contentColor = OnAmberText),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("kyc_selfie_camera_button")
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = strings.cameraSelfie,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        if (kycValidationError != null) {
            Text(
                text = kycValidationError,
                style = MaterialTheme.typography.labelMedium,
                color = SawariCoral,
                fontWeight = FontWeight.Medium
            )
        }

        Button(
            onClick = {
                onSubmitKyc(
                    captainFullName.trim(),
                    effectiveSubType,
                    vehicleNumber,
                    aadhaarNumber,
                    panNumber,
                    dlNumber,
                    chassisNumber,
                    aadhaarFront,
                    aadhaarBack,
                    panPhoto,
                    dlFront,
                    dlBack,
                    rcPhoto,
                    evPurchaseBill,
                    captainWithEvPhoto,
                    selfie
                )
            },
            enabled = allReady && !isBusy,
            modifier = Modifier.fillMaxWidth().height(56.dp).testTag("kyc_submit_button"),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = SawariEmerald,
                contentColor = MaterialTheme.colorScheme.onSecondary
            )
        ) {
            if (isBusy) CircularProgressIndicator(
                Modifier.size(22.dp),
                color = MaterialTheme.colorScheme.onSecondary
            )
            else Text(strings.submitKycButton, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }

    previewDialogData?.let { (title, b64) ->
        FullScreenBase64ViewerDialog(title = title, base64 = b64, onDismiss = { previewDialogData = null })
    }

    if (showLiveSelfieDialog) {
        CaptainLiveSelfieCaptureDialog(
            captainName = captainFullName.trim().ifBlank { captain.name.ifBlank { strings.tr("Captain", "कैप्टन") } },
            onSelfieCaptured = { b64 ->
                selfie = b64
                showLiveSelfieDialog = false
            },
            onDismiss = { showLiveSelfieDialog = false }
        )
    }
}

@Composable
private fun KycDocUploadTile(
    label: String,
    base64: String,
    onPick: () -> Unit,
    onPreview: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = Sawari.com.ui.i18n.LocalSawariStrings.current
    Surface(
        onClick = if (base64.isBlank()) onPick else onPreview,
        shape = RoundedCornerShape(14.dp),
        color = ElevatedCard,
        border = BorderStroke(1.dp, if (base64.isNotBlank()) SawariEmerald else GlassBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (base64.isNotBlank()) {
                Base64ImageThumbnail(
                    base64 = base64,
                    contentDescription = label,
                    modifier = Modifier.fillMaxWidth().height(76.dp)
                )
                Text(
                    text = "$label (${(base64.length * 3 / 4) / 1024} KB)",
                    style = MaterialTheme.typography.labelSmall,
                    color = SawariEmerald
                )
                OutlinedButton(
                    onClick = onPick,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(strings.replaceAction, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                }
            } else {
                Icon(Icons.Rounded.PhotoLibrary, contentDescription = label, tint = SawariAmber, modifier = Modifier.size(28.dp))
                Text(label, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                Text(strings.tapToUpload, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
        }
    }
}

@Composable
fun CaptainKycStatusScreen(
    captain: SawariCaptain,
    kycRequest: KycRequest?,
    onReuploadDocuments: () -> Unit,
    onLoginToDashboard: () -> Unit,
    onLogout: () -> Unit,
    onBack: () -> Unit,
    isLocked: Boolean = false
) {
    BackHandler(onBack = onBack)
    val strings = Sawari.com.ui.i18n.LocalSawariStrings.current

    val primaryStatus = KycStatus.fromRaw(kycRequest?.status ?: captain.kycStatus)
    val kycSummary = remember(captain, kycRequest) {
        Sawari.com.model.resolveCaptainKycUiSummary(captain = captain, kycRequest = kycRequest)
    }
    val rejectionReason = kycSummary.adminReason.ifBlank {
        kycRequest?.rejectionReason?.ifBlank { captain.rejectionReason } ?: captain.rejectionReason
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!isLocked) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back, tint = TextPrimary)
                    }
                }
                Text(strings.applicationStatusTitle, style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
            }
            IconButton(onClick = onLogout) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = strings.logout, tint = SawariCoral)
            }
        }

        when {
            primaryStatus == KycStatus.NOT_SUBMITTED && !kycSummary.showReUploadButton -> {
                Button(onClick = onReuploadDocuments, modifier = Modifier.fillMaxWidth()) {
                    Text(strings.startKycVerification)
                }
            }

            kycSummary.status == Sawari.com.model.CaptainKycUiStatus.VERIFIED -> {
                Sawari3DGlassCard(highlighted = true, accentColor = SawariEmerald) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Icon(Icons.Rounded.Verified, contentDescription = null, tint = SawariEmerald, modifier = Modifier.size(56.dp))
                        Text(
                            text = strings.kycApprovedTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            color = SawariEmerald,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${strings.welcomeBackCaptain}, ${captain.name}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Button(
                            onClick = onLoginToDashboard,
                            modifier = Modifier.fillMaxWidth().height(54.dp).testTag("login_captain_dashboard_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SawariEmerald,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            ),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text(strings.loginToCaptainDashboard, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            kycSummary.showReUploadButton -> {
                Sawari3DGlassCard(highlighted = true, accentColor = SawariCoral) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.Cancel, contentDescription = null, tint = SawariCoral, modifier = Modifier.size(48.dp))
                        Text(
                            text = if (kycSummary.status == Sawari.com.model.CaptainKycUiStatus.RE_KYC_REQUESTED) {
                                strings.tr("Admin Requested KYC Documents", "एडमिन ने KYC दस्तावेज़ माँगे हैं")
                            } else {
                                strings.kycRejectedTitle
                            },
                            style = MaterialTheme.typography.headlineSmall,
                            color = SawariCoral,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SawariCoral.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, SawariCoral.copy(alpha = 0.45f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(strings.adminRejectionReason, style = MaterialTheme.typography.labelMedium, color = SawariCoral)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = rejectionReason.ifBlank {
                                        strings.tr("Document verification unsuccessful.", "दस्तावेज़ सत्यापन असफल रहा।")
                                    },
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = TextPrimary
                                )
                            }
                        }
                        if (kycSummary.requestedDocs.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = strings.tr("Requested Document(s) to Re-upload:", "दोबारा अपलोड के लिए माँगे गए दस्तावेज़:"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextSecondary,
                                    fontWeight = FontWeight.Bold
                                )
                                kycSummary.requestedDocs.forEach { doc ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = SawariCoralSurface,
                                        border = BorderStroke(1.dp, SawariCoral.copy(alpha = 0.4f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "• ${doc.knownType?.localizedTitle(strings.language) ?: doc.displayTitle}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Button(
                            onClick = onReuploadDocuments,
                            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("reupload_kyc_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = SawariAmber, contentColor = OnAmberText),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(strings.reuploadDocuments, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            else -> {
                Sawari3DGlassCard(
                    highlighted = true,
                    accentColor = SawariAmber,
                    modifier = Modifier.testTag("captain_kyc_pending_lock_screen")
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.HourglassTop, contentDescription = null, tint = SawariAmber, modifier = Modifier.size(52.dp))
                        Text(
                            text = strings.kycPendingTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = SawariAmberBright,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = strings.kycPendingDesc,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = SawariAmber)
                    }
                }
            }
        }
    }
}

@Composable
fun CaptainDashboardScreen(
    captain: SawariCaptain,
    onlineCaptains: List<ActiveCaptain>,
    openDispatchRequests: List<DispatchRequest>,
    captainRides: List<SawariRide>,
    activeRideRoutePoints: List<GeoPoint>,
    globalFreePassCampaign: GlobalFreePassCampaign,
    rideChallenge: RideChallenge,
    fareSettings: FareSettings,
    operationsSettings: Sawari.com.model.OperationsSettings = Sawari.com.model.OperationsSettings(),
    referralSettings: Sawari.com.model.ReferralSettings = Sawari.com.model.ReferralSettings(),
    bannerAds: List<BannerAd> = emptyList(),
    activeRideMessages: List<RideChatMessage>,
    completedRideBill: RideCompletionOutcome?,
    unreadSupportCount: Int = 0,
    unseenChallengesCount: Int = 0,
    activeChallengesCount: Int = 0,
    joinedChallengesCount: Int = 0,
    language: Sawari.com.ui.i18n.SawariLanguage = Sawari.com.ui.i18n.SawariLanguage.ENGLISH,
    onToggleLanguage: () -> Unit = {},
    activeAppTheme: Sawari.com.model.SawariAppTheme = Sawari.com.model.SawariAppTheme.STANDARD_LIGHT,
    adminDefaultTheme: Sawari.com.model.SawariAppTheme = Sawari.com.model.SawariAppTheme.STANDARD_LIGHT,
    localThemeOverride: Sawari.com.model.SawariAppTheme? = null,
    onSelectLocalTheme: (Sawari.com.model.SawariAppTheme) -> Unit = {},
    onResetThemeToAdminDefault: () -> Unit = {},
    isSatellite: Boolean,
    isBusy: Boolean,
    onToggleSatellite: () -> Unit,
    onToggleOnline: (Boolean) -> Unit,
    onOnDutySelfieVerificationResult: (FaceVerificationResult) -> Unit = {},
    onAcceptDispatch: (DispatchRequest) -> Unit,
    onRejectDispatch: (String) -> Unit,
    onArrivedAtPickup: (SawariRide) -> Unit,
    onVerifyOtpAndStart: (SawariRide, String, (Result<Long>) -> Unit) -> Unit,
    onCancelRideWithReason: (String, String) -> Unit,
    onSendChatMessage: (String, String) -> Unit,
    onReachedDropLocation: (String) -> Unit,
    onProceedToPayment: (String) -> Unit,
    onCollectAmount: (String) -> Unit,
    onRequestOnlineRazorpayPayment: (String, Long, (String?) -> Unit) -> Unit = { _, _, cb -> cb(null) },
    onSubmitPassengerRating: (String, Long, Boolean) -> Unit,
    onEmergencyEndRide: (String, String) -> Unit = { _, _ -> },
    onDismissCompletedRideBill: () -> Unit,
    onUpdateGps: (Double, Double) -> Unit,
    onUpdateLiveGpsWithBearing: ((Double, Double, Double?) -> Unit)? = null,
    onOpenAnalytics: () -> Unit = {},
    onOpenDutyPass: () -> Unit,
    onOpenPromoWallet: () -> Unit,
    onOpenReferral: () -> Unit = {},
    onOpenAllChallenges: () -> Unit = {},
    onOpenMyChallenges: () -> Unit = {},
    onOpenSupport: (SawariRide?) -> Unit = {},
    onTriggerSafetyAlert: (SawariRide, String, String, Double, Double) -> Unit = { _, _, _, _, _ -> },
    activeTab: CaptainMainTab = CaptainMainTab.HOME,
    onSelectTab: (CaptainMainTab) -> Unit = {},
    dutyPassPlans: List<DutyPassPlan> = emptyList(),
    captainWalletTransactions: List<PromoTransaction> = emptyList(),
    captainTopUpRequests: List<WalletTopUpRequest> = emptyList(),
    captainNotifications: List<UserNotificationItem> = emptyList(),
    onCompressUri: (Context, Uri, (String) -> Unit) -> Unit = { _, _, _ -> },
    onPayWalletTopUpWithRazorpay: (Long, () -> Unit) -> Unit = { _, _ -> },
    onBuyDutyPassFromWallet: (DutyPassPlan) -> Unit = {},
    onRequestPayout: (String, Long, () -> Unit) -> Unit = { _, _, _ -> },
    onShowMessage: (String) -> Unit = {},
    onMarkNotificationRead: (String) -> Unit = {},
    onDismissNotification: (String) -> Unit = {},
    spinAndWinEnabled: Boolean = false,
    captainSpinState: UserSpinState = UserSpinState(),
    onOpenSpinAndWin: () -> Unit = {},
    adMobSettings: AdMobInterfaceSettings? = null,
    historyNativeAd: NativeAd? = null,
    featureConfig: SawariFeatureConfig = SawariFeatureConfig(),
    captainDailyGoalInr: Long? = null,
    openScheduledCount: Int = 0,
    openParcelCount: Int = 0,
    openRentalCount: Int = 0,
    captainParcels: List<ParcelDeliveryOrder> = emptyList(),
    captainParcelHistory: List<ParcelDeliveryOrder> = emptyList(),
    activeOrderLock: Sawari.com.model.CaptainActiveOrderLock? = null,
    batteryState: Sawari.com.model.CaptainBatteryState = Sawari.com.model.CaptainBatteryState(),
    onResumeActiveOrder: () -> Unit = {},
    onAcceptParcel: (ParcelDeliveryOrder) -> Unit = {},
    onRejectParcel: (String) -> Unit = {},
    onSaveDailyGoal: (Long) -> Unit = {},
    onOpenServiceOrders: () -> Unit = {},
    onOpenParcelOrders: () -> Unit = onOpenServiceOrders,
    allRideChallenges: List<RideChallenge> = emptyList(),
    joinedChallenges: List<Sawari.com.model.CaptainChallengeProgress> = emptyList(),
    onAcceptChallenge: (RideChallenge) -> Unit = {},
    kycRequest: KycRequest? = null,
    onOpenKycCenter: () -> Unit = {},
    captainReferrals: List<Sawari.com.model.ReferralRecord> = emptyList(),
    appSettings: Sawari.com.model.AppSettings = Sawari.com.model.AppSettings(),
    deletionRequest: Sawari.com.model.AccountDeletionRequest? = null,
    onSubmitDeleteAccountRequest: (String, String, String, () -> Unit) -> Unit = { _, _, _, _ -> },
    onCancelDeleteAccountRequest: (() -> Unit) -> Unit = {},
    onLogout: () -> Unit,
    onBack: () -> Unit
) {
    val capStrings = Sawari.com.ui.i18n.LocalSawariStrings.current
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val drawerScope = rememberCoroutineScope()
    var showNotificationSidebar by remember { mutableStateOf(false) }
    var showThemeStudioDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var showAppVersionDialog by remember { mutableStateOf(false) }
    var locallyReadNotifIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    val unreadNotificationCount = remember(captainNotifications, locallyReadNotifIds) {
        captainNotifications.count { !it.isRead && it.id !in locallyReadNotifIds }
    }

    LaunchedEffect(showNotificationSidebar, captainNotifications) {
        if (showNotificationSidebar) {
            val unreadItems = captainNotifications.filter { !it.isRead && it.id !in locallyReadNotifIds }
            if (unreadItems.isNotEmpty()) {
                locallyReadNotifIds = locallyReadNotifIds + unreadItems.map { it.id }
                unreadItems.forEach { onMarkNotificationRead(it.id) }
            }
        }
    }

    BackHandler {
        if (showNotificationSidebar) {
            showNotificationSidebar = false
        } else if (captainRides.any { it.isRideInProgress() } || activeOrderLock != null) {
            onShowMessage(capStrings.tr("Please complete your active order first.", "कृपया पहले अपना सक्रिय ऑर्डर पूरा करें।"))
        } else if (drawerState.isOpen) {
            drawerScope.launch { drawerState.close() }
        } else if (activeTab != CaptainMainTab.HOME) {
            onSelectTab(CaptainMainTab.HOME)
        } else {
            onBack()
        }
    }
    SupportUnreadChimeEffect(unreadCount = unreadSupportCount)

    val context = LocalContext.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val isCampaignActive = globalFreePassCampaign.isCurrentlyActive(nowMillis)
    val isPassPausedByAdmin = captain.dutyPassPaused
    val hasValidPass = captain.hasValidDutyPass(nowMillis)
    val canGoOnline = captain.canGoOnline(nowMillis, isCampaignActive)
    val passRemainingText = remember(captain.dutyPassExpiresAt, captain.dutyPassPaused, captain.dutyPassRemainingMs, nowMillis, capStrings.language) {
        val diff = captain.effectiveDutyPassRemainingMs(nowMillis)
        if (diff <= 0L) capStrings.tr("No Active Duty Pass", "कोई सक्रिय ड्यूटी पास नहीं")
        else {
            val days = diff / 86_400_000L
            val hrs = (diff % 86_400_000L) / 3_600_000L
            val mins = (diff % 3_600_000L) / 60_000L
            if (captain.dutyPassPaused) {
                capStrings.tr("${days}d ${hrs}h ${mins}m saved", "${days}दि ${hrs}घं ${mins}मि सुरक्षित")
            } else {
                capStrings.tr("${days}d ${hrs}h ${mins}m remaining", "${days}दि ${hrs}घं ${mins}मि शेष")
            }
        }
    }

    val activeRide = remember(captainRides) {
        captainRides.firstOrNull { it.isRideInProgress() }
    }

    val activeParcel = remember(captainParcels, captain.userId) {
        captainParcels.firstOrNull { order ->
            order.captainUid == captain.userId &&
                (order.status == ServiceBookingStatus.ACCEPTED.wireValue ||
                    order.status == ServiceBookingStatus.PICKED_UP.wireValue)
        }
    }

    val hasAnyActiveOrder = activeRide != null || activeParcel != null || activeOrderLock != null
    val canReceiveIncomingAlerts = captain.onlineActive &&
        canGoOnline &&
        !hasAnyActiveOrder &&
        completedRideBill == null &&
        batteryState.canReceiveNewOrders

    var stayInLocalOnly by remember { mutableStateOf(false) }
    var goToDestination by remember { mutableStateOf<BijnorLocation?>(null) }
    var showGoToPickerDialog by remember { mutableStateOf(false) }
    var showOrdersMapView by remember { mutableStateOf(false) }
    var selectedQueueDispatchId by remember { mutableStateOf<String?>(null) }
    val orderFirstSeenAtMs = remember { mutableStateMapOf<String, Long>() }
    var queueTickerMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val eligibleDispatchQueue = remember(
        openDispatchRequests,
        captain,
        canReceiveIncomingAlerts,
        operationsSettings.effectiveDispatchRadiusKm,
        stayInLocalOnly,
        goToDestination
    ) {
        if (!canReceiveIncomingAlerts) emptyList()
        else Sawari.com.model.filterCaptainDispatchesWithGoToStayIn(
            requests = openDispatchRequests,
            captain = captain,
            configuredRadiusKm = operationsSettings.effectiveDispatchRadiusKm,
            stayInLocalOnly = stayInLocalOnly,
            goToTarget = goToDestination
        )
    }

    LaunchedEffect(eligibleDispatchQueue) {
        val now = System.currentTimeMillis()
        val activeIds = eligibleDispatchQueue.map { it.first.id }.toSet()
        eligibleDispatchQueue.forEach { (req, _) ->
            if (!orderFirstSeenAtMs.containsKey(req.id)) {
                orderFirstSeenAtMs[req.id] = now
            }
        }
        val staleIds = orderFirstSeenAtMs.keys.filter { it !in activeIds }
        staleIds.forEach { orderFirstSeenAtMs.remove(it) }
        if (selectedQueueDispatchId == null || selectedQueueDispatchId !in activeIds) {
            selectedQueueDispatchId = eligibleDispatchQueue.firstOrNull()?.first?.id
        }
        queueTickerMs = now
    }

    val incomingDispatchEntry = remember(eligibleDispatchQueue, selectedQueueDispatchId) {
        eligibleDispatchQueue.firstOrNull { it.first.id == selectedQueueDispatchId }
            ?: eligibleDispatchQueue.firstOrNull()
    }
    val incomingDispatch = incomingDispatchEntry?.first

    val matchingOpenParcels = remember(captainParcels, captain, featureConfig.parcelDeliveryEnabled) {
        if (!featureConfig.parcelDeliveryEnabled) emptyList()
        else Sawari.com.model.filterIncomingParcelsForCaptain(captainParcels, captain)
    }
    val incomingParcel = remember(matchingOpenParcels, canReceiveIncomingAlerts, incomingDispatch) {
        if (!canReceiveIncomingAlerts || incomingDispatch != null) null
        else matchingOpenParcels.firstOrNull()
    }

    val hasQueuedOrders = eligibleDispatchQueue.isNotEmpty()
    LaunchedEffect(hasQueuedOrders) {
        if (hasQueuedOrders) {
            while (true) {
                val now = System.currentTimeMillis()
                queueTickerMs = now
                val expiredIds = eligibleDispatchQueue
                    .map { it.first.id }
                    .filter { id ->
                        val seenAt = orderFirstSeenAtMs[id] ?: now
                        now - seenAt >= CAPTAIN_ORDER_TIMEOUT_MS
                    }
                if (expiredIds.isNotEmpty()) {
                    expiredIds.forEach { id ->
                        orderFirstSeenAtMs.remove(id)
                        onRejectDispatch(id)
                    }
                }
                delay(250L)
            }
        } else if (incomingParcel == null) {
            Sawari.com.notifications.RideAlertSoundController.stopAlert(context)
        }
    }

    var incomingParcelCountdown by remember(incomingParcel?.id) { mutableIntStateOf(30) }
    LaunchedEffect(incomingParcel?.id) {
        if (incomingParcel != null) {
            incomingParcelCountdown = 30
            while (incomingParcelCountdown > 0) {
                delay(1000L)
                incomingParcelCountdown -= 1
            }
            Sawari.com.notifications.RideAlertSoundController.stopAlert(context)
            onRejectParcel(incomingParcel.id)
        } else if (incomingDispatch == null) {
            Sawari.com.notifications.RideAlertSoundController.stopAlert(context)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            Sawari.com.notifications.RideAlertSoundController.stopAlert(context)
        }
    }

    var canUseFullScreenAlerts by remember {
        mutableStateOf(Sawari.com.notifications.SawariNotificationHelper.canUseFullScreenIntent(context))
    }
    LaunchedEffect(nowMillis) {
        canUseFullScreenAlerts = Sawari.com.notifications.SawariNotificationHelper.canUseFullScreenIntent(context)
    }

    var showOtpModal by remember { mutableStateOf(false) }
    var otpInput by remember { mutableStateOf("") }
    var otpErrorMessage by remember { mutableStateOf<String?>(null) }
    var showSosDialog by remember { mutableStateOf(false) }
    var showOrderOptionsScreen by rememberSaveable(activeRide?.id) { mutableStateOf(false) }
    var showCustomerChatScreen by rememberSaveable(activeRide?.id) { mutableStateOf(false) }
    var showCancelDialog by remember { mutableStateOf(false) }
    var showEmergencyEndDialog by remember { mutableStateOf(false) }
    var showPastRidesDialog by remember { mutableStateOf(false) }
    var showDutyPassRequiredDialog by remember { mutableStateOf(false) }
    var showDutyPassPausedDialog by remember { mutableStateOf(false) }
    var showNegativeWalletDialog by remember { mutableStateOf(false) }
    var showOnDutySelfieDialog by remember { mutableStateOf(false) }
    var showReachedDropConfirmDialog by remember { mutableStateOf(false) }
    var liveCaptainSpeedKmh by remember { mutableIntStateOf(0) }
    val captainPastRides = remember(captainRides) {
        captainRides.filter {
            it.status == RideStatus.COMPLETED.wireValue || it.status == RideStatus.CANCELLED.wireValue
        }.take(15)
    }
    val rideDateFmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        if (perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        ) {
            try {
                LocationServices.getFusedLocationProviderClient(context).lastLocation
                    .addOnSuccessListener { loc -> if (loc != null) onUpdateGps(loc.latitude, loc.longitude) }
            } catch (_: SecurityException) {}
        }
    }

    fun requestCaptainGps() {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (fine || coarse) {
            try {
                LocationServices.getFusedLocationProviderClient(context).lastLocation
                    .addOnSuccessListener { loc -> if (loc != null) onUpdateGps(loc.latitude, loc.longitude) }
            } catch (_: SecurityException) {}
        } else {
            locationPermissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
        }
    }

    // Continuously stream Captain's real live GPS + bearing while On-Duty or fulfilling an active ride/order
    val shouldTrackLiveGps = captain.onlineActive || activeRide != null || activeOrderLock != null
    LaunchedEffect(shouldTrackLiveGps, activeRide?.id) {
        if (!shouldTrackLiveGps) return@LaunchedEffect
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!fine && !coarse) return@LaunchedEffect

        val client = LocationServices.getFusedLocationProviderClient(context)
        var prevLat: Double? = captain.lat.takeIf { it != 0.0 && BijnorGeoFence.isInsideBijnorBounds(it, captain.lng) }
        var prevLng: Double? = captain.lng.takeIf { it != 0.0 && BijnorGeoFence.isInsideBijnorBounds(captain.lat, it) }
        var lastPushedAtMs = 0L

        fun pushLocationSample(loc: android.location.Location, forcePush: Boolean = false) {
            val nowMs = System.currentTimeMillis()
            val lat = loc.latitude
            val lng = loc.longitude
            if (lat == 0.0 && lng == 0.0) return
            liveCaptainSpeedKmh = if (loc.hasSpeed()) {
                (loc.speed * 3.6f).roundToInt().coerceAtLeast(0)
            } else {
                0
            }
            val pLat = prevLat
            val pLng = prevLng
            val movedMeters = if (pLat != null && pLng != null) {
                BijnorGeoFence.calculateStraightDistanceMeters(pLat, pLng, lat, lng)
            } else {
                Double.MAX_VALUE
            }
            val bearingDeg = when {
                loc.hasBearing() && loc.bearing != 0f -> loc.bearing.toDouble()
                pLat != null && pLng != null && movedMeters >= 3.0 ->
                    BijnorGeoFence.calculateBearingDegrees(pLat, pLng, lat, lng)
                else -> null
            }
            if (forcePush || movedMeters >= 3.0 || (nowMs - lastPushedAtMs) >= 4000L) {
                prevLat = lat
                prevLng = lng
                lastPushedAtMs = nowMs
                if (onUpdateLiveGpsWithBearing != null) {
                    onUpdateLiveGpsWithBearing(lat, lng, bearingDeg)
                } else {
                    onUpdateGps(lat, lng)
                }
            }
        }

        // Immediate initial position kick-off
        try {
            val tokenSource = CancellationTokenSource()
            client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, tokenSource.token)
                .addOnSuccessListener { loc ->
                    if (loc != null) {
                        pushLocationSample(loc, forcePush = true)
                    } else {
                        runCatching {
                            client.lastLocation.addOnSuccessListener { fallbackLoc ->
                                if (fallbackLoc != null) pushLocationSample(fallbackLoc, forcePush = true)
                            }
                        }
                    }
                }
        } catch (_: SecurityException) {}

        val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 2000L)
            .setMinUpdateIntervalMillis(1200L)
            .setMinUpdateDistanceMeters(3f)
            .build()
        val locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                pushLocationSample(loc)
            }
        }

        try {
            client.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper())
            awaitCancellation()
        } catch (_: SecurityException) {
        } finally {
            runCatching { client.removeLocationUpdates(locationCallback) }
        }
    }

    LaunchedEffect(Unit) {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (fine || coarse) {
            try {
                LocationServices.getFusedLocationProviderClient(context).lastLocation
                    .addOnSuccessListener { loc -> if (loc != null) onUpdateGps(loc.latitude, loc.longitude) }
            } catch (_: SecurityException) {}
        }
    }

    fun handleDutyToggleRequest(wantOnline: Boolean) {
        if (!wantOnline) {
            onToggleOnline(false)
        } else if (activeOrderLock != null) {
            onShowMessage(
                capStrings.tr(
                    "Complete your active ${activeOrderLock.kind.label} first before searching for new rides.",
                    "नई राइड खोजने से पहले अपना सक्रिय ${activeOrderLock.kind.localizedLabel(capStrings.language)} पूरा करें।"
                )
            )
        } else if (batteryState.isLowBatteryBlocked) {
            onShowMessage(
                capStrings.tr(
                    "Low battery (${batteryState.levelPercent}%). Please charge to ${Sawari.com.model.MIN_CAPTAIN_BATTERY_PERCENT_FOR_ORDERS}%+ or plug in a charger to go On-Duty.",
                    "कम बैटरी (${batteryState.levelPercent}%)। ऑन-ड्यूटी जाने के लिए कृपया ${Sawari.com.model.MIN_CAPTAIN_BATTERY_PERCENT_FOR_ORDERS}%+ चार्ज करें या चार्जर लगाएँ।"
                )
            )
        } else if (captain.isBelowNegativeWalletLimit(operationsSettings.effectiveMaxNegativeLimitInr)) {
            showNegativeWalletDialog = true
        } else if (isPassPausedByAdmin) {
            showDutyPassPausedDialog = true
        } else if (canGoOnline) {
            if (!featureConfig.onDutySelfieEnabled || captain.isDemoAccount) {
                onToggleOnline(true)
            } else {
                val effectiveKycSelfie = captain.selfieBase64.ifBlank { kycRequest?.selfieBase64.orEmpty() }
                if (effectiveKycSelfie.isBlank()) {
                    onShowMessage(
                        capStrings.tr(
                            "Registered KYC selfie not found. Please upload your live selfie in KYC Center before going On-Duty.",
                            "पंजीकृत KYC सेल्फी नहीं मिली। ऑन-ड्यूटी जाने से पहले कृपया KYC केंद्र में लाइव सेल्फी अपलोड करें।"
                        )
                    )
                } else {
                    showOnDutySelfieDialog = true
                }
            }
        } else {
            showDutyPassRequiredDialog = true
        }
    }

    fun openSearchRideAndTriggerSeeking() {
        if (activeOrderLock != null && activeOrderLock.kind != Sawari.com.model.CaptainActiveOrderKind.REGULAR_RIDE) {
            onShowMessage(
                capStrings.tr(
                    "Complete your active ${activeOrderLock.kind.label} first.",
                    "कृपया पहले अपना सक्रिय ${activeOrderLock.kind.localizedLabel(capStrings.language)} पूरा करें।"
                )
            )
            onResumeActiveOrder()
            return
        }
        onSelectTab(CaptainMainTab.SEARCH_RIDE)
        if (activeRide == null && activeOrderLock == null && !captain.onlineActive && !isBusy) {
            handleDutyToggleRequest(true)
        }
    }

    val nearbyMatchingDispatchesCount = remember(
        openDispatchRequests,
        captain,
        operationsSettings.effectiveDispatchRadiusKm
    ) {
        Sawari.com.model.filterAndRankDispatchesForCaptain(
            requests = openDispatchRequests,
            captain = captain,
            configuredRadiusKm = operationsSettings.effectiveDispatchRadiusKm
        ).size
    }

    val pickupRoutingService = remember { BijnorRoutingService() }
    var captainToPickupRoute by remember(activeRide?.id) { mutableStateOf<OsrmRouteResult?>(null) }
    var captainToDropRoute by remember(activeRide?.id) { mutableStateOf<OsrmRouteResult?>(null) }
    var showQuickMessagePrompt by rememberSaveable(activeRide?.id) { mutableStateOf(true) }
    var isInAppPickupNavigation by rememberSaveable(activeRide?.id) { mutableStateOf(false) }
    var isInAppDropNavigation by rememberSaveable(activeRide?.id) { mutableStateOf(false) }
    var showUseDropMapsPrompt by rememberSaveable(activeRide?.id) { mutableStateOf(false) }

    val captainLatBucket = kotlin.math.round(captain.lat * 1000.0).toLong()
    val captainLngBucket = kotlin.math.round(captain.lng * 1000.0).toLong()
    LaunchedEffect(activeRide?.id, activeRide?.status, activeRide?.arrivedAtPickupAt, captainLatBucket, captainLngBucket) {
        if (activeRide != null &&
            activeRide.status == RideStatus.ACCEPTED.wireValue &&
            activeRide.arrivedAtPickupAt <= 0L
        ) {
            captainToPickupRoute = pickupRoutingService.fetchRoute(
                pickupLat = captain.lat,
                pickupLng = captain.lng,
                dropLat = activeRide.pickupLat,
                dropLng = activeRide.pickupLng
            )
            captainToDropRoute = null
        } else if (activeRide != null && activeRide.status == RideStatus.ONGOING.wireValue) {
            captainToPickupRoute = null
            if (isInAppPickupNavigation) {
                isInAppPickupNavigation = false
            }
            captainToDropRoute = pickupRoutingService.fetchRoute(
                pickupLat = captain.lat,
                pickupLng = captain.lng,
                dropLat = activeRide.dropLat,
                dropLng = activeRide.dropLng
            )
        } else {
            captainToPickupRoute = null
            captainToDropRoute = null
            if (isInAppPickupNavigation) isInAppPickupNavigation = false
            if (isInAppDropNavigation) isInAppDropNavigation = false
        }
    }

    val localizedCaptainVehicle = VehicleType.fromRaw(captain.vehicleType).localizedName(capStrings.language)
    val captainDisplayName = captain.name.trim().ifBlank { capStrings.tr("Captain", "कैप्टन") }
    val captainVehicleLine = when {
        captain.isLowSpeedEv -> "$localizedCaptainVehicle • EV"
        captain.vehicleNumber.isNotBlank() -> "$localizedCaptainVehicle • ${captain.vehicleNumber.trim()}"
        else -> localizedCaptainVehicle
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = activeRide == null,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = CharcoalSurface,
                drawerContentColor = TextPrimary,
                modifier = Modifier
                    .fillMaxWidth(0.84f)
                    .widthIn(max = 300.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Captain Profile Header Card
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = SawariEmeraldSurface,
                        border = BorderStroke(1.5.dp, SawariEmerald.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Base64ImageThumbnail(
                                    base64 = captain.selfieBase64,
                                    contentDescription = capStrings.tr("Captain Avatar", "कैप्टन अवतार"),
                                    modifier = Modifier.size(52.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = captain.name.ifBlank { capStrings.tr("Captain", "कैप्टन") },
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.Verified,
                                            contentDescription = capStrings.tr("KYC Verified", "KYC सत्यापित"),
                                            tint = SawariEmerald,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Text(
                                        text = "+91 ${captain.phone}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TextSecondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = captainVehicleLine,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SawariAmberBright,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            val isNegativeWallet = captain.hasNegativeWalletBalance
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isNegativeWallet) SawariCoral.copy(alpha = 0.12f) else CharcoalSurface,
                                border = BorderStroke(
                                    1.dp,
                                    if (isNegativeWallet) SawariCoral else SawariEmerald.copy(alpha = 0.55f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                            Text(
                                                text = capStrings.tr("Main Wallet", "मुख्य वॉलेट"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isNegativeWallet) SawariCoral else TextSecondary,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                            Text(
                                                text = captain.formattedPromoWalletBalance,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = if (isNegativeWallet) SawariCoral else SawariEmeraldBright,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                        Column(
                                            horizontalAlignment = Alignment.End,
                                            verticalArrangement = Arrangement.spacedBy(1.dp)
                                        ) {
                                            Text(
                                                text = capStrings.tr("Bonus Wallet", "बोनस वॉलेट"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextSecondary,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                            Text(
                                                text = captain.formattedBonusWalletBalance,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = SawariAmberBright,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                        }

                    Spacer(Modifier.height(4.dp))

                    // Captain Analytics Dashboard (Circular Gauges + 3-Day Ride History)
                    NavigationDrawerItem(
                        selected = false,
                        onClick = {
                            drawerScope.launch { drawerState.close() }
                            onOpenAnalytics()
                        },
                        icon = { Icon(Icons.Rounded.History, contentDescription = null, tint = SawariEmerald) },
                        label = { Text(capStrings.earningsAndAnalytics, fontWeight = FontWeight.ExtraBold, color = TextPrimary) },
                        badge = {
                            Surface(shape = CircleShape, color = SawariEmeraldSurface) {
                                Text(
                                    text = capStrings.tr("3D", "3 दिन"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SawariEmerald,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        },
                        colors = NavigationDrawerItemDefaults.colors(
                            unselectedContainerColor = ElevatedCard
                        ),
                        modifier = Modifier.testTag("captain_drawer_analytics")
                    )

                    // Hindi / English Language Toggle inside Captain Drawer
                    NavigationDrawerItem(
                        selected = false,
                        onClick = {
                            onToggleLanguage()
                        },
                        icon = { Icon(Icons.Rounded.Campaign, contentDescription = null, tint = SawariBlue) },
                        label = {
                            Text(
                                text = "${capStrings.languageLabel}: ${language.fullLabel}",
                                fontWeight = FontWeight.ExtraBold,
                                color = TextPrimary
                            )
                        },
                        badge = {
                            Surface(shape = CircleShape, color = SawariAmberSurface) {
                                Text(
                                    text = if (language == Sawari.com.ui.i18n.SawariLanguage.ENGLISH) "हिन्दी" else "EN",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SawariAmberDark,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        },
                        colors = NavigationDrawerItemDefaults.colors(
                            unselectedContainerColor = ElevatedCard
                        ),
                        modifier = Modifier.testTag("captain_drawer_language_toggle")
                    )

                    // Per-device App Theme Studio inside Captain Drawer
                    NavigationDrawerItem(
                        selected = false,
                        onClick = {
                            drawerScope.launch { drawerState.close() }
                            showThemeStudioDialog = true
                        },
                        icon = { Icon(Icons.Rounded.Palette, contentDescription = null, tint = SawariAmberDark) },
                        label = {
                            Text(
                                text = if (language == Sawari.com.ui.i18n.SawariLanguage.HINDI) "ऐप थीम" else "App Theme",
                                fontWeight = FontWeight.ExtraBold,
                                color = TextPrimary
                            )
                        },
                        badge = {
                            Surface(
                                shape = CircleShape,
                                color = if (localThemeOverride == null) SawariEmeraldSurface else SawariAmberSurface
                            ) {
                                Text(
                                    text = if (localThemeOverride == null) {
                                        if (language == Sawari.com.ui.i18n.SawariLanguage.HINDI) "डिफ़ॉल्ट" else "DEFAULT"
                                    } else {
                                        activeAppTheme.badgeLabel
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (localThemeOverride == null) SawariEmeraldBright else SawariAmberDark,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        },
                        colors = NavigationDrawerItemDefaults.colors(
                            unselectedContainerColor = ElevatedCard
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("captain_drawer_theme_studio")
                    )

                    // Dedicated Challenges Sections inside Captain Drawer
                    NavigationDrawerItem(
                        selected = false,
                        onClick = {
                            drawerScope.launch { drawerState.close() }
                            onOpenAllChallenges()
                        },
                        icon = { Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = SawariAmberDark) },
                        label = { Text(capStrings.allChallengesTab, fontWeight = FontWeight.ExtraBold, color = TextPrimary) },
                        badge = {
                            if (unseenChallengesCount > 0) {
                                Surface(shape = CircleShape, color = SawariCoral) {
                                    Text(
                                        text = "$unseenChallengesCount",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            } else if (activeChallengesCount > 0) {
                                Surface(shape = CircleShape, color = SawariAmberSurface) {
                                    Text(
                                        text = "$activeChallengesCount",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SawariAmberBright,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        },
                        colors = NavigationDrawerItemDefaults.colors(unselectedContainerColor = SawariAmberSurface.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("captain_drawer_all_challenges")
                    )

                    HorizontalDivider(color = GlassBorder, modifier = Modifier.padding(vertical = 2.dp))

                    val drawerKycSummary = remember(captain, kycRequest) {
                        Sawari.com.model.resolveCaptainKycUiSummary(captain = captain, kycRequest = kycRequest)
                    }
                    val drawerKycAccent = when (drawerKycSummary.status) {
                        Sawari.com.model.CaptainKycUiStatus.VERIFIED -> SawariEmerald
                        Sawari.com.model.CaptainKycUiStatus.PENDING,
                        Sawari.com.model.CaptainKycUiStatus.RE_KYC_SUBMITTED -> SawariAmberDark
                        Sawari.com.model.CaptainKycUiStatus.RE_KYC_REQUESTED,
                        Sawari.com.model.CaptainKycUiStatus.REJECTED -> SawariCoral
                    }
                    val drawerKycSurface = when (drawerKycSummary.status) {
                        Sawari.com.model.CaptainKycUiStatus.VERIFIED -> SawariEmeraldSurface
                        Sawari.com.model.CaptainKycUiStatus.PENDING,
                        Sawari.com.model.CaptainKycUiStatus.RE_KYC_SUBMITTED -> SawariAmberSurface
                        Sawari.com.model.CaptainKycUiStatus.RE_KYC_REQUESTED,
                        Sawari.com.model.CaptainKycUiStatus.REJECTED -> SawariCoralSurface
                    }
                    val drawerKycBadge = when (drawerKycSummary.status) {
                        Sawari.com.model.CaptainKycUiStatus.VERIFIED -> capStrings.tr("Approved", "स्वीकृत")
                        Sawari.com.model.CaptainKycUiStatus.PENDING -> capStrings.tr("Pending", "लंबित")
                        Sawari.com.model.CaptainKycUiStatus.RE_KYC_REQUESTED -> capStrings.tr("Re-KYC Required", "Re-KYC आवश्यक")
                        Sawari.com.model.CaptainKycUiStatus.RE_KYC_SUBMITTED -> capStrings.tr("Pending Review", "समीक्षा बाकी")
                        Sawari.com.model.CaptainKycUiStatus.REJECTED -> capStrings.tr("Rejected", "अस्वीकृत")
                    }
                    NavigationDrawerItem(
                        selected = false,
                        onClick = {
                            drawerScope.launch { drawerState.close() }
                            onOpenKycCenter()
                        },
                        icon = { Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = drawerKycAccent) },
                        label = { Text(capStrings.tr("KYC & Documents", "KYC और दस्तावेज़"), fontWeight = FontWeight.ExtraBold, color = TextPrimary) },
                        badge = {
                            Surface(shape = CircleShape, color = drawerKycSurface) {
                                Text(
                                    text = drawerKycBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = drawerKycAccent,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        },
                        colors = NavigationDrawerItemDefaults.colors(
                            unselectedContainerColor = if (drawerKycSummary.showReUploadButton) {
                                SawariCoralSurface.copy(alpha = 0.65f)
                            } else {
                                ElevatedCard
                            }
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("captain_drawer_kyc_button")
                    )

                    NavigationDrawerItem(
                        selected = false,
                        onClick = {
                            drawerScope.launch { drawerState.close() }
                            onOpenDutyPass()
                        },
                        icon = { Icon(Icons.Rounded.Timer, contentDescription = null, tint = SawariAmberDark) },
                        label = { Text(capStrings.dutyPassAndPlans, fontWeight = FontWeight.Bold, color = TextPrimary) },
                        colors = NavigationDrawerItemDefaults.colors(unselectedContainerColor = ElevatedCard),
                        shape = RoundedCornerShape(14.dp)
                    )

                    if (referralSettings.captainReferralEnabled) {
                        NavigationDrawerItem(
                            selected = false,
                            onClick = {
                                drawerScope.launch { drawerState.close() }
                                onOpenReferral()
                            },
                            icon = { Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = SawariEmerald) },
                            label = { Text(capStrings.referAndEarnTitle, fontWeight = FontWeight.ExtraBold, color = TextPrimary) },
                            badge = {
                                if (referralSettings.effectiveCaptainRewardInr > 0L) {
                                    Surface(shape = CircleShape, color = SawariEmeraldSurface) {
                                        Text(
                                            text = "+₹${referralSettings.effectiveCaptainRewardInr}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SawariEmerald,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            },
                            colors = NavigationDrawerItemDefaults.colors(unselectedContainerColor = SawariEmeraldSurface.copy(alpha = 0.65f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("captain_drawer_refer_earn")
                        )
                    }

                    NavigationDrawerItem(
                        selected = false,
                        onClick = {
                            drawerScope.launch { drawerState.close() }
                            showPastRidesDialog = true
                        },
                        icon = { Icon(Icons.Rounded.History, contentDescription = null, tint = SawariBlue) },
                        label = { Text(capStrings.pastRidesLabel, fontWeight = FontWeight.Bold, color = TextPrimary) },
                        colors = NavigationDrawerItemDefaults.colors(unselectedContainerColor = ElevatedCard),
                        shape = RoundedCornerShape(14.dp)
                    )

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        NavigationDrawerItem(
                            selected = false,
                            onClick = {
                                drawerScope.launch { drawerState.close() }
                                Sawari.com.notifications.SawariNotificationHelper.openFullScreenIntentSettings(context)
                            },
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = if (canUseFullScreenAlerts) SawariEmerald else SawariAmberDark
                                )
                            },
                            label = {
                                Text(
                                    text = if (canUseFullScreenAlerts) capStrings.fullScreenAlertsOn else capStrings.enableFullScreenAlerts,
                                    fontWeight = FontWeight.Bold,
                                    color = if (canUseFullScreenAlerts) SawariEmeraldBright else SawariAmberBright
                                )
                            },
                            colors = NavigationDrawerItemDefaults.colors(unselectedContainerColor = ElevatedCard),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("captain_menu_fullscreen_alerts_item")
                        )
                    }

                    NavigationDrawerItem(
                        selected = false,
                        onClick = {
                            drawerScope.launch { drawerState.close() }
                            onOpenSupport(null)
                        },
                        icon = { Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = SawariAmberDark) },
                        label = { Text(capStrings.helpAndSupport, fontWeight = FontWeight.Bold, color = TextPrimary) },
                        badge = {
                            if (unreadSupportCount > 0) {
                                UnreadRedBadge(count = unreadSupportCount)
                            }
                        },
                        colors = NavigationDrawerItemDefaults.colors(unselectedContainerColor = ElevatedCard),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("captain_menu_support_item")
                    )

                    NavigationDrawerItem(
                        selected = false,
                        onClick = {
                            drawerScope.launch { drawerState.close() }
                            Sawari.com.ui.components.openSawariPrivacyPolicy(context)
                        },
                        icon = { Icon(Icons.Rounded.Policy, contentDescription = null, tint = SawariBlue) },
                        label = { Text(capStrings.privacyPolicy, fontWeight = FontWeight.Bold, color = TextPrimary) },
                        colors = NavigationDrawerItemDefaults.colors(unselectedContainerColor = ElevatedCard),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("captain_menu_privacy_policy_item")
                    )

                    val captainHasAppUpdate = remember(appSettings) {
                        appSettings.hasUpdateAvailable(Sawari.com.BuildConfig.VERSION_CODE, Sawari.com.BuildConfig.VERSION_NAME)
                    }
                    NavigationDrawerItem(
                        selected = false,
                        onClick = {
                            drawerScope.launch { drawerState.close() }
                            showAppVersionDialog = true
                        },
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = null,
                                tint = if (captainHasAppUpdate) SawariEmerald else TextSecondary
                            )
                        },
                        label = {
                            Text(
                                text = if (capStrings.language == Sawari.com.ui.i18n.SawariLanguage.HINDI) {
                                    "ऐप अपडेट (v${Sawari.com.BuildConfig.VERSION_NAME})"
                                } else {
                                    "App Update (v${Sawari.com.BuildConfig.VERSION_NAME})"
                                },
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                        },
                        badge = {
                            Surface(
                                shape = CircleShape,
                                color = if (captainHasAppUpdate) SawariAmberSurface else SawariEmeraldSurface
                            ) {
                                Text(
                                    text = if (captainHasAppUpdate) {
                                        if (capStrings.language == Sawari.com.ui.i18n.SawariLanguage.HINDI) "अपडेट" else "Update"
                                    } else {
                                        "v${Sawari.com.BuildConfig.VERSION_NAME}"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (captainHasAppUpdate) SawariAmberDark else SawariEmerald,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        },
                        colors = NavigationDrawerItemDefaults.colors(unselectedContainerColor = ElevatedCard),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("captain_menu_app_update_item")
                    )

                    if (activeRide == null) {
                        HorizontalDivider(color = GlassBorder, modifier = Modifier.padding(vertical = 4.dp))
                        val isDeletePending = deletionRequest?.status.equals("pending", ignoreCase = true)
                        NavigationDrawerItem(
                            selected = false,
                            onClick = {
                                drawerScope.launch { drawerState.close() }
                                showDeleteAccountDialog = true
                            },
                            icon = { Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = SawariCoral) },
                            label = {
                                Text(
                                    text = if (capStrings.language == Sawari.com.ui.i18n.SawariLanguage.HINDI) {
                                        "अकाउंट डिलीट करें"
                                    } else {
                                        "Delete Account"
                                    },
                                    fontWeight = FontWeight.Bold,
                                    color = SawariCoral
                                )
                            },
                            badge = {
                                if (isDeletePending) {
                                    Surface(shape = CircleShape, color = SawariAmberSurface) {
                                        Text(
                                            text = if (capStrings.language == Sawari.com.ui.i18n.SawariLanguage.HINDI) "पेंडिंग" else "Pending",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SawariAmberDark,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            },
                            colors = NavigationDrawerItemDefaults.colors(unselectedContainerColor = ElevatedCard),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("captain_delete_account_button")
                        )
                        NavigationDrawerItem(
                            selected = false,
                            onClick = {
                                drawerScope.launch { drawerState.close() }
                                onLogout()
                            },
                            icon = { Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = SawariCoral) },
                            label = { Text(capStrings.logout, fontWeight = FontWeight.ExtraBold, color = SawariCoral) },
                            colors = NavigationDrawerItemDefaults.colors(unselectedContainerColor = SawariCoralSurface),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("captain_logout_button")
                        )
                    }
                }
            }
        }
    ) {
    Box(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        if (activeRide == null) {
            // 4-TAB CAPTAIN DASHBOARD LAYOUT (Home | Search Ride | Wallet | Ride History)
            Column(modifier = Modifier.fillMaxSize()) {
                // 1. Pinned Top Header Bar (Drawer Menu + Captain Info + Challenge Bell + Duty Switch)
                Surface(
                    color = CharcoalSurface,
                    border = BorderStroke(1.dp, GlassBorder),
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .statusBarsPadding()
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box {
                                IconButton(
                                    onClick = { drawerScope.launch { drawerState.open() } },
                                    modifier = Modifier.testTag("captain_drawer_menu_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Menu,
                                        contentDescription = capStrings.tr("Open Captain Menu", "कैप्टन मेनू खोलें"),
                                        tint = TextPrimary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                if (unreadSupportCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(top = 8.dp, end = 8.dp)
                                            .size(9.dp)
                                            .background(SawariCoral, CircleShape)
                                    )
                                }
                            }
                            Spacer(Modifier.width(2.dp))
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    text = captainDisplayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = captainVehicleLine,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SawariAmberBright,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            NotificationBellTopButton(
                                unreadCount = unreadNotificationCount,
                                onClick = {
                                    val unreadItems = captainNotifications.filter { !it.isRead && it.id !in locallyReadNotifIds }
                                    if (unreadItems.isNotEmpty()) {
                                        locallyReadNotifIds = locallyReadNotifIds + unreadItems.map { it.id }
                                        unreadItems.forEach { onMarkNotificationRead(it.id) }
                                    }
                                    showNotificationSidebar = true
                                },
                                buttonTestTag = "captain_notification_bell_button",
                                badgeTestTag = "captain_notification_bell_badge"
                            )

                            Text(
                                text = if (captain.onlineActive) capStrings.dutyOnShort else capStrings.dutyOffShort,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (captain.onlineActive) SawariEmeraldBright else TextSecondary,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.testTag("captain_duty_status_label")
                            )
                            Switch(
                                checked = captain.onlineActive,
                                onCheckedChange = ::handleDutyToggleRequest,
                                enabled = !isBusy,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = SawariEmerald,
                                    uncheckedThumbColor = CharcoalSurface,
                                    uncheckedTrackColor = InputBorderColor
                                ),
                                modifier = Modifier.testTag("captain_online_switch")
                            )
                        }
                    }
                }

                if (activeOrderLock != null) {
                    Surface(
                        onClick = onResumeActiveOrder,
                        color = SawariAmberSurface,
                        border = BorderStroke(1.25.dp, SawariAmber.copy(alpha = 0.8f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("captain_active_order_resume_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = capStrings.tr("Active Order In Progress", "सक्रिय ऑर्डर प्रगति पर"),
                                tint = SawariAmberDark,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${activeOrderLock.kind.localizedLabel(capStrings.language)} • ${capStrings.tr("Complete First", "पहले पूरा करें")}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = capStrings.tr(
                                        "${activeOrderLock.routeSubtitle} (New orders locked until finished)",
                                        "${activeOrderLock.routeSubtitle} (पूरा होने तक नए ऑर्डर लॉक)"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = SawariEmerald
                            ) {
                                Text(
                                    text = capStrings.tr("Complete", "पूरा करें"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                if (batteryState.isLowBatteryBlocked) {
                    Surface(
                        color = SawariCoralSurface,
                        border = BorderStroke(1.25.dp, SawariCoral.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("captain_low_battery_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BatteryAlert,
                                contentDescription = capStrings.tr("Low Battery Protection", "कम बैटरी सुरक्षा"),
                                tint = SawariCoral,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    text = capStrings.tr(
                                        "Low Battery (${batteryState.levelPercent}%) — New Orders Paused",
                                        "कम बैटरी (${batteryState.levelPercent}%) — नए ऑर्डर रुके हुए हैं"
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = SawariCoral,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = capStrings.tr(
                                        "Minimum ${Sawari.com.model.MIN_CAPTAIN_BATTERY_PERCENT_FOR_ORDERS}% battery or charger needed to receive new bookings.",
                                        "नई बुकिंग पाने के लिए कम से कम ${Sawari.com.model.MIN_CAPTAIN_BATTERY_PERCENT_FOR_ORDERS}% बैटरी या चार्जर आवश्यक है।"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }

                // 2. Active 4-Tab Content Area (strictly constrained between Top Header & Bottom NavigationBar)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    when (activeTab) {
                        CaptainMainTab.HOME -> {
                            CaptainDashboardTabScreen(
                                captain = captain,
                                captainRides = captainRides,
                                activeRide = activeRide,
                                nearbyOpenRequestsCount = nearbyMatchingDispatchesCount,
                                globalFreePassCampaign = globalFreePassCampaign,
                                isCampaignActive = isCampaignActive,
                                isPassPausedByAdmin = isPassPausedByAdmin,
                                hasValidPass = hasValidPass,
                                canGoOnline = canGoOnline,
                                passRemainingText = passRemainingText,
                                canUseFullScreenAlerts = canUseFullScreenAlerts,
                                bannerAds = bannerAds,
                                notifications = captainNotifications,
                                unreadSupportCount = unreadSupportCount,
                                unseenChallengesCount = unseenChallengesCount,
                                activeChallengesCount = activeChallengesCount,
                                isBusy = isBusy,
                                onRefreshGps = ::requestCaptainGps,
                                onRequestToggleDuty = ::handleDutyToggleRequest,
                                onOpenSearchRide = ::openSearchRideAndTriggerSeeking,
                                onOpenWallet = { onSelectTab(CaptainMainTab.WALLET) },
                                onOpenDutyPass = onOpenDutyPass,
                                onOpenChallenges = onOpenAllChallenges,
                                onOpenSupport = { onOpenSupport(null) },
                                onMarkNotificationRead = onMarkNotificationRead,
                                onDismissNotification = onDismissNotification,
                                spinAndWinEnabled = spinAndWinEnabled,
                                freeSpinsRemaining = captainSpinState.effectiveFreeSpinsRemaining(nowMillis),
                                onOpenSpinAndWin = onOpenSpinAndWin,
                                adMobSettings = adMobSettings,
                                featureConfig = featureConfig,
                                openScheduledCount = openScheduledCount,
                                openParcelCount = openParcelCount,
                                openRentalCount = openRentalCount,
                                onOpenServiceOrders = onOpenServiceOrders,
                                allRideChallenges = allRideChallenges,
                                joinedChallenges = joinedChallenges,
                                nowMillis = nowMillis,
                                onAcceptChallenge = onAcceptChallenge,
                                kycRequest = kycRequest,
                                onOpenKycCenter = onOpenKycCenter,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        CaptainMainTab.SEARCH_RIDE -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(ObsidianBg)
                            ) {
                                CaptainOrderQueueHeaderBar(
                                    orderCount = eligibleDispatchQueue.size,
                                    isOnline = captain.onlineActive,
                                    isBusy = isBusy,
                                    stayInLocalOnly = stayInLocalOnly,
                                    goToDestination = goToDestination,
                                    onToggleDuty = { goOnline -> handleDutyToggleRequest(goOnline) },
                                    onToggleStayIn = { stayInLocalOnly = !stayInLocalOnly },
                                    onOpenGoToPicker = { showGoToPickerDialog = true },
                                    onClearGoTo = { goToDestination = null },
                                    showMapToggle = true,
                                    isMapViewVisible = showOrdersMapView,
                                    onToggleMapView = { showOrdersMapView = !showOrdersMapView }
                                )

                                if (eligibleDispatchQueue.isNotEmpty() && !showOrdersMapView) {
                                    CaptainIncomingOrderQueuePanel(
                                        eligibleDispatches = eligibleDispatchQueue,
                                        selectedDispatchId = selectedQueueDispatchId,
                                        onSelectDispatch = { id -> selectedQueueDispatchId = id },
                                        orderFirstSeenAtMs = orderFirstSeenAtMs,
                                        nowMillis = queueTickerMs,
                                        isBusy = isBusy,
                                        onAcceptDispatch = { req ->
                                            Sawari.com.notifications.RideAlertSoundController.stopAlert(context)
                                            onAcceptDispatch(req)
                                        },
                                        onRejectDispatch = { reqId ->
                                            Sawari.com.notifications.RideAlertSoundController.stopAlert(context)
                                            onRejectDispatch(reqId)
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f)
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f)
                                            .clipToBounds()
                                            .testTag("captain_constrained_map_container")
                                    ) {
                                        BijnorDistrictMapView(
                                            pickupLatLng = GeoPoint(captain.lat, captain.lng),
                                            dropLatLng = goToDestination?.let { GeoPoint(it.lat, it.lng) },
                                            routePoints = emptyList(),
                                            onlineCaptains = onlineCaptains,
                                            isSatellite = isSatellite,
                                            pinMode = PinSelectionMode.NONE,
                                            interactivePins = false,
                                            onToggleSatellite = onToggleSatellite,
                                            onPinMoved = { _, _ -> },
                                            onRequestGpsCenter = ::requestCaptainGps,
                                            controlsTopPadding = 6.dp,
                                            modifier = Modifier.fillMaxSize()
                                        )

                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = CharcoalSurface.copy(alpha = 0.94f),
                                            border = BorderStroke(
                                                1.dp,
                                                if (captain.onlineActive) SawariEmerald.copy(alpha = 0.5f) else GlassBorder
                                            ),
                                            shadowElevation = 6.dp,
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .padding(horizontal = 14.dp, vertical = 14.dp)
                                                .fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = when {
                                                            !captain.onlineActive -> capStrings.captainSeekingPausedTitle
                                                            eligibleDispatchQueue.isEmpty() && (stayInLocalOnly || goToDestination != null) ->
                                                                capStrings.tr("No orders matching filter", "फ़िल्टर से मेल खाते कोई ऑर्डर नहीं")
                                                            else -> capStrings.captainSeekingRidesTitle
                                                        },
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = if (captain.onlineActive) SawariEmeraldBright else TextPrimary,
                                                        fontWeight = FontWeight.ExtraBold
                                                    )
                                                    Text(
                                                        text = when {
                                                            !captain.onlineActive -> capStrings.tr(
                                                                "Tap ON above to receive ride orders",
                                                                "राइड ऑर्डर पाने के लिए ऊपर ON दबाएँ"
                                                            )
                                                            stayInLocalOnly || goToDestination != null ->
                                                                capStrings.tr(
                                                                    "Adjust or clear Go To / Stay In filters to see all nearby orders",
                                                                    "आस-पास के सभी ऑर्डर देखने के लिए Go To / Stay In फ़िल्टर बदलें या हटाएँ"
                                                                )
                                                            else -> if (featureConfig.parcelDeliveryEnabled) {
                                                                capStrings.tr(
                                                                    "Radius: ${operationsSettings.effectiveDispatchRadiusKm} km • ${matchingOpenParcels.size} parcel open",
                                                                    "दायरा: ${operationsSettings.effectiveDispatchRadiusKm} किमी • ${matchingOpenParcels.size} पार्सल उपलब्ध"
                                                                )
                                                            } else {
                                                                capStrings.tr(
                                                                    "Radius: ${operationsSettings.effectiveDispatchRadiusKm} km",
                                                                    "दायरा: ${operationsSettings.effectiveDispatchRadiusKm} किमी"
                                                                )
                                                            }
                                                        },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = TextSecondary
                                                    )
                                                }
                                                if (stayInLocalOnly || goToDestination != null) {
                                                    Spacer(Modifier.width(8.dp))
                                                    TextButton(
                                                        onClick = {
                                                            stayInLocalOnly = false
                                                            goToDestination = null
                                                        }
                                                    ) {
                                                        Text(capStrings.tr("Clear", "हटाएँ"), color = SawariAmberBright, fontWeight = FontWeight.Bold)
                                                    }
                                                } else if (!captain.onlineActive) {
                                                    Spacer(Modifier.width(8.dp))
                                                    Button(
                                                        onClick = { handleDutyToggleRequest(true) },
                                                        enabled = !isBusy,
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = SawariEmerald,
                                                            contentColor = MaterialTheme.colorScheme.onSecondary
                                                        ),
                                                        shape = RoundedCornerShape(12.dp),
                                                        modifier = Modifier
                                                            .height(44.dp)
                                                            .testTag("captain_search_go_online_button")
                                                    ) {
                                                        Text(
                                                            text = capStrings.dutyOnShort,
                                                            style = MaterialTheme.typography.labelLarge,
                                                            fontWeight = FontWeight.ExtraBold
                                                        )
                                                    }
                                                } else if (activeParcel != null) {
                                                    Spacer(Modifier.width(8.dp))
                                                    Button(
                                                        onClick = onOpenParcelOrders,
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = SawariAmber,
                                                            contentColor = OnAmberText
                                                        ),
                                                        shape = RoundedCornerShape(12.dp),
                                                        modifier = Modifier
                                                            .height(44.dp)
                                                            .testTag("captain_active_parcel_shortcut_button")
                                                    ) {
                                                        Text(capStrings.tr("Active Parcel", "सक्रिय पार्सल"), fontWeight = FontWeight.ExtraBold)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        CaptainMainTab.WALLET -> {
                            CaptainPromoWalletScreen(
                                captain = captain,
                                dutyPassPlans = dutyPassPlans,
                                transactions = captainWalletTransactions,
                                topUpRequests = captainTopUpRequests,
                                operationsSettings = operationsSettings,
                                isBusy = isBusy,
                                onPayTopUpWithRazorpay = onPayWalletTopUpWithRazorpay,
                                onBuyDutyPassFromWallet = onBuyDutyPassFromWallet,
                                onRequestPayout = onRequestPayout,
                                onShowMessage = onShowMessage,
                                onBack = { onSelectTab(CaptainMainTab.HOME) },
                                embedded = true,
                                adMobSettings = adMobSettings
                            )
                        }

                        CaptainMainTab.RIDE_HISTORY -> {
                            CaptainRideHistoryTabScreen(
                                captainRides = captainRides,
                                captainParcelHistory = captainParcelHistory,
                                parcelSettings = featureConfig.parcelSettings,
                                parcelDeliveryEnabled = featureConfig.parcelDeliveryEnabled,
                                onOpenSupport = { ride -> onOpenSupport(ride) },
                                onOpenAnalytics = onOpenAnalytics,
                                onSearchRides = ::openSearchRideAndTriggerSeeking,
                                onOpenParcelOrders = onOpenParcelOrders,
                                nativeAd = historyNativeAd,
                                nativeAdEnabled = adMobSettings?.canShowHistoryNativeAd == true,
                                adMobSettings = adMobSettings,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }

                // 3. Persistent 4-Tab Material 3 Bottom Navigation Bar (Home, Search Ride, Wallet, Ride History)
                HorizontalDivider(color = GlassBorder)
                NavigationBar(
                    containerColor = CharcoalSurface,
                    contentColor = TextPrimary,
                    tonalElevation = 0.dp,
                    windowInsets = NavigationBarDefaults.windowInsets,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("captain_bottom_nav_bar")
                ) {
                    NavigationBarItem(
                        selected = activeTab == CaptainMainTab.HOME,
                        onClick = { onSelectTab(CaptainMainTab.HOME) },
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.Home,
                                contentDescription = capStrings.navHomeTab
                            )
                        },
                        label = {
                            Text(
                                text = capStrings.navHomeTab,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = if (activeTab == CaptainMainTab.HOME) FontWeight.ExtraBold else FontWeight.Medium
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = SawariAmberDark,
                            selectedTextColor = SawariAmberDark,
                            indicatorColor = SawariAmberSurface,
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary
                        ),
                        modifier = Modifier.testTag("nav_captain_tab_home")
                    )

                    NavigationBarItem(
                        selected = activeTab == CaptainMainTab.SEARCH_RIDE,
                        onClick = ::openSearchRideAndTriggerSeeking,
                        icon = {
                            BadgedBox(
                                badge = {
                                    if (eligibleDispatchQueue.isNotEmpty()) {
                                        Badge(containerColor = SawariAmber) {
                                            Text(
                                                text = "${eligibleDispatchQueue.size}",
                                                color = OnAmberText,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    } else if (captain.onlineActive) {
                                        Badge(containerColor = SawariEmerald)
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Radar,
                                    contentDescription = capStrings.navSearchRideTab
                                )
                            }
                        },
                        label = {
                            Text(
                                text = capStrings.navSearchRideTab,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = if (activeTab == CaptainMainTab.SEARCH_RIDE) FontWeight.ExtraBold else FontWeight.Medium
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = SawariEmerald,
                            selectedTextColor = SawariEmerald,
                            indicatorColor = SawariEmeraldSurface,
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary
                        ),
                        modifier = Modifier.testTag("nav_captain_tab_search_ride")
                    )

                    NavigationBarItem(
                        selected = activeTab == CaptainMainTab.WALLET,
                        onClick = { onSelectTab(CaptainMainTab.WALLET) },
                        icon = {
                            BadgedBox(
                                badge = {
                                    if (captain.hasNegativeWalletBalance) {
                                        Badge(containerColor = SawariCoral)
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountBalanceWallet,
                                    contentDescription = capStrings.navWalletTab
                                )
                            }
                        },
                        label = {
                            Text(
                                text = capStrings.navWalletTab,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = if (activeTab == CaptainMainTab.WALLET) FontWeight.ExtraBold else FontWeight.Medium
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = SawariEmerald,
                            selectedTextColor = SawariEmerald,
                            indicatorColor = SawariEmeraldSurface,
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary
                        ),
                        modifier = Modifier.testTag("nav_captain_tab_wallet")
                    )

                    NavigationBarItem(
                        selected = activeTab == CaptainMainTab.RIDE_HISTORY,
                        onClick = { onSelectTab(CaptainMainTab.RIDE_HISTORY) },
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = capStrings.navRideHistoryTab
                            )
                        },
                        label = {
                            Text(
                                text = capStrings.navRideHistoryTab,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = if (activeTab == CaptainMainTab.RIDE_HISTORY) FontWeight.ExtraBold else FontWeight.Medium
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = SawariAmberDark,
                            selectedTextColor = SawariAmberDark,
                            indicatorColor = SawariAmberSurface,
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary
                        ),
                        modifier = Modifier.testTag("nav_captain_tab_ride_history")
                    )
                }
            }
        } else {
            val isAccepted = activeRide.status.equals(RideStatus.ACCEPTED.wireValue, ignoreCase = true) ||
                activeRide.status.equals("arrived", ignoreCase = true)
            val isOngoing = activeRide.status.equals(RideStatus.ONGOING.wireValue, ignoreCase = true)
            val isReachedDrop = activeRide.status.equals(RideStatus.REACHED_DROP.wireValue, ignoreCase = true)
            val hasArrived = activeRide.arrivedAtPickupAt > 0L
            val cleanPickupLabel = BijnorGeoFence.sanitizeLocationLabel(
                rawLabel = activeRide.pickupAddress,
                lat = activeRide.pickupLat,
                lng = activeRide.pickupLng,
                isPickup = true
            )
            val cleanDropLabel = BijnorGeoFence.sanitizeLocationLabel(
                rawLabel = activeRide.dropAddress,
                lat = activeRide.dropLat,
                lng = activeRide.dropLng,
                isPickup = false
            )
            val distanceToPickupMeters = remember(captain.lat, captain.lng, activeRide.pickupLat, activeRide.pickupLng) {
                BijnorGeoFence.calculateStraightDistanceMeters(
                    captain.lat,
                    captain.lng,
                    activeRide.pickupLat,
                    activeRide.pickupLng
                )
            }
            val isWithinPickupProximity = distanceToPickupMeters <= BijnorGeoFence.ARRIVAL_PROXIMITY_METERS
            val formattedDistanceAway = BijnorGeoFence.formatDistanceMeters(distanceToPickupMeters)

            if (isAccepted) {
                val captainHasSentMessage = activeRideMessages.any { it.senderRole.equals("CAPTAIN", ignoreCase = true) }

                Box(modifier = Modifier.fillMaxSize()) {
                    if (!hasArrived) {
                        CaptainGoToPickupZoneView(
                            captain = captain,
                            ride = activeRide,
                            cleanPickupLabel = cleanPickupLabel,
                            pickupRoute = captainToPickupRoute,
                            distanceToPickupMeters = distanceToPickupMeters,
                            isWithinPickupProximity = isWithinPickupProximity,
                            formattedDistanceAway = formattedDistanceAway,
                            isSatellite = isSatellite,
                            isBusy = isBusy,
                            showQuickMessagePrompt = showQuickMessagePrompt && !captainHasSentMessage,
                            activeMessagesCount = activeRideMessages.size,
                            onOpenDrawer = { drawerScope.launch { drawerState.open() } },
                            onOpenOrderOptions = { showOrderOptionsScreen = true },
                            onToggleSatellite = onToggleSatellite,
                            onRequestGpsCenter = ::requestCaptainGps,
                            onOpenSos = { showSosDialog = true },
                            onLaunchInAppNavigation = { isInAppPickupNavigation = true },
                            onSendQuickMessage = { msg -> onSendChatMessage(activeRide.id, msg) },
                            onDismissQuickMessage = { showQuickMessagePrompt = false },
                            onOpenFullChat = { showCustomerChatScreen = true },
                            onArrivedAtPickup = {
                                isInAppPickupNavigation = false
                                onArrivedAtPickup(activeRide)
                            },
                            onOpenOtpModal = {
                                otpErrorMessage = null
                                showOtpModal = true
                            },
                            onOpenCancelDialog = { showCancelDialog = true },
                            fareBreakdownContent = {
                                CaptainFareBreakdownCard(
                                    totalRideFare = activeRide.totalRideFareInr,
                                    captainEarningInr = activeRide.effectiveCaptainEarningInr,
                                    extraTipInr = activeRide.extraTipInr,
                                    platformFeeInr = activeRide.platformFeeInr,
                                    promoDiscount = activeRide.discountInr,
                                    promoCode = activeRide.promoCode,
                                    walletPaidAmount = activeRide.walletPaidAmount,
                                    collectFromUser = activeRide.effectiveCashToPayInr,
                                    distanceKm = activeRide.distanceKm,
                                    waitingChargeInr = activeRide.waitingChargeInr
                                )
                            }
                        )
                    } else {
                        CaptainMeetCustomerView(
                            captain = captain,
                            ride = activeRide,
                            cleanPickupLabel = cleanPickupLabel,
                            fareSettings = fareSettings,
                            pickupRoute = captainToPickupRoute,
                            isSatellite = isSatellite,
                            isBusy = isBusy,
                            activeMessagesCount = activeRideMessages.size,
                            onOpenDrawer = { drawerScope.launch { drawerState.open() } },
                            onOpenOrderOptions = { showOrderOptionsScreen = true },
                            onToggleSatellite = onToggleSatellite,
                            onRequestGpsCenter = ::requestCaptainGps,
                            onOpenSos = { showSosDialog = true },
                            onLaunchInAppNavigation = { isInAppPickupNavigation = true },
                            onOpenFullChat = { showCustomerChatScreen = true },
                            onStartRideSlideConfirmed = {
                                otpInput = ""
                                otpErrorMessage = null
                                showOtpModal = true
                            },
                            onOpenCancelDialog = { showCancelDialog = true },
                            fareBreakdownContent = {
                                CaptainFareBreakdownCard(
                                    totalRideFare = activeRide.totalRideFareInr,
                                    captainEarningInr = activeRide.effectiveCaptainEarningInr,
                                    extraTipInr = activeRide.extraTipInr,
                                    platformFeeInr = activeRide.platformFeeInr,
                                    promoDiscount = activeRide.discountInr,
                                    promoCode = activeRide.promoCode,
                                    walletPaidAmount = activeRide.walletPaidAmount,
                                    collectFromUser = activeRide.effectiveCashToPayInr,
                                    distanceKm = activeRide.distanceKm,
                                    waitingChargeInr = activeRide.waitingChargeInr
                                )
                            }
                        )
                    }

                    if (isInAppPickupNavigation) {
                        CaptainInAppNavigationOverlay(
                            captain = captain,
                            ride = activeRide,
                            cleanPickupLabel = cleanPickupLabel,
                            pickupRoute = captainToPickupRoute,
                            distanceToPickupMeters = distanceToPickupMeters,
                            isWithinPickupProximity = isWithinPickupProximity,
                            isSatellite = isSatellite,
                            onToggleSatellite = onToggleSatellite,
                            onRequestGpsCenter = ::requestCaptainGps,
                            onOpenSos = { showSosDialog = true },
                            onOpenChat = { showCustomerChatScreen = true },
                            onCloseNavigation = { isInAppPickupNavigation = false }
                        )
                    }

                    if (showOtpModal) {
                        CaptainEnterRideOtpScreen(
                            ride = activeRide,
                            otpValue = otpInput,
                            otpErrorMessage = otpErrorMessage,
                            isBusy = isBusy,
                            onOtpChange = {
                                otpInput = it
                                otpErrorMessage = null
                            },
                            onOpenOrderOptions = { showOrderOptionsScreen = true },
                            onSubmitOtp = {
                                onVerifyOtpAndStart(activeRide, otpInput) { result ->
                                    if (result.isSuccess) {
                                        otpInput = ""
                                        otpErrorMessage = null
                                        showOtpModal = false
                                        showUseDropMapsPrompt = true
                                    } else {
                                        otpErrorMessage = result.exceptionOrNull()?.localizedMessage
                                            ?.takeIf { it.isNotBlank() }
                                            ?: capStrings.tr("Invalid OTP", "अमान्य OTP")
                                    }
                                }
                            },
                            onBack = {
                                otpErrorMessage = null
                                showOtpModal = false
                            }
                        )
                    }
                }
            } else if (isOngoing || isReachedDrop) {
                val distanceToDropMeters = remember(captain.lat, captain.lng, activeRide.dropLat, activeRide.dropLng) {
                    BijnorGeoFence.calculateStraightDistanceMeters(
                        captain.lat,
                        captain.lng,
                        activeRide.dropLat,
                        activeRide.dropLng
                    )
                }
                val isWithinDropProximity = distanceToDropMeters <= BijnorGeoFence.ARRIVAL_PROXIMITY_METERS
                val effectiveDropPoints = captainToDropRoute?.points?.takeIf { it.size >= 2 } ?: activeRideRoutePoints

                Box(modifier = Modifier.fillMaxSize()) {
                    CaptainGoToDropView(
                        captain = captain,
                        ride = activeRide,
                        cleanDropLabel = cleanDropLabel,
                        dropRoutePoints = effectiveDropPoints,
                        liveSpeedKmh = liveCaptainSpeedKmh,
                        isSatellite = isSatellite,
                        isBusy = isBusy,
                        showUseMapsPrompt = showUseDropMapsPrompt,
                        activeMessagesCount = activeRideMessages.size,
                        onOpenDrawer = { drawerScope.launch { drawerState.open() } },
                        onOpenOrderOptions = { showOrderOptionsScreen = true },
                        onToggleSatellite = onToggleSatellite,
                        onRequestGpsCenter = ::requestCaptainGps,
                        onOpenSos = { showSosDialog = true },
                        onDismissUseMapsPrompt = { showUseDropMapsPrompt = false },
                        onOpenDropNavigation = { isInAppDropNavigation = true },
                        onOpenFullChat = { showCustomerChatScreen = true },
                        onReachedDropLocation = { showReachedDropConfirmDialog = true },
                        onProceedToPayment = { onProceedToPayment(activeRide.id) },
                        onEmergencyEndTrip = { showEmergencyEndDialog = true },
                        fareBreakdownContent = {
                            CaptainFareBreakdownCard(
                                totalRideFare = activeRide.totalRideFareInr,
                                captainEarningInr = activeRide.effectiveCaptainEarningInr,
                                extraTipInr = activeRide.extraTipInr,
                                platformFeeInr = activeRide.platformFeeInr,
                                promoDiscount = activeRide.discountInr,
                                promoCode = activeRide.promoCode,
                                walletPaidAmount = activeRide.walletPaidAmount,
                                collectFromUser = activeRide.effectiveCashToPayInr,
                                distanceKm = activeRide.distanceKm,
                                waitingChargeInr = activeRide.waitingChargeInr
                            )
                        }
                    )

                    if (isInAppDropNavigation) {
                        CaptainInAppNavigationOverlay(
                            captain = captain,
                            ride = activeRide,
                            cleanPickupLabel = cleanDropLabel,
                            pickupRoute = captainToDropRoute,
                            distanceToPickupMeters = distanceToDropMeters,
                            isWithinPickupProximity = isWithinDropProximity,
                            isSatellite = isSatellite,
                            onToggleSatellite = onToggleSatellite,
                            onRequestGpsCenter = ::requestCaptainGps,
                            onOpenSos = { showSosDialog = true },
                            onOpenChat = { showCustomerChatScreen = true },
                            onCloseNavigation = { isInAppDropNavigation = false },
                            destinationPointOverride = GeoPoint(activeRide.dropLat, activeRide.dropLng),
                            destinationLabelOverride = cleanDropLabel,
                            voiceDestinationWord = if (capStrings.language == Sawari.com.ui.i18n.SawariLanguage.HINDI) "ड्रॉप" else "drop",
                            arrivalBannerText = capStrings.tr(
                                "You have reached the drop location \uD83D\uDE4C",
                                "आप ड्रॉप लोकेशन पर पहुँच गए हैं \uD83D\uDE4C"
                            )
                        )
                    }
                }
            } else {
                CaptainRidePaymentCollectionScreen(
                    ride = activeRide,
                    operationsSettings = operationsSettings.forCaptainDutyPassStatus(
                        captain.hasDutyPassCommissionWaiver(nowMillis, isCampaignActive)
                    ),
                    isBusy = isBusy,
                    onCollectCash = { onCollectAmount(activeRide.id) },
                    onRequestRazorpayPayment = { cashDueAmount, onGatewayQrReady ->
                        onRequestOnlineRazorpayPayment(activeRide.id, cashDueAmount, onGatewayQrReady)
                    },
                    onOpenSupport = { onOpenSupport(activeRide) }
                )
            }
        }

        if (completedRideBill != null) {
            CaptainOrderCompleteScreen(
                completedRideBill = completedRideBill,
                isBusy = isBusy,
                onDone = { selectedStars ->
                    onSubmitPassengerRating(
                        completedRideBill.ride.id,
                        selectedStars.toLong(),
                        selectedStars == 0
                    )
                    onDismissCompletedRideBill()
                    onSelectTab(CaptainMainTab.SEARCH_RIDE)
                },
                onOpenSupport = { onOpenSupport(completedRideBill.ride) }
            )
        }

        if (activeRide != null &&
            activeRide.status != RideStatus.AWAITING_PAYMENT.wireValue &&
            completedRideBill == null
        ) {
            val orderEffectivePhone = activeRide.passengerPhone.ifBlank { activeRide.passengerUid }
            val orderCanCallPassenger = orderEffectivePhone.count { it.isDigit() } >= 6
            val orderIsPickupPhase = activeRide.status == RideStatus.ACCEPTED.wireValue
            val orderCleanLocationLabel = BijnorGeoFence.sanitizeLocationLabel(
                rawLabel = if (orderIsPickupPhase) activeRide.pickupAddress else activeRide.dropAddress,
                lat = if (orderIsPickupPhase) activeRide.pickupLat else activeRide.dropLat,
                lng = if (orderIsPickupPhase) activeRide.pickupLng else activeRide.dropLng,
                isPickup = orderIsPickupPhase
            )

            if (showOrderOptionsScreen) {
                CaptainOrderOptionsScreen(
                    canCancelOrder = orderIsPickupPhase,
                    onBack = { showOrderOptionsScreen = false },
                    onContactCustomer = { showCustomerChatScreen = true },
                    onCancelOrder = {
                        showOrderOptionsScreen = false
                        if (orderIsPickupPhase) {
                            showCancelDialog = true
                        } else {
                            showEmergencyEndDialog = true
                        }
                    },
                    onCallPolice = {
                        val policeIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:112")).apply {
                            if (context !is Activity) {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                        }
                        runCatching { context.startActivity(policeIntent) }
                            .onFailure {
                                Toast.makeText(
                                    context,
                                    capStrings.tr("Phone dialer app not found on this device.", "इस डिवाइस पर फ़ोन डायलर ऐप नहीं मिला।"),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                    },
                    onGetHelp = {
                        showOrderOptionsScreen = false
                        onOpenSupport(activeRide)
                    }
                )
            }

            if (showCustomerChatScreen) {
                CaptainCustomerChatScreen(
                    customerName = activeRide.passengerName,
                    messages = activeRideMessages,
                    canCallPassenger = orderCanCallPassenger,
                    captainLat = captain.lat,
                    captainLng = captain.lng,
                    cleanPickupLabel = orderCleanLocationLabel,
                    onBack = { showCustomerChatScreen = false },
                    onCallPassenger = {
                        dialPassengerNumber(
                            context = context,
                            rawPhone = activeRide.passengerPhone,
                            fallbackUid = activeRide.passengerUid,
                            unavailableMessage = capStrings.passengerPhoneUnavailable,
                            dialerNotFoundMessage = capStrings.tr(
                                "Phone dialer app not found on this device.",
                                "इस डिवाइस पर फ़ोन डायलर ऐप नहीं मिला।"
                            )
                        )
                    },
                    onSendMessage = { txt -> onSendChatMessage(activeRide.id, txt) }
                )
            }
        }

        // Right-side sliding Captain Notification Sidebar with per-card Remove option
        UserNotificationSidebarOverlay(
            visible = showNotificationSidebar,
            notifications = captainNotifications,
            unreadSupportCount = unreadSupportCount,
            onDismissSidebar = { showNotificationSidebar = false },
            onRemoveNotification = onDismissNotification,
            onNotificationClick = { notif ->
                if (!notif.isRead) {
                    locallyReadNotifIds = locallyReadNotifIds + notif.id
                    onMarkNotificationRead(notif.id)
                }
                showNotificationSidebar = false
                when {
                    notif.type.contains("wallet", ignoreCase = true) ||
                        notif.type.contains("payout", ignoreCase = true) ||
                        notif.type.contains("bonus", ignoreCase = true) ||
                        notif.type.contains("spin", ignoreCase = true) ||
                        notif.type.contains("referral", ignoreCase = true) -> {
                        onSelectTab(CaptainMainTab.WALLET)
                    }
                    notif.type.contains("challenge", ignoreCase = true) -> {
                        onOpenAllChallenges()
                    }
                    notif.rideId.isNotBlank() || notif.type.contains("ride", ignoreCase = true) -> {
                        onSelectTab(CaptainMainTab.SEARCH_RIDE)
                    }
                }
            },
            onOpenSupport = { onOpenSupport(null) },
            subtitle = capStrings.tr("Your latest Captain updates", "आपके नवीनतम कैप्टन अपडेट्स"),
            emptyBody = capStrings.tr(
                "You're all caught up! Admin updates, bonus alerts, and ride notices will appear here.",
                "सभी अपडेट पढ़े जा चुके हैं! एडमिन अपडेट, बोनस अलर्ट और राइड सूचनाएँ यहाँ दिखेंगी।"
            ),
            sidebarTestTag = "captain_notification_sidebar",
            unseenChallengesCount = unseenChallengesCount,
            onOpenChallenges = onOpenAllChallenges
        )
    }
    }

    if (showThemeStudioDialog) {
        Sawari.com.ui.components.SawariThemeStudioDialog(
            activeAppTheme = activeAppTheme,
            adminDefaultTheme = adminDefaultTheme,
            localThemeOverride = localThemeOverride,
            onSelectLocalTheme = onSelectLocalTheme,
            onResetToAdminDefault = onResetThemeToAdminDefault,
            onDismiss = { showThemeStudioDialog = false }
        )
    }

    if (showDeleteAccountDialog) {
        Sawari.com.ui.components.DeleteAccountRequestDialog(
            isCaptain = true,
            existingRequest = deletionRequest,
            isBusy = isBusy,
            onSubmitRequest = onSubmitDeleteAccountRequest,
            onCancelRequest = onCancelDeleteAccountRequest,
            onDismiss = { showDeleteAccountDialog = false }
        )
    }

    if (showAppVersionDialog) {
        AppVersionAndUpdateDialog(
            settings = appSettings,
            onShowMessage = onShowMessage,
            onDismiss = { showAppVersionDialog = false }
        )
    }

    // Rapido-Style Incoming Order Queue Overlay when Captain is on Home/Wallet/History tabs
    if (canReceiveIncomingAlerts && eligibleDispatchQueue.isNotEmpty() && activeTab != CaptainMainTab.SEARCH_RIDE) {
        Dialog(
            onDismissRequest = {},
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                dismissOnBackPress = false,
                dismissOnClickOutside = false
            )
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = ObsidianBg,
                border = BorderStroke(1.2.dp, GlassBorder),
                shadowElevation = 14.dp,
                modifier = Modifier
                    .fillMaxWidth(0.96f)
                    .heightIn(min = 420.dp, max = 640.dp)
                    .testTag("captain_incoming_orders_overlay")
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    CaptainOrderQueueHeaderBar(
                        orderCount = eligibleDispatchQueue.size,
                        isOnline = captain.onlineActive,
                        isBusy = isBusy,
                        stayInLocalOnly = stayInLocalOnly,
                        goToDestination = goToDestination,
                        onToggleDuty = { goOnline -> handleDutyToggleRequest(goOnline) },
                        onToggleStayIn = { stayInLocalOnly = !stayInLocalOnly },
                        onOpenGoToPicker = { showGoToPickerDialog = true },
                        onClearGoTo = { goToDestination = null }
                    )
                    CaptainIncomingOrderQueuePanel(
                        eligibleDispatches = eligibleDispatchQueue,
                        selectedDispatchId = selectedQueueDispatchId,
                        onSelectDispatch = { id -> selectedQueueDispatchId = id },
                        orderFirstSeenAtMs = orderFirstSeenAtMs,
                        nowMillis = queueTickerMs,
                        isBusy = isBusy,
                        onAcceptDispatch = { req ->
                            Sawari.com.notifications.RideAlertSoundController.stopAlert(context)
                            onAcceptDispatch(req)
                        },
                        onRejectDispatch = { reqId ->
                            Sawari.com.notifications.RideAlertSoundController.stopAlert(context)
                            onRejectDispatch(reqId)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }
            }
        }
    }

    if (showGoToPickerDialog) {
        GoToDestinationPickerDialog(
            currentTarget = goToDestination,
            onSelectTarget = { target -> goToDestination = target },
            onDismiss = { showGoToPickerDialog = false }
        )
    }

    // Incoming Parcel Delivery Request Alert Popup with 30-second countdown
    if (incomingParcel != null) {
        AlertDialog(
            onDismissRequest = {},
            containerColor = CharcoalSurface,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = capStrings.tr("Incoming Parcel Request", "नया पार्सल अनुरोध"),
                        color = SawariAmberBright,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                        maxLines = 2
                    )
                    Surface(
                        shape = CircleShape,
                        color = SawariCoral.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, SawariCoral.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "${incomingParcelCountdown}${capStrings.tr("s", "से")}",
                            color = SawariCoral,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SawariAmber.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, SawariAmber.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "${VehicleType.fromRaw(incomingParcel.vehicleType).localizedName(capStrings.language)} • ${incomingParcel.itemCategory}",
                                style = MaterialTheme.typography.labelMedium,
                                color = SawariAmberBright,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SawariEmeraldSurface,
                            border = BorderStroke(1.dp, SawariEmerald)
                        ) {
                            Text(
                                text = "${String.format(Locale.US, "%.1f", incomingParcel.distanceKm)} ${capStrings.tr("km", "किमी")}",
                                style = MaterialTheme.typography.labelMedium,
                                color = SawariEmerald,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                    Text(
                        text = buildString {
                            append(capStrings.tr("Weight: ${incomingParcel.effectiveWeightLabel}", "वज़न: ${incomingParcel.effectiveWeightLabel}"))
                            if (incomingParcel.dimensionsLabel.isNotBlank()) {
                                append(capStrings.tr(" • Size: ${incomingParcel.dimensionsLabel}", " • आकार: ${incomingParcel.dimensionsLabel}"))
                            }
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = SawariBlue,
                        fontWeight = FontWeight.Bold
                    )
                    Text("${capStrings.pickupPoint}: ${incomingParcel.pickupAddress}", color = TextPrimary, fontWeight = FontWeight.Medium)
                    Text("${capStrings.dropDestination}: ${incomingParcel.dropAddress}", color = TextSecondary)
                    Text(
                        text = capStrings.tr(
                            "Sender: ${incomingParcel.senderName} • Receiver: ${incomingParcel.receiverName}",
                            "भेजने वाला: ${incomingParcel.senderName} • प्राप्तकर्ता: ${incomingParcel.receiverName}"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    if (incomingParcel.instructions.isNotBlank()) {
                        Text(
                            text = capStrings.tr("Note: ${incomingParcel.instructions}", "नोट: ${incomingParcel.instructions}"),
                            style = MaterialTheme.typography.labelSmall,
                            color = SawariAmberBright
                        )
                    }
                    val popupBaseFare = incomingParcel.effectiveBaseFareInr(featureConfig.parcelSettings)
                    val popupCaptainEarning = incomingParcel.effectiveCaptainEarningInr(featureConfig.parcelSettings)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SawariEmeraldSurface,
                        border = BorderStroke(1.dp, SawariEmerald.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = capStrings.tr("Your Earning (Per-km)", "आपकी कमाई (प्रति किमी)"),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "₹$popupCaptainEarning",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = SawariEmeraldBright,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Text(
                                text = capStrings.tr(
                                    "Collect Cash: ₹${incomingParcel.fareInr} • Base Fare (-₹$popupBaseFare) deducts from wallet on delivery",
                                    "नकद लें: ₹${incomingParcel.fareInr} • डिलीवरी पर बेस किराया (-₹$popupBaseFare) वॉलेट से कटेगा"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        Sawari.com.notifications.RideAlertSoundController.stopAlert(context)
                        onAcceptParcel(incomingParcel)
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SawariEmerald,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    ),
                    modifier = Modifier.testTag("accept_parcel_popup_button")
                ) {
                    Text(capStrings.tr("Accept Parcel", "पार्सल स्वीकार करें"), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        Sawari.com.notifications.RideAlertSoundController.stopAlert(context)
                        onRejectParcel(incomingParcel.id)
                    },
                    enabled = !isBusy,
                    border = BorderStroke(1.dp, SawariCoral),
                    modifier = Modifier.testTag("reject_parcel_popup_button")
                ) {
                    Text(capStrings.rejectRide, color = SawariCoral)
                }
            }
        )
    }

    // Duty Pass Gate Popup when tapping On Duty without an active pass / campaign
    if (showDutyPassRequiredDialog) {
        AlertDialog(
            onDismissRequest = { showDutyPassRequiredDialog = false },
            containerColor = CharcoalSurface,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = SawariCoral)
                    Text(capStrings.tr("Duty Pass Required", "ड्यूटी पास आवश्यक"), color = TextPrimary, fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Text(
                    text = capStrings.tr(
                        "Please buy a Duty Pass first to go On Duty.",
                        "ऑन-ड्यूटी जाने के लिए कृपया पहले ड्यूटी पास खरीदें।"
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDutyPassRequiredDialog = false
                        onOpenDutyPass()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SawariAmber, contentColor = OnAmberText),
                    modifier = Modifier.testTag("duty_pass_gate_buy_button")
                ) {
                    Text(capStrings.tr("Buy Duty Pass", "ड्यूटी पास खरीदें"), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showDutyPassRequiredDialog = false },
                    modifier = Modifier.testTag("duty_pass_gate_cancel_button")
                ) {
                    Text(capStrings.cancel, color = TextSecondary)
                }
            }
        )
    }

    // Duty Pass Paused by Admin Popup (blocks On Duty toggle)
    if (showDutyPassPausedDialog) {
        AlertDialog(
            onDismissRequest = { showDutyPassPausedDialog = false },
            containerColor = CharcoalSurface,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = SawariCoral)
                    Text(capStrings.tr("Duty Pass Paused", "ड्यूटी पास रोका गया"), color = SawariCoral, fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = capStrings.tr(
                            "Your Duty Pass has been paused by Admin. Please contact Support.",
                            "आपका ड्यूटी पास एडमिन द्वारा रोक दिया गया है। कृपया सहायता से संपर्क करें।"
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                    if (captain.dutyPassRemainingMs > 0L) {
                        Text(
                            text = capStrings.tr(
                                "Unused pass balance preserved: $passRemainingText",
                                "बचा हुआ पास समय सुरक्षित: $passRemainingText"
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = SawariAmberBright,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDutyPassPausedDialog = false
                        onOpenSupport(null)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SawariAmber, contentColor = OnAmberText),
                    modifier = Modifier.testTag("duty_pass_paused_support_button")
                ) {
                    Text(capStrings.tr("Contact Support", "सहायता से संपर्क करें"), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showDutyPassPausedDialog = false },
                    modifier = Modifier.testTag("duty_pass_paused_close_button")
                ) {
                    Text(capStrings.close, color = TextSecondary)
                }
            }
        )
    }

    // Reached Drop Location Yes / No Confirmation Dialog
    if (showReachedDropConfirmDialog && activeRide != null) {
        AlertDialog(
            onDismissRequest = { showReachedDropConfirmDialog = false },
            containerColor = CharcoalSurface,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Flag, contentDescription = null, tint = SawariAmber)
                    Text(capStrings.reachedDropConfirmTitle, color = TextPrimary, fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Text(
                    text = capStrings.reachedDropConfirmBody,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showReachedDropConfirmDialog = false
                        onReachedDropLocation(activeRide.id)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SawariEmerald,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    ),
                    modifier = Modifier.testTag("reached_drop_yes_button")
                ) {
                    Text(capStrings.yes, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showReachedDropConfirmDialog = false },
                    modifier = Modifier.testTag("reached_drop_no_button")
                ) {
                    Text(capStrings.no, color = TextSecondary)
                }
            }
        )
    }

    if (showCancelDialog && activeRide != null) {
        CancelRideReasonDialog(
            isCaptain = true,
            isBusy = isBusy,
            onDismiss = { showCancelDialog = false },
            onConfirmCancel = { reason ->
                showCancelDialog = false
                onCancelRideWithReason(activeRide.id, reason)
            }
        )
    }

    if (showEmergencyEndDialog && activeRide != null) {
        EmergencyEndTripDialog(
            isBusy = isBusy,
            onDismiss = { showEmergencyEndDialog = false },
            onConfirmEnd = { reason ->
                showEmergencyEndDialog = false
                onEmergencyEndRide(activeRide.id, reason)
            }
        )
    }

    if (showSosDialog) {
        if (activeRide != null) {
            SafetyShieldSosMenuDialog(
                ride = activeRide,
                isCaptain = true,
                latitude = captain.lat,
                longitude = captain.lng,
                adminHelplinePhone = fareSettings.adminHelplinePhone,
                isBusy = isBusy,
                onTriggerEmergencySosToAdmin = {
                    onTriggerSafetyAlert(activeRide, SAFETY_ALERT_SOS, SAFETY_TRIGGER_CAPTAIN, captain.lat, captain.lng)
                },
                onDismiss = { showSosDialog = false }
            )
        } else {
            SosEmergencyDialog(
                lat = captain.lat,
                lng = captain.lng,
                adminHelplinePhone = fareSettings.adminHelplinePhone,
                onDismiss = { showSosDialog = false }
            )
        }
    }

    if (showPastRidesDialog) {
        AlertDialog(
            onDismissRequest = { showPastRidesDialog = false },
            containerColor = CharcoalSurface,
            title = {
                Text(
                    text = "${capStrings.pastRidesLabel} (${captainPastRides.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                if (captainPastRides.isEmpty()) {
                    Text(
                        text = capStrings.rideHistoryLast3DaysEmpty,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        captainPastRides.forEach { pastRide ->
                            val isCancelled = pastRide.status == RideStatus.CANCELLED.wireValue
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ElevatedCard,
                                border = BorderStroke(1.dp, GlassBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = if (pastRide.createdAt > 0L) rideDateFmt.format(Date(pastRide.createdAt)) else capStrings.pastRidesLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                        Text(
                                            text = if (isCancelled) capStrings.cancelledStatus else "₹${pastRide.totalRideFareInr.takeIf { it > 0L } ?: pastRide.fareInr}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isCancelled) SawariCoral else SawariEmerald,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = pastRide.passengerName.ifBlank { capStrings.tr("Rider", "यात्री") },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    val cleanPastPickup = BijnorGeoFence.sanitizeLocationLabel(pastRide.pickupAddress, pastRide.pickupLat, pastRide.pickupLng, true)
                                    val cleanPastDrop = BijnorGeoFence.sanitizeLocationLabel(pastRide.dropAddress, pastRide.dropLat, pastRide.dropLng, false)
                                    Text(
                                        text = "$cleanPastPickup → $cleanPastDrop",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            showPastRidesDialog = false
                                            onOpenSupport(pastRide)
                                        },
                                        border = BorderStroke(1.dp, SawariCoral.copy(alpha = 0.65f)),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("captain_report_ride_${pastRide.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ReportProblem,
                                            contentDescription = null,
                                            tint = SawariCoral,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = capStrings.reportIssue,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SawariCoral,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPastRidesDialog = false }) {
                    Text(capStrings.close, color = SawariAmberBright)
                }
            }
        )
    }

    // Strict Negative Wallet Balance On-Duty Gate Dialog
    if (showNegativeWalletDialog) {
        AlertDialog(
            onDismissRequest = { showNegativeWalletDialog = false },
            containerColor = CharcoalSurface,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Warning, contentDescription = null, tint = SawariCoral)
                    Text(
                        text = capStrings.negativeWalletTitle,
                        color = SawariCoral,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val limitLabel = Sawari.com.model.formatSignedInr(operationsSettings.effectiveMaxNegativeLimitInr)
                    Text(
                        text = "${capStrings.captainWallet}: ${captain.formattedPromoWalletBalance}",
                        style = MaterialTheme.typography.titleMedium,
                        color = SawariCoral,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = capStrings.tr(
                            "Your wallet balance has dropped below the allowed limit ($limitLabel). Please top up above $limitLabel to go On-Duty.",
                            "आपका वॉलेट बैलेंस तय सीमा ($limitLabel) से नीचे चला गया है। ऑन-ड्यूटी जाने के लिए कृपया $limitLabel से ऊपर टॉप-अप करें।"
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showNegativeWalletDialog = false
                        onOpenPromoWallet()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SawariAmber, contentColor = OnAmberText),
                    modifier = Modifier.testTag("negative_wallet_open_wallet_button")
                ) {
                    Text(capStrings.openWalletTopUp, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showNegativeWalletDialog = false },
                    modifier = Modifier.testTag("negative_wallet_cancel_button")
                ) {
                    Text(capStrings.cancel, color = TextSecondary)
                }
            }
        )
    }

    // Mandatory On-Duty Live Front-Camera Selfie & Automatic ML Kit Face Verification Dialog
    if (showOnDutySelfieDialog) {
        OnDutySelfieVerificationDialog(
            captainName = captain.name.ifBlank { kycRequest?.name.orEmpty() },
            registeredKycSelfieBase64 = captain.selfieBase64.ifBlank { kycRequest?.selfieBase64.orEmpty() },
            onVerificationFinished = { result ->
                showOnDutySelfieDialog = false
                onOnDutySelfieVerificationResult(result)
            },
            onDismiss = { showOnDutySelfieDialog = false }
        )
    }
}

@Composable
private fun EmergencyEndTripDialog(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirmEnd: (String) -> Unit
) {
    val strings = Sawari.com.ui.i18n.LocalSawariStrings.current
    val presets = listOf(
        strings.tr("Vehicle breakdown", "वाहन खराब हो गया"),
        strings.tr("Passenger requested early stop", "यात्री ने पहले रुकने को कहा"),
        strings.tr("Route blocked / unsafe", "रास्ता बंद / असुरक्षित"),
        strings.tr("Medical / Personal emergency", "चिकित्सा / व्यक्तिगत आपातकाल")
    )
    var selectedReasonIndex by remember { mutableIntStateOf(0) }
    var customReason by remember { mutableStateOf("") }
    val selectedPreset = presets.getOrElse(selectedReasonIndex) { presets.first() }
    val finalReason = customReason.trim().ifBlank { selectedPreset }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CharcoalSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Warning, contentDescription = null, tint = SawariCoral)
                Text(strings.tr("Emergency End Trip", "आपातकालीन ट्रिप समाप्ति"), color = SawariCoral, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = strings.tr(
                        "Select a mandatory reason. This ride will be completed immediately, wallet fare settled, and flagged for Admin review.",
                        "एक अनिवार्य कारण चुनें। यह राइड तुरंत पूरी हो जाएगी, वॉलेट किराया सेटल होगा, और एडमिन समीक्षा के लिए चिह्नित किया जाएगा।"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                presets.forEachIndexed { idx, preset ->
                    val isSel = selectedReasonIndex == idx && customReason.isBlank()
                    Surface(
                        onClick = {
                            selectedReasonIndex = idx
                            customReason = ""
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSel) SawariCoral.copy(alpha = 0.2f) else ElevatedCard,
                        border = BorderStroke(1.dp, if (isSel) SawariCoral else GlassBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = preset,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isSel) SawariCoral else TextPrimary,
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = customReason,
                    onValueChange = { customReason = it.take(120) },
                    label = { Text(strings.tr("Or enter specific reason", "या कोई अन्य कारण लिखें")) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = sawariTextFieldColors(focusedBorderColor = SawariCoral),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("emergency_end_reason_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmEnd(finalReason) },
                enabled = finalReason.isNotBlank() && !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = SawariCoral, contentColor = Color.White),
                modifier = Modifier.testTag("confirm_emergency_end_button")
            ) {
                Text(strings.tr("End Trip Now", "अभी ट्रिप समाप्त करें"), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text(strings.back, color = TextSecondary)
            }
        }
    )
}

@Composable
private fun CaptainFareBreakdownCard(
    totalRideFare: Long,
    captainEarningInr: Long = totalRideFare,
    extraTipInr: Long = 0L,
    platformFeeInr: Long = 0L,
    promoDiscount: Long,
    promoCode: String,
    walletPaidAmount: Long = 0L,
    collectFromUser: Long,
    distanceKm: Double,
    waitingChargeInr: Long = 0L
) {
    val strings = Sawari.com.ui.i18n.LocalSawariStrings.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ElevatedCard,
        border = BorderStroke(1.dp, SawariEmerald.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("captain_fare_breakdown_card")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = "${strings.yourEarningLabel} ($distanceKm ${strings.tr("km", "किमी")})",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "₹$captainEarningInr",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SawariEmerald,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            if (extraTipInr > 0L) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = strings.tr("Extra Added by User", "यात्री द्वारा अतिरिक्त राशि"),
                        style = MaterialTheme.typography.labelSmall,
                        color = SawariEmeraldBright,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings.tr("incl. +₹$extraTipInr", "शामिल +₹$extraTipInr"),
                        style = MaterialTheme.typography.bodySmall,
                        color = SawariEmeraldBright,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
            if (platformFeeInr > 0L) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = strings.platformFeeUserPaid,
                        style = MaterialTheme.typography.bodySmall,
                        color = SawariBlue,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "+ ₹$platformFeeInr",
                        style = MaterialTheme.typography.bodySmall,
                        color = SawariBlue,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
            if (waitingChargeInr > 0L) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(strings.waitingFeeLabel, style = MaterialTheme.typography.labelSmall, color = SawariAmberBright)
                    Text("+₹$waitingChargeInr", style = MaterialTheme.typography.bodySmall, color = SawariAmberBright, fontWeight = FontWeight.SemiBold)
                }
            }
            if (promoDiscount > 0L) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = if (promoCode.isNotBlank()) "${strings.promoDiscountLabel} ($promoCode)" else strings.promoDiscountLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = SawariAmberBright,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "₹$promoDiscount",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SawariAmberBright,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            if (walletPaidAmount > 0L) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = strings.paidViaWalletLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = SawariAmberBright,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "₹$walletPaidAmount",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SawariAmberBright,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            HorizontalDivider(color = SubtleDivider)
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = SawariEmerald.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, SawariEmerald),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (collectFromUser == 0L && walletPaidAmount > 0L) {
                            "${strings.totalToCollectLabel}: ₹0 (${strings.walletPaidTag})"
                        } else {
                            "${strings.totalToCollectLabel}: ₹$collectFromUser"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = SawariEmerald,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
            if (platformFeeInr > 0L && collectFromUser > 0L) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = SawariBlue.copy(alpha = 0.09f),
                    border = BorderStroke(1.dp, SawariBlue.copy(alpha = 0.30f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (strings.language == Sawari.com.ui.i18n.SawariLanguage.HINDI) {
                            "₹$platformFeeInr प्लेटफ़ॉर्म शुल्क यात्री से लेकर आपके वॉलेट से समायोजित होता है — आपकी पूरी कमाई आपके पास रहती है।"
                        } else {
                            "₹$platformFeeInr Platform Fee is collected from the user and adjusted from your wallet—your full earning stays with you."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

private fun dialPassengerNumber(
    context: Context,
    rawPhone: String,
    fallbackUid: String,
    unavailableMessage: String,
    dialerNotFoundMessage: String = "Phone dialer app not found on this device."
) {
    val candidate = rawPhone.ifBlank { fallbackUid }.trim()
    val cleanPhone = Sawari.com.model.formatIndianDialNumber(candidate)
    if (cleanPhone.count { it.isDigit() } < 6) {
        Toast.makeText(context, unavailableMessage, Toast.LENGTH_SHORT).show()
        return
    }
    val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleanPhone")).apply {
        if (context !is Activity) {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
    try {
        context.startActivity(dialIntent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, dialerNotFoundMessage, Toast.LENGTH_SHORT).show()
    }
}

