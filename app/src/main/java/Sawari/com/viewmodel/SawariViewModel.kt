package Sawari.com.viewmodel

import android.app.Activity
import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.net.Uri
import android.os.BatteryManager
import android.os.SystemClock
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import Sawari.com.data.AUTO_CLEANUP_THROTTLE_MS
import Sawari.com.data.SafetyRadarRepository
import Sawari.com.data.SawariDataRetentionCleaner
import Sawari.com.data.SawariExtensionRepository
import Sawari.com.data.SawariGrowthRepository
import Sawari.com.data.SawariRepository
import Sawari.com.data.SupportComplaintRepository
import Sawari.com.geo.BijnorGeoFence
import Sawari.com.geo.BijnorGeocodingService
import Sawari.com.geo.BijnorRoutingService
import Sawari.com.geo.GeoPoint
import Sawari.com.geo.MapFocusEvent
import Sawari.com.geo.OsrmRouteResult
import Sawari.com.payment.RazorpayCheckoutPurpose
import Sawari.com.payment.SawariRazorpayHelper
import Sawari.com.util.SawariNetworkMonitor
import Sawari.com.safety.SAFETY_STATUS_ACTIVE
import Sawari.com.safety.SafetyAlert
import Sawari.com.model.AccountDeletionRequest
import Sawari.com.model.ActiveCaptain
import Sawari.com.model.AdMobConfig
import Sawari.com.model.AdMobSettings
import Sawari.com.model.AppSettings
import Sawari.com.model.BannerAd
import Sawari.com.model.BijnorLocation
import Sawari.com.model.BookingCategory
import Sawari.com.model.CaptainActiveOrderKind
import Sawari.com.model.CaptainActiveOrderLock
import Sawari.com.model.CaptainBatteryState
import Sawari.com.model.CaptainChallengeProgress
import Sawari.com.model.CaptainDutyPassEntry
import Sawari.com.model.CaptainLookupResult
import Sawari.com.model.CaptainMainTab
import Sawari.com.model.CreateComplaintResult
import Sawari.com.model.DemoLoginSettings
import Sawari.com.model.DirectLoginLookupResult
import Sawari.com.model.DispatchRequest
import Sawari.com.model.MIN_CAPTAIN_BATTERY_PERCENT_FOR_ORDERS
import Sawari.com.model.resolveCaptainActiveOrderLock
import Sawari.com.model.resolveDeviceAppTheme
import Sawari.com.model.DutyPassPlan
import Sawari.com.model.DutyPassRequest
import Sawari.com.model.FAV_TAG_OTHER
import Sawari.com.model.FareSettings
import Sawari.com.model.FavoriteLocation
import Sawari.com.model.GlobalFreePassCampaign
import Sawari.com.model.KycRequest
import Sawari.com.model.KycStatus
import Sawari.com.model.OperationsSettings
import Sawari.com.model.ParcelDeliveryCompletionResult
import Sawari.com.model.ParcelDeliveryOrder
import Sawari.com.model.ParcelVehicleType
import Sawari.com.model.PromoTransaction
import Sawari.com.model.ReferralRecord
import Sawari.com.model.ReferralSettings
import Sawari.com.model.RentalOutstationBooking
import Sawari.com.model.RideChallenge
import Sawari.com.model.RideChatMessage
import Sawari.com.model.RideCompletionOutcome
import Sawari.com.model.RideStatus
import Sawari.com.model.SawariAppTheme
import Sawari.com.model.SawariCaptain
import Sawari.com.model.SawariFeatureConfig
import Sawari.com.model.SawariRide
import Sawari.com.model.SawariUser
import Sawari.com.model.ScheduledRideBooking
import Sawari.com.model.ServiceBookingStatus
import Sawari.com.model.ServiceOrderKind
import Sawari.com.model.SpinDeductionOutcome
import Sawari.com.model.SpinWheelSegment
import Sawari.com.model.SupportChatMessage
import Sawari.com.model.SupportComplaint
import Sawari.com.model.UiState
import Sawari.com.model.UserMainTab
import Sawari.com.model.UserNotificationItem
import Sawari.com.model.UserPromo
import Sawari.com.model.UserSpinState
import Sawari.com.model.UserWalletTransaction
import Sawari.com.model.VEHICLE_SUBTYPE_LOW_SPEED_EV
import Sawari.com.model.VEHICLE_SUBTYPE_STANDARD
import Sawari.com.model.VehicleType
import Sawari.com.model.WalletTopUpRequest
import Sawari.com.model.PARCEL_OTP_NOTIFICATION_TITLE
import Sawari.com.model.RIDE_OTP_NOTIFICATION_TITLE
import Sawari.com.model.calculateWalletPaymentSplit
import Sawari.com.model.canCaptainAcceptChallenge
import Sawari.com.model.clampPassengerTipInr
import Sawari.com.model.countUnseenActiveChallenges
import Sawari.com.model.formatParcelOtpNotificationBody
import Sawari.com.model.formatRideOtpNotificationBody
import Sawari.com.model.formatSignedInr
import Sawari.com.notifications.RideAlertSoundController
import Sawari.com.notifications.SawariFirebaseMessagingService
import Sawari.com.notifications.SawariNotificationHelper
import Sawari.com.ui.i18n.SawariLanguage
import Sawari.com.util.AUTH_OTP_RESEND_COOLDOWN_SEC
import Sawari.com.util.AuthOtpQueueHelper
import Sawari.com.util.DeviceLoginDecision
import Sawari.com.util.DeviceTrustHelper
import Sawari.com.util.ImageCompressor
import Sawari.com.verification.CaptainFaceVerifier
import Sawari.com.verification.FaceVerificationResult
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AuthMode {
    SIGNUP,
    LOGIN
}

enum class AppRole {
    LANDING,
    USER_AUTH,
    USER_HOME,
    USER_WALLET,
    USER_REFERRAL,
    USER_SPIN_AND_WIN,
    USER_SUPPORT,
    USER_SCHEDULED_RIDES,
    USER_PARCEL_DELIVERY,
    USER_RENTAL_OUTSTATION,
    CAPTAIN_AUTH,
    CAPTAIN_KYC,
    CAPTAIN_STATUS,
    CAPTAIN_DASHBOARD,
    CAPTAIN_ANALYTICS,
    CAPTAIN_CHALLENGES,
    CAPTAIN_DUTY_PASS,
    CAPTAIN_PROMO_WALLET,
    CAPTAIN_REFERRAL,
    CAPTAIN_SPIN_AND_WIN,
    CAPTAIN_SUPPORT,
    CAPTAIN_SERVICE_ORDERS,
    CAPTAIN_KYC_CENTER;

    fun isAuthenticatedUserScreen(): Boolean = when (this) {
        USER_HOME,
        USER_WALLET,
        USER_REFERRAL,
        USER_SPIN_AND_WIN,
        USER_SUPPORT,
        USER_SCHEDULED_RIDES,
        USER_PARCEL_DELIVERY,
        USER_RENTAL_OUTSTATION -> true
        else -> false
    }

    fun isApprovedCaptainScreen(): Boolean = when (this) {
        CAPTAIN_DASHBOARD,
        CAPTAIN_ANALYTICS,
        CAPTAIN_CHALLENGES,
        CAPTAIN_DUTY_PASS,
        CAPTAIN_PROMO_WALLET,
        CAPTAIN_REFERRAL,
        CAPTAIN_SPIN_AND_WIN,
        CAPTAIN_SUPPORT,
        CAPTAIN_SERVICE_ORDERS,
        CAPTAIN_KYC_CENTER -> true
        else -> false
    }

    fun isPendingCaptainKycScreen(): Boolean =
        this == CAPTAIN_STATUS || this == CAPTAIN_KYC
}

enum class CaptainChallengesTab {
    ALL,
    MY
}

sealed interface PersistentSessionTarget {
    data class User(val uid: String) : PersistentSessionTarget
    data class Captain(val uid: String) : PersistentSessionTarget
    data object None : PersistentSessionTarget
}

/**
 * Pure session-restoration resolver used by [FirebaseAuth.AuthStateListener] on app launch
 * so logged-in Users and Captains stay signed in across app restarts.
 */
fun resolvePersistentSessionTarget(
    firebaseUserPhone: String?,
    lastActiveRole: String?,
    savedUserUid: String?,
    savedCaptainUid: String?,
    isDirectLoginSession: Boolean
): PersistentSessionTarget {
    val cleanFbPhone = firebaseUserPhone?.filter { it.isDigit() }?.takeLast(10)?.takeIf { it.length == 10 }
    val cleanUserUid = savedUserUid?.filter { it.isDigit() }?.takeLast(10)?.takeIf { it.length == 10 }
    val cleanCapUid = savedCaptainUid?.filter { it.isDigit() }?.takeLast(10)?.takeIf { it.length == 10 }

    val hasValidAuth = cleanFbPhone != null || isDirectLoginSession
    if (!hasValidAuth) return PersistentSessionTarget.None

    return when (lastActiveRole?.uppercase()) {
        "CAPTAIN" -> {
            val uid = cleanCapUid ?: cleanFbPhone
            if (uid != null) PersistentSessionTarget.Captain(uid) else PersistentSessionTarget.None
        }
        "USER" -> {
            val uid = cleanUserUid ?: cleanFbPhone
            if (uid != null) PersistentSessionTarget.User(uid) else PersistentSessionTarget.None
        }
        else -> when {
            cleanCapUid != null && cleanUserUid == null -> PersistentSessionTarget.Captain(cleanCapUid)
            cleanUserUid != null -> PersistentSessionTarget.User(cleanUserUid)
            cleanFbPhone != null -> PersistentSessionTarget.User(cleanFbPhone)
            else -> PersistentSessionTarget.None
        }
    }
}

enum class PinSelectionMode {
    NONE,
    PICKUP,
    DROP
}

enum class DirectLoginPortalPrompt {
    NONE,
    SIGN_UP,
    GO_TO_USER_LOGIN,
    GO_TO_CAPTAIN_LOGIN
}

data class PhoneAuthUiState(
    val otpSent: Boolean = false,
    val verificationId: String? = null,
    val phoneNumber: String = "",
    val autoFilledCode: String? = null,
    val loginErrorMessage: String? = null,
    val loginPrompt: DirectLoginPortalPrompt = DirectLoginPortalPrompt.NONE,
    val isNewDeviceOtpRequired: Boolean = false,
    val resendSecondsRemaining: Int = 0,
    val otpErrorMessage: String? = null
) {
    val showSignUpPrompt: Boolean get() = loginPrompt == DirectLoginPortalPrompt.SIGN_UP
}

/**
 * Tracks whether a live Firebase profile snapshot has been observed for the current session UID.
 * Prevents false "account removed by Admin" logouts on initial login/signup before the profile loads.
 */
class AccountDeletionGuard {
    var watchedUid: String = ""
        private set
    var wasLoaded: Boolean = false
        private set

    fun reset(newUid: String) {
        watchedUid = newUid
        wasLoaded = false
    }

    /**
     * Processes a live snapshot for [uid]. Returns true ONLY when the profile previously existed
     * (wasLoaded == true) for the same [uid] and has now been deleted (exists == false).
     */
    fun onSnapshot(uid: String, exists: Boolean): Boolean {
        if (uid.isBlank()) return false
        if (uid != watchedUid) {
            reset(uid)
        }
        if (exists) {
            wasLoaded = true
            return false
        }
        return wasLoaded
    }
}

