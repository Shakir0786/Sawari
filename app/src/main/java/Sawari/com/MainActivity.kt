package Sawari.com

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import android.app.Activity
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import Sawari.com.geo.GeoPoint
import Sawari.com.geo.fetchFreshBijnorLocation
import Sawari.com.geo.hasLocationPermission
import Sawari.com.model.AdMobAudience
import Sawari.com.model.CaptainActiveOrderKind
import Sawari.com.model.CaptainMainTab
import Sawari.com.model.KycRequest
import Sawari.com.model.RideStatus
import Sawari.com.model.SawariCaptain
import Sawari.com.model.SawariUser
import Sawari.com.model.ServiceBookingStatus
import Sawari.com.model.SupportChatMessage
import Sawari.com.model.SupportComplaint
import Sawari.com.model.UiState
import Sawari.com.notifications.RideAlertSoundController
import Sawari.com.notifications.SawariNotificationHelper
import Sawari.com.ui.components.NoInternetBlockingOverlay
import Sawari.com.ui.components.Sawari3DGlassCard
import Sawari.com.ui.i18n.LocalSawariStrings
import Sawari.com.ui.i18n.stringsFor
import Sawari.com.ui.screens.AccountSuspendedLockScreen
import Sawari.com.ui.screens.CaptainAnalyticsDashboardScreen
import Sawari.com.ui.screens.CaptainAuthScreen
import Sawari.com.ui.screens.CaptainChallengesScreen
import Sawari.com.ui.screens.CaptainDashboardScreen
import Sawari.com.ui.screens.CaptainDutyPassScreen
import Sawari.com.ui.screens.CaptainKycScreen
import Sawari.com.ui.screens.CaptainKycStatusScreen
import Sawari.com.ui.screens.CaptainPromoWalletScreen
import Sawari.com.ui.screens.CaptainServiceOrdersScreen
import Sawari.com.ui.screens.ForceUpdateBlockingScreen
import Sawari.com.ui.screens.LandingScreen
import Sawari.com.ui.screens.MaintenanceModeBlockingScreen
import Sawari.com.ui.screens.ReferralProgramScreen
import Sawari.com.ui.screens.SpinAndWinScreen
import Sawari.com.ui.screens.SupportCenterScreen
import Sawari.com.ui.screens.UserAuthScreen
import Sawari.com.ui.screens.UserHomeScreen
import Sawari.com.ui.screens.UserParcelDeliveryScreen
import Sawari.com.ui.screens.UserRentalOutstationScreen
import Sawari.com.ui.screens.UserScheduledRideScreen
import Sawari.com.ui.screens.UserWalletScreen
import Sawari.com.ui.theme.ObsidianBg
import Sawari.com.ui.theme.OnAmberText
import Sawari.com.ui.theme.SawariAmber
import Sawari.com.ui.theme.SawariAmberDark
import Sawari.com.ui.theme.SawariCoral
import Sawari.com.ui.theme.SawariTheme
import Sawari.com.ui.theme.TextPrimary
import Sawari.com.ui.theme.TextSecondary
import Sawari.com.util.InternetConnectionStatus
import Sawari.com.util.SawariAppOpenAdController
import Sawari.com.util.SawariInterstitialAdController
import Sawari.com.util.SawariNativeAdLoader
import Sawari.com.util.SawariNetworkMonitor
import Sawari.com.util.SawariRewardedAdManager
import Sawari.com.viewmodel.AppRole
import Sawari.com.viewmodel.AuthMode
import Sawari.com.viewmodel.CaptainChallengesTab
import Sawari.com.viewmodel.SawariViewModel
import com.google.firebase.FirebaseApp
import com.razorpay.PaymentData
import com.razorpay.PaymentResultWithDataListener
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed class RazorpayActivityEvent {
    data class Success(
        val paymentId: String?,
        val orderId: String?,
        val signature: String?
    ) : RazorpayActivityEvent()

    data class Error(
        val code: Int,
        val description: String?
    ) : RazorpayActivityEvent()
}

class MainActivity : ComponentActivity(), PaymentResultWithDataListener {
    private val _pendingRideAlertAction = MutableStateFlow<Pair<String, String>?>(null)
    private val _pendingRazorpayEvent = MutableStateFlow<RazorpayActivityEvent?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Avoid eager Checkout.preload() at cold start because Razorpay's hidden applicationContext
        // WebView can trigger Chromium renderer termination (aw_browser_terminator code -1).
        // Razorpay Checkout initializes on-demand cleanly inside SawariRazorpayHelper.launchCheckout().
        val firebaseInitError = ensureFirebaseInitialized(applicationContext)
        runCatching { SawariNotificationHelper.ensureChannelsCreated(applicationContext) }
            .onFailure { Log.w("MainActivity", "Notification channel setup warning", it) }
        extractRideAlertAction(intent)
        runCatching {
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
        }.onFailure { Log.w("MainActivity", "EdgeToEdge setup warning", it) }
        setContent {
            var startupError by remember { mutableStateOf(firebaseInitError) }
            if (startupError != null) {
                SawariTheme {
                    StartupRecoveryScreen(
                        errorDetail = startupError.orEmpty(),
                        onRetry = {
                            startupError = ensureFirebaseInitialized(applicationContext)
                        }
                    )
                }
            } else {
                SawariAppRoot(
                    pendingRideAlertActionFlow = _pendingRideAlertAction.asStateFlow(),
                    onConsumeRideAlertAction = { _pendingRideAlertAction.value = null },
                    pendingRazorpayEventFlow = _pendingRazorpayEvent.asStateFlow(),
                    onConsumeRazorpayEvent = { _pendingRazorpayEvent.value = null },
                    onSystemBarDarkModeChanged = { isDark ->
                        runCatching {
                            val style = if (isDark) {
                                SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                            } else {
                                SystemBarStyle.light(
                                    android.graphics.Color.TRANSPARENT,
                                    android.graphics.Color.TRANSPARENT
                                )
                            }
                            enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                        }
                    }
                )
            }
        }
    }

    private fun ensureFirebaseInitialized(appContext: Context): String? {
        return try {
            if (FirebaseApp.getApps(appContext).isEmpty()) {
                val app = FirebaseApp.initializeApp(appContext)
                if (app == null && FirebaseApp.getApps(appContext).isEmpty()) {
                    return "Firebase configuration (app/google-services.json) is missing in this APK build. " +
                        "Please make sure app/google-services.json is present in your repository before building the APK."
                }
            }
            null
        } catch (t: Throwable) {
            Log.e("MainActivity", "Firebase initialization failed at startup", t)
            t.localizedMessage ?: t::class.java.simpleName
        }
    }

    override fun onPaymentSuccess(razorpayPaymentID: String?, paymentData: PaymentData?) {
        _pendingRazorpayEvent.value = RazorpayActivityEvent.Success(
            paymentId = razorpayPaymentID ?: paymentData?.paymentId,
            orderId = paymentData?.orderId,
            signature = paymentData?.signature
        )
    }

    override fun onPaymentError(code: Int, response: String?, paymentData: PaymentData?) {
        _pendingRazorpayEvent.value = RazorpayActivityEvent.Error(
            code = code,
            description = response
        )
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractRideAlertAction(intent)
    }

    private fun extractRideAlertAction(intent: Intent?) {
        val action = intent?.getStringExtra(SawariNotificationHelper.EXTRA_RIDE_ALERT_ACTION).orEmpty()
        val dispatchId = intent?.getStringExtra(SawariNotificationHelper.EXTRA_DISPATCH_ID).orEmpty()
        if (action.isNotBlank() && dispatchId.isNotBlank()) {
            RideAlertSoundController.stopAlert(applicationContext)
            _pendingRideAlertAction.value = action to dispatchId
            intent?.removeExtra(SawariNotificationHelper.EXTRA_RIDE_ALERT_ACTION)
            intent?.removeExtra(SawariNotificationHelper.EXTRA_DISPATCH_ID)
        }
    }
}

