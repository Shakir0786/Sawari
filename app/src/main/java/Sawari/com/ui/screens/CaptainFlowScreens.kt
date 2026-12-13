package Sawari.com.ui.screens

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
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
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import Sawari.com.geo.BijnorGeoFence
import Sawari.com.ui.i18n.localizedName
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
import Sawari.com.model.calculateRideSettlement
import Sawari.com.util.SawariPaymentQrGenerator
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
import Sawari.com.ui.components.CaptainLiveSelfieCaptureDialog
import Sawari.com.ui.components.FullScreenBase64ViewerDialog
import Sawari.com.ui.components.OnDutySelfieVerificationDialog
import Sawari.com.ui.components.OtpInputField
import Sawari.com.ui.components.PickupWaitingTimerBanner
import Sawari.com.ui.components.RideQuickChatDialog
import Sawari.com.ui.components.SawariBannerAdSlot
import Sawari.com.ui.components.Sawari3DGlassCard
import androidx.compose.material.icons.rounded.Shield
import Sawari.com.safety.SAFETY_ALERT_SOS
import Sawari.com.safety.SAFETY_TRIGGER_CAPTAIN
import Sawari.com.ui.components.ActiveRideSafetyRadarMonitor
import Sawari.com.ui.components.NotificationBellTopButton
import Sawari.com.ui.components.SafetyShieldSosMenuDialog
import Sawari.com.ui.components.SosEmergencyDialog
import Sawari.com.ui.components.UserNotificationSidebarOverlay
import Sawari.com.ui.components.Vehicle3DAvatar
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
import kotlinx.coroutines.launch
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
    onVerifyOtp: (String, AuthMode) -> Unit,
    onClearOtpError: () -> Unit = {},
    onChangePhone: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = Sawari.com.ui.i18n.LocalSawariStrings.current

    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var referralCode by remember { mutableStateOf("") }
    var selectedVehicle by remember { mutableStateOf(VehicleType.BIKE) }
    var isLowSpeedEv by remember { mutableStateOf(false) }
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
                        val resendLabel = if (resendWait > 0) "${strings.resendAction} (${resendWait}s)" else strings.resendAction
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
                                enabled = !isBusy && resendWait == 0,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("captain_login_resend_otp_button")
                            ) {
                                Text(resendLabel, color = TextPrimary, maxLines = 1, softWrap = false)
                            }
                            Button(
                                onClick = { onVerifyOtp(otpInput, AuthMode.LOGIN) },
                                enabled = otpInput.length == 6 && !isBusy,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1.6f)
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
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Text(strings.selectVehicleCategory, style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VehicleType.entries.chunked(3).forEach { rowVehicles ->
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
                                repeat(3 - rowVehicles.size) {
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
                        val resendLabel = if (resendWait > 0) "${strings.resendAction} (${resendWait}s)" else strings.resendAction
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = {
                                    otpInput = ""
                                    onRequestOtp(activity, name, phone.ifBlank { phoneAuthState.phoneNumber }, selectedVehicle, authMode, true, referralCode, resolvedVehicleSubType)
                                },
                                enabled = !isBusy && resendWait == 0,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .testTag("captain_signup_resend_otp_button")
                            ) {
                                Text(resendLabel, color = TextPrimary, maxLines = 1, softWrap = false)
                            }
                            Button(
                                onClick = { onVerifyOtp(otpInput, authMode) },
                                enabled = otpInput.length == 6 && !isBusy,
                                modifier = Modifier.weight(1.6f).height(52.dp).testTag("captain_verify_otp_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = SawariAmber, contentColor = OnAmberText)
                            ) {
                                if (isBusy) CircularProgressIndicator(Modifier.size(20.dp), color = OnAmberText)
                                else Text(
                                    text = strings.verifyAndContinue,
                                    fontWeight = FontWeight.Bold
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
        selfie = selfie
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
                    text = "${captainVehicle.localizedName(strings.language)}${if (isLowSpeedEv) " • Low-Speed EV" else ""}",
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
                        placeholder = { Text("e.g. EVCH2025XXXXX") },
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
                        label = if (isLowSpeedEv) "DL Front (Opt.)" else "DL Front",
                        base64 = dlFront,
                        onPick = { launchPhotoPicker("dl_front") },
                        onPreview = { previewDialogData = "DL Front" to dlFront },
                        modifier = Modifier.weight(1f)
                    )
                    KycDocUploadTile(
                        label = if (isLowSpeedEv) "DL Back (Opt.)" else "DL Back",
                        base64 = dlBack,
                        onPick = { launchPhotoPicker("dl_back") },
                        onPreview = { previewDialogData = "DL Back" to dlBack },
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
                    label = if (isLowSpeedEv) "RC Photo (Opt.)" else "RC Photo",
                    base64 = rcPhoto,
                    onPick = { launchPhotoPicker("rc") },
                    onPreview = { previewDialogData = "RC Photo" to rcPhoto },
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
            captainName = captain.name.ifBlank { "Captain" },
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
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = Sawari.com.ui.i18n.LocalSawariStrings.current

    val status = KycStatus.fromRaw(kycRequest?.status ?: captain.kycStatus)
    val rejectionReason = kycRequest?.rejectionReason?.ifBlank { captain.rejectionReason } ?: captain.rejectionReason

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
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back, tint = TextPrimary)
                }
                Text(strings.applicationStatusTitle, style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
            }
            IconButton(onClick = onLogout) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = strings.logout, tint = SawariCoral)
            }
        }

        when (status) {
            KycStatus.PENDING -> {
                Sawari3DGlassCard(highlighted = true, accentColor = SawariAmber) {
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
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.kycPendingDesc,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = SawariAmber)
                    }
                }
            }

            KycStatus.APPROVED -> {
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

            KycStatus.REJECTED -> {
                Sawari3DGlassCard(highlighted = true, accentColor = SawariCoral) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.Cancel, contentDescription = null, tint = SawariCoral, modifier = Modifier.size(48.dp))
                        Text(
                            text = strings.kycRejectedTitle,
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
                                    text = rejectionReason.ifBlank { "Document verification unsuccessful." },
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = TextPrimary
                                )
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

            KycStatus.NOT_SUBMITTED -> {
                Button(onClick = onReuploadDocuments, modifier = Modifier.fillMaxWidth()) {
                    Text(strings.startKycVerification)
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
    onConfirmQrOnlinePayment: (String, Long) -> Unit = { _, _ -> },
    onSubmitPassengerRating: (String, Long, Boolean) -> Unit,
    onEmergencyEndRide: (String, String) -> Unit = { _, _ -> },
    onDismissCompletedRideBill: () -> Unit,
    onUpdateGps: (Double, Double) -> Unit,
    onOpenAnalytics: () -> Unit = {},
    onOpenDutyPass: () -> Unit,
    onOpenPromoWallet: () -> Unit,
    onOpenReferral: () -> Unit = {},
    onOpenAllChallenges: () -> Unit = {},
    onOpenMyChallenges: () -> Unit = {},
    onOpenSupport: (SawariRide?) -> Unit = {},
    onTriggerSafetyAlert: (SawariRide, String, String, Double, Double) -> Unit = { _, _, _, _, _ -> },
    onLogSafetyCheckSafe: (SawariRide, String, String, Double, Double) -> Unit = { _, _, _, _, _ -> },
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
    onLogout: () -> Unit,
    onBack: () -> Unit
) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val drawerScope = rememberCoroutineScope()
    var showNotificationSidebar by remember { mutableStateOf(false) }
    var showThemeStudioDialog by remember { mutableStateOf(false) }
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
            onShowMessage("Please complete your active order first.")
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
    val passRemainingText = remember(captain.dutyPassExpiresAt, captain.dutyPassPaused, captain.dutyPassRemainingMs, nowMillis) {
        val diff = captain.effectiveDutyPassRemainingMs(nowMillis)
        if (diff <= 0L) "No Active Duty Pass"
        else {
            val days = diff / 86_400_000L
            val hrs = (diff % 86_400_000L) / 3_600_000L
            val mins = (diff % 3_600_000L) / 60_000L
            if (captain.dutyPassPaused) "${days}d ${hrs}h ${mins}m saved" else "${days}d ${hrs}h ${mins}m remaining"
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
        batteryState.canReceiveNewOrders

    val incomingDispatchEntry = remember(openDispatchRequests, captain, canReceiveIncomingAlerts, operationsSettings.effectiveDispatchRadiusKm) {
        if (!canReceiveIncomingAlerts) null
        else Sawari.com.model.filterAndRankDispatchesForCaptain(
            requests = openDispatchRequests,
            captain = captain,
            configuredRadiusKm = operationsSettings.effectiveDispatchRadiusKm
        ).firstOrNull()
    }
    val incomingDispatch = incomingDispatchEntry?.first
    val incomingPickupDistanceKm = incomingDispatchEntry?.second

    val matchingOpenParcels = remember(captainParcels, captain) {
        Sawari.com.model.filterIncomingParcelsForCaptain(captainParcels, captain)
    }
    val incomingParcel = remember(matchingOpenParcels, canReceiveIncomingAlerts, incomingDispatch) {
        if (!canReceiveIncomingAlerts || incomingDispatch != null) null
        else matchingOpenParcels.firstOrNull()
    }

    var incomingCountdown by remember(incomingDispatch?.id) { mutableIntStateOf(30) }
    LaunchedEffect(incomingDispatch?.id) {
        if (incomingDispatch != null) {
            incomingCountdown = 30
            while (incomingCountdown > 0) {
                delay(1000L)
                incomingCountdown -= 1
            }
            Sawari.com.notifications.RideAlertSoundController.stopAlert(context)
            onRejectDispatch(incomingDispatch.id)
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
    var showChatDialog by remember { mutableStateOf(false) }
    var showCancelDialog by remember { mutableStateOf(false) }
    var showEmergencyEndDialog by remember { mutableStateOf(false) }
    var showPastRidesDialog by remember { mutableStateOf(false) }
    var showDutyPassRequiredDialog by remember { mutableStateOf(false) }
    var showDutyPassPausedDialog by remember { mutableStateOf(false) }
    var showNegativeWalletDialog by remember { mutableStateOf(false) }
    var showOnDutySelfieDialog by remember { mutableStateOf(false) }
    var showReachedDropConfirmDialog by remember { mutableStateOf(false) }
    var pendingQrOnlineConfirmRide by remember { mutableStateOf<Pair<SawariRide, Long>?>(null) }
    var pendingPassengerRatingRide by remember { mutableStateOf<SawariRide?>(null) }
    var passengerRatingStars by remember(pendingPassengerRatingRide?.id) { mutableIntStateOf(5) }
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

    // Continuously refresh Captain's real live GPS while On-Duty or fulfilling an active ride/order
    val shouldTrackLiveGps = captain.onlineActive || activeRide != null || activeOrderLock != null
    LaunchedEffect(shouldTrackLiveGps, activeRide?.id) {
        if (shouldTrackLiveGps) {
            while (true) {
                val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                if (fine || coarse) {
                    try {
                        val client = LocationServices.getFusedLocationProviderClient(context)
                        val tokenSource = CancellationTokenSource()
                        client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, tokenSource.token)
                            .addOnSuccessListener { loc ->
                                if (loc != null) {
                                    onUpdateGps(loc.latitude, loc.longitude)
                                } else {
                                    runCatching {
                                        client.lastLocation.addOnSuccessListener { fallbackLoc ->
                                            if (fallbackLoc != null) onUpdateGps(fallbackLoc.latitude, fallbackLoc.longitude)
                                        }
                                    }
                                }
                            }
                    } catch (_: SecurityException) {}
                }
                delay(5000L)
            }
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
            onShowMessage("Complete your active ${activeOrderLock.kind.label} first before searching for new rides.")
        } else if (batteryState.isLowBatteryBlocked) {
            onShowMessage(
                "Low battery (${batteryState.levelPercent}%). Please charge to ${Sawari.com.model.MIN_CAPTAIN_BATTERY_PERCENT_FOR_ORDERS}%+ or plug in a charger to go On-Duty."
            )
        } else if (captain.hasNegativeWalletBalance) {
            showNegativeWalletDialog = true
        } else if (isPassPausedByAdmin) {
            showDutyPassPausedDialog = true
        } else if (canGoOnline) {
            showOnDutySelfieDialog = true
        } else {
            showDutyPassRequiredDialog = true
        }
    }

    fun openSearchRideAndTriggerSeeking() {
        if (activeOrderLock != null && activeOrderLock.kind != Sawari.com.model.CaptainActiveOrderKind.REGULAR_RIDE) {
            onShowMessage("Complete your active ${activeOrderLock.kind.label} first.")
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

    var isRideSheetExpanded by remember(activeRide?.id) { mutableStateOf(true) }

    val capStrings = Sawari.com.ui.i18n.LocalSawariStrings.current
    val localizedCaptainVehicle = VehicleType.fromRaw(captain.vehicleType).localizedName(capStrings.language)
    val captainDisplayName = captain.name.trim().ifBlank { "Captain" }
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
                                    contentDescription = "Captain Avatar",
                                    modifier = Modifier.size(52.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = captain.name.ifBlank { "Captain" },
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.Verified,
                                            contentDescription = "KYC Verified",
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
                                                text = "Main Wallet",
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
                                                text = "Bonus Wallet",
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
                                    text = "3D",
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
                    NavigationDrawerItem(
                        selected = false,
                        onClick = {
                            drawerScope.launch { drawerState.close() }
                            onOpenKycCenter()
                        },
                        icon = { Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = drawerKycAccent) },
                        label = { Text("KYC & Documents", fontWeight = FontWeight.ExtraBold, color = TextPrimary) },
                        badge = {
                            Surface(shape = CircleShape, color = drawerKycSurface) {
                                Text(
                                    text = drawerKycSummary.badgeLabel,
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

                    if (activeRide == null) {
                        HorizontalDivider(color = GlassBorder, modifier = Modifier.padding(vertical = 4.dp))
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
                                        contentDescription = "Open Captain Menu",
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
                                contentDescription = "Active Order In Progress",
                                tint = SawariAmberDark,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${activeOrderLock.summaryTitle} • Complete First",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${activeOrderLock.routeSubtitle} (New orders locked until finished)",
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
                                    text = "Complete",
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
                                contentDescription = "Low Battery Protection",
                                tint = SawariCoral,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    text = "Low Battery (${batteryState.levelPercent}%) — New Orders Paused",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = SawariCoral,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "Minimum ${Sawari.com.model.MIN_CAPTAIN_BATTERY_PERCENT_FOR_ORDERS}% battery or charger needed to receive new bookings.",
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
                                openDispatchRequests = openDispatchRequests,
                                featureConfig = featureConfig,
                                captainDailyGoalInr = captainDailyGoalInr,
                                openScheduledCount = openScheduledCount,
                                openParcelCount = openParcelCount,
                                openRentalCount = openRentalCount,
                                onSaveDailyGoal = onSaveDailyGoal,
                                onOpenServiceOrders = onOpenServiceOrders,
                                allRideChallenges = allRideChallenges,
                                joinedChallenges = joinedChallenges,
                                nowMillis = nowMillis,
                                onAcceptChallenge = onAcceptChallenge,
                                kycRequest = kycRequest,
                                onOpenKycCenter = onOpenKycCenter,
                                referralSettings = referralSettings,
                                captainReferrals = captainReferrals,
                                onOpenReferral = onOpenReferral,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        CaptainMainTab.SEARCH_RIDE -> {
                            // Active Trip Seeking Mode: Top Status Strip + Strictly Constrained Non-Overlapping Map Container
                            Column(modifier = Modifier.fillMaxSize()) {
                                Surface(
                                    color = if (captain.onlineActive) SawariEmeraldSurface else CharcoalSurface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (captain.onlineActive) SawariEmerald.copy(alpha = 0.55f) else GlassBorder
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("captain_search_ride_status_bar")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                modifier = Modifier.weight(1f),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(10.dp)
                                                        .clip(CircleShape)
                                                        .background(if (captain.onlineActive) SawariEmerald else SawariCoral)
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = if (captain.onlineActive) {
                                                            capStrings.captainSeekingRidesTitle
                                                        } else {
                                                            capStrings.captainSeekingPausedTitle
                                                        },
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = if (captain.onlineActive) SawariEmeraldBright else TextPrimary,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    val totalOpenNearby = nearbyMatchingDispatchesCount + matchingOpenParcels.size
                                                    Text(
                                                        text = if (captain.onlineActive) {
                                                            "Radius: ${operationsSettings.effectiveDispatchRadiusKm} km • $totalOpenNearby open (${nearbyMatchingDispatchesCount} ride • ${matchingOpenParcels.size} parcel)"
                                                        } else {
                                                            "Go On-Duty to receive live ride & parcel requests."
                                                        },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = TextSecondary,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            if (!captain.onlineActive) {
                                                Spacer(Modifier.width(8.dp))
                                                Button(
                                                    onClick = { handleDutyToggleRequest(true) },
                                                    enabled = !isBusy,
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = SawariEmerald,
                                                        contentColor = MaterialTheme.colorScheme.onSecondary
                                                    ),
                                                    shape = RoundedCornerShape(12.dp),
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                                    modifier = Modifier
                                                        .height(44.dp)
                                                        .testTag("captain_search_go_online_button")
                                                ) {
                                                    Text(
                                                        text = capStrings.dutyOnShort,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        maxLines = 1,
                                                        softWrap = false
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
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                                    modifier = Modifier
                                                        .height(44.dp)
                                                        .testTag("captain_active_parcel_shortcut_button")
                                                ) {
                                                    Text(
                                                        text = "Active Parcel",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                }
                                            }
                                        }
                                        if (captain.onlineActive) {
                                            LinearProgressIndicator(
                                                color = SawariEmerald,
                                                trackColor = SawariEmerald.copy(alpha = 0.18f),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(3.dp)
                                                    .clip(CircleShape)
                                            )
                                        }
                                    }
                                }

                                // Strictly Constrained Live Map Container (below top UI elements, clipped to bounds)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                        .clipToBounds()
                                        .testTag("captain_constrained_map_container")
                                ) {
                                    BijnorDistrictMapView(
                                        pickupLatLng = GeoPoint(captain.lat, captain.lng),
                                        dropLatLng = null,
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
                                embedded = true
                            )
                        }

                        CaptainMainTab.RIDE_HISTORY -> {
                            CaptainRideHistoryTabScreen(
                                captainRides = captainRides,
                                captainParcelHistory = captainParcelHistory,
                                parcelSettings = featureConfig.parcelSettings,
                                onOpenSupport = { ride -> onOpenSupport(ride) },
                                onOpenAnalytics = onOpenAnalytics,
                                onSearchRides = ::openSearchRideAndTriggerSeeking,
                                onOpenParcelOrders = onOpenParcelOrders,
                                nativeAd = historyNativeAd,
                                nativeAdEnabled = adMobSettings?.canShowHistoryNativeAd == true,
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
                                    if (captain.onlineActive) {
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
            // ACTIVE RIDE LAYOUT: Strictly stacked Column (Top Header Bar -> Constrained Map Container -> Bottom Ride Sheet)
            val isAccepted = activeRide.status == RideStatus.ACCEPTED.wireValue
            val isOngoing = activeRide.status == RideStatus.ONGOING.wireValue
            val isReachedDrop = activeRide.status == RideStatus.REACHED_DROP.wireValue
            val isAwaitingPayment = activeRide.status == RideStatus.AWAITING_PAYMENT.wireValue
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
            val navTargetLat = if (isAccepted) activeRide.pickupLat else activeRide.dropLat
            val navTargetLng = if (isAccepted) activeRide.pickupLng else activeRide.dropLng
            val navButtonLabel = if (isAccepted) capStrings.navigateToPickup else capStrings.navigateToDrop

            Column(modifier = Modifier.fillMaxSize()) {
                // 1. Safe Top Header Bar (strictly ABOVE the map container — zero overlap!)
                Surface(
                    color = CharcoalSurface,
                    border = BorderStroke(1.dp, GlassBorder),
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .statusBarsPadding()
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Base64ImageThumbnail(
                                base64 = captain.selfieBase64,
                                contentDescription = "Captain Avatar",
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = when {
                                        isAwaitingPayment -> capStrings.awaitingPaymentTitle
                                        isReachedDrop -> capStrings.atDropLocationTitle
                                        isOngoing -> capStrings.rideOngoingTitle
                                        hasArrived -> capStrings.atPickupTitle
                                        else -> capStrings.headToPickupTitle
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (!isAccepted || hasArrived) SawariEmerald else SawariAmberBright,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${captain.name} • ${captain.vehicleNumber}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isOngoing || isReachedDrop) {
                                OutlinedButton(
                                    onClick = { showEmergencyEndDialog = true },
                                    enabled = !isBusy,
                                    border = BorderStroke(1.2.dp, SawariCoral),
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("captain_emergency_end_button")
                                ) {
                                    Text(
                                        text = capStrings.endTripAction,
                                        color = SawariCoral,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                            Button(
                                onClick = { showSosDialog = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SawariCoral,
                                    contentColor = Color.White
                                ),
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("captain_sos_emergency_button")
                            ) {
                                Icon(Icons.Rounded.Shield, contentDescription = "Safety Shield / SOS", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "Safety SOS",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                // 2. Strictly Constrained Live Active Ride Map Container (below Top Bar, above Bottom Sheet)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clipToBounds()
                        .testTag("captain_active_ride_map_container")
                ) {
                    BijnorDistrictMapView(
                        pickupLatLng = GeoPoint(activeRide.pickupLat, activeRide.pickupLng),
                        dropLatLng = GeoPoint(activeRide.dropLat, activeRide.dropLng),
                        routePoints = activeRideRoutePoints,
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
                }

                // 3. Collapsible / Minimizable Bottom Active Ride Sheet (below map — zero overlap!)
                Surface(
                    color = CharcoalSurface,
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    border = BorderStroke(1.dp, GlassBorder),
                    shadowElevation = 16.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                    // Tappable Drag Handle & Expand / Full-Map Toggle Bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { isRideSheetExpanded = !isRideSheetExpanded }
                            .padding(vertical = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(42.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(GlassBorder)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeRide.passengerName.ifBlank { "Passenger" },
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isAccepted) "Pickup: $cleanPickupLabel" else "Drop: $cleanDropLabel",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        val effectivePassengerPhone = activeRide.passengerPhone.ifBlank { activeRide.passengerUid }
                        val canCallPassenger = effectivePassengerPhone.count { it.isDigit() } >= 6
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    dialPassengerNumber(
                                        context = context,
                                        rawPhone = activeRide.passengerPhone,
                                        fallbackUid = activeRide.passengerUid,
                                        unavailableMessage = capStrings.passengerPhoneUnavailable
                                    )
                                },
                                enabled = canCallPassenger,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (canCallPassenger) SawariEmerald.copy(alpha = 0.18f)
                                        else ElevatedCard
                                    )
                                    .testTag("captain_call_passenger_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Call,
                                    contentDescription = capStrings.callPassenger,
                                    tint = if (canCallPassenger) SawariEmerald else TextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            OutlinedButton(
                                onClick = { showChatDialog = true },
                                border = BorderStroke(1.dp, SawariAmber),
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("captain_ride_chat_button")
                            ) {
                                Icon(Icons.Rounded.ChatBubble, contentDescription = capStrings.chatLabel, tint = SawariAmberBright, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (activeRideMessages.isNotEmpty()) "${capStrings.chatLabel} (${activeRideMessages.size})" else capStrings.chatLabel,
                                    color = SawariAmberBright,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            Surface(
                                onClick = { isRideSheetExpanded = !isRideSheetExpanded },
                                shape = CircleShape,
                                color = ElevatedCard,
                                border = BorderStroke(1.dp, GlassBorder),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("captain_toggle_map_sheet_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isRideSheetExpanded) capStrings.fullMap else capStrings.detailsLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Icon(
                                        imageVector = if (isRideSheetExpanded) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                                        contentDescription = if (isRideSheetExpanded) "Minimize to Full Map" else "Expand Ride Details",
                                        tint = TextPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Prominent 1-Tap Blue Google Maps Navigation Button (Visible while navigating to Pickup or Drop)
                    if (!isAwaitingPayment) {
                        Button(
                            onClick = { launchGoogleMapsNavigation(context, navTargetLat, navTargetLng) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SawariBlue,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("captain_google_maps_nav_button")
                        ) {
                            Icon(Icons.Rounded.Navigation, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(navButtonLabel, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    if (isRideSheetExpanded) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 360.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (captain.isEffectivelySuspended) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = SawariCoral.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, SawariCoral),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Account Suspended — Finish this active ride safely. Access locks afterward.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SawariCoral,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            // Live 3-Minute Free Waiting Countdown & Auto-Charge Banner
                            PickupWaitingTimerBanner(ride = activeRide, fareSettings = fareSettings)

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ElevatedCard,
                                border = BorderStroke(1.dp, GlassBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val displayPhone = activeRide.passengerPhone.ifBlank { activeRide.passengerUid }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = activeRide.passengerName.ifBlank { "Passenger" },
                                                style = MaterialTheme.typography.titleSmall,
                                                color = TextPrimary,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (displayPhone.isNotBlank()) {
                                                Text(
                                                    text = displayPhone,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = SawariEmerald,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Button(
                                            onClick = {
                                                dialPassengerNumber(
                                                    context = context,
                                                    rawPhone = activeRide.passengerPhone,
                                                    fallbackUid = activeRide.passengerUid,
                                                    unavailableMessage = capStrings.passengerPhoneUnavailable
                                                )
                                            },
                                            enabled = displayPhone.count { it.isDigit() } >= 6,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = SawariEmerald,
                                                contentColor = MaterialTheme.colorScheme.onSecondary
                                            ),
                                            shape = CircleShape,
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("captain_call_passenger_detail_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Call,
                                                contentDescription = capStrings.callPassenger,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = capStrings.callLabel,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Text("Pickup: $cleanPickupLabel", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    Text("Drop: $cleanDropLabel", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                            }

                            CaptainFareBreakdownCard(
                                totalRideFare = activeRide.totalRideFareInr,
                                captainEarningInr = activeRide.effectiveCaptainEarningInr,
                                platformFeeInr = activeRide.platformFeeInr,
                                promoDiscount = activeRide.discountInr,
                                promoCode = activeRide.promoCode,
                                walletPaidAmount = activeRide.walletPaidAmount,
                                collectFromUser = activeRide.effectiveCashToPayInr,
                                distanceKm = activeRide.distanceKm,
                                waitingChargeInr = activeRide.waitingChargeInr
                            )

                        }
                    }

                    // Primary Trip Action Controls (Always visible even when sheet is collapsed)
                    if (isAccepted) {
                        if (!hasArrived) {
                            Button(
                                onClick = {
                                    onArrivedAtPickup(activeRide)
                                    otpInput = ""
                                    otpErrorMessage = null
                                    showOtpModal = true
                                },
                                enabled = isWithinPickupProximity && !isBusy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .testTag("captain_arrived_pickup_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SawariEmerald,
                                    contentColor = MaterialTheme.colorScheme.onSecondary,
                                    disabledContainerColor = ElevatedCard,
                                    disabledContentColor = TextSecondary
                                )
                            ) {
                                Icon(
                                    imageVector = if (isWithinPickupProximity) Icons.Rounded.MyLocation else Icons.Rounded.Lock,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (isWithinPickupProximity) {
                                        capStrings.arrivedAtPickupCta
                                    } else {
                                        "${capStrings.arrivedAtPickupCta} ($formattedDistanceAway)"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    otpErrorMessage = null
                                    showOtpModal = true
                                },
                                enabled = !isBusy,
                                modifier = Modifier
                                    .weight(1.5f)
                                    .height(48.dp)
                                    .testTag("captain_enter_otp_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = SawariAmber, contentColor = OnAmberText)
                            ) {
                                Text(capStrings.enter4DigitOtp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { showCancelDialog = true },
                                enabled = !isBusy,
                                border = BorderStroke(1.dp, SawariCoral),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("captain_cancel_ride_button")
                            ) {
                                Text(capStrings.cancel, color = SawariCoral, fontWeight = FontWeight.Bold)
                            }
                        }
                    } else if (isOngoing) {
                        Button(
                            onClick = { showReachedDropConfirmDialog = true },
                            enabled = !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("captain_reached_drop_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SawariAmber, contentColor = OnAmberText)
                        ) {
                            Icon(Icons.Rounded.Flag, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(capStrings.reachedDropLocation, fontWeight = FontWeight.Bold)
                        }
                    } else if (isReachedDrop) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SawariEmerald.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, SawariEmerald.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SawariEmerald, modifier = Modifier.size(18.dp))
                                Text(
                                    text = capStrings.atDropLocationTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SawariEmerald,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Button(
                            onClick = { onProceedToPayment(activeRide.id) },
                            enabled = !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("captain_complete_ride_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SawariEmerald,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            )
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(capStrings.completeRideCta, fontWeight = FontWeight.Bold)
                        }
                    } else if (isAwaitingPayment) {
                        val cashDue = activeRide.effectiveCashToPayInr
                        val cashPreview = remember(
                            activeRide.id,
                            activeRide.fareInr,
                            activeRide.walletPaidAmount,
                            activeRide.onlinePaidAmount,
                            cashDue,
                            operationsSettings
                        ) {
                            calculateRideSettlement(
                                baseFareInr = activeRide.effectiveCaptainEarningInr,
                                platformFeeInr = activeRide.platformFeeInr,
                                discountInr = activeRide.discountInr,
                                walletPaidInr = activeRide.walletPaidAmount,
                                cashToCollectInr = cashDue,
                                onlinePaidInr = activeRide.onlinePaidAmount,
                                operationsSettings = operationsSettings
                            )
                        }
                        val onlinePreview = remember(
                            activeRide.id,
                            activeRide.fareInr,
                            activeRide.walletPaidAmount,
                            activeRide.onlinePaidAmount,
                            cashDue,
                            operationsSettings
                        ) {
                            calculateRideSettlement(
                                baseFareInr = activeRide.effectiveCaptainEarningInr,
                                platformFeeInr = activeRide.platformFeeInr,
                                discountInr = activeRide.discountInr,
                                walletPaidInr = activeRide.walletPaidAmount,
                                cashToCollectInr = 0L,
                                onlinePaidInr = activeRide.onlinePaidAmount + cashDue,
                                operationsSettings = operationsSettings
                            )
                        }
                        val qrBitmap = remember(activeRide.id, cashDue) {
                            if (cashDue > 0L) {
                                val payload = SawariPaymentQrGenerator.buildRidePaymentQrPayload(
                                    rideId = activeRide.id,
                                    amountInr = cashDue
                                )
                                SawariPaymentQrGenerator.generateQrBitmap(payload, sizePx = 440)
                            } else {
                                null
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 390.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // 1. Bill Summary Card
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = SawariEmerald.copy(alpha = 0.10f),
                                border = BorderStroke(1.5.dp, SawariEmerald),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("captain_payment_summary_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(Icons.Rounded.Payments, contentDescription = null, tint = SawariEmerald, modifier = Modifier.size(20.dp))
                                            Text(
                                                text = capStrings.syncPaymentSummary,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = TextPrimary,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                        Surface(
                                            shape = CircleShape,
                                            color = SawariEmerald.copy(alpha = 0.18f)
                                        ) {
                                            Text(
                                                text = if (cashDue > 0L) "Bill ₹$cashDue" else "Paid Online",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = SawariEmerald,
                                                fontWeight = FontWeight.ExtraBold,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Total Ride Bill", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                        Text("₹${activeRide.fareInr}", style = MaterialTheme.typography.bodyMedium, color = TextPrimary, fontWeight = FontWeight.ExtraBold)
                                    }
                                    if (activeRide.discountInr > 0L) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(capStrings.promoDiscountLabel, style = MaterialTheme.typography.bodySmall, color = SawariAmberBright)
                                            Text("-₹${activeRide.discountInr}", style = MaterialTheme.typography.bodySmall, color = SawariAmberBright, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    if (activeRide.walletPaidAmount > 0L) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(capStrings.paidViaWalletLabel, style = MaterialTheme.typography.bodySmall, color = SawariBlue)
                                            Text("-₹${activeRide.walletPaidAmount}", style = MaterialTheme.typography.bodySmall, color = SawariBlue, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    if (activeRide.onlinePaidAmount > 0L) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("Paid Online", style = MaterialTheme.typography.bodySmall, color = SawariBlue)
                                            Text("-₹${activeRide.onlinePaidAmount}", style = MaterialTheme.typography.bodySmall, color = SawariBlue, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    HorizontalDivider(color = SawariEmerald.copy(alpha = 0.30f))
                                    Text(
                                        text = if (cashDue > 0L) {
                                            "Collect ₹$cashDue (Cash OR Online QR)"
                                        } else {
                                            "${capStrings.totalToCollectLabel}: ₹0 (${capStrings.walletPaidTag})"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = SawariEmerald,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }

                            // 2. Automatic Exact-Amount Payment QR Code Card (when cashDue > 0)
                            if (cashDue > 0L && qrBitmap != null) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = CharcoalSurface,
                                    border = BorderStroke(1.2.dp, SawariBlue.copy(alpha = 0.55f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("captain_ride_payment_qr_card")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = SawariBlue, modifier = Modifier.size(20.dp))
                                                Text(
                                                    text = "Auto QR Code • ₹$cashDue",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = TextPrimary,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                            }
                                            Surface(
                                                shape = CircleShape,
                                                color = SawariBlue.copy(alpha = 0.16f)
                                            ) {
                                                Text(
                                                    text = "Sawari Online",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = SawariBlue,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = Color.White,
                                            border = BorderStroke(1.dp, GlassBorder),
                                            modifier = Modifier.size(164.dp)
                                        ) {
                                            Image(
                                                bitmap = qrBitmap.asImageBitmap(),
                                                contentDescription = "Scan QR code to pay ₹$cashDue online to Sawari",
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(8.dp)
                                            )
                                        }
                                        Text(
                                            text = "User ₹$cashDue ka QR scan karke Online (GPay/PhonePe/Paytm/Razorpay) pay kar sakta hai ya Cash de sakta hai.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }

                            // 3. Captain's Transparent Per-Ride Earning Breakdown (Cash vs Online)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ElevatedCard,
                                border = BorderStroke(1.dp, SawariAmber.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("captain_expected_earning_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = "Is Ride Par Aapko Kitna Milega (Your Earning)",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = SawariAmberBright,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    if (cashDue > 0L) {
                                        val onlineNetCredit = onlinePreview.walletEarningCreditInr + onlinePreview.promoCreditInr
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(
                                                text = "Online (QR/App) -> Wallet Credit",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextPrimary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "+₹$onlineNetCredit",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = SawariEmerald,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                        Text(
                                            text = "Platform fee + commission: ₹${onlinePreview.sawariRetainedInr} (${operationsSettings.onlineCreditSummaryLabel(activeRide.platformFeeInr)})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                        HorizontalDivider(color = GlassBorder)
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(
                                                text = "Cash -> Net Earning (Wallet -₹${cashPreview.platformFeeDebitInr})",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextPrimary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "₹${cashPreview.captainNetRideEarningInr}",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = SawariEmerald,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                        Text(
                                            text = "Keep ₹$cashDue Cash • Wallet deduction: ₹${cashPreview.platformFeeDebitInr} (${operationsSettings.cashDebitSummaryLabel(activeRide.platformFeeInr)})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                    } else {
                                        val onlineNetCredit = onlinePreview.walletEarningCreditInr + onlinePreview.promoCreditInr
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(
                                                text = "Credited to Your Wallet",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextPrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "+₹$onlineNetCredit",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = SawariEmerald,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                        if (onlinePreview.sawariRetainedInr > 0L) {
                                            Text(
                                                text = "After ₹${onlinePreview.sawariRetainedInr} platform fee & commission.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 4. Dual Settlement Actions: Collect Cash OR Confirm Online QR Payment
                        Button(
                            onClick = { onCollectAmount(activeRide.id) },
                            enabled = !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("captain_collect_amount_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SawariEmerald,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            )
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (cashDue > 0L) "Collect ₹$cashDue Cash & Complete" else capStrings.collectAmountFinishCta,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        if (cashDue > 0L) {
                            OutlinedButton(
                                onClick = { pendingQrOnlineConfirmRide = activeRide to cashDue },
                                enabled = !isBusy,
                                border = BorderStroke(1.5.dp, SawariBlue),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("captain_confirm_qr_online_button")
                            ) {
                                Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = SawariBlue, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Online QR Paid (₹$cashDue) • Credit +₹${onlinePreview.walletEarningCreditInr + onlinePreview.promoCreditInr}",
                                    color = SawariBlue,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
            } // End Active Ride Column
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
            subtitle = "Your latest Captain updates",
            emptyBody = "You're all caught up! Admin updates, bonus alerts, and ride notices will appear here.",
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

    // Incoming Dispatch Request Alert Popup with 30-second countdown (clean horizontal pill, zero raw coordinates)
    if (incomingDispatch != null) {
        val cleanReqPickup = BijnorGeoFence.sanitizeLocationLabel(
            rawLabel = incomingDispatch.pickupAddress,
            lat = incomingDispatch.pickupLat,
            lng = incomingDispatch.pickupLng,
            isPickup = true
        )
        val cleanReqDrop = BijnorGeoFence.sanitizeLocationLabel(
            rawLabel = incomingDispatch.dropAddress,
            lat = incomingDispatch.dropLat,
            lng = incomingDispatch.dropLng,
            isPickup = false
        )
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
                        text = capStrings.incomingRideTitle,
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
                            text = "${incomingCountdown}s",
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
                val reqCategory = BookingCategory.fromRaw(incomingDispatch.bookingCategory, incomingDispatch.vehicleType)
                val localizedCatName = reqCategory.localizedName(capStrings.language)
                val categoryPillText = if (reqCategory.isSharing) {
                    "$localizedCatName • ${incomingDispatch.seatsCount} ${if (incomingDispatch.seatsCount == 1) capStrings.seatLabel else capStrings.seatsLabel}"
                } else {
                    localizedCatName
                }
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
                                text = categoryPillText,
                                style = MaterialTheme.typography.labelMedium,
                                color = SawariAmberBright,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                        if (incomingPickupDistanceKm != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = SawariEmeraldSurface,
                                border = BorderStroke(1.dp, SawariEmerald)
                            ) {
                                Text(
                                    text = "${"%.1f".format(incomingPickupDistanceKm)} ${capStrings.kmAwaySuffix}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SawariEmerald,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                    Text("${capStrings.pickupPoint}: $cleanReqPickup", color = TextPrimary, fontWeight = FontWeight.Medium)
                    Text("${capStrings.dropDestination}: $cleanReqDrop", color = TextSecondary)
                    CaptainFareBreakdownCard(
                        totalRideFare = incomingDispatch.totalRideFareInr,
                        captainEarningInr = incomingDispatch.effectiveCaptainEarningInr,
                        platformFeeInr = incomingDispatch.platformFeeInr,
                        promoDiscount = incomingDispatch.discountInr,
                        promoCode = incomingDispatch.promoCode,
                        walletPaidAmount = incomingDispatch.walletPaidAmount,
                        collectFromUser = incomingDispatch.effectiveCashToPayInr,
                        distanceKm = incomingDispatch.distanceKm
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        Sawari.com.notifications.RideAlertSoundController.stopAlert(context)
                        onAcceptDispatch(incomingDispatch)
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SawariEmerald,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    ),
                    modifier = Modifier.testTag("accept_ride_button")
                ) {
                    Text(capStrings.acceptRide, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        Sawari.com.notifications.RideAlertSoundController.stopAlert(context)
                        onRejectDispatch(incomingDispatch.id)
                    },
                    enabled = !isBusy,
                    border = BorderStroke(1.dp, SawariCoral),
                    modifier = Modifier.testTag("reject_ride_button")
                ) {
                    Text(capStrings.rejectRide, color = SawariCoral)
                }
            }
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
                        text = "Incoming Parcel Request",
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
                            text = "${incomingParcelCountdown}s",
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
                                text = "${incomingParcel.effectiveVehicleDisplayName} • ${incomingParcel.itemCategory}",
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
                                text = "${String.format(Locale.US, "%.1f", incomingParcel.distanceKm)} km",
                                style = MaterialTheme.typography.labelMedium,
                                color = SawariEmerald,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                    Text(
                        text = buildString {
                            append("Weight: ${incomingParcel.effectiveWeightLabel}")
                            if (incomingParcel.dimensionsLabel.isNotBlank()) {
                                append(" • Size: ${incomingParcel.dimensionsLabel}")
                            }
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = SawariBlue,
                        fontWeight = FontWeight.Bold
                    )
                    Text("${capStrings.pickupPoint}: ${incomingParcel.pickupAddress}", color = TextPrimary, fontWeight = FontWeight.Medium)
                    Text("${capStrings.dropDestination}: ${incomingParcel.dropAddress}", color = TextSecondary)
                    Text(
                        text = "Sender: ${incomingParcel.senderName} • Receiver: ${incomingParcel.receiverName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    if (incomingParcel.instructions.isNotBlank()) {
                        Text(
                            text = "Note: ${incomingParcel.instructions}",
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
                                    text = "Your Earning (Per-km)",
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
                                text = "Collect Cash: ₹${incomingParcel.fareInr} • Base Fare (-₹$popupBaseFare) deducts from wallet on delivery",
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
                    Text("Accept Parcel", fontWeight = FontWeight.Bold)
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

    // 4-Digit Ride Start OTP Dialog
    if (showOtpModal && activeRide != null) {
        AlertDialog(
            onDismissRequest = {
                otpErrorMessage = null
                showOtpModal = false
            },
            containerColor = CharcoalSurface,
            title = { Text(capStrings.enterPassengerOtpTitle, color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Passenger se 4-digit Ride OTP pooch kar verify karein taaki ride start ho sake.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    OtpInputField(
                        otpValue = otpInput,
                        onOtpChange = {
                            otpInput = it
                            otpErrorMessage = null
                        },
                        expectedLength = 4,
                        label = capStrings.enter4DigitOtp,
                        testTag = "captain_ride_otp_input"
                    )
                    if (!otpErrorMessage.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SawariCoralSurface,
                            border = BorderStroke(1.dp, SawariCoral),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("captain_ride_otp_error")
                        ) {
                            Text(
                                text = otpErrorMessage.orEmpty(),
                                style = MaterialTheme.typography.labelMedium,
                                color = SawariCoral,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onVerifyOtpAndStart(activeRide, otpInput) { result ->
                            if (result.isSuccess) {
                                otpInput = ""
                                otpErrorMessage = null
                                showOtpModal = false
                            } else {
                                otpErrorMessage = result.exceptionOrNull()?.localizedMessage
                                    ?.takeIf { it.isNotBlank() }
                                    ?: "Invalid OTP"
                            }
                        }
                    },
                    enabled = otpInput.length == 4 && !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SawariEmerald,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    ),
                    modifier = Modifier.testTag("confirm_ride_otp_button")
                ) {
                    Text(capStrings.startRideCta, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        otpErrorMessage = null
                        showOtpModal = false
                    }
                ) {
                    Text(capStrings.cancel, color = TextSecondary)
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
                    Text("Duty Pass Required", color = TextPrimary, fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Text(
                    text = "Please buy a Duty Pass first to go On Duty.",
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
                    Text("Buy Duty Pass", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showDutyPassRequiredDialog = false },
                    modifier = Modifier.testTag("duty_pass_gate_cancel_button")
                ) {
                    Text("Cancel", color = TextSecondary)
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
                    Text("Duty Pass Paused", color = SawariCoral, fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Your Duty Pass has been paused by Admin. Please contact Support.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                    if (captain.dutyPassRemainingMs > 0L) {
                        Text(
                            text = "Unused pass balance preserved: $passRemainingText",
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
                    Text("Contact Support", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showDutyPassPausedDialog = false },
                    modifier = Modifier.testTag("duty_pass_paused_close_button")
                ) {
                    Text("Close", color = TextSecondary)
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

    // Confirm Online QR Payment dialog so Captain verifies passenger's QR payment before settling
    val qrConfirmPair = pendingQrOnlineConfirmRide
    if (qrConfirmPair != null) {
        val (qrRide, qrAmount) = qrConfirmPair
        val expectedCredit = operationsSettings.resolveOnlineRideCaptainCreditInr(
            onlinePaidAmountInr = qrRide.walletPaidAmount + qrRide.onlinePaidAmount + qrAmount,
            fallbackPlatformFeeInr = qrRide.platformFeeInr
        )
        AlertDialog(
            onDismissRequest = { pendingQrOnlineConfirmRide = null },
            containerColor = CharcoalSurface,
            title = {
                Text(
                    text = "Confirm Online QR Payment",
                    color = TextPrimary,
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Text(
                    text = "Kya passenger ne ₹$qrAmount Sawari QR par Online pay kar diya hai?\n\nConfirm karne par ₹$expectedCredit aapke Captain Wallet mein credit ho jayega (Platform fee + % katne ke baad).",
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingQrOnlineConfirmRide = null
                        onConfirmQrOnlinePayment(qrRide.id, qrAmount)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SawariBlue, contentColor = Color.White),
                    modifier = Modifier.testTag("confirm_qr_online_yes_button")
                ) {
                    Text("Yes, Paid Online", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { pendingQrOnlineConfirmRide = null },
                    modifier = Modifier.testTag("confirm_qr_online_cancel_button")
                ) {
                    Text(capStrings.cancel, color = TextSecondary)
                }
            }
        )
    }

    // Green Tick Congratulations Popup after ride payment settles (Cash OR Online QR / Razorpay)
    if (completedRideBill != null) {
        val ride = completedRideBill.ride
        val cleanBillPickup = BijnorGeoFence.sanitizeLocationLabel(ride.pickupAddress, ride.pickupLat, ride.pickupLng, true)
        val cleanBillDrop = BijnorGeoFence.sanitizeLocationLabel(ride.dropAddress, ride.dropLat, ride.dropLng, false)
        val totalWalletCredited = completedRideBill.walletCreditedInr + completedRideBill.promoCreditedInr
        AlertDialog(
            onDismissRequest = {
                pendingPassengerRatingRide = ride
                onDismissCompletedRideBill()
            },
            containerColor = CharcoalSurface,
            title = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .clip(CircleShape)
                            .background(SawariEmerald.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = capStrings.collectedCta,
                            tint = SawariEmerald,
                            modifier = Modifier.size(42.dp)
                        )
                    }
                    Text(
                        text = capStrings.congratulationsTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = SawariEmerald,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = capStrings.rideCompletedSettled,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Prominent Per-Ride Captain Earnings Card (Cash OR Online)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = SawariEmerald.copy(alpha = 0.14f),
                        border = BorderStroke(1.5.dp, SawariEmerald),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("captain_completed_ride_net_earning_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Is Ride Par Aapko Mila",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = if (completedRideBill.isOnlineSettled) SawariBlue.copy(alpha = 0.20f) else SawariAmber.copy(alpha = 0.20f)
                                ) {
                                    Text(
                                        text = completedRideBill.paymentMethodLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (completedRideBill.isOnlineSettled) SawariBlue else SawariAmberBright,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(
                                text = "₹${completedRideBill.captainNetRideEarningInr}",
                                style = MaterialTheme.typography.headlineMedium,
                                color = SawariEmerald,
                                fontWeight = FontWeight.ExtraBold
                            )
                            HorizontalDivider(color = SawariEmerald.copy(alpha = 0.30f))
                            if (completedRideBill.isOnlineSettled) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("User Paid Online", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    Text("₹${ride.totalOnlineOrWalletPaidInr}", style = MaterialTheme.typography.labelSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                                }
                                if (completedRideBill.sawariRetainedInr > 0L) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Platform Fee + Commission", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                        Text("-₹${completedRideBill.sawariRetainedInr}", style = MaterialTheme.typography.labelSmall, color = SawariAmberBright, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Credited to Your Wallet", style = MaterialTheme.typography.labelMedium, color = SawariEmerald, fontWeight = FontWeight.ExtraBold)
                                    Text("+₹$totalWalletCredited", style = MaterialTheme.typography.labelMedium, color = SawariEmerald, fontWeight = FontWeight.ExtraBold)
                                }
                            } else {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Cash Collected", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    Text("₹${completedRideBill.cashToCollectInr}", style = MaterialTheme.typography.labelSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                                }
                                if (completedRideBill.platformFeeAdjustedInr > 0L) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Deducted from Wallet (Fee + %)", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                        Text("-₹${completedRideBill.platformFeeAdjustedInr}", style = MaterialTheme.typography.labelSmall, color = SawariCoral, fontWeight = FontWeight.Bold)
                                    }
                                }
                                if (completedRideBill.walletCreditedInr > 0L) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Online/Wallet Share Credited", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                        Text("+₹${completedRideBill.walletCreditedInr}", style = MaterialTheme.typography.labelSmall, color = SawariEmerald, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Net Ride Earning", style = MaterialTheme.typography.labelMedium, color = SawariEmerald, fontWeight = FontWeight.ExtraBold)
                                    Text("₹${completedRideBill.captainNetRideEarningInr}", style = MaterialTheme.typography.labelMedium, color = SawariEmerald, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                            Text(
                                text = "Updated Captain Wallet Balance: ${formatSignedInr(completedRideBill.newCaptainWalletBalance)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SawariBlue,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Text(
                        text = "Passenger: ${ride.passengerName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "$cleanBillPickup -> $cleanBillDrop",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    CaptainFareBreakdownCard(
                        totalRideFare = ride.totalRideFareInr,
                        captainEarningInr = ride.effectiveCaptainEarningInr,
                        platformFeeInr = ride.platformFeeInr,
                        promoDiscount = ride.discountInr,
                        promoCode = ride.promoCode,
                        walletPaidAmount = ride.totalOnlineOrWalletPaidInr,
                        collectFromUser = ride.effectiveCashToPayInr,
                        distanceKm = ride.distanceKm,
                        waitingChargeInr = ride.waitingChargeInr
                    )
                    if (completedRideBill.walletCreditedInr > 0L) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SawariEmerald.copy(alpha = 0.14f),
                            border = BorderStroke(1.5.dp, SawariEmerald),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("captain_wallet_credited_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = SawariEmerald, modifier = Modifier.size(20.dp))
                                Text(
                                    text = "₹${completedRideBill.walletCreditedInr} Added to Your Wallet!",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = SawariEmerald,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                    if (completedRideBill.platformFeeAdjustedInr > 0L && completedRideBill.cashToCollectInr > 0L) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SawariBlue.copy(alpha = 0.10f),
                            border = BorderStroke(1.dp, SawariBlue.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Cash Ride Settlement: ₹${completedRideBill.platformFeeAdjustedInr} deducted from your wallet. Current Balance: ${formatSignedInr(completedRideBill.newCaptainWalletBalance)}.",
                                style = MaterialTheme.typography.labelSmall,
                                color = SawariBlue,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                    if (completedRideBill.autoOffDutyTriggered) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SawariCoral.copy(alpha = 0.14f),
                            border = BorderStroke(1.5.dp, SawariCoral),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("captain_auto_off_duty_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Warning, contentDescription = null, tint = SawariCoral, modifier = Modifier.size(20.dp))
                                Text(
                                    text = "Auto Off-Duty Triggered: Your wallet (${formatSignedInr(completedRideBill.newCaptainWalletBalance)}) dropped below the ${formatSignedInr(completedRideBill.maxNegativeLimitInr)} limit. Please top up to ₹0 or positive before going On-Duty again.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SawariCoral,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    if (completedRideBill.promoCreditedInr > 0L) {
                        Text(
                            text = "₹${completedRideBill.promoCreditedInr} promo discount has been automatically credited to your Promo Wallet.",
                            style = MaterialTheme.typography.labelMedium,
                            color = SawariAmberBright
                        )
                    }
                    if (completedRideBill.emergencyEnded) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SawariCoral.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, SawariCoral),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Emergency End Trip logged for Admin review (${ride.emergencyEndReason.ifBlank { "Early termination" }}).",
                                style = MaterialTheme.typography.labelSmall,
                                color = SawariCoral,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                    if (completedRideBill.challengeRewardGranted) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SawariEmerald.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, SawariEmerald)
                        ) {
                            Text(
                                text = "Ride Challenge Completed! 24-Hour Free Duty Pass Credited!",
                                style = MaterialTheme.typography.labelLarge,
                                color = SawariEmerald,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    } else if (completedRideBill.challengeProgressText.isNotBlank()) {
                        Text(
                            text = completedRideBill.challengeProgressText,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingPassengerRatingRide = ride
                        onDismissCompletedRideBill()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SawariEmerald,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("captain_congrats_collected_button")
                ) {
                    Text(capStrings.collectedCta, fontWeight = FontWeight.ExtraBold)
                }
            }
        )
    }

    // Quick Passenger Rating Prompt after Captain taps "Collected" -> returns cleanly to On Duty / Searching
    val rideToRate = pendingPassengerRatingRide
    if (rideToRate != null) {
        AlertDialog(
            onDismissRequest = {
                pendingPassengerRatingRide = null
                onSubmitPassengerRating(rideToRate.id, 0L, true)
            },
            containerColor = CharcoalSurface,
            title = {
                Text(
                    text = capStrings.ratePassengerTitle,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "${capStrings.paymentSettledRatePrompt} ${rideToRate.passengerName.ifBlank { "" }}?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (star in 1..5) {
                            IconButton(
                                onClick = { passengerRatingStars = star },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = if (star <= passengerRatingStars) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                    contentDescription = "$star Star",
                                    tint = SawariAmber,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingPassengerRatingRide = null
                        onSubmitPassengerRating(rideToRate.id, passengerRatingStars.toLong(), false)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SawariEmerald,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    ),
                    modifier = Modifier.testTag("captain_submit_passenger_rating_button")
                ) {
                    Text(capStrings.submitRatingOnly, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        pendingPassengerRatingRide = null
                        onSubmitPassengerRating(rideToRate.id, 0L, true)
                    },
                    modifier = Modifier.testTag("captain_skip_passenger_rating_button")
                ) {
                    Text(capStrings.skip, color = TextSecondary, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }

    if (showChatDialog && activeRide != null) {
        RideQuickChatDialog(
            otherPartyName = activeRide.passengerName,
            currentRole = "CAPTAIN",
            messages = activeRideMessages,
            onSendMessage = { txt -> onSendChatMessage(activeRide.id, txt) },
            onDismiss = { showChatDialog = false }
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

    ActiveRideSafetyRadarMonitor(
        activeRide = activeRide,
        isCaptain = true,
        liveVehicleLocation = GeoPoint(captain.lat, captain.lng),
        plannedRoutePoints = activeRideRoutePoints,
        onEscalateAlert = onTriggerSafetyAlert,
        onLogSafe = onLogSafetyCheckSafe
    )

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
                                        text = pastRide.passengerName.ifBlank { "Rider" },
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
                    Text(
                        text = "${capStrings.captainWallet}: ${captain.formattedPromoWalletBalance}",
                        style = MaterialTheme.typography.titleMedium,
                        color = SawariCoral,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = capStrings.negativeWalletBody,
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
            captainName = captain.name,
            registeredKycSelfieBase64 = captain.selfieBase64,
            onVerificationFinished = { result ->
                showOnDutySelfieDialog = false
                onOnDutySelfieVerificationResult(result)
            },
            onDismiss = { showOnDutySelfieDialog = false }
        )
    }
}

private fun launchGoogleMapsNavigation(context: Context, lat: Double, lng: Double) {
    val navUri = Uri.parse("google.navigation:q=$lat,$lng&mode=d")
    val mapsIntent = Intent(Intent.ACTION_VIEW, navUri).apply {
        setPackage("com.google.android.apps.maps")
    }
    try {
        context.startActivity(mapsIntent)
    } catch (_: ActivityNotFoundException) {
        val geoUri = Uri.parse("geo:$lat,$lng?q=$lat,$lng")
        val geoIntent = Intent(Intent.ACTION_VIEW, geoUri)
        try {
            context.startActivity(geoIntent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "Google Maps app not installed", Toast.LENGTH_SHORT).show()
        }
    }
}

@Composable
private fun EmergencyEndTripDialog(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirmEnd: (String) -> Unit
) {
    val presets = listOf(
        "Vehicle breakdown",
        "Passenger requested early stop",
        "Route blocked / unsafe",
        "Medical / Personal emergency"
    )
    var selectedReason by remember { mutableStateOf(presets.first()) }
    var customReason by remember { mutableStateOf("") }
    val finalReason = customReason.trim().ifBlank { selectedReason }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CharcoalSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Warning, contentDescription = null, tint = SawariCoral)
                Text("Emergency End Trip", color = SawariCoral, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Select a mandatory reason. This ride will be completed immediately, wallet fare settled, and flagged for Admin review.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                presets.forEach { preset ->
                    val isSel = selectedReason == preset && customReason.isBlank()
                    Surface(
                        onClick = {
                            selectedReason = preset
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
                    label = { Text("Or enter specific reason") },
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
                Text("End Trip Now", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Back", color = TextSecondary)
            }
        }
    )
}

@Composable
private fun CaptainFareBreakdownCard(
    totalRideFare: Long,
    captainEarningInr: Long = totalRideFare,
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
                    text = "${strings.yourEarningLabel} ($distanceKm km)",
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
    unavailableMessage: String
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
        Toast.makeText(context, "Phone dialer app not found on this device.", Toast.LENGTH_SHORT).show()
    }
}

