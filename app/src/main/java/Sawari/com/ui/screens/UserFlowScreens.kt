package Sawari.com.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Translate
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import Sawari.com.geo.BijnorGeoFence
import Sawari.com.geo.BijnorRoutingService
import Sawari.com.ui.i18n.localizedName
import Sawari.com.ui.i18n.tr
import Sawari.com.geo.GeoPoint
import Sawari.com.geo.OsrmRouteResult
import com.google.android.gms.ads.nativead.NativeAd
import Sawari.com.model.ActiveCaptain
import Sawari.com.model.AdMobInterfaceSettings
import Sawari.com.model.BANNER_TARGET_USER
import Sawari.com.model.BannerAd
import Sawari.com.model.BijnorLocation
import Sawari.com.model.BookingCategory
import Sawari.com.model.DispatchRequest
import Sawari.com.model.FareSettings
import Sawari.com.model.OperationsSettings
import Sawari.com.model.ReferralSettings
import Sawari.com.model.RideChatMessage
import Sawari.com.model.RideStatus
import Sawari.com.model.SawariFeatureConfig
import Sawari.com.model.SawariRide
import Sawari.com.model.SawariUser
import Sawari.com.util.AuthOtpQueueHelper
import Sawari.com.util.generateAndShareRideReceiptPdf
import Sawari.com.util.shareLiveRideLocation
import Sawari.com.model.UiState
import Sawari.com.model.UserMainTab
import Sawari.com.model.UserNotificationItem
import Sawari.com.model.UserPromo
import Sawari.com.model.UserSpinState
import Sawari.com.model.UserWalletTransaction
import Sawari.com.model.VehicleType
import Sawari.com.model.calculateWalletPaymentSplit
import Sawari.com.ui.components.Base64ImageThumbnail
import Sawari.com.ui.components.BijnorDistrictMapView
import Sawari.com.ui.components.BookingCategoryFareCard
import Sawari.com.ui.components.CancelRideReasonDialog
import Sawari.com.ui.components.NotificationBellTopButton
import Sawari.com.ui.components.OtpInputField
import Sawari.com.ui.components.PickupWaitingTimerBanner
import Sawari.com.ui.components.RideQuickChatDialog
import Sawari.com.ui.components.Sawari3DGlassCard
import Sawari.com.ui.components.SawariBannerAdSlot
import Sawari.com.ui.components.UserNotificationSidebarOverlay
import androidx.compose.material.icons.rounded.Shield
import Sawari.com.safety.SAFETY_ALERT_SOS
import Sawari.com.safety.SAFETY_TRIGGER_PASSENGER
import Sawari.com.ui.components.SafetyShieldSosMenuDialog
import Sawari.com.ui.components.SosEmergencyDialog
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
import Sawari.com.viewmodel.AuthMode
import Sawari.com.viewmodel.DirectLoginPortalPrompt
import Sawari.com.viewmodel.PhoneAuthUiState
import Sawari.com.viewmodel.PinSelectionMode
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun UserAuthScreen(
    authMode: AuthMode,
    phoneAuthState: PhoneAuthUiState,
    isBusy: Boolean,
    referralSettings: ReferralSettings = ReferralSettings(),
    language: Sawari.com.ui.i18n.SawariLanguage = Sawari.com.ui.i18n.SawariLanguage.ENGLISH,
    onToggleLanguage: () -> Unit = {},
    onAuthModeChange: (AuthMode) -> Unit,
    onSubmitLogin: (Activity?, String) -> Unit,
    onClearLoginError: () -> Unit,
    onSwitchToCaptainLogin: () -> Unit = {},
    onRequestOtp: (Activity?, String, String, AuthMode, Boolean, String) -> Unit,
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
    var otpInput by remember { mutableStateOf("") }
    var privacyAccepted by rememberSaveable { mutableStateOf(false) }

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
                    text = if (isLogin) strings.userLoginTitle else strings.userSignUpTitle,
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
                modifier = Modifier.testTag("user_auth_language_toggle")
            )
        }

        // Sign Up / Login Segmented Switcher
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = ElevatedCard,
            border = BorderStroke(1.dp, GlassBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    onClick = { onAuthModeChange(AuthMode.SIGNUP) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (!isLogin) SawariAmber else Color.Transparent,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("user_tab_signup")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = strings.signUp,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (!isLogin) OnAmberText else TextSecondary
                        )
                    }
                }
                Surface(
                    onClick = { onAuthModeChange(AuthMode.LOGIN) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (isLogin) SawariAmber else Color.Transparent,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("user_tab_login")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = strings.login,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isLogin) OnAmberText else TextSecondary
                        )
                    }
                }
            }
        }

        Sawari3DGlassCard(highlighted = true, accentColor = SawariAmber) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = if (isLogin) strings.welcomeBackRider else strings.createSawariAccount,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isLogin) strings.userLoginDesc else strings.userSignUpDesc,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )

                if (!isLogin) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        enabled = !phoneAuthState.otpSent && !isBusy,
                        label = { Text(strings.fullNameLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = sawariTextFieldColors(focusedBorderColor = SawariAmberDark),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("user_name_input")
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
                    colors = sawariTextFieldColors(focusedBorderColor = SawariAmberDark),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("user_phone_input")
                )

                if (isLogin) {
                    AnimatedVisibility(visible = hasLoginError) {
                        val resolvedErrorText = when (phoneAuthState.loginPrompt) {
                            DirectLoginPortalPrompt.SIGN_UP -> strings.numberNotRegisteredError
                            DirectLoginPortalPrompt.GO_TO_CAPTAIN_LOGIN -> strings.wrongPortalUseCaptainError
                            DirectLoginPortalPrompt.GO_TO_USER_LOGIN -> strings.wrongPortalUseUserError
                            DirectLoginPortalPrompt.NONE -> phoneAuthState.loginErrorMessage.orEmpty()
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SawariCoralSurface,
                            border = BorderStroke(1.2.dp, SawariCoral.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("user_login_error_banner")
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
                                            border = BorderStroke(1.2.dp, SawariAmberDark),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                containerColor = SawariAmberSurface,
                                                contentColor = SawariAmberBright
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("user_prompt_signup_button")
                                        ) {
                                            Text(
                                                text = strings.signUpNowAction,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    DirectLoginPortalPrompt.GO_TO_CAPTAIN_LOGIN -> {
                                        OutlinedButton(
                                            onClick = onSwitchToCaptainLogin,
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
                                                .testTag("user_prompt_captain_login_button")
                                        ) {
                                            Text(
                                                text = strings.goToCaptainLoginAction,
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
                                .testTag("user_login_submit_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SawariAmber,
                                contentColor = OnAmberText
                            )
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(Modifier.size(20.dp), color = OnAmberText)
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
                                modifier = Modifier.testTag("user_switch_to_signup_link")
                            ) {
                                Text(
                                    text = strings.signUp,
                                    color = SawariAmberBright,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SawariEmeraldSurface,
                            border = BorderStroke(1.2.dp, SawariEmerald.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("user_new_device_otp_banner")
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
                                            tint = SawariEmeraldBright,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = strings.newDeviceOtpTitle,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = SawariEmeraldBright,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    TextButton(
                                        onClick = onChangePhone,
                                        enabled = !isBusy
                                    ) {
                                        Text(strings.changeAction, color = SawariAmberBright, fontWeight = FontWeight.Bold)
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
                                    color = SawariEmerald,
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
                            testTag = "user_login_otp_input"
                        )

                        AnimatedVisibility(visible = !phoneAuthState.otpErrorMessage.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SawariCoralSurface,
                                border = BorderStroke(1.dp, SawariCoral.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("user_login_otp_error_banner")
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
                                    onRequestOtp(activity, "", phone.ifBlank { phoneAuthState.phoneNumber }, AuthMode.LOGIN, true, "")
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
                                    .testTag("user_login_resend_otp_button")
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
                                onClick = { onVerifyOtp(otpInput, AuthMode.LOGIN) },
                                enabled = otpInput.length == 6 && !isBusy,
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier
                                    .weight(1.35f)
                                    .height(50.dp)
                                    .testTag("user_login_verify_otp_button"),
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
                    if (referralSettings.passengerReferralEnabled) {
                        OutlinedTextField(
                            value = referralCode,
                            onValueChange = { raw -> referralCode = raw.filter { it.isDigit() }.take(10) },
                            enabled = !phoneAuthState.otpSent && !isBusy,
                            label = { Text(strings.referrerMobileOptional) },
                            placeholder = { Text(strings.referrerFriendPlaceholder) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            colors = sawariTextFieldColors(focusedBorderColor = SawariAmberDark),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("user_referral_input")
                        )
                    }

                    if (!phoneAuthState.otpSent) {
                        Sawari.com.ui.components.PrivacyPolicyConsentRow(
                            checked = privacyAccepted,
                            onCheckedChange = { privacyAccepted = it },
                            checkboxTestTag = "user_privacy_policy_checkbox",
                            linkTestTag = "user_privacy_policy_link"
                        )
                        val canRequest = phone.length == 10 && name.isNotBlank() && privacyAccepted && !isBusy
                        val submittedReferralCode = if (referralSettings.passengerReferralEnabled) referralCode else ""
                        Button(
                            onClick = { onRequestOtp(activity, name, phone, authMode, false, submittedReferralCode) },
                            enabled = canRequest,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("user_send_otp_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SawariAmber, contentColor = OnAmberText)
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(Modifier.size(20.dp), color = OnAmberText)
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
                            color = SawariEmerald.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, SawariEmerald.copy(alpha = 0.45f)),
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
                                    color = SawariEmerald,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = onChangePhone,
                                    enabled = !isBusy
                                ) {
                                    Text(strings.changeAction, color = SawariAmber)
                                }
                            }
                        }

                        OtpInputField(
                            otpValue = otpInput,
                            onOtpChange = {
                                otpInput = it
                                onClearOtpError()
                            },
                            testTag = "user_otp_input"
                        )

                        AnimatedVisibility(visible = !phoneAuthState.otpErrorMessage.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SawariCoralSurface,
                                border = BorderStroke(1.dp, SawariCoral.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("user_signup_otp_error_banner")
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
                                    onRequestOtp(activity, name, phone.ifBlank { phoneAuthState.phoneNumber }, authMode, true, referralCode)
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
                                    .testTag("user_signup_resend_otp_button")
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
                                onClick = { onVerifyOtp(otpInput, authMode) },
                                enabled = otpInput.length == 6 && !isBusy,
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier
                                    .weight(1.35f)
                                    .height(50.dp)
                                    .testTag("user_verify_otp_button"),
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
                                } else Text(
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
fun UserHomeScreen(
    user: SawariUser,
    pickupLocation: BijnorLocation,
    stopLocation: BijnorLocation? = null,
    dropLocation: BijnorLocation?,
    onSelectStopPlace: (BijnorLocation?) -> Unit = {},
    bookingRoute: OsrmRouteResult?,
    activeRideRoutePoints: List<GeoPoint>,
    pinMode: PinSelectionMode,
    isSatellite: Boolean,
    mapFocusEvent: Sawari.com.geo.MapFocusEvent? = null,
    selectedVehicle: VehicleType,
    selectedBookingCategory: BookingCategory = BookingCategory.fromRaw(null, selectedVehicle.name),
    selectedSeatsCount: Int = 1,
    onlineCaptains: List<ActiveCaptain>,
    userRides: List<SawariRide>,
    userParcels: List<Sawari.com.model.ParcelDeliveryOrder> = emptyList(),
    activeDispatch: DispatchRequest?,
    searchResults: List<BijnorLocation>,
    isSearchingPlaces: Boolean,
    userPromos: List<UserPromo>,
    selectedPromo: UserPromo?,
    fareSettings: FareSettings,
    operationsSettings: OperationsSettings = OperationsSettings(),
    referralSettings: ReferralSettings = ReferralSettings(),
    bannerAds: List<BannerAd> = emptyList(),
    userFavorites: List<Sawari.com.model.FavoriteLocation> = emptyList(),
    language: Sawari.com.ui.i18n.SawariLanguage = Sawari.com.ui.i18n.SawariLanguage.ENGLISH,
    onToggleLanguage: () -> Unit = {},
    activeAppTheme: Sawari.com.model.SawariAppTheme = Sawari.com.model.SawariAppTheme.STANDARD_LIGHT,
    adminDefaultTheme: Sawari.com.model.SawariAppTheme = Sawari.com.model.SawariAppTheme.STANDARD_LIGHT,
    localThemeOverride: Sawari.com.model.SawariAppTheme? = null,
    onSelectLocalTheme: (Sawari.com.model.SawariAppTheme) -> Unit = {},
    onResetThemeToAdminDefault: () -> Unit = {},
    onSaveFavorite: (String, String, Double, Double, String) -> Unit = { _, _, _, _, _ -> },
    onDeleteFavorite: (String) -> Unit = {},
    onSelectFavorite: (Sawari.com.model.FavoriteLocation) -> Unit = {},
    useWallet: Boolean = false,
    bookingExtraTipInr: Long = 0L,
    activeRideMessages: List<RideChatMessage>,
    unreadSupportCount: Int = 0,
    isBusy: Boolean,
    onToggleSatellite: () -> Unit,
    onPinModeChange: (PinSelectionMode) -> Unit,
    onMapPinMoved: (GeoPoint, PinSelectionMode) -> Unit,
    onConfirmCenterPin: (GeoPoint, PinSelectionMode) -> Unit = onMapPinMoved,
    onSearchQuery: (String) -> Unit,
    onSelectSearchPlace: (BijnorLocation) -> Unit,
    onClearSearch: () -> Unit,
    onSelectVehicle: (VehicleType) -> Unit,
    onSelectBookingCategory: (BookingCategory) -> Unit = { onSelectVehicle(it.captainVehicleType) },
    onSelectSeatsCount: (Int) -> Unit = {},
    onSelectPromo: (UserPromo?, Long?) -> Unit,
    onApplyPromoCode: (String, Long?) -> Unit,
    onClearPromo: () -> Unit,
    onToggleUseWallet: (Boolean) -> Unit = {},
    onExtraTipChange: (Long) -> Unit = {},
    onUpdateSearchingExtraTip: (String, Long) -> Unit = { _, _ -> },
    onOpenWallet: () -> Unit = {},
    onOpenReferral: () -> Unit = {},
    onWelcomeBonusExpired: () -> Unit = {},
    onBookRide: () -> Unit,
    onCancelDispatch: (String) -> Unit,
    onCancelRideWithReason: (String, String) -> Unit,
    onSendChatMessage: (String, String) -> Unit,
    onSubmitCaptainRating: (String, Long, Long) -> Unit,
    onSkipCaptainRating: (String) -> Unit,
    onSetGpsLocation: (Double, Double) -> Unit,
    onOpenSupport: (SawariRide?) -> Unit = {},
    onTriggerSafetyAlert: (SawariRide, String, String, Double, Double) -> Unit = { _, _, _, _, _ -> },
    activeTab: UserMainTab = UserMainTab.HOME,
    onSelectTab: (UserMainTab) -> Unit = {},
    walletTransactions: List<UserWalletTransaction> = emptyList(),
    walletTopUpRequests: List<Sawari.com.model.UserWalletTopUpRequest> = emptyList(),
    onPayWalletTopUpWithRazorpay: (Long, () -> Unit) -> Unit = { _, _ -> },
    onPayRideOnlineWithRazorpay: (SawariRide, Long) -> Unit = { _, _ -> },
    userNotifications: List<UserNotificationItem> = emptyList(),
    onMarkNotificationRead: (String) -> Unit = {},
    onDismissNotification: (String) -> Unit = {},
    spinAndWinEnabled: Boolean = false,
    userSpinState: UserSpinState = UserSpinState(),
    onOpenSpinAndWin: () -> Unit = {},
    adMobSettings: AdMobInterfaceSettings? = null,
    historyNativeAd: NativeAd? = null,
    featureConfig: SawariFeatureConfig = SawariFeatureConfig(),
    activeScheduledCount: Int = 0,
    activeParcelCount: Int = 0,
    activeRentalCount: Int = 0,
    onOpenScheduledRides: () -> Unit = {},
    onOpenParcelDelivery: () -> Unit = {},
    onOpenRentalOutstation: () -> Unit = {},
    onShowMessage: (String) -> Unit = {},
    appSettings: Sawari.com.model.AppSettings = Sawari.com.model.AppSettings(),
    deletionRequest: Sawari.com.model.AccountDeletionRequest? = null,
    onSubmitDeleteAccountRequest: (String, String, String, () -> Unit) -> Unit = { _, _, _, _ -> },
    onCancelDeleteAccountRequest: (() -> Unit) -> Unit = {},
    onLogout: () -> Unit,
    onBack: () -> Unit
) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val drawerScope = rememberCoroutineScope()
    var showSaveFavoriteDialog by remember { mutableStateOf(false) }
    var showManageFavoritesDialog by remember { mutableStateOf(false) }
    var showThemeStudioDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var showAppVersionDialog by remember { mutableStateOf(false) }

    var hasUserTappedVehicle by remember { mutableStateOf(true) }
    var showRidePaymentPage by remember { mutableStateOf(false) }
    var showNotificationSidebar by remember { mutableStateOf(false) }
    var locallyReadNotifIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var lastNonBookingTab by rememberSaveable { mutableStateOf(UserMainTab.HOME) }
    var rideBookingStage by rememberSaveable { mutableStateOf(RideBookingStage.LOCATION_ENTRY) }
    var entryField by rememberSaveable { mutableStateOf(RapidoEntryField.DROP) }
    var cameFromMapEdit by rememberSaveable { mutableStateOf(false) }
    var pinOnMapTarget by rememberSaveable { mutableStateOf(RapidoEntryField.DROP) }
    var overviewPinTarget by rememberSaveable { mutableStateOf(PinSelectionMode.DROP) }
    var isOverviewPinpointActive by rememberSaveable { mutableStateOf(false) }
    var riderForLabel by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(activeTab) {
        if (activeTab != UserMainTab.RIDE_BOOKING) {
            lastNonBookingTab = activeTab
        }
    }

    val unreadNotificationCount = remember(userNotifications, locallyReadNotifIds) {
        userNotifications.count { !it.isRead && it.id !in locallyReadNotifIds }
    }

    LaunchedEffect(showNotificationSidebar, userNotifications) {
        if (showNotificationSidebar) {
            val unreadNow = userNotifications.filter { !it.isRead && it.id !in locallyReadNotifIds }
            if (unreadNow.isNotEmpty()) {
                locallyReadNotifIds = locallyReadNotifIds + unreadNow.map { it.id }
                unreadNow.forEach { onMarkNotificationRead(it.id) }
            }
        }
    }

    SupportUnreadChimeEffect(unreadCount = unreadSupportCount)

    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var promoCodeInput by remember { mutableStateOf("") }
    var showSosDialog by remember { mutableStateOf(false) }
    var showChatDialog by remember { mutableStateOf(false) }
    var showCancelDialog by remember { mutableStateOf(false) }
    var isFullMapMode by remember { mutableStateOf(false) }
    var hasAutoPromptedLocation by rememberSaveable { mutableStateOf(false) }
    val searchFocusRequester = remember { FocusRequester() }
    var previousPinMode by remember { mutableStateOf(pinMode) }
    val uiDensity = androidx.compose.ui.platform.LocalDensity.current
    val imeBottomPx = WindowInsets.ime.getBottom(uiDensity)
    val navBottomPx = WindowInsets.navigationBars.getBottom(uiDensity)
    val isKeyboardOpen = imeBottomPx > navBottomPx
    val bookingKeyboardActive = activeTab == UserMainTab.RIDE_BOOKING && !showRidePaymentPage && isKeyboardOpen
    val bookingSheetScrollState = rememberScrollState()

    val activeRide = remember(userRides) {
        userRides.firstOrNull { ride ->
            ride.isRideInProgress() || ride.needsUserRating()
        }
    }

    val openRideBookingEntry: (Boolean) -> Unit = { preferLiveIfReady ->
        cameFromMapEdit = false
        showRidePaymentPage = false
        isFullMapMode = false
        isOverviewPinpointActive = false
        if (activeRide != null || activeDispatch != null || (preferLiveIfReady && dropLocation != null)) {
            overviewPinTarget = PinSelectionMode.DROP
            rideBookingStage = RideBookingStage.MAP_AND_VEHICLES
        } else {
            entryField = RapidoEntryField.DROP
            overviewPinTarget = PinSelectionMode.DROP
            rideBookingStage = RideBookingStage.LOCATION_ENTRY
            onPinModeChange(PinSelectionMode.DROP)
        }
        onSelectTab(UserMainTab.RIDE_BOOKING)
    }

    BackHandler {
        if (showNotificationSidebar) {
            showNotificationSidebar = false
        } else if (drawerState.isOpen) {
            drawerScope.launch { drawerState.close() }
        } else if (showRidePaymentPage) {
            showRidePaymentPage = false
        } else if (activeTab == UserMainTab.RIDE_BOOKING && activeRide == null && activeDispatch == null) {
            when (rideBookingStage) {
                RideBookingStage.PIN_ON_MAP -> {
                    rideBookingStage = RideBookingStage.LOCATION_ENTRY
                }
                RideBookingStage.MAP_AND_VEHICLES -> {
                    if (isFullMapMode) {
                        isFullMapMode = false
                    } else if (isOverviewPinpointActive) {
                        isOverviewPinpointActive = false
                    } else {
                        entryField = RapidoEntryField.DROP
                        cameFromMapEdit = false
                        rideBookingStage = RideBookingStage.LOCATION_ENTRY
                    }
                }
                RideBookingStage.LOCATION_ENTRY -> {
                    onSelectTab(lastNonBookingTab)
                }
            }
        } else if (activeTab != UserMainTab.HOME) {
            onSelectTab(UserMainTab.HOME)
        } else {
            onBack()
        }
    }

    // Whenever Pickup is selected/pinned and mode auto-advances to DROP, immediately select/focus the Drop text box
    LaunchedEffect(pinMode) {
        val movedFromPickupToDrop =
            previousPinMode == PinSelectionMode.PICKUP && pinMode == PinSelectionMode.DROP
        previousPinMode = pinMode
        if (movedFromPickupToDrop && activeRide == null && activeDispatch == null) {
            searchQuery = ""
            onClearSearch()
        }
    }

    LaunchedEffect(dropLocation, activeRide, activeDispatch, activeTab) {
        if (dropLocation == null || activeRide != null || activeDispatch != null || activeTab != UserMainTab.RIDE_BOOKING) {
            showRidePaymentPage = false
        }
        if (dropLocation != null && activeRide == null && activeDispatch == null) {
            hasUserTappedVehicle = true
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            Sawari.com.geo.fetchFreshBijnorLocation(
                context = context,
                onResult = { lat, lng -> onSetGpsLocation(lat, lng) }
            )
        }
    }

    fun requestGpsOrCenter() {
        if (Sawari.com.geo.hasLocationPermission(context)) {
            Sawari.com.geo.fetchFreshBijnorLocation(
                context = context,
                onResult = { lat, lng -> onSetGpsLocation(lat, lng) },
                onUnavailable = {
                    onShowMessage("Turn on device GPS to auto-pin your current location.")
                }
            )
        } else {
            locationPermissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }

    val isRideActivelyInProgress = activeDispatch != null || (activeRide != null && (
        activeRide.status == RideStatus.SEARCHING.wireValue || activeRide.isRideInProgress()
        ))
    val showUserActiveTopSosBar = activeRide != null && activeRide.isRideInProgress()

    LaunchedEffect(Unit) {
        if (Sawari.com.geo.hasLocationPermission(context)) {
            Sawari.com.geo.fetchFreshBijnorLocation(
                context = context,
                onResult = { lat, lng -> onSetGpsLocation(lat, lng) }
            )
        }
    }

    LaunchedEffect(activeTab) {
        if (activeTab == UserMainTab.RIDE_BOOKING && activeRide == null && activeDispatch == null) {
            if (Sawari.com.geo.hasLocationPermission(context)) {
                val isStillDefaultCenter =
                    pickupLocation.lat == BijnorGeoFence.DISTRICT_CENTER.latitude &&
                        pickupLocation.lng == BijnorGeoFence.DISTRICT_CENTER.longitude
                if (isStillDefaultCenter) {
                    Sawari.com.geo.fetchFreshBijnorLocation(
                        context = context,
                        onResult = { lat, lng -> onSetGpsLocation(lat, lng) }
                    )
                }
            } else if (!hasAutoPromptedLocation) {
                hasAutoPromptedLocation = true
                locationPermissionLauncher.launch(
                    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                )
            }
        }
    }

    LaunchedEffect(activeRide?.status) {
        val status = activeRide?.status
        if (status == RideStatus.AWAITING_PAYMENT.wireValue || status == RideStatus.COMPLETED.wireValue) {
            isFullMapMode = false
        }
    }

    val riderInitial = user.name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "R"
    val userStrings = Sawari.com.ui.i18n.LocalSawariStrings.current

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = !showUserActiveTopSosBar,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = CharcoalSurface,
                drawerContentColor = TextPrimary,
                modifier = Modifier.width(305.dp)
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
                    // Rider Profile Header Banner
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = SawariAmberSurface,
                        border = BorderStroke(1.5.dp, SawariAmberDark.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .background(SawariAmber, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = riderInitial,
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = OnAmberText,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = user.name.ifBlank { "Sawari Rider" },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "+91 ${user.phone}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TextSecondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = userStrings.bijnorDistrictRider,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SawariAmberBright,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = CharcoalSurface,
                                border = BorderStroke(1.dp, SawariEmerald.copy(alpha = 0.55f)),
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
                                        text = userStrings.sawariWalletLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TextSecondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = user.formattedWalletBalance,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = SawariEmeraldBright,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    NavigationDrawerItem(
                        selected = false,
                        onClick = {
                            drawerScope.launch { drawerState.close() }
                            showManageFavoritesDialog = true
                        },
                        icon = { Icon(Icons.Rounded.Star, contentDescription = null, tint = SawariAmberDark) },
                        label = { Text(userStrings.favoritesTitle, fontWeight = FontWeight.Bold, color = TextPrimary) },
                        badge = {
                            Text("${userFavorites.size}", color = SawariAmberDark, fontWeight = FontWeight.ExtraBold)
                        },
                        colors = NavigationDrawerItemDefaults.colors(unselectedContainerColor = ElevatedCard),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("user_menu_favorites_item")
                    )

                    NavigationDrawerItem(
                        selected = false,
                        onClick = { onToggleLanguage() },
                        icon = { Icon(Icons.Rounded.Translate, contentDescription = null, tint = SawariBlue) },
                        label = {
                            Text(
                                text = "${userStrings.languageLabel}: ${language.fullLabel}",
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                        },
                        badge = {
                            Text(
                                text = if (language == Sawari.com.ui.i18n.SawariLanguage.ENGLISH) "हिन्दी" else "EN",
                                color = SawariAmberDark,
                                fontWeight = FontWeight.ExtraBold
                            )
                        },
                        colors = NavigationDrawerItemDefaults.colors(unselectedContainerColor = ElevatedCard),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("user_menu_language_toggle")
                    )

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
                                fontWeight = FontWeight.Bold,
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
                        colors = NavigationDrawerItemDefaults.colors(unselectedContainerColor = ElevatedCard),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("user_menu_theme_studio")
                    )

                    NavigationDrawerItem(
                        selected = false,
                        onClick = {
                            drawerScope.launch { drawerState.close() }
                            onOpenWallet()
                        },
                        icon = { Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = SawariEmerald) },
                        label = { Text(userStrings.mySawariWallet, fontWeight = FontWeight.Bold, color = TextPrimary) },
                        badge = {
                            Text(user.formattedWalletBalance, color = SawariEmeraldBright, fontWeight = FontWeight.ExtraBold)
                        },
                        colors = NavigationDrawerItemDefaults.colors(unselectedContainerColor = ElevatedCard),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("user_menu_wallet_item")
                    )

                    if (referralSettings.passengerReferralEnabled) {
                        NavigationDrawerItem(
                            selected = false,
                            onClick = {
                                drawerScope.launch { drawerState.close() }
                                onOpenReferral()
                            },
                            icon = { Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = SawariAmberDark) },
                            label = { Text(userStrings.referAndEarnTitle, fontWeight = FontWeight.ExtraBold, color = TextPrimary) },
                            badge = {
                                if (referralSettings.effectivePassengerRewardInr > 0L) {
                                    Surface(shape = CircleShape, color = SawariAmberSurface) {
                                        Text(
                                            text = "+₹${referralSettings.effectivePassengerRewardInr}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SawariAmberDark,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            },
                            colors = NavigationDrawerItemDefaults.colors(unselectedContainerColor = SawariAmberSurface.copy(alpha = 0.65f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("user_menu_refer_earn_item")
                        )
                    }

                    NavigationDrawerItem(
                        selected = false,
                        onClick = {
                            drawerScope.launch { drawerState.close() }
                            onOpenSupport(null)
                        },
                        icon = { Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = SawariAmberDark) },
                        label = { Text(userStrings.helpAndSupport, fontWeight = FontWeight.Bold, color = TextPrimary) },
                        badge = {
                            if (unreadSupportCount > 0) {
                                UnreadRedBadge(count = unreadSupportCount)
                            }
                        },
                        colors = NavigationDrawerItemDefaults.colors(unselectedContainerColor = ElevatedCard),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("user_menu_support_item")
                    )

                    NavigationDrawerItem(
                        selected = false,
                        onClick = {
                            drawerScope.launch { drawerState.close() }
                            Sawari.com.ui.components.openSawariPrivacyPolicy(context)
                        },
                        icon = { Icon(Icons.Rounded.Policy, contentDescription = null, tint = SawariBlue) },
                        label = { Text(userStrings.privacyPolicy, fontWeight = FontWeight.Bold, color = TextPrimary) },
                        colors = NavigationDrawerItemDefaults.colors(unselectedContainerColor = ElevatedCard),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("user_menu_privacy_policy_item")
                    )

                    val userHasAppUpdate = remember(appSettings) {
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
                                tint = if (userHasAppUpdate) SawariEmerald else TextSecondary
                            )
                        },
                        label = {
                            Text(
                                text = if (userStrings.language == Sawari.com.ui.i18n.SawariLanguage.HINDI) {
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
                                color = if (userHasAppUpdate) SawariAmberSurface else SawariEmeraldSurface
                            ) {
                                Text(
                                    text = if (userHasAppUpdate) {
                                        if (userStrings.language == Sawari.com.ui.i18n.SawariLanguage.HINDI) "अपडेट" else "Update"
                                    } else {
                                        "v${Sawari.com.BuildConfig.VERSION_NAME}"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (userHasAppUpdate) SawariAmberDark else SawariEmerald,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        },
                        colors = NavigationDrawerItemDefaults.colors(unselectedContainerColor = ElevatedCard),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("user_menu_app_update_item")
                    )

                    if (!isRideActivelyInProgress) {
                        HorizontalDivider(
                            color = GlassBorder,
                            modifier = Modifier.padding(vertical = 6.dp)
                        )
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
                                    text = if (userStrings.language == Sawari.com.ui.i18n.SawariLanguage.HINDI) {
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
                                            text = if (userStrings.language == Sawari.com.ui.i18n.SawariLanguage.HINDI) "पेंडिंग" else "Pending",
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
                            modifier = Modifier.testTag("user_delete_account_button")
                        )
                        NavigationDrawerItem(
                            selected = false,
                            onClick = {
                                drawerScope.launch { drawerState.close() }
                                onLogout()
                            },
                            icon = { Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = SawariCoral) },
                            label = { Text(userStrings.logout, fontWeight = FontWeight.ExtraBold, color = SawariCoral) },
                            colors = NavigationDrawerItemDefaults.colors(unselectedContainerColor = SawariCoralSurface),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("user_logout_button")
                        )
                    }
                }
            }
        }
    ) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Pinned Top Header Bar (Active Ride SOS Bar OR Clean Rider Header)
            val sosRide = if (showUserActiveTopSosBar) activeRide else null
            if (sosRide != null) {
                val isOngoingTrip = sosRide.status != RideStatus.ACCEPTED.wireValue
                val topStatusLabel = when (RideStatus.fromRaw(sosRide.status)) {
                    RideStatus.AWAITING_PAYMENT -> userStrings.paymentSummaryTitle.uppercase()
                    RideStatus.REACHED_DROP -> userStrings.reachedDropLocation
                    RideStatus.ONGOING -> userStrings.rideInProgress
                    else -> if (sosRide.arrivedAtPickupAt > 0L) userStrings.captainAtPickup else userStrings.captainArriving
                }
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
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (isOngoingTrip || sosRide.arrivedAtPickupAt > 0L) SawariEmerald.copy(alpha = 0.14f) else SawariAmber.copy(alpha = 0.18f),
                            border = BorderStroke(
                                1.dp,
                                if (isOngoingTrip || sosRide.arrivedAtPickupAt > 0L) SawariEmerald.copy(alpha = 0.45f) else SawariAmber.copy(alpha = 0.55f)
                            )
                        ) {
                            Text(
                                text = topStatusLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isOngoingTrip || sosRide.arrivedAtPickupAt > 0L) SawariEmerald else SawariAmberBright,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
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
                                .testTag("sos_emergency_button")
                        ) {
                            Icon(Icons.Rounded.Shield, contentDescription = userStrings.tr("Safety Shield / SOS", "सुरक्षा कवच / SOS"), modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(userStrings.tr("Safety Shield / SOS", "सुरक्षा कवच / SOS"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            } else if (activeTab != UserMainTab.RIDE_BOOKING || isRideActivelyInProgress) {
                Surface(
                    color = CharcoalSurface,
                    border = BorderStroke(1.dp, SubtleDivider),
                    shadowElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .statusBarsPadding()
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 10.dp),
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
                                    modifier = Modifier.testTag("user_drawer_menu_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Menu,
                                        contentDescription = "Open Rider Menu",
                                        tint = TextPrimary,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                                if (unreadSupportCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(top = 8.dp, end = 8.dp)
                                            .size(10.dp)
                                            .background(SawariCoral, CircleShape)
                                    )
                                }
                            }
                            Spacer(Modifier.width(4.dp))
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(SawariAmberSurface),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = riderInitial,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = SawariAmberBright,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${userStrings.riderGreetingPrefix} ${user.name.ifBlank { userStrings.tr("Rider", "यात्री") }}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "+91 ${user.phone} • ${userStrings.bijnorDistrictShort}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            NotificationBellTopButton(
                                unreadCount = unreadNotificationCount,
                                onClick = {
                                    val unreadIds = userNotifications
                                        .filter { !it.isRead && it.id !in locallyReadNotifIds }
                                        .map { it.id }
                                    if (unreadIds.isNotEmpty()) {
                                        locallyReadNotifIds = locallyReadNotifIds + unreadIds
                                        unreadIds.forEach { onMarkNotificationRead(it) }
                                    }
                                    showNotificationSidebar = true
                                }
                            )

                            Surface(
                                onClick = onOpenWallet,
                                shape = CircleShape,
                                color = SawariEmeraldSurface,
                                border = BorderStroke(1.2.dp, SawariEmerald.copy(alpha = 0.7f)),
                                modifier = Modifier.testTag("user_wallet_pill_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AccountBalanceWallet,
                                        contentDescription = "My Sawari Wallet",
                                        tint = SawariEmeraldBright,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = user.formattedWalletBalance,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = SawariEmeraldBright,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Active 4-Tab Content Area (Home | All Service | Wallet | History) + Full-Screen Ride Booking Flow
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                when (activeTab) {
                    UserMainTab.HOME -> {
                        UserDashboardTabScreen(
                            user = user,
                            pickupLocation = pickupLocation,
                            onlineCaptains = onlineCaptains,
                            activeRide = activeRide,
                            activeDispatch = activeDispatch,
                            bannerAds = bannerAds,
                            userPromos = userPromos,
                            notifications = userNotifications,
                            unreadSupportCount = unreadSupportCount,
                            spinAndWinEnabled = spinAndWinEnabled,
                            freeSpinsRemaining = userSpinState.effectiveFreeSpinsRemaining(),
                            adMobSettings = adMobSettings,
                            onRefreshGps = ::requestGpsOrCenter,
                            onOpenBookRide = { openRideBookingEntry(activeRide != null || activeDispatch != null) },
                            onOpenWallet = { onSelectTab(UserMainTab.WALLET) },
                            onOpenHistory = { onSelectTab(UserMainTab.RIDE_HISTORY) },
                            onOpenSpinAndWin = onOpenSpinAndWin,
                            onOpenSupport = { onOpenSupport(null) },
                            onWelcomeBonusExpired = onWelcomeBonusExpired,
                            onMarkNotificationRead = onMarkNotificationRead,
                            onDismissNotification = onDismissNotification,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    UserMainTab.ALL_SERVICES -> {
                        UserAllServicesTabScreen(
                            featureConfig = featureConfig,
                            activeRide = activeRide,
                            activeDispatch = activeDispatch,
                            activeScheduledCount = activeScheduledCount,
                            activeParcelCount = activeParcelCount,
                            activeRentalCount = activeRentalCount,
                            onOpenRideBooking = { openRideBookingEntry(activeRide != null || activeDispatch != null) },
                            onOpenParcelDelivery = onOpenParcelDelivery,
                            onOpenScheduledRides = onOpenScheduledRides,
                            onOpenRentalOutstation = onOpenRentalOutstation,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    UserMainTab.WALLET -> {
                        UserWalletTabContent(
                            user = user,
                            transactions = walletTransactions,
                            topUpRequests = walletTopUpRequests,
                            referralSettings = referralSettings,
                            adMobSettings = adMobSettings,
                            isBusy = isBusy,
                            onWelcomeBonusExpired = onWelcomeBonusExpired,
                            onPayAddMoneyWithRazorpay = onPayWalletTopUpWithRazorpay,
                            onShowMessage = onShowMessage,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    UserMainTab.RIDE_HISTORY -> {
                        UserRideHistoryTabScreen(
                            userRides = userRides,
                            userParcels = userParcels,
                            onOpenSupport = { ride -> onOpenSupport(ride) },
                            onBookNewRide = { openRideBookingEntry(false) },
                            onBookParcel = onOpenParcelDelivery,
                            adMobSettings = adMobSettings,
                            nativeAd = historyNativeAd,
                            nativeAdEnabled = adMobSettings?.canShowHistoryNativeAd == true,
                            rideReceiptsEnabled = featureConfig.rideReceiptsEnabled,
                            parcelDeliveryEnabled = featureConfig.parcelDeliveryEnabled,
                            onShowMessage = onShowMessage,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    UserMainTab.RIDE_BOOKING -> {
                        val activeDrop = dropLocation
                        val activeDistanceKm = activeDrop?.let {
                            bookingRoute?.distanceKm
                                ?: BijnorGeoFence.calculateRoadDistanceKm(pickupLocation.lat, pickupLocation.lng, it.lat, it.lng)
                        }
                        if (showRidePaymentPage && activeRide == null && activeDispatch == null && activeDrop != null && activeDistanceKm != null) {
                            RidePaymentPage(
                                user = user,
                                pickupLocation = pickupLocation,
                                dropLocation = activeDrop,
                                distanceKm = activeDistanceKm,
                                selectedBookingCategory = selectedBookingCategory,
                                selectedSeatsCount = selectedSeatsCount,
                                fareSettings = fareSettings,
                                operationsSettings = operationsSettings,
                                userPromos = userPromos,
                                selectedPromo = selectedPromo,
                                promoCodeInput = promoCodeInput,
                                useWallet = useWallet,
                                selectedExtraTipInr = bookingExtraTipInr,
                                isBusy = isBusy,
                                onPromoCodeInputChange = { promoCodeInput = it },
                                onSelectPromo = onSelectPromo,
                                onApplyPromoCode = onApplyPromoCode,
                                onClearPromo = onClearPromo,
                                onToggleUseWallet = onToggleUseWallet,
                                onExtraTipChange = onExtraTipChange,
                                onConfirmBookRide = onBookRide,
                                onBack = { showRidePaymentPage = false },
                                modifier = Modifier.fillMaxSize()
                            )
                        } else if (activeRide == null && activeDispatch == null && rideBookingStage == RideBookingStage.LOCATION_ENTRY) {
                            RapidoRideEntryScreen(
                                pickupLocation = pickupLocation,
                                stopLocation = stopLocation,
                                dropLocation = dropLocation,
                                initialField = entryField,
                                searchResults = searchResults,
                                isSearchingPlaces = isSearchingPlaces,
                                userFavorites = userFavorites,
                                userRides = userRides,
                                riderLabel = riderForLabel.ifBlank { userStrings.tr("For me", "मेरे लिए") },
                                onRiderLabelChange = { riderForLabel = it },
                                onSearchQuery = onSearchQuery,
                                onClearSearch = onClearSearch,
                                onSelectPickupPlace = { loc ->
                                    onPinModeChange(PinSelectionMode.PICKUP)
                                    onSelectSearchPlace(loc)
                                    if (cameFromMapEdit && dropLocation != null) {
                                        cameFromMapEdit = false
                                        isOverviewPinpointActive = false
                                        overviewPinTarget = PinSelectionMode.PICKUP
                                        rideBookingStage = RideBookingStage.MAP_AND_VEHICLES
                                    }
                                },
                                onSelectStopPlace = { stopLoc ->
                                    onSelectStopPlace(stopLoc)
                                    if (stopLoc != null && (cameFromMapEdit || dropLocation != null)) {
                                        cameFromMapEdit = false
                                        if (dropLocation != null) {
                                            isOverviewPinpointActive = false
                                            rideBookingStage = RideBookingStage.MAP_AND_VEHICLES
                                        }
                                    }
                                },
                                onSelectDropPlace = { loc ->
                                    onPinModeChange(PinSelectionMode.DROP)
                                    onSelectSearchPlace(loc)
                                    cameFromMapEdit = false
                                    isOverviewPinpointActive = false
                                    hasUserTappedVehicle = true
                                    overviewPinTarget = PinSelectionMode.DROP
                                    rideBookingStage = RideBookingStage.MAP_AND_VEHICLES
                                },
                                onUseCurrentGpsPickup = {
                                    onPinModeChange(PinSelectionMode.PICKUP)
                                    requestGpsOrCenter()
                                    if (cameFromMapEdit && dropLocation != null) {
                                        cameFromMapEdit = false
                                        isOverviewPinpointActive = false
                                        rideBookingStage = RideBookingStage.MAP_AND_VEHICLES
                                    }
                                },
                                onSelectOnMap = { targetField ->
                                    pinOnMapTarget = targetField
                                    onPinModeChange(
                                        if (targetField == RapidoEntryField.PICKUP) PinSelectionMode.PICKUP
                                        else PinSelectionMode.DROP
                                    )
                                    rideBookingStage = RideBookingStage.PIN_ON_MAP
                                },
                                onSaveFavorite = onSaveFavorite,
                                onDeleteFavorite = onDeleteFavorite,
                                onBack = {
                                    if (cameFromMapEdit && dropLocation != null) {
                                        cameFromMapEdit = false
                                        rideBookingStage = RideBookingStage.MAP_AND_VEHICLES
                                    } else {
                                        onSelectTab(lastNonBookingTab)
                                    }
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        } else if (activeRide == null && activeDispatch == null && rideBookingStage == RideBookingStage.PIN_ON_MAP) {
                            val mapTargetPinMode = if (pinOnMapTarget == RapidoEntryField.PICKUP) {
                                PinSelectionMode.PICKUP
                            } else {
                                PinSelectionMode.DROP
                            }
                            var pendingStopPoint by remember {
                                mutableStateOf(
                                    stopLocation?.let { GeoPoint(it.lat, it.lng) }
                                        ?: GeoPoint(pickupLocation.lat, pickupLocation.lng)
                                )
                            }
                            val pinTooltip = when (pinOnMapTarget) {
                                RapidoEntryField.PICKUP -> userStrings.tr("Pick up here", "यहाँ से पिकअप")
                                RapidoEntryField.STOP -> userStrings.tr("Stop here", "यहाँ स्टॉप करें")
                                RapidoEntryField.DROP -> userStrings.tr("Drop here", "यहाँ ड्रॉप करें")
                            }
                            val pinConfirmBtn = when (pinOnMapTarget) {
                                RapidoEntryField.PICKUP -> userStrings.tr("Confirm Pickup", "पिकअप कन्फर्म")
                                RapidoEntryField.STOP -> userStrings.tr("Confirm Stop", "स्टॉप कन्फर्म")
                                RapidoEntryField.DROP -> userStrings.tr("Confirm Drop", "ड्रॉप कन्फर्म")
                            }
                            Box(modifier = Modifier.fillMaxSize()) {
                                BijnorDistrictMapView(
                                    pickupLatLng = GeoPoint(pickupLocation.lat, pickupLocation.lng),
                                    dropLatLng = dropLocation?.let { GeoPoint(it.lat, it.lng) },
                                    stopLatLng = stopLocation?.let { GeoPoint(it.lat, it.lng) },
                                    routePoints = bookingRoute?.points.orEmpty(),
                                    onlineCaptains = onlineCaptains,
                                    isSatellite = isSatellite,
                                    pinMode = mapTargetPinMode,
                                    interactivePins = true,
                                    onToggleSatellite = onToggleSatellite,
                                    onPinMoved = { pt, mode ->
                                        if (pinOnMapTarget == RapidoEntryField.STOP) {
                                            pendingStopPoint = pt
                                        } else {
                                            onMapPinMoved(pt, mode)
                                        }
                                    },
                                    onRequestGpsCenter = { requestGpsOrCenter() },
                                    controlsTopPadding = 34.dp,
                                    cameraFocusTarget = mapFocusEvent?.target,
                                    cameraFocusZoom = mapFocusEvent?.zoom ?: Sawari.com.geo.MercatorMapProjection.DETAIL_PIN_ZOOM,
                                    cameraFocusSeq = mapFocusEvent?.seq ?: 0,
                                    showDistrictBanner = false,
                                    showDefaultMapControls = true,
                                    showTileAttribution = false,
                                    onCenterPinConfirmed = { pt, mode ->
                                        when (pinOnMapTarget) {
                                            RapidoEntryField.STOP -> {
                                                val label = BijnorGeoFence.resolveNearestProminentLocality(
                                                    pt.latitude,
                                                    pt.longitude,
                                                    isPickup = false
                                                )
                                                onSelectStopPlace(BijnorLocation(label, pt.latitude, pt.longitude))
                                                cameFromMapEdit = false
                                                isOverviewPinpointActive = false
                                                rideBookingStage = if (dropLocation != null) {
                                                    RideBookingStage.MAP_AND_VEHICLES
                                                } else {
                                                    entryField = RapidoEntryField.DROP
                                                    RideBookingStage.LOCATION_ENTRY
                                                }
                                            }
                                            RapidoEntryField.PICKUP -> {
                                                onConfirmCenterPin(pt, PinSelectionMode.PICKUP)
                                                if (cameFromMapEdit && dropLocation != null) {
                                                    cameFromMapEdit = false
                                                    isOverviewPinpointActive = false
                                                    overviewPinTarget = PinSelectionMode.PICKUP
                                                    rideBookingStage = RideBookingStage.MAP_AND_VEHICLES
                                                } else {
                                                    entryField = RapidoEntryField.DROP
                                                    rideBookingStage = RideBookingStage.LOCATION_ENTRY
                                                }
                                            }
                                            RapidoEntryField.DROP -> {
                                                onConfirmCenterPin(pt, mode)
                                                cameFromMapEdit = false
                                                isOverviewPinpointActive = false
                                                hasUserTappedVehicle = true
                                                overviewPinTarget = PinSelectionMode.DROP
                                                rideBookingStage = RideBookingStage.MAP_AND_VEHICLES
                                            }
                                        }
                                    },
                                    centerPinTooltipText = pinTooltip,
                                    centerPinConfirmLabel = pinConfirmBtn,
                                    modifier = Modifier.fillMaxSize()
                                )

                                // Floating circular Back button (top-left)
                                Surface(
                                    onClick = { rideBookingStage = RideBookingStage.LOCATION_ENTRY },
                                    shape = CircleShape,
                                    color = CharcoalSurface.copy(alpha = 0.96f),
                                    border = BorderStroke(1.dp, GlassBorder),
                                    shadowElevation = 6.dp,
                                    modifier = Modifier
                                        .statusBarsPadding()
                                        .align(Alignment.TopStart)
                                        .padding(top = 12.dp, start = 14.dp)
                                        .size(48.dp)
                                        .testTag("pin_on_map_back_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                            contentDescription = userStrings.back,
                                            tint = TextPrimary
                                        )
                                    }
                                }

                                // Bottom Instruction Hint Pill above navigation bar
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = CharcoalSurface.copy(alpha = 0.96f),
                                    border = BorderStroke(1.dp, SawariAmber.copy(alpha = 0.65f)),
                                    shadowElevation = 8.dp,
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .navigationBarsPadding()
                                        .padding(horizontal = 16.dp, vertical = 56.dp)
                                ) {
                                    Text(
                                        text = when (pinOnMapTarget) {
                                            RapidoEntryField.PICKUP -> userStrings.tr(
                                                "Drag map under pin, then tap Confirm Pickup",
                                                "नक्शा खिसकाकर 'पिकअप कन्फर्म' दबाएँ"
                                            )
                                            RapidoEntryField.STOP -> userStrings.tr(
                                                "Drag map under pin, then tap Confirm Stop",
                                                "नक्शा खिसकाकर 'स्टॉप कन्फर्म' दबाएँ"
                                            )
                                            RapidoEntryField.DROP -> userStrings.tr(
                                                "Drag map under pin, then tap Confirm Drop",
                                                "नक्शा खिसकाकर 'ड्रॉप कन्फर्म' दबाएँ"
                                            )
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        } else {
                        LaunchedEffect(bookingKeyboardActive, searchResults.size) {
                            if (bookingKeyboardActive || searchResults.isNotEmpty()) {
                                bookingSheetScrollState.animateScrollTo(0)
                            }
                        }
                        val mapWeight by animateFloatAsState(
                            targetValue = when {
                                isFullMapMode -> 1f
                                isKeyboardOpen -> 0.20f
                                else -> 0.45f
                            },
                            label = "booking_map_weight"
                        )
                        val sheetWeight = (1f - mapWeight).coerceAtLeast(0.1f)
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .then(if (bookingKeyboardActive) Modifier.imePadding() else Modifier)
                        ) {
            // Live Interactive Map View (Top 45% or 20% while typing, or 100% in Full Map Mode)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(mapWeight)
            ) {
                val liveAssignedCaptain = remember(activeRide, onlineCaptains) {
                    if (activeRide != null && activeRide.captainUid.isNotBlank()) {
                        onlineCaptains.firstOrNull { it.captainId == activeRide.captainUid }
                    } else null
                }
                val resolvedCaptainLocationPair = remember(liveAssignedCaptain, activeRide) {
                    val fromOnline = liveAssignedCaptain
                        ?.takeIf { BijnorGeoFence.isInsideBijnorBounds(it.lat, it.lng) }
                    val fromRide = activeRide
                        ?.takeIf { it.hasValidCaptainLocation }
                    when {
                        fromOnline != null && fromRide != null -> {
                            if (fromRide.captainLocationUpdatedAt > fromOnline.updatedAt) {
                                GeoPoint(fromRide.captainLat, fromRide.captainLng) to
                                    (fromRide.captainBearingDeg ?: fromOnline.bearingDeg)
                            } else {
                                GeoPoint(fromOnline.lat, fromOnline.lng) to
                                    (fromOnline.bearingDeg ?: fromRide.captainBearingDeg)
                            }
                        }
                        fromOnline != null -> GeoPoint(fromOnline.lat, fromOnline.lng) to fromOnline.bearingDeg
                        fromRide != null -> GeoPoint(fromRide.captainLat, fromRide.captainLng) to fromRide.captainBearingDeg
                        else -> null to null
                    }
                }
                val resolvedCaptainPoint = resolvedCaptainLocationPair.first
                val resolvedCaptainBearing = resolvedCaptainLocationPair.second

                val userTrackingRoutingService = remember { BijnorRoutingService() }
                var captainApproachRoute by remember(activeRide?.id) { mutableStateOf<OsrmRouteResult?>(null) }
                val capRouteBucketLat = resolvedCaptainPoint?.let { kotlin.math.round(it.latitude * 1800.0).toLong() } ?: 0L
                val capRouteBucketLng = resolvedCaptainPoint?.let { kotlin.math.round(it.longitude * 1800.0).toLong() } ?: 0L

                LaunchedEffect(
                    activeRide?.id,
                    activeRide?.status,
                    activeRide?.arrivedAtPickupAt,
                    capRouteBucketLat,
                    capRouteBucketLng
                ) {
                    val ride = activeRide
                    val capPt = resolvedCaptainPoint
                    if (ride != null &&
                        capPt != null &&
                        ride.status == RideStatus.ACCEPTED.wireValue &&
                        ride.arrivedAtPickupAt <= 0L
                    ) {
                        captainApproachRoute = userTrackingRoutingService.fetchRoute(
                            pickupLat = capPt.latitude,
                            pickupLng = capPt.longitude,
                            dropLat = ride.pickupLat,
                            dropLng = ride.pickupLng
                        )
                    } else if (ride != null &&
                        capPt != null &&
                        ride.status == RideStatus.ONGOING.wireValue
                    ) {
                        captainApproachRoute = userTrackingRoutingService.fetchRoute(
                            pickupLat = capPt.latitude,
                            pickupLng = capPt.longitude,
                            dropLat = ride.dropLat,
                            dropLng = ride.dropLng
                        )
                    } else {
                        captainApproachRoute = null
                    }
                }

                val isCaptainApproaching = activeRide != null &&
                    activeRide.status == RideStatus.ACCEPTED.wireValue &&
                    activeRide.arrivedAtPickupAt <= 0L
                val approachingPolyline = remember(activeRide, resolvedCaptainPoint, captainApproachRoute) {
                    val ride = activeRide
                    val capPt = resolvedCaptainPoint
                    if (ride != null && capPt != null && ride.status == RideStatus.ACCEPTED.wireValue && ride.arrivedAtPickupAt <= 0L) {
                        captainApproachRoute?.points?.takeIf { it.size >= 2 }
                            ?: listOf(capPt, GeoPoint(ride.pickupLat, ride.pickupLng))
                    } else {
                        emptyList()
                    }
                }
                val liveMapRoutePoints = remember(activeRide, activeDispatch, activeRideRoutePoints, bookingRoute, captainApproachRoute, resolvedCaptainPoint) {
                    when {
                        activeRide != null && activeRide.status == RideStatus.ONGOING.wireValue && resolvedCaptainPoint != null ->
                            captainApproachRoute?.points?.takeIf { it.size >= 2 }
                                ?: listOf(resolvedCaptainPoint, GeoPoint(activeRide.dropLat, activeRide.dropLng))
                        activeRide != null || activeDispatch != null -> activeRideRoutePoints
                        else -> bookingRoute?.points.orEmpty()
                    }
                }

                val isPreBookingOverview = activeRide == null && activeDispatch == null
                val effectivePinMode = if (isPreBookingOverview) overviewPinTarget else pinMode

                var overviewFocusTarget by remember { mutableStateOf<GeoPoint?>(null) }
                var overviewFocusZoom by remember {
                    mutableDoubleStateOf(Sawari.com.geo.MercatorMapProjection.DETAIL_PIN_ZOOM)
                }
                var overviewFocusSeq by remember { mutableIntStateOf(0) }
                var handledVmFocusSeq by remember { mutableIntStateOf(mapFocusEvent?.seq ?: 0) }
                LaunchedEffect(mapFocusEvent?.seq) {
                    val evt = mapFocusEvent
                    if (evt != null && evt.seq > handledVmFocusSeq) {
                        handledVmFocusSeq = evt.seq
                        overviewFocusTarget = evt.target
                        overviewFocusZoom = evt.zoom
                        overviewFocusSeq += 1
                    }
                }

                val activeCenterTooltip = remember(effectivePinMode, pickupLocation, dropLocation, userStrings.language) {
                    val isPickup = effectivePinMode == PinSelectionMode.PICKUP
                    val raw = if (isPickup) pickupLocation.displayName else dropLocation?.displayName
                    val cleaned = raw?.takeIf { it.isNotBlank() }?.let {
                        BijnorGeoFence.formatProminentLocalLabel(
                            candidates = listOf(it),
                            lat = if (isPickup) pickupLocation.lat else dropLocation?.lat,
                            lng = if (isPickup) pickupLocation.lng else dropLocation?.lng,
                            isPickup = isPickup
                        )
                    }
                    cleaned ?: if (isPickup) {
                        if (userStrings.language == Sawari.com.ui.i18n.SawariLanguage.HINDI) "यहाँ से पिकअप" else "Pick up here"
                    } else {
                        if (userStrings.language == Sawari.com.ui.i18n.SawariLanguage.HINDI) "यहाँ ड्रॉप करें" else "Drop here"
                    }
                }
                val activeConfirmLabel = if (effectivePinMode == PinSelectionMode.PICKUP) {
                    if (userStrings.language == Sawari.com.ui.i18n.SawariLanguage.HINDI) "पिकअप कन्फर्म" else "Confirm Pickup"
                } else {
                    if (userStrings.language == Sawari.com.ui.i18n.SawariLanguage.HINDI) "ड्रॉप कन्फर्म" else "Confirm Drop"
                }

                val pickupPillDisplay = remember(pickupLocation) {
                    BijnorGeoFence.sanitizeLocationLabel(
                        rawLabel = pickupLocation.displayName,
                        lat = pickupLocation.lat,
                        lng = pickupLocation.lng,
                        isPickup = true
                    )
                }
                val dropPillDisplay = remember(dropLocation) {
                    dropLocation?.let {
                        BijnorGeoFence.sanitizeLocationLabel(
                            rawLabel = it.displayName,
                            lat = it.lat,
                            lng = it.lng,
                            isPickup = false
                        )
                    }
                }
                BijnorDistrictMapView(
                    pickupLatLng = activeRide?.let { GeoPoint(it.pickupLat, it.pickupLng) }
                        ?: activeDispatch?.let { GeoPoint(it.pickupLat, it.pickupLng) }
                        ?: GeoPoint(pickupLocation.lat, pickupLocation.lng),
                    dropLatLng = activeRide?.let { GeoPoint(it.dropLat, it.dropLng) }
                        ?: activeDispatch?.let { GeoPoint(it.dropLat, it.dropLng) }
                        ?: dropLocation?.let { GeoPoint(it.lat, it.lng) },
                    stopLatLng = if (isPreBookingOverview) stopLocation?.let { GeoPoint(it.lat, it.lng) } else null,
                    routePoints = liveMapRoutePoints,
                    onlineCaptains = onlineCaptains,
                    isSatellite = isSatellite,
                    pinMode = effectivePinMode,
                    interactivePins = isPreBookingOverview && isOverviewPinpointActive,
                    onToggleSatellite = onToggleSatellite,
                    onPinMoved = onMapPinMoved,
                    onRequestGpsCenter = {
                        if (isPreBookingOverview) {
                            requestGpsOrCenter()
                        }
                    },
                    controlsTopPadding = if (isPreBookingOverview) 58.dp else 6.dp,
                    activeCaptainId = activeRide?.captainUid?.takeIf { it.isNotBlank() },
                    activeCaptainLocation = resolvedCaptainPoint,
                    activeCaptainVehicleType = liveAssignedCaptain?.vehicleType ?: activeRide?.vehicleType,
                    activeCaptainLabel = activeRide?.captainName?.take(12).orEmpty(),
                    activeCaptainBearingDeg = resolvedCaptainBearing,
                    approachingRoutePoints = approachingPolyline,
                    cameraFocusTarget = if (isPreBookingOverview) overviewFocusTarget else null,
                    cameraFocusZoom = overviewFocusZoom,
                    cameraFocusSeq = if (isPreBookingOverview) overviewFocusSeq else 0,
                    showDistrictBanner = !isPreBookingOverview,
                    showDefaultMapControls = !isPreBookingOverview || isFullMapMode,
                    showTileAttribution = !isPreBookingOverview || isFullMapMode,
                    useRedDestinationPinForDrop = isPreBookingOverview,
                    tapToPinEnabled = isPreBookingOverview,
                    showCompactZoomControls = isPreBookingOverview && !isFullMapMode,
                    showCenterPinConfirmBar = !isPreBookingOverview,
                    onCenterPinConfirmed = onConfirmCenterPin,
                    centerPinTooltipText = activeCenterTooltip,
                    centerPinConfirmLabel = activeConfirmLabel,
                    pickupPillText = if (isPreBookingOverview) pickupPillDisplay else null,
                    dropPillText = if (isPreBookingOverview) dropPillDisplay else null,
                    onEditPickupPillClick = if (isPreBookingOverview) {
                        {
                            entryField = RapidoEntryField.PICKUP
                            cameFromMapEdit = true
                            rideBookingStage = RideBookingStage.LOCATION_ENTRY
                        }
                    } else null,
                    onEditDropPillClick = if (isPreBookingOverview) {
                        {
                            entryField = RapidoEntryField.DROP
                            cameFromMapEdit = true
                            rideBookingStage = RideBookingStage.LOCATION_ENTRY
                        }
                    } else null,
                    modifier = Modifier.fillMaxSize()
                )

                // Live Arriving / On-Trip Captain Distance & ETA HUD Pill on Map
                if (activeRide != null && activeRide.isRideInProgress() && resolvedCaptainPoint != null) {
                    val isHindi = userStrings.language == Sawari.com.ui.i18n.SawariLanguage.HINDI
                    val capVehicle = VehicleType.fromRaw(liveAssignedCaptain?.vehicleType ?: activeRide.vehicleType)
                    val targetLat = if (isCaptainApproaching) activeRide.pickupLat else activeRide.dropLat
                    val targetLng = if (isCaptainApproaching) activeRide.pickupLng else activeRide.dropLng
                    val distKm = captainApproachRoute?.distanceKm
                        ?: BijnorGeoFence.calculateRoadDistanceKm(
                            resolvedCaptainPoint.latitude,
                            resolvedCaptainPoint.longitude,
                            targetLat,
                            targetLng
                        )
                    val straightMeters = BijnorGeoFence.calculateStraightDistanceMeters(
                        resolvedCaptainPoint.latitude,
                        resolvedCaptainPoint.longitude,
                        targetLat,
                        targetLng
                    )
                    val etaMin = captainApproachRoute?.durationMinutes
                        ?: BijnorGeoFence.calculateEtaMinutes(capVehicle, distKm)
                    val hudText = when {
                        activeRide.status == RideStatus.REACHED_DROP.wireValue ->
                            if (isHindi) "ड्रॉप लोकेशन पर पहुँच गए" else "Reached drop location"
                        activeRide.status == RideStatus.ONGOING.wireValue ->
                            if (isHindi) "ड्रॉप की ओर • $etaMin मि ($distKm किमी)" else "To drop • $etaMin min ($distKm km)"
                        activeRide.arrivedAtPickupAt > 0L ->
                            if (isHindi) "कैप्टन पिकअप पर आ गए" else "Captain at pickup"
                        straightMeters <= 120.0 ->
                            if (isHindi) "कैप्टन पास पहुँच गए हैं" else "Captain arriving now"
                        else ->
                            if (isHindi) "कैप्टन आ रहे हैं • $etaMin मि ($distKm किमी)" else "Captain arriving • $etaMin min ($distKm km)"
                    }
                    Surface(
                        shape = CircleShape,
                        color = CharcoalSurface.copy(alpha = 0.95f),
                        border = BorderStroke(1.2.dp, SawariEmerald.copy(alpha = 0.7f)),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 12.dp, end = 148.dp, bottom = 12.dp)
                            .testTag("user_live_captain_map_hud")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(SawariEmerald)
                            )
                            Text(
                                text = hudText,
                                style = MaterialTheme.typography.labelMedium,
                                color = SawariEmeraldBright,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (isPreBookingOverview) {
                    // Transparent Top-Left Drop & Pickup Buttons: tapping zooms to street level at that location so user drags map under fixed center pin
                    val isDropPin = overviewPinTarget == PinSelectionMode.DROP
                    val dropSelected = isOverviewPinpointActive && isDropPin
                    val pickupSelected = isOverviewPinpointActive && !isDropPin
                    val unselectedBorder = if (isSatellite) Color.White.copy(alpha = 0.6f) else Color(0xFF334155).copy(alpha = 0.72f)
                    val unselectedText = if (isSatellite) Color.White else Color(0xFF0F172A)
                    val dropAccent = if (isSatellite) Color(0xFFF87171) else Color(0xFFDC2626)
                    val dropText = if (isSatellite) Color(0xFFFEE2E2) else Color(0xFF991B1B)
                    val pickupAccent = if (isSatellite) Color(0xFF34D399) else Color(0xFF059669)
                    val pickupText = if (isSatellite) Color(0xFFD1FAE5) else Color(0xFF065F46)

                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .statusBarsPadding()
                            .padding(top = 8.dp, start = 12.dp)
                            .testTag("map_overview_pin_target_toggle"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = {
                                overviewPinTarget = PinSelectionMode.DROP
                                isOverviewPinpointActive = true
                                onPinModeChange(PinSelectionMode.DROP)
                                val targetPt = dropLocation?.let { GeoPoint(it.lat, it.lng) }
                                    ?: GeoPoint(pickupLocation.lat, pickupLocation.lng)
                                overviewFocusTarget = targetPt
                                overviewFocusZoom = Sawari.com.geo.MercatorMapProjection.DETAIL_PIN_ZOOM
                                overviewFocusSeq += 1
                            },
                            shape = CircleShape,
                            color = Color.Transparent,
                            border = BorderStroke(
                                width = if (dropSelected) 1.8.dp else 1.1.dp,
                                color = if (dropSelected) dropAccent else unselectedBorder
                            ),
                            shadowElevation = 0.dp,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("map_pin_target_drop")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (dropSelected) dropAccent else dropAccent.copy(alpha = 0.72f))
                                )
                                Text(
                                    text = userStrings.tr("Drop", "ड्रॉप"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (dropSelected) dropText else unselectedText,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        Surface(
                            onClick = {
                                overviewPinTarget = PinSelectionMode.PICKUP
                                isOverviewPinpointActive = true
                                onPinModeChange(PinSelectionMode.PICKUP)
                                overviewFocusTarget = GeoPoint(pickupLocation.lat, pickupLocation.lng)
                                overviewFocusZoom = Sawari.com.geo.MercatorMapProjection.DETAIL_PIN_ZOOM
                                overviewFocusSeq += 1
                            },
                            shape = CircleShape,
                            color = Color.Transparent,
                            border = BorderStroke(
                                width = if (pickupSelected) 1.8.dp else 1.1.dp,
                                color = if (pickupSelected) pickupAccent else unselectedBorder
                            ),
                            shadowElevation = 0.dp,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("map_pin_target_pickup")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (pickupSelected) pickupAccent else pickupAccent.copy(alpha = 0.72f))
                                )
                                Text(
                                    text = userStrings.tr("Pickup", "पिकअप"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (pickupSelected) pickupText else unselectedText,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }

                    // Bottom-Left Circular Back Button + "View Route" exit pill when zoomed into pinpoint mode
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 12.dp, bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = {
                                if (isFullMapMode) {
                                    isFullMapMode = false
                                } else if (isOverviewPinpointActive) {
                                    isOverviewPinpointActive = false
                                } else {
                                    entryField = RapidoEntryField.DROP
                                    cameFromMapEdit = false
                                    rideBookingStage = RideBookingStage.LOCATION_ENTRY
                                }
                            },
                            shape = CircleShape,
                            color = CharcoalSurface.copy(alpha = 0.96f),
                            border = BorderStroke(1.dp, GlassBorder),
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("map_vehicles_back_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = userStrings.back,
                                    tint = TextPrimary
                                )
                            }
                        }

                        if (isOverviewPinpointActive) {
                            Surface(
                                onClick = { isOverviewPinpointActive = false },
                                shape = CircleShape,
                                color = CharcoalSurface.copy(alpha = 0.96f),
                                border = BorderStroke(1.2.dp, SawariEmerald.copy(alpha = 0.85f)),
                                shadowElevation = 6.dp,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("map_view_route_pill")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = userStrings.tr("Done Pinning", "पिन पक्का करें"),
                                        tint = SawariEmerald,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = userStrings.tr("View Route", "रूट देखें"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // Screenshot 3 & 4 Bottom-Right GPS Recenter + "Add stop" Pill
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 12.dp, bottom = 12.dp),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = { requestGpsOrCenter() },
                            shape = CircleShape,
                            color = CharcoalSurface.copy(alpha = 0.96f),
                            border = BorderStroke(1.dp, GlassBorder),
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("map_overview_gps_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.MyLocation,
                                    contentDescription = userStrings.refreshLocationAction,
                                    tint = SawariBlue,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }

                        Surface(
                            onClick = {
                                entryField = RapidoEntryField.STOP
                                cameFromMapEdit = true
                                rideBookingStage = RideBookingStage.LOCATION_ENTRY
                            },
                            shape = CircleShape,
                            color = CharcoalSurface.copy(alpha = 0.96f),
                            border = BorderStroke(1.dp, if (stopLocation != null) SawariAmber else GlassBorder),
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("map_overview_add_stop_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AddCircle,
                                    contentDescription = null,
                                    tint = if (stopLocation != null) SawariAmberBright else TextPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (stopLocation != null) {
                                        userStrings.tr("Edit stop", "स्टॉप बदलें")
                                    } else {
                                        userStrings.tr("Add stop", "स्टॉप जोड़ें")
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (stopLocation != null) SawariAmberBright else TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                } else {
                    // Floating "Full Map" / "Show Booking" Toggle Pill during live ride / dispatch search
                    Surface(
                        onClick = { isFullMapMode = !isFullMapMode },
                        shape = CircleShape,
                        color = CharcoalSurface.copy(alpha = 0.96f),
                        border = BorderStroke(1.2.dp, SawariAmber),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 12.dp, bottom = 12.dp)
                            .testTag("user_toggle_full_map_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (isFullMapMode) Icons.Rounded.ExpandLess else Icons.Rounded.Fullscreen,
                                contentDescription = if (isFullMapMode) "Show Booking Panel" else "Expand Full Map",
                                tint = SawariAmberBright,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (isFullMapMode) userStrings.showBooking else userStrings.fullMap,
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // 3. Scrollable Bottom Booking Sheet (dynamically expands above soft keyboard)
            if (!isFullMapMode) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(sheetWeight),
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    color = CharcoalSurface,
                    border = BorderStroke(1.dp, GlassBorder),
                    shadowElevation = 16.dp
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize()
                    ) {
                        // Subtle tappable drag handle bar to collapse into Full Map
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { isFullMapMode = true }
                                .padding(top = 8.dp, bottom = 4.dp),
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

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .verticalScroll(bookingSheetScrollState)
                                .padding(horizontal = 18.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {

                    if (user.isEffectivelySuspended) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SawariCoral.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, SawariCoral),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Warning, contentDescription = null, tint = SawariCoral, modifier = Modifier.size(18.dp))
                                Text(
                                    text = userStrings.tr(
                                        "Account Suspended — You may finish this active ride safely. Your account will lock immediately afterward.",
                                        "खाता निलंबित — आप इस सक्रिय राइड को सुरक्षित रूप से पूरा कर सकते हैं। इसके तुरंत बाद आपका खाता लॉक हो जाएगा।"
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SawariCoral
                                )
                            }
                        }
                    }

                    if (!operationsSettings.acceptingNewRideBookings && activeRide == null && activeDispatch == null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SawariCoral.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, SawariCoral),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bookings_paused_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Block, contentDescription = null, tint = SawariCoral, modifier = Modifier.size(18.dp))
                                Text(
                                    text = userStrings.bookingsPausedBanner,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SawariCoral,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    val activeOtpParcels = remember(userParcels, featureConfig.parcelDeliveryEnabled) {
                        if (!featureConfig.parcelDeliveryEnabled) emptyList()
                        else userParcels.filter {
                            it.status == Sawari.com.model.ServiceBookingStatus.ACCEPTED.wireValue &&
                                it.deliveryOtp.trim().length == 4
                        }
                    }
                    activeOtpParcels.forEach { parcel ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = SawariAmber.copy(alpha = 0.16f),
                            border = BorderStroke(1.2.dp, SawariAmber),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("user_home_parcel_otp_${parcel.id}")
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
                                        text = userStrings.tr(
                                            "PARCEL PICKUP OTP (${parcel.itemCategory})",
                                            "पार्सल पिकअप OTP (${parcel.itemCategory})"
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SawariAmberBright,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = userStrings.tr(
                                            "Share with Captain ${parcel.captainName.ifBlank { "on the way" }} at pickup",
                                            "पिकअप पर कैप्टन ${parcel.captainName.ifBlank { "जो रास्ते में हैं" }} को यह OTP बताएं"
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                                Text(
                                    text = parcel.deliveryOtp,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = SawariAmber,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }

                    if (activeRide == null && activeDispatch == null) {
                        val distanceKm = dropLocation?.let {
                            bookingRoute?.distanceKm
                                ?: BijnorGeoFence.calculateRoadDistanceKm(pickupLocation.lat, pickupLocation.lng, it.lat, it.lng)
                        }
                        val livePlatformFeeInr = operationsSettings.effectivePlatformFeeInr
                        val selectedBaseFareForPreview = distanceKm?.let {
                            BijnorGeoFence.calculateSlabFareInr(
                                category = selectedBookingCategory,
                                distanceKm = it,
                                seatsCount = if (selectedBookingCategory.isSharing) selectedSeatsCount else 1,
                                fareSettings = fareSettings
                            ) + livePlatformFeeInr
                        }
                        val activeApplicablePromo = remember(selectedPromo, userPromos, selectedBaseFareForPreview) {
                            val chosen = selectedPromo?.takeIf { it.isActive }
                            if (chosen != null) chosen
                            else userPromos.firstOrNull { p ->
                                p.isActive && (selectedBaseFareForPreview == null || selectedBaseFareForPreview >= p.minRideFare)
                            }
                        }
                        val previewDiscountInr = remember(activeApplicablePromo, selectedBaseFareForPreview) {
                            if (activeApplicablePromo != null && selectedBaseFareForPreview != null) {
                                activeApplicablePromo.calculateDiscount(
                                    (selectedBaseFareForPreview - livePlatformFeeInr).coerceAtLeast(0L)
                                )
                            } else 0L
                        }

                        // Screenshot 4 Top Promo / Route Savings Banner inside rounded bottom sheet
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (previewDiscountInr > 0L) SawariEmeraldSurface else ElevatedCard,
                            border = BorderStroke(
                                1.dp,
                                if (previewDiscountInr > 0L) SawariEmerald.copy(alpha = 0.55f) else GlassBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("rapido_savings_strip")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalOffer,
                                        contentDescription = null,
                                        tint = if (previewDiscountInr > 0L) SawariEmeraldBright else SawariAmberBright,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (previewDiscountInr > 0L) {
                                            userStrings.tr(
                                                "You've saved ₹$previewDiscountInr on your ${selectedBookingCategory.localizedName(userStrings.language)} ride!",
                                                "आपने ${selectedBookingCategory.localizedName(userStrings.language)} राइड पर ₹$previewDiscountInr बचाए!"
                                            )
                                        } else if (distanceKm != null) {
                                            userStrings.tr(
                                                "Route: $distanceKm km • ${onlineCaptains.size} Captains online",
                                                "दूरी: $distanceKm किमी • ${onlineCaptains.size} कैप्टन ऑनलाइन"
                                            )
                                        } else {
                                            userStrings.tr("Select your ride category", "अपनी सवारी श्रेणी चुनें")
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (previewDiscountInr > 0L) SawariEmeraldBright else TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (fareSettings.surgeEnabled && fareSettings.surgePercent > 0L) {
                                    Surface(
                                        shape = CircleShape,
                                        color = SawariAmberSurface
                                    ) {
                                        Text(
                                            text = "+${fareSettings.surgePercent}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SawariAmberBright,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }

                        BookingCategory.entries.forEach { category ->
                            val isSelected = selectedBookingCategory == category
                            val seatsForCard = if (isSelected && category.isSharing) selectedSeatsCount else 1
                            val slabFare = distanceKm?.let {
                                BijnorGeoFence.calculateSlabFareInr(
                                    category = category,
                                    distanceKm = it,
                                    seatsCount = seatsForCard,
                                    fareSettings = fareSettings
                                )
                            }
                            val originalFare = slabFare?.let { it + livePlatformFeeInr }
                            val promoCut = if (slabFare != null && activeApplicablePromo != null && originalFare != null && originalFare >= activeApplicablePromo.minRideFare) {
                                activeApplicablePromo.calculateDiscount(slabFare)
                            } else 0L
                            val finalCardFare = originalFare?.let { (it - promoCut).coerceAtLeast(1L) }
                            val eta = distanceKm?.let { BijnorGeoFence.calculateEtaMinutes(category.captainVehicleType, it) }
                            BookingCategoryFareCard(
                                category = category,
                                fareInr = finalCardFare,
                                etaMinutes = eta,
                                selected = isSelected,
                                seatsCount = seatsForCard,
                                originalFareInr = if (promoCut > 0L) originalFare else null,
                                onClick = {
                                    onSelectBookingCategory(category)
                                    if (dropLocation != null) {
                                        hasUserTappedVehicle = true
                                    } else {
                                        entryField = RapidoEntryField.DROP
                                        rideBookingStage = RideBookingStage.LOCATION_ENTRY
                                    }
                                }
                            )

                            // Inline Seat Selector for Sharing Rides (1-3 for Auto Sharing, 1-4 for E-Rickshaw Sharing)
                            if (isSelected && category.isSharing) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = SawariAmber.copy(alpha = 0.10f),
                                    border = BorderStroke(1.dp, SawariAmber.copy(alpha = 0.55f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("sharing_seat_selector_card")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = userStrings.selectSeatsTitle,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = TextPrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "${category.maxSeats} ${userStrings.seatsLabel} • ${category.localizedName(userStrings.language)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            for (seatNum in 1..category.maxSeats) {
                                                val chosen = selectedSeatsCount == seatNum
                                                Surface(
                                                    onClick = { onSelectSeatsCount(seatNum) },
                                                    shape = CircleShape,
                                                    color = if (chosen) SawariAmber else CharcoalSurface,
                                                    border = BorderStroke(
                                                        1.5.dp,
                                                        if (chosen) SawariAmber else GlassBorder
                                                    ),
                                                    modifier = Modifier
                                                        .size(48.dp)
                                                        .testTag("seat_selector_$seatNum")
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Text(
                                                            text = "$seatNum",
                                                            style = MaterialTheme.typography.titleSmall,
                                                            color = if (chosen) OnAmberText else TextSecondary,
                                                            fontWeight = FontWeight.ExtraBold
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else if (activeRide != null) {
                        val liveCap = onlineCaptains.firstOrNull { it.captainId == activeRide.captainUid }
                        val resolvedSheetCapLat = when {
                            liveCap != null && activeRide.hasValidCaptainLocation ->
                                if (activeRide.captainLocationUpdatedAt > liveCap.updatedAt) activeRide.captainLat else liveCap.lat
                            liveCap != null -> liveCap.lat
                            activeRide.hasValidCaptainLocation -> activeRide.captainLat
                            else -> activeRide.pickupLat
                        }
                        val resolvedSheetCapLng = when {
                            liveCap != null && activeRide.hasValidCaptainLocation ->
                                if (activeRide.captainLocationUpdatedAt > liveCap.updatedAt) activeRide.captainLng else liveCap.lng
                            liveCap != null -> liveCap.lng
                            activeRide.hasValidCaptainLocation -> activeRide.captainLng
                            else -> activeRide.pickupLng
                        }
                        ActiveUserRideSheet(
                            ride = activeRide,
                            fareSettings = fareSettings,
                            chatMessageCount = activeRideMessages.size,
                            isBusy = isBusy,
                            liveTripShareEnabled = featureConfig.liveTripShareEnabled,
                            rideReceiptsEnabled = featureConfig.rideReceiptsEnabled,
                            liveCaptainLat = resolvedSheetCapLat,
                            liveCaptainLng = resolvedSheetCapLng,
                            onShowMessage = onShowMessage,
                            onCancelRideClick = { showCancelDialog = true },
                            onChatClick = { showChatDialog = true },
                            onPayOnlineWithRazorpay = { amountDue ->
                                onPayRideOnlineWithRazorpay(activeRide, amountDue)
                            },
                            onSubmitCaptainRating = { stars, tipInr -> onSubmitCaptainRating(activeRide.id, stars, tipInr) },
                            onSkipCaptainRating = { onSkipCaptainRating(activeRide.id) }
                        )
                    } else if (activeDispatch != null) {
                        SearchingDispatchSheet(
                            dispatch = activeDispatch,
                            isBusy = isBusy,
                            onUpdateExtraTip = { newTip ->
                                onUpdateSearchingExtraTip(activeDispatch.id, newTip)
                            },
                            onCancel = { onCancelDispatch(activeDispatch.id) }
                        )
                    }
                        }

                        // Pinned Book Now bar: appears immediately as soon as pickup + drop are set and user taps a vehicle
                        AnimatedVisibility(
                            visible = activeRide == null && activeDispatch == null && activeDrop != null && activeDistanceKm != null && hasUserTappedVehicle
                        ) {
                            val pinnedSeats = if (selectedBookingCategory.isSharing) {
                                selectedSeatsCount.coerceIn(1, selectedBookingCategory.maxSeats)
                            } else 1
                            val pinnedFare = activeDistanceKm?.let { km ->
                                BijnorGeoFence.calculateSlabFareInr(
                                    category = selectedBookingCategory,
                                    distanceKm = km,
                                    seatsCount = pinnedSeats,
                                    fareSettings = fareSettings
                                ) + operationsSettings.effectivePlatformFeeInr
                            }
                            Surface(
                                color = CharcoalSurface,
                                border = BorderStroke(1.dp, SubtleDivider),
                                shadowElevation = 10.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ride_book_now_bar")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = selectedBookingCategory.localizedName(userStrings.language),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (pinnedFare != null) "Est. ₹$pinnedFare • ${activeDistanceKm} km" else "",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = SawariEmeraldBright,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                    Button(
                                        onClick = { showRidePaymentPage = true },
                                        enabled = operationsSettings.acceptingNewRideBookings && !isBusy,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = SawariAmber,
                                            contentColor = OnAmberText
                                        ),
                                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 0.dp),
                                        modifier = Modifier
                                            .height(52.dp)
                                            .testTag("ride_book_now_button")
                                    ) {
                                        Text(
                                            text = if (!operationsSettings.acceptingNewRideBookings) {
                                                userStrings.bookingsPausedButton
                                            } else {
                                                userStrings.tr(
                                                    "Book ${selectedBookingCategory.localizedName(userStrings.language)}",
                                                    "${selectedBookingCategory.localizedName(userStrings.language)} बुक करें"
                                                )
                                            },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (operationsSettings.acceptingNewRideBookings) {
                                            Spacer(Modifier.width(6.dp))
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
                        } // End RIDE_BOOKING Column
                        } // End showRidePaymentPage/LocationEntry/PinOnMap else
                    } // End RIDE_BOOKING branch
                } // End when(activeTab)
            } // End weight(1f) content Box

            // 3. Persistent 4-Tab Material 3 Bottom Navigation Bar (Home | All Service | Wallet | History)
            if (!bookingKeyboardActive && activeTab != UserMainTab.RIDE_BOOKING) {
                HorizontalDivider(color = SubtleDivider)
                NavigationBar(
                    containerColor = CharcoalSurface,
                    contentColor = TextPrimary,
                    tonalElevation = 0.dp,
                    windowInsets = NavigationBarDefaults.windowInsets,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sawari_bottom_nav_bar")
                ) {
                    NavigationBarItem(
                        selected = activeTab == UserMainTab.HOME,
                        onClick = { onSelectTab(UserMainTab.HOME) },
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.Home,
                                contentDescription = userStrings.navHomeTab
                            )
                        },
                        label = {
                            Text(
                                text = userStrings.navHomeTab,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = if (activeTab == UserMainTab.HOME) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = SawariAmberBright,
                            selectedTextColor = SawariAmberBright,
                            indicatorColor = SawariAmberSurface,
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary
                        ),
                        modifier = Modifier.testTag("nav_tab_home")
                    )

                    NavigationBarItem(
                        selected = activeTab == UserMainTab.ALL_SERVICES,
                        onClick = { onSelectTab(UserMainTab.ALL_SERVICES) },
                        icon = {
                            BadgedBox(
                                badge = {
                                    if (isRideActivelyInProgress) {
                                        Badge(containerColor = SawariEmerald)
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.GridView,
                                    contentDescription = userStrings.navBookRideTab
                                )
                            }
                        },
                        label = {
                            Text(
                                text = userStrings.navBookRideTab,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = if (activeTab == UserMainTab.ALL_SERVICES) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = SawariAmberBright,
                            selectedTextColor = SawariAmberBright,
                            indicatorColor = SawariAmberSurface,
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary
                        ),
                        modifier = Modifier.testTag("nav_tab_all_services")
                    )

                    NavigationBarItem(
                        selected = activeTab == UserMainTab.WALLET,
                        onClick = { onSelectTab(UserMainTab.WALLET) },
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = userStrings.navWalletTab
                            )
                        },
                        label = {
                            Text(
                                text = userStrings.navWalletTab,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = if (activeTab == UserMainTab.WALLET) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = SawariEmeraldBright,
                            selectedTextColor = SawariEmeraldBright,
                            indicatorColor = SawariEmeraldSurface,
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary
                        ),
                        modifier = Modifier.testTag("nav_tab_wallet")
                    )

                    NavigationBarItem(
                        selected = activeTab == UserMainTab.RIDE_HISTORY,
                        onClick = { onSelectTab(UserMainTab.RIDE_HISTORY) },
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = userStrings.navRideHistoryTab
                            )
                        },
                        label = {
                            Text(
                                text = userStrings.navRideHistoryTab,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = if (activeTab == UserMainTab.RIDE_HISTORY) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = SawariAmberBright,
                            selectedTextColor = SawariAmberBright,
                            indicatorColor = SawariAmberSurface,
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary
                        ),
                        modifier = Modifier.testTag("nav_tab_ride_history")
                    )
                }
            }
        }

        // Right-side Notification Sidebar Overlay (opens when user taps top Notification icon)
        UserNotificationSidebarOverlay(
            visible = showNotificationSidebar,
            notifications = userNotifications,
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
                    notif.type.contains("referral", ignoreCase = true) ||
                        notif.type.contains("spin", ignoreCase = true) -> onSelectTab(UserMainTab.WALLET)
                    notif.rideId.isNotBlank() && (activeRide?.id == notif.rideId) -> openRideBookingEntry(true)
                }
            },
            onOpenSupport = { onOpenSupport(null) }
        )
    }
    }

    if (showSaveFavoriteDialog) {
        Sawari.com.ui.components.SaveFavoriteLocationDialog(
            pickupLocation = pickupLocation,
            dropLocation = dropLocation,
            onSave = onSaveFavorite,
            onDismiss = { showSaveFavoriteDialog = false }
        )
    }

    if (showManageFavoritesDialog) {
        Sawari.com.ui.components.ManageFavoritesDialog(
            favorites = userFavorites,
            onSelect = { fav ->
                searchQuery = ""
                onClearSearch()
                onSelectFavorite(fav)
            },
            onDelete = onDeleteFavorite,
            onDismiss = { showManageFavoritesDialog = false }
        )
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
            isCaptain = false,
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

    val activeAssignedCaptainLoc = remember(activeRide, onlineCaptains) {
        if (activeRide != null && activeRide.captainUid.isNotBlank()) {
            val fromOnline = onlineCaptains.firstOrNull { it.captainId == activeRide.captainUid }
                ?.takeIf { BijnorGeoFence.isInsideBijnorBounds(it.lat, it.lng) }
            val fromRide = activeRide.takeIf { it.hasValidCaptainLocation }
            when {
                fromOnline != null && fromRide != null -> {
                    if (fromRide.captainLocationUpdatedAt > fromOnline.updatedAt) {
                        GeoPoint(fromRide.captainLat, fromRide.captainLng)
                    } else {
                        GeoPoint(fromOnline.lat, fromOnline.lng)
                    }
                }
                fromOnline != null -> GeoPoint(fromOnline.lat, fromOnline.lng)
                fromRide != null -> GeoPoint(fromRide.captainLat, fromRide.captainLng)
                else -> null
            }
        } else null
    }

    if (showSosDialog) {
        val sosLat = activeAssignedCaptainLoc?.latitude ?: activeRide?.pickupLat ?: activeDispatch?.pickupLat ?: pickupLocation.lat
        val sosLng = activeAssignedCaptainLoc?.longitude ?: activeRide?.pickupLng ?: activeDispatch?.pickupLng ?: pickupLocation.lng
        if (activeRide != null) {
            SafetyShieldSosMenuDialog(
                ride = activeRide,
                isCaptain = false,
                latitude = sosLat,
                longitude = sosLng,
                adminHelplinePhone = fareSettings.adminHelplinePhone,
                isBusy = isBusy,
                onTriggerEmergencySosToAdmin = {
                    onTriggerSafetyAlert(activeRide, SAFETY_ALERT_SOS, SAFETY_TRIGGER_PASSENGER, sosLat, sosLng)
                },
                onDismiss = { showSosDialog = false }
            )
        } else {
            SosEmergencyDialog(
                lat = sosLat,
                lng = sosLng,
                adminHelplinePhone = fareSettings.adminHelplinePhone,
                onDismiss = { showSosDialog = false }
            )
        }
    }

    if (showChatDialog && activeRide != null) {
        RideQuickChatDialog(
            otherPartyName = activeRide.captainName,
            currentRole = "USER",
            messages = activeRideMessages,
            onSendMessage = { txt -> onSendChatMessage(activeRide.id, txt) },
            onDismiss = { showChatDialog = false }
        )
    }

    if (showCancelDialog && activeRide != null) {
        CancelRideReasonDialog(
            isCaptain = false,
            isBusy = isBusy,
            onDismiss = { showCancelDialog = false },
            onConfirmCancel = { reason ->
                showCancelDialog = false
                onCancelRideWithReason(activeRide.id, reason)
            }
        )
    }
}

@Composable
private fun SearchingDispatchSheet(
    dispatch: DispatchRequest,
    isBusy: Boolean,
    onUpdateExtraTip: (Long) -> Unit = {},
    onCancel: () -> Unit
) {
    val strings = Sawari.com.ui.i18n.LocalSawariStrings.current
    val vName = VehicleType.fromRaw(dispatch.vehicleType).localizedName(strings.language)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "${strings.searchingNearbyPrefix} $vName ${strings.captainsSuffix}",
            style = MaterialTheme.typography.titleLarge,
            color = SawariAmberBright
        )
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = SawariAmber)
        val cleanDispatchPickup = BijnorGeoFence.sanitizeLocationLabel(dispatch.pickupAddress, dispatch.pickupLat, dispatch.pickupLng, true)
        val cleanDispatchDrop = BijnorGeoFence.sanitizeLocationLabel(dispatch.dropAddress, dispatch.dropLat, dispatch.dropLng, false)
        Text(
            text = "$cleanDispatchPickup -> $cleanDispatchDrop",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
        Text(
            text = buildString {
                append("${dispatch.distanceKm} km")
                if (dispatch.discountInr > 0L) {
                    append(" • ₹${dispatch.totalRideFareInr} • ${dispatch.promoCode}: -₹${dispatch.discountInr}")
                }
                if (dispatch.extraTipInr > 0L) {
                    append(" • Extra +₹${dispatch.extraTipInr}")
                }
                append(" • ${strings.totalPayableLabel}: ₹${dispatch.fareInr}")
            },
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary
        )

        // Live "Add Extra Money" priority boost while searching for Captains
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = ElevatedCard,
            border = BorderStroke(
                1.dp,
                if (dispatch.extraTipInr > 0L) SawariEmerald else GlassBorder
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("searching_extra_money_card")
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.tr(
                                "Add Extra Money for Faster Pickup",
                                "तेज़ पिकअप के लिए अतिरिक्त राशि जोड़ें"
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = if (dispatch.extraTipInr > 0L) {
                                strings.tr(
                                    "Boost active: Captains see +₹${dispatch.extraTipInr} Extra",
                                    "बूस्ट सक्रिय: कैप्टन को +₹${dispatch.extraTipInr} अतिरिक्त दिखेंगे"
                                )
                            } else {
                                strings.tr(
                                    "Tap to add extra money so Captains accept faster",
                                    "कैप्टन जल्दी स्वीकार करें इसके लिए अतिरिक्त राशि जोड़ें"
                                )
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (dispatch.extraTipInr > 0L) SawariEmeraldBright else TextSecondary
                        )
                    }
                    if (dispatch.extraTipInr > 0L) {
                        Surface(
                            onClick = { if (!isBusy) onUpdateExtraTip(0L) },
                            shape = RoundedCornerShape(8.dp),
                            color = SawariCoral.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, SawariCoral.copy(alpha = 0.45f)),
                            modifier = Modifier.testTag("searching_extra_reset_button")
                        ) {
                            Text(
                                text = strings.tr("Clear ₹${dispatch.extraTipInr}", "हटाएं ₹${dispatch.extraTipInr}"),
                                style = MaterialTheme.typography.labelSmall,
                                color = SawariCoral,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(10L, 20L, 30L, 50L).forEach { increment ->
                        val nextAmount = Sawari.com.model.clampPassengerTipInr(dispatch.extraTipInr + increment)
                        val canIncrease = !isBusy && dispatch.extraTipInr < Sawari.com.model.MAX_PASSENGER_TIP_INR
                        Surface(
                            onClick = { onUpdateExtraTip(nextAmount) },
                            enabled = canIncrease,
                            shape = RoundedCornerShape(10.dp),
                            color = CharcoalSurface,
                            border = BorderStroke(1.dp, SawariEmerald.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("searching_add_extra_$increment")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "+₹$increment",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = SawariEmeraldBright,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }

        if (dispatch.walletPaidAmount > 0L) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SawariEmerald.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, SawariEmerald.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (dispatch.walletDeducted) {
                            "${strings.paidViaWalletLabel}: ₹${dispatch.walletPaidAmount} • ${strings.cashToPayLabel}: ₹${dispatch.effectiveCashToPayInr}"
                        } else {
                            "${strings.tr("Wallet on OTP", "OTP पर वॉलेट से")}: ₹${dispatch.walletPaidAmount} • ${strings.cashToPayLabel}: ₹${dispatch.effectiveCashToPayInr}"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = SawariEmerald,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings.walletInstantDeductionNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
        }
        OutlinedButton(
            onClick = onCancel,
            enabled = !isBusy,
            border = BorderStroke(1.dp, SawariCoral),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("cancel_ride_button")
        ) {
            Text(
                text = if (dispatch.walletPaidAmount > 0L && dispatch.walletDeducted) "${strings.cancelSearch} (+₹${dispatch.walletPaidAmount})" else strings.cancelSearch,
                color = SawariCoral,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun ActiveUserRideSheet(
    ride: SawariRide,
    fareSettings: FareSettings,
    chatMessageCount: Int,
    isBusy: Boolean,
    liveTripShareEnabled: Boolean = true,
    rideReceiptsEnabled: Boolean = true,
    liveCaptainLat: Double = ride.pickupLat,
    liveCaptainLng: Double = ride.pickupLng,
    onShowMessage: (String) -> Unit = {},
    onCancelRideClick: () -> Unit,
    onChatClick: () -> Unit,
    onPayOnlineWithRazorpay: (Long) -> Unit = {},
    onSubmitCaptainRating: (Long, Long) -> Unit,
    onSkipCaptainRating: () -> Unit
) {
    val context = LocalContext.current
    val strings = Sawari.com.ui.i18n.LocalSawariStrings.current
    var rating by remember(ride.id) { mutableIntStateOf(5) }
    var selectedTipInr by remember(ride.id) { mutableStateOf(0L) }
    val localizedVehicle = VehicleType.fromRaw(ride.vehicleType).localizedName(strings.language)

    when (RideStatus.fromRaw(ride.status)) {
        RideStatus.SEARCHING -> {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "${strings.searchingNearbyPrefix} $localizedVehicle ${strings.captainsSuffix}",
                    style = MaterialTheme.typography.titleLarge,
                    color = SawariAmberBright
                )
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = SawariAmber)
                val cleanRidePickup = BijnorGeoFence.sanitizeLocationLabel(ride.pickupAddress, ride.pickupLat, ride.pickupLng, true)
                val cleanRideDrop = BijnorGeoFence.sanitizeLocationLabel(ride.dropAddress, ride.dropLat, ride.dropLng, false)
                Text(
                    text = "$cleanRidePickup -> $cleanRideDrop",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Text(
                    text = "${ride.distanceKm} km • ${strings.totalPayableLabel}: ₹${ride.fareInr}",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                OutlinedButton(
                    onClick = onCancelRideClick,
                    enabled = !isBusy,
                    border = BorderStroke(1.dp, SawariCoral),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("cancel_ride_button")
                ) {
                    Text(strings.cancelRide, color = SawariCoral, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        RideStatus.ACCEPTED, RideStatus.ONGOING, RideStatus.REACHED_DROP -> {
            val isOngoing = ride.status == RideStatus.ONGOING.wireValue || ride.status == RideStatus.REACHED_DROP.wireValue
            val statusLabel = when {
                ride.status == RideStatus.REACHED_DROP.wireValue -> strings.reachedDropLocation
                ride.status == RideStatus.ONGOING.wireValue -> strings.rideInProgress
                ride.arrivedAtPickupAt > 0L -> strings.captainAtPickup
                else -> strings.captainArriving
            }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isOngoing || ride.arrivedAtPickupAt > 0L) SawariEmerald.copy(alpha = 0.14f) else SawariAmber.copy(alpha = 0.16f),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isOngoing || ride.arrivedAtPickupAt > 0L) SawariEmerald else SawariAmberBright,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (liveTripShareEnabled) {
                            OutlinedButton(
                                onClick = {
                                    shareLiveRideLocation(
                                        context = context,
                                        ride = ride,
                                        liveLat = liveCaptainLat,
                                        liveLng = liveCaptainLng,
                                        preferWhatsApp = true
                                    )
                                },
                                border = BorderStroke(1.dp, SawariEmerald),
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("user_share_live_ride_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = strings.tr("Share Live Ride on WhatsApp", "WhatsApp पर लाइव राइड शेयर करें"),
                                    tint = SawariEmerald,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = strings.tr("Share", "शेयर करें"),
                                    color = SawariEmerald,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = onChatClick,
                            border = BorderStroke(1.dp, SawariAmber),
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("user_ride_chat_button")
                        ) {
                            Icon(Icons.Rounded.ChatBubble, contentDescription = strings.chatLabel, tint = SawariAmberBright, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (chatMessageCount > 0) "${strings.chatLabel} ($chatMessageCount)" else strings.chatLabel,
                                color = SawariAmberBright,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                // Live 3-Minute Free Waiting Countdown & Auto-Charge Banner
                PickupWaitingTimerBanner(ride = ride, fareSettings = fareSettings)

                // Captain Details Card
                Sawari3DGlassCard(highlighted = true, accentColor = SawariEmerald) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Base64ImageThumbnail(
                            base64 = ride.captainSelfieBase64,
                            contentDescription = "Captain Selfie",
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ride.captainName, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                            Text(
                                text = "$localizedVehicle • ${ride.captainVehicleNumber}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SawariAmberBright
                            )
                        }
                        IconButton(
                            onClick = {
                                val dialNum = Sawari.com.model.formatIndianDialNumber(ride.captainPhone)
                                if (dialNum.isNotBlank()) {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$dialNum")))
                                    }
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(SawariEmerald.copy(alpha = 0.2f))
                        ) {
                            Icon(Icons.Rounded.Call, contentDescription = "Call Captain", tint = SawariEmerald)
                        }
                    }
                }

                if (ride.walletPaidAmount > 0L) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SawariEmerald.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, SawariEmerald.copy(alpha = 0.45f)),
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
                                text = if (ride.walletDeducted || isOngoing) {
                                    "${strings.paidViaWalletLabel}: ₹${ride.walletPaidAmount}"
                                } else {
                                    "${strings.tr("Wallet on OTP", "OTP पर वॉलेट से")}: ₹${ride.walletPaidAmount}"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = SawariAmberBright,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${strings.cashToPayLabel}: ₹${ride.effectiveCashToPayInr}",
                                style = MaterialTheme.typography.labelLarge,
                                color = SawariEmerald,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                if (!isOngoing) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = SawariAmber.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, SawariAmber),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("user_ride_otp_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(strings.rideStartOtpTitle, style = MaterialTheme.typography.labelSmall, color = SawariAmberBright, fontWeight = FontWeight.ExtraBold)
                                Text(strings.shareOtpWithCaptain, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                            Text(
                                text = ride.rideOtp,
                                style = MaterialTheme.typography.headlineMedium,
                                color = SawariAmber,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("user_ride_otp_value")
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onCancelRideClick,
                        enabled = !isBusy,
                        border = BorderStroke(1.dp, SawariCoral),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("user_cancel_accepted_ride_button")
                    ) {
                        Text(
                            text = if (ride.walletPaidAmount > 0L && ride.walletDeducted) "${strings.cancelRide} (+₹${ride.walletPaidAmount})" else strings.cancelRide,
                            color = SawariCoral,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else {
                    // Anti-Fraud OTP-Based Lock: strictly hide Cancel Ride once OTP verified & ride is ONGOING
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ElevatedCard,
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("user_cancel_locked_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = SawariAmber, modifier = Modifier.size(16.dp))
                            Text(
                                text = strings.tripStartedCancelLocked,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }

        RideStatus.AWAITING_PAYMENT -> {
            val cashDue = ride.effectiveCashToPayInr
            val paidFullOnlineOrWallet = cashDue == 0L && ride.totalOnlineOrWalletPaidInr > 0L
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.testTag("user_payment_summary_sheet")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Payments, contentDescription = null, tint = SawariEmerald, modifier = Modifier.size(28.dp))
                    Text(
                        text = strings.paymentSummaryTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ElevatedCard,
                    border = BorderStroke(1.5.dp, SawariEmerald.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val baseFare = (ride.totalRideFareInr - ride.waitingChargeInr).coerceAtLeast(0L)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(strings.totalRideFareLabel, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Text("₹$baseFare", style = MaterialTheme.typography.bodySmall, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                        }
                        if (ride.waitingChargeInr > 0L) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(strings.waitingFeeLabel, style = MaterialTheme.typography.bodySmall, color = SawariAmberBright)
                                Text("+₹${ride.waitingChargeInr}", style = MaterialTheme.typography.bodySmall, color = SawariAmberBright, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        if (ride.discountInr > 0L) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${strings.promoDiscountLabel} (${ride.promoCode})", style = MaterialTheme.typography.bodySmall, color = SawariEmerald)
                                Text("-₹${ride.discountInr}", style = MaterialTheme.typography.bodySmall, color = SawariEmerald, fontWeight = FontWeight.Bold)
                            }
                        }
                        if (ride.walletPaidAmount > 0L) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(strings.paidViaWalletLabel, style = MaterialTheme.typography.bodySmall, color = SawariBlue)
                                Text("-₹${ride.walletPaidAmount}", style = MaterialTheme.typography.bodySmall, color = SawariBlue, fontWeight = FontWeight.Bold)
                            }
                        }
                        if (ride.onlinePaidAmount > 0L) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(strings.tr("Paid Online (Razorpay)", "ऑनलाइन भुगतान (Razorpay)"), style = MaterialTheme.typography.bodySmall, color = SawariEmeraldBright)
                                Text("-₹${ride.onlinePaidAmount}", style = MaterialTheme.typography.bodySmall, color = SawariEmeraldBright, fontWeight = FontWeight.Bold)
                            }
                        }
                        HorizontalDivider(color = SubtleDivider)
                        Text(
                            text = if (paidFullOnlineOrWallet) {
                                if (ride.onlinePaidAmount > 0L) {
                                    strings.tr("₹${ride.onlinePaidAmount} Paid Online via Razorpay", "Razorpay से ₹${ride.onlinePaidAmount} ऑनलाइन भुगतान पूर्ण")
                                } else {
                                    strings.paidFullViaWallet
                                }
                            } else {
                                strings.tr(
                                    "₹$cashDue Due • Pay Online (Razorpay) or Cash",
                                    "₹$cashDue बकाया • ऑनलाइन (Razorpay) या नकद दें"
                                )
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = SawariEmerald,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                if (cashDue > 0L) {
                    if (ride.onlinePaymentRequestedAt > 0L) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SawariEmerald.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, SawariEmerald),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = strings.tr(
                                    "Captain is waiting for Online Payment — tap below to pay via Razorpay",
                                    "कैप्टन ऑनलाइन भुगतान का इंतजार कर रहे हैं — Razorpay से देने के लिए नीचे टैप करें"
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = SawariEmeraldBright,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    Button(
                        onClick = { onPayOnlineWithRazorpay(cashDue) },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SawariEmerald,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("user_pay_ride_online_razorpay_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Payments,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = strings.tr("Pay ₹$cashDue Online (Razorpay)", "₹$cashDue ऑनलाइन दें (Razorpay)"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    Text(
                        text = strings.tr(
                            "Pay online via UPI / Card / NetBanking directly to Sawari, or hand ₹$cashDue Cash to your Captain.",
                            "UPI / कार्ड / नेटबैंकिंग से सीधे सवारी को ऑनलाइन भुगतान करें, या कैप्टन को ₹$cashDue नकद दें।"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SawariAmber.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, SawariAmber.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(
                            color = SawariAmberBright,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = if (cashDue > 0L) {
                                "${strings.tr("Or pay ₹$cashDue Cash", "या ₹$cashDue नकद दें")} • ${strings.waitingForCaptainConfirm}"
                            } else {
                                strings.waitingForCaptainConfirm
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        RideStatus.COMPLETED -> {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.testTag("user_rate_captain_sheet")
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(SawariEmerald.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = strings.rideCompletedTitle,
                        tint = SawariEmerald,
                        modifier = Modifier.size(38.dp)
                    )
                }
                Text(
                    text = strings.rateYourCaptainTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "${strings.paymentSettledRatePrompt} ${ride.captainName.ifBlank { "" }}?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (star in 1..5) {
                        IconButton(
                            onClick = { rating = star },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = if (star <= rating) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                contentDescription = "$star Star",
                                tint = SawariAmber,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                }

                // Passenger 'Add Tip' Option on Ride Completion Screen
                Sawari.com.ui.components.PassengerAddTipSection(
                    captainName = ride.captainName,
                    selectedTipInr = selectedTipInr,
                    onTipChange = { selectedTipInr = it }
                )

                if (rideReceiptsEnabled) {
                    OutlinedButton(
                        onClick = {
                            generateAndShareRideReceiptPdf(
                                context = context,
                                ride = ride,
                                onResultMessage = onShowMessage
                            )
                        },
                        border = BorderStroke(1.dp, SawariBlue.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("user_completed_share_receipt_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                            contentDescription = strings.tr("Share Ride Receipt PDF", "राइड रसीद PDF शेयर करें"),
                            tint = SawariBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = strings.tr("Share Ride Receipt (PDF)", "राइड रसीद (PDF) शेयर करें"),
                            color = SawariBlue,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onSkipCaptainRating,
                        enabled = !isBusy,
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("user_skip_captain_rating_button")
                    ) {
                        Text(strings.skip, color = TextSecondary, fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = { onSubmitCaptainRating(rating.toLong(), selectedTipInr) },
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1.8f)
                            .height(50.dp)
                            .testTag("user_submit_captain_rating_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SawariEmerald,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        )
                    ) {
                        Text(
                            text = if (selectedTipInr > 0L) "${strings.submitRatingAndTip} (₹$selectedTipInr)" else strings.submitRatingOnly,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        RideStatus.CANCELLED -> Unit
    }
}