@Composable
fun SawariAppRoot(
    pendingRideAlertActionFlow: StateFlow<Pair<String, String>?> = remember { MutableStateFlow(null) },
    onConsumeRideAlertAction: () -> Unit = {},
    pendingRazorpayEventFlow: StateFlow<RazorpayActivityEvent?> = remember { MutableStateFlow(null) },
    onConsumeRazorpayEvent: () -> Unit = {},
    onSystemBarDarkModeChanged: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val viewModel: SawariViewModel = viewModel(factory = SawariViewModel.Factory)
    val activeAppTheme by viewModel.activeAppTheme.collectAsStateWithLifecycle()

    LaunchedEffect(activeAppTheme) {
        onSystemBarDarkModeChanged(activeAppTheme.isDark)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        SawariNotificationHelper.ensureChannelsCreated(context)
    }

    LaunchedEffect(Unit) {
        SawariNotificationHelper.ensureChannelsCreated(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !SawariNotificationHelper.hasPostNotificationsPermission(context)
        ) {
            val prefs = context.getSharedPreferences("sawari_notif_prefs", Context.MODE_PRIVATE)
            if (!prefs.getBoolean("asked_post_notifications", false)) {
                prefs.edit().putBoolean("asked_post_notifications", true).apply()
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val pendingRideAlertAction by pendingRideAlertActionFlow.collectAsStateWithLifecycle()
    LaunchedEffect(pendingRideAlertAction) {
        pendingRideAlertAction?.let { (action, dispatchId) ->
            viewModel.handleIncomingRideAlertAction(action, dispatchId)
            onConsumeRideAlertAction()
        }
    }

    val pendingRazorpayEvent by pendingRazorpayEventFlow.collectAsStateWithLifecycle()
    LaunchedEffect(pendingRazorpayEvent) {
        pendingRazorpayEvent?.let { event ->
            when (event) {
                is RazorpayActivityEvent.Success -> viewModel.handleRazorpayPaymentSuccess(
                    razorpayPaymentId = event.paymentId,
                    orderId = event.orderId,
                    signature = event.signature
                )
                is RazorpayActivityEvent.Error -> viewModel.handleRazorpayPaymentError(
                    code = event.code,
                    description = event.description
                )
            }
            onConsumeRazorpayEvent()
        }
    }

    val currentRole by viewModel.currentRole.collectAsStateWithLifecycle()
    val isRestoringSession by viewModel.isRestoringSession.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val appSettings by viewModel.appSettings.collectAsStateWithLifecycle()
    val appLanguage by viewModel.appLanguage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    val needsForceUpdate = remember(appSettings) {
        appSettings.requiresForceUpdate(BuildConfig.VERSION_CODE, BuildConfig.VERSION_NAME)
    }

    val appContext = context.applicationContext
    val networkStatusFlow = remember(appContext) { SawariNetworkMonitor.observeStatus(appContext) }
    val observedNetworkStatus by networkStatusFlow.collectAsStateWithLifecycle(
        initialValue = SawariNetworkMonitor.currentStatus(appContext)
    )
    var manualNetworkCheckStatus by remember { mutableStateOf<InternetConnectionStatus?>(null) }
    LaunchedEffect(observedNetworkStatus) {
        manualNetworkCheckStatus = null
    }
    val effectiveNetworkStatus = manualNetworkCheckStatus ?: observedNetworkStatus

    SawariTheme(appTheme = activeAppTheme) {
        CompositionLocalProvider(LocalSawariStrings provides stringsFor(appLanguage)) {
            Box(modifier = Modifier.fillMaxSize()) {
                Scaffold(
                    containerColor = ObsidianBg,
                    snackbarHost = {
                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier
                                .navigationBarsPadding()
                                .imePadding()
                        )
                    }
                ) { _ ->
                    when {
                        needsForceUpdate -> {
                            ForceUpdateBlockingScreen(
                                settings = appSettings,
                                onShowMessage = viewModel::showMessage
                            )
                        }
                        appSettings.maintenanceMode -> {
                            MaintenanceModeBlockingScreen(
                                message = appSettings.maintenanceMessage
                            )
                        }
                        isRestoringSession && currentRole == AppRole.LANDING -> {
                            RestoringSessionSplash()
                        }
                        currentRole == AppRole.LANDING -> {
                            LandingScreen(
                                language = appLanguage,
                                onToggleLanguage = viewModel::toggleAppLanguage,
                                onUserSignUp = { viewModel.openUserEntry(AuthMode.SIGNUP) },
                                onUserLogin = { viewModel.openUserEntry(AuthMode.LOGIN) },
                                onCaptainSignUp = { viewModel.openCaptainEntry(AuthMode.SIGNUP) },
                                onCaptainLogin = { viewModel.openCaptainEntry(AuthMode.LOGIN) }
                            )
                        }
                        currentRole == AppRole.USER_AUTH ||
                            currentRole == AppRole.USER_HOME ||
                            currentRole == AppRole.USER_WALLET ||
                            currentRole == AppRole.USER_REFERRAL ||
                            currentRole == AppRole.USER_SUPPORT ||
                            currentRole == AppRole.USER_SPIN_AND_WIN ||
                            currentRole == AppRole.USER_SCHEDULED_RIDES ||
                            currentRole == AppRole.USER_PARCEL_DELIVERY ||
                            currentRole == AppRole.USER_RENTAL_OUTSTATION -> {
                            SawariUserRoleHost(currentRole = currentRole, viewModel = viewModel)
                        }
                        else -> {
                            SawariCaptainRoleHost(currentRole = currentRole, viewModel = viewModel)
                        }
                    }
                }

                if (!effectiveNetworkStatus.isOnline) {
                    NoInternetBlockingOverlay(
                        status = effectiveNetworkStatus,
                        language = appLanguage,
                        onRetryCheck = {
                            manualNetworkCheckStatus = SawariNetworkMonitor.currentStatus(appContext)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun RestoringSessionSplash() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                modifier = Modifier.size(96.dp),
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFFF6F6F6),
                shadowElevation = 6.dp
            ) {
                Image(
                    painter = painterResource(id = R.drawable.app_icon_sawari),
                    contentDescription = "Sawari Logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(Modifier.height(4.dp))
            CircularProgressIndicator(color = SawariAmberDark)
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Sawari",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "Restoring your session...",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun SawariUserRoleHost(
    currentRole: AppRole,
    viewModel: SawariViewModel
) {
    val userAuthMode by viewModel.userAuthMode.collectAsStateWithLifecycle()
    val phoneAuthState by viewModel.phoneAuthState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val appLanguage by viewModel.appLanguage.collectAsStateWithLifecycle()
    val activeAppTheme by viewModel.activeAppTheme.collectAsStateWithLifecycle()
    val adminDefaultTheme by viewModel.adminDefaultTheme.collectAsStateWithLifecycle()
    val localThemeOverride by viewModel.localThemeOverride.collectAsStateWithLifecycle()
    val currentUserState by viewModel.currentUserState.collectAsStateWithLifecycle()
    val isSatellite by viewModel.isSatelliteMap.collectAsStateWithLifecycle()
    val pinMode by viewModel.pinMode.collectAsStateWithLifecycle()
    val pickupLocation by viewModel.pickupLocation.collectAsStateWithLifecycle()
    val stopLocation by viewModel.stopLocation.collectAsStateWithLifecycle()
    val dropLocation by viewModel.dropLocation.collectAsStateWithLifecycle()
    val selectedVehicle by viewModel.selectedVehicle.collectAsStateWithLifecycle()
    val selectedBookingCategory by viewModel.selectedBookingCategory.collectAsStateWithLifecycle()
    val selectedSeatsCount by viewModel.selectedSeatsCount.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val isSearchingPlaces by viewModel.isSearchingPlaces.collectAsStateWithLifecycle()
    val outstationSearchResults by viewModel.outstationSearchResults.collectAsStateWithLifecycle()
    val isSearchingOutstation by viewModel.isSearchingOutstation.collectAsStateWithLifecycle()
    val onlineCaptains by viewModel.onlineCaptains.collectAsStateWithLifecycle()
    val userRides by viewModel.userRides.collectAsStateWithLifecycle()
    val userDeletionRequest by viewModel.userDeletionRequest.collectAsStateWithLifecycle()
    val userAppSettings by viewModel.appSettings.collectAsStateWithLifecycle()
    val userActiveDispatch by viewModel.userActiveDispatch.collectAsStateWithLifecycle()
    val bookingRoute by viewModel.bookingRoute.collectAsStateWithLifecycle()
    val mapFocusEvent by viewModel.mapFocusEvent.collectAsStateWithLifecycle()
    val activeUserRideRoutePoints by viewModel.activeUserRideRoutePoints.collectAsStateWithLifecycle()
    val userPromos by viewModel.userPromos.collectAsStateWithLifecycle()
    val selectedUserPromo by viewModel.selectedUserPromo.collectAsStateWithLifecycle()
    val fareSettings by viewModel.fareSettings.collectAsStateWithLifecycle()
    val referralSettings by viewModel.referralSettings.collectAsStateWithLifecycle()
    val operationsSettings by viewModel.operationsSettings.collectAsStateWithLifecycle()
    val bannerAds by viewModel.bannerAds.collectAsStateWithLifecycle()
    val activeUserTab by viewModel.activeUserTab.collectAsStateWithLifecycle()
    val userWalletTransactions by viewModel.userWalletTransactions.collectAsStateWithLifecycle()
    val userWalletTopUpRequests by viewModel.userWalletTopUpRequests.collectAsStateWithLifecycle()
    val userNotifications by viewModel.userNotifications.collectAsStateWithLifecycle()
    val userFavorites by viewModel.userFavorites.collectAsStateWithLifecycle()
    val userReferrals by viewModel.userReferrals.collectAsStateWithLifecycle()
    val useWalletForBooking by viewModel.useWalletForBooking.collectAsStateWithLifecycle()
    val bookingExtraTipInr by viewModel.bookingExtraTipInr.collectAsStateWithLifecycle()
    val activeUserRideMessages by viewModel.activeUserRideMessages.collectAsStateWithLifecycle()
    val userComplaints by viewModel.userComplaints.collectAsStateWithLifecycle()
    val activeSupportTicketId by viewModel.activeSupportTicketId.collectAsStateWithLifecycle()
    val preselectedComplaintRide by viewModel.preselectedComplaintRide.collectAsStateWithLifecycle()
    val activeSupportChatMessages by viewModel.activeSupportChatMessages.collectAsStateWithLifecycle()
    val spinAndWinEnabled by viewModel.spinAndWinEnabled.collectAsStateWithLifecycle()
    val adMobConfig by viewModel.adMobConfig.collectAsStateWithLifecycle()
    val adMobSettings by viewModel.adMobSettings.collectAsStateWithLifecycle()
    val userSpinState by viewModel.userSpinState.collectAsStateWithLifecycle()
    val featureConfig by viewModel.featureConfig.collectAsStateWithLifecycle()
    val userScheduledRides by viewModel.userScheduledRides.collectAsStateWithLifecycle()
    val userParcels by viewModel.userParcels.collectAsStateWithLifecycle()
    val userRentalOutstation by viewModel.userRentalOutstation.collectAsStateWithLifecycle()

    val localContext = LocalContext.current
    val hostActivity = remember(localContext) { localContext.resolveHostActivity() }
    val appContext = localContext.applicationContext
    val userAdSettings = adMobSettings?.user

    val rewardedAdManager = remember(appContext) { SawariRewardedAdManager(appContext) }
    val userInterstitialController = remember(appContext) {
        SawariInterstitialAdController(appContext, AdMobAudience.USER)
    }
    val userAppOpenController = remember(appContext) {
        SawariAppOpenAdController(appContext, AdMobAudience.USER)
    }
    val userNativeAdLoader = remember(appContext) {
        SawariNativeAdLoader(appContext, AdMobAudience.USER)
    }
    val userHistoryNativeAd by userNativeAdLoader.nativeAd.collectAsStateWithLifecycle()

    DisposableEffect(userNativeAdLoader) {
        onDispose { userNativeAdLoader.dispose() }
    }

    LaunchedEffect(spinAndWinEnabled) {
        // Defer AdMob/WebView initialization until user actually opens Spin & Win screen;
        // if disabled remotely, immediately clear any previously cached ad.
        if (!spinAndWinEnabled) {
            rewardedAdManager.clearAd()
        }
    }

    LaunchedEffect(userAdSettings) {
        // Sync independent User Interstitial (ride completion) & Native (ride history) placements
        userInterstitialController.sync(userAdSettings)
        userNativeAdLoader.sync(userAdSettings)
    }

    val userUnreadSupport = remember(userComplaints) { userComplaints.sumOf { it.unreadForUser } }
    val hasOngoingUserRide = remember(userRides) { userRides.any { it.isRideInProgress() } }
    val userPastRides = remember(userRides) { userRides.filter { !it.isRideInProgress() && it.status != "searching" } }

    LaunchedEffect(hostActivity, userAdSettings, currentRole, hasOngoingUserRide) {
        // Independent User App Open Ad on startup (only when user appOpenEnabled is true in Firebase)
        if (currentRole == AppRole.USER_HOME && !hasOngoingUserRide) {
            userAppOpenController.syncAndShowOnStartup(
                activity = hostActivity,
                settings = userAdSettings,
                allowShowNow = true
            )
        } else if (userAdSettings?.canShowStartupAppOpen != true) {
            userAppOpenController.clear()
        }
    }

    // Track in-progress User rides so Interstitial triggers cleanly once upon ride completion
    val observedInProgressUserRideIds = remember { mutableSetOf<String>() }
    LaunchedEffect(userRides, userAdSettings, hostActivity) {
        userRides.forEach { ride ->
            if (ride.isRideInProgress()) {
                observedInProgressUserRideIds.add(ride.id)
            } else if (ride.status == RideStatus.COMPLETED.wireValue && observedInProgressUserRideIds.remove(ride.id)) {
                userInterstitialController.showOnRideCompleted(
                    activity = hostActivity,
                    settings = userAdSettings,
                    rideKey = ride.id
                )
            }
        }
    }

    if (currentRole == AppRole.USER_AUTH) {
        UserAuthScreen(
            authMode = userAuthMode,
            phoneAuthState = phoneAuthState,
            isBusy = isBusy,
            referralSettings = referralSettings,
            language = appLanguage,
            onToggleLanguage = viewModel::toggleAppLanguage,
            onAuthModeChange = viewModel::setUserAuthMode,
            onSubmitLogin = { activity, phone ->
                viewModel.submitDirectLogin(activity, phone, isCaptainScreen = false)
            },
            onClearLoginError = viewModel::clearLoginError,
            onSwitchToCaptainLogin = { viewModel.openCaptainEntry(AuthMode.LOGIN) },
            onRequestOtp = viewModel::sendUserPhoneOtp,
            onVerifyOtp = viewModel::verifyUserPhoneOtp,
            onClearOtpError = viewModel::clearOtpError,
            onChangePhone = viewModel::clearPhoneAuthState,
            onBack = { viewModel.navigateTo(AppRole.LANDING) }
        )
        return
    }

    when (val state = currentUserState) {
        is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = SawariAmber)
        }
        is UiState.Error -> SessionRecoveryView(
            message = state.message,
            onRetry = viewModel::retryActiveSession,
            onBackToLogin = viewModel::logoutUserSession
        )
        is UiState.Success<SawariUser?> -> {
            val user = state.data
            if (user == null) {
                SessionRecoveryView(
                    message = "User profile not found. Please Sign Up or Login again.",
                    onRetry = viewModel::retryActiveSession,
                    onBackToLogin = viewModel::logoutUserSession
                )
            } else if (currentRole != AppRole.USER_REFERRAL && user.isEffectivelySuspended && !hasOngoingUserRide) {
                UserSuspendedGate(
                    user = user,
                    complaints = userComplaints,
                    activeTicketId = activeSupportTicketId,
                    activeMessages = activeSupportChatMessages,
                    isBusy = isBusy,
                    viewModel = viewModel
                )
            } else {
                when (currentRole) {
                    AppRole.USER_HOME -> UserHomeScreen(
                        user = user,
                        pickupLocation = pickupLocation,
                        stopLocation = stopLocation,
                        dropLocation = dropLocation,
                        onSelectStopPlace = viewModel::setStopLocation,
                        bookingRoute = bookingRoute,
                        mapFocusEvent = mapFocusEvent,
                        activeRideRoutePoints = activeUserRideRoutePoints,
                        pinMode = pinMode,
                        isSatellite = isSatellite,
                        selectedVehicle = selectedVehicle,
                        selectedBookingCategory = selectedBookingCategory,
                        selectedSeatsCount = selectedSeatsCount,
                        onlineCaptains = onlineCaptains,
                        userRides = userRides,
                        userParcels = userParcels,
                        activeDispatch = userActiveDispatch,
                        searchResults = searchResults,
                        isSearchingPlaces = isSearchingPlaces,
                        userPromos = userPromos,
                        selectedPromo = selectedUserPromo,
                        fareSettings = fareSettings,
                        operationsSettings = operationsSettings,
                        referralSettings = referralSettings,
                        bannerAds = bannerAds,
                        userFavorites = userFavorites,
                        language = appLanguage,
                        onToggleLanguage = viewModel::toggleAppLanguage,
                        activeAppTheme = activeAppTheme,
                        adminDefaultTheme = adminDefaultTheme,
                        localThemeOverride = localThemeOverride,
                        onSelectLocalTheme = viewModel::setLocalDeviceTheme,
                        onResetThemeToAdminDefault = viewModel::resetLocalDeviceThemeToAdminDefault,
                        onSaveFavorite = viewModel::saveUserFavoriteLocation,
                        onDeleteFavorite = viewModel::deleteUserFavoriteLocation,
                        onSelectFavorite = viewModel::selectFavoriteLocation,
                        useWallet = useWalletForBooking,
                        bookingExtraTipInr = bookingExtraTipInr,
                        activeRideMessages = activeUserRideMessages,
                        unreadSupportCount = userUnreadSupport,
                        isBusy = isBusy,
                        onToggleSatellite = viewModel::toggleMapStyle,
                        onPinModeChange = viewModel::setPinSelectionMode,
                        onMapPinMoved = viewModel::onMapPinMoved,
                        onConfirmCenterPin = viewModel::confirmCenterPin,
                        onSearchQuery = viewModel::searchBijnorPlaces,
                        onSelectSearchPlace = viewModel::selectSearchLocation,
                        onClearSearch = viewModel::clearSearchResults,
                        onSelectVehicle = viewModel::selectVehicleType,
                        onSelectBookingCategory = viewModel::selectBookingCategory,
                        onSelectSeatsCount = viewModel::selectSeatsCount,
                        onSelectPromo = viewModel::selectUserPromo,
                        onApplyPromoCode = viewModel::applyUserPromoCode,
                        onClearPromo = viewModel::clearSelectedPromo,
                        onToggleUseWallet = viewModel::setUseWalletForBooking,
                        onExtraTipChange = viewModel::setBookingExtraTipInr,
                        onUpdateSearchingExtraTip = { reqId, extraTip ->
                            viewModel.updateSearchingDispatchExtraTip(reqId, user.userId, extraTip)
                        },
                        onOpenWallet = viewModel::openUserWallet,
                        onOpenReferral = viewModel::openUserReferral,
                        onWelcomeBonusExpired = { viewModel.checkAndExpireWelcomeBonus(user.userId) },
                        onBookRide = { viewModel.bookRide(user) },
                        onCancelDispatch = viewModel::cancelSearchingDispatch,
                        onCancelRideWithReason = { rideId, reason ->
                            viewModel.cancelRideWithReason(rideId, cancelledBy = "USER", reason = reason)
                        },
                        onSendChatMessage = { rideId, text ->
                            viewModel.sendRideChatMessage(rideId, "USER", user.name, text)
                        },
                        onSubmitCaptainRating = { rideId, rating, tipInr ->
                            viewModel.submitUserCaptainRating(rideId, rating, skipped = false, tipInr = tipInr)
                            userInterstitialController.showOnRideCompleted(
                                activity = hostActivity,
                                settings = userAdSettings,
                                rideKey = rideId
                            )
                        },
                        onSkipCaptainRating = { rideId ->
                            viewModel.submitUserCaptainRating(rideId, 0L, skipped = true, tipInr = 0L)
                            userInterstitialController.showOnRideCompleted(
                                activity = hostActivity,
                                settings = userAdSettings,
                                rideKey = rideId
                            )
                        },
                        onSetGpsLocation = { lat, lng -> viewModel.setCurrentGpsLocation(lat, lng) },
                        onOpenSupport = { ride -> viewModel.openUserSupport(ride) },
                        onTriggerSafetyAlert = viewModel::triggerSafetyRadarAlert,
                        activeTab = activeUserTab,
                        onSelectTab = viewModel::selectUserTab,
                        walletTransactions = userWalletTransactions,
                        walletTopUpRequests = userWalletTopUpRequests,
                        onPayWalletTopUpWithRazorpay = { amount, onDone ->
                            val act = hostActivity
                            if (act != null) {
                                viewModel.startUserRazorpayTopUp(act, user, amount, onDone)
                            } else {
                                viewModel.showMessage("Could not launch Razorpay Checkout. Please retry.")
                            }
                        },
                        onPayRideOnlineWithRazorpay = { ride, amountDue ->
                            val act = hostActivity
                            if (act != null) {
                                viewModel.startUserRideRazorpayPayment(act, ride, user, amountDue)
                            } else {
                                viewModel.showMessage("Could not launch Razorpay Checkout. Please retry.")
                            }
                        },
                        userNotifications = userNotifications,
                        onMarkNotificationRead = viewModel::markUserNotificationRead,
                        onDismissNotification = viewModel::dismissUserNotification,
                        spinAndWinEnabled = spinAndWinEnabled,
                        userSpinState = userSpinState,
                        onOpenSpinAndWin = viewModel::openUserSpinAndWin,
                        adMobSettings = userAdSettings,
                        historyNativeAd = userHistoryNativeAd,
                        featureConfig = featureConfig,
                        activeScheduledCount = userScheduledRides.count {
                            it.status == ServiceBookingStatus.SCHEDULED.wireValue || it.status == ServiceBookingStatus.ACCEPTED.wireValue
                        },
                        activeParcelCount = userParcels.count {
                            it.status == ServiceBookingStatus.OPEN.wireValue ||
                                it.status == ServiceBookingStatus.ACCEPTED.wireValue ||
                                it.status == ServiceBookingStatus.PICKED_UP.wireValue
                        },
                        activeRentalCount = userRentalOutstation.count {
                            it.status == ServiceBookingStatus.OPEN.wireValue || it.status == ServiceBookingStatus.ACCEPTED.wireValue
                        },
                        onOpenScheduledRides = viewModel::openUserScheduledRides,
                        onOpenParcelDelivery = viewModel::openUserParcelDelivery,
                        onOpenRentalOutstation = viewModel::openUserRentalOutstation,
                        onShowMessage = viewModel::showMessage,
                        appSettings = userAppSettings,
                        deletionRequest = userDeletionRequest,
                        onSubmitDeleteAccountRequest = { reasonCode, reasonText, customDetails, onDone ->
                            viewModel.submitUserAccountDeletionRequest(
                                user = user,
                                reasonCode = reasonCode,
                                reasonText = reasonText,
                                customDetails = customDetails,
                                onDone = onDone
                            )
                        },
                        onCancelDeleteAccountRequest = { onDone ->
                            viewModel.cancelUserAccountDeletionRequest(user = user, onDone = onDone)
                        },
                        onLogout = viewModel::logoutUserSession,
                        onBack = { viewModel.navigateTo(AppRole.LANDING) }
                    )

                    AppRole.USER_WALLET -> UserWalletScreen(
                        user = user,
                        transactions = userWalletTransactions,
                        topUpRequests = userWalletTopUpRequests,
                        referralSettings = referralSettings,
                        adMobSettings = userAdSettings,
                        isBusy = isBusy,
                        onWelcomeBonusExpired = { viewModel.checkAndExpireWelcomeBonus(user.userId) },
                        onPayAddMoneyWithRazorpay = { amount, onDone ->
                            val act = hostActivity
                            if (act != null) {
                                viewModel.startUserRazorpayTopUp(act, user, amount, onDone)
                            } else {
                                viewModel.showMessage("Could not launch Razorpay Checkout. Please retry.")
                            }
                        },
                        onShowMessage = viewModel::showMessage,
                        onBack = { viewModel.navigateTo(AppRole.USER_HOME) }
                    )

                    AppRole.USER_REFERRAL -> {
                        LaunchedEffect(referralSettings.passengerReferralEnabled) {
                            if (!referralSettings.passengerReferralEnabled) {
                                viewModel.navigateTo(AppRole.USER_HOME)
                            }
                        }
                        if (referralSettings.passengerReferralEnabled) {
                            ReferralProgramScreen(
                                isCaptain = false,
                                accountName = user.name,
                                accountPhoneOrUid = user.phone.ifBlank { user.userId },
                                referredByUid = user.referredByUid,
                                hasCompletedFirstRide = user.hasCompletedFirstRide,
                                referralSettings = referralSettings,
                                referrals = userReferrals,
                                isBusy = isBusy,
                                onApplyReferralCode = { code, onDone ->
                                    viewModel.applyUserReferralCode(code, onDone)
                                },
                                onShowMessage = viewModel::showMessage,
                                onBack = { viewModel.navigateTo(AppRole.USER_HOME) }
                            )
                        }
                    }

                    AppRole.USER_SUPPORT -> SupportCenterScreen(
                        isCaptain = false,
                        user = user,
                        captain = null,
                        pastRides = userPastRides,
                        preselectedRide = preselectedComplaintRide,
                        complaints = userComplaints,
                        activeTicketId = activeSupportTicketId,
                        activeMessages = activeSupportChatMessages,
                        isBusy = isBusy,
                        onCompressUri = viewModel::compressSelectedUri,
                        onSubmitComplaint = { ride, reason, desc, proofB64 ->
                            viewModel.submitSupportComplaint(
                                reporterRole = "user",
                                reporterUser = user,
                                ride = ride,
                                reason = reason,
                                description = desc,
                                proofImageBase64 = proofB64
                            )
                        },
                        onOpenTicket = { ticket ->
                            viewModel.openSupportTicketChat(ticket.id, "userChat", "user")
                        },
                        onCloseTicket = viewModel::closeSupportTicketChat,
                        onSendChatMessage = { ticketId, text, imgB64 ->
                            viewModel.sendSupportChatMessage(
                                complaintId = ticketId,
                                channel = "userChat",
                                senderUid = user.userId,
                                senderRole = "user",
                                senderName = user.name,
                                text = text,
                                imageBase64 = imgB64
                            )
                        },
                        onMarkRead = { ticketId ->
                            viewModel.markSupportChatRead(ticketId, "user", "userChat")
                        },
                        onClearPreselectedRide = viewModel::clearPreselectedComplaintRide,
                        onBack = {
                            viewModel.closeSupportTicketChat()
                            viewModel.navigateTo(AppRole.USER_HOME)
                        }
                    )

                    AppRole.USER_SPIN_AND_WIN -> {
                        LaunchedEffect(spinAndWinEnabled) {
                            if (!spinAndWinEnabled) {
                                viewModel.navigateTo(AppRole.USER_HOME)
                            }
                        }
                        if (spinAndWinEnabled) {
                            SpinAndWinScreen(
                                user = user,
                                spinState = userSpinState,
                                spinAndWinEnabled = spinAndWinEnabled,
                                adMobConfig = adMobConfig,
                                rewardedAdManager = rewardedAdManager,
                                onStartSpin = viewModel::startUserSpin,
                                onClaimReward = viewModel::claimUserSpinReward,
                                onBack = { viewModel.navigateTo(AppRole.USER_HOME) }
                            )
                        }
                    }

                    AppRole.USER_SCHEDULED_RIDES -> {
                        if (!featureConfig.scheduledRidesEnabled) {
                            LaunchedEffect(Unit) {
                                viewModel.navigateTo(AppRole.USER_HOME)
                            }
                        } else {
                        UserScheduledRideScreen(
                        currentPickup = pickupLocation,
                        fareSettings = fareSettings,
                        myScheduledRides = userScheduledRides,
                        isBusy = isBusy,
                        placeSearchResults = searchResults,
                        isSearchingPlaces = isSearchingPlaces,
                        userFavorites = userFavorites,
                        userRides = userRides,
                        onlineCaptains = onlineCaptains,
                        isSatellite = isSatellite,
                        onToggleSatellite = viewModel::toggleMapStyle,
                        onSearchPlaces = viewModel::searchBijnorPlaces,
                        onClearPlaceSearch = viewModel::clearSearchResults,
                        onSetGpsLocation = { lat, lng -> viewModel.setCurrentGpsLocation(lat, lng) },
                        onSaveFavorite = viewModel::saveUserFavoriteLocation,
                        onDeleteFavorite = viewModel::deleteUserFavoriteLocation,
                        onShowMessage = viewModel::showMessage,
                        onCreateScheduledRide = { category, pAddr, pLat, pLng, dAddr, dLat, dLng, schedMs, estFare, notes, onDone ->
                            viewModel.createScheduledRide(
                                passenger = user,
                                category = category,
                                pickupAddress = pAddr,
                                pickupLat = pLat,
                                pickupLng = pLng,
                                dropAddress = dAddr,
                                dropLat = dLat,
                                dropLng = dLng,
                                scheduledForMillis = schedMs,
                                estimatedFareInr = estFare,
                                notes = notes,
                                onDone = onDone
                            )
                        },
                        onPayScheduledOnline = { booking ->
                            val act = hostActivity
                            if (act != null) {
                                viewModel.startUserScheduledRideRazorpayPayment(act, booking, user)
                            } else {
                                viewModel.showMessage("Unable to open Razorpay Checkout right now.")
                            }
                        },
                        onCancelScheduledRide = viewModel::cancelScheduledRide,
                        onBack = { viewModel.navigateTo(AppRole.USER_HOME) }
                    )
                        }
                    }

                    AppRole.USER_PARCEL_DELIVERY -> {
                        if (!featureConfig.parcelDeliveryEnabled) {
                            LaunchedEffect(Unit) {
                                viewModel.navigateTo(AppRole.USER_HOME)
                            }
                        } else {
                        UserParcelDeliveryScreen(
                        currentPickup = pickupLocation,
                        featureConfig = featureConfig,
                        myParcels = userParcels,
                        isBusy = isBusy,
                        isSatellite = isSatellite,
                        onToggleSatellite = viewModel::toggleMapStyle,
                        onSetGpsLocation = { lat, lng -> viewModel.setCurrentGpsLocation(lat, lng) },
                        onShowMessage = viewModel::showMessage,
                        onCreateParcelOrder = { pAddr, pLat, pLng, dAddr, dLat, dLng, rName, rPhone, distKm, cat, vehicle, weightGrams, dimsLabel, instr, fare, onDone ->
                            val tierCfg = featureConfig.parcelSettings.configFor(vehicle)
                            viewModel.createParcelOrder(
                                sender = user,
                                pickupAddress = pAddr,
                                pickupLat = pLat,
                                pickupLng = pLng,
                                dropAddress = dAddr,
                                dropLat = dLat,
                                dropLng = dLng,
                                receiverName = rName,
                                receiverPhone = rPhone,
                                distanceKm = distKm,
                                itemCategory = cat,
                                vehicleType = vehicle,
                                weightGrams = weightGrams,
                                dimensionsLabel = dimsLabel,
                                instructions = instr,
                                fareInr = fare,
                                baseFareInr = tierCfg.baseFareInr,
                                perKmRateInr = tierCfg.perKmInr,
                                onDone = onDone
                            )
                        },
                        onPayParcelOnline = { parcel ->
                            val act = hostActivity
                            if (act != null) {
                                viewModel.startUserParcelRazorpayPayment(act, parcel, user)
                            } else {
                                viewModel.showMessage("Unable to open Razorpay Checkout right now.")
                            }
                        },
                        onCancelParcelOrder = viewModel::cancelParcelOrder,
                        onBack = { viewModel.navigateTo(AppRole.USER_HOME) }
                    )
                        }
                    }

                    AppRole.USER_RENTAL_OUTSTATION -> {
                        if (!featureConfig.rentalsOutstationEnabled) {
                            LaunchedEffect(Unit) {
                                viewModel.navigateTo(AppRole.USER_HOME)
                            }
                        } else {
                        UserRentalOutstationScreen(
                            currentPickup = pickupLocation,
                            featureConfig = featureConfig,
                            myBookings = userRentalOutstation,
                            isBusy = isBusy,
                            pickupSearchResults = searchResults,
                            isSearchingPickup = isSearchingPlaces,
                            outstationSearchResults = outstationSearchResults,
                            isSearchingOutstation = isSearchingOutstation,
                            userFavorites = userFavorites,
                            userRides = userRides,
                            onlineCaptains = onlineCaptains,
                            isSatellite = isSatellite,
                            onToggleSatellite = viewModel::toggleMapStyle,
                            onSearchPickup = viewModel::searchBijnorPlaces,
                            onClearPickupSearch = viewModel::clearSearchResults,
                            onSearchOutstation = viewModel::searchOutstationPlaces,
                            onClearOutstationSearch = viewModel::clearOutstationSearch,
                            onResolveOutstationMapLabel = viewModel::resolveOutstationMapLabel,
                            onSaveFavorite = viewModel::saveUserFavoriteLocation,
                            onDeleteFavorite = viewModel::deleteUserFavoriteLocation,
                            onShowMessage = viewModel::showMessage,
                            onCreateBooking = { mode, pkgTitle, vehicle, pAddr, dAddr, destCity, hrs, km, schedMs, fare, roundTrip, notes, onDone ->
                                viewModel.createRentalOutstationBooking(
                                    passenger = user,
                                    tripMode = mode,
                                    packageTitle = pkgTitle,
                                    vehicleType = vehicle,
                                    pickupAddress = pAddr,
                                    dropAddress = dAddr,
                                    destinationCity = destCity,
                                    durationHours = hrs,
                                    includedKm = km,
                                    scheduledForMillis = schedMs,
                                    fareInr = fare,
                                    roundTrip = roundTrip,
                                    notes = notes,
                                    onDone = onDone
                                )
                            },
                            onPayRentalOnline = { booking ->
                                val act = hostActivity
                                if (act != null) {
                                    viewModel.startUserRentalRazorpayPayment(act, booking, user)
                                } else {
                                    viewModel.showMessage("Unable to open Razorpay Checkout right now.")
                                }
                            },
                            onCancelBooking = viewModel::cancelRentalOutstationBooking,
                            onBack = { viewModel.navigateTo(AppRole.USER_HOME) }
                        )
                        }
                    }

                    else -> Unit
                }
            }
        }
    }
}

@Composable
private fun SawariCaptainRoleHost(
    currentRole: AppRole,
    viewModel: SawariViewModel
) {
    val captainAuthMode by viewModel.captainAuthMode.collectAsStateWithLifecycle()
    val phoneAuthState by viewModel.phoneAuthState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val appLanguage by viewModel.appLanguage.collectAsStateWithLifecycle()
    val activeAppTheme by viewModel.activeAppTheme.collectAsStateWithLifecycle()
    val adminDefaultTheme by viewModel.adminDefaultTheme.collectAsStateWithLifecycle()
    val localThemeOverride by viewModel.localThemeOverride.collectAsStateWithLifecycle()
    val currentCaptainState by viewModel.currentCaptainState.collectAsStateWithLifecycle()
    val currentKycState by viewModel.currentKycState.collectAsStateWithLifecycle()
    val captainProfileOrApplicant by viewModel.captainProfileOrApplicant.collectAsStateWithLifecycle()
    val isSatellite by viewModel.isSatelliteMap.collectAsStateWithLifecycle()
    val onlineCaptains by viewModel.onlineCaptains.collectAsStateWithLifecycle()
    val openDispatchRequests by viewModel.openDispatchRequests.collectAsStateWithLifecycle()
    val captainRides by viewModel.captainRides.collectAsStateWithLifecycle()
    val activeCaptainRideRoutePoints by viewModel.activeCaptainRideRoutePoints.collectAsStateWithLifecycle()
    val dutyPassPlans by viewModel.dutyPassPlans.collectAsStateWithLifecycle()
    val captainPromoTransactions by viewModel.captainPromoTransactions.collectAsStateWithLifecycle()
    val captainWalletTopUpRequests by viewModel.captainWalletTopUpRequests.collectAsStateWithLifecycle()
    val lastCompletedRideBill by viewModel.lastCompletedRideBill.collectAsStateWithLifecycle()
    val globalFreePassCampaign by viewModel.globalFreePassCampaign.collectAsStateWithLifecycle()
    val rideChallenge by viewModel.rideChallenge.collectAsStateWithLifecycle()
    val allRideChallenges by viewModel.allRideChallenges.collectAsStateWithLifecycle()
    val captainJoinedChallenges by viewModel.captainJoinedChallenges.collectAsStateWithLifecycle()
    val captainChallengesInitialTab by viewModel.captainChallengesInitialTab.collectAsStateWithLifecycle()
    val unseenChallengesCount by viewModel.unseenChallengesCount.collectAsStateWithLifecycle()
    val fareSettings by viewModel.fareSettings.collectAsStateWithLifecycle()
    val referralSettings by viewModel.referralSettings.collectAsStateWithLifecycle()
    val operationsSettings by viewModel.operationsSettings.collectAsStateWithLifecycle()
    val bannerAds by viewModel.bannerAds.collectAsStateWithLifecycle()
    val activeCaptainTab by viewModel.activeCaptainTab.collectAsStateWithLifecycle()
    val captainNotifications by viewModel.captainNotifications.collectAsStateWithLifecycle()
    val captainReferrals by viewModel.captainReferrals.collectAsStateWithLifecycle()
    val captainDeletionRequest by viewModel.captainDeletionRequest.collectAsStateWithLifecycle()
    val captainAppSettings by viewModel.appSettings.collectAsStateWithLifecycle()
    val activeCaptainRideMessages by viewModel.activeCaptainRideMessages.collectAsStateWithLifecycle()
    val captainComplaints by viewModel.captainComplaints.collectAsStateWithLifecycle()
    val activeSupportTicketId by viewModel.activeSupportTicketId.collectAsStateWithLifecycle()
    val preselectedComplaintRide by viewModel.preselectedComplaintRide.collectAsStateWithLifecycle()
    val activeSupportChatMessages by viewModel.activeSupportChatMessages.collectAsStateWithLifecycle()
    val captainSpinAndWinEnabled by viewModel.captainSpinAndWinEnabled.collectAsStateWithLifecycle()
    val adMobConfig by viewModel.adMobConfig.collectAsStateWithLifecycle()
    val adMobSettings by viewModel.adMobSettings.collectAsStateWithLifecycle()
    val captainSpinState by viewModel.captainSpinState.collectAsStateWithLifecycle()
    val featureConfig by viewModel.featureConfig.collectAsStateWithLifecycle()
    val captainScheduledRides by viewModel.captainScheduledRides.collectAsStateWithLifecycle()
    val captainParcels by viewModel.captainParcels.collectAsStateWithLifecycle()
    val captainParcelHistory by viewModel.captainParcelHistory.collectAsStateWithLifecycle()
    val captainRentalOutstation by viewModel.captainRentalOutstation.collectAsStateWithLifecycle()
    val captainDailyGoalInr by viewModel.captainDailyGoalInr.collectAsStateWithLifecycle()
    val captainServiceOrdersInitialTab by viewModel.captainServiceOrdersInitialTab.collectAsStateWithLifecycle()
    val completedParcelSettlement by viewModel.completedParcelSettlement.collectAsStateWithLifecycle()
    val captainActiveOrderLock by viewModel.captainActiveOrderLock.collectAsStateWithLifecycle()
    val captainOrdersHydrated by viewModel.captainOrdersHydrated.collectAsStateWithLifecycle()
    val captainBatteryState by viewModel.captainBatteryState.collectAsStateWithLifecycle()

    // Dedicated Captain AdMob controllers — strictly gated by Firebase /appConfig/admobSettings (captain)
    // and captain_spin_and_win_enabled; when disabled, zero AdMob initialization or ad loading occurs.
    val localContext = LocalContext.current
    val hostActivity = remember(localContext) { localContext.resolveHostActivity() }
    val appContext = localContext.applicationContext
    val captainAdSettings = adMobSettings?.captain

    val captainRewardedAdManager = remember(appContext) { SawariRewardedAdManager(appContext) }
    val captainInterstitialController = remember(appContext) {
        SawariInterstitialAdController(appContext, AdMobAudience.CAPTAIN)
    }
    val captainAppOpenController = remember(appContext) {
        SawariAppOpenAdController(appContext, AdMobAudience.CAPTAIN)
    }
    val captainNativeAdLoader = remember(appContext) {
        SawariNativeAdLoader(appContext, AdMobAudience.CAPTAIN)
    }
    val captainHistoryNativeAd by captainNativeAdLoader.nativeAd.collectAsStateWithLifecycle()

    DisposableEffect(captainNativeAdLoader) {
        onDispose { captainNativeAdLoader.dispose() }
    }

    LaunchedEffect(captainSpinAndWinEnabled) {
        // Defer AdMob/WebView initialization until captain actually opens Spin & Win screen;
        // if disabled remotely, immediately clear any previously cached ad.
        if (!captainSpinAndWinEnabled) {
            captainRewardedAdManager.clearAd()
        }
    }

    LaunchedEffect(captainAdSettings) {
        // Sync independent Captain Interstitial (ride completion) & Native (ride history) placements
        captainInterstitialController.sync(captainAdSettings)
        captainNativeAdLoader.sync(captainAdSettings)
    }

    val captainUnreadSupport = remember(captainComplaints) { captainComplaints.sumOf { it.unreadForCaptain } }
    val hasOngoingCaptainRide = remember(captainRides) { captainRides.any { it.isRideInProgress() } }
    val hasAnyActiveCaptainOrder = hasOngoingCaptainRide || captainActiveOrderLock != null
    val captainPastRides = remember(captainRides) { captainRides.filter { !it.isRideInProgress() && it.status != "searching" } }

    // Cold-start / app-reopen auto-resume: whenever the Captain reopens the app with an uncompleted
    // Ride, Parcel, Scheduled Ride, or Rental/Outstation order, immediately bring them to that
    // active order's screen and remind them to complete it first.
    var autoResumedOrderKey by remember { mutableStateOf<String?>(null) }
    val resumeActiveOrderScreen: () -> Unit = {
        val lock = captainActiveOrderLock
        if (lock != null) {
            when (lock.kind) {
                CaptainActiveOrderKind.REGULAR_RIDE -> {
                    viewModel.selectCaptainTab(CaptainMainTab.SEARCH_RIDE)
                    if (currentRole != AppRole.CAPTAIN_DASHBOARD) {
                        viewModel.navigateTo(AppRole.CAPTAIN_DASHBOARD)
                    }
                }
                else -> {
                    viewModel.openCaptainServiceOrders(initialTab = lock.kind.serviceTabIndex ?: 1)
                }
            }
        }
    }
    LaunchedEffect(captainActiveOrderLock?.kind, captainActiveOrderLock?.orderId) {
        val lock = captainActiveOrderLock
        if (lock == null) {
            autoResumedOrderKey = null
        } else {
            val key = "${lock.kind.name}:${lock.orderId}"
            if (autoResumedOrderKey != key) {
                val isFirstLaunchResume = autoResumedOrderKey == null
                val needsScreenSwitch = when (lock.kind) {
                    CaptainActiveOrderKind.REGULAR_RIDE -> currentRole != AppRole.CAPTAIN_DASHBOARD
                    else -> currentRole != AppRole.CAPTAIN_SERVICE_ORDERS ||
                        captainServiceOrdersInitialTab != (lock.kind.serviceTabIndex ?: 1)
                }
                autoResumedOrderKey = key
                if (needsScreenSwitch) {
                    resumeActiveOrderScreen()
                    viewModel.showMessage("Active ${lock.kind.label} resumed — please complete this order first.")
                } else if (isFirstLaunchResume && lock.kind == CaptainActiveOrderKind.REGULAR_RIDE) {
                    viewModel.selectCaptainTab(CaptainMainTab.SEARCH_RIDE)
                }
            }
        }
    }

    LaunchedEffect(hostActivity, captainAdSettings, currentRole, hasAnyActiveCaptainOrder, captainOrdersHydrated) {
        // Independent Captain App Open Ad on startup (only when hydrated, idle, and enabled in Firebase)
        if (captainOrdersHydrated && currentRole == AppRole.CAPTAIN_DASHBOARD && !hasAnyActiveCaptainOrder) {
            captainAppOpenController.syncAndShowOnStartup(
                activity = hostActivity,
                settings = captainAdSettings,
                allowShowNow = true
            )
        } else if (captainAdSettings?.canShowStartupAppOpen != true) {
            captainAppOpenController.clear()
        }
    }

    // Trigger Captain Interstitial ad cleanly once upon ride completion
    LaunchedEffect(lastCompletedRideBill, captainAdSettings, hostActivity) {
        val completedBill = lastCompletedRideBill
        if (completedBill != null) {
            captainInterstitialController.showOnRideCompleted(
                activity = hostActivity,
                settings = captainAdSettings,
                rideKey = completedBill.ride.id
            )
        }
    }

    val observedInProgressCaptainRideIds = remember { mutableSetOf<String>() }
    val resolvedCaptain = (currentCaptainState as? UiState.Success)?.data
    LaunchedEffect(captainRides, captainAdSettings, hostActivity, resolvedCaptain) {
        captainRides.forEach { ride ->
            if (ride.isRideInProgress()) {
                observedInProgressCaptainRideIds.add(ride.id)
            } else if (ride.status == RideStatus.COMPLETED.wireValue && observedInProgressCaptainRideIds.remove(ride.id)) {
                val cap = resolvedCaptain
                if (cap != null && lastCompletedRideBill == null) {
                    viewModel.presentCompletedRideBillFromSyncedRide(ride, cap)
                }
                captainInterstitialController.showOnRideCompleted(
                    activity = hostActivity,
                    settings = captainAdSettings,
                    rideKey = ride.id
                )
            }
        }
    }

    when (currentRole) {
        AppRole.CAPTAIN_AUTH -> {
            CaptainAuthScreen(
                authMode = captainAuthMode,
                phoneAuthState = phoneAuthState,
                isBusy = isBusy,
                referralSettings = referralSettings,
                language = appLanguage,
                onToggleLanguage = viewModel::toggleAppLanguage,
                onAuthModeChange = viewModel::setCaptainAuthMode,
                onSubmitLogin = { activity, phone ->
                    viewModel.submitDirectLogin(activity, phone, isCaptainScreen = true)
                },
                onClearLoginError = viewModel::clearLoginError,
                onSwitchToUserLogin = { viewModel.openUserEntry(AuthMode.LOGIN) },
                onRequestOtp = viewModel::sendCaptainPhoneOtp,
                onVerifyOtp = { otp, mode, signupName ->
                    viewModel.verifyCaptainPhoneOtp(otp, mode, signupName)
                },
                onClearOtpError = viewModel::clearOtpError,
                onChangePhone = viewModel::clearPhoneAuthState,
                onBack = { viewModel.navigateTo(AppRole.LANDING) }
            )
            return
        }
        AppRole.CAPTAIN_KYC -> {
            val applicant = captainProfileOrApplicant
            val kyc = (currentKycState as? UiState.Success<KycRequest?>)?.data
            when {
                applicant != null -> CaptainKycScreen(
                    captain = applicant,
                    existingKyc = kyc,
                    isBusy = isBusy,
                    onCompressUri = viewModel::compressSelectedUri,
                    onCompressBitmap = viewModel::compressCapturedBitmap,
                    onSubmitKyc = { captainName, subType, vehNo, aadhaarNo, panNo, dlNo, chassisNo, af, ab, panPhoto, df, db, rc, evBill, capWithEv, selfie ->
                        viewModel.submitKyc(
                            captain = applicant,
                            captainName = captainName,
                            vehicleSubType = subType,
                            vehicleNumber = vehNo,
                            aadhaarNumber = aadhaarNo,
                            panNumber = panNo,
                            dlNumber = dlNo,
                            chassisNumber = chassisNo,
                            aadhaarFrontBase64 = af,
                            aadhaarBackBase64 = ab,
                            panPhotoBase64 = panPhoto,
                            dlFrontBase64 = df,
                            dlBackBase64 = db,
                            rcPhotoBase64 = rc,
                            evPurchaseBillBase64 = evBill,
                            captainWithEvPhotoBase64 = capWithEv,
                            selfieBase64 = selfie
                        )
                    },
                    onBack = { viewModel.navigateTo(AppRole.LANDING) }
                )
                currentKycState is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = SawariAmber)
                }
                currentKycState is UiState.Error -> SessionRecoveryView(
                    message = (currentKycState as UiState.Error).message,
                    onRetry = viewModel::retryActiveSession,
                    onBackToLogin = viewModel::logoutCaptainSession
                )
                else -> SessionRecoveryView(
                    message = "Captain session expired. Please verify your phone number again.",
                    onRetry = viewModel::retryActiveSession,
                    onBackToLogin = viewModel::logoutCaptainSession
                )
            }
            return
        }
        AppRole.CAPTAIN_STATUS -> {
            val applicant = captainProfileOrApplicant
            val kyc = (currentKycState as? UiState.Success<KycRequest?>)?.data
            when {
                applicant != null -> {
                    val statusSummary = remember(applicant, kyc) {
                        Sawari.com.model.resolveCaptainKycUiSummary(captain = applicant, kycRequest = kyc)
                    }
                    val isLocked = statusSummary.status != Sawari.com.model.CaptainKycUiStatus.VERIFIED
                    if (statusSummary.showReUploadButton) {
                        Sawari.com.ui.screens.CaptainKycCenterScreen(
                            captain = applicant,
                            kycRequest = kyc,
                            isBusy = isBusy,
                            isLocked = true,
                            onLogout = viewModel::logoutCaptainSession,
                            onCompressUri = viewModel::compressSelectedUri,
                            onSubmitReKycDocuments = { uploadedDocs, updatedIdNumbers, onDone ->
                                viewModel.submitCaptainReKycDocuments(
                                    captain = applicant,
                                    uploadedDocs = uploadedDocs,
                                    updatedIdNumbers = updatedIdNumbers,
                                    onSuccessCallback = onDone
                                )
                            },
                            onShowMessage = viewModel::showMessage,
                            onBack = { hostActivity?.moveTaskToBack(true) }
                        )
                    } else {
                        CaptainKycStatusScreen(
                            captain = applicant,
                            kycRequest = kyc,
                            isLocked = isLocked,
                            onReuploadDocuments = {
                                if (statusSummary.showReUploadButton) {
                                    viewModel.openCaptainKycCenter()
                                } else {
                                    viewModel.navigateTo(AppRole.CAPTAIN_KYC)
                                }
                            },
                            onLoginToDashboard = {
                                if (statusSummary.status == Sawari.com.model.CaptainKycUiStatus.VERIFIED) {
                                    viewModel.navigateTo(AppRole.CAPTAIN_DASHBOARD)
                                } else {
                                    viewModel.showMessage("Please wait for KYC approval before accessing the dashboard.")
                                }
                            },
                            onLogout = viewModel::logoutCaptainSession,
                            onBack = {
                                if (isLocked) {
                                    hostActivity?.moveTaskToBack(true)
                                } else {
                                    viewModel.navigateTo(AppRole.LANDING)
                                }
                            }
                        )
                    }
                }
                currentKycState is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = SawariAmber)
                }
                currentKycState is UiState.Error -> SessionRecoveryView(
                    message = (currentKycState as UiState.Error).message,
                    onRetry = viewModel::retryActiveSession,
                    onBackToLogin = viewModel::logoutCaptainSession
                )
                else -> SessionRecoveryView(
                    message = "KYC application not found. Please Sign Up or Login again.",
                    onRetry = viewModel::retryActiveSession,
                    onBackToLogin = viewModel::logoutCaptainSession
                )
            }
            return
        }
        AppRole.CAPTAIN_KYC_CENTER -> {
            val applicant = captainProfileOrApplicant
            val kyc = (currentKycState as? UiState.Success<KycRequest?>)?.data
            when {
                applicant != null -> {
                    val centerSummary = remember(applicant, kyc) {
                        Sawari.com.model.resolveCaptainKycUiSummary(captain = applicant, kycRequest = kyc)
                    }
                    val isLocked = centerSummary.status != Sawari.com.model.CaptainKycUiStatus.VERIFIED
                    if (isLocked && !centerSummary.showReUploadButton) {
                        CaptainKycStatusScreen(
                            captain = applicant,
                            kycRequest = kyc,
                            isLocked = true,
                            onReuploadDocuments = { viewModel.openCaptainKycCenter() },
                            onLoginToDashboard = {
                                viewModel.showMessage("Please wait for KYC approval before accessing the dashboard.")
                            },
                            onLogout = viewModel::logoutCaptainSession,
                            onBack = { hostActivity?.moveTaskToBack(true) }
                        )
                    } else {
                        Sawari.com.ui.screens.CaptainKycCenterScreen(
                            captain = applicant,
                            kycRequest = kyc,
                            isBusy = isBusy,
                            isLocked = isLocked,
                            onLogout = if (isLocked) viewModel::logoutCaptainSession else null,
                            onCompressUri = viewModel::compressSelectedUri,
                            onSubmitReKycDocuments = { uploadedDocs, updatedIdNumbers, onDone ->
                                viewModel.submitCaptainReKycDocuments(
                                    captain = applicant,
                                    uploadedDocs = uploadedDocs,
                                    updatedIdNumbers = updatedIdNumbers,
                                    onSuccessCallback = onDone
                                )
                            },
                            onShowMessage = viewModel::showMessage,
                            onBack = {
                                if (isLocked) {
                                    hostActivity?.moveTaskToBack(true)
                                } else {
                                    viewModel.navigateTo(AppRole.CAPTAIN_DASHBOARD)
                                }
                            }
                        )
                    }
                }
                currentKycState is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = SawariAmber)
                }
                else -> SessionRecoveryView(
                    message = "KYC session not found. Please login again.",
                    onRetry = viewModel::retryActiveSession,
                    onBackToLogin = viewModel::logoutCaptainSession
                )
            }
            return
        }
        else -> Unit
    }

    when (val state = currentCaptainState) {
        is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = SawariAmber)
        }
        is UiState.Error -> SessionRecoveryView(
            message = state.message,
            onRetry = viewModel::retryActiveSession,
            onBackToLogin = viewModel::logoutCaptainSession
        )
        is UiState.Success<SawariCaptain?> -> {
            val rawCaptain = state.data
            val captainKyc = (currentKycState as? UiState.Success<KycRequest?>)?.data
            val captain = remember(rawCaptain, captainKyc) {
                rawCaptain?.copy(
                    name = rawCaptain.name.ifBlank { captainKyc?.name.orEmpty() },
                    selfieBase64 = rawCaptain.selfieBase64.ifBlank { captainKyc?.selfieBase64.orEmpty() }
                )
            }
            LaunchedEffect(rawCaptain?.userId, rawCaptain?.name, captainKyc?.name) {
                val capId = rawCaptain?.userId.orEmpty()
                val kycName = captainKyc?.name?.trim().orEmpty()
                if (rawCaptain != null && capId.isNotBlank() && rawCaptain.name.isBlank() && kycName.isNotBlank()) {
                    viewModel.syncCaptainNameIfMissing(
                        captainId = capId,
                        name = kycName,
                        syncCaptainNode = true,
                        syncKycNode = true
                    )
                }
            }
            val captainKycSummary = remember(captain, captainKyc) {
                captain?.let { Sawari.com.model.resolveCaptainKycUiSummary(captain = it, kycRequest = captainKyc) }
            }
            val isCaptainKycLocked = captain != null &&
                captainKycSummary?.status != Sawari.com.model.CaptainKycUiStatus.VERIFIED &&
                !hasOngoingCaptainRide
            LaunchedEffect(captain?.userId, captain?.onlineActive, isCaptainKycLocked, hasOngoingCaptainRide) {
                if (captain != null && captain.onlineActive && isCaptainKycLocked && !hasOngoingCaptainRide) {
                    viewModel.toggleCaptainOnline(captain, false)
                }
            }
            if (captain == null) {
                SessionRecoveryView(
                    message = "Captain account awaits Admin KYC approval before accessing the dashboard.",
                    onRetry = viewModel::retryActiveSession,
                    onBackToLogin = viewModel::logoutCaptainSession
                )
            } else if (currentKycState is UiState.Loading && !hasOngoingCaptainRide) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = SawariAmber)
                }
            } else if (isCaptainKycLocked && captainKycSummary != null) {
                if (captainKycSummary.showReUploadButton) {
                    Sawari.com.ui.screens.CaptainKycCenterScreen(
                        captain = captain,
                        kycRequest = captainKyc,
                        isBusy = isBusy,
                        isLocked = true,
                        onLogout = viewModel::logoutCaptainSession,
                        onCompressUri = viewModel::compressSelectedUri,
                        onSubmitReKycDocuments = { uploadedDocs, updatedIdNumbers, onDone ->
                            viewModel.submitCaptainReKycDocuments(
                                captain = captain,
                                uploadedDocs = uploadedDocs,
                                updatedIdNumbers = updatedIdNumbers,
                                onSuccessCallback = onDone
                            )
                        },
                        onShowMessage = viewModel::showMessage,
                        onBack = { hostActivity?.moveTaskToBack(true) }
                    )
                } else {
                    CaptainKycStatusScreen(
                        captain = captain,
                        kycRequest = captainKyc,
                        isLocked = true,
                        onReuploadDocuments = {
                            if (captainKycSummary.showReUploadButton) {
                                viewModel.openCaptainKycCenter()
                            } else {
                                viewModel.navigateTo(AppRole.CAPTAIN_KYC)
                            }
                        },
                        onLoginToDashboard = {
                            viewModel.showMessage("Please wait for KYC approval before accessing the dashboard.")
                        },
                        onLogout = viewModel::logoutCaptainSession,
                        onBack = { hostActivity?.moveTaskToBack(true) }
                    )
                }
            } else if (
                currentRole != AppRole.CAPTAIN_ANALYTICS &&
                currentRole != AppRole.CAPTAIN_REFERRAL &&
                captain.isEffectivelySuspended &&
                !hasOngoingCaptainRide
            ) {
                CaptainSuspendedGate(
                    captain = captain,
                    complaints = captainComplaints,
                    activeTicketId = activeSupportTicketId,
                    activeMessages = activeSupportChatMessages,
                    isBusy = isBusy,
                    viewModel = viewModel
                )
            } else {
                // Live auto-activation scheduler: promotes the earliest standby pass right when the active pass expires
                val queuedPassSignature = captain.sortedQueuedDutyPasses.joinToString(",") { it.id }
                LaunchedEffect(
                    captain.userId,
                    captain.dutyPassExpiresAt,
                    captain.activeDutyPass?.expiresAt,
                    queuedPassSignature,
                    captain.dutyPassPaused,
                    captain.isEffectivelySuspended
                ) {
                    if (!captain.dutyPassPaused &&
                        !captain.isEffectivelySuspended &&
                        captain.queuedDutyPasses.isNotEmpty()
                    ) {
                        val activeExpiry = captain.effectiveDutyPassExpiresAt()
                        val waitMs = activeExpiry - System.currentTimeMillis()
                        if (waitMs > 0L) {
                            kotlinx.coroutines.delay(waitMs + 350L)
                        }
                        viewModel.checkAndActivateQueuedDutyPassIfExpired(captain)
                    }
                }

                val lockedOrder = captainActiveOrderLock
                if (!captainOrdersHydrated) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = SawariAmber)
                            Text(
                                text = "Checking active orders...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                } else if (lockedOrder != null && lockedOrder.kind != CaptainActiveOrderKind.REGULAR_RIDE) {
                    CaptainServiceOrdersScreen(
                        captainUid = captain.userId,
                        featureConfig = featureConfig,
                        operationsSettings = operationsSettings.forCaptainDutyPassStatus(
                            captain.hasDutyPassCommissionWaiver(
                                globalFreePassActive = globalFreePassCampaign.isCurrentlyActive()
                            )
                        ),
                        scheduledRides = captainScheduledRides,
                        parcels = captainParcels,
                        parcelHistory = captainParcelHistory,
                        rentals = captainRentalOutstation,
                        isBusy = isBusy,
                        initialTab = lockedOrder.kind.serviceTabIndex ?: 1,
                        activeOrderLock = lockedOrder,
                        batteryState = captainBatteryState,
                        completedParcelSettlement = completedParcelSettlement,
                        isSatellite = isSatellite,
                        onToggleSatellite = viewModel::toggleMapStyle,
                        captainLocation = captain.takeIf { it.lat != 0.0 || it.lng != 0.0 }?.let { GeoPoint(it.lat, it.lng) },
                        onRequestCaptainGps = {
                            if (hasLocationPermission(appContext)) {
                                fetchFreshBijnorLocation(
                                    context = appContext,
                                    onResult = { lat, lng -> viewModel.setCurrentGpsLocation(lat, lng, isCaptain = true, captain = captain) },
                                    onUnavailable = { viewModel.showMessage("GPS unavailable. Enable location for live position.") }
                                )
                            } else {
                                viewModel.showMessage("Enable location permission to center on your GPS.")
                            }
                        },
                        onCompressUri = viewModel::compressSelectedUri,
                        onDismissParcelSettlement = viewModel::dismissCompletedParcelSettlement,
                        onShowLockedMessage = viewModel::showMessage,
                        onAcceptScheduled = { id -> viewModel.captainAcceptScheduledRide(id, captain) },
                        onCompleteScheduled = { id -> viewModel.captainCompleteScheduledRideWithSettlement(id, captain.userId, isOnlineQrPayment = false) },
                        onCompleteScheduledWithPayment = { id, isQr -> viewModel.captainCompleteScheduledRideWithSettlement(id, captain.userId, isOnlineQrPayment = isQr) },
                        onAcceptParcel = { id -> viewModel.captainAcceptParcelOrder(id, captain) },
                        onMarkParcelPickedUp = { id -> viewModel.captainUpdateParcelStatus(id, ServiceBookingStatus.PICKED_UP) },
                        onVerifyParcelPickupOtp = viewModel::verifyParcelPickupOtpAndStart,
                        onMarkParcelDelivered = { id, dropPhoto -> viewModel.captainCompleteParcelDeliveryWithCash(id, captain.userId, dropPhoto) },
                        onMarkParcelDeliveredOnlineQr = { id, dropPhoto -> viewModel.captainCompleteParcelDeliveryWithQrOnline(id, captain.userId, dropPhoto) },
                        onAcceptRental = { id -> viewModel.captainAcceptRentalOutstation(id, captain) },
                        onCompleteRental = { id -> viewModel.captainCompleteRentalOutstationWithSettlement(id, captain.userId, isOnlineQrPayment = false) },
                        onCompleteRentalWithPayment = { id, isQr -> viewModel.captainCompleteRentalOutstationWithSettlement(id, captain.userId, isOnlineQrPayment = isQr) },
                        onBack = { viewModel.showMessage("Complete your active ${lockedOrder.kind.label} first.") }
                    )
                } else {
                    val effectiveRole = if (lockedOrder?.kind == CaptainActiveOrderKind.REGULAR_RIDE) {
                        AppRole.CAPTAIN_DASHBOARD
                    } else {
                        currentRole
                    }
                    when (effectiveRole) {
                    AppRole.CAPTAIN_DASHBOARD -> {
                        LaunchedEffect(captain.userId) {
                            viewModel.enforceCaptainOfflineOnStartupIfIdle(captain)
                        }
                        CaptainDashboardScreen(
                            captain = captain,
                            onlineCaptains = onlineCaptains,
                            openDispatchRequests = openDispatchRequests,
                            captainRides = captainRides,
                            activeRideRoutePoints = activeCaptainRideRoutePoints,
                            globalFreePassCampaign = globalFreePassCampaign,
                            rideChallenge = rideChallenge,
                            fareSettings = fareSettings,
                            operationsSettings = operationsSettings,
                            referralSettings = referralSettings,
                            bannerAds = bannerAds,
                            activeRideMessages = activeCaptainRideMessages,
                            completedRideBill = lastCompletedRideBill,
                            unreadSupportCount = captainUnreadSupport,
                            unseenChallengesCount = unseenChallengesCount,
                            activeChallengesCount = run {
                                val now = System.currentTimeMillis()
                                val expiredIds = captainJoinedChallenges
                                    .filter { it.isExpired(now) }
                                    .map { it.challengeId }
                                    .toSet()
                                allRideChallenges.count { it.isActive && it.id !in expiredIds }
                            },
                            joinedChallengesCount = captainJoinedChallenges.count { !it.isExpired() },
                            language = appLanguage,
                            onToggleLanguage = viewModel::toggleAppLanguage,
                            activeAppTheme = activeAppTheme,
                            adminDefaultTheme = adminDefaultTheme,
                            localThemeOverride = localThemeOverride,
                            onSelectLocalTheme = viewModel::setLocalDeviceTheme,
                            onResetThemeToAdminDefault = viewModel::resetLocalDeviceThemeToAdminDefault,
                            isSatellite = isSatellite,
                            isBusy = isBusy,
                            onToggleSatellite = viewModel::toggleMapStyle,
                            onToggleOnline = { goOnline -> viewModel.toggleCaptainOnline(captain, goOnline) },
                            onOnDutySelfieVerificationResult = { result ->
                                viewModel.handleOnDutySelfieVerificationResult(captain, result)
                            },
                            onAcceptDispatch = { req -> viewModel.acceptIncomingDispatch(req, captain) },
                            onRejectDispatch = { reqId -> viewModel.rejectIncomingDispatch(reqId, captain.userId) },
                            onArrivedAtPickup = viewModel::markCaptainArrivedAtPickup,
                            onVerifyOtpAndStart = { ride, otp, onResult -> viewModel.verifyRideStartOtp(ride, otp, captain, onResult) },
                            onCancelRideWithReason = { rideId, reason ->
                                viewModel.cancelRideWithReason(rideId, cancelledBy = "CAPTAIN", reason = reason)
                            },
                            onSendChatMessage = { rideId, text ->
                                viewModel.sendRideChatMessage(rideId, "CAPTAIN", captain.name, text)
                            },
                            onReachedDropLocation = viewModel::markReachedDropLocation,
                            onProceedToPayment = viewModel::proceedToRidePayment,
                            onCollectAmount = viewModel::collectAmountAndCompleteRide,
                            onRequestOnlineRazorpayPayment = viewModel::requestRideOnlineRazorpayPayment,
                            onSubmitPassengerRating = { rideId, rating, skipped ->
                                viewModel.submitCaptainPassengerRating(rideId, rating, skipped, captain)
                            },
                            onEmergencyEndRide = viewModel::emergencyEndActiveRide,
                            onDismissCompletedRideBill = viewModel::dismissCompletedRideBill,
                            onUpdateGps = { lat, lng -> viewModel.setCurrentGpsLocation(lat, lng, isCaptain = true, captain = captain) },
                            onUpdateLiveGpsWithBearing = { lat, lng, bearing ->
                                viewModel.setCurrentGpsLocation(
                                    lat = lat,
                                    lng = lng,
                                    isCaptain = true,
                                    captain = captain,
                                    bearingDeg = bearing
                                )
                            },
                            onOpenAnalytics = viewModel::openCaptainAnalytics,
                            onOpenDutyPass = viewModel::openCaptainDutyPass,
                            onOpenPromoWallet = viewModel::openCaptainPromoWallet,
                            onOpenReferral = viewModel::openCaptainReferral,
                            onOpenAllChallenges = { viewModel.openCaptainChallenges(CaptainChallengesTab.ALL) },
                            onOpenMyChallenges = { viewModel.openCaptainChallenges(CaptainChallengesTab.MY) },
                            onOpenSupport = { ride -> viewModel.openCaptainSupport(ride) },
                            onTriggerSafetyAlert = viewModel::triggerSafetyRadarAlert,
                            activeTab = activeCaptainTab,
                            onSelectTab = viewModel::selectCaptainTab,
                            dutyPassPlans = dutyPassPlans,
                            captainWalletTransactions = captainPromoTransactions,
                            captainTopUpRequests = captainWalletTopUpRequests,
                            captainNotifications = captainNotifications,
                            onCompressUri = viewModel::compressSelectedUri,
                            onPayWalletTopUpWithRazorpay = { amount, onDone ->
                                val act = hostActivity
                                if (act != null) {
                                    viewModel.startCaptainRazorpayTopUp(act, captain, amount, onDone)
                                } else {
                                    viewModel.showMessage("Could not launch Razorpay Checkout. Please retry.")
                                }
                            },
                            onBuyDutyPassFromWallet = { plan -> viewModel.captainBuyDutyPassFromWallet(captain, plan) },
                            onRequestPayout = { upiId, amount, onDone ->
                                viewModel.captainRequestPromoPayout(captain, upiId, amount, onDone)
                            },
                            onShowMessage = viewModel::showMessage,
                            onMarkNotificationRead = viewModel::markCaptainNotificationRead,
                            onDismissNotification = viewModel::dismissCaptainNotification,
                            spinAndWinEnabled = captainSpinAndWinEnabled,
                            captainSpinState = captainSpinState,
                            onOpenSpinAndWin = viewModel::openCaptainSpinAndWin,
                            adMobSettings = captainAdSettings,
                            historyNativeAd = captainHistoryNativeAd,
                            featureConfig = featureConfig,
                            captainDailyGoalInr = captainDailyGoalInr,
                            openScheduledCount = captainScheduledRides.count { it.status == ServiceBookingStatus.SCHEDULED.wireValue },
                            openParcelCount = captainParcels.count { it.status == ServiceBookingStatus.OPEN.wireValue },
                            openRentalCount = captainRentalOutstation.count { it.status == ServiceBookingStatus.OPEN.wireValue },
                            captainParcels = captainParcels,
                            captainParcelHistory = captainParcelHistory,
                            activeOrderLock = captainActiveOrderLock,
                            batteryState = captainBatteryState,
                            onResumeActiveOrder = resumeActiveOrderScreen,
                            onAcceptParcel = { parcel ->
                                viewModel.captainAcceptParcelOrder(
                                    orderId = parcel.id,
                                    captain = captain,
                                    openParcelsTabOnSuccess = true
                                )
                            },
                            onRejectParcel = { parcelId ->
                                viewModel.captainRejectParcelOrder(parcelId, captain.userId)
                            },
                            onOpenParcelOrders = { viewModel.openCaptainServiceOrders(initialTab = 1) },
                            onSaveDailyGoal = { goal -> viewModel.saveCaptainDailyGoal(captain.userId, goal) },
                            onOpenServiceOrders = { viewModel.openCaptainServiceOrders(initialTab = 0) },
                            allRideChallenges = allRideChallenges,
                            joinedChallenges = captainJoinedChallenges,
                            onAcceptChallenge = { challenge ->
                                viewModel.captainAcceptChallenge(captain.userId, challenge)
                            },
                            kycRequest = (currentKycState as? UiState.Success<KycRequest?>)?.data,
                            onOpenKycCenter = viewModel::openCaptainKycCenter,
                            captainReferrals = captainReferrals,
                            appSettings = captainAppSettings,
                            deletionRequest = captainDeletionRequest,
                            onSubmitDeleteAccountRequest = { reasonCode, reasonText, customDetails, onDone ->
                                viewModel.submitCaptainAccountDeletionRequest(
                                    captain = captain,
                                    reasonCode = reasonCode,
                                    reasonText = reasonText,
                                    customDetails = customDetails,
                                    onDone = onDone
                                )
                            },
                            onCancelDeleteAccountRequest = { onDone ->
                                viewModel.cancelCaptainAccountDeletionRequest(captain = captain, onDone = onDone)
                            },
                            onLogout = viewModel::logoutCaptainSession,
                            onBack = { viewModel.navigateTo(AppRole.LANDING) }
                        )
                    }

                    AppRole.CAPTAIN_ANALYTICS -> CaptainAnalyticsDashboardScreen(
                        captain = captain,
                        captainRides = captainRides,
                        onReportRideIssue = { ride -> viewModel.openCaptainSupport(ride) },
                        onBack = { viewModel.navigateTo(AppRole.CAPTAIN_DASHBOARD) }
                    )

                    AppRole.CAPTAIN_CHALLENGES -> CaptainChallengesScreen(
                        allChallenges = allRideChallenges,
                        joinedChallenges = captainJoinedChallenges,
                        initialTab = captainChallengesInitialTab,
                        isCaptainOnDuty = captain.onlineActive,
                        isBusy = isBusy,
                        onAcceptChallenge = { challenge ->
                            viewModel.captainAcceptChallenge(captain.userId, challenge)
                        },
                        onMarkSeen = viewModel::markChallengesSeen,
                        onBack = { viewModel.navigateTo(AppRole.CAPTAIN_DASHBOARD) }
                    )

                    AppRole.CAPTAIN_DUTY_PASS -> CaptainDutyPassScreen(
                        captain = captain,
                        allPlans = dutyPassPlans,
                        globalFreePassCampaign = globalFreePassCampaign,
                        isBusy = isBusy,
                        onActivateFreeTrial = { plan -> viewModel.captainActivateFreeTrial(captain, plan) },
                        onActivatePassFromWallet = { plan ->
                            viewModel.captainBuyDutyPassFromWallet(
                                captain = captain,
                                plan = plan,
                                returnToDashboardOnSuccess = false
                            )
                        },
                        onAutoActivateQueuedPass = {
                            viewModel.checkAndActivateQueuedDutyPassIfExpired(captain)
                        },
                        onOpenPromoWallet = viewModel::openCaptainPromoWallet,
                        onShowMessage = viewModel::showMessage,
                        onBack = { viewModel.navigateTo(AppRole.CAPTAIN_DASHBOARD) }
                    )

                    AppRole.CAPTAIN_PROMO_WALLET -> CaptainPromoWalletScreen(
                        captain = captain,
                        dutyPassPlans = dutyPassPlans,
                        transactions = captainPromoTransactions,
                        topUpRequests = captainWalletTopUpRequests,
                        operationsSettings = operationsSettings,
                        isBusy = isBusy,
                        onPayTopUpWithRazorpay = { amount, onDone ->
                            val act = hostActivity
                            if (act != null) {
                                viewModel.startCaptainRazorpayTopUp(act, captain, amount, onDone)
                            } else {
                                viewModel.showMessage("Could not launch Razorpay Checkout. Please retry.")
                            }
                        },
                        onBuyDutyPassFromWallet = { plan -> viewModel.captainBuyDutyPassFromWallet(captain, plan) },
                        onRequestPayout = { upiId, amount, onDone ->
                            viewModel.captainRequestPromoPayout(captain, upiId, amount, onDone)
                        },
                        onShowMessage = viewModel::showMessage,
                        onBack = { viewModel.navigateTo(AppRole.CAPTAIN_DASHBOARD) },
                        adMobSettings = captainAdSettings
                    )

                    AppRole.CAPTAIN_REFERRAL -> {
                        LaunchedEffect(referralSettings.captainReferralEnabled) {
                            if (!referralSettings.captainReferralEnabled) {
                                viewModel.navigateTo(AppRole.CAPTAIN_DASHBOARD)
                            }
                        }
                        if (referralSettings.captainReferralEnabled) {
                            ReferralProgramScreen(
                                isCaptain = true,
                                accountName = captain.name,
                                accountPhoneOrUid = captain.phone.ifBlank { captain.userId },
                                referredByUid = captain.referredByCaptainUid,
                                hasCompletedFirstRide = captain.hasCompletedFirstRide,
                                referralSettings = referralSettings,
                                referrals = captainReferrals,
                                isBusy = isBusy,
                                onApplyReferralCode = null,
                                onShowMessage = viewModel::showMessage,
                                onBack = { viewModel.navigateTo(AppRole.CAPTAIN_DASHBOARD) }
                            )
                        }
                    }

                    AppRole.CAPTAIN_SUPPORT -> SupportCenterScreen(
                        isCaptain = true,
                        user = null,
                        captain = captain,
                        pastRides = captainPastRides,
                        preselectedRide = preselectedComplaintRide,
                        complaints = captainComplaints,
                        activeTicketId = activeSupportTicketId,
                        activeMessages = activeSupportChatMessages,
                        isBusy = isBusy,
                        onCompressUri = viewModel::compressSelectedUri,
                        onSubmitComplaint = { ride, reason, desc, proofB64 ->
                            viewModel.submitSupportComplaint(
                                reporterRole = "captain",
                                reporterCaptain = captain,
                                ride = ride,
                                reason = reason,
                                description = desc,
                                proofImageBase64 = proofB64
                            )
                        },
                        onOpenTicket = { ticket ->
                            viewModel.openSupportTicketChat(ticket.id, "captainChat", "captain")
                        },
                        onCloseTicket = viewModel::closeSupportTicketChat,
                        onSendChatMessage = { ticketId, text, imgB64 ->
                            viewModel.sendSupportChatMessage(
                                complaintId = ticketId,
                                channel = "captainChat",
                                senderUid = captain.userId,
                                senderRole = "captain",
                                senderName = captain.name,
                                text = text,
                                imageBase64 = imgB64
                            )
                        },
                        onMarkRead = { ticketId ->
                            viewModel.markSupportChatRead(ticketId, "captain", "captainChat")
                        },
                        onClearPreselectedRide = viewModel::clearPreselectedComplaintRide,
                        onBack = {
                            viewModel.closeSupportTicketChat()
                            viewModel.navigateTo(AppRole.CAPTAIN_DASHBOARD)
                        }
                    )

                    AppRole.CAPTAIN_SPIN_AND_WIN -> {
                        LaunchedEffect(captainSpinAndWinEnabled) {
                            if (!captainSpinAndWinEnabled) {
                                viewModel.navigateTo(AppRole.CAPTAIN_DASHBOARD)
                            }
                        }
                        if (captainSpinAndWinEnabled) {
                            SpinAndWinScreen(
                                walletBalanceDisplay = captain.formattedPromoWalletBalance,
                                isCaptain = true,
                                spinState = captainSpinState,
                                spinAndWinEnabled = captainSpinAndWinEnabled,
                                adMobConfig = adMobConfig,
                                rewardedAdManager = captainRewardedAdManager,
                                onStartSpin = viewModel::startCaptainSpin,
                                onClaimReward = viewModel::claimCaptainSpinReward,
                                onBack = { viewModel.navigateTo(AppRole.CAPTAIN_DASHBOARD) }
                            )
                        }
                    }

                    AppRole.CAPTAIN_SERVICE_ORDERS -> {
                        if (!featureConfig.hasAnyMoreSawariServiceEnabled && captainActiveOrderLock == null) {
                            LaunchedEffect(Unit) {
                                viewModel.navigateTo(AppRole.CAPTAIN_DASHBOARD)
                            }
                        } else {
                        CaptainServiceOrdersScreen(
                        captainUid = captain.userId,
                        featureConfig = featureConfig,
                        operationsSettings = operationsSettings.forCaptainDutyPassStatus(
                            captain.hasDutyPassCommissionWaiver(
                                globalFreePassActive = globalFreePassCampaign.isCurrentlyActive()
                            )
                        ),
                        scheduledRides = captainScheduledRides,
                        parcels = captainParcels,
                        parcelHistory = captainParcelHistory,
                        rentals = captainRentalOutstation,
                        isBusy = isBusy,
                        initialTab = captainServiceOrdersInitialTab,
                        activeOrderLock = captainActiveOrderLock,
                        batteryState = captainBatteryState,
                        completedParcelSettlement = completedParcelSettlement,
                        isSatellite = isSatellite,
                        onToggleSatellite = viewModel::toggleMapStyle,
                        captainLocation = captain.takeIf { it.lat != 0.0 || it.lng != 0.0 }?.let { GeoPoint(it.lat, it.lng) },
                        onRequestCaptainGps = {
                            if (hasLocationPermission(appContext)) {
                                fetchFreshBijnorLocation(
                                    context = appContext,
                                    onResult = { lat, lng -> viewModel.setCurrentGpsLocation(lat, lng, isCaptain = true, captain = captain) },
                                    onUnavailable = { viewModel.showMessage("GPS unavailable. Enable location for live position.") }
                                )
                            } else {
                                viewModel.showMessage("Enable location permission to center on your GPS.")
                            }
                        },
                        onCompressUri = viewModel::compressSelectedUri,
                        onDismissParcelSettlement = viewModel::dismissCompletedParcelSettlement,
                        onShowLockedMessage = viewModel::showMessage,
                        onAcceptScheduled = { id -> viewModel.captainAcceptScheduledRide(id, captain) },
                        onCompleteScheduled = { id -> viewModel.captainCompleteScheduledRideWithSettlement(id, captain.userId, isOnlineQrPayment = false) },
                        onCompleteScheduledWithPayment = { id, isQr -> viewModel.captainCompleteScheduledRideWithSettlement(id, captain.userId, isOnlineQrPayment = isQr) },
                        onAcceptParcel = { id -> viewModel.captainAcceptParcelOrder(id, captain) },
                        onMarkParcelPickedUp = { id -> viewModel.captainUpdateParcelStatus(id, ServiceBookingStatus.PICKED_UP) },
                        onVerifyParcelPickupOtp = viewModel::verifyParcelPickupOtpAndStart,
                        onMarkParcelDelivered = { id, dropPhoto -> viewModel.captainCompleteParcelDeliveryWithCash(id, captain.userId, dropPhoto) },
                        onMarkParcelDeliveredOnlineQr = { id, dropPhoto -> viewModel.captainCompleteParcelDeliveryWithQrOnline(id, captain.userId, dropPhoto) },
                        onAcceptRental = { id -> viewModel.captainAcceptRentalOutstation(id, captain) },
                        onCompleteRental = { id -> viewModel.captainCompleteRentalOutstationWithSettlement(id, captain.userId, isOnlineQrPayment = false) },
                        onCompleteRentalWithPayment = { id, isQr -> viewModel.captainCompleteRentalOutstationWithSettlement(id, captain.userId, isOnlineQrPayment = isQr) },
                        onBack = { viewModel.navigateTo(AppRole.CAPTAIN_DASHBOARD) }
                    )
                        }
                    }

                    else -> Unit
                }
                }
            }
        }
    }
}