class SawariViewModel(
    private val repository: SawariRepository,
    private val growthRepository: SawariGrowthRepository,
    private val supportRepository: SupportComplaintRepository,
    private val geocodingService: BijnorGeocodingService,
    private val routingService: BijnorRoutingService,
    private val sessionPrefs: SharedPreferences? = null,
    private val firebaseAuth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val appContext: Context? = null,
    private val safetyRadarRepository: SafetyRadarRepository = SafetyRadarRepository(),
    private val extensionRepository: SawariExtensionRepository = SawariExtensionRepository(),
    private val retentionCleaner: SawariDataRetentionCleaner = SawariDataRetentionCleaner()
) : ViewModel() {

    private val _activeUserPhone = MutableStateFlow<String?>(null)
    val activeUserPhone: StateFlow<String?> = _activeUserPhone.asStateFlow()

    private val _activeCaptainPhone = MutableStateFlow<String?>(null)
    val activeCaptainPhone: StateFlow<String?> = _activeCaptainPhone.asStateFlow()

    private val _verifiedUser = MutableStateFlow<SawariUser?>(null)
    private val _verifiedCaptain = MutableStateFlow<SawariCaptain?>(null)
    private val _captainApplicantDraft = MutableStateFlow<SawariCaptain?>(null)
    private val _sessionRetryTick = MutableStateFlow(0)
    private val healedCaptainNameIds = mutableSetOf<String>()

    private val _userAuthMode = MutableStateFlow(AuthMode.SIGNUP)
    val userAuthMode: StateFlow<AuthMode> = _userAuthMode.asStateFlow()

    private val _captainAuthMode = MutableStateFlow(AuthMode.SIGNUP)
    val captainAuthMode: StateFlow<AuthMode> = _captainAuthMode.asStateFlow()

    private val _currentRole = MutableStateFlow(AppRole.LANDING)
    val currentRole: StateFlow<AppRole> = _currentRole.asStateFlow()

    private val _appLanguage = MutableStateFlow(
        SawariLanguage.fromCode(sessionPrefs?.getString("sawari_app_language", SawariLanguage.ENGLISH.code))
    )
    val appLanguage: StateFlow<SawariLanguage> = _appLanguage.asStateFlow()

    fun toggleAppLanguage() {
        val next = _appLanguage.value.toggled()
        setAppLanguage(next)
    }

    fun setAppLanguage(language: SawariLanguage) {
        _appLanguage.value = language
        sessionPrefs?.edit()?.putString("sawari_app_language", language.code)?.apply()
        showMessage(
            if (language == SawariLanguage.HINDI) "भाषा हिन्दी में बदल दी गई है" else "Language switched to English"
        )
    }

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _isRestoringSession = MutableStateFlow(true)
    val isRestoringSession: StateFlow<Boolean> = _isRestoringSession.asStateFlow()

    private val _captainChallengesInitialTab = MutableStateFlow(CaptainChallengesTab.ALL)
    val captainChallengesInitialTab: StateFlow<CaptainChallengesTab> = _captainChallengesInitialTab.asStateFlow()

    private val _lastSeenChallengeTimestamp = MutableStateFlow(0L)
    private var initialSessionRestoreStarted = false
    private var authStateListener: FirebaseAuth.AuthStateListener? = null
    private var notifiedChallengeIds = mutableSetOf<String>()
    private var challengeBaselineSeeded = false

    private val _phoneAuthState = MutableStateFlow(PhoneAuthUiState())
    val phoneAuthState: StateFlow<PhoneAuthUiState> = _phoneAuthState.asStateFlow()

    private var otpResendTimerJob: Job? = null
    private var pendingPhone = ""
    private var pendingName = ""
    private var pendingVehicleType = VehicleType.BIKE
    private var pendingVehicleSubType = VEHICLE_SUBTYPE_STANDARD
    private var pendingReferralCode = ""

    // Map & Ride booking state inside Bijnor District
    private val _isSatelliteMap = MutableStateFlow(false)
    val isSatelliteMap: StateFlow<Boolean> = _isSatelliteMap.asStateFlow()

    private val _pinMode = MutableStateFlow(PinSelectionMode.PICKUP)
    val pinMode: StateFlow<PinSelectionMode> = _pinMode.asStateFlow()

    private val _pickupLocation = MutableStateFlow(
        BijnorLocation(
            displayName = "Current Pickup Location, Bijnor",
            lat = BijnorGeoFence.DISTRICT_CENTER.latitude,
            lng = BijnorGeoFence.DISTRICT_CENTER.longitude
        )
    )
    val pickupLocation: StateFlow<BijnorLocation> = _pickupLocation.asStateFlow()

    private val _dropLocation = MutableStateFlow<BijnorLocation?>(null)
    val dropLocation: StateFlow<BijnorLocation?> = _dropLocation.asStateFlow()

    private val _stopLocation = MutableStateFlow<BijnorLocation?>(null)
    val stopLocation: StateFlow<BijnorLocation?> = _stopLocation.asStateFlow()

    fun setStopLocation(location: BijnorLocation?) {
        if (location != null && !BijnorGeoFence.isInsideBijnorBounds(location.lat, location.lng)) {
            showMessage("Stop must be inside Bijnor District boundary.")
            return
        }
        _stopLocation.value = location
    }

    private val _selectedVehicle = MutableStateFlow(VehicleType.BIKE)
    val selectedVehicle: StateFlow<VehicleType> = _selectedVehicle.asStateFlow()

    private val _selectedBookingCategory = MutableStateFlow(BookingCategory.BIKE_TAXI)
    val selectedBookingCategory: StateFlow<BookingCategory> = _selectedBookingCategory.asStateFlow()

    private val _selectedSeatsCount = MutableStateFlow(1)
    val selectedSeatsCount: StateFlow<Int> = _selectedSeatsCount.asStateFlow()

    private val _searchResults = MutableStateFlow<List<BijnorLocation>>(emptyList())
    val searchResults: StateFlow<List<BijnorLocation>> = _searchResults.asStateFlow()

    private val _isSearchingPlaces = MutableStateFlow(false)
    val isSearchingPlaces: StateFlow<Boolean> = _isSearchingPlaces.asStateFlow()

    private val _outstationSearchResults = MutableStateFlow<List<BijnorLocation>>(emptyList())
    val outstationSearchResults: StateFlow<List<BijnorLocation>> = _outstationSearchResults.asStateFlow()

    private val _isSearchingOutstation = MutableStateFlow(false)
    val isSearchingOutstation: StateFlow<Boolean> = _isSearchingOutstation.asStateFlow()

    private val _mapFocusEvent = MutableStateFlow<MapFocusEvent?>(null)
    val mapFocusEvent: StateFlow<MapFocusEvent?> = _mapFocusEvent.asStateFlow()
    private var mapFocusSeq = 0
    private var placeSearchJob: Job? = null
    private var outstationSearchJob: Job? = null

    fun focusMapOn(lat: Double, lng: Double, zoom: Double = Sawari.com.geo.MercatorMapProjection.DETAIL_PIN_ZOOM) {
        if (!BijnorGeoFence.isInsideBijnorBounds(lat, lng)) return
        mapFocusSeq += 1
        _mapFocusEvent.value = MapFocusEvent(
            target = GeoPoint(lat, lng),
            zoom = zoom,
            seq = mapFocusSeq
        )
    }

    // Observed Firebase Realtime Database streams (ignore transient pre-load nulls until live snapshot loads)
    @OptIn(ExperimentalCoroutinesApi::class)
    val currentUserState: StateFlow<UiState<SawariUser?>> = combine(
        _activeUserPhone,
        _sessionRetryTick
    ) { phone, _ -> phone }.flatMapLatest { phone ->
        if (phone.isNullOrBlank()) {
            flowOf<UiState<SawariUser?>>(UiState.Loading)
        } else {
            val cached = _verifiedUser.value?.takeIf { it.userId == phone }
            val loadGuard = AccountDeletionGuard().apply { reset(phone) }
            repository.observeUser(phone)
                .mapNotNull<SawariUser?, UiState<SawariUser?>> { remote ->
                    val deletedAfterLoad = loadGuard.onSnapshot(phone, remote != null)
                    when {
                        remote != null -> {
                            _verifiedUser.value = remote
                            UiState.Success(remote)
                        }
                        deletedAfterLoad -> {
                            _verifiedUser.value = null
                            UiState.Success(null)
                        }
                        else -> null // Wait for first live profile snapshot instead of flashing null
                    }
                }
                .onStart {
                    emit(if (cached != null) UiState.Success(cached) else UiState.Loading)
                }
                .catch { err ->
                    if (cached != null) emit(UiState.Success(cached))
                    else emit(handleStreamError(err, "Failed to load user profile"))
                }
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, UiState.Loading)

    @OptIn(ExperimentalCoroutinesApi::class)
    val currentCaptainState: StateFlow<UiState<SawariCaptain?>> = combine(
        _activeCaptainPhone,
        _sessionRetryTick
    ) { phone, _ -> phone }.flatMapLatest { phone ->
        if (phone.isNullOrBlank()) {
            flowOf<UiState<SawariCaptain?>>(UiState.Loading)
        } else {
            val cached = _verifiedCaptain.value?.takeIf { it.userId == phone }
            val loadGuard = AccountDeletionGuard().apply { reset(phone) }
            repository.observeCaptain(phone)
                .mapNotNull<SawariCaptain?, UiState<SawariCaptain?>> { remote ->
                    val deletedAfterLoad = loadGuard.onSnapshot(phone, remote != null)
                    when {
                        remote != null -> {
                            _verifiedCaptain.value = remote
                            UiState.Success(remote)
                        }
                        deletedAfterLoad -> {
                            _verifiedCaptain.value = null
                            UiState.Success(null)
                        }
                        else -> null
                    }
                }
                .onStart {
                    emit(if (cached != null) UiState.Success(cached) else UiState.Loading)
                }
                .catch { err ->
                    if (cached != null) emit(UiState.Success(cached))
                    else emit(handleStreamError(err, "Failed to load captain profile"))
                }
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, UiState.Loading)

    @OptIn(ExperimentalCoroutinesApi::class)
    val currentKycState: StateFlow<UiState<KycRequest?>> = combine(
        _activeCaptainPhone,
        _sessionRetryTick
    ) { phone, _ -> phone }.flatMapLatest { phone ->
        if (phone.isNullOrBlank()) {
            flowOf<UiState<KycRequest?>>(UiState.Success(null))
        } else {
            repository.observeKycRequest(phone)
                .map<KycRequest?, UiState<KycRequest?>> { UiState.Success(it) }
                .onStart { emit(UiState.Loading) }
                .catch { err -> emit(handleStreamError(err, "Failed to load KYC status")) }
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, UiState.Loading)

    /**
     * Resolves the Captain profile for KYC and Status screens even before Admin approves
     * and creates the /captains/{id} node in Realtime Database.
     */
    val captainProfileOrApplicant: StateFlow<SawariCaptain?> = combine(
        currentCaptainState,
        currentKycState,
        _captainApplicantDraft
    ) { capState, kycState, draft ->
        val approvedCap = (capState as? UiState.Success)?.data
        val kyc = (kycState as? UiState.Success)?.data
        if (approvedCap != null) {
            approvedCap.copy(
                name = approvedCap.name.ifBlank { kyc?.name.orEmpty() },
                selfieBase64 = approvedCap.selfieBase64.ifBlank { kyc?.selfieBase64.orEmpty() }
            )
        } else {
            if (kyc != null) {
                SawariCaptain(
                    id = kyc.captainId,
                    userId = kyc.captainId,
                    name = kyc.name.ifBlank { draft?.name.orEmpty() },
                    phone = kyc.phone,
                    vehicleType = kyc.vehicleType,
                    vehicleSubType = kyc.vehicleSubType,
                    vehicleNumber = kyc.vehicleNumber,
                    panNumber = kyc.panNumber,
                    chassisNumber = kyc.chassisNumber,
                    kycStatus = kyc.status,
                    rejectionReason = kyc.rejectionReason,
                    status = "active",
                    selfieBase64 = kyc.selfieBase64
                )
            } else {
                draft
            }
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val onlineCaptains: StateFlow<List<ActiveCaptain>> = repository.observeOnlineCaptains()
        .catch { err ->
            handleStreamError<List<ActiveCaptain>>(err, "Failed to observe online captains")
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val userRides: StateFlow<List<SawariRide>> = _activeUserPhone.flatMapLatest { phone ->
        if (phone.isNullOrBlank()) flowOf(emptyList())
        else repository.observeUserRides(phone).catch { err ->
            handleStreamError<List<SawariRide>>(err, "Failed to observe rides")
            emit(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val userDeletionRequest: StateFlow<AccountDeletionRequest?> = _activeUserPhone.flatMapLatest { phone ->
        if (phone.isNullOrBlank()) flowOf(null)
        else repository.observeAccountDeletionRequest("USER", phone)
            .onEach { req ->
                if (req?.status.equals("deleted", ignoreCase = true) && _activeUserPhone.value == phone) {
                    forceLogoutDeletedUser()
                }
            }
            .catch { err ->
                Log.w("SawariVM", "User deletion request observer error", err)
                emit(null)
            }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val captainDeletionRequest: StateFlow<AccountDeletionRequest?> = _activeCaptainPhone.flatMapLatest { phone ->
        if (phone.isNullOrBlank()) flowOf(null)
        else repository.observeAccountDeletionRequest("CAPTAIN", phone)
            .onEach { req ->
                if (req?.status.equals("deleted", ignoreCase = true) && _activeCaptainPhone.value == phone) {
                    forceLogoutDeletedCaptain()
                }
            }
            .catch { err ->
                Log.w("SawariVM", "Captain deletion request observer error", err)
                emit(null)
            }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val userActiveDispatch: StateFlow<DispatchRequest?> = _activeUserPhone.flatMapLatest { phone ->
        if (phone.isNullOrBlank()) flowOf(null)
        else repository.observeUserDispatchRequests(phone)
            .map { it.firstOrNull() }
            .catch { err ->
                handleStreamError<DispatchRequest?>(err, "Failed to observe dispatch status")
                emit(null)
            }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val openDispatchRequests: StateFlow<List<DispatchRequest>> = repository.observeOpenDispatchRequests()
        .catch { err ->
            handleStreamError<List<DispatchRequest>>(err, "Failed to observe dispatch requests")
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    private val captainRidesStream = _activeCaptainPhone.flatMapLatest { phone ->
        if (phone.isNullOrBlank()) flowOf(true to emptyList<SawariRide>())
        else repository.observeCaptainRides(phone)
            .map { true to it }
            .catch { err ->
                handleStreamError<List<SawariRide>>(err, "Failed to observe captain rides")
                emit(true to emptyList())
            }
            .onStart { emit(false to emptyList()) }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, false to emptyList())

    val captainRides: StateFlow<List<SawariRide>> = captainRidesStream
        .map { it.second }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // OSRM route state for booking pickup -> (optional stop) -> drop
    @OptIn(ExperimentalCoroutinesApi::class)
    val bookingRoute: StateFlow<OsrmRouteResult?> = combine(_pickupLocation, _stopLocation, _dropLocation) { p, s, d ->
        Triple(p, s, d)
    }.flatMapLatest { (pickup, stop, drop) ->
        if (drop == null) {
            flowOf<OsrmRouteResult?>(null)
        } else if (stop == null) {
            flow<OsrmRouteResult?> {
                emit(routingService.fetchRoute(pickup.lat, pickup.lng, drop.lat, drop.lng))
            }
        } else {
            flow<OsrmRouteResult?> {
                val leg1 = routingService.fetchRoute(pickup.lat, pickup.lng, stop.lat, stop.lng)
                val leg2 = routingService.fetchRoute(stop.lat, stop.lng, drop.lat, drop.lng)
                val combinedKm = kotlin.math.round((leg1.distanceKm + leg2.distanceKm) * 10.0) / 10.0
                emit(
                    OsrmRouteResult(
                        distanceKm = combinedKm,
                        durationMinutes = leg1.durationMinutes + leg2.durationMinutes,
                        points = leg1.points + leg2.points.drop(1),
                        isOsrmRoute = leg1.isOsrmRoute && leg2.isOsrmRoute
                    )
                )
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    // OSRM route points for active user ride OR searching dispatch
    @OptIn(ExperimentalCoroutinesApi::class)
    val activeUserRideRoutePoints: StateFlow<List<GeoPoint>> = combine(userRides, userActiveDispatch) { rides, dispatch ->
        val activeRide = rides.firstOrNull { ride -> ride.isRideInProgress() }
        when {
            activeRide != null -> listOf(activeRide.pickupLat, activeRide.pickupLng, activeRide.dropLat, activeRide.dropLng)
            dispatch != null -> listOf(dispatch.pickupLat, dispatch.pickupLng, dispatch.dropLat, dispatch.dropLng)
            else -> null
        }
    }.flatMapLatest { coords ->
        if (coords == null) {
            flowOf<List<GeoPoint>>(emptyList())
        } else {
            flow<List<GeoPoint>> {
                emit(routingService.fetchRoute(coords[0], coords[1], coords[2], coords[3]).points)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // OSRM route points for active captain ride
    @OptIn(ExperimentalCoroutinesApi::class)
    val activeCaptainRideRoutePoints: StateFlow<List<GeoPoint>> = captainRides.flatMapLatest { rides ->
        val active = rides.firstOrNull { ride -> ride.isRideInProgress() }
        if (active == null) {
            flowOf<List<GeoPoint>>(emptyList())
        } else {
            flow<List<GeoPoint>> {
                emit(routingService.fetchRoute(active.pickupLat, active.pickupLng, active.dropLat, active.dropLng).points)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // Dynamic Duty Pass Plans (appConfig/dutyPassPlans)
    val dutyPassPlans: StateFlow<List<DutyPassPlan>> = repository.observeDutyPassPlans()
        .catch { err ->
            handleStreamError<List<DutyPassPlan>>(err, "Failed to load Duty Pass plans")
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val captainDutyPassRequests: StateFlow<List<DutyPassRequest>> = _activeCaptainPhone.flatMapLatest { phone ->
        if (phone.isNullOrBlank()) flowOf(emptyList())
        else repository.observeCaptainDutyPassRequests(phone).catch { err ->
            handleStreamError<List<DutyPassRequest>>(err, "Failed to load your Duty Pass requests")
            emit(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // ---- USER PROMOS, CAPTAIN PROMO WALLET, CAMPAIGN, CHALLENGES & APP SETTINGS ----

    val userPromos: StateFlow<List<UserPromo>> = growthRepository.observeUserPromos()
        .catch { err ->
            handleStreamError<List<UserPromo>>(err, "Failed to load promo offers")
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _selectedUserPromo = MutableStateFlow<UserPromo?>(null)
    val selectedUserPromo: StateFlow<UserPromo?> = _selectedUserPromo.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val captainPromoTransactions: StateFlow<List<PromoTransaction>> = _activeCaptainPhone.flatMapLatest { phone ->
        if (phone.isNullOrBlank()) flowOf(emptyList())
        else growthRepository.observeCaptainPromoTransactions(phone).catch { err ->
            handleStreamError<List<PromoTransaction>>(err, "Failed to load wallet ledger")
            emit(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val captainWalletTopUpRequests: StateFlow<List<WalletTopUpRequest>> = _activeCaptainPhone.flatMapLatest { phone ->
        if (phone.isNullOrBlank()) flowOf(emptyList())
        else growthRepository.observeCaptainWalletTopUpRequests(phone).catch { err ->
            handleStreamError<List<WalletTopUpRequest>>(err, "Failed to load wallet top-up requests")
            emit(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _lastCompletedRideBill = MutableStateFlow<RideCompletionOutcome?>(null)
    val lastCompletedRideBill: StateFlow<RideCompletionOutcome?> = _lastCompletedRideBill.asStateFlow()

    val globalFreePassCampaign: StateFlow<GlobalFreePassCampaign> = growthRepository.observeGlobalFreePassCampaign()
        .catch { emit(GlobalFreePassCampaign()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, GlobalFreePassCampaign())

    val rideChallenge: StateFlow<RideChallenge> = growthRepository.observeRideChallenge()
        .catch { emit(RideChallenge()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, RideChallenge())

    val allRideChallenges: StateFlow<List<RideChallenge>> = growthRepository.observeAllRideChallenges()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val captainJoinedChallenges: StateFlow<List<CaptainChallengeProgress>> = _activeCaptainPhone.flatMapLatest { phone ->
        if (phone.isNullOrBlank()) flowOf(emptyList())
        else growthRepository.observeCaptainJoinedChallenges(phone)
            .catch { emit(emptyList()) }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val unseenChallengesCount: StateFlow<Int> = combine(
        allRideChallenges,
        captainJoinedChallenges,
        _lastSeenChallengeTimestamp
    ) { all, joined, lastSeen ->
        countUnseenActiveChallenges(
            allChallenges = all,
            joinedChallengeIds = joined.map { it.challengeId }.toSet(),
            lastSeenTimestamp = lastSeen
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    private val _adminDefaultTheme = MutableStateFlow(
        SawariAppTheme.fromWireValue(sessionPrefs?.getString(PREF_APP_THEME, null))
    )
    val adminDefaultTheme: StateFlow<SawariAppTheme> = _adminDefaultTheme.asStateFlow()

    private val _localThemeOverride = MutableStateFlow(
        SawariAppTheme.fromWireValueOrNull(sessionPrefs?.getString(PREF_LOCAL_THEME_OVERRIDE, null))
    )
    val localThemeOverride: StateFlow<SawariAppTheme?> = _localThemeOverride.asStateFlow()

    val activeAppTheme: StateFlow<SawariAppTheme> = combine(
        _adminDefaultTheme,
        _localThemeOverride
    ) { adminTheme, localOverride ->
        resolveDeviceAppTheme(
            adminDefaultTheme = adminTheme,
            localOverrideTheme = localOverride
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        resolveDeviceAppTheme(
            adminDefaultTheme = _adminDefaultTheme.value,
            localOverrideTheme = _localThemeOverride.value
        )
    )

    /**
     * Applies a theme strictly on THIS phone only (persisted in local SharedPreferences).
     * Never writes to Firebase, so no other user or captain is affected.
     */
    fun setLocalDeviceTheme(theme: SawariAppTheme) {
        _localThemeOverride.value = theme
        sessionPrefs?.edit()?.putString(PREF_LOCAL_THEME_OVERRIDE, theme.wireValue)?.apply()
        val isHindi = _appLanguage.value == SawariLanguage.HINDI
        val themeName = if (isHindi) theme.hindiDisplayName else theme.displayName
        showMessage(
            if (isHindi) "$themeName थीम लागू हो गई (सिर्फ आपके फोन पर)।"
            else "$themeName theme applied on your phone only."
        )
    }

    /**
     * Clears the per-device theme override so this phone automatically follows
     * whatever live theme Admin runs globally.
     */
    fun resetLocalDeviceThemeToAdminDefault() {
        _localThemeOverride.value = null
        sessionPrefs?.edit()?.remove(PREF_LOCAL_THEME_OVERRIDE)?.apply()
        val adminTheme = _adminDefaultTheme.value
        val isHindi = _appLanguage.value == SawariLanguage.HINDI
        val themeName = if (isHindi) adminTheme.hindiDisplayName else adminTheme.displayName
        showMessage(
            if (isHindi) "एडमिन डिफ़ॉल्ट थीम ($themeName) चालू हो गई।"
            else "Admin default theme active ($themeName)."
        )
    }

    val appSettings: StateFlow<AppSettings> = growthRepository.observeAppSettings()
        .onEach { settings ->
            val resolved = settings.resolvedAppTheme
            _adminDefaultTheme.value = resolved
            sessionPrefs?.edit()?.putString(PREF_APP_THEME, resolved.wireValue)?.apply()
        }
        .catch { emit(AppSettings(appTheme = _adminDefaultTheme.value.wireValue)) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings(appTheme = _adminDefaultTheme.value.wireValue))

    val fareSettings: StateFlow<FareSettings> = growthRepository.observeFareSettings()
        .catch { emit(FareSettings()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, FareSettings())

    val referralSettings: StateFlow<ReferralSettings> = growthRepository.observeReferralSettings()
        .catch { emit(ReferralSettings()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, ReferralSettings())

    val operationsSettings: StateFlow<OperationsSettings> = growthRepository.observeOperationsSettings()
        .catch { emit(OperationsSettings()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, OperationsSettings())

    val bannerAds: StateFlow<List<BannerAd>> = growthRepository.observeBannerAds()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val spinAndWinEnabled: StateFlow<Boolean> = growthRepository.observeSpinAndWinEnabled()
        .catch { emit(false) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val captainSpinAndWinEnabled: StateFlow<Boolean> = growthRepository.observeCaptainSpinAndWinEnabled()
        .catch { emit(false) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val adMobConfig: StateFlow<AdMobConfig?> = growthRepository.observeAdMobConfig()
        .catch { emit(AdMobConfig()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val adMobSettings: StateFlow<AdMobSettings?> = growthRepository.observeAdMobSettings()
        .catch { emit(AdMobSettings()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val featureConfig: StateFlow<SawariFeatureConfig> = extensionRepository.observeFeatureConfig()
        .catch { emit(SawariFeatureConfig()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, SawariFeatureConfig())

    val demoLoginSettings: StateFlow<DemoLoginSettings> = extensionRepository.observeDemoLoginSettings()
        .catch { emit(DemoLoginSettings()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, DemoLoginSettings())

    @OptIn(ExperimentalCoroutinesApi::class)
    val userScheduledRides: StateFlow<List<ScheduledRideBooking>> = _activeUserPhone.flatMapLatest { phone ->
        if (phone.isNullOrBlank()) flowOf(emptyList())
        else extensionRepository.observeUserScheduledRides(phone).catch { emit(emptyList()) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val userParcels: StateFlow<List<ParcelDeliveryOrder>> = _activeUserPhone.flatMapLatest { phone ->
        if (phone.isNullOrBlank()) flowOf(emptyList())
        else extensionRepository.observeUserParcels(phone).catch { emit(emptyList()) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val userRentalOutstation: StateFlow<List<RentalOutstationBooking>> = _activeUserPhone.flatMapLatest { phone ->
        if (phone.isNullOrBlank()) flowOf(emptyList())
        else extensionRepository.observeUserRentalOutstation(phone).catch { emit(emptyList()) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    private val captainScheduledStream = _activeCaptainPhone.flatMapLatest { phone ->
        if (phone.isNullOrBlank()) flowOf(true to emptyList<ScheduledRideBooking>())
        else extensionRepository.observeCaptainScheduledRides(phone)
            .map { true to it }
            .catch { emit(true to emptyList()) }
            .onStart { emit(false to emptyList()) }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, false to emptyList())

    val captainScheduledRides: StateFlow<List<ScheduledRideBooking>> = combine(
        captainScheduledStream,
        currentCaptainState
    ) { (_, rides), capState ->
        val cap = (capState as? UiState.Success)?.data ?: return@combine emptyList()
        Sawari.com.model.filterVisibleScheduledRidesForCaptain(rides, cap)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    private val captainParcelsStream = _activeCaptainPhone.flatMapLatest { phone ->
        if (phone.isNullOrBlank()) flowOf(true to emptyList<ParcelDeliveryOrder>())
        else extensionRepository.observeCaptainParcels(phone)
            .map { true to it }
            .catch { emit(true to emptyList()) }
            .onStart { emit(false to emptyList()) }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, false to emptyList())

    val captainParcels: StateFlow<List<ParcelDeliveryOrder>> = combine(
        captainParcelsStream,
        currentCaptainState
    ) { (_, parcels), capState ->
        val cap = (capState as? UiState.Success)?.data ?: return@combine emptyList()
        Sawari.com.model.filterVisibleParcelsForCaptain(parcels, cap)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val captainParcelHistory: StateFlow<List<ParcelDeliveryOrder>> = _activeCaptainPhone.flatMapLatest { phone ->
        if (phone.isNullOrBlank()) flowOf(emptyList())
        else extensionRepository.observeCaptainParcelHistory(phone).catch { emit(emptyList()) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _completedParcelSettlement = MutableStateFlow<ParcelDeliveryCompletionResult?>(null)
    val completedParcelSettlement: StateFlow<ParcelDeliveryCompletionResult?> = _completedParcelSettlement.asStateFlow()

    fun dismissCompletedParcelSettlement() {
        _completedParcelSettlement.value = null
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val captainRentalsStream = _activeCaptainPhone.flatMapLatest { phone ->
        if (phone.isNullOrBlank()) flowOf(true to emptyList<RentalOutstationBooking>())
        else extensionRepository.observeCaptainRentalOutstation(phone)
            .map { true to it }
            .catch { emit(true to emptyList()) }
            .onStart { emit(false to emptyList()) }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, false to emptyList())

    val captainRentalOutstation: StateFlow<List<RentalOutstationBooking>> = combine(
        captainRentalsStream,
        currentCaptainState
    ) { (_, bookings), capState ->
        val cap = (capState as? UiState.Success)?.data ?: return@combine emptyList()
        Sawari.com.model.filterVisibleRentalsForCaptain(bookings, cap)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val captainOrdersHydrated: StateFlow<Boolean> = combine(
        captainRidesStream,
        captainParcelsStream,
        captainScheduledStream,
        captainRentalsStream
    ) { rides, parcels, scheduled, rentals ->
        rides.first && parcels.first && scheduled.first && rentals.first
    }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val _captainBatteryState = MutableStateFlow(CaptainBatteryState())
    val captainBatteryState: StateFlow<CaptainBatteryState> = _captainBatteryState.asStateFlow()

    val captainActiveOrderLock: StateFlow<CaptainActiveOrderLock?> = combine(
        currentCaptainState,
        captainRides,
        captainParcels,
        captainScheduledRides,
        captainRentalOutstation
    ) { capState, rides, parcels, scheduled, rentals ->
        val capUid = (capState as? UiState.Success)?.data?.userId.orEmpty()
        resolveCaptainActiveOrderLock(
            captainUid = capUid,
            rides = rides,
            parcels = parcels,
            scheduledRides = scheduled,
            rentals = rentals
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val captainDailyGoalInr: StateFlow<Long?> = _activeCaptainPhone.flatMapLatest { phone ->
        if (phone.isNullOrBlank()) flowOf(null)
        else extensionRepository.observeCaptainDailyGoalInr(phone).catch { emit(null) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    private val _activeUserTab = MutableStateFlow(UserMainTab.HOME)
    val activeUserTab: StateFlow<UserMainTab> = _activeUserTab.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val userWalletTransactions: StateFlow<List<UserWalletTransaction>> = _activeUserPhone.flatMapLatest { phone ->
        if (phone.isNullOrBlank()) flowOf(emptyList())
        else repository.observeUserWalletTransactions(phone).catch { err ->
            handleStreamError<List<UserWalletTransaction>>(err, "Failed to load wallet history")
            emit(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val userWalletTopUpRequests: StateFlow<List<Sawari.com.model.UserWalletTopUpRequest>> = _activeUserPhone.flatMapLatest { phone ->
        if (phone.isNullOrBlank()) flowOf(emptyList())
        else growthRepository.observeUserWalletTopUpRequests(phone).catch {
            emit(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val userSpinState: StateFlow<UserSpinState> = _activeUserPhone.flatMapLatest { phone ->
        if (phone.isNullOrBlank()) flowOf(UserSpinState())
        else repository.observeUserSpinState(phone).catch {
            emit(UserSpinState())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UserSpinState())

    @OptIn(ExperimentalCoroutinesApi::class)
    val captainSpinState: StateFlow<UserSpinState> = _activeCaptainPhone.flatMapLatest { phone ->
        if (phone.isNullOrBlank()) flowOf(UserSpinState())
        else repository.observeCaptainSpinState(phone).catch {
            emit(UserSpinState())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UserSpinState())

    private val _activeCaptainTab = MutableStateFlow(CaptainMainTab.HOME)
    val activeCaptainTab: StateFlow<CaptainMainTab> = _activeCaptainTab.asStateFlow()

    private val _captainServiceOrdersInitialTab = MutableStateFlow(0)
    val captainServiceOrdersInitialTab: StateFlow<Int> = _captainServiceOrdersInitialTab.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val userNotifications: StateFlow<List<UserNotificationItem>> = _activeUserPhone.flatMapLatest { phone ->
        if (phone.isNullOrBlank()) flowOf(emptyList())
        else repository.observeUserNotifications(phone).catch {
            emit(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val captainNotifications: StateFlow<List<UserNotificationItem>> = _activeCaptainPhone.flatMapLatest { phone ->
        if (phone.isNullOrBlank()) flowOf(emptyList())
        else repository.observeCaptainNotifications(phone).catch {
            emit(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val userFavorites: StateFlow<List<FavoriteLocation>> = _activeUserPhone.flatMapLatest { phone ->
        if (phone.isNullOrBlank()) flowOf(emptyList())
        else growthRepository.observeUserFavorites(phone).catch { emit(emptyList()) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val userReferrals: StateFlow<List<ReferralRecord>> = _activeUserPhone.flatMapLatest { phone ->
        if (phone.isNullOrBlank()) flowOf(emptyList())
        else repository.observeUserReferrals(phone)
            .onEach { records ->
                if (records.any { it.isExpiredPending() }) {
                    viewModelScope.launch {
                        repository.expireStalePendingReferrals("users", phone, records)
                    }
                }
            }
            .catch { emit(emptyList()) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val captainReferrals: StateFlow<List<ReferralRecord>> = _activeCaptainPhone.flatMapLatest { phone ->
        if (phone.isNullOrBlank()) flowOf(emptyList())
        else repository.observeCaptainReferrals(phone)
            .onEach { records ->
                if (records.any { it.isExpiredPending() }) {
                    viewModelScope.launch {
                        repository.expireStalePendingReferrals("captains", phone, records)
                    }
                }
            }
            .catch { emit(emptyList()) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    fun applyUserReferralCode(rawCode: String, onSuccess: () -> Unit = {}) {
        val uid = _activeUserPhone.value ?: _verifiedUser.value?.userId
        if (uid.isNullOrBlank()) {
            showMessage("Please log in to apply a referral code.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.applyUserReferralCode(uid, rawCode)
            _isBusy.value = false
            res.onSuccess { referrerPhone ->
                showMessage("Referral code $referrerPhone linked! Complete your 1st ride to unlock your friend's reward.")
                onSuccess()
            }.onFailure {
                showMessage(it.localizedMessage ?: "Failed to apply referral code")
            }
        }
    }

    fun saveUserFavoriteLocation(
        label: String,
        address: String,
        lat: Double,
        lng: Double,
        tag: String = FAV_TAG_OTHER
    ) {
        val uid = _activeUserPhone.value ?: _verifiedUser.value?.userId
        if (uid.isNullOrBlank()) {
            showMessage("Please log in to save favorite places.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = growthRepository.saveUserFavoriteLocation(uid, label, address, lat, lng, tag)
            _isBusy.value = false
            res.onSuccess { saved ->
                showMessage("Saved '${saved.label}' to Favorites!")
            }.onFailure {
                showMessage(it.localizedMessage ?: "Failed to save favorite place")
            }
        }
    }

    fun deleteUserFavoriteLocation(favoriteId: String) {
        val uid = _activeUserPhone.value ?: _verifiedUser.value?.userId
        if (uid.isNullOrBlank() || favoriteId.isBlank()) return
        viewModelScope.launch {
            val res = growthRepository.deleteUserFavoriteLocation(uid, favoriteId)
            res.onSuccess {
                showMessage("Removed from Favorites.")
            }.onFailure {
                showMessage(it.localizedMessage ?: "Could not remove favorite")
            }
        }
    }

    fun selectFavoriteLocation(favorite: FavoriteLocation) {
        selectSearchLocation(
            BijnorLocation(
                displayName = "${favorite.label} • ${favorite.address}",
                lat = favorite.lat,
                lng = favorite.lng
            )
        )
    }

    private val _useWalletForBooking = MutableStateFlow(false)
    val useWalletForBooking: StateFlow<Boolean> = _useWalletForBooking.asStateFlow()

    private val _bookingExtraTipInr = MutableStateFlow(0L)
    val bookingExtraTipInr: StateFlow<Long> = _bookingExtraTipInr.asStateFlow()

    fun setBookingExtraTipInr(amount: Long) {
        _bookingExtraTipInr.value = clampPassengerTipInr(amount)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeUserRideMessages: StateFlow<List<RideChatMessage>> = userRides
        .map { rides ->
            rides.firstOrNull { it.isRideInProgress() }?.id.orEmpty()
        }
        .flatMapLatest { rideId ->
            if (rideId.isBlank()) flowOf(emptyList())
            else growthRepository.observeRideMessages(rideId).catch { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeCaptainRideMessages: StateFlow<List<RideChatMessage>> = captainRides
        .map { rides ->
            rides.firstOrNull { it.isRideInProgress() }?.id.orEmpty()
        }
        .flatMapLatest { rideId ->
            if (rideId.isBlank()) flowOf(emptyList())
            else growthRepository.observeRideMessages(rideId).catch { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // ---- HELP & SUPPORT COMPLAINTS & DUAL CHAT ----

    @OptIn(ExperimentalCoroutinesApi::class)
    val userComplaints: StateFlow<List<SupportComplaint>> = _activeUserPhone.flatMapLatest { phone ->
        if (phone.isNullOrBlank()) flowOf(emptyList())
        else supportRepository.observeUserComplaints(phone).catch { emit(emptyList()) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val captainComplaints: StateFlow<List<SupportComplaint>> = _activeCaptainPhone.flatMapLatest { phone ->
        if (phone.isNullOrBlank()) flowOf(emptyList())
        else supportRepository.observeCaptainComplaints(phone).catch { emit(emptyList()) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _activeSupportTicketId = MutableStateFlow<String?>(null)
    val activeSupportTicketId: StateFlow<String?> = _activeSupportTicketId.asStateFlow()

    private val _activeSupportChannel = MutableStateFlow("userChat")
    val activeSupportChannel: StateFlow<String> = _activeSupportChannel.asStateFlow()

    private val _preselectedComplaintRide = MutableStateFlow<SawariRide?>(null)
    val preselectedComplaintRide: StateFlow<SawariRide?> = _preselectedComplaintRide.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeSupportChatMessages: StateFlow<List<SupportChatMessage>> = combine(
        _activeSupportTicketId,
        _activeSupportChannel
    ) { id, ch -> id to ch }.flatMapLatest { (ticketId, channel) ->
        if (ticketId.isNullOrBlank()) flowOf(emptyList())
        else supportRepository.observeTicketChat(ticketId, channel).catch { emit(emptyList()) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private var trackedUserActiveRideId: String? = null
    private var trackedCaptainActiveRideId: String? = null
    private val notifiedCancelledRideIds = mutableSetOf<String>()
    private var enforcedInitialOfflineCaptainUid: String? = null
    private var lastAlertedDispatchId: String? = null
    private var userRidesBaselineSeededForUid: String? = null
    private val lastNotifiedUserRideStage = mutableMapOf<String, String>()
    private var userParcelsBaselineSeededForUid: String? = null
    private val lastNotifiedUserParcelStage = mutableMapOf<String, String>()
    private var lastObservedKycKey: String? = null
    private var lastObservedKycStatus: String? = null
    private var batteryReceiver: BroadcastReceiver? = null

    init {
        registerCaptainBatteryMonitor()

        // Seed default central Firebase remote config at appConfig/featureSettings if not present yet
        viewModelScope.launch {
            extensionRepository.ensureDefaultFeatureConfigInFirebase()
        }

        // Automatic 24-Hour Data Retention Sweeper:
        // Runs silently in background (throttled to once/hour per device) whenever a User/Captain session is active.
        viewModelScope.launch {
            combine(_activeUserPhone, _activeCaptainPhone) { u, c -> u to c }.collect { (userUid, capUid) ->
                if (!userUid.isNullOrBlank() || !capUid.isNullOrBlank()) {
                    triggerAuto24HourRetentionCleanupIfDue(userUid = userUid, captainUid = capUid)
                }
            }
        }

        // Auto-Logout Listener #1: Directly watches users/{uid} for the active session.
        // Handles BOTH:
        // 1. Admin account deletion (only after profile was previously loaded)
        // 2. Single-device enforcement: instant auto-logout when account logs in on another device.
        viewModelScope.launch {
            @OptIn(ExperimentalCoroutinesApi::class)
            _activeUserPhone.flatMapLatest { uid ->
                if (uid.isNullOrBlank()) {
                    flowOf(Triple("", false, null as String?))
                } else {
                    val deletionGuard = AccountDeletionGuard().apply { reset(uid) }
                    var legacyBound = false
                    repository.observeUser(uid)
                        .map { remote ->
                            val deletedAfterLoad = deletionGuard.onSnapshot(uid, remote != null)
                            if (remote != null && remote.trustedDeviceId.isBlank() && !legacyBound) {
                                legacyBound = true
                                launch {
                                    runCatching {
                                        repository.updateUserTrustedDevice(
                                            userId = uid,
                                            deviceId = resolveDeviceId(),
                                            deviceModel = DeviceTrustHelper.currentDeviceLabel()
                                        )
                                    }
                                }
                            }
                            Triple(uid, deletedAfterLoad, remote?.trustedDeviceId)
                        }
                        .catch { err ->
                            Log.w("SawariVM", "User session observer error for $uid", err)
                        }
                }
            }.collect { (watchedUid, deletedAfterLoad, remoteTrustedDeviceId) ->
                val isUserScreen = _currentRole.value.isAuthenticatedUserScreen()
                if (watchedUid.isNotBlank() &&
                    _activeUserPhone.value == watchedUid &&
                    isUserScreen
                ) {
                    if (deletedAfterLoad) {
                        forceLogoutDeletedUser()
                    } else if (DeviceTrustHelper.shouldForceLogoutForOtherDevice(
                            remoteTrustedDeviceId = remoteTrustedDeviceId,
                            currentDeviceId = resolveDeviceId()
                        )
                    ) {
                        forceLogoutOtherDeviceUser()
                    }
                }
            }
        }

        // Auto-Expiry Watcher: immediately expire Locked Welcome Bonus in Firebase once deadline passes
        viewModelScope.launch {
            currentUserState.collect { state ->
                val user = (state as? UiState.Success)?.data ?: return@collect
                if (user.isLockedBonusExpired()) {
                    repository.expireUserWelcomeBonusIfNeeded(user.userId)
                }
            }
        }

        // Auto-Logout Listener #2: Directly watches captains/{uid} for the active Captain session.
        // Handles BOTH:
        // 1. Admin account deletion (only after profile was previously loaded)
        // 2. Single-device enforcement: instant auto-logout when Captain logs in on another device.
        viewModelScope.launch {
            @OptIn(ExperimentalCoroutinesApi::class)
            _activeCaptainPhone.flatMapLatest { captainUid ->
                if (captainUid.isNullOrBlank()) {
                    flowOf(Triple("", false, null as String?))
                } else {
                    val deletionGuard = AccountDeletionGuard().apply { reset(captainUid) }
                    var legacyBound = false
                    repository.observeCaptain(captainUid)
                        .map { remote ->
                            val deletedAfterLoad = deletionGuard.onSnapshot(captainUid, remote != null)
                            if (remote != null && remote.trustedDeviceId.isBlank() && !legacyBound) {
                                legacyBound = true
                                launch {
                                    runCatching {
                                        repository.updateCaptainTrustedDevice(
                                            captainId = captainUid,
                                            deviceId = resolveDeviceId(),
                                            deviceModel = DeviceTrustHelper.currentDeviceLabel(),
                                            updateCaptainNode = true,
                                            updateKycNode = false
                                        )
                                    }
                                }
                            }
                            Triple(captainUid, deletedAfterLoad, remote?.trustedDeviceId)
                        }
                        .catch { err ->
                            Log.w("SawariVM", "Captain session observer error for $captainUid", err)
                        }
                }
            }.collect { (watchedUid, deletedAfterLoad, remoteTrustedDeviceId) ->
                val isApprovedCaptainScreen = _currentRole.value.isApprovedCaptainScreen()
                if (watchedUid.isNotBlank() &&
                    _activeCaptainPhone.value == watchedUid &&
                    isApprovedCaptainScreen
                ) {
                    if (deletedAfterLoad) {
                        forceLogoutDeletedCaptain()
                    } else if (DeviceTrustHelper.shouldForceLogoutForOtherDevice(
                            remoteTrustedDeviceId = remoteTrustedDeviceId,
                            currentDeviceId = resolveDeviceId()
                        )
                    ) {
                        forceLogoutOtherDeviceCaptain()
                    }
                }
            }
        }

        // Auto-Logout Listener #3: Watches kyc_requests/{uid} for pending/rejected Captain applicants
        // so single-device enforcement also logs out the old device on KYC/Status screens.
        viewModelScope.launch {
            @OptIn(ExperimentalCoroutinesApi::class)
            _activeCaptainPhone.flatMapLatest { captainUid ->
                if (captainUid.isNullOrBlank()) {
                    flowOf("" to (null as String?))
                } else {
                    repository.observeKycRequest(captainUid)
                        .map { remote -> captainUid to remote?.trustedDeviceId }
                        .catch { err ->
                            Log.w("SawariVM", "Captain KYC device observer error for $captainUid", err)
                        }
                }
            }.collect { (watchedUid, remoteTrustedDeviceId) ->
                if (watchedUid.isNotBlank() &&
                    _activeCaptainPhone.value == watchedUid &&
                    _currentRole.value.isPendingCaptainKycScreen() &&
                    DeviceTrustHelper.shouldForceLogoutForOtherDevice(
                        remoteTrustedDeviceId = remoteTrustedDeviceId,
                        currentDeviceId = resolveDeviceId()
                    )
                ) {
                    forceLogoutOtherDeviceCaptain()
                }
            }
        }

        // Immediately notify User when Captain cancels an accepted ride (and auto-reassigns)
        viewModelScope.launch {
            userRides.collect { rides ->
                val currentActive = rides.firstOrNull { it.isRideInProgress() }
                val prevId = trackedUserActiveRideId
                if (prevId != null && currentActive?.id != prevId) {
                    val cancelled = rides.firstOrNull {
                        it.id == prevId &&
                            it.status == RideStatus.CANCELLED.wireValue &&
                            it.cancelledBy.equals("CAPTAIN", ignoreCase = true)
                    }
                    if (cancelled != null && notifiedCancelledRideIds.add("user_${cancelled.id}")) {
                        val reason = cancelled.cancellationReason.ifBlank { "Captain unavailable" }
                        showMessage("Captain cancelled ($reason). Auto-searching for another nearby Captain...")
                    }
                }
                trackedUserActiveRideId = currentActive?.id
            }
        }

        // Immediately notify Captain when Passenger cancels an accepted ride
        viewModelScope.launch {
            captainRides.collect { rides ->
                val currentActive = rides.firstOrNull { it.isRideInProgress() }
                val prevId = trackedCaptainActiveRideId
                if (prevId != null && currentActive?.id != prevId) {
                    val cancelled = rides.firstOrNull {
                        it.id == prevId &&
                            it.status == RideStatus.CANCELLED.wireValue &&
                            it.cancelledBy.equals("USER", ignoreCase = true)
                    }
                    if (cancelled != null && notifiedCancelledRideIds.add("captain_${cancelled.id}")) {
                        stopIncomingRideAlert()
                        val reason = cancelled.cancellationReason.ifBlank { "Plan changed" }
                        showMessage("Ride cancelled by Passenger: $reason")
                        appContext?.let { ctx ->
                            SawariNotificationHelper.showGeneralNotification(
                                context = ctx,
                                title = "Ride Cancelled by Passenger",
                                body = "${cancelled.passengerName.ifBlank { "Passenger" }} cancelled the ride: $reason",
                                notificationKey = "cap_cancel_${cancelled.id}"
                            )
                        }
                    }
                }
                trackedCaptainActiveRideId = currentActive?.id
            }
        }

        // FCM Token Sync #1: Persist token on app launch for any previously saved session
        syncFcmTokenOnLaunch()

        // FCM Token Sync #2: Persist token whenever a Passenger signs in
        viewModelScope.launch {
            _activeUserPhone.collect { uid ->
                if (!uid.isNullOrBlank()) {
                    syncFcmTokenForUser(uid)
                }
            }
        }

        // FCM Token Sync #3: Persist token whenever a Captain signs in & load seen-challenge marker
        viewModelScope.launch {
            _activeCaptainPhone.collect { uid ->
                if (!uid.isNullOrBlank()) {
                    syncFcmTokenForCaptain(uid)
                    _lastSeenChallengeTimestamp.value =
                        sessionPrefs?.getLong("${PREF_SEEN_CHALLENGE_TS_PREFIX}$uid", 0L) ?: 0L
                } else {
                    _lastSeenChallengeTimestamp.value = 0L
                }
            }
        }

        // Real-Time Captain Challenge Alert (fires notification & bell badge when Admin publishes new challenge)
        viewModelScope.launch {
            allRideChallenges.collect { challenges ->
                val activeList = challenges.filter { it.isActive }
                if (!challengeBaselineSeeded) {
                    challengeBaselineSeeded = true
                    notifiedChallengeIds.addAll(activeList.map { it.id })
                    return@collect
                }
                val capUid = _activeCaptainPhone.value
                if (capUid.isNullOrBlank()) return@collect
                val ctx = appContext ?: return@collect
                activeList.forEach { chal ->
                    if (notifiedChallengeIds.add(chal.id)) {
                        SawariNotificationHelper.showGeneralNotification(
                            context = ctx,
                            title = "New Challenge: ${chal.title}",
                            body = "Complete ${chal.targetRides} rides in ${chal.durationHours}h to win a ${chal.rewardHours}h Free Duty Pass! Tap All Challenges to join.",
                            notificationKey = "challenge_${chal.id}"
                        )
                    }
                }
            }
        }

        // Persistent Login Session via FirebaseAuth.AuthStateListener
        val listener = FirebaseAuth.AuthStateListener { auth ->
            if (!initialSessionRestoreStarted) {
                initialSessionRestoreStarted = true
                restorePersistentLoginSession(auth)
            }
        }
        authStateListener = listener
        runCatching { firebaseAuth.addAuthStateListener(listener) }
            .onFailure {
                _isRestoringSession.value = false
            }

        // Real-Time Passenger Push Notifications (Accepted, Captain Arrived, Started, Completed, Cancelled)
        viewModelScope.launch {
            userRides.collect { rides ->
                val activeUid = _activeUserPhone.value.orEmpty()
                if (activeUid.isBlank()) {
                    userRidesBaselineSeededForUid = null
                    lastNotifiedUserRideStage.clear()
                    return@collect
                }
                if (userRidesBaselineSeededForUid != activeUid) {
                    userRidesBaselineSeededForUid = activeUid
                    lastNotifiedUserRideStage.clear()
                    rides.forEach { ride ->
                        lastNotifiedUserRideStage[ride.id] = computeRideNotificationStage(ride)
                    }
                    return@collect
                }

                val ctx = appContext ?: return@collect
                rides.forEach { ride ->
                    val newStage = computeRideNotificationStage(ride)
                    val prevStage = lastNotifiedUserRideStage[ride.id]
                    if (prevStage != newStage) {
                        lastNotifiedUserRideStage[ride.id] = newStage
                        when (newStage) {
                            "ACCEPTED" -> {
                                val otpMsg = if (ride.rideOtp.length == 4) {
                                    formatRideOtpNotificationBody(ride.rideOtp)
                                } else {
                                    "${VehicleType.fromRaw(ride.vehicleType).displayName} is heading to your pickup."
                                }
                                SawariNotificationHelper.showHighPriorityOtpNotification(
                                    context = ctx,
                                    title = RIDE_OTP_NOTIFICATION_TITLE,
                                    body = otpMsg,
                                    notificationKey = "user_otp_${ride.id}_ACCEPTED"
                                )
                            }
                            "ARRIVED" -> {
                                val arrivedOtpMsg = if (ride.rideOtp.length == 4) {
                                    "${ride.captainName.ifBlank { "Captain" }} pickup par pahunch gaye hain. ${formatRideOtpNotificationBody(ride.rideOtp)}"
                                } else {
                                    "${ride.captainName.ifBlank { "Your Captain" }} has arrived at your pickup point."
                                }
                                SawariNotificationHelper.showHighPriorityOtpNotification(
                                    context = ctx,
                                    title = RIDE_OTP_NOTIFICATION_TITLE,
                                    body = arrivedOtpMsg,
                                    notificationKey = "user_otp_${ride.id}_ARRIVED"
                                )
                            }
                            "ONGOING" -> SawariNotificationHelper.showGeneralNotification(
                                context = ctx,
                                title = "Your Sawari Ride Has Started",
                                body = "Heading toward ${ride.dropAddress}. Total fare: ₹${ride.fareInr}.",
                                notificationKey = "user_${ride.id}_ONGOING"
                            )
                            "COMPLETED" -> SawariNotificationHelper.showGeneralNotification(
                                context = ctx,
                                title = "Ride Completed",
                                body = "You arrived at ${ride.dropAddress}. Final fare: ₹${ride.fareInr}. Thank you for riding with Sawari!",
                                notificationKey = "user_${ride.id}_COMPLETED"
                            )
                            "CANCELLED" -> {
                                val cancelBody = if (ride.cancelledBy.equals("CAPTAIN", ignoreCase = true)) {
                                    "Captain cancelled (${ride.cancellationReason.ifBlank { "Unavailable" }}). Searching for another nearby Captain."
                                } else {
                                    "Your ride was cancelled (${ride.cancellationReason.ifBlank { "Cancelled" }})."
                                }
                                SawariNotificationHelper.showGeneralNotification(
                                    context = ctx,
                                    title = "Ride Cancelled",
                                    body = cancelBody,
                                    notificationKey = "user_${ride.id}_CANCELLED"
                                )
                            }
                        }
                    }
                }
            }
        }

        // Real-Time Passenger Parcel OTP Push Notifications (Accepted, Picked Up, Delivered, Cancelled)
        viewModelScope.launch {
            userParcels.collect { parcels ->
                val activeUid = _activeUserPhone.value.orEmpty()
                if (activeUid.isBlank()) {
                    userParcelsBaselineSeededForUid = null
                    lastNotifiedUserParcelStage.clear()
                    return@collect
                }
                if (userParcelsBaselineSeededForUid != activeUid) {
                    userParcelsBaselineSeededForUid = activeUid
                    lastNotifiedUserParcelStage.clear()
                    parcels.forEach { parcel ->
                        lastNotifiedUserParcelStage[parcel.id] = computeParcelNotificationStage(parcel)
                    }
                    return@collect
                }

                val ctx = appContext ?: return@collect
                parcels.forEach { parcel ->
                    val newStage = computeParcelNotificationStage(parcel)
                    val prevStage = lastNotifiedUserParcelStage[parcel.id]
                    if (prevStage != newStage) {
                        lastNotifiedUserParcelStage[parcel.id] = newStage
                        when (parcel.status) {
                            ServiceBookingStatus.ACCEPTED.wireValue -> {
                                if (parcel.deliveryOtp.length == 4) {
                                    SawariNotificationHelper.showHighPriorityOtpNotification(
                                        context = ctx,
                                        title = PARCEL_OTP_NOTIFICATION_TITLE,
                                        body = formatParcelOtpNotificationBody(parcel.deliveryOtp),
                                        notificationKey = "user_parcel_otp_${parcel.id}_ACCEPTED"
                                    )
                                }
                            }
                            ServiceBookingStatus.PICKED_UP.wireValue -> {
                                SawariNotificationHelper.showGeneralNotification(
                                    context = ctx,
                                    title = "Parcel Picked Up • In Progress",
                                    body = "${parcel.captainName.ifBlank { "Captain" }} ne OTP verify karke aapka parcel pickup kar liya hai.",
                                    notificationKey = "user_parcel_${parcel.id}_PICKED_UP"
                                )
                            }
                            ServiceBookingStatus.DELIVERED.wireValue,
                            ServiceBookingStatus.COMPLETED.wireValue -> {
                                SawariNotificationHelper.showGeneralNotification(
                                    context = ctx,
                                    title = "Parcel Delivered!",
                                    body = "Aapka parcel ${parcel.dropAddress} par safely deliver ho gaya hai.",
                                    notificationKey = "user_parcel_${parcel.id}_DELIVERED"
                                )
                            }
                            ServiceBookingStatus.CANCELLED.wireValue -> {
                                SawariNotificationHelper.showGeneralNotification(
                                    context = ctx,
                                    title = "Parcel Cancelled",
                                    body = "Aapki parcel booking cancel kar di gayi hai.",
                                    notificationKey = "user_parcel_${parcel.id}_CANCELLED"
                                )
                            }
                        }
                    }
                }
            }
        }

        // Real-Time Captain KYC Status Notifications (Approved / Rejected)
        viewModelScope.launch {
            currentKycState.collect { state ->
                val kyc = (state as? UiState.Success)?.data ?: return@collect
                val key = kyc.captainId.ifBlank { kyc.userId }
                if (key.isBlank()) return@collect
                if (lastObservedKycKey != key) {
                    lastObservedKycKey = key
                    lastObservedKycStatus = kyc.status
                    return@collect
                }
                if (lastObservedKycStatus != kyc.status) {
                    lastObservedKycStatus = kyc.status
                    val ctx = appContext ?: return@collect
                    when (kyc.status) {
                        KycStatus.APPROVED.wireValue -> SawariNotificationHelper.showGeneralNotification(
                            context = ctx,
                            title = "Captain KYC Approved!",
                            body = "Welcome ${kyc.name}! Your KYC is verified. Go ON DUTY anytime, or buy a Duty Pass for 0% commission (Platform Fee only).",
                            notificationKey = "kyc_approved_$key"
                        )
                        KycStatus.REJECTED.wireValue -> SawariNotificationHelper.showGeneralNotification(
                            context = ctx,
                            title = "Captain KYC Rejected",
                            body = "Reason: ${kyc.rejectionReason.ifBlank { "Please review and re-upload clear documents." }}",
                            notificationKey = "kyc_rejected_$key"
                        )
                    }
                }
            }
        }

        // Real-Time Captain Loud Incoming Ride & Parcel Alert + Full-Screen Pop-up Orchestrator
        viewModelScope.launch {
            combine(
                currentCaptainState,
                openDispatchRequests,
                captainActiveOrderLock,
                captainParcels,
                captainBatteryState
            ) { captainState, requests, activeLock, parcels, batteryState ->
                val captain = (captainState as? UiState.Success)?.data
                IncomingAlertMonitorState(captain, requests, activeLock, parcels, batteryState)
            }.collect { (captain, requests, activeLock, parcels, batteryState) ->
                val activeCaptain = captain?.takeIf {
                    it.onlineActive &&
                        !it.isEffectivelySuspended &&
                        activeLock == null &&
                        batteryState.canReceiveNewOrders
                }

                val eligibleDispatch = if (activeCaptain != null) {
                    requests.firstOrNull { req ->
                        req.vehicleType == activeCaptain.vehicleType &&
                            !req.rejectedBy.contains(activeCaptain.userId) &&
                            req.claimedBy.isBlank()
                    }
                } else {
                    null
                }

                val eligibleParcel = if (activeCaptain != null && eligibleDispatch == null) {
                    Sawari.com.model.filterIncomingParcelsForCaptain(parcels, activeCaptain).firstOrNull()
                } else {
                    null
                }

                if (eligibleDispatch != null) {
                    if (lastAlertedDispatchId != eligibleDispatch.id) {
                        lastAlertedDispatchId = eligibleDispatch.id
                        appContext?.let { ctx ->
                            val cleanPickup = BijnorGeoFence.sanitizeLocationLabel(
                                rawLabel = eligibleDispatch.pickupAddress,
                                lat = eligibleDispatch.pickupLat,
                                lng = eligibleDispatch.pickupLng,
                                isPickup = true
                            )
                            val cleanDrop = BijnorGeoFence.sanitizeLocationLabel(
                                rawLabel = eligibleDispatch.dropAddress,
                                lat = eligibleDispatch.dropLat,
                                lng = eligibleDispatch.dropLng,
                                isPickup = false
                            )
                            RideAlertSoundController.startAlert(ctx, eligibleDispatch.id)
                            SawariNotificationHelper.showIncomingRideFullScreenNotification(
                                context = ctx,
                                request = eligibleDispatch,
                                cleanPickup = cleanPickup,
                                cleanDrop = cleanDrop
                            )
                        }
                    }
                } else if (eligibleParcel != null) {
                    val parcelAlertKey = "parcel_${eligibleParcel.id}"
                    if (lastAlertedDispatchId != parcelAlertKey) {
                        lastAlertedDispatchId = parcelAlertKey
                        appContext?.let { ctx ->
                            RideAlertSoundController.startAlert(ctx, parcelAlertKey)
                            SawariNotificationHelper.showGeneralNotification(
                                context = ctx,
                                title = "New Parcel Request • ₹${eligibleParcel.fareInr}",
                                body = "${eligibleParcel.effectiveVehicleDisplayName} • ${eligibleParcel.effectiveWeightLabel} • ${eligibleParcel.pickupAddress} → ${eligibleParcel.dropAddress}",
                                notificationKey = parcelAlertKey
                            )
                        }
                    }
                } else if (lastAlertedDispatchId != null || RideAlertSoundController.currentDispatchId() != null) {
                    lastAlertedDispatchId = null
                    stopIncomingRideAlert()
                }
            }
        }
    }

    private data class IncomingAlertMonitorState(
        val captain: SawariCaptain?,
        val requests: List<DispatchRequest>,
        val activeLock: CaptainActiveOrderLock?,
        val parcels: List<ParcelDeliveryOrder>,
        val batteryState: CaptainBatteryState
    )

    private fun registerCaptainBatteryMonitor() {
        val ctx = appContext ?: return
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                updateBatteryStateFromIntent(intent)
            }
        }
        batteryReceiver = receiver
        val initialSticky = runCatching {
            ContextCompat.registerReceiver(
                ctx,
                receiver,
                IntentFilter(Intent.ACTION_BATTERY_CHANGED),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
        }.getOrNull()
        updateBatteryStateFromIntent(initialSticky)
    }

    private fun updateBatteryStateFromIntent(intent: Intent?) {
        if (intent == null) return
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val pct = if (level >= 0 && scale > 0) ((level * 100) / scale).coerceIn(0, 100) else 100
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        _captainBatteryState.value = CaptainBatteryState(levelPercent = pct, isCharging = charging)
    }

    /**
     * Returns an error message if the Captain is blocked from accepting a NEW order
     * (either already has an uncompleted active order, or battery is below 15% and unplugged).
     */
    private fun checkCaptainCanAcceptNewOrder(): String? {
        if (!requireLiveInternetOrWarn("Accepting orders")) {
            return "Live internet connection is required to accept orders."
        }
        val activeLock = captainActiveOrderLock.value
        if (activeLock != null) {
            return "Complete your active ${activeLock.kind.label} first before accepting another order."
        }
        val battery = _captainBatteryState.value
        if (!battery.canReceiveNewOrders) {
            return "Low battery (${battery.levelPercent}%). Please charge to $MIN_CAPTAIN_BATTERY_PERCENT_FOR_ORDERS%+ or plug in a charger to accept new orders."
        }
        return null
    }

    /**
     * Anti-fraud defense-in-depth gate: blocks critical booking, OTP, ride/parcel completion,
     * and payment actions if live validated internet is lost mid-interaction.
     */
    private fun requireLiveInternetOrWarn(actionName: String = "This action"): Boolean {
        val ctx = appContext ?: return true
        if (SawariNetworkMonitor.isOnline(ctx)) return true
        val isHindi = _appLanguage.value == SawariLanguage.HINDI
        showMessage(
            if (isHindi) "इंटरनेट बंद है! यह प्रक्रिया बिना लाइव इंटरनेट के नहीं हो सकती।"
            else "$actionName requires a live internet connection. Please turn on Mobile Data or Wi-Fi."
        )
        return false
    }

    private fun computeRideNotificationStage(ride: SawariRide): String {
        return when (ride.status) {
            RideStatus.ACCEPTED.wireValue -> if (ride.arrivedAtPickupAt > 0L) "ARRIVED" else "ACCEPTED"
            RideStatus.ONGOING.wireValue -> "ONGOING"
            RideStatus.COMPLETED.wireValue -> "COMPLETED"
            RideStatus.CANCELLED.wireValue -> "CANCELLED"
            else -> ride.status.uppercase()
        }
    }

    private fun computeParcelNotificationStage(parcel: ParcelDeliveryOrder): String {
        return "${parcel.status.uppercase()}:${parcel.deliveryOtp.trim()}"
    }

    fun stopIncomingRideAlert() {
        lastAlertedDispatchId = null
        RideAlertSoundController.stopAlert(appContext)
        appContext?.let { SawariNotificationHelper.cancelIncomingRideNotification(it) }
    }

    private fun syncFcmTokenOnLaunch() {
        val ctx = appContext ?: return
        runCatching {
            FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
                if (!token.isNullOrBlank()) {
                    SawariFirebaseMessagingService.persistTokenToActiveSessions(ctx, token)
                }
            }
        }
    }

    private fun syncFcmTokenForUser(uid: String) {
        if (uid.isBlank() || appContext == null) return
        runCatching {
            FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
                if (!token.isNullOrBlank()) {
                    viewModelScope.launch {
                        repository.saveUserFcmToken(uid, token)
                    }
                }
            }
        }
    }

    private fun syncFcmTokenForCaptain(uid: String) {
        if (uid.isBlank() || appContext == null) return
        runCatching {
            FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
                if (!token.isNullOrBlank()) {
                    viewModelScope.launch {
                        repository.saveCaptainFcmToken(uid, token)
                    }
                }
            }
        }
    }

    /**
     * Handles Accept/Reject intents forwarded from [IncomingRideAlertActivity] or the high-priority
     * incoming ride notification actions. Always stops alert sound & vibration immediately.
     */
    fun handleIncomingRideAlertAction(action: String, dispatchId: String) {
        stopIncomingRideAlert()
        if (dispatchId.isBlank()) return

        val captain = (currentCaptainState.value as? UiState.Success)?.data
            ?: _verifiedCaptain.value
            ?: return

        when (action) {
            SawariNotificationHelper.ACTION_ACCEPT_RIDE -> {
                _currentRole.value = AppRole.CAPTAIN_DASHBOARD
                val matchingReq = openDispatchRequests.value.firstOrNull { it.id == dispatchId }
                if (matchingReq != null) {
                    acceptIncomingDispatch(matchingReq, captain)
                } else {
                    showMessage("Ride request expired or was already accepted.")
                }
            }
            SawariNotificationHelper.ACTION_REJECT_RIDE -> {
                rejectIncomingDispatch(dispatchId, captain.userId)
            }
        }
    }

    private fun restorePersistentLoginSession(auth: FirebaseAuth) {
        val prefs = sessionPrefs
        val target = resolvePersistentSessionTarget(
            firebaseUserPhone = auth.currentUser?.phoneNumber,
            lastActiveRole = prefs?.getString(PREF_LAST_ACTIVE_ROLE, null),
            savedUserUid = prefs?.getString(PREF_ACTIVE_USER_UID, null),
            savedCaptainUid = prefs?.getString(PREF_ACTIVE_CAPTAIN_UID, null),
            isDirectLoginSession = prefs?.getBoolean(PREF_IS_DIRECT_LOGIN_SESSION, false) ?: false
        )
        if (target is PersistentSessionTarget.None) {
            _isRestoringSession.value = false
            return
        }
        val deviceId = resolveDeviceId()
        val deviceModel = DeviceTrustHelper.currentDeviceLabel()
        viewModelScope.launch {
            try {
                when (target) {
                    is PersistentSessionTarget.User -> {
                        val res = repository.loginUserByPhone(target.uid)
                        res.onSuccess { user ->
                            val resolvedUid = user.userId.ifBlank { target.uid }
                            if (user.trustedDeviceId.isBlank()) {
                                runCatching {
                                    repository.updateUserTrustedDevice(resolvedUid, deviceId, deviceModel)
                                }
                            } else if (DeviceTrustHelper.evaluateDeviceLoginPolicy(user.trustedDeviceId, deviceId) ==
                                DeviceLoginDecision.REQUIRE_OTP_VERIFICATION
                            ) {
                                runCatching { firebaseAuth.signOut() }
                                clearUserSessionUid()
                                _verifiedUser.value = null
                                _activeUserPhone.value = null
                                _userAuthMode.value = AuthMode.LOGIN
                                _currentRole.value = AppRole.USER_AUTH
                                showMessage("Logged in on another device. Please verify via OTP to log in here.")
                                return@onSuccess
                            }
                            _verifiedUser.value = user.copy(
                                id = resolvedUid,
                                userId = resolvedUid,
                                trustedDeviceId = user.trustedDeviceId.ifBlank { deviceId }
                            )
                            _activeUserPhone.value = resolvedUid
                            if (_currentRole.value == AppRole.LANDING) {
                                _currentRole.value = AppRole.USER_HOME
                            }
                        }.onFailure {
                            clearUserSessionUid()
                        }
                    }
                    is PersistentSessionTarget.Captain -> {
                        val lookupRes = repository.lookupCaptainByPhone(target.uid)
                        lookupRes.onSuccess { lookup ->
                            when (lookup) {
                                is CaptainLookupResult.Approved -> {
                                    val resolvedUid = lookup.captain.userId.ifBlank { target.uid }
                                    if (lookup.captain.trustedDeviceId.isBlank()) {
                                        runCatching {
                                            repository.updateCaptainTrustedDevice(
                                                captainId = resolvedUid,
                                                deviceId = deviceId,
                                                deviceModel = deviceModel,
                                                updateCaptainNode = true,
                                                updateKycNode = false
                                            )
                                        }
                                    } else if (DeviceTrustHelper.evaluateDeviceLoginPolicy(lookup.captain.trustedDeviceId, deviceId) ==
                                        DeviceLoginDecision.REQUIRE_OTP_VERIFICATION
                                    ) {
                                        runCatching { firebaseAuth.signOut() }
                                        clearCaptainSessionUid()
                                        _verifiedCaptain.value = null
                                        _captainApplicantDraft.value = null
                                        _activeCaptainPhone.value = null
                                        _captainAuthMode.value = AuthMode.LOGIN
                                        _currentRole.value = AppRole.CAPTAIN_AUTH
                                        showMessage("Captain account logged in on another device. Please verify via OTP to log in here.")
                                        return@onSuccess
                                    }
                                    enforcedInitialOfflineCaptainUid = resolvedUid
                                    val cap = lookup.captain.copy(
                                        id = resolvedUid,
                                        userId = resolvedUid,
                                        trustedDeviceId = lookup.captain.trustedDeviceId.ifBlank { deviceId }
                                    )
                                    val initialCap = if (cap.onlineActive && !repository.hasCaptainActiveRideOnce(resolvedUid)) {
                                        repository.setCaptainOnlineState(
                                            captain = cap,
                                            goOnline = false,
                                            lat = cap.lat,
                                            lng = cap.lng,
                                            globalFreePassActive = false
                                        )
                                        cap.copy(onlineActive = false)
                                    } else {
                                        cap
                                    }
                                    _verifiedCaptain.value = initialCap
                                    _captainApplicantDraft.value = null
                                    _activeCaptainPhone.value = resolvedUid
                                    if (_currentRole.value == AppRole.LANDING) {
                                        _currentRole.value = AppRole.CAPTAIN_DASHBOARD
                                    }
                                }
                                is CaptainLookupResult.KycApplication -> {
                                    val resolvedUid = lookup.kyc.captainId.ifBlank { target.uid }
                                    if (lookup.kyc.trustedDeviceId.isBlank()) {
                                        runCatching {
                                            repository.updateCaptainTrustedDevice(
                                                captainId = resolvedUid,
                                                deviceId = deviceId,
                                                deviceModel = deviceModel,
                                                updateCaptainNode = false,
                                                updateKycNode = true
                                            )
                                        }
                                    } else if (DeviceTrustHelper.evaluateDeviceLoginPolicy(lookup.kyc.trustedDeviceId, deviceId) ==
                                        DeviceLoginDecision.REQUIRE_OTP_VERIFICATION
                                    ) {
                                        runCatching { firebaseAuth.signOut() }
                                        clearCaptainSessionUid()
                                        _verifiedCaptain.value = null
                                        _captainApplicantDraft.value = null
                                        _activeCaptainPhone.value = null
                                        _captainAuthMode.value = AuthMode.LOGIN
                                        _currentRole.value = AppRole.CAPTAIN_AUTH
                                        showMessage("Captain account logged in on another device. Please verify via OTP to log in here.")
                                        return@onSuccess
                                    }
                                    _verifiedCaptain.value = null
                                    _captainApplicantDraft.value = SawariCaptain(
                                        id = resolvedUid,
                                        userId = resolvedUid,
                                        name = lookup.kyc.name,
                                        phone = lookup.kyc.phone,
                                        vehicleType = lookup.kyc.vehicleType,
                                        vehicleSubType = lookup.kyc.vehicleSubType,
                                        vehicleNumber = lookup.kyc.vehicleNumber,
                                        panNumber = lookup.kyc.panNumber,
                                        chassisNumber = lookup.kyc.chassisNumber,
                                        kycStatus = lookup.kyc.status,
                                        rejectionReason = lookup.kyc.rejectionReason,
                                        selfieBase64 = lookup.kyc.selfieBase64,
                                        reKycRequired = lookup.kyc.reKycRequired,
                                        reKycStatus = lookup.kyc.reKycStatus,
                                        reKycRequestedDocs = lookup.kyc.reKycRequestedDocs,
                                        reKycReason = lookup.kyc.reKycReason,
                                        reKycRequestedAt = lookup.kyc.reKycRequestedAt,
                                        reKycSubmittedAt = lookup.kyc.reKycSubmittedAt,
                                        trustedDeviceId = lookup.kyc.trustedDeviceId.ifBlank { deviceId }
                                    )
                                    _activeCaptainPhone.value = resolvedUid
                                    if (_currentRole.value == AppRole.LANDING) {
                                        val isReKycOpen = lookup.kyc.reKycRequired ||
                                            lookup.kyc.reKycStatus.equals("requested", ignoreCase = true) ||
                                            KycStatus.fromRaw(lookup.kyc.status) == KycStatus.REJECTED
                                        _currentRole.value = if (isReKycOpen) AppRole.CAPTAIN_KYC_CENTER else AppRole.CAPTAIN_STATUS
                                    }
                                }
                                CaptainLookupResult.NotFound -> {
                                    clearCaptainSessionUid()
                                }
                            }
                        }
                    }
                    PersistentSessionTarget.None -> Unit
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("SawariSession", "Failed to restore persistent session", e)
            } finally {
                _isRestoringSession.value = false
            }
        }
    }

    private fun saveUserSessionUid(uid: String, isDirectLoginSession: Boolean) {
        sessionPrefs?.edit()
            ?.putString(PREF_ACTIVE_USER_UID, uid)
            ?.putString(PREF_LAST_ACTIVE_ROLE, "USER")
            ?.putBoolean(PREF_IS_DIRECT_LOGIN_SESSION, isDirectLoginSession)
            ?.apply()
    }

    private fun clearUserSessionUid() {
        sessionPrefs?.edit()
            ?.remove(PREF_ACTIVE_USER_UID)
            ?.remove(PREF_LAST_ACTIVE_ROLE)
            ?.putBoolean(PREF_IS_DIRECT_LOGIN_SESSION, false)
            ?.apply()
    }

    private fun saveCaptainSessionUid(uid: String, isDirectLoginSession: Boolean) {
        sessionPrefs?.edit()
            ?.putString(PREF_ACTIVE_CAPTAIN_UID, uid)
            ?.putString(PREF_LAST_ACTIVE_ROLE, "CAPTAIN")
            ?.putBoolean(PREF_IS_DIRECT_LOGIN_SESSION, isDirectLoginSession)
            ?.apply()
    }

    private fun clearCaptainSessionUid() {
        sessionPrefs?.edit()
            ?.remove(PREF_ACTIVE_CAPTAIN_UID)
            ?.remove(PREF_LAST_ACTIVE_ROLE)
            ?.putBoolean(PREF_IS_DIRECT_LOGIN_SESSION, false)
            ?.apply()
    }

    private fun forceLogoutDeletedUser() {
        forceLogoutUserWithMessage("Your account was removed by Admin. You have been logged out.")
    }

    private fun forceLogoutOtherDeviceUser() {
        forceLogoutUserWithMessage("You were automatically logged out because this account logged in on another device.")
    }

    private fun forceLogoutUserWithMessage(message: String) {
        runCatching { firebaseAuth.signOut() }
        clearUserSessionUid()
        _verifiedUser.value = null
        _activeUserPhone.value = null
        _activeSupportTicketId.value = null
        _preselectedComplaintRide.value = null
        clearPhoneAuthState()
        _userAuthMode.value = AuthMode.LOGIN
        _currentRole.value = AppRole.USER_AUTH
        showMessage(message)
    }

    private fun forceLogoutDeletedCaptain() {
        forceLogoutCaptainWithMessage("Your Captain account was removed by Admin. You have been logged out.")
    }

    private fun forceLogoutOtherDeviceCaptain() {
        forceLogoutCaptainWithMessage("You were automatically logged out because this Captain account logged in on another device.")
    }

    private fun forceLogoutCaptainWithMessage(message: String) {
        stopIncomingRideAlert()
        enforcedInitialOfflineCaptainUid = null
        runCatching { firebaseAuth.signOut() }
        clearCaptainSessionUid()
        _verifiedCaptain.value = null
        _captainApplicantDraft.value = null
        _activeCaptainPhone.value = null
        _activeSupportTicketId.value = null
        _preselectedComplaintRide.value = null
        clearPhoneAuthState()
        _captainAuthMode.value = AuthMode.LOGIN
        _currentRole.value = AppRole.CAPTAIN_AUTH
        showMessage(message)
    }

    private fun <T> handleStreamError(error: Throwable, fallback: String): UiState<T> {
        if (error is CancellationException) throw error
        Log.w("SawariVM", fallback, error)
        return UiState.Error(error.message ?: fallback)
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    private fun activeOrderNavigationBlockMessage(targetRole: AppRole): String? {
        val lock = captainActiveOrderLock.value ?: return null
        val allowedRole = if (lock.kind == CaptainActiveOrderKind.REGULAR_RIDE) {
            AppRole.CAPTAIN_DASHBOARD
        } else {
            AppRole.CAPTAIN_SERVICE_ORDERS
        }
        return if (targetRole == allowedRole) null
        else "Complete your active ${lock.kind.label} first — other screens & ride search are locked."
    }

    fun navigateTo(role: AppRole) {
        activeOrderNavigationBlockMessage(role)?.let { msg ->
            showMessage(msg)
            return
        }
        _currentRole.value = role
    }

    fun setUserAuthMode(mode: AuthMode) {
        _userAuthMode.value = mode
        clearPhoneAuthState()
    }

    fun setCaptainAuthMode(mode: AuthMode) {
        _captainAuthMode.value = mode
        clearPhoneAuthState()
    }

    fun openUserEntry(preferredMode: AuthMode = AuthMode.SIGNUP) {
        if (preferredMode == AuthMode.LOGIN && !_activeUserPhone.value.isNullOrBlank() && _verifiedUser.value != null) {
            _currentRole.value = AppRole.USER_HOME
            return
        }
        clearPhoneAuthState()
        _userAuthMode.value = preferredMode
        _currentRole.value = AppRole.USER_AUTH
    }

    fun openCaptainEntry(preferredMode: AuthMode = AuthMode.SIGNUP) {
        val lock = captainActiveOrderLock.value
        if (lock != null) {
            if (lock.kind == CaptainActiveOrderKind.REGULAR_RIDE) {
                _activeCaptainTab.value = CaptainMainTab.SEARCH_RIDE
                _currentRole.value = AppRole.CAPTAIN_DASHBOARD
            } else {
                _captainServiceOrdersInitialTab.value = lock.kind.serviceTabIndex ?: 1
                _currentRole.value = AppRole.CAPTAIN_SERVICE_ORDERS
            }
            return
        }
        if (preferredMode == AuthMode.LOGIN && !_activeCaptainPhone.value.isNullOrBlank() && _verifiedCaptain.value != null) {
            _currentRole.value = AppRole.CAPTAIN_DASHBOARD
            return
        }
        clearPhoneAuthState()
        _captainAuthMode.value = preferredMode
        _currentRole.value = AppRole.CAPTAIN_AUTH
    }

    fun openCaptainChallenges(initialTab: CaptainChallengesTab = CaptainChallengesTab.ALL) {
        activeOrderNavigationBlockMessage(AppRole.CAPTAIN_CHALLENGES)?.let { showMessage(it); return }
        _captainChallengesInitialTab.value = initialTab
        markChallengesSeen()
        _currentRole.value = AppRole.CAPTAIN_CHALLENGES
    }

    fun openCaptainAnalytics() {
        activeOrderNavigationBlockMessage(AppRole.CAPTAIN_ANALYTICS)?.let { showMessage(it); return }
        _currentRole.value = AppRole.CAPTAIN_ANALYTICS
    }

    fun openCaptainReferral() {
        activeOrderNavigationBlockMessage(AppRole.CAPTAIN_REFERRAL)?.let { showMessage(it); return }
        if (!referralSettings.value.captainReferralEnabled) {
            showMessage("Captain Refer & Earn is currently paused by Admin.")
            return
        }
        _currentRole.value = AppRole.CAPTAIN_REFERRAL
    }

    fun markChallengesSeen() {
        val capUid = _activeCaptainPhone.value ?: return
        val latestTs = allRideChallenges.value
            .filter { it.isActive }
            .maxOfOrNull { it.effectivePublishedAt }
            ?: System.currentTimeMillis()
        val effectiveSeen = maxOf(latestTs, System.currentTimeMillis())
        _lastSeenChallengeTimestamp.value = effectiveSeen
        sessionPrefs?.edit()?.putLong("${PREF_SEEN_CHALLENGE_TS_PREFIX}$capUid", effectiveSeen)?.apply()
    }

    fun captainAcceptChallenge(captainUid: String, challenge: RideChallenge) {
        if (captainUid.isBlank()) return
        val activeCaptain = (currentCaptainState.value as? UiState.Success<SawariCaptain?>)?.data ?: _verifiedCaptain.value
        val isOnline = activeCaptain?.onlineActive == true
        if (!canCaptainAcceptChallenge(isOnline)) {
            showMessage("You must be actively On-Duty to accept challenges. Switch On-Duty from your Captain Dashboard first.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = growthRepository.captainAcceptChallenge(captainUid, challenge)
            _isBusy.value = false
            res.onSuccess {
                markChallengesSeen()
                showMessage("Joined '${challenge.title}'! Complete ${challenge.targetRides} rides in ${challenge.durationHours}h.")
            }.onFailure {
                showMessage(it.localizedMessage ?: "Failed to join challenge")
            }
        }
    }

    fun retryActiveSession() {
        _sessionRetryTick.value += 1
    }

    fun logoutUserSession() {
        runCatching { firebaseAuth.signOut() }
        clearUserSessionUid()
        _verifiedUser.value = null
        _activeUserPhone.value = null
        _activeUserTab.value = UserMainTab.HOME
        clearPhoneAuthState()
        _userAuthMode.value = AuthMode.LOGIN
        _currentRole.value = AppRole.USER_AUTH
    }

    fun logoutCaptainSession() {
        stopIncomingRideAlert()
        enforcedInitialOfflineCaptainUid = null
        runCatching { firebaseAuth.signOut() }
        clearCaptainSessionUid()
        _verifiedCaptain.value = null
        _captainApplicantDraft.value = null
        _activeCaptainPhone.value = null
        _activeCaptainTab.value = CaptainMainTab.HOME
        clearPhoneAuthState()
        _captainAuthMode.value = AuthMode.LOGIN
        _currentRole.value = AppRole.CAPTAIN_AUTH
    }

    fun toggleMapStyle() {
        _isSatelliteMap.value = !_isSatelliteMap.value
    }

    fun setPinSelectionMode(mode: PinSelectionMode) {
        _pinMode.value = mode
        if (mode == PinSelectionMode.PICKUP) {
            val p = _pickupLocation.value
            focusMapOn(p.lat, p.lng, zoom = Sawari.com.geo.MercatorMapProjection.DETAIL_PIN_ZOOM)
        } else if (mode == PinSelectionMode.DROP) {
            _dropLocation.value?.let { d ->
                focusMapOn(d.lat, d.lng, zoom = Sawari.com.geo.MercatorMapProjection.DETAIL_PIN_ZOOM)
            }
        }
    }

    fun selectVehicleType(type: VehicleType) {
        _selectedVehicle.value = type
        _selectedBookingCategory.value = BookingCategory.fromRaw(null, type.name)
        _selectedSeatsCount.value = 1
    }

    fun selectBookingCategory(category: BookingCategory) {
        _selectedBookingCategory.value = category
        _selectedVehicle.value = category.captainVehicleType
        _selectedSeatsCount.value = 1
    }

    fun selectSeatsCount(seats: Int) {
        val cat = _selectedBookingCategory.value
        _selectedSeatsCount.value = if (cat.isSharing) seats.coerceIn(1, cat.maxSeats) else 1
    }

    fun selectUserTab(tab: UserMainTab) {
        if (tab == UserMainTab.RIDE_BOOKING) {
            // Match Rapido entry: Pickup defaults to current GPS/area so Drop focuses right away
            _pinMode.value = PinSelectionMode.DROP
        }
        _activeUserTab.value = tab
        if (_currentRole.value != AppRole.USER_HOME) {
            _currentRole.value = AppRole.USER_HOME
        }
    }

    fun openUserWallet() {
        _activeUserTab.value = UserMainTab.WALLET
        _currentRole.value = AppRole.USER_HOME
    }

    fun markUserNotificationRead(notificationId: String) {
        val uid = _activeUserPhone.value ?: _verifiedUser.value?.userId ?: return
        viewModelScope.launch {
            repository.markUserNotificationRead(uid, notificationId)
        }
    }

    fun dismissUserNotification(notificationId: String) {
        val uid = _activeUserPhone.value ?: _verifiedUser.value?.userId ?: return
        viewModelScope.launch {
            repository.dismissUserNotification(uid, notificationId)
        }
    }

    fun openUserReferral() {
        if (!referralSettings.value.passengerReferralEnabled) {
            showMessage("Passenger Refer & Earn is currently paused by Admin.")
            return
        }
        _currentRole.value = AppRole.USER_REFERRAL
    }

    fun openUserSpinAndWin() {
        if (!spinAndWinEnabled.value) {
            return
        }
        _currentRole.value = AppRole.USER_SPIN_AND_WIN
    }

    fun startUserSpin(
        onDeducted: (SpinDeductionOutcome) -> Unit,
        onError: (String) -> Unit
    ) {
        if (!spinAndWinEnabled.value) {
            onError("Spin & Win is currently unavailable.")
            return
        }
        val uid = _activeUserPhone.value ?: _verifiedUser.value?.userId
        if (uid.isNullOrBlank()) {
            onError("Please log in to spin the wheel.")
            return
        }
        viewModelScope.launch {
            val res = repository.deductForSpinAndSelectReward(uid)
            res.onSuccess { outcome ->
                onDeducted(outcome)
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Unable to start spin right now."
                showMessage(msg)
                onError(msg)
            }
        }
    }

    fun claimUserSpinReward(
        segment: SpinWheelSegment,
        onClaimed: () -> Unit,
        onError: (String) -> Unit
    ) {
        val uid = _activeUserPhone.value ?: _verifiedUser.value?.userId
        if (uid.isNullOrBlank()) {
            onError("Please log in to claim your reward.")
            return
        }
        viewModelScope.launch {
            val res = repository.creditSpinRewardToWallet(uid, segment)
            res.onSuccess {
                showMessage("${segment.label} credited to your Bonus Wallet!")
                onClaimed()
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Could not credit reward right now."
                showMessage(msg)
                onError(msg)
            }
        }
    }

    fun openCaptainSpinAndWin() {
        activeOrderNavigationBlockMessage(AppRole.CAPTAIN_SPIN_AND_WIN)?.let { showMessage(it); return }
        if (!captainSpinAndWinEnabled.value) {
            return
        }
        _currentRole.value = AppRole.CAPTAIN_SPIN_AND_WIN
    }

    // ---- EXTENDED MOBILITY SERVICES (SCHEDULED RIDES, PARCEL DELIVERY, RENTALS/OUTSTATION, CAPTAIN GOAL) ----

    fun openUserScheduledRides() {
        if (!featureConfig.value.scheduledRidesEnabled) {
            showMessage("Scheduled Rides are currently paused by Admin.")
            return
        }
        _currentRole.value = AppRole.USER_SCHEDULED_RIDES
    }

    fun openUserParcelDelivery() {
        if (!featureConfig.value.parcelDeliveryEnabled) {
            showMessage("Parcel Delivery is currently paused by Admin.")
            return
        }
        _currentRole.value = AppRole.USER_PARCEL_DELIVERY
    }

    fun openUserRentalOutstation() {
        if (!featureConfig.value.rentalsOutstationEnabled) {
            showMessage("Outstation is currently paused by Admin.")
            return
        }
        _currentRole.value = AppRole.USER_RENTAL_OUTSTATION
    }

    fun openCaptainServiceOrders(initialTab: Int = 0) {
        val lock = captainActiveOrderLock.value
        if (lock != null && lock.kind == CaptainActiveOrderKind.REGULAR_RIDE) {
            showMessage("Complete your active Ride first.")
            return
        }
        val lockedTab = lock?.kind?.serviceTabIndex
        if (lockedTab != null) {
            _captainServiceOrdersInitialTab.value = lockedTab.coerceIn(0, 2)
            _currentRole.value = AppRole.CAPTAIN_SERVICE_ORDERS
            return
        }
        val cfg = featureConfig.value
        val enabledTabs = buildList {
            if (cfg.scheduledRidesEnabled) add(0)
            if (cfg.parcelDeliveryEnabled) add(1)
            if (cfg.rentalsOutstationEnabled) add(2)
        }
        if (enabledTabs.isEmpty()) {
            showMessage("No extra services are currently enabled by Admin.")
            return
        }
        val requested = initialTab.coerceIn(0, 2)
        _captainServiceOrdersInitialTab.value = if (requested in enabledTabs) requested else enabledTabs.first()
        _currentRole.value = AppRole.CAPTAIN_SERVICE_ORDERS
    }

    fun createScheduledRide(
        passenger: SawariUser,
        category: BookingCategory,
        pickupAddress: String,
        pickupLat: Double,
        pickupLng: Double,
        dropAddress: String,
        dropLat: Double,
        dropLng: Double,
        scheduledForMillis: Long,
        estimatedFareInr: Long,
        notes: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = extensionRepository.createScheduledRide(
                passenger = passenger,
                category = category,
                pickupAddress = pickupAddress,
                pickupLat = pickupLat,
                pickupLng = pickupLng,
                dropAddress = dropAddress,
                dropLat = dropLat,
                dropLng = dropLng,
                scheduledForMillis = scheduledForMillis,
                estimatedFareInr = estimatedFareInr,
                notes = notes
            )
            _isBusy.value = false
            res.onSuccess {
                showMessage("Scheduled ride confirmed! Nearby Captains can now accept it.")
                onDone()
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "Failed to schedule ride.")
            }
        }
    }

    fun cancelScheduledRide(bookingId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = extensionRepository.cancelScheduledRide(bookingId)
            _isBusy.value = false
            res.onSuccess { showMessage("Scheduled ride cancelled.") }
                .onFailure { showMessage(it.localizedMessage ?: "Could not cancel scheduled ride.") }
        }
    }

    fun createParcelOrder(
        sender: SawariUser,
        pickupAddress: String,
        pickupLat: Double = 0.0,
        pickupLng: Double = 0.0,
        dropAddress: String,
        dropLat: Double = 0.0,
        dropLng: Double = 0.0,
        receiverName: String,
        receiverPhone: String,
        distanceKm: Double,
        itemCategory: String,
        vehicleType: ParcelVehicleType,
        weightGrams: Long,
        dimensionsLabel: String,
        instructions: String,
        fareInr: Long,
        baseFareInr: Long = 0L,
        perKmRateInr: Long = 0L,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val resolvedTier = featureConfig.value.parcelSettings.configFor(vehicleType)
            val effectiveBaseFare = if (baseFareInr > 0L) baseFareInr else resolvedTier.baseFareInr
            val effectivePerKm = if (perKmRateInr > 0L) perKmRateInr else resolvedTier.perKmInr
            val res = extensionRepository.createParcelDeliveryOrder(
                sender = sender,
                pickupAddress = pickupAddress,
                pickupLat = pickupLat,
                pickupLng = pickupLng,
                dropAddress = dropAddress,
                dropLat = dropLat,
                dropLng = dropLng,
                receiverName = receiverName,
                receiverPhone = receiverPhone,
                distanceKm = distanceKm,
                itemCategory = itemCategory,
                vehicleType = vehicleType,
                weightGrams = weightGrams,
                dimensionsLabel = dimensionsLabel,
                instructions = instructions,
                fareInr = fareInr,
                baseFareInr = effectiveBaseFare,
                perKmRateInr = effectivePerKm
            )
            _isBusy.value = false
            res.onSuccess {
                showMessage("Parcel pickup booked! Share the 4-digit OTP with the receiver.")
                onDone()
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "Failed to book parcel delivery.")
            }
        }
    }

    fun cancelParcelOrder(orderId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = extensionRepository.cancelParcelOrder(orderId)
            _isBusy.value = false
            res.onSuccess { showMessage("Parcel order cancelled.") }
                .onFailure { showMessage(it.localizedMessage ?: "Could not cancel parcel order.") }
        }
    }

    fun createRentalOutstationBooking(
        passenger: SawariUser,
        tripMode: String,
        packageTitle: String,
        vehicleType: VehicleType,
        pickupAddress: String,
        dropAddress: String,
        destinationCity: String,
        durationHours: Int,
        includedKm: Int,
        scheduledForMillis: Long,
        fareInr: Long,
        roundTrip: Boolean,
        notes: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = extensionRepository.createRentalOutstationBooking(
                passenger = passenger,
                tripMode = tripMode,
                packageTitle = packageTitle,
                vehicleType = vehicleType,
                pickupAddress = pickupAddress,
                dropAddress = dropAddress,
                destinationCity = destinationCity,
                durationHours = durationHours,
                includedKm = includedKm,
                scheduledForMillis = scheduledForMillis,
                fareInr = fareInr,
                roundTrip = roundTrip,
                notes = notes
            )
            _isBusy.value = false
            res.onSuccess {
                showMessage("Booking submitted! A verified Captain will confirm shortly.")
                onDone()
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "Failed to create booking.")
            }
        }
    }

    fun cancelRentalOutstationBooking(bookingId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = extensionRepository.cancelRentalOutstationBooking(bookingId)
            _isBusy.value = false
            res.onSuccess { showMessage("Booking cancelled.") }
                .onFailure { showMessage(it.localizedMessage ?: "Could not cancel booking.") }
        }
    }

    fun saveCaptainDailyGoal(captainUid: String, goalInr: Long) {
        viewModelScope.launch {
            val res = extensionRepository.saveCaptainDailyGoalInr(captainUid, goalInr)
            res.onSuccess { showMessage("Daily earnings goal updated to ₹$goalInr!") }
                .onFailure { showMessage(it.localizedMessage ?: "Unable to update daily goal.") }
        }
    }

    private suspend fun pauseRideSearchingWhileOnServiceOrder(captain: SawariCaptain) {
        if (!captain.onlineActive) return
        runCatching {
            repository.setCaptainOnlineState(
                captain = captain,
                goOnline = false,
                lat = captain.lat,
                lng = captain.lng,
                globalFreePassActive = false
            )
        }
    }

    fun captainAcceptScheduledRide(bookingId: String, captain: SawariCaptain) {
        checkCaptainCanAcceptNewOrder()?.let { blockMsg ->
            stopIncomingRideAlert()
            showMessage(blockMsg)
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = extensionRepository.captainAcceptScheduledRide(bookingId, captain)
            if (res.isSuccess) {
                pauseRideSearchingWhileOnServiceOrder(captain)
            }
            _isBusy.value = false
            res.onSuccess {
                openCaptainServiceOrders(initialTab = 0)
                showMessage("Scheduled ride accepted! Call the passenger before pickup.")
            }.onFailure { showMessage(it.localizedMessage ?: "Unable to accept scheduled ride.") }
        }
    }

    fun captainCompleteScheduledRide(bookingId: String) {
        val uid = _activeCaptainPhone.value ?: _verifiedCaptain.value?.userId
        if (!uid.isNullOrBlank()) {
            captainCompleteScheduledRideWithSettlement(bookingId, uid, isOnlineQrPayment = false)
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = extensionRepository.captainCompleteScheduledRide(bookingId)
            _isBusy.value = false
            res.onSuccess { showMessage("Scheduled ride marked completed.") }
                .onFailure { showMessage(it.localizedMessage ?: "Could not complete scheduled ride.") }
        }
    }

    fun captainCompleteScheduledRideWithSettlement(
        bookingId: String,
        captainUid: String,
        isOnlineQrPayment: Boolean = false
    ) {
        if (!requireLiveInternetOrWarn("Completing scheduled ride")) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = extensionRepository.captainCompleteScheduledRideWithSettlement(
                bookingId = bookingId,
                captainUid = captainUid,
                isOnlineQrPayment = isOnlineQrPayment
            )
            _isBusy.value = false
            res.onSuccess { outcome ->
                _completedParcelSettlement.value = outcome
                showMessage(formatServiceCompletionToast(outcome))
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "Could not complete scheduled ride.")
            }
        }
    }

    fun captainAcceptParcelOrder(
        orderId: String,
        captain: SawariCaptain,
        openParcelsTabOnSuccess: Boolean = false
    ) {
        stopIncomingRideAlert()
        checkCaptainCanAcceptNewOrder()?.let { blockMsg ->
            showMessage(blockMsg)
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = extensionRepository.captainAcceptParcelOrder(orderId, captain)
            if (res.isSuccess) {
                pauseRideSearchingWhileOnServiceOrder(captain)
            }
            _isBusy.value = false
            res.onSuccess {
                openCaptainServiceOrders(initialTab = 1)
                showMessage("Parcel order accepted! Head to pickup address.")
            }.onFailure { showMessage(it.localizedMessage ?: "Unable to accept parcel order.") }
        }
    }

    fun captainRejectParcelOrder(orderId: String, captainUid: String) {
        stopIncomingRideAlert()
        viewModelScope.launch {
            extensionRepository.captainRejectParcelOrder(orderId, captainUid)
        }
    }

    fun verifyParcelPickupOtpAndStart(
        orderId: String,
        enteredOtp: String,
        pickupPhotoBase64: String,
        onResult: (Result<Unit>) -> Unit = {}
    ) {
        if (!requireLiveInternetOrWarn("Verifying parcel OTP")) {
            onResult(Result.failure(IllegalStateException("Live internet connection required.")))
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = extensionRepository.captainVerifyParcelOtpAndMarkPickedUp(
                orderId = orderId,
                enteredOtp = enteredOtp,
                pickupPhotoBase64 = pickupPhotoBase64
            )
            _isBusy.value = false
            res.onSuccess {
                showMessage("Pickup photo & OTP verified! Parcel picked up — now In Progress.")
            }.onFailure { err ->
                showMessage(err.localizedMessage?.takeIf { it.isNotBlank() } ?: "Invalid OTP")
            }
            onResult(res)
        }
    }

    fun captainUpdateParcelStatus(orderId: String, newStatus: ServiceBookingStatus) {
        if (newStatus == ServiceBookingStatus.DELIVERED || newStatus == ServiceBookingStatus.COMPLETED) {
            showMessage("Please capture the parcel Drop photo before completing delivery.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = extensionRepository.captainUpdateParcelStatus(orderId, newStatus)
            _isBusy.value = false
            res.onSuccess {
                showMessage("Parcel status updated!")
            }.onFailure { showMessage(it.localizedMessage ?: "Could not update parcel status.") }
        }
    }

    fun captainCompleteParcelDeliveryWithCash(
        orderId: String,
        captainUid: String,
        dropPhotoBase64: String
    ) {
        captainCompleteParcelDelivery(
            orderId = orderId,
            captainUid = captainUid,
            dropPhotoBase64 = dropPhotoBase64,
            isOnlineQrPayment = false
        )
    }

    fun captainCompleteParcelDeliveryWithQrOnline(
        orderId: String,
        captainUid: String,
        dropPhotoBase64: String
    ) {
        captainCompleteParcelDelivery(
            orderId = orderId,
            captainUid = captainUid,
            dropPhotoBase64 = dropPhotoBase64,
            isOnlineQrPayment = true
        )
    }

    private fun captainCompleteParcelDelivery(
        orderId: String,
        captainUid: String,
        dropPhotoBase64: String,
        isOnlineQrPayment: Boolean
    ) {
        if (!requireLiveInternetOrWarn("Completing parcel delivery")) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = extensionRepository.captainCompleteParcelDelivery(
                orderId = orderId,
                captainUid = captainUid,
                dropPhotoBase64 = dropPhotoBase64,
                isOnlineQrPayment = isOnlineQrPayment,
                parcelSettings = featureConfig.value.parcelSettings
            )
            _isBusy.value = false
            res.onSuccess { outcome ->
                _completedParcelSettlement.value = outcome
                showMessage(formatServiceCompletionToast(outcome))
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "Could not complete parcel delivery.")
            }
        }
    }

    private fun formatServiceCompletionToast(outcome: ParcelDeliveryCompletionResult): String {
        val offDutyNote = if (outcome.autoOffDutyTriggered) {
            " Auto Off-Duty triggered (Wallet ${formatSignedInr(outcome.projectedCaptainWalletBalanceInr)} below ${formatSignedInr(outcome.maxNegativeLimitInr)})."
        } else {
            ""
        }
        return if (outcome.isOnlineSettled) {
            "${outcome.serviceTitle} completed (${outcome.paymentMethodLabel} ₹${outcome.onlinePaidInr})! +₹${outcome.walletCreditedInr} credited to your Captain Wallet (Net earning ₹${outcome.captainNetEarningInr})."
        } else {
            "${outcome.serviceTitle} completed! Cash ₹${outcome.cashCollectedInr} collected • Wallet debit -₹${outcome.baseFareDeductedInr} • Net earning ₹${outcome.captainNetEarningInr}.$offDutyNote"
        }
    }

    fun captainAcceptRentalOutstation(bookingId: String, captain: SawariCaptain) {
        checkCaptainCanAcceptNewOrder()?.let { blockMsg ->
            stopIncomingRideAlert()
            showMessage(blockMsg)
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = extensionRepository.captainAcceptRentalOutstation(bookingId, captain)
            if (res.isSuccess) {
                pauseRideSearchingWhileOnServiceOrder(captain)
            }
            _isBusy.value = false
            res.onSuccess {
                openCaptainServiceOrders(initialTab = 2)
                showMessage("Rental / Outstation booking accepted!")
            }.onFailure { showMessage(it.localizedMessage ?: "Unable to accept booking.") }
        }
    }

    fun captainCompleteRentalOutstation(bookingId: String) {
        val uid = _activeCaptainPhone.value ?: _verifiedCaptain.value?.userId
        if (!uid.isNullOrBlank()) {
            captainCompleteRentalOutstationWithSettlement(bookingId, uid, isOnlineQrPayment = false)
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = extensionRepository.captainCompleteRentalOutstation(bookingId)
            _isBusy.value = false
            res.onSuccess { showMessage("Trip marked completed!") }
                .onFailure { showMessage(it.localizedMessage ?: "Could not complete trip.") }
        }
    }

    fun captainCompleteRentalOutstationWithSettlement(
        bookingId: String,
        captainUid: String,
        isOnlineQrPayment: Boolean = false
    ) {
        if (!requireLiveInternetOrWarn("Completing rental trip")) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = extensionRepository.captainCompleteRentalOutstationWithSettlement(
                bookingId = bookingId,
                captainUid = captainUid,
                isOnlineQrPayment = isOnlineQrPayment
            )
            _isBusy.value = false
            res.onSuccess { outcome ->
                _completedParcelSettlement.value = outcome
                showMessage(formatServiceCompletionToast(outcome))
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "Could not complete trip.")
            }
        }
    }

    fun startCaptainSpin(
        onDeducted: (SpinDeductionOutcome) -> Unit,
        onError: (String) -> Unit
    ) {
        if (!captainSpinAndWinEnabled.value) {
            onError("Spin & Win is currently unavailable.")
            return
        }
        val uid = _activeCaptainPhone.value ?: _verifiedCaptain.value?.userId
        if (uid.isNullOrBlank()) {
            onError("Please log in as Captain to spin the wheel.")
            return
        }
        viewModelScope.launch {
            val res = repository.deductForCaptainSpinAndSelectReward(uid)
            res.onSuccess { outcome ->
                onDeducted(outcome)
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Unable to start spin right now."
                showMessage(msg)
                onError(msg)
            }
        }
    }

    fun claimCaptainSpinReward(
        segment: SpinWheelSegment,
        onClaimed: () -> Unit,
        onError: (String) -> Unit
    ) {
        val uid = _activeCaptainPhone.value ?: _verifiedCaptain.value?.userId
        if (uid.isNullOrBlank()) {
            onError("Please log in as Captain to claim your reward.")
            return
        }
        viewModelScope.launch {
            val res = repository.creditCaptainSpinRewardToWallet(uid, segment)
            res.onSuccess {
                showMessage("${segment.label} credited to your Bonus Wallet!")
                onClaimed()
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Could not credit reward right now."
                showMessage(msg)
                onError(msg)
            }
        }
    }

    fun setUseWalletForBooking(enabled: Boolean) {
        _useWalletForBooking.value = enabled
    }

    fun checkAndExpireWelcomeBonus(userId: String) {
        if (userId.isBlank()) return
        viewModelScope.launch {
            repository.expireUserWelcomeBonusIfNeeded(userId)
        }
    }

    fun clearPhoneAuthState() {
        otpResendTimerJob?.cancel()
        otpResendTimerJob = null
        _phoneAuthState.value = PhoneAuthUiState()
        _isBusy.value = false
    }

    fun clearOtpError() {
        if (_phoneAuthState.value.otpErrorMessage != null) {
            _phoneAuthState.update { it.copy(otpErrorMessage = null) }
        }
    }

    private fun startOtpResendCountdown() {
        otpResendTimerJob?.cancel()
        val deadlineMs = SystemClock.elapsedRealtime() + AUTH_OTP_RESEND_COOLDOWN_SEC * 1000L
        otpResendTimerJob = viewModelScope.launch {
            while (true) {
                val remainingMs = deadlineMs - SystemClock.elapsedRealtime()
                val remainingSec = ((remainingMs + 999L) / 1000L).toInt().coerceAtLeast(0)
                _phoneAuthState.update { it.copy(resendSecondsRemaining = remainingSec) }
                if (remainingSec <= 0) break
                val stepDelayMs = (remainingMs % 1000L).let { if (it == 0L) 1000L else it }.coerceIn(50L, 1000L)
                delay(stepDelayMs)
            }
        }
    }

    fun clearLoginError() {
        val current = _phoneAuthState.value
        if (current.loginErrorMessage != null || current.loginPrompt != DirectLoginPortalPrompt.NONE) {
            _phoneAuthState.value = current.copy(
                loginErrorMessage = null,
                loginPrompt = DirectLoginPortalPrompt.NONE
            )
        }
    }

    private fun resolveDeviceId(): String =
        DeviceTrustHelper.resolveCurrentDeviceId(appContext, sessionPrefs)

    fun submitDirectLogin(
        activity: Activity?,
        phone: String,
        isCaptainScreen: Boolean
    ) {
        val cleanPhone = AuthOtpQueueHelper.normalizeIndianPhone(phone)
        if (cleanPhone.length != 10) {
            _phoneAuthState.value = _phoneAuthState.value.copy(
                phoneNumber = cleanPhone,
                loginErrorMessage = "Please enter a valid 10-digit mobile number.",
                loginPrompt = DirectLoginPortalPrompt.NONE
            )
            return
        }
        val isUserPortal = !isCaptainScreen
        val currentDeviceId = resolveDeviceId()
        viewModelScope.launch {
            _isBusy.value = true
            _phoneAuthState.value = _phoneAuthState.value.copy(
                phoneNumber = cleanPhone,
                loginErrorMessage = null,
                loginPrompt = DirectLoginPortalPrompt.NONE,
                isNewDeviceOtpRequired = false,
                otpErrorMessage = null
            )
            try {
                val liveDemoCfg = resolveDemoConfigForPhone(cleanPhone)
                if (liveDemoCfg.matchesDemoPhone(cleanPhone, isUser = isUserPortal)) {
                    _isBusy.value = false
                    pendingPhone = cleanPhone
                    pendingReferralCode = ""
                    _phoneAuthState.value = PhoneAuthUiState(
                        otpSent = true,
                        verificationId = cleanPhone,
                        phoneNumber = cleanPhone,
                        autoFilledCode = null,
                        isNewDeviceOtpRequired = true,
                        resendSecondsRemaining = 0,
                        otpErrorMessage = null
                    )
                    showMessage("Enter your 6-digit test OTP to continue.")
                    return@launch
                }
                val res = repository.lookupAccountForDirectLogin(
                    phone = cleanPhone,
                    preferCaptain = isCaptainScreen
                )
                _isBusy.value = false
                res.onSuccess { lookup ->
                    when (lookup) {
                        is DirectLoginLookupResult.UserAccount -> {
                            val resolvedUid = lookup.user.userId.ifBlank { cleanPhone }
                            val decision = DeviceTrustHelper.evaluateDeviceLoginPolicy(
                                registeredTrustedDeviceId = lookup.user.trustedDeviceId,
                                currentDeviceId = currentDeviceId
                            )
                            if (decision == DeviceLoginDecision.REQUIRE_OTP_VERIFICATION) {
                                pendingName = lookup.user.name
                                pendingPhone = cleanPhone
                                pendingReferralCode = ""
                                sendRtdbAuthOtp(
                                    cleanPhone = cleanPhone,
                                    isUser = true,
                                    isResend = false,
                                    isNewDeviceVerification = true
                                )
                                return@onSuccess
                            }

                            saveUserSessionUid(resolvedUid, isDirectLoginSession = true)
                            _verifiedUser.value = lookup.user.copy(id = resolvedUid, userId = resolvedUid)
                            _activeUserPhone.value = resolvedUid
                            clearPhoneAuthState()
                            _currentRole.value = AppRole.USER_HOME
                        }

                        is DirectLoginLookupResult.CaptainApproved -> {
                            val resolvedUid = lookup.captain.userId.ifBlank { cleanPhone }
                            val decision = DeviceTrustHelper.evaluateDeviceLoginPolicy(
                                registeredTrustedDeviceId = lookup.captain.trustedDeviceId,
                                currentDeviceId = currentDeviceId
                            )
                            if (decision == DeviceLoginDecision.REQUIRE_OTP_VERIFICATION) {
                                pendingName = lookup.captain.name
                                pendingPhone = cleanPhone
                                pendingVehicleType = VehicleType.fromRaw(lookup.captain.vehicleType)
                                pendingVehicleSubType = lookup.captain.vehicleSubType
                                pendingReferralCode = ""
                                sendRtdbAuthOtp(
                                    cleanPhone = cleanPhone,
                                    isUser = false,
                                    isResend = false,
                                    isNewDeviceVerification = true
                                )
                                return@onSuccess
                            }

                            enforcedInitialOfflineCaptainUid = resolvedUid
                            val captainProfile = lookup.captain.copy(id = resolvedUid, userId = resolvedUid)
                            val initialCaptain = if (captainProfile.onlineActive) {
                                val hasActiveRide = repository.hasCaptainActiveRideOnce(resolvedUid)
                                if (!hasActiveRide) {
                                    repository.setCaptainOnlineState(
                                        captain = captainProfile,
                                        goOnline = false,
                                        lat = captainProfile.lat,
                                        lng = captainProfile.lng,
                                        globalFreePassActive = false
                                    )
                                    captainProfile.copy(onlineActive = false)
                                } else {
                                    captainProfile
                                }
                            } else {
                                captainProfile
                            }
                            runCatching {
                                repository.updateCaptainTrustedDevice(
                                    captainId = resolvedUid,
                                    deviceId = currentDeviceId,
                                    deviceModel = DeviceTrustHelper.currentDeviceLabel(),
                                    updateCaptainNode = true,
                                    updateKycNode = false
                                )
                            }
                            saveCaptainSessionUid(resolvedUid, isDirectLoginSession = true)
                            _verifiedCaptain.value = initialCaptain
                            _captainApplicantDraft.value = null
                            _activeCaptainPhone.value = resolvedUid
                            clearPhoneAuthState()
                            _currentRole.value = AppRole.CAPTAIN_DASHBOARD
                        }

                        is DirectLoginLookupResult.CaptainKycApplication -> {
                            val resolvedUid = lookup.kyc.captainId.ifBlank { cleanPhone }
                            val decision = DeviceTrustHelper.evaluateDeviceLoginPolicy(
                                registeredTrustedDeviceId = lookup.kyc.trustedDeviceId,
                                currentDeviceId = currentDeviceId
                            )
                            if (decision == DeviceLoginDecision.REQUIRE_OTP_VERIFICATION) {
                                pendingName = lookup.kyc.name
                                pendingPhone = cleanPhone
                                pendingVehicleType = VehicleType.fromRaw(lookup.kyc.vehicleType)
                                pendingVehicleSubType = lookup.kyc.vehicleSubType
                                pendingReferralCode = ""
                                sendRtdbAuthOtp(
                                    cleanPhone = cleanPhone,
                                    isUser = false,
                                    isResend = false,
                                    isNewDeviceVerification = true
                                )
                                return@onSuccess
                            }

                            saveCaptainSessionUid(resolvedUid, isDirectLoginSession = true)
                            _verifiedCaptain.value = null
                            _captainApplicantDraft.value = SawariCaptain(
                                id = resolvedUid,
                                userId = resolvedUid,
                                name = lookup.kyc.name,
                                phone = lookup.kyc.phone,
                                vehicleType = lookup.kyc.vehicleType,
                                vehicleSubType = lookup.kyc.vehicleSubType,
                                vehicleNumber = lookup.kyc.vehicleNumber,
                                panNumber = lookup.kyc.panNumber,
                                chassisNumber = lookup.kyc.chassisNumber,
                                kycStatus = lookup.kyc.status,
                                rejectionReason = lookup.kyc.rejectionReason,
                                selfieBase64 = lookup.kyc.selfieBase64,
                                reKycRequired = lookup.kyc.reKycRequired,
                                reKycStatus = lookup.kyc.reKycStatus,
                                reKycRequestedDocs = lookup.kyc.reKycRequestedDocs,
                                reKycReason = lookup.kyc.reKycReason,
                                reKycRequestedAt = lookup.kyc.reKycRequestedAt,
                                reKycSubmittedAt = lookup.kyc.reKycSubmittedAt,
                                trustedDeviceId = lookup.kyc.trustedDeviceId
                            )
                            _activeCaptainPhone.value = resolvedUid
                            clearPhoneAuthState()
                            val isReKycOpen = lookup.kyc.reKycRequired ||
                                lookup.kyc.reKycStatus.equals("requested", ignoreCase = true) ||
                                KycStatus.fromRaw(lookup.kyc.status) == KycStatus.REJECTED
                            _currentRole.value = if (isReKycOpen) AppRole.CAPTAIN_KYC_CENTER else AppRole.CAPTAIN_STATUS
                        }

                        DirectLoginLookupResult.WrongPortalUseUser -> {
                            _phoneAuthState.value = _phoneAuthState.value.copy(
                                phoneNumber = cleanPhone,
                                loginErrorMessage = "This number is registered as a User. Please log in on the User screen.",
                                loginPrompt = DirectLoginPortalPrompt.GO_TO_USER_LOGIN
                            )
                        }

                        DirectLoginLookupResult.WrongPortalUseCaptain -> {
                            _phoneAuthState.value = _phoneAuthState.value.copy(
                                phoneNumber = cleanPhone,
                                loginErrorMessage = "This number is registered as a Captain. Please log in on the Captain screen.",
                                loginPrompt = DirectLoginPortalPrompt.GO_TO_CAPTAIN_LOGIN
                            )
                        }

                        DirectLoginLookupResult.NotRegistered -> {
                            _phoneAuthState.value = _phoneAuthState.value.copy(
                                phoneNumber = cleanPhone,
                                loginErrorMessage = "This number is not registered, please sign up first.",
                                loginPrompt = DirectLoginPortalPrompt.SIGN_UP
                            )
                        }
                    }
                }.onFailure { err ->
                    val message = err.localizedMessage ?: "Unable to verify account right now. Please try again."
                    _phoneAuthState.value = _phoneAuthState.value.copy(
                        phoneNumber = cleanPhone,
                        loginErrorMessage = message,
                        loginPrompt = DirectLoginPortalPrompt.NONE
                    )
                    showMessage(message)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("SawariDirectLogin", "Direct login failed", e)
                _isBusy.value = false
                val message = e.localizedMessage ?: "Unable to log in right now. Please try again."
                _phoneAuthState.value = _phoneAuthState.value.copy(
                    phoneNumber = cleanPhone,
                    loginErrorMessage = message,
                    loginPrompt = DirectLoginPortalPrompt.NONE
                )
                showMessage(message)
            }
        }
    }

    fun sendUserPhoneOtp(
        activity: Activity?,
        name: String,
        phone: String,
        mode: AuthMode,
        isResend: Boolean = false,
        referralCode: String = ""
    ) {
        val rawInput = phone.ifBlank { _phoneAuthState.value.phoneNumber }
        val cleanPhone = AuthOtpQueueHelper.normalizeIndianPhone(rawInput)
        if (mode == AuthMode.SIGNUP && name.trim().isEmpty()) {
            showMessage("Please enter your full name.")
            return
        }
        if (cleanPhone.length != 10) {
            showMessage("Please enter a valid 10-digit mobile number.")
            return
        }
        pendingPhone = cleanPhone
        if (mode == AuthMode.SIGNUP) {
            pendingName = name.trim()
            pendingReferralCode = referralCode.filter { it.isDigit() }
        }
        sendRtdbAuthOtp(
            cleanPhone = cleanPhone,
            isUser = true,
            isResend = isResend,
            isNewDeviceVerification = mode == AuthMode.LOGIN
        )
    }

    fun sendCaptainPhoneOtp(
        activity: Activity?,
        name: String,
        phone: String,
        vehicleType: VehicleType,
        mode: AuthMode,
        isResend: Boolean = false,
        referralCode: String = "",
        vehicleSubType: String = VEHICLE_SUBTYPE_STANDARD
    ) {
        val rawInput = phone.ifBlank { _phoneAuthState.value.phoneNumber }
        val cleanPhone = AuthOtpQueueHelper.normalizeIndianPhone(rawInput)
        if (mode == AuthMode.SIGNUP && name.trim().isEmpty()) {
            showMessage("Please enter your full name.")
            return
        }
        if (mode == AuthMode.SIGNUP && vehicleType == VehicleType.MINI_TRUCK) {
            showMessage("Mini-Truck registration is currently unavailable.")
            return
        }
        if (cleanPhone.length != 10) {
            showMessage("Please enter a valid 10-digit mobile number.")
            return
        }
        pendingPhone = cleanPhone
        if (mode == AuthMode.SIGNUP) {
            val cleanSignupName = name.trim()
            pendingName = cleanSignupName
            sessionPrefs?.edit()?.putString(PREF_PENDING_CAPTAIN_NAME, cleanSignupName)?.apply()
            pendingVehicleType = vehicleType
            pendingVehicleSubType = if (
                vehicleType == VehicleType.BIKE &&
                vehicleSubType.equals(VEHICLE_SUBTYPE_LOW_SPEED_EV, ignoreCase = true)
            ) VEHICLE_SUBTYPE_LOW_SPEED_EV else VEHICLE_SUBTYPE_STANDARD
            pendingReferralCode = referralCode.filter { it.isDigit() }
        }
        sendRtdbAuthOtp(
            cleanPhone = cleanPhone,
            isUser = false,
            isResend = isResend,
            isNewDeviceVerification = mode == AuthMode.LOGIN
        )
    }

    private suspend fun resolveDemoConfigForPhone(cleanPhone: String): DemoLoginSettings {
        val cached = demoLoginSettings.value
        val isCandidate = cleanPhone == cached.normalizedUserPhone ||
            cleanPhone == cached.normalizedCaptainPhone ||
            cleanPhone == Sawari.com.model.DEFAULT_DEMO_USER_PHONE ||
            cleanPhone == Sawari.com.model.DEFAULT_DEMO_CAPTAIN_PHONE
        return if (isCandidate) {
            extensionRepository.fetchDemoLoginSettingsOnce(cached)
        } else {
            cached
        }
    }

    private fun sendRtdbAuthOtp(
        cleanPhone: String,
        isUser: Boolean,
        isResend: Boolean,
        isNewDeviceVerification: Boolean = false
    ) {
        val role = if (isUser) "USER" else "CAPTAIN"
        viewModelScope.launch {
            val liveDemoCfg = resolveDemoConfigForPhone(cleanPhone)
            if (liveDemoCfg.matchesDemoPhone(cleanPhone, isUser = isUser)) {
                pendingPhone = cleanPhone
                _phoneAuthState.value = PhoneAuthUiState(
                    otpSent = true,
                    verificationId = cleanPhone,
                    phoneNumber = cleanPhone,
                    autoFilledCode = null,
                    isNewDeviceOtpRequired = isNewDeviceVerification,
                    resendSecondsRemaining = 0,
                    otpErrorMessage = null
                )
                showMessage("Enter your 6-digit test OTP to continue.")
                return@launch
            }
            val remaining = _phoneAuthState.value.resendSecondsRemaining
            if (isResend && remaining > 0) {
                val formattedWait = AuthOtpQueueHelper.formatOtpResendCountdown(remaining)
                showMessage("Please wait $formattedWait before requesting a new OTP.")
                return@launch
            }
            _isBusy.value = true
            _phoneAuthState.update { it.copy(otpErrorMessage = null) }
            val generatedOtp = AuthOtpQueueHelper.generateSixDigitOtp()
            val enqueueRes = repository.enqueueAuthOtpRequest(
                normalizedPhone = cleanPhone,
                role = role,
                otp = generatedOtp
            )
            _isBusy.value = false
            enqueueRes.onSuccess {
                _phoneAuthState.value = PhoneAuthUiState(
                    otpSent = true,
                    verificationId = cleanPhone,
                    phoneNumber = cleanPhone,
                    autoFilledCode = null,
                    isNewDeviceOtpRequired = isNewDeviceVerification,
                    resendSecondsRemaining = AUTH_OTP_RESEND_COOLDOWN_SEC,
                    otpErrorMessage = null
                )
                startOtpResendCountdown()
                showMessage(
                    if (isNewDeviceVerification) {
                        "New device detected! 6-digit verification OTP sent to +91 $cleanPhone"
                    } else {
                        "6-digit verification OTP sent to +91 $cleanPhone"
                    }
                )
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Unable to send OTP. Please check your internet connection."
                _phoneAuthState.update {
                    it.copy(
                        phoneNumber = cleanPhone,
                        otpErrorMessage = msg
                    )
                }
                showMessage(msg)
            }
        }
    }

    fun verifyUserPhoneOtp(enteredOtp: String, mode: AuthMode) {
        verifyRtdbPhoneOtp(enteredOtp = enteredOtp, isUser = true, mode = mode)
    }

    fun verifyCaptainPhoneOtp(enteredOtp: String, mode: AuthMode, signupName: String = "") {
        val cleanSignupName = signupName.trim()
        if (cleanSignupName.isNotBlank()) {
            pendingName = cleanSignupName
            sessionPrefs?.edit()?.putString(PREF_PENDING_CAPTAIN_NAME, cleanSignupName)?.apply()
        } else if (pendingName.isBlank()) {
            pendingName = sessionPrefs?.getString(PREF_PENDING_CAPTAIN_NAME, "").orEmpty().trim()
        }
        verifyRtdbPhoneOtp(enteredOtp = enteredOtp, isUser = false, mode = mode)
    }

    private fun verifyRtdbPhoneOtp(
        enteredOtp: String,
        isUser: Boolean,
        mode: AuthMode
    ) {
        val cleanOtp = enteredOtp.filter { it.isDigit() }
        val targetPhone = AuthOtpQueueHelper.normalizeIndianPhone(
            _phoneAuthState.value.phoneNumber.ifBlank { pendingPhone }
        )
        if (cleanOtp.length != 6) {
            val msg = "Please enter a valid 6-digit OTP."
            _phoneAuthState.update { it.copy(otpErrorMessage = msg) }
            showMessage(msg)
            return
        }
        if (targetPhone.length != 10 || !_phoneAuthState.value.otpSent) {
            val msg = "Please request an OTP first."
            _phoneAuthState.update { it.copy(otpErrorMessage = msg) }
            showMessage(msg)
            return
        }
        val expectedRole = if (isUser) "USER" else "CAPTAIN"
        viewModelScope.launch {
            _isBusy.value = true
            _phoneAuthState.update { it.copy(otpErrorMessage = null) }
            try {
                val liveDemoConfig = resolveDemoConfigForPhone(targetPhone)
                val isDemoPhoneActive = liveDemoConfig.matchesDemoPhone(targetPhone, isUser = isUser)
                if (isDemoPhoneActive && !liveDemoConfig.matchesDemoOtp(targetPhone, cleanOtp, isUser = isUser)) {
                    _isBusy.value = false
                    val msg = "Invalid 6-digit OTP. Please try again."
                    _phoneAuthState.update { it.copy(otpErrorMessage = msg) }
                    showMessage(msg)
                    return@launch
                }
                if (!isDemoPhoneActive) {
                    val verifyRes = repository.verifyAndConsumeAuthOtp(
                        normalizedPhone = targetPhone,
                        enteredOtp = cleanOtp,
                        expectedRole = expectedRole
                    )
                    if (verifyRes.isFailure) {
                        _isBusy.value = false
                        val msg = verifyRes.exceptionOrNull()?.localizedMessage
                            ?: "Invalid or expired 6-digit OTP. Please try again."
                        _phoneAuthState.update { it.copy(otpErrorMessage = msg) }
                        showMessage(msg)
                        return@launch
                    }
                }
                val resolvedName = pendingName.trim().ifBlank {
                    if (isUser) {
                        if (isDemoPhoneActive) "Sawari Test User" else ""
                    } else {
                        sessionPrefs?.getString(PREF_PENDING_CAPTAIN_NAME, "").orEmpty().trim()
                    }
                }
                if (isDemoPhoneActive && isUser && mode == AuthMode.LOGIN) {
                    val existingRes = repository.loginUserByPhone(targetPhone)
                    if (existingRes.isFailure) {
                        val createRes = repository.upsertUserProfile(
                            name = resolvedName.ifBlank { "Sawari Test User" },
                            phone = targetPhone,
                            referralCode = "",
                            trustedDeviceId = resolveDeviceId(),
                            trustedDeviceModel = DeviceTrustHelper.currentDeviceLabel()
                        )
                        _isBusy.value = false
                        createRes.onSuccess { user ->
                            val resolvedUid = user.userId.ifBlank { targetPhone }
                            saveUserSessionUid(resolvedUid, isDirectLoginSession = true)
                            _verifiedUser.value = user.copy(
                                id = resolvedUid,
                                userId = resolvedUid,
                                trustedDeviceId = resolveDeviceId()
                            )
                            _activeUserPhone.value = resolvedUid
                            clearPhoneAuthState()
                            _currentRole.value = AppRole.USER_HOME
                        }.onFailure { err ->
                            showMessage(err.localizedMessage ?: "Unable to verify demo user profile")
                        }
                        return@launch
                    }
                }
                if (isDemoPhoneActive && !isUser && mode == AuthMode.LOGIN) {
                    val lookupRes = repository.lookupCaptainByPhone(targetPhone)
                    val alreadyApproved = lookupRes.getOrNull() is CaptainLookupResult.Approved
                    if (!alreadyApproved) {
                        val createRes = repository.ensureDemoCaptainProfile(
                            phone = targetPhone,
                            trustedDeviceId = resolveDeviceId(),
                            trustedDeviceModel = DeviceTrustHelper.currentDeviceLabel(),
                            fallbackName = resolvedName.ifBlank { "Sawari Test Captain" }
                        )
                        _isBusy.value = false
                        createRes.onSuccess { captain ->
                            val resolvedUid = captain.userId.ifBlank { targetPhone }
                            enforcedInitialOfflineCaptainUid = resolvedUid
                            saveCaptainSessionUid(resolvedUid, isDirectLoginSession = true)
                            _verifiedCaptain.value = captain.copy(
                                id = resolvedUid,
                                userId = resolvedUid,
                                trustedDeviceId = resolveDeviceId(),
                                onlineActive = false
                            )
                            _captainApplicantDraft.value = null
                            _activeCaptainPhone.value = resolvedUid
                            clearPhoneAuthState()
                            _currentRole.value = AppRole.CAPTAIN_DASHBOARD
                        }.onFailure { err ->
                            showMessage(err.localizedMessage ?: "Unable to verify demo captain profile")
                        }
                        return@launch
                    }
                }
                finalizePhoneSignIn(
                    effectivePhone = targetPhone,
                    effectiveName = resolvedName,
                    effectiveVehicle = pendingVehicleType,
                    isUser = isUser,
                    mode = mode,
                    isDirectLoginSession = true
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("SawariPhoneAuth", "OTP verification failed", e)
                _isBusy.value = false
                val msg = e.localizedMessage ?: "Invalid or expired 6-digit OTP. Please try again."
                _phoneAuthState.update { it.copy(otpErrorMessage = msg) }
                showMessage(msg)
            }
        }
    }

    private suspend fun finalizePhoneSignIn(
        effectivePhone: String,
        effectiveName: String,
        effectiveVehicle: VehicleType,
        isUser: Boolean,
        mode: AuthMode,
        isDirectLoginSession: Boolean = true
    ) {
        val cleanUid = AuthOtpQueueHelper.normalizeIndianPhone(effectivePhone)
        val currentDeviceId = resolveDeviceId()
        val currentDeviceModel = DeviceTrustHelper.currentDeviceLabel()
        try {
            if (isUser) {
                val res = if (mode == AuthMode.LOGIN) {
                    repository.loginUserByPhone(cleanUid)
                } else {
                    repository.upsertUserProfile(
                        name = effectiveName,
                        phone = cleanUid,
                        referralCode = pendingReferralCode,
                        trustedDeviceId = currentDeviceId,
                        trustedDeviceModel = currentDeviceModel
                    )
                }
                _isBusy.value = false
                res.onSuccess { user ->
                    val resolvedUid = user.userId.ifBlank { cleanUid }
                    if (mode == AuthMode.LOGIN) {
                        runCatching {
                            repository.updateUserTrustedDevice(
                                userId = resolvedUid,
                                deviceId = currentDeviceId,
                                deviceModel = currentDeviceModel
                            )
                        }
                    }
                    saveUserSessionUid(resolvedUid, isDirectLoginSession)
                    _verifiedUser.value = user.copy(
                        id = resolvedUid,
                        userId = resolvedUid,
                        trustedDeviceId = currentDeviceId
                    )
                    _activeUserPhone.value = resolvedUid
                    clearPhoneAuthState()
                    _currentRole.value = AppRole.USER_HOME
                }.onFailure { err ->
                    showMessage(err.localizedMessage ?: "Unable to verify user profile")
                }
            } else {
                val lookupRes = repository.lookupCaptainByPhone(cleanUid)
                _isBusy.value = false
                lookupRes.onSuccess { lookup ->
                    when (lookup) {
                        is CaptainLookupResult.Approved -> {
                            val resolvedUid = lookup.captain.userId.ifBlank { cleanUid }
                            val resolvedName = lookup.captain.name.trim()
                                .ifBlank { effectiveName.trim() }
                                .ifBlank { sessionPrefs?.getString(PREF_PENDING_CAPTAIN_NAME, "").orEmpty().trim() }
                            enforcedInitialOfflineCaptainUid = resolvedUid
                            val captainProfile = lookup.captain.copy(
                                id = resolvedUid,
                                userId = resolvedUid,
                                name = resolvedName,
                                trustedDeviceId = currentDeviceId
                            )
                            val initialCaptain = if (captainProfile.onlineActive) {
                                val hasActiveRide = repository.hasCaptainActiveRideOnce(resolvedUid)
                                if (!hasActiveRide) {
                                    repository.setCaptainOnlineState(
                                        captain = captainProfile,
                                        goOnline = false,
                                        lat = captainProfile.lat,
                                        lng = captainProfile.lng,
                                        globalFreePassActive = false
                                    )
                                    captainProfile.copy(onlineActive = false)
                                } else {
                                    captainProfile
                                }
                            } else {
                                captainProfile
                            }
                            runCatching {
                                repository.updateCaptainTrustedDevice(
                                    captainId = resolvedUid,
                                    deviceId = currentDeviceId,
                                    deviceModel = currentDeviceModel,
                                    updateCaptainNode = true,
                                    updateKycNode = false
                                )
                            }
                            if (lookup.captain.name.isBlank() && resolvedName.isNotBlank()) {
                                runCatching {
                                    repository.syncCaptainNameIfMissing(
                                        captainId = resolvedUid,
                                        name = resolvedName,
                                        syncCaptainNode = true,
                                        syncKycNode = true
                                    )
                                }
                                sessionPrefs?.edit()?.remove(PREF_PENDING_CAPTAIN_NAME)?.apply()
                            }
                            saveCaptainSessionUid(resolvedUid, isDirectLoginSession)
                            _verifiedCaptain.value = initialCaptain
                            _captainApplicantDraft.value = null
                            _activeCaptainPhone.value = resolvedUid
                            clearPhoneAuthState()
                            _currentRole.value = AppRole.CAPTAIN_DASHBOARD
                        }

                        is CaptainLookupResult.KycApplication -> {
                            val resolvedUid = lookup.kyc.captainId.ifBlank { cleanUid }
                            val resolvedName = lookup.kyc.name.trim()
                                .ifBlank { effectiveName.trim() }
                                .ifBlank { sessionPrefs?.getString(PREF_PENDING_CAPTAIN_NAME, "").orEmpty().trim() }
                            runCatching {
                                repository.updateCaptainTrustedDevice(
                                    captainId = resolvedUid,
                                    deviceId = currentDeviceId,
                                    deviceModel = currentDeviceModel,
                                    updateCaptainNode = false,
                                    updateKycNode = true
                                )
                            }
                            if (lookup.kyc.name.isBlank() && resolvedName.isNotBlank()) {
                                runCatching {
                                    repository.syncCaptainNameIfMissing(
                                        captainId = resolvedUid,
                                        name = resolvedName,
                                        syncCaptainNode = false,
                                        syncKycNode = true
                                    )
                                }
                                sessionPrefs?.edit()?.remove(PREF_PENDING_CAPTAIN_NAME)?.apply()
                            }
                            saveCaptainSessionUid(resolvedUid, isDirectLoginSession)
                            _verifiedCaptain.value = null
                            _captainApplicantDraft.value = SawariCaptain(
                                id = resolvedUid,
                                userId = resolvedUid,
                                name = resolvedName,
                                phone = lookup.kyc.phone,
                                vehicleType = lookup.kyc.vehicleType,
                                vehicleSubType = lookup.kyc.vehicleSubType,
                                vehicleNumber = lookup.kyc.vehicleNumber,
                                panNumber = lookup.kyc.panNumber,
                                chassisNumber = lookup.kyc.chassisNumber,
                                kycStatus = lookup.kyc.status,
                                rejectionReason = lookup.kyc.rejectionReason,
                                selfieBase64 = lookup.kyc.selfieBase64,
                                reKycRequired = lookup.kyc.reKycRequired,
                                reKycStatus = lookup.kyc.reKycStatus,
                                reKycRequestedDocs = lookup.kyc.reKycRequestedDocs,
                                reKycReason = lookup.kyc.reKycReason,
                                reKycRequestedAt = lookup.kyc.reKycRequestedAt,
                                reKycSubmittedAt = lookup.kyc.reKycSubmittedAt,
                                trustedDeviceId = currentDeviceId
                            )
                            _activeCaptainPhone.value = resolvedUid
                            clearPhoneAuthState()
                            val isReKycOpen = lookup.kyc.reKycRequired ||
                                lookup.kyc.reKycStatus.equals("requested", ignoreCase = true) ||
                                KycStatus.fromRaw(lookup.kyc.status) == KycStatus.REJECTED
                            _currentRole.value = if (isReKycOpen) AppRole.CAPTAIN_KYC_CENTER else AppRole.CAPTAIN_STATUS
                        }

                        CaptainLookupResult.NotFound -> {
                            if (mode == AuthMode.LOGIN) {
                                showMessage("No Captain account or KYC application found for $cleanUid. Please Sign Up first.")
                            } else {
                                val resolvedDraftName = effectiveName.trim().ifBlank {
                                    sessionPrefs?.getString(PREF_PENDING_CAPTAIN_NAME, "").orEmpty().trim()
                                }
                                if (resolvedDraftName.isNotBlank()) {
                                    pendingName = resolvedDraftName
                                    sessionPrefs?.edit()?.putString(PREF_PENDING_CAPTAIN_NAME, resolvedDraftName)?.apply()
                                }
                                saveCaptainSessionUid(cleanUid, isDirectLoginSession)
                                _verifiedCaptain.value = null
                                _captainApplicantDraft.value = SawariCaptain(
                                    id = cleanUid,
                                    userId = cleanUid,
                                    name = resolvedDraftName,
                                    phone = cleanUid,
                                    vehicleType = effectiveVehicle.name,
                                    vehicleSubType = if (effectiveVehicle == VehicleType.BIKE) pendingVehicleSubType else VEHICLE_SUBTYPE_STANDARD,
                                    kycStatus = KycStatus.NOT_SUBMITTED.wireValue,
                                    status = "active",
                                    trustedDeviceId = currentDeviceId
                                )
                                _activeCaptainPhone.value = cleanUid
                                clearPhoneAuthState()
                                _currentRole.value = AppRole.CAPTAIN_KYC
                            }
                        }
                    }
                }.onFailure { err ->
                    showMessage(err.localizedMessage ?: "Unable to verify Captain account")
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("SawariPhoneAuth", "Profile sign-in failed", e)
            _isBusy.value = false
            showMessage(e.localizedMessage ?: "Unable to complete sign-in. Please try again.")
        }
    }

    // ---- BIJNOR GEO-FENCE LOCATION & BOOKING ----

    fun searchBijnorPlaces(query: String) {
        placeSearchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            _searchResults.value = emptyList()
            _isSearchingPlaces.value = false
            return
        }
        // Immediately pan & zoom the map to any known Bijnor town/locality while live geocoding runs
        BijnorGeoFence.resolveKnownLocationPoint(trimmed)?.let { known ->
            focusMapOn(known.latitude, known.longitude, zoom = 15.8)
        }
        placeSearchJob = viewModelScope.launch {
            delay(260L)
            _isSearchingPlaces.value = true
            val res = geocodingService.searchInsideBijnor(trimmed)
            _isSearchingPlaces.value = false
            res.onSuccess { list ->
                _searchResults.value = list
                list.firstOrNull()?.let { top ->
                    focusMapOn(top.lat, top.lng, zoom = 16.8)
                }
            }.onFailure { err ->
                _searchResults.value = emptyList()
                showMessage(err.localizedMessage ?: "Location must be inside Bijnor District.")
            }
        }
    }

    fun clearSearchResults() {
        placeSearchJob?.cancel()
        _isSearchingPlaces.value = false
        _searchResults.value = emptyList()
    }

    fun searchOutstationPlaces(query: String) {
        outstationSearchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            _outstationSearchResults.value = emptyList()
            _isSearchingOutstation.value = false
            return
        }
        outstationSearchJob = viewModelScope.launch {
            delay(280L)
            _isSearchingOutstation.value = true
            val res = geocodingService.searchOutstationIndia(trimmed)
            _isSearchingOutstation.value = false
            res.onSuccess { list ->
                _outstationSearchResults.value = list
            }.onFailure {
                _outstationSearchResults.value = emptyList()
            }
        }
    }

    fun clearOutstationSearch() {
        outstationSearchJob?.cancel()
        _isSearchingOutstation.value = false
        _outstationSearchResults.value = emptyList()
    }

    fun resolveOutstationMapLabel(lat: Double, lng: Double, onResolved: (String) -> Unit) {
        viewModelScope.launch {
            val label = geocodingService.reverseGeocodeAnywhere(lat, lng)
            onResolved(label)
        }
    }

    fun selectSearchLocation(location: BijnorLocation) {
        if (!BijnorGeoFence.isInsideBijnorBounds(location.lat, location.lng)) {
            showMessage("Booking restricted strictly to Bijnor District boundary.")
            return
        }
        val wasPickup = _pinMode.value != PinSelectionMode.DROP
        if (wasPickup) {
            _pickupLocation.value = location
            // Automatically move to Drop selection so Drop box gets focused right away
            _pinMode.value = PinSelectionMode.DROP
        } else {
            _dropLocation.value = location
        }
        focusMapOn(location.lat, location.lng, zoom = Sawari.com.geo.MercatorMapProjection.DETAIL_PIN_ZOOM)
        _searchResults.value = emptyList()
    }

    fun onMapPinMoved(
        latLng: GeoPoint,
        targetMode: PinSelectionMode = _pinMode.value,
        autoAdvanceToDrop: Boolean = false
    ) {
        applyPinFromCoordinates(
            latLng = latLng,
            targetMode = targetMode,
            autoAdvanceToDrop = autoAdvanceToDrop,
            focusCamera = false
        )
    }

    fun confirmCenterPin(
        latLng: GeoPoint,
        mode: PinSelectionMode = _pinMode.value
    ) {
        val activeMode = if (mode == PinSelectionMode.NONE) PinSelectionMode.DROP else mode
        applyPinFromCoordinates(
            latLng = latLng,
            targetMode = activeMode,
            autoAdvanceToDrop = (activeMode == PinSelectionMode.PICKUP),
            focusCamera = true
        )
    }

    private fun applyPinFromCoordinates(
        latLng: GeoPoint,
        targetMode: PinSelectionMode,
        autoAdvanceToDrop: Boolean,
        focusCamera: Boolean
    ) {
        if (!BijnorGeoFence.isInsideBijnorBounds(latLng.latitude, latLng.longitude)) {
            showMessage("Outside Bijnor District! Select locations strictly within Bijnor boundary.")
            return
        }
        val mode = if (targetMode == PinSelectionMode.NONE) PinSelectionMode.DROP else targetMode
        val isPickup = mode == PinSelectionMode.PICKUP
        val tempLabel = BijnorGeoFence.resolveNearestProminentLocality(latLng.latitude, latLng.longitude, isPickup)
        val initialLoc = BijnorLocation(tempLabel, latLng.latitude, latLng.longitude)
        if (isPickup) {
            _pickupLocation.value = initialLoc
            if (autoAdvanceToDrop) {
                _pinMode.value = PinSelectionMode.DROP
            }
        } else {
            _dropLocation.value = initialLoc
        }
        if (focusCamera) {
            focusMapOn(latLng.latitude, latLng.longitude, zoom = Sawari.com.geo.MercatorMapProjection.DETAIL_PIN_ZOOM)
        }
        viewModelScope.launch {
            val resolvedRaw = geocodingService.reverseGeocodeInsideBijnor(latLng.latitude, latLng.longitude)
            val resolved = BijnorGeoFence.formatProminentLocalLabel(
                candidates = listOf(resolvedRaw),
                lat = latLng.latitude,
                lng = latLng.longitude,
                isPickup = isPickup
            )
            val updated = BijnorLocation(resolved, latLng.latitude, latLng.longitude)
            if (isPickup && _pickupLocation.value.lat == latLng.latitude && _pickupLocation.value.lng == latLng.longitude) {
                _pickupLocation.value = updated
            } else if (!isPickup && _dropLocation.value?.lat == latLng.latitude && _dropLocation.value?.lng == latLng.longitude) {
                _dropLocation.value = updated
            }
        }
    }

    fun setCurrentGpsLocation(
        lat: Double,
        lng: Double,
        isCaptain: Boolean = false,
        captain: SawariCaptain? = null,
        bearingDeg: Double? = null
    ) {
        if (!BijnorGeoFence.isInsideBijnorBounds(lat, lng)) {
            if (!isCaptain) {
                showMessage("Your GPS is outside Bijnor District. Map centered on Bijnor District.")
            }
            return
        }
        if (isCaptain && captain != null) {
            val activeRideId = captainRides.value.firstOrNull { it.isRideInProgress() }?.id
            viewModelScope.launch {
                repository.updateCaptainLocation(
                    captain = captain,
                    lat = lat,
                    lng = lng,
                    bearingDeg = bearingDeg,
                    activeRideId = activeRideId
                )
            }
        } else {
            applyPinFromCoordinates(
                latLng = GeoPoint(lat, lng),
                targetMode = PinSelectionMode.PICKUP,
                autoAdvanceToDrop = false,
                focusCamera = true
            )
        }
    }

    fun selectUserPromo(promo: UserPromo?, currentOriginalFare: Long?) {
        if (promo == null) {
            _selectedUserPromo.value = null
            return
        }
        if (!promo.isActive) {
            showMessage("Promo ${promo.code} is no longer active.")
            return
        }
        if (currentOriginalFare != null && currentOriginalFare < promo.minRideFare) {
            showMessage("${promo.code} requires minimum ride fare of ₹${promo.minRideFare}.")
            return
        }
        _selectedUserPromo.value = promo
        showMessage("Promo ${promo.code} applied! (${promo.summaryLabel()})")
    }

    fun applyUserPromoCode(rawCode: String, currentOriginalFare: Long?) {
        val clean = rawCode.trim().uppercase()
        if (clean.isEmpty()) {
            showMessage("Enter a promo code first.")
            return
        }
        val match = userPromos.value.firstOrNull { it.isActive && it.code.equals(clean, ignoreCase = true) }
        if (match == null) {
            showMessage("Invalid or inactive promo code '$clean'.")
            return
        }
        selectUserPromo(match, currentOriginalFare)
    }

    fun clearSelectedPromo() {
        _selectedUserPromo.value = null
    }

    /**
     * Conditional Ride Logging: broadcasts an ephemeral dispatch request without creating
     * any record in /rides until a Captain accepts.
     */
    fun bookRide(passenger: SawariUser) {
        if (!requireLiveInternetOrWarn("Booking a ride")) return
        val ops = operationsSettings.value
        if (!ops.acceptingNewRideBookings) {
            showMessage("New ride bookings are temporarily paused by Sawari Admin. Please try again shortly.")
            return
        }
        val pickup = _pickupLocation.value
        val drop = _dropLocation.value
        if (drop == null) {
            showMessage("Select or drag Drop pin on the Bijnor map first.")
            return
        }
        if (!BijnorGeoFence.isInsideBijnorBounds(pickup.lat, pickup.lng) ||
            !BijnorGeoFence.isInsideBijnorBounds(drop.lat, drop.lng)
        ) {
            showMessage("Both Pickup & Drop must be inside Bijnor District boundary.")
            return
        }
        val osrmDistKm = bookingRoute.value?.distanceKm
        val activePromo = _selectedUserPromo.value?.takeIf { promo ->
            userPromos.value.any { it.id == promo.id && it.isActive }
        }
        val wantWallet = _useWalletForBooking.value && passenger.totalRideUsableWalletBalance > 0L
        val distKm = osrmDistKm ?: BijnorGeoFence.calculateRoadDistanceKm(
            pickup.lat, pickup.lng, drop.lat, drop.lng
        )
        val selectedCategory = _selectedBookingCategory.value
        val effectiveSeats = if (selectedCategory.isSharing) _selectedSeatsCount.value.coerceIn(1, selectedCategory.maxSeats) else 1
        val estimatedBaseFare = BijnorGeoFence.calculateSlabFareInr(
            category = selectedCategory,
            distanceKm = distKm,
            seatsCount = effectiveSeats,
            fareSettings = fareSettings.value
        )
        val estimatedDiscount = activePromo?.calculateDiscount(estimatedBaseFare) ?: 0L
        val estimatedExtraTip = clampPassengerTipInr(_bookingExtraTipInr.value)
        val estimatedPlatformFee = ops.effectivePlatformFeeInr
        val estimatedPayable = (estimatedBaseFare - estimatedDiscount).coerceAtLeast(0L) + estimatedPlatformFee + estimatedExtraTip
        val (expectedWalletPaid, _) = calculateWalletPaymentSplit(
            payableFareInr = estimatedPayable,
            usableWalletBalanceInr = passenger.totalRideUsableWalletBalance,
            useWallet = wantWallet
        )
        val stop = _stopLocation.value
        val resolvedDropAddress = if (stop != null) {
            val cleanStop = BijnorGeoFence.sanitizeLocationLabel(stop.displayName, stop.lat, stop.lng, isPickup = false)
            "${drop.displayName} (via $cleanStop)"
        } else {
            drop.displayName
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.createDispatchRequest(
                passenger = passenger,
                vehicleType = selectedCategory.captainVehicleType,
                pickupAddress = pickup.displayName,
                pickupLat = pickup.lat,
                pickupLng = pickup.lng,
                dropAddress = resolvedDropAddress,
                dropLat = drop.lat,
                dropLng = drop.lng,
                routeDistanceKm = osrmDistKm,
                appliedPromo = activePromo,
                fareSettings = fareSettings.value,
                operationsSettings = ops,
                useWallet = wantWallet,
                bookingCategory = selectedCategory,
                seatsCount = effectiveSeats,
                extraTipInr = estimatedExtraTip
            )
            _isBusy.value = false
            res.onSuccess {
                _selectedUserPromo.value = null
                _useWalletForBooking.value = false
                _bookingExtraTipInr.value = 0L
                _stopLocation.value = null
                val walletMsg = if (expectedWalletPaid > 0L) " (₹$expectedWalletPaid will be deducted from Wallet on OTP verification)" else ""
                val extraMsg = if (estimatedExtraTip > 0L) " with +₹$estimatedExtraTip Extra" else ""
                val seatNote = if (selectedCategory.isSharing) " ($effectiveSeats ${if (effectiveSeats == 1) "Seat" else "Seats"})" else ""
                showMessage("Searching nearby ${selectedCategory.displayName}$seatNote captains$extraMsg in Bijnor...$walletMsg")
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "Could not search for captains")
            }
        }
    }

    fun updateSearchingDispatchExtraTip(requestId: String, passengerUid: String, extraTipInr: Long) {
        if (!requireLiveInternetOrWarn("Updating extra boost")) return
        val targetExtra = clampPassengerTipInr(extraTipInr)
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateDispatchExtraTip(requestId, passengerUid, targetExtra)
            _isBusy.value = false
            res.onSuccess { savedTip ->
                if (savedTip > 0L) {
                    showMessage("Extra ₹$savedTip added! Nearby Captains see your boosted ride.")
                } else {
                    showMessage("Extra amount cleared.")
                }
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "Could not update extra amount")
            }
        }
    }

    /**
     * Cancels a searching dispatch request by completely deleting the ephemeral node,
     * leaving zero cancelled records in the database and refunding any deducted Wallet amount.
     */
    fun cancelSearchingDispatch(requestId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.cancelDispatchRequest(requestId)
            _isBusy.value = false
            res.onSuccess { refunded ->
                if (refunded > 0L) {
                    showMessage("Search cancelled. ₹$refunded instantly refunded to your Sawari Wallet.")
                } else {
                    showMessage("Search cancelled.")
                }
            }.onFailure { showMessage(it.localizedMessage ?: "Failed to cancel search") }
        }
    }

    fun cancelRideWithReason(rideId: String, cancelledBy: String, reason: String) {
        val isCaptain = cancelledBy.equals("CAPTAIN", ignoreCase = true)
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.cancelRideWithReason(
                rideId = rideId,
                cancelledBy = cancelledBy,
                reason = reason,
                autoReassignForUser = isCaptain
            )
            _isBusy.value = false
            res.onSuccess { reassignedId ->
                if (reassignedId.isNullOrBlank()) {
                    viewModelScope.launch {
                        retentionCleaner.cleanupFinishedRideTracking(rideId)
                    }
                }
                if (isCaptain) {
                    val suffix = if (!reassignedId.isNullOrBlank()) " Passenger auto-reassigned to nearby Captains." else ""
                    showMessage("Ride cancelled ($reason).$suffix")
                } else {
                    showMessage("Ride cancelled ($reason). Captain has been notified.")
                }
            }.onFailure { showMessage(it.localizedMessage ?: "Failed to cancel ride") }
        }
    }

    fun sendRideChatMessage(rideId: String, senderRole: String, senderName: String, text: String) {
        viewModelScope.launch {
            val res = growthRepository.sendRideMessage(rideId, senderRole, senderName, text)
            res.onFailure {
                showMessage(it.localizedMessage ?: "Failed to send message")
            }
        }
    }

    fun submitUserCaptainRating(
        rideId: String,
        rating: Long,
        skipped: Boolean = false,
        tipInr: Long = 0L
    ) {
        val safeTip = clampPassengerTipInr(tipInr)
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.submitUserCaptainRating(rideId, rating, skipped, safeTip)
            _isBusy.value = false
            res.onSuccess {
                if (!skipped) {
                    val tipSuffix = if (safeTip > 0L) " + ₹$safeTip tip sent to Captain!" else ""
                    showMessage("Thank you for rating your Captain! ($rating★)$tipSuffix")
                } else if (safeTip > 0L) {
                    showMessage("₹$safeTip tip sent directly to your Captain!")
                }
            }.onFailure {
                showMessage(it.localizedMessage ?: "Could not save rating")
            }
        }
    }

    fun submitCaptainPassengerRating(
        rideId: String,
        rating: Long,
        skipped: Boolean,
        captain: SawariCaptain
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.submitCaptainPassengerRating(rideId, rating, skipped)
            // Keep Captain cleanly in On Duty / Searching mode after completing a ride (if pass/campaign active)
            val campaignActive = globalFreePassCampaign.value.isCurrentlyActive()
            val maxNegLimit = operationsSettings.value.effectiveMaxNegativeLimitInr
            if (!captain.onlineActive && captain.canGoOnline(globalFreePassActive = campaignActive, maxNegativeLimitInr = maxNegLimit)) {
                val lat = if (BijnorGeoFence.isInsideBijnorBounds(captain.lat, captain.lng)) captain.lat
                else BijnorGeoFence.DISTRICT_CENTER.latitude
                val lng = if (BijnorGeoFence.isInsideBijnorBounds(captain.lat, captain.lng)) captain.lng
                else BijnorGeoFence.DISTRICT_CENTER.longitude
                repository.setCaptainOnlineState(
                    captain = captain,
                    goOnline = true,
                    lat = lat,
                    lng = lng,
                    globalFreePassActive = campaignActive,
                    maxNegativeLimitInr = maxNegLimit
                )
            }
            _isBusy.value = false
            res.onSuccess {
                val stayOfflineDueToWallet = captain.isBelowNegativeWalletLimit(maxNegLimit) && !captain.onlineActive
                showMessage(
                    when {
                        stayOfflineDueToWallet -> "Rating saved. Wallet (${captain.formattedPromoWalletBalance}) is below limit (${formatSignedInr(maxNegLimit)}). Top up to go On-Duty again."
                        skipped -> "Ready & On Duty — Searching for next ride!"
                        else -> "Passenger rated ($rating★). Ready & On Duty for next ride!"
                    }
                )
            }.onFailure {
                showMessage(it.localizedMessage ?: "Could not save passenger rating")
            }
        }
    }

    /**
     * Ensures a Captain opening the dashboard on login / app open starts OFFLINE (Off Duty)
     * whenever they do not currently have an active ride in progress.
     */
    fun enforceCaptainOfflineOnStartupIfIdle(captain: SawariCaptain) {
        val uid = captain.userId
        if (uid.isBlank() || enforcedInitialOfflineCaptainUid == uid) return
        enforcedInitialOfflineCaptainUid = uid
        if (!captain.onlineActive) return
        viewModelScope.launch {
            val hasActiveRide = repository.hasCaptainActiveRideOnce(uid)
            if (!hasActiveRide) {
                repository.setCaptainOnlineState(
                    captain = captain,
                    goOnline = false,
                    lat = captain.lat,
                    lng = captain.lng,
                    globalFreePassActive = false
                )
            }
        }
    }

    // ---- CAPTAIN KYC (BASE64) & DISPATCH ----

    fun compressSelectedUri(context: Context, uri: Uri, onCompressed: (String) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = ImageCompressor.compressUriToBase64(context, uri)
            _isBusy.value = false
            res.onSuccess { onCompressed(it) }
                .onFailure { showMessage("Failed to process image: ${it.localizedMessage}") }
        }
    }

    fun compressCapturedBitmap(bitmap: Bitmap, onCompressed: (String) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = ImageCompressor.compressBitmapToBase64(bitmap)
            _isBusy.value = false
            res.onSuccess { onCompressed(it) }
                .onFailure { showMessage("Failed to process selfie: ${it.localizedMessage}") }
        }
    }

    fun submitKyc(
        captain: SawariCaptain,
        captainName: String = captain.name,
        vehicleSubType: String = captain.vehicleSubType,
        vehicleNumber: String,
        aadhaarNumber: String,
        panNumber: String = "",
        dlNumber: String,
        chassisNumber: String = "",
        aadhaarFrontBase64: String,
        aadhaarBackBase64: String,
        panPhotoBase64: String = "",
        dlFrontBase64: String,
        dlBackBase64: String,
        rcPhotoBase64: String,
        evPurchaseBillBase64: String = "",
        captainWithEvPhotoBase64: String = "",
        selfieBase64: String
    ) {
        val cleanCaptainName = captainName.trim()
            .ifBlank { captain.name.trim() }
            .ifBlank { pendingName.trim() }
            .ifBlank { sessionPrefs?.getString(PREF_PENDING_CAPTAIN_NAME, "").orEmpty().trim() }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.submitKycRequest(
                captainId = captain.userId,
                name = cleanCaptainName,
                phone = captain.phone,
                vehicleType = VehicleType.fromRaw(captain.vehicleType),
                vehicleSubType = vehicleSubType,
                vehicleNumber = vehicleNumber,
                aadhaarNumber = aadhaarNumber,
                panNumber = panNumber,
                dlNumber = dlNumber,
                chassisNumber = chassisNumber,
                aadhaarFrontBase64 = aadhaarFrontBase64,
                aadhaarBackBase64 = aadhaarBackBase64,
                panPhotoBase64 = panPhotoBase64,
                dlFrontBase64 = dlFrontBase64,
                dlBackBase64 = dlBackBase64,
                rcPhotoBase64 = rcPhotoBase64,
                evPurchaseBillBase64 = evPurchaseBillBase64,
                captainWithEvPhotoBase64 = captainWithEvPhotoBase64,
                selfieBase64 = selfieBase64,
                referredByCaptainPhone = pendingReferralCode,
                trustedDeviceId = resolveDeviceId(),
                trustedDeviceModel = DeviceTrustHelper.currentDeviceLabel()
            )
            _isBusy.value = false
            res.onSuccess {
                if (cleanCaptainName.isNotBlank()) {
                    sessionPrefs?.edit()?.remove(PREF_PENDING_CAPTAIN_NAME)?.apply()
                }
                val resolvedVehNo = if (vehicleSubType.equals(VEHICLE_SUBTYPE_LOW_SPEED_EV, ignoreCase = true) && vehicleNumber.isBlank()) {
                    "EV-NO-PLATE"
                } else {
                    vehicleNumber.trim().uppercase()
                }
                _captainApplicantDraft.value = captain.copy(
                    name = cleanCaptainName,
                    vehicleSubType = vehicleSubType,
                    vehicleNumber = resolvedVehNo,
                    panNumber = panNumber.trim().uppercase(),
                    chassisNumber = chassisNumber.trim().uppercase(),
                    kycStatus = KycStatus.PENDING.wireValue,
                    rejectionReason = "",
                    selfieBase64 = selfieBase64
                )
                _currentRole.value = AppRole.CAPTAIN_STATUS
                showMessage("KYC submitted! Awaiting Admin verification.")
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "KYC submission failed")
            }
        }
    }

    fun openCaptainKycCenter() {
        activeOrderNavigationBlockMessage(AppRole.CAPTAIN_KYC_CENTER)?.let { showMessage(it); return }
        _currentRole.value = AppRole.CAPTAIN_KYC_CENTER
    }

    fun submitCaptainReKycDocuments(
        captain: SawariCaptain,
        uploadedDocs: Map<String, String>,
        updatedIdNumbers: Map<String, String>,
        onSuccessCallback: () -> Unit = {}
    ) {
        if (!requireLiveInternetOrWarn("Internet required to upload KYC documents.")) return
        viewModelScope.launch {
            _isBusy.value = true
            val hasCaptainNode = _verifiedCaptain.value != null
            val currentKyc = (currentKycState.value as? UiState.Success)?.data
            val resolvedCaptainName = captain.name.trim()
                .ifBlank { currentKyc?.name?.trim().orEmpty() }
                .ifBlank { pendingName.trim() }
                .ifBlank { sessionPrefs?.getString(PREF_PENDING_CAPTAIN_NAME, "").orEmpty().trim() }
            val resolvedCaptainForReKyc = if (resolvedCaptainName.isNotBlank() && captain.name.isBlank()) {
                captain.copy(name = resolvedCaptainName)
            } else {
                captain
            }
            val isPrimaryRejected = KycStatus.fromRaw(captain.kycStatus) == KycStatus.REJECTED ||
                KycStatus.fromRaw(currentKyc?.status) == KycStatus.REJECTED
            val res = repository.submitCaptainReKycDocuments(
                captain = resolvedCaptainForReKyc,
                uploadedDocs = uploadedDocs,
                updatedIdNumbers = updatedIdNumbers,
                hasExistingCaptainNode = hasCaptainNode,
                resetStatusToPendingOnResubmit = isPrimaryRejected
            )
            _isBusy.value = false
            res.onSuccess {
                _captainApplicantDraft.value = _captainApplicantDraft.value?.copy(
                    name = resolvedCaptainName.ifBlank { _captainApplicantDraft.value?.name.orEmpty() },
                    reKycRequired = false,
                    reKycStatus = "submitted",
                    kycStatus = if (isPrimaryRejected) KycStatus.PENDING.wireValue else captain.kycStatus
                )
                onSuccessCallback()
                _currentRole.value = AppRole.CAPTAIN_STATUS
                showMessage("KYC documents uploaded! Pending Admin verification.")
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "Failed to upload KYC documents")
            }
        }
    }

    fun syncCaptainNameIfMissing(
        captainId: String,
        name: String,
        syncCaptainNode: Boolean = true,
        syncKycNode: Boolean = true
    ) {
        val cleanId = captainId.trim()
        val cleanName = name.trim().take(80)
        if (cleanId.isBlank() || cleanName.isBlank()) return
        val key = "$cleanId|$cleanName|$syncCaptainNode|$syncKycNode"
        if (!healedCaptainNameIds.add(key)) return
        viewModelScope.launch {
            val res = repository.syncCaptainNameIfMissing(
                captainId = cleanId,
                name = cleanName,
                syncCaptainNode = syncCaptainNode,
                syncKycNode = syncKycNode
            )
            if (res.isFailure) {
                healedCaptainNameIds.remove(key)
            }
        }
    }

    /**
     * Handles the outcome of the mandatory On-Duty Live Selfie & automatic ML Kit face verification.
     * - Saves ONLY verified selfie records to Firebase (auto-deleted after 24 hours).
     * - Failed selfie attempts are never stored in `duty_selfie_logs`.
     * - If matched: automatically enables Captain On-Duty status.
     * - If not matched: keeps On-Duty OFF and displays the exact verification failure error.
     */
    fun handleOnDutySelfieVerificationResult(
        captain: SawariCaptain,
        result: FaceVerificationResult
    ) {
        val effectiveRegisteredSelfie = captain.selfieBase64.ifBlank {
            (currentKycState.value as? UiState.Success)?.data?.selfieBase64.orEmpty()
        }
        val verifiedStrictly = result.matched &&
            result.livenessPassed &&
            result.confidenceScore >= CaptainFaceVerifier.MATCH_CONFIDENCE_THRESHOLD &&
            effectiveRegisteredSelfie.isNotBlank()

        viewModelScope.launch {
            _isBusy.value = true
            if (verifiedStrictly) {
                repository.recordOnDutySelfieLog(
                    captain = captain,
                    matched = true,
                    livenessPassed = true,
                    confidenceScore = result.confidenceScore,
                    failureReason = "",
                    selfieBase64 = result.liveSelfieBase64
                )
                triggerAuto24HourRetentionCleanupIfDue(userUid = null, captainUid = captain.userId)
                val lat = if (BijnorGeoFence.isInsideBijnorBounds(captain.lat, captain.lng)) captain.lat
                else BijnorGeoFence.DISTRICT_CENTER.latitude
                val lng = if (BijnorGeoFence.isInsideBijnorBounds(captain.lat, captain.lng)) captain.lng
                else BijnorGeoFence.DISTRICT_CENTER.longitude
                val campaignActive = globalFreePassCampaign.value.isCurrentlyActive()
                val maxNegLimit = operationsSettings.value.effectiveMaxNegativeLimitInr
                val res = repository.setCaptainOnlineState(
                    captain = captain,
                    goOnline = true,
                    lat = lat,
                    lng = lng,
                    globalFreePassActive = campaignActive,
                    maxNegativeLimitInr = maxNegLimit
                )
                _isBusy.value = false
                res.onSuccess {
                    val pct = (result.confidenceScore * 100.0).toInt()
                    showMessage("Face verified (${pct}%)! You are now On-Duty in Bijnor District.")
                }.onFailure { err ->
                    showMessage(err.localizedMessage ?: "Cannot go On-Duty")
                }
            } else {
                triggerAuto24HourRetentionCleanupIfDue(userUid = null, captainUid = captain.userId)
                _isBusy.value = false
                showMessage(result.reason.ifBlank { CaptainFaceVerifier.FAILURE_USER_MESSAGE })
            }
        }
    }

    fun toggleCaptainOnline(captain: SawariCaptain, goOnline: Boolean) {
        val activeLock = captainActiveOrderLock.value
        val maxNegLimit = operationsSettings.value.effectiveMaxNegativeLimitInr
        if (!goOnline) {
            stopIncomingRideAlert()
        } else if (activeLock != null) {
            showMessage("Complete your active ${activeLock.kind.label} first before searching for new rides.")
            return
        } else if (captain.isBelowNegativeWalletLimit(maxNegLimit)) {
            showMessage("Wallet balance (${captain.formattedPromoWalletBalance}) is below the allowed limit (${formatSignedInr(maxNegLimit)}). Please top up before going On-Duty.")
            return
        } else if (!_captainBatteryState.value.canReceiveNewOrders) {
            val pct = _captainBatteryState.value.levelPercent
            showMessage("Low battery ($pct%). Charge phone to $MIN_CAPTAIN_BATTERY_PERCENT_FOR_ORDERS%+ or plug in a charger to go On-Duty.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            var effectiveCaptain = captain
            if (goOnline && captain.needsQueuedPassAutoActivation()) {
                val autoRes = growthRepository.activateNextQueuedDutyPassIfExpired(captain.userId)
                autoRes.getOrNull()?.let { activated ->
                    effectiveCaptain = captain.copy(
                        activeDutyPass = activated,
                        dutyPassExpiresAt = activated.expiresAt,
                        dutyPassPaused = false,
                        dutyPassRemainingMs = 0L,
                        queuedDutyPasses = captain.queuedDutyPasses.filterNot { it.id == activated.id }
                    )
                    showMessage("Standby pass '${activated.planName}' activated automatically!")
                }
            }
            val lat = if (BijnorGeoFence.isInsideBijnorBounds(effectiveCaptain.lat, effectiveCaptain.lng)) effectiveCaptain.lat
            else BijnorGeoFence.DISTRICT_CENTER.latitude
            val lng = if (BijnorGeoFence.isInsideBijnorBounds(effectiveCaptain.lat, effectiveCaptain.lng)) effectiveCaptain.lng
            else BijnorGeoFence.DISTRICT_CENTER.longitude
            val campaignActive = globalFreePassCampaign.value.isCurrentlyActive()
            val res = repository.setCaptainOnlineState(
                captain = effectiveCaptain,
                goOnline = goOnline,
                lat = lat,
                lng = lng,
                globalFreePassActive = campaignActive,
                maxNegativeLimitInr = maxNegLimit
            )
            _isBusy.value = false
            res.onSuccess {
                showMessage(if (goOnline) "You are now Online in Bijnor District." else "You are now Offline.")
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "Cannot change online status")
            }
        }
    }

    fun acceptIncomingDispatch(request: DispatchRequest, captain: SawariCaptain) {
        stopIncomingRideAlert()
        checkCaptainCanAcceptNewOrder()?.let { blockMsg ->
            showMessage(blockMsg)
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val campaignActive = globalFreePassCampaign.value.isCurrentlyActive()
            val maxNegLimit = operationsSettings.value.effectiveMaxNegativeLimitInr
            val res = repository.acceptDispatchRequest(
                request = request,
                captain = captain,
                globalFreePassActive = campaignActive,
                maxNegativeLimitInr = maxNegLimit
            )
            _isBusy.value = false
            res.onSuccess {
                showMessage("Ride accepted! Head to Pickup and verify 4-digit OTP.")
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "Could not accept ride")
            }
        }
    }

    fun rejectIncomingDispatch(requestId: String, captainId: String) {
        stopIncomingRideAlert()
        viewModelScope.launch {
            repository.rejectDispatchRequest(requestId, captainId)
        }
    }

    fun markCaptainArrivedAtPickup(ride: SawariRide) {
        viewModelScope.launch {
            _isBusy.value = true
            val settings = fareSettings.value
            val res = repository.markCaptainArrivedAtPickup(
                rideId = ride.id,
                freeWaitingMinutes = settings.freeWaitingMinutes,
                waitingChargePerMin = settings.waitingChargePerMinuteInr
            )
            _isBusy.value = false
            res.onSuccess {
                showMessage("Marked arrived! ${settings.freeWaitingMinutes}-min free waiting timer started (₹${settings.waitingChargePerMinuteInr}/min after).")
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "Could not mark arrival")
            }
        }
    }

    fun verifyRideStartOtp(
        ride: SawariRide,
        otp: String,
        captain: SawariCaptain,
        onResult: (Result<Long>) -> Unit = {}
    ) {
        if (!requireLiveInternetOrWarn("Verifying ride OTP")) {
            onResult(Result.failure(IllegalStateException("Live internet connection required.")))
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val settings = fareSettings.value
            val res = repository.startRideWithOtp(
                ride = ride,
                enteredOtp = otp,
                freeWaitingMinutes = if (ride.arrivedAtPickupAt > 0L) ride.freeWaitingMinutes else settings.freeWaitingMinutes,
                waitingChargePerMin = if (ride.arrivedAtPickupAt > 0L) ride.waitingChargeRatePerMin else settings.waitingChargePerMinuteInr
            )
            _isBusy.value = false
            res.onSuccess { outcome ->
                val walletNote = if (outcome.walletDeductedInr > 0L) " (₹${outcome.walletDeductedInr} paid via Wallet)" else ""
                val waitingNote = if (outcome.waitingChargeInr > 0L) " (+₹${outcome.waitingChargeInr} waiting fee added)" else ""
                showMessage("OTP verified! Ride started toward Drop location.$walletNote$waitingNote")
            }.onFailure { err ->
                showMessage(err.localizedMessage?.takeIf { it.isNotBlank() } ?: "Invalid OTP")
            }
            onResult(res.map { it.waitingChargeInr })
        }
    }

    fun markReachedDropLocation(rideId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.markReachedDropLocation(rideId)
            _isBusy.value = false
            res.onSuccess {
                showMessage("Reached drop location! Tap Complete Ride to open Payment Summary.")
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "Failed to update drop arrival")
            }
        }
    }

    fun proceedToRidePayment(rideId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.markAwaitingPayment(rideId)
            _isBusy.value = false
            res.onSuccess {
                showMessage("Payment summary synced with Passenger. Collect fare & tap Collect Amount.")
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "Failed to open payment summary")
            }
        }
    }

    fun collectAmountAndCompleteRide(rideId: String) {
        if (!requireLiveInternetOrWarn("Completing ride settlement")) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.completeRide(rideId)
            _isBusy.value = false
            res.onSuccess { outcome ->
                _lastCompletedRideBill.value = outcome
                viewModelScope.launch {
                    retentionCleaner.cleanupFinishedRideTracking(rideId)
                }
                val parts = mutableListOf("Ride settled!")
                if (outcome.walletCreditedInr > 0L) {
                    parts.add("₹${outcome.walletCreditedInr} credited to your wallet.")
                }
                if (outcome.promoCreditedInr > 0L) {
                    parts.add("₹${outcome.promoCreditedInr} Promo Bonus credited.")
                }
                if (outcome.platformFeeAdjustedInr > 0L && outcome.cashToCollectInr > 0L) {
                    parts.add("₹${outcome.platformFeeAdjustedInr} deducted from your wallet (Cash ride).")
                }
                if (outcome.autoOffDutyTriggered) {
                    parts.add("Auto Off-Duty: Wallet (${formatSignedInr(outcome.newCaptainWalletBalance)}) crossed limit (${formatSignedInr(outcome.maxNegativeLimitInr)}). Top up to go On-Duty again.")
                }
                if (outcome.challengeRewardGranted) {
                    parts.add("Ride Challenge Met — 24h Free Duty Pass unlocked!")
                }
                showMessage(parts.joinToString(" "))
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "Failed to confirm payment collection")
            }
        }
    }

    fun requestRideOnlineRazorpayPayment(
        rideId: String,
        amountInr: Long,
        onGatewayQrReady: (String?) -> Unit = {}
    ) {
        if (!requireLiveInternetOrWarn("Online payment")) return
        viewModelScope.launch {
            repository.requestRideOnlineRazorpayPayment(rideId)
            val backendUrlOverride = operationsSettings.value.razorpayBackendUrl
            val qrRes = SawariRazorpayHelper.createBackendPaymentQrIfConfigured(
                referenceId = rideId,
                amountInr = amountInr.coerceAtLeast(1L),
                purposeTag = "RIDE_ONLINE_PAYMENT",
                backendUrlOverride = backendUrlOverride
            )
            onGatewayQrReady(qrRes.getOrNull()?.qrPayload)
        }
    }

    /**
     * Shows the Captain's Completed Ride Earnings Popup automatically when the passenger
     * completes online payment (e.g. Razorpay) from their phone while Captain is waiting.
     */
    fun presentCompletedRideBillFromSyncedRide(ride: SawariRide, captain: SawariCaptain) {
        if (_lastCompletedRideBill.value?.ride?.id == ride.id) return
        val hasDutyPassWaiver = captain.hasDutyPassCommissionWaiver(
            globalFreePassActive = globalFreePassCampaign.value.isCurrentlyActive()
        )
        val ops = operationsSettings.value.forCaptainDutyPassStatus(hasDutyPassWaiver)
        val onlineCredited = ride.captainOnlineCreditInr.takeIf { it > 0L }
            ?: if (ride.isOnlinePaidRide) {
                ops.resolveOnlineRideCaptainCreditInr(ride.totalOnlineOrWalletPaidInr, ride.platformFeeInr)
            } else 0L
        val cashDebited = ride.captainCashDebitInr.takeIf { it > 0L }
            ?: if (!ride.isOnlinePaidRide && ride.effectiveCashToPayInr > 0L) {
                ops.resolveCashRideWalletDebitInr(ride.effectiveCashToPayInr, ride.platformFeeInr)
            } else 0L
        val sawariRetained = ride.sawariCommissionInr.takeIf { it > 0L }
            ?: if (ride.isOnlinePaidRide) {
                (ride.totalOnlineOrWalletPaidInr - onlineCredited).coerceAtLeast(0L)
            } else {
                cashDebited
            }
        val netEarning = ride.netSettledCaptainEarningInr
        _lastCompletedRideBill.value = RideCompletionOutcome(
            ride = ride,
            promoCreditedInr = ride.discountInr,
            walletCreditedInr = onlineCredited,
            cashToCollectInr = ride.effectiveCashToPayInr,
            platformFeeAdjustedInr = cashDebited,
            sawariRetainedInr = sawariRetained,
            captainEarningInr = ride.effectiveCaptainEarningInr,
            captainNetRideEarningInr = netEarning,
            isOnlineSettled = ride.isOnlinePaidRide,
            paymentMethodLabel = ride.paymentMethodDisplayLabel,
            newCaptainWalletBalance = captain.promoWalletBalance,
            maxNegativeLimitInr = ops.effectiveMaxNegativeLimitInr,
            emergencyEnded = ride.emergencyEnded
        )
    }

    fun emergencyEndActiveRide(rideId: String, reason: String) {
        val cleanReason = reason.trim()
        if (cleanReason.isEmpty()) {
            showMessage("Please select or enter a reason for Emergency End Trip.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.completeRide(
                rideId = rideId,
                emergencyEnd = true,
                emergencyReason = cleanReason
            )
            _isBusy.value = false
            res.onSuccess { outcome ->
                _lastCompletedRideBill.value = outcome
                viewModelScope.launch {
                    retentionCleaner.cleanupFinishedRideTracking(rideId)
                }
                val walletNote = if (outcome.walletCreditedInr > 0L) " ₹${outcome.walletCreditedInr} added to your Wallet." else ""
                val offDutyNote = if (outcome.autoOffDutyTriggered) {
                    " Switched Off-Duty (wallet ${formatSignedInr(outcome.newCaptainWalletBalance)} below ${formatSignedInr(outcome.maxNegativeLimitInr)})."
                } else ""
                showMessage("Trip ended early ($cleanReason). Logged for Admin review.$walletNote$offDutyNote")
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "Failed to end trip early")
            }
        }
    }

    private fun triggerAuto24HourRetentionCleanupIfDue(
        userUid: String?,
        captainUid: String?
    ) {
        val nowMillis = System.currentTimeMillis()
        val lastRunMillis = sessionPrefs?.getLong("sawari_auto_24h_cleanup_last_run", 0L) ?: 0L
        if (lastRunMillis > 0L && (nowMillis - lastRunMillis) < AUTO_CLEANUP_THROTTLE_MS) {
            return
        }
        sessionPrefs?.edit()?.putLong("sawari_auto_24h_cleanup_last_run", nowMillis)?.apply()
        viewModelScope.launch {
            retentionCleaner.run24HourCleanupSweep(
                activeUserUid = userUid,
                activeCaptainUid = captainUid,
                nowMillis = nowMillis
            ).onSuccess { summary ->
                if (summary.totalActions > 0) {
                    Log.d("SawariRetention", "24h auto-cleanup completed: $summary")
                }
            }.onFailure { err ->
                Log.w("SawariRetention", "24h auto-cleanup skipped/failed", err)
            }
        }
    }

    fun dismissCompletedRideBill() {
        _lastCompletedRideBill.value = null
    }

    // ---- HELP & SUPPORT COMPLAINT & DUAL CHAT ACTIONS ----

    fun openUserSupport(preselectedRide: SawariRide? = null) {
        val uid = _activeUserPhone.value.orEmpty()
        if (preselectedRide != null && uid.isNotBlank()) {
            val existingOpen = userComplaints.value.firstOrNull {
                it.isOpen && it.rideId == preselectedRide.id && it.reporterUid == uid
            }
            if (existingOpen != null) {
                _preselectedComplaintRide.value = null
                _currentRole.value = AppRole.USER_SUPPORT
                openSupportTicketChat(existingOpen.id, "userChat", "user")
                showMessage("Opening your existing open ticket ${existingOpen.ticketNumber} for this ride.")
                return
            }
        }
        _activeSupportTicketId.value = null
        _preselectedComplaintRide.value = preselectedRide
        _currentRole.value = AppRole.USER_SUPPORT
    }

    fun openCaptainSupport(preselectedRide: SawariRide? = null) {
        activeOrderNavigationBlockMessage(AppRole.CAPTAIN_SUPPORT)?.let { showMessage(it); return }
        val uid = _activeCaptainPhone.value.orEmpty()
        if (preselectedRide != null && uid.isNotBlank()) {
            val existingOpen = captainComplaints.value.firstOrNull {
                it.isOpen && it.rideId == preselectedRide.id && it.reporterUid == uid
            }
            if (existingOpen != null) {
                _preselectedComplaintRide.value = null
                _currentRole.value = AppRole.CAPTAIN_SUPPORT
                openSupportTicketChat(existingOpen.id, "captainChat", "captain")
                showMessage("Opening your existing open ticket ${existingOpen.ticketNumber} for this ride.")
                return
            }
        }
        _activeSupportTicketId.value = null
        _preselectedComplaintRide.value = preselectedRide
        _currentRole.value = AppRole.CAPTAIN_SUPPORT
    }

    fun clearPreselectedComplaintRide() {
        _preselectedComplaintRide.value = null
    }

    fun openSupportTicketChat(complaintId: String, channel: String, readerRole: String) {
        val safeChannel = if (channel == "captainChat") "captainChat" else "userChat"
        _activeSupportChannel.value = safeChannel
        _activeSupportTicketId.value = complaintId
        viewModelScope.launch {
            supportRepository.markChatRead(complaintId, readerRole, safeChannel)
        }
    }

    fun closeSupportTicketChat() {
        _activeSupportTicketId.value = null
    }

    fun submitSupportComplaint(
        reporterRole: String,
        reporterUser: SawariUser? = null,
        reporterCaptain: SawariCaptain? = null,
        ride: SawariRide? = null,
        reason: String,
        description: String,
        proofImageBase64: String = "",
        onTicketOpened: (SupportComplaint) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = supportRepository.createComplaint(
                reporterRole = reporterRole,
                reporterUser = reporterUser,
                reporterCaptain = reporterCaptain,
                ride = ride,
                reason = reason,
                description = description,
                proofImageBase64 = proofImageBase64
            )
            _isBusy.value = false
            res.onSuccess { outcome ->
                _preselectedComplaintRide.value = null
                val channel = if (reporterRole.equals("captain", ignoreCase = true)) "captainChat" else "userChat"
                when (outcome) {
                    is CreateComplaintResult.Created -> {
                        showMessage("Ticket ${outcome.complaint.ticketNumber} created! You can chat with Admin below.")
                        openSupportTicketChat(outcome.complaint.id, channel, reporterRole.lowercase())
                        onTicketOpened(outcome.complaint)
                    }
                    is CreateComplaintResult.ExistingOpenTicket -> {
                        showMessage("You already have an open ticket (${outcome.complaint.ticketNumber}) for this ride. Opening chat.")
                        openSupportTicketChat(outcome.complaint.id, channel, reporterRole.lowercase())
                        onTicketOpened(outcome.complaint)
                    }
                }
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "Could not submit complaint")
            }
        }
    }

    fun sendSupportChatMessage(
        complaintId: String,
        channel: String,
        senderUid: String,
        senderRole: String,
        senderName: String,
        text: String,
        imageBase64: String = ""
    ) {
        viewModelScope.launch {
            val res = supportRepository.sendTicketMessage(
                complaintId = complaintId,
                channel = channel,
                senderUid = senderUid,
                senderRole = senderRole,
                senderName = senderName,
                text = text,
                imageBase64 = imageBase64
            )
            res.onFailure {
                showMessage(it.localizedMessage ?: "Failed to send support message")
            }
        }
    }

    fun markSupportChatRead(complaintId: String, readerRole: String, channel: String) {
        viewModelScope.launch {
            supportRepository.markChatRead(complaintId, readerRole, channel)
        }
    }

    // ---- CAPTAIN DUTY PASS & UPI PAYMENT ACTIONS ----

    fun openCaptainDutyPass() {
        activeOrderNavigationBlockMessage(AppRole.CAPTAIN_DUTY_PASS)?.let { showMessage(it); return }
        _currentRole.value = AppRole.CAPTAIN_DUTY_PASS
    }

    private val inFlightDutyPassActivations = mutableSetOf<String>()

    fun checkAndActivateQueuedDutyPassIfExpired(
        captain: SawariCaptain,
        onActivated: (CaptainDutyPassEntry) -> Unit = {}
    ) {
        if (captain.userId.isBlank() || !captain.needsQueuedPassAutoActivation()) return
        if (!inFlightDutyPassActivations.add(captain.userId)) return
        viewModelScope.launch {
            try {
                val res = growthRepository.activateNextQueuedDutyPassIfExpired(captain.userId)
                res.getOrNull()?.let { activated ->
                    showMessage("Standby pass '${activated.planName}' is now active automatically!")
                    onActivated(activated)
                }
            } finally {
                inFlightDutyPassActivations.remove(captain.userId)
            }
        }
    }

    fun captainActivateFreeTrial(captain: SawariCaptain, plan: DutyPassPlan) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.activateCaptainFreeTrial(captain, plan)
            _isBusy.value = false
            res.onSuccess { outcome ->
                if (outcome.wasQueued) {
                    showMessage("${plan.name} added to Standby Queue (#${outcome.queuePosition})! Auto-activates when your current pass expires.")
                } else {
                    showMessage("${plan.name} activated immediately! You can now go Online.")
                }
            }.onFailure {
                showMessage(it.localizedMessage ?: "Could not activate Free Trial")
            }
        }
    }

    fun captainSubmitDutyPassPayment(
        captain: SawariCaptain,
        plan: DutyPassPlan,
        utrNumber: String,
        screenshotBase64: String,
        onSubmitted: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.submitDutyPassRequest(captain, plan, utrNumber, screenshotBase64)
            _isBusy.value = false
            res.onSuccess {
                onSubmitted()
                showMessage("Payment proof submitted! Admin will verify UTR & activate your Duty Pass shortly.")
            }.onFailure {
                showMessage(it.localizedMessage ?: "Could not submit payment proof")
            }
        }
    }

    fun selectCaptainTab(tab: CaptainMainTab) {
        val lock = captainActiveOrderLock.value
        if (lock != null) {
            if (lock.kind == CaptainActiveOrderKind.REGULAR_RIDE) {
                _activeCaptainTab.value = CaptainMainTab.SEARCH_RIDE
                _currentRole.value = AppRole.CAPTAIN_DASHBOARD
            } else {
                openCaptainServiceOrders(initialTab = lock.kind.serviceTabIndex ?: 1)
                showMessage("Complete your active ${lock.kind.label} first.")
            }
            return
        }
        _activeCaptainTab.value = tab
        if (_currentRole.value != AppRole.CAPTAIN_DASHBOARD) {
            _currentRole.value = AppRole.CAPTAIN_DASHBOARD
        }
    }

    fun markCaptainNotificationRead(notificationId: String) {
        val uid = _activeCaptainPhone.value ?: _verifiedCaptain.value?.userId ?: return
        viewModelScope.launch {
            repository.markCaptainNotificationRead(uid, notificationId)
        }
    }

    fun dismissCaptainNotification(notificationId: String) {
        val uid = _activeCaptainPhone.value ?: _verifiedCaptain.value?.userId ?: return
        viewModelScope.launch {
            repository.dismissCaptainNotification(uid, notificationId)
        }
    }

    // ---- CAPTAIN PROMO WALLET ACTIONS ----

    fun openCaptainPromoWallet() {
        activeOrderNavigationBlockMessage(AppRole.CAPTAIN_DASHBOARD)?.let { showMessage(it); return }
        if (captainActiveOrderLock.value != null) {
            showMessage("Complete your active order first.")
            return
        }
        _activeCaptainTab.value = CaptainMainTab.WALLET
        _currentRole.value = AppRole.CAPTAIN_DASHBOARD
    }

    fun captainBuyDutyPassFromWallet(
        captain: SawariCaptain,
        plan: DutyPassPlan,
        returnToDashboardOnSuccess: Boolean = false
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = growthRepository.buyDutyPassWithPromoWallet(captain, plan)
            _isBusy.value = false
            res.onSuccess { outcome ->
                if (outcome.wasQueued) {
                    showMessage("${plan.name} added to Standby Queue (#${outcome.queuePosition})! ₹${plan.activePrice} deducted — auto-activates when your active pass expires.")
                } else {
                    showMessage("${plan.name} activated immediately! ₹${plan.activePrice} deducted from Captain Wallet.")
                }
                if (returnToDashboardOnSuccess) {
                    _currentRole.value = AppRole.CAPTAIN_DASHBOARD
                }
            }.onFailure {
                showMessage(it.localizedMessage ?: "Could not activate Duty Pass from wallet")
            }
        }
    }

    // ---- RAZORPAY AUTOMATED PAYMENT GATEWAY (Captain Wallet, User Wallet, User Ride Online) ----

    private var activeRazorpayPurpose: RazorpayCheckoutPurpose? = null
    private var activeRazorpayOrderId: String? = null
    private var activeRazorpayOnSuccess: (() -> Unit)? = null

    fun startCaptainRazorpayTopUp(
        activity: Activity,
        captain: SawariCaptain,
        amountInr: Long,
        onSuccess: () -> Unit = {}
    ) {
        launchRazorpayPurpose(
            activity = activity,
            purpose = RazorpayCheckoutPurpose.CaptainWalletTopUp(captain = captain, amountInr = amountInr),
            onSuccess = onSuccess
        )
    }

    fun startUserRazorpayTopUp(
        activity: Activity,
        user: SawariUser,
        amountInr: Long,
        onSuccess: () -> Unit = {}
    ) {
        launchRazorpayPurpose(
            activity = activity,
            purpose = RazorpayCheckoutPurpose.UserWalletTopUp(user = user, amountInr = amountInr),
            onSuccess = onSuccess
        )
    }

    fun startUserRideRazorpayPayment(
        activity: Activity,
        ride: SawariRide,
        user: SawariUser,
        amountInr: Long,
        onSuccess: () -> Unit = {}
    ) {
        launchRazorpayPurpose(
            activity = activity,
            purpose = RazorpayCheckoutPurpose.UserRideOnlinePayment(ride = ride, user = user, amountInr = amountInr),
            onSuccess = onSuccess
        )
    }

    fun startUserParcelRazorpayPayment(
        activity: Activity,
        parcel: ParcelDeliveryOrder,
        user: SawariUser,
        onSuccess: () -> Unit = {}
    ) {
        if (parcel.captainUid.isBlank()) {
            showMessage("Wait for a Captain to accept your parcel before paying online.")
            return
        }
        if (parcel.isPaidOnline) {
            showMessage("This parcel is already paid online.")
            return
        }
        launchRazorpayPurpose(
            activity = activity,
            purpose = RazorpayCheckoutPurpose.UserServiceOrderOnlinePayment(
                serviceKind = ServiceOrderKind.PARCEL,
                orderId = parcel.id,
                captainUid = parcel.captainUid,
                user = user,
                amountInr = parcel.fareInr,
                titleLabel = "Parcel (${parcel.itemCategory})"
            ),
            onSuccess = onSuccess
        )
    }

    fun startUserScheduledRideRazorpayPayment(
        activity: Activity,
        booking: ScheduledRideBooking,
        user: SawariUser,
        onSuccess: () -> Unit = {}
    ) {
        if (booking.assignedCaptainUid.isBlank()) {
            showMessage("Wait for a Captain to accept your scheduled ride before paying online.")
            return
        }
        if (booking.isPaidOnline) {
            showMessage("This scheduled ride is already paid online.")
            return
        }
        launchRazorpayPurpose(
            activity = activity,
            purpose = RazorpayCheckoutPurpose.UserServiceOrderOnlinePayment(
                serviceKind = ServiceOrderKind.SCHEDULED_RIDE,
                orderId = booking.id,
                captainUid = booking.assignedCaptainUid,
                user = user,
                amountInr = booking.estimatedFareInr,
                titleLabel = "Scheduled Ride"
            ),
            onSuccess = onSuccess
        )
    }

    fun startUserRentalRazorpayPayment(
        activity: Activity,
        booking: RentalOutstationBooking,
        user: SawariUser,
        onSuccess: () -> Unit = {}
    ) {
        if (booking.captainUid.isBlank()) {
            showMessage("Wait for a Captain to accept your booking before paying online.")
            return
        }
        if (booking.isPaidOnline) {
            showMessage("This booking is already paid online.")
            return
        }
        launchRazorpayPurpose(
            activity = activity,
            purpose = RazorpayCheckoutPurpose.UserServiceOrderOnlinePayment(
                serviceKind = ServiceOrderKind.RENTAL_OUTSTATION,
                orderId = booking.id,
                captainUid = booking.captainUid,
                user = user,
                amountInr = booking.fareInr,
                titleLabel = booking.packageTitle.ifBlank { "Rental / Outstation" }
            ),
            onSuccess = onSuccess
        )
    }

    private var activeRazorpayBackendUrl: String? = null

    private fun launchRazorpayPurpose(
        activity: Activity,
        purpose: RazorpayCheckoutPurpose,
        onSuccess: () -> Unit
    ) {
        if (!requireLiveInternetOrWarn("Online payment")) return
        val amountError = SawariRazorpayHelper.validatePurposeAmount(purpose)
        if (amountError != null) {
            showMessage(amountError)
            return
        }
        val ops = operationsSettings.value
        val keyId = SawariRazorpayHelper.resolveEffectiveKeyId(ops.razorpayKeyId)
        if (!SawariRazorpayHelper.isValidRazorpayKeyId(keyId)) {
            showMessage("Razorpay Key ID is not configured yet. Please add a valid Key ID (rzp_test_... or rzp_live_...) in Admin Panel.")
            return
        }
        val backendUrlOverride = ops.razorpayBackendUrl

        viewModelScope.launch {
            _isBusy.value = true
            val orderRes = SawariRazorpayHelper.createBackendOrderIfConfigured(
                purpose = purpose,
                backendUrlOverride = backendUrlOverride
            )
            _isBusy.value = false

            orderRes.onFailure { err ->
                showMessage(err.localizedMessage ?: "Could not initialize Razorpay payment order.")
                return@launch
            }

            val orderInit = orderRes.getOrNull() ?: return@launch
            val options = runCatching {
                SawariRazorpayHelper.buildCheckoutOptions(
                    purpose = purpose,
                    orderId = orderInit.orderId
                )
            }.getOrElse { err ->
                showMessage(err.localizedMessage ?: "Invalid Razorpay payment options.")
                return@launch
            }

            activeRazorpayPurpose = purpose
            activeRazorpayOrderId = orderInit.orderId
            activeRazorpayOnSuccess = onSuccess
            activeRazorpayBackendUrl = backendUrlOverride

            val launchRes = SawariRazorpayHelper.launchCheckout(
                activity = activity,
                keyId = keyId,
                options = options
            )
            launchRes.onFailure { err ->
                activeRazorpayPurpose = null
                activeRazorpayOrderId = null
                activeRazorpayOnSuccess = null
                activeRazorpayBackendUrl = null
                showMessage(err.localizedMessage ?: "Could not open Razorpay Checkout.")
            }
        }
    }

    fun handleRazorpayPaymentSuccess(
        razorpayPaymentId: String?,
        orderId: String?,
        signature: String?
    ) {
        val purpose = activeRazorpayPurpose
        val expectedOrderId = orderId?.takeIf { it.isNotBlank() } ?: activeRazorpayOrderId.orEmpty()
        val onSuccessCallback = activeRazorpayOnSuccess
        val backendUrlOverride = activeRazorpayBackendUrl
        activeRazorpayPurpose = null
        activeRazorpayOrderId = null
        activeRazorpayOnSuccess = null
        activeRazorpayBackendUrl = null

        val cleanPaymentId = razorpayPaymentId?.trim().orEmpty()
        if (purpose == null || cleanPaymentId.isBlank()) {
            showMessage("Razorpay payment received without active checkout session.")
            return
        }

        viewModelScope.launch {
            _isBusy.value = true
            val verifyRes = SawariRazorpayHelper.verifyPaymentWithBackendIfConfigured(
                purpose = purpose,
                razorpayPaymentId = cleanPaymentId,
                razorpayOrderId = expectedOrderId,
                razorpaySignature = signature.orEmpty(),
                backendUrlOverride = backendUrlOverride
            )
            if (verifyRes.isFailure) {
                _isBusy.value = false
                showMessage(verifyRes.exceptionOrNull()?.localizedMessage ?: "Razorpay payment verification failed.")
                return@launch
            }
            val verificationMode = verifyRes.getOrDefault("CLIENT_CHECKOUT")

            when (purpose) {
                is RazorpayCheckoutPurpose.CaptainWalletTopUp -> {
                    val creditRes = growthRepository.creditCaptainWalletFromRazorpay(
                        captain = purpose.captain,
                        amountInr = purpose.amountInr,
                        razorpayPaymentId = cleanPaymentId,
                        razorpayOrderId = expectedOrderId,
                        verificationMode = verificationMode
                    )
                    _isBusy.value = false
                    creditRes.onSuccess {
                        onSuccessCallback?.invoke()
                        showMessage("₹${purpose.amountInr} added instantly to your Captain Wallet via Razorpay! (ID: $cleanPaymentId)")
                    }.onFailure { err ->
                        showMessage(err.localizedMessage ?: "Payment captured ($cleanPaymentId), but wallet credit failed.")
                    }
                }

                is RazorpayCheckoutPurpose.UserWalletTopUp -> {
                    val creditRes = growthRepository.creditUserWalletFromRazorpay(
                        user = purpose.user,
                        amountInr = purpose.amountInr,
                        razorpayPaymentId = cleanPaymentId,
                        razorpayOrderId = expectedOrderId,
                        verificationMode = verificationMode
                    )
                    _isBusy.value = false
                    creditRes.onSuccess {
                        onSuccessCallback?.invoke()
                        showMessage("₹${purpose.amountInr} added instantly to your Sawari Wallet via Razorpay! (ID: $cleanPaymentId)")
                    }.onFailure { err ->
                        showMessage(err.localizedMessage ?: "Payment captured ($cleanPaymentId), but wallet credit failed.")
                    }
                }

                is RazorpayCheckoutPurpose.UserRideOnlinePayment -> {
                    val settleRes = repository.recordRideOnlineRazorpayPaymentAndComplete(
                        rideId = purpose.ride.id,
                        user = purpose.user,
                        amountInr = purpose.amountInr,
                        razorpayPaymentId = cleanPaymentId,
                        razorpayOrderId = expectedOrderId,
                        verificationMode = verificationMode
                    )
                    _isBusy.value = false
                    settleRes.onSuccess {
                        onSuccessCallback?.invoke()
                        viewModelScope.launch {
                            retentionCleaner.cleanupFinishedRideTracking(purpose.ride.id)
                        }
                        showMessage("₹${purpose.amountInr} paid online via Razorpay! Ride completed & Captain wallet settled automatically.")
                    }.onFailure { err ->
                        showMessage(err.localizedMessage ?: "Online payment captured ($cleanPaymentId), but ride settlement failed.")
                    }
                }

                is RazorpayCheckoutPurpose.UserServiceOrderOnlinePayment -> {
                    when (purpose.serviceKind) {
                        ServiceOrderKind.PARCEL -> {
                            val payRes = extensionRepository.recordParcelOnlineRazorpayPayment(
                                orderId = purpose.orderId,
                                user = purpose.user,
                                amountInr = purpose.amountInr,
                                razorpayPaymentId = cleanPaymentId,
                                razorpayOrderId = expectedOrderId,
                                verificationMode = verificationMode
                            )
                            _isBusy.value = false
                            payRes.onSuccess {
                                onSuccessCallback?.invoke()
                                showMessage("₹${purpose.amountInr} paid online via Razorpay! Captain ko cash mat dein — Drop Photo ke baad unke wallet mein auto credit ho jayega.")
                            }.onFailure { err ->
                                showMessage(err.localizedMessage ?: "Online payment captured ($cleanPaymentId), but parcel update failed.")
                            }
                        }

                        ServiceOrderKind.SCHEDULED_RIDE -> {
                            val settleRes = extensionRepository.recordScheduledRideOnlineRazorpayPaymentAndComplete(
                                bookingId = purpose.orderId,
                                user = purpose.user,
                                amountInr = purpose.amountInr,
                                razorpayPaymentId = cleanPaymentId,
                                razorpayOrderId = expectedOrderId,
                                verificationMode = verificationMode
                            )
                            _isBusy.value = false
                            settleRes.onSuccess {
                                onSuccessCallback?.invoke()
                                showMessage("₹${purpose.amountInr} paid online via Razorpay! Scheduled Ride completed & Captain wallet settled automatically.")
                            }.onFailure { err ->
                                showMessage(err.localizedMessage ?: "Online payment captured ($cleanPaymentId), but scheduled ride settlement failed.")
                            }
                        }

                        ServiceOrderKind.RENTAL_OUTSTATION -> {
                            val settleRes = extensionRepository.recordRentalOnlineRazorpayPaymentAndComplete(
                                bookingId = purpose.orderId,
                                user = purpose.user,
                                amountInr = purpose.amountInr,
                                razorpayPaymentId = cleanPaymentId,
                                razorpayOrderId = expectedOrderId,
                                verificationMode = verificationMode
                            )
                            _isBusy.value = false
                            settleRes.onSuccess {
                                onSuccessCallback?.invoke()
                                showMessage("₹${purpose.amountInr} paid online via Razorpay! Rental/Outstation trip completed & Captain wallet settled automatically.")
                            }.onFailure { err ->
                                showMessage(err.localizedMessage ?: "Online payment captured ($cleanPaymentId), but rental settlement failed.")
                            }
                        }
                    }
                }
            }
        }
    }

    fun handleRazorpayPaymentError(code: Int, description: String?) {
        activeRazorpayPurpose = null
        activeRazorpayOrderId = null
        activeRazorpayOnSuccess = null
        val cleaned = description?.trim().orEmpty()
        val msg = when {
            cleaned.contains("cancel", ignoreCase = true) || code == 2 -> "Razorpay payment cancelled."
            cleaned.isNotBlank() && !cleaned.startsWith("{") -> "Payment failed: $cleaned"
            else -> "Razorpay payment was not completed (code $code). Please try again."
        }
        showMessage(msg)
    }

    fun captainRequestPromoPayout(
        captain: SawariCaptain,
        captainUpiId: String,
        amount: Long,
        onSubmitted: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = growthRepository.submitPromoPayoutRequest(captain, captainUpiId, amount)
            _isBusy.value = false
            res.onSuccess {
                onSubmitted()
                showMessage("Weekly payout request of ₹$amount submitted for Admin approval.")
            }.onFailure {
                showMessage(it.localizedMessage ?: "Could not submit payout request")
            }
        }
    }

    // ---- REAL-TIME SAFETY RADAR SYSTEM (/safetyAlerts/{alertId}) ----

    fun triggerSafetyRadarAlert(
        ride: SawariRide,
        alertType: String,
        triggeredBy: String,
        latitude: Double,
        longitude: Double
    ) {
        viewModelScope.launch {
            val alert = SafetyAlert(
                rideId = ride.id,
                alertType = alertType,
                triggeredBy = triggeredBy,
                passengerName = ride.passengerName,
                passengerPhone = ride.passengerPhone,
                captainName = ride.captainName,
                captainPhone = ride.captainPhone,
                vehicleNumber = ride.captainVehicleNumber,
                latitude = latitude,
                longitude = longitude,
                timestamp = System.currentTimeMillis(),
                status = SAFETY_STATUS_ACTIVE
            )
            val res = safetyRadarRepository.createSafetyAlert(alert)
            res.onSuccess {
                showMessage("Emergency $alertType alert sent to Sawari Admin! Help is being alerted.")
            }.onFailure {
                showMessage(it.localizedMessage ?: "Failed to send emergency alert. Please call 112 immediately.")
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        otpResendTimerJob?.cancel()
        otpResendTimerJob = null
        authStateListener?.let { listener ->
            runCatching { firebaseAuth.removeAuthStateListener(listener) }
        }
        batteryReceiver?.let { receiver ->
            runCatching { appContext?.unregisterReceiver(receiver) }
        }
        batteryReceiver = null
        stopIncomingRideAlert()
    }

    fun submitUserAccountDeletionRequest(
        user: SawariUser,
        reasonCode: String,
        reasonText: String,
        customDetails: String,
        onDone: () -> Unit = {}
    ) {
        if (!requireLiveInternetOrWarn("Internet required to send account deletion request.")) return
        val hasActiveRide = userRides.value.any { it.isRideInProgress() }
        val hasActiveParcel = userParcels.value.any {
            it.status == ServiceBookingStatus.OPEN.wireValue ||
                it.status == ServiceBookingStatus.ACCEPTED.wireValue ||
                it.status == ServiceBookingStatus.PICKED_UP.wireValue
        }
        val hasActiveScheduled = userScheduledRides.value.any {
            it.status == ServiceBookingStatus.SCHEDULED.wireValue ||
                it.status == ServiceBookingStatus.ACCEPTED.wireValue
        }
        val hasActiveRental = userRentalOutstation.value.any {
            it.status == ServiceBookingStatus.OPEN.wireValue ||
                it.status == ServiceBookingStatus.ACCEPTED.wireValue
        }
        if (hasActiveRide || hasActiveParcel || hasActiveScheduled || hasActiveRental) {
            showMessage("Please complete or cancel your active ride/order before requesting account deletion.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.submitAccountDeletionRequest(
                accountRole = "USER",
                uid = user.userId,
                name = user.name,
                phone = user.phone,
                reasonCode = reasonCode,
                reasonText = reasonText,
                customDetails = customDetails,
                walletBalance = user.walletBalance,
                bonusWalletBalance = user.bonusWalletBalance
            )
            _isBusy.value = false
            res.onSuccess {
                showMessage("Account deletion request sent to Admin.")
                onDone()
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "Failed to submit account deletion request.")
            }
        }
    }

    fun cancelUserAccountDeletionRequest(user: SawariUser, onDone: () -> Unit = {}) {
        if (!requireLiveInternetOrWarn("Internet required to cancel request.")) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.cancelAccountDeletionRequest("USER", user.userId)
            _isBusy.value = false
            res.onSuccess {
                showMessage("Account deletion request cancelled.")
                onDone()
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "Failed to cancel request.")
            }
        }
    }

    fun submitCaptainAccountDeletionRequest(
        captain: SawariCaptain,
        reasonCode: String,
        reasonText: String,
        customDetails: String,
        onDone: () -> Unit = {}
    ) {
        if (!requireLiveInternetOrWarn("Internet required to send account deletion request.")) return
        if (captainActiveOrderLock.value != null || captainRides.value.any { it.isRideInProgress() }) {
            showMessage("Please complete your active ride/order before requesting account deletion.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.submitAccountDeletionRequest(
                accountRole = "CAPTAIN",
                uid = captain.userId,
                name = captain.name,
                phone = captain.phone,
                reasonCode = reasonCode,
                reasonText = reasonText,
                customDetails = customDetails,
                vehicleType = captain.vehicleType,
                vehicleNumber = captain.vehicleNumber,
                walletBalance = captain.promoWalletBalance,
                bonusWalletBalance = captain.bonusWalletBalance
            )
            _isBusy.value = false
            res.onSuccess {
                showMessage("Captain account deletion request sent to Admin.")
                onDone()
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "Failed to submit account deletion request.")
            }
        }
    }

    fun cancelCaptainAccountDeletionRequest(captain: SawariCaptain, onDone: () -> Unit = {}) {
        if (!requireLiveInternetOrWarn("Internet required to cancel request.")) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.cancelAccountDeletionRequest("CAPTAIN", captain.userId)
            _isBusy.value = false
            res.onSuccess {
                showMessage("Account deletion request cancelled.")
                onDone()
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "Failed to cancel request.")
            }
        }
    }

    companion object {
        internal const val SESSION_PREFS_NAME = "sawari_session_prefs"
        private const val PREF_ACTIVE_USER_UID = "active_user_uid"
        private const val PREF_ACTIVE_CAPTAIN_UID = "active_captain_uid"
        private const val PREF_LAST_ACTIVE_ROLE = "last_active_role"
        private const val PREF_IS_DIRECT_LOGIN_SESSION = "is_direct_login_session"
        private const val PREF_PENDING_CAPTAIN_NAME = "pending_captain_name"
        private const val PREF_SEEN_CHALLENGE_TS_PREFIX = "seen_challenge_ts_"
        internal const val PREF_APP_THEME = "cached_app_theme"
        internal const val PREF_LOCAL_THEME_OVERRIDE = "local_device_theme_override"

        val Factory: ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                    val app = checkNotNull(extras[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                    val prefs = app.applicationContext.getSharedPreferences(SESSION_PREFS_NAME, Context.MODE_PRIVATE)
                    return SawariViewModel(
                        repository = SawariRepository(),
                        growthRepository = SawariGrowthRepository(),
                        supportRepository = SupportComplaintRepository(),
                        geocodingService = BijnorGeocodingService(app.applicationContext),
                        routingService = BijnorRoutingService(),
                        sessionPrefs = prefs,
                        appContext = app.applicationContext
                    ) as T
                }
            }
    }
}