@Composable
private fun UserSuspendedGate(
    user: SawariUser,
    complaints: List<SupportComplaint>,
    activeTicketId: String?,
    activeMessages: List<SupportChatMessage>,
    isBusy: Boolean,
    viewModel: SawariViewModel
) {
    AccountSuspendedLockScreen(
        isCaptain = false,
        accountName = user.name,
        suspendReason = user.suspendReason,
        pausedDutyPassRemainingMs = 0L,
        complaints = complaints,
        activeTicketId = activeTicketId,
        activeMessages = activeMessages,
        currentUid = user.userId,
        isBusy = isBusy,
        onCompressUri = viewModel::compressSelectedUri,
        onOpenTicket = { ticket -> viewModel.openSupportTicketChat(ticket.id, "userChat", "user") },
        onCloseTicket = viewModel::closeSupportTicketChat,
        onStartAppealChat = {
            val existingOpen = complaints.firstOrNull { it.isOpen }
            if (existingOpen != null) {
                viewModel.openSupportTicketChat(existingOpen.id, "userChat", "user")
            } else {
                viewModel.submitSupportComplaint(
                    reporterRole = "user",
                    reporterUser = user,
                    ride = null,
                    reason = "Account Suspension Appeal",
                    description = "Requesting Admin review of temporary account suspension (${user.suspendReason.ifBlank { "Account suspended" }})."
                )
            }
        },
        onSendChatMessage = { ticketId, text, imgB64 ->
            viewModel.sendSupportChatMessage(
                complaintId = ticketId,
                channel = "userChat",
                senderUid = user.userId,
                senderRole = "user",
                senderName = user.name,
                text = text,
                imageBase64 = imgB64
            )
        },
        onMarkRead = { ticketId -> viewModel.markSupportChatRead(ticketId, "user", "userChat") },
        onLogout = viewModel::logoutUserSession
    )
}

@Composable
private fun CaptainSuspendedGate(
    captain: SawariCaptain,
    complaints: List<SupportComplaint>,
    activeTicketId: String?,
    activeMessages: List<SupportChatMessage>,
    isBusy: Boolean,
    viewModel: SawariViewModel
) {
    AccountSuspendedLockScreen(
        isCaptain = true,
        accountName = captain.name,
        suspendReason = captain.suspendReason,
        pausedDutyPassRemainingMs = captain.pausedDutyPassRemainingMs,
        complaints = complaints,
        activeTicketId = activeTicketId,
        activeMessages = activeMessages,
        currentUid = captain.userId,
        isBusy = isBusy,
        onCompressUri = viewModel::compressSelectedUri,
        onOpenTicket = { ticket -> viewModel.openSupportTicketChat(ticket.id, "captainChat", "captain") },
        onCloseTicket = viewModel::closeSupportTicketChat,
        onStartAppealChat = {
            val existingOpen = complaints.firstOrNull { it.isOpen }
            if (existingOpen != null) {
                viewModel.openSupportTicketChat(existingOpen.id, "captainChat", "captain")
            } else {
                viewModel.submitSupportComplaint(
                    reporterRole = "captain",
                    reporterCaptain = captain,
                    ride = null,
                    reason = "Account Suspension Appeal",
                    description = "Requesting Admin review of temporary Captain suspension (${captain.suspendReason.ifBlank { "Account suspended" }})."
                )
            }
        },
        onSendChatMessage = { ticketId, text, imgB64 ->
            viewModel.sendSupportChatMessage(
                complaintId = ticketId,
                channel = "captainChat",
                senderUid = captain.userId,
                senderRole = "captain",
                senderName = captain.name,
                text = text,
                imageBase64 = imgB64
            )
        },
        onMarkRead = { ticketId -> viewModel.markSupportChatRead(ticketId, "captain", "captainChat") },
        onLogout = viewModel::logoutCaptainSession
    )
}

@Composable
private fun SessionRecoveryView(
    message: String,
    onRetry: () -> Unit,
    onBackToLogin: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Sawari3DGlassCard(highlighted = true, accentColor = SawariCoral) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Session Sync Issue",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onRetry,
                        border = BorderStroke(1.dp, SawariAmber),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Retry", color = SawariAmber)
                    }
                    Button(
                        onClick = onBackToLogin,
                        colors = ButtonDefaults.buttonColors(containerColor = SawariAmber, contentColor = OnAmberText),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Back to Login")
                    }
                }
            }
        }
    }
}

@Composable
private fun StartupRecoveryScreen(
    errorDetail: String,
    onRetry: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Sawari3DGlassCard(highlighted = true, accentColor = SawariCoral) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Sawari Startup Setup Required",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = errorDetail,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Button(
                    onClick = onRetry,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SawariAmber,
                        contentColor = OnAmberText
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Retry", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private fun Context.resolveHostActivity(): Activity? {
    var ctx: Context? = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return ctx as? Activity
}

