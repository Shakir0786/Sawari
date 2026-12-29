package Sawari.com.ui.i18n

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import Sawari.com.model.BookingCategory
import Sawari.com.model.VehicleType
import Sawari.com.ui.theme.CharcoalSurface
import Sawari.com.ui.theme.SawariAmber
import Sawari.com.ui.theme.SawariAmberDark
import Sawari.com.ui.theme.SawariAmberSurface
import Sawari.com.ui.theme.TextPrimary

enum class SawariLanguage(val code: String, val shortLabel: String, val fullLabel: String) {
    ENGLISH("en", "EN", "English"),
    HINDI("hi", "हिन्दी", "हिन्दी");

    fun toggled(): SawariLanguage = if (this == ENGLISH) HINDI else ENGLISH

    companion object {
        fun fromCode(code: String?): SawariLanguage =
            entries.firstOrNull { it.code.equals(code?.trim(), ignoreCase = true) } ?: ENGLISH
    }
}

fun VehicleType.localizedName(language: SawariLanguage): String =
    if (language == SawariLanguage.HINDI) {
        when (this) {
            VehicleType.BIKE -> "बाइक"
            VehicleType.E_RICKSHAW -> "ई-रिक्शा"
            VehicleType.AUTO -> "ऑटो"
            VehicleType.MINI_CAB -> "कार / टैक्सी"
            VehicleType.MINI_TRUCK -> "मिनी ट्रक"
        }
    } else {
        displayName
    }

fun BookingCategory.localizedName(language: SawariLanguage): String =
    if (language == SawariLanguage.HINDI) {
        when (this) {
            BookingCategory.BIKE_TAXI -> "बाइक टैक्सी"
            BookingCategory.E_RICKSHAW_SHARING -> "ई-रिक्शा (शेयरिंग)"
            BookingCategory.E_RICKSHAW_FULL -> "ई-रिक्शा (फुल रिज़र्व)"
            BookingCategory.AUTO_SHARING -> "ऑटो (शेयरिंग)"
            BookingCategory.AUTO_FULL -> "ऑटो (फुल रिज़र्व)"
            BookingCategory.CAR_TAXI -> "कार / टैक्सी (4 सीटर)"
        }
    } else {
        displayName
    }

fun BookingCategory.localizedTagline(language: SawariLanguage): String =
    if (language == SawariLanguage.HINDI) {
        when (this) {
            BookingCategory.BIKE_TAXI -> "तेज़ सोलो बाइक सवारी"
            BookingCategory.E_RICKSHAW_SHARING -> "प्रति सीट किफायती सवारी"
            BookingCategory.E_RICKSHAW_FULL -> "पूरा ई-रिक्शा रिज़र्व"
            BookingCategory.AUTO_SHARING -> "प्रति सीट शेयरिंग ऑटो"
            BookingCategory.AUTO_FULL -> "पूरा प्राइवेट ऑटो"
            BookingCategory.CAR_TAXI -> "आरामदायक 4-सीटर कार"
        }
    } else {
        tagline
    }

/**
 * Interface-backed localization table to avoid JVM's 255-parameter constructor/copy limit
 * that breaks large Kotlin data classes at runtime with ClassFormatError.
 */
@Immutable
interface SawariStrings {
    val language: SawariLanguage
    // Common
    val appTagline: String
    val languageLabel: String
    val switchLanguageAction: String
    val back: String
    val save: String
    val cancel: String
    val close: String
    val yes: String
    val no: String
    val skip: String
    val logout: String
    val homeSwitchMode: String
    val helpAndSupport: String
    val privacyPolicy: String
    val admin: String
    val signUp: String
    val login: String
    // Landing & Admin Login Modal
    val heroSubtitle: String
    val geoFencedBadge: String
    val instantHyperlocalRides: String
    val chooseYourMode: String
    val passengerUserTitle: String
    val passengerUserSubtitle: String
    val captainPartnerTitle: String
    val captainPartnerSubtitle: String
    val bookARideTitle: String
    val bookARideSubtitle: String
    val driveAsCaptainTitle: String
    val driveAsCaptainSubtitle: String
    val districtBadge: String
    val adminLoginTitle: String
    val adminIdLabel: String
    val passwordLabel: String
    val unlockButton: String
    // Authentication (User & Captain)
    val userLoginTitle: String
    val userSignUpTitle: String
    val welcomeBackRider: String
    val createSawariAccount: String
    val userLoginDesc: String
    val userSignUpDesc: String
    val captainLoginTitle: String
    val captainSignUpTitle: String
    val welcomeBackCaptain: String
    val registerSawariCaptain: String
    val captainLoginDesc: String
    val captainSignUpDesc: String
    val fullNameLabel: String
    val captainFullNameLabel: String
    val mobileNumberLabel: String
    val referrerMobileOptional: String
    val referrerFriendPlaceholder: String
    val referrerCaptainLabel: String
    val referrerCaptainPlaceholder: String
    val selectVehicleCategory: String
    val lowSpeedEvTitle: String
    val lowSpeedEvSubtitle: String
    val iAgreeToPrefix: String
    val privacyPolicyConsentPrompt: String
    val sendLoginOtp: String
    val sendSignupOtp: String
    val otpSentPrefix: String
    val changeAction: String
    val enter6DigitOtp: String
    val resendAction: String
    val loginAndContinue: String
    val verifyAndContinue: String
    val submitLogin: String
    val newDeviceOtpTitle: String
    val newDeviceOtpDesc: String
    val numberNotRegisteredError: String
    val signUpNowAction: String
    val newToSawariPrompt: String
    val wrongPortalUseUserError: String
    val wrongPortalUseCaptainError: String
    val goToUserLoginAction: String
    val goToCaptainLoginAction: String
    // Captain KYC & Application Status
    val captainKycTitle: String
    val previousSubmissionRejected: String
    val aadhaarCardRequired: String
    val aadhaarNumberLabel: String
    val aadhaarFront: String
    val aadhaarBack: String
    val panCardRequired: String
    val panCardOptional: String
    val panNumberRequired: String
    val panNumberOptional: String
    val panCardPhoto: String
    val lowSpeedEvVerificationTitle: String
    val evChassisLabel: String
    val evPurchaseBillLabel: String
    val liveCaptainEvPhotoTitle: String
    val captureWithEv: String
    val uploadAction: String
    val dlRequired: String
    val dlOptional: String
    val dlNumberLabel: String
    val rcRequired: String
    val rcOptional: String
    val rcNumberLabel: String
    val liveSelfieRequired: String
    val liveSelfieHint: String
    val cameraSelfie: String
    val galleryAction: String
    val submitKycButton: String
    val tapToUpload: String
    val replaceAction: String
    val applicationStatusTitle: String
    val kycPendingTitle: String
    val kycPendingDesc: String
    val kycApprovedTitle: String
    val loginToCaptainDashboard: String
    val kycRejectedTitle: String
    val adminRejectionReason: String
    val reuploadDocuments: String
    val startKycVerification: String
    // User Home, Booking, Active Ride & Drawer
    val riderGreetingPrefix: String
    val bijnorDistrictRider: String
    val bijnorDistrictShort: String
    val sawariWalletLabel: String
    val mySawariWallet: String
    val mySawariWalletSubtitle: String
    val showBooking: String
    val fullMap: String
    val whereToGo: String
    val pickupPoint: String
    val dropDestination: String
    val pickupPinLabel: String
    val dropPinLabel: String
    val tapMapOrSearch: String
    val searchPickupPlaceholder: String
    val searchDropPlaceholder: String
    val routeDistancePrefix: String
    val osrmRoutePrefix: String
    val captainsOnlineSuffix: String
    val selectSeatsTitle: String
    val seatsLabel: String
    val seatLabel: String
    val offersAndPromoCodes: String
    val removeAction: String
    val enterPromoPlaceholder: String
    val applyAction: String
    val payUsingWalletPrefix: String
    val availableLabel: String
    val walletInstantDeductionNote: String
    val noUsableWalletNote: String
    val bookingsPausedBanner: String
    val bookingsPausedButton: String
    val bookSawariPrefix: String
    val setDropPinToBook: String
    val pastRidesTitle: String
    val myTickets: String
    val cancelledStatus: String
    val completedStatus: String
    val favoritesTitle: String
    val savePlaceAction: String
    val savePickupAction: String
    val saveDropAction: String
    val favoriteLabelInputHint: String
    val homeTag: String
    val workTag: String
    val otherTag: String
    val noFavoritesHint: String
    val transparentFareTitle: String
    val baseFareLabel: String
    val distanceChargeLabel: String
    val longRangeLabel: String
    val withinBaseSlab: String
    val peakDemandSurge: String
    val waitingFeeLabel: String
    val freeWaitingNote: String
    val platformFeeLabel: String
    val promoDiscountLabel: String
    val paidViaWalletLabel: String
    val cashUpiToPayCaptain: String
    val walletPaidTag: String
    val totalPayableLabel: String
    val bookRideCta: String
    val viewFareBreakdown: String
    val hideFareBreakdown: String
    val liveCaptainTrackingBadge: String
    val searchingNearbyPrefix: String
    val captainsSuffix: String
    val cancelSearch: String
    val cancelRide: String
    val captainArriving: String
    val captainAtPickup: String
    val rideInProgress: String
    val reachedDropLocation: String
    val paymentSummaryTitle: String
    val chatLabel: String
    val callLabel: String
    val callPassenger: String
    val passengerPhoneUnavailable: String
    val rideStartOtpTitle: String
    val shareOtpWithCaptain: String
    val tripStartedCancelLocked: String
    val totalRideFareLabel: String
    val cashToPayLabel: String
    val payDirectlyToCaptain: String
    val paidFullViaWallet: String
    val waitingForCaptainConfirm: String
    val paymentSettledRatePrompt: String
    val sosTitle: String
    val callPolice112: String
    val callSawariHelpline: String
    // Ride Completion & Tip
    val rideCompletedTitle: String
    val rateYourCaptainTitle: String
    val addTipTitle: String
    val addTipSubtitle: String
    val noTipLabel: String
    val customTipLabel: String
    val hideCustomTip: String
    val submitRatingAndTip: String
    val submitRatingOnly: String
    // Captain Dashboard, Duty & Active Ride
    val captainOnDuty: String
    val captainOffline: String
    val dutyOnShort: String
    val dutyOffShort: String
    val goOnDutyPrompt: String
    val incomingRideTitle: String
    val acceptRide: String
    val rejectRide: String
    val kmAwaySuffix: String
    val earningsAndAnalytics: String
    val todaysStats: String
    val captainWallet: String
    val dutyPassAndPlans: String
    val dutyPassTitle: String
    val dutyPassSubtitle: String
    val walletAndPayouts: String
    val pastRidesLabel: String
    val allChallengesTab: String
    val myChallengesTab: String
    val challengesTitle: String
    val fullScreenRideAlerts: String
    val fullScreenAlertsOn: String
    val enableFullScreenAlerts: String
    val enableAction: String
    val dutyPassInactiveBanner: String
    val renewAction: String
    val getPassAction: String
    val supportAction: String
    val clearBalanceAction: String
    val topUpPayoutAction: String
    val awaitingPaymentTitle: String
    val atDropLocationTitle: String
    val rideOngoingTitle: String
    val atPickupTitle: String
    val headToPickupTitle: String
    val endTripAction: String
    val detailsLabel: String
    val navigateToPickup: String
    val navigateToDrop: String
    val arrivedAtPickupCta: String
    val enter4DigitOtp: String
    val completeRideCta: String
    val syncPaymentSummary: String
    val yourEarningLabel: String
    val platformFeeUserPaid: String
    val totalToCollectLabel: String
    val collectAmountCta: String
    val collectAmountFinishCta: String
    val enterPassengerOtpTitle: String
    val startRideCta: String
    val reachedDropConfirmTitle: String
    val reachedDropConfirmBody: String
    val congratulationsTitle: String
    val rideCompletedSettled: String
    val collectedCta: String
    val ratePassengerTitle: String
    val negativeWalletTitle: String
    val negativeWalletBody: String
    val openWalletTopUp: String
    // Captain Challenges On-Duty Gate
    val challengeOnDutyRequiredTitle: String
    val challengeOnDutyRequiredBody: String
    val acceptAndJoinChallenge: String
    val goOnDutyToAccept: String
    val noActiveChallengesTitle: String
    val noActiveChallengesBody: String
    val noJoinedChallengesTitle: String
    val noJoinedChallengesBody: String
    val browseAllChallenges: String
    val targetLabel: String
    val timeLimitLabel: String
    val rewardLabel: String
    val viewProgressAction: String
    val joinedBadge: String
    val liveBadge: String
    // Captain Analytics Dashboard
    val analyticsTitle: String
    val periodDaily: String
    val periodWeekly: String
    val periodMonthly: String
    val periodAllTime: String
    val ridesVsEarningsTitle: String
    val ridesGaugeLabel: String
    val earningsGaugeLabel: String
    val tipsIncludedLabel: String
    val avgPerRideLabel: String
    val totalDistanceLabel: String
    val rideHistoryLast3DaysTitle: String
    val rideHistoryLast3DaysEmpty: String
    val reportIssue: String
    val helpLabel: String
    // On-Duty Selfie Verification
    val selfieVerificationTitle: String
    val captureSelfieGoOnDuty: String
    val frontCameraRequired: String
    val grantCameraPermission: String
    val verifyingCaptainFace: String
    val matchingFaceWithKyc: String
    val startingFrontCamera: String
    val livenessVerifiedTapBelow: String
    val selfieSecurityNote: String
    // Admin Settings & Header
    val adminOwnerPortalTitle: String
    val adminStaffPortalTitle: String
    val adminSubtitleOwner: String
    val platformFeeEarningsTitle: String
    val autoDispatchRadiusTitle: String
    val autoDispatchRadiusHint: String
    // Referral Program (Passenger & Captain)
    val referAndEarnTitle: String
    val referralPausedNotice: String
    val passengerReferralHeroHeadline: String
    val passengerReferralHeroSub: String
    val captainReferralHeroHeadline: String
    val captainReferralHeroSub: String
    val yourReferralCodeLabel: String
    val referralCodeHint: String
    val copyCodeAction: String
    val codeCopiedToast: String
    val shareInviteAction: String
    val shareChooserTitle: String
    val referralStatsInvited: String
    val referralStatsPending: String
    val referralStatsEarned: String
    val howItWorksTitle: String
    val passengerStep1: String
    val passengerStep2: String
    val passengerStep3: String
    val captainStep1: String
    val captainStep2: String
    val captainStep3: String
    val haveReferralCodeTitle: String
    val haveReferralCodeDesc: String
    val enterFriendReferralCode: String
    val applyReferralCodeCta: String
    val referralLinkedBadge: String
    val yourReferralsTitle: String
    val referralStatusRewarded: String
    val referralStatusPending: String
    val referralEmptyTitle: String
    val referralEmptyPassengerBody: String
    val referralEmptyCaptainBody: String
    val freePassHoursSuffix: String
    // 4-Tab Passenger Navigation, Home Dashboard, Wallet & Ride History
    val navHomeTab: String
    val navBookRideTab: String
    val navWalletTab: String
    val navRideHistoryTab: String
    val liveLocationTitle: String
    val refreshLocationAction: String
    val promoBannersTitle: String
    val activeNotificationsTitle: String
    val noActiveNotificationsTitle: String
    val noActiveNotificationsBody: String
    val rideHistoryEmptyTitle: String
    val rideHistoryEmptyBody: String
    val navSearchRideTab: String
    val captainSeekingRidesTitle: String
    val captainSeekingPausedTitle: String
    val captainGoOnlineSeekCta: String
}

@Immutable
object EnglishSawariStrings : SawariStrings {
    override val language = SawariLanguage.ENGLISH
    override val appTagline = "Bijnor Mobility Partner"
    override val languageLabel = "Language"
    override val switchLanguageAction = "Switch to हिन्दी"
    override val back = "Back"
    override val save = "Save"
    override val cancel = "Cancel"
    override val close = "Close"
    override val yes = "Yes"
    override val no = "No"
    override val skip = "Skip"
    override val logout = "Logout"
    override val homeSwitchMode = "Home / Switch Mode"
    override val helpAndSupport = "Help & Support"
    override val privacyPolicy = "Privacy Policy & Terms"
    override val admin = "Admin"
    override val signUp = "Sign Up"
    override val login = "Login"
    override val heroSubtitle = "Fast, reliable Bike, E-Rickshaw, Auto & Car rides across Bijnor District"
    override val geoFencedBadge = "Geo-Fenced: Complete Bijnor District, UP"
    override val instantHyperlocalRides = "Instant Hyperlocal Rides"
    override val chooseYourMode = "Choose Your Mode"
    override val passengerUserTitle = "Passenger / User"
    override val passengerUserSubtitle = "Book Bike, E-Rickshaw, Auto or Mini Cab inside Bijnor District"
    override val captainPartnerTitle = "Captain Partner"
    override val captainPartnerSubtitle = "Complete KYC, activate Duty Pass & accept live rides across Bijnor"
    override val bookARideTitle = "Book a Ride"
    override val bookARideSubtitle = "Passenger • Bike, E-Rickshaw, Auto & Car"
    override val driveAsCaptainTitle = "Drive as Captain"
    override val driveAsCaptainSubtitle = "Earn daily with zero-commission Duty Passes"
    override val districtBadge = "Bijnor District Live"
    override val adminLoginTitle = "Admin Login"
    override val adminIdLabel = "Admin ID"
    override val passwordLabel = "Password"
    override val unlockButton = "Unlock"
    override val userLoginTitle = "User Login"
    override val userSignUpTitle = "User Sign Up"
    override val welcomeBackRider = "Welcome Back Rider"
    override val createSawariAccount = "Create Your Sawari Account"
    override val userLoginDesc = "Enter your registered 10-digit mobile number to log in."
    override val userSignUpDesc = "Enter your full name and 10-digit mobile number to sign up via 6-digit OTP."
    override val captainLoginTitle = "Captain Login"
    override val captainSignUpTitle = "Captain Sign Up"
    override val welcomeBackCaptain = "Welcome Back Captain"
    override val registerSawariCaptain = "Register as Sawari Captain"
    override val captainLoginDesc = "Enter your registered 10-digit mobile number to log in."
    override val captainSignUpDesc = "Enter your name, 10-digit mobile number, and vehicle type to proceed to KYC verification."
    override val fullNameLabel = "Full Name"
    override val captainFullNameLabel = "Captain Full Name"
    override val mobileNumberLabel = "10-Digit Mobile Number"
    override val referrerMobileOptional = "Referrer Mobile Number (Optional)"
    override val referrerFriendPlaceholder = "Friend's 10-digit Sawari number"
    override val referrerCaptainLabel = "Referrer Captain Mobile (Optional)"
    override val referrerCaptainPlaceholder = "Captain's 10-digit Sawari number"
    override val selectVehicleCategory = "Select Your Vehicle Category"
    override val lowSpeedEvTitle = "Low-Speed Electric Bike (No Number Plate / No DL)"
    override val lowSpeedEvSubtitle = "DL & RC optional. Requires Aadhaar, PAN, EV Purchase Bill / Chassis No. & Captain + EV Bike Photo."
    override val iAgreeToPrefix = "I agree to the "
    override val privacyPolicyConsentPrompt = "Please accept the Privacy Policy & Terms to continue"
    override val sendLoginOtp = "Send Login OTP"
    override val sendSignupOtp = "Send Signup OTP"
    override val otpSentPrefix = "6-digit SMS OTP sent to +91"
    override val changeAction = "Change"
    override val enter6DigitOtp = "Enter 6-Digit OTP"
    override val resendAction = "Resend OTP"
    override val loginAndContinue = "Login & Continue"
    override val verifyAndContinue = "Verify & Continue"
    override val submitLogin = "Submit"
    override val newDeviceOtpTitle = "New Device Verification"
    override val newDeviceOtpDesc = "This account is logging in on a new device. Enter the 6-digit SMS OTP to verify securely."
    override val numberNotRegisteredError = "This number is not registered, please sign up first."
    override val signUpNowAction = "Sign Up Now"
    override val newToSawariPrompt = "New to Sawari?"
    override val wrongPortalUseUserError = "This number is registered as a User. Please log in on the User screen."
    override val wrongPortalUseCaptainError = "This number is registered as a Captain. Please log in on the Captain screen."
    override val goToUserLoginAction = "Go to User Login"
    override val goToCaptainLoginAction = "Go to Captain Login"
    override val captainKycTitle = "Captain KYC Verification"
    override val previousSubmissionRejected = "Previous Submission Rejected"
    override val aadhaarCardRequired = "Aadhaar Card (Required)"
    override val aadhaarNumberLabel = "12-Digit Aadhaar Number"
    override val aadhaarFront = "Aadhaar Front"
    override val aadhaarBack = "Aadhaar Back"
    override val panCardRequired = "PAN Card (Required)"
    override val panCardOptional = "PAN Card (Optional)"
    override val panNumberRequired = "10-Character PAN Number *"
    override val panNumberOptional = "PAN Number (Optional)"
    override val panCardPhoto = "PAN Card Photo"
    override val lowSpeedEvVerificationTitle = "Low-Speed EV Bike Verification (Required)"
    override val evChassisLabel = "EV Chassis Number (or upload Purchase Bill below)"
    override val evPurchaseBillLabel = "Vehicle Purchase Bill / Invoice"
    override val liveCaptainEvPhotoTitle = "Live Photo of Captain with EV Bike (Required)"
    override val captureWithEv = "Capture with EV"
    override val uploadAction = "Upload"
    override val dlRequired = "Driving License (Required)"
    override val dlOptional = "Driving License (Optional for Low-Speed EV)"
    override val dlNumberLabel = "Driving License (DL) Number"
    override val rcRequired = "Vehicle RC / Number Plate (Required)"
    override val rcOptional = "Vehicle Number Plate / RC (Optional for Low-Speed EV)"
    override val rcNumberLabel = "Vehicle Registration (RC) Number"
    override val liveSelfieRequired = "Live Selfie Verification (Required)"
    override val liveSelfieHint = "Used as your registered face profile for automatic On-Duty selfie verification."
    override val cameraSelfie = "Camera Selfie"
    override val galleryAction = "Gallery"
    override val submitKycButton = "Submit KYC Documents"
    override val tapToUpload = "Tap to upload"
    override val replaceAction = "Replace"
    override val applicationStatusTitle = "Application Status"
    override val kycPendingTitle = "Please wait for KYC approval"
    override val kycPendingDesc = "Your KYC documents have been submitted and are under Admin review. Dashboard access will unlock automatically once approved."
    override val kycApprovedTitle = "Your application is verified!"
    override val loginToCaptainDashboard = "Login to Captain Dashboard"
    override val kycRejectedTitle = "Your application is Rejected"
    override val adminRejectionReason = "Admin Rejection Reason:"
    override val reuploadDocuments = "Re-upload Requested Documents"
    override val startKycVerification = "Start KYC Verification"
    override val riderGreetingPrefix = "Hi,"
    override val bijnorDistrictRider = "Bijnor District Rider"
    override val bijnorDistrictShort = "Bijnor District"
    override val sawariWalletLabel = "Sawari Wallet"
    override val mySawariWallet = "My Sawari Wallet"
    override val mySawariWalletSubtitle = "Usable ride credits, welcome bonus & instant refunds"
    override val showBooking = "Show Booking"
    override val fullMap = "Full Map"
    override val whereToGo = "Where are you going?"
    override val pickupPoint = "Pickup Point"
    override val dropDestination = "Drop Destination"
    override val pickupPinLabel = "PICKUP PIN"
    override val dropPinLabel = "DROP PIN"
    override val tapMapOrSearch = "Drag map or search below"
    override val searchPickupPlaceholder = "Search Pickup inside Bijnor District..."
    override val searchDropPlaceholder = "Search Drop-off inside Bijnor District..."
    override val routeDistancePrefix = "Route Distance"
    override val osrmRoutePrefix = "OSRM Road Route"
    override val captainsOnlineSuffix = "Captains Online"
    override val selectSeatsTitle = "Select Seats"
    override val seatsLabel = "Seats"
    override val seatLabel = "Seat"
    override val offersAndPromoCodes = "Offers & Promo Codes"
    override val removeAction = "Remove"
    override val enterPromoPlaceholder = "Enter promo code"
    override val applyAction = "Apply"
    override val payUsingWalletPrefix = "Pay using Wallet"
    override val availableLabel = "Available"
    override val walletInstantDeductionNote = "Deducted only after OTP verification • No charge if cancelled before ride starts"
    override val noUsableWalletNote = "No usable wallet balance yet (locked bonuses unlock after 1st ride)"
    override val bookingsPausedBanner = "New ride bookings are temporarily paused by Sawari Admin. Please check back shortly."
    override val bookingsPausedButton = "Bookings Temporarily Paused"
    override val bookSawariPrefix = "Book Sawari"
    override val setDropPinToBook = "Set Drop Pin to Book Sawari"
    override val pastRidesTitle = "Past Rides"
    override val myTickets = "My Tickets"
    override val cancelledStatus = "CANCELLED"
    override val completedStatus = "COMPLETED"
    override val favoritesTitle = "Favorite Places"
    override val savePlaceAction = "+ Save Place"
    override val savePickupAction = "Save Pickup"
    override val saveDropAction = "Save Drop"
    override val favoriteLabelInputHint = "Label (e.g. Home, Office, Station)"
    override val homeTag = "Home"
    override val workTag = "Work"
    override val otherTag = "Saved"
    override val noFavoritesHint = "Save Home, Work or frequent stops for 1-tap booking"
    override val transparentFareTitle = "Transparent Fare Breakdown"
    override val baseFareLabel = "Base Fare"
    override val distanceChargeLabel = "Per-Km Distance Charge"
    override val longRangeLabel = "Long-Range"
    override val withinBaseSlab = "within base slab"
    override val peakDemandSurge = "Peak Demand Surge"
    override val waitingFeeLabel = "Waiting Fee"
    override val freeWaitingNote = "First 3 mins free, then ₹2/min"
    override val platformFeeLabel = "Platform Fee"
    override val promoDiscountLabel = "Promo Discount"
    override val paidViaWalletLabel = "Paid via Sawari Wallet"
    override val cashUpiToPayCaptain = "Cash / UPI to Pay Captain"
    override val walletPaidTag = "Wallet Paid"
    override val totalPayableLabel = "Total Payable"
    override val bookRideCta = "Confirm & Book Ride"
    override val viewFareBreakdown = "Fare Breakdown"
    override val hideFareBreakdown = "Hide Breakdown"
    override val liveCaptainTrackingBadge = "Live Tracking"
    override val searchingNearbyPrefix = "Searching Nearby"
    override val captainsSuffix = "Captains..."
    override val cancelSearch = "Cancel Search"
    override val cancelRide = "Cancel Ride"
    override val captainArriving = "CAPTAIN ARRIVING"
    override val captainAtPickup = "CAPTAIN AT PICKUP"
    override val rideInProgress = "RIDE IN PROGRESS"
    override val reachedDropLocation = "REACHED DROP LOCATION"
    override val paymentSummaryTitle = "Payment Summary"
    override val chatLabel = "Chat"
    override val callLabel = "Call"
    override val callPassenger = "Call Passenger"
    override val passengerPhoneUnavailable = "Passenger phone number is not available."
    override val rideStartOtpTitle = "RIDE START OTP"
    override val shareOtpWithCaptain = "Share with Captain at pickup"
    override val tripStartedCancelLocked = "Trip Started (OTP Verified) — Cancellation is locked for rider & captain safety."
    override val totalRideFareLabel = "Total Ride Fare"
    override val cashToPayLabel = "Cash to Pay"
    override val payDirectlyToCaptain = "directly to Captain (Cash or Captain's Personal UPI)"
    override val paidFullViaWallet = "₹0 Cash Due — Paid in Full via Sawari Wallet"
    override val waitingForCaptainConfirm = "Waiting for Captain to confirm collection..."
    override val paymentSettledRatePrompt = "Payment settled! How was your ride with"
    override val sosTitle = "Emergency SOS — Call Police (112) or Sawari Helpline?"
    override val callPolice112 = "Call Police (112)"
    override val callSawariHelpline = "Call Sawari Helpline"
    override val rideCompletedTitle = "Ride Completed"
    override val rateYourCaptainTitle = "Rate Your Captain"
    override val addTipTitle = "Add a Tip for your Captain"
    override val addTipSubtitle = "100% of your tip goes directly to your Captain"
    override val noTipLabel = "No Tip"
    override val customTipLabel = "Custom Tip (₹)"
    override val hideCustomTip = "Hide Custom Tip"
    override val submitRatingAndTip = "Submit Rating + Tip"
    override val submitRatingOnly = "Submit Rating"
    override val captainOnDuty = "ON DUTY"
    override val captainOffline = "OFFLINE"
    override val dutyOnShort = "ON"
    override val dutyOffShort = "OFF"
    override val goOnDutyPrompt = "Go On-Duty to start receiving nearby ride requests"
    override val incomingRideTitle = "Incoming Sawari Request!"
    override val acceptRide = "Accept"
    override val rejectRide = "Reject"
    override val kmAwaySuffix = "km away"
    override val earningsAndAnalytics = "Earnings & Analytics"
    override val todaysStats = "Performance & 3-Day History"
    override val captainWallet = "Captain Wallet"
    override val dutyPassAndPlans = "Duty Pass & Plans"
    override val dutyPassTitle = "Sawari Duty Pass"
    override val dutyPassSubtitle = "Instant activation directly from your Captain Wallet"
    override val walletAndPayouts = "Wallet & Payouts"
    override val pastRidesLabel = "Past Rides"
    override val allChallengesTab = "All Challenges"
    override val myChallengesTab = "My Challenges"
    override val challengesTitle = "Captain Challenges"
    override val fullScreenRideAlerts = "Full-Screen Ride Alerts"
    override val fullScreenAlertsOn = "Full-Screen Alerts (ON)"
    override val enableFullScreenAlerts = "Enable Full-Screen Alerts"
    override val enableAction = "Enable"
    override val dutyPassInactiveBanner = "No Duty Pass — Commission + Platform Fee applies (Buy pass for 0%)"
    override val renewAction = "Renew"
    override val getPassAction = "Get Pass"
    override val supportAction = "Support"
    override val clearBalanceAction = "Clear Balance →"
    override val topUpPayoutAction = "Top-Up / Payout →"
    override val awaitingPaymentTitle = "Awaiting Payment"
    override val atDropLocationTitle = "At Drop Location"
    override val rideOngoingTitle = "Ride Ongoing"
    override val atPickupTitle = "At Pickup"
    override val headToPickupTitle = "Head to Pickup"
    override val endTripAction = "End Trip"
    override val detailsLabel = "Details"
    override val navigateToPickup = "Navigate to Pickup (Google Maps)"
    override val navigateToDrop = "Navigate to Drop (Google Maps)"
    override val arrivedAtPickupCta = "Arrived at Pickup (Start 3m Free Timer)"
    override val enter4DigitOtp = "Enter 4-Digit OTP"
    override val completeRideCta = "Complete Ride"
    override val syncPaymentSummary = "Synchronized Payment Summary"
    override val yourEarningLabel = "Your Earning"
    override val platformFeeUserPaid = "Platform Fee (Paid by User)"
    override val totalToCollectLabel = "Total to Collect"
    override val collectAmountCta = "Collect Amount"
    override val collectAmountFinishCta = "Collect Amount & Finish"
    override val enterPassengerOtpTitle = "Enter Passenger's 4-Digit OTP"
    override val startRideCta = "Start Ride"
    override val reachedDropConfirmTitle = "Reached Drop Location?"
    override val reachedDropConfirmBody = "Are you sure you have arrived at the passenger's destination?"
    override val congratulationsTitle = "Congratulations!"
    override val rideCompletedSettled = "Ride completed & fare settled cleanly"
    override val collectedCta = "Collected"
    override val ratePassengerTitle = "Rate Passenger"
    override val negativeWalletTitle = "Negative Wallet Balance"
    override val negativeWalletBody = "Please clear your negative wallet balance (top-up to ₹0 or positive) before going On-Duty."
    override val openWalletTopUp = "Open Wallet & Top Up"
    override val challengeOnDutyRequiredTitle = "Go On-Duty to Accept Challenges"
    override val challengeOnDutyRequiredBody = "You can only accept new ride challenges while actively On-Duty. Switch On-Duty from your Captain Dashboard first."
    override val acceptAndJoinChallenge = "Accept & Join Challenge"
    override val goOnDutyToAccept = "Go On-Duty to Accept"
    override val noActiveChallengesTitle = "No Active Challenges Right Now"
    override val noActiveChallengesBody = "When Sawari Admin launches a new ride target challenge, you will get an instant notification bell alert here."
    override val noJoinedChallengesTitle = "You Haven't Joined Any Challenge Yet"
    override val noJoinedChallengesBody = "Browse All Challenges and tap Accept & Join to start tracking your rides and win Free Duty Passes."
    override val browseAllChallenges = "Browse All Challenges"
    override val targetLabel = "TARGET"
    override val timeLimitLabel = "TIME LIMIT"
    override val rewardLabel = "REWARD"
    override val viewProgressAction = "View Progress"
    override val joinedBadge = "JOINED"
    override val liveBadge = "LIVE"
    override val analyticsTitle = "Captain Analytics"
    override val periodDaily = "Daily"
    override val periodWeekly = "Weekly"
    override val periodMonthly = "Monthly"
    override val periodAllTime = "All-Time"
    override val ridesVsEarningsTitle = "Rides vs Earnings Progress"
    override val ridesGaugeLabel = "Rides"
    override val earningsGaugeLabel = "Earnings"
    override val tipsIncludedLabel = "Tips Earned"
    override val avgPerRideLabel = "Avg / Ride"
    override val totalDistanceLabel = "Total Distance"
    override val rideHistoryLast3DaysTitle = "Ride History (Last 3 Days)"
    override val rideHistoryLast3DaysEmpty = "No completed rides in the last 3 days."
    override val reportIssue = "Report Issue"
    override val helpLabel = "Help"
    override val selfieVerificationTitle = "On-Duty Selfie Verification"
    override val captureSelfieGoOnDuty = "Capture Live Selfie & Go On-Duty"
    override val frontCameraRequired = "Front Camera Required"
    override val grantCameraPermission = "Grant Camera Permission"
    override val verifyingCaptainFace = "Verifying Captain Face..."
    override val matchingFaceWithKyc = "Matching face with KYC profile..."
    override val startingFrontCamera = "Starting front camera..."
    override val livenessVerifiedTapBelow = "Liveness Verified! Tap button below."
    override val selfieSecurityNote = "Live front camera only (gallery disabled). Matched with KYC profile & saved in daily duty logs."
    override val adminOwnerPortalTitle = "Sawari Owner Portal"
    override val adminStaffPortalTitle = "Staff Portal"
    override val adminSubtitleOwner = "Bijnor District Real-Time Operations"
    override val platformFeeEarningsTitle = "Platform Fee Earnings"
    override val autoDispatchRadiusTitle = "Auto-Dispatch Radius (km)"
    override val autoDispatchRadiusHint = "Assign rides to nearest available Captains within this radius (1–30 km)."
    override val referAndEarnTitle = "My Referrals"
    override val referralPausedNotice = "The Referral Program is temporarily paused by Sawari Admin. Rewards will resume once re-enabled."
    override val passengerReferralHeroHeadline = "Invite Friends, Earn Bonus Wallet Cash!"
    override val passengerReferralHeroSub = "Bonus stays Pending for 15 days. Once your friend completes their 1st ride within 15 days, it becomes Success and credits your Bonus Wallet."
    override val captainReferralHeroHeadline = "Refer Drivers, Earn Bonus Wallet Cash!"
    override val captainReferralHeroSub = "Bonus stays Pending for 15 days. Once your referred Captain completes their 1st ride within 15 days, it becomes Success and credits your Bonus Wallet."
    override val yourReferralCodeLabel = "YOUR SAWARI REFERRAL CODE"
    override val referralCodeHint = "Share this 10-digit code during Sign Up"
    override val copyCodeAction = "Copy Code"
    override val codeCopiedToast = "Referral code copied!"
    override val shareInviteAction = "Share Invite Link"
    override val shareChooserTitle = "Invite via Sawari"
    override val referralStatsInvited = "Total"
    override val referralStatsPending = "Pending"
    override val referralStatsEarned = "Bonus Earned"
    override val howItWorksTitle = "How It Works (15-Day Rule)"
    override val passengerStep1 = "Share your referral code with friends & family across Bijnor."
    override val passengerStep2 = "Referral shows as Pending for 15 days (bonus is NOT added until 1st ride is completed)."
    override val passengerStep3 = "If they complete their 1st ride within 15 days -> Success & bonus credited to your Bonus Wallet. After 15 days -> Failed."
    override val captainStep1 = "Share your referral code with Bike, E-Rickshaw, Auto & Car drivers."
    override val captainStep2 = "Referral stays Pending for 15 days until they complete their 1st successful ride."
    override val captainStep3 = "1st ride completed within 15 days -> Success & bonus added to your Bonus Wallet! Not completed in 15 days -> Failed."
    override val haveReferralCodeTitle = "Have a Friend's Referral Code?"
    override val haveReferralCodeDesc = "Enter a friend's 10-digit Sawari number before your 1st completed ride so they earn their referral bonus."
    override val enterFriendReferralCode = "Friend's 10-digit Referral Code"
    override val applyReferralCodeCta = "Apply Code"
    override val referralLinkedBadge = "Referral Linked"
    override val yourReferralsTitle = "My Referral List"
    override val referralStatusRewarded = "SUCCESS"
    override val referralStatusPending = "PENDING"
    override val referralEmptyTitle = "No Referrals Yet"
    override val referralEmptyPassengerBody = "Share your code via WhatsApp or SMS. When a friend completes their 1st ride within 15 days, bonus credits to your Bonus Wallet."
    override val referralEmptyCaptainBody = "Invite fellow Bijnor drivers. When they complete their 1st ride within 15 days, referral bonus credits to your Bonus Wallet."
    override val freePassHoursSuffix = "h Pass"
    override val navHomeTab = "Home"
    override val navBookRideTab = "All Service"
    override val navWalletTab = "Wallet"
    override val navRideHistoryTab = "History"
    override val liveLocationTitle = "Your Live Location"
    override val refreshLocationAction = "Refresh GPS"
    override val promoBannersTitle = "Offers & Announcements"
    override val activeNotificationsTitle = "Active Notifications"
    override val noActiveNotificationsTitle = "You're all caught up"
    override val noActiveNotificationsBody = "Live ride updates, wallet credits, and referral alerts will appear here in real time."
    override val rideHistoryEmptyTitle = "No Rides Yet"
    override val rideHistoryEmptyBody = "Your completed and cancelled Sawari rides will appear here with full fare & captain details."
    override val navSearchRideTab = "Search Ride"
    override val captainSeekingRidesTitle = "Seeking Nearby Rides..."
    override val captainSeekingPausedTitle = "Trip Seeking Paused (Offline)"
    override val captainGoOnlineSeekCta = "Go On-Duty & Seek Rides"
}

@Immutable
object HindiSawariStrings : SawariStrings {
    override val language = SawariLanguage.HINDI
    override val appTagline = "बिजनौर सवारी साथी"
    override val languageLabel = "भाषा"
    override val switchLanguageAction = "English में बदलें"
    override val back = "वापस"
    override val save = "सेव करें"
    override val cancel = "रद्द करें"
    override val close = "बंद करें"
    override val yes = "हाँ"
    override val no = "नहीं"
    override val skip = "छोड़ें"
    override val logout = "लॉग आउट"
    override val homeSwitchMode = "होम / मोड बदलें"
    override val helpAndSupport = "मदद और सहायता"
    override val privacyPolicy = "प्राइवेसी पॉलिसी और नियम"
    override val admin = "एडमिन"
    override val signUp = "साइन अप"
    override val login = "लॉगिन"
    override val heroSubtitle = "बिजनौर जिले में तेज़ और सुरक्षित बाइक, ई-रिक्शा, ऑटो और कार सेवा"
    override val geoFencedBadge = "जियो-फेंस्ड: पूरा बिजनौर जिला, उत्तर प्रदेश"
    override val instantHyperlocalRides = "तुरंत लोकल सवारी"
    override val chooseYourMode = "अपना मोड चुनें"
    override val passengerUserTitle = "यात्री / यूज़र"
    override val passengerUserSubtitle = "बिजनौर जिले में बाइक, ई-रिक्शा, ऑटो या मिनी कैब बुक करें"
    override val captainPartnerTitle = "कैप्टन पार्टनर"
    override val captainPartnerSubtitle = "KYC पूरी करें, ड्यूटी पास चालू करें और लाइव सवारियाँ लें"
    override val bookARideTitle = "सवारी बुक करें"
    override val bookARideSubtitle = "यात्री • बाइक, ई-रिक्शा, ऑटो और कार"
    override val driveAsCaptainTitle = "कैप्टन बनें"
    override val driveAsCaptainSubtitle = "ड्यूटी पास के साथ रोज़ाना पूरी कमाई करें"
    override val districtBadge = "बिजनौर जिला लाइव"
    override val adminLoginTitle = "एडमिन लॉगिन"
    override val adminIdLabel = "एडमिन आईडी"
    override val passwordLabel = "पासवर्ड"
    override val unlockButton = "खोलें"
    override val userLoginTitle = "यात्री लॉगिन"
    override val userSignUpTitle = "यात्री साइन अप"
    override val welcomeBackRider = "स्वागत है यात्री"
    override val createSawariAccount = "अपना सवारी खाता बनाएँ"
    override val userLoginDesc = "लॉगिन करने के लिए अपना रजिस्टर्ड 10-अंकों का मोबाइल नंबर डालें।"
    override val userSignUpDesc = "6-अंकों के OTP से साइन अप करने के लिए अपना पूरा नाम और 10-अंकों का मोबाइल नंबर डालें।"
    override val captainLoginTitle = "कैप्टन लॉगिन"
    override val captainSignUpTitle = "कैप्टन साइन अप"
    override val welcomeBackCaptain = "स्वागत है कैप्टन"
    override val registerSawariCaptain = "सवारी कैप्टन के रूप में जुड़ें"
    override val captainLoginDesc = "लॉगिन करने के लिए अपना रजिस्टर्ड 10-अंकों का मोबाइल नंबर डालें।"
    override val captainSignUpDesc = "KYC सत्यापन के लिए अपना नाम, 10-अंकों का मोबाइल नंबर और वाहन चुनें।"
    override val fullNameLabel = "पूरा नाम"
    override val captainFullNameLabel = "कैप्टन का पूरा नाम"
    override val mobileNumberLabel = "10-अंकों का मोबाइल नंबर"
    override val referrerMobileOptional = "रेफरल मोबाइल नंबर (वैकल्पिक)"
    override val referrerFriendPlaceholder = "दोस्त का 10-अंकों का सवारी नंबर"
    override val referrerCaptainLabel = "रेफरल कैप्टन मोबाइल (वैकल्पिक)"
    override val referrerCaptainPlaceholder = "कैप्टन का 10-अंकों का सवारी नंबर"
    override val selectVehicleCategory = "अपना वाहन चुनें"
    override val lowSpeedEvTitle = "लो-स्पीड इलेक्ट्रिक बाइक (बिना नंबर प्लेट / बिना DL)"
    override val lowSpeedEvSubtitle = "DL और RC वैकल्पिक। आधार, PAN, EV खरीद बिल / चेसिस नंबर और कैप्टन + EV फोटो आवश्यक।"
    override val iAgreeToPrefix = "मैं सहमत हूँ "
    override val privacyPolicyConsentPrompt = "आगे बढ़ने के लिए कृपया प्राइवेसी पॉलिसी और नियम स्वीकार करें"
    override val sendLoginOtp = "लॉगिन OTP भेजें"
    override val sendSignupOtp = "साइन अप OTP भेजें"
    override val otpSentPrefix = "6-अंकों का SMS OTP भेजा गया +91"
    override val changeAction = "बदलें"
    override val enter6DigitOtp = "6-अंकों का OTP डालें"
    override val resendAction = "OTP फिर भेजें"
    override val loginAndContinue = "लॉगिन करें"
    override val verifyAndContinue = "सत्यापित करें"
    override val submitLogin = "सबमिट करें"
    override val newDeviceOtpTitle = "नए डिवाइस का सत्यापन"
    override val newDeviceOtpDesc = "आप नए डिवाइस पर लॉगिन कर रहे हैं। सुरक्षित लॉगिन के लिए 6-अंकों का SMS OTP डालें।"
    override val numberNotRegisteredError = "यह नंबर रजिस्टर्ड नहीं है, कृपया पहले साइन अप करें।"
    override val signUpNowAction = "अभी साइन अप करें"
    override val newToSawariPrompt = "सवारी पर नए हैं?"
    override val wrongPortalUseUserError = "यह नंबर यात्री के रूप में रजिस्टर्ड है। कृपया यूज़र स्क्रीन पर लॉगिन करें।"
    override val wrongPortalUseCaptainError = "यह नंबर कैप्टन के रूप में रजिस्टर्ड है। कृपया कैप्टन स्क्रीन पर लॉगिन करें।"
    override val goToUserLoginAction = "यूज़र लॉगिन पर जाएँ"
    override val goToCaptainLoginAction = "कैप्टन लॉगिन पर जाएँ"
    override val captainKycTitle = "कैप्टन KYC सत्यापन"
    override val previousSubmissionRejected = "पिछला आवेदन अस्वीकृत हुआ"
    override val aadhaarCardRequired = "आधार कार्ड (आवश्यक)"
    override val aadhaarNumberLabel = "12-अंकों का आधार नंबर"
    override val aadhaarFront = "आधार आगे"
    override val aadhaarBack = "आधार पीछे"
    override val panCardRequired = "पैन कार्ड (आवश्यक)"
    override val panCardOptional = "पैन कार्ड (वैकल्पिक)"
    override val panNumberRequired = "10-अक्षरों का पैन नंबर *"
    override val panNumberOptional = "पैन नंबर (वैकल्पिक)"
    override val panCardPhoto = "पैन कार्ड फोटो"
    override val lowSpeedEvVerificationTitle = "लो-स्पीड EV बाइक सत्यापन (आवश्यक)"
    override val evChassisLabel = "EV चेसिस नंबर (या नीचे खरीद बिल अपलोड करें)"
    override val evPurchaseBillLabel = "वाहन खरीद बिल / इनवॉइस"
    override val liveCaptainEvPhotoTitle = "EV बाइक के साथ कैप्टन की लाइव फोटो (आवश्यक)"
    override val captureWithEv = "EV के साथ फोटो लें"
    override val uploadAction = "अपलोड करें"
    override val dlRequired = "ड्राइविंग लाइसेंस (आवश्यक)"
    override val dlOptional = "ड्राइविंग लाइसेंस (लो-स्पीड EV हेतु वैकल्पिक)"
    override val dlNumberLabel = "ड्राइविंग लाइसेंस (DL) नंबर"
    override val rcRequired = "वाहन RC / नंबर प्लेट (आवश्यक)"
    override val rcOptional = "नंबर प्लेट / RC (लो-स्पीड EV हेतु वैकल्पिक)"
    override val rcNumberLabel = "वाहन पंजीकरण (RC) नंबर"
    override val liveSelfieRequired = "लाइव सेल्फी सत्यापन (आवश्यक)"
    override val liveSelfieHint = "दैनिक ऑन-ड्यूटी सेल्फी सत्यापन के लिए आपके रजिस्टर्ड चेहरे के रूप में उपयोग किया जाएगा।"
    override val cameraSelfie = "कैमरा सेल्फी"
    override val galleryAction = "गैलरी"
    override val submitKycButton = "KYC दस्तावेज़ सबमिट करें"
    override val tapToUpload = "अपलोड करने के लिए टैप करें"
    override val replaceAction = "बदलें"
    override val applicationStatusTitle = "आवेदन की स्थिति"
    override val kycPendingTitle = "कृपया केवाईसी अप्रूवल का इंतज़ार करें"
    override val kycPendingDesc = "आपके KYC दस्तावेज़ सफलतापूर्वक सबमिट हो चुके हैं। एडमिन अप्रूवल मिलने के बाद डैशबोर्ड अपने आप खुल जाएगा।"
    override val kycApprovedTitle = "आपका आवेदन सत्यापित हो गया है!"
    override val loginToCaptainDashboard = "कैप्टन डैशबोर्ड में जाएँ"
    override val kycRejectedTitle = "आपका आवेदन अस्वीकृत हुआ"
    override val adminRejectionReason = "एडमिन अस्वीकृति का कारण:"
    override val reuploadDocuments = "माँगे गए दस्तावेज़ फिर से अपलोड करें"
    override val startKycVerification = "KYC सत्यापन शुरू करें"
    override val riderGreetingPrefix = "नमस्ते,"
    override val bijnorDistrictRider = "बिजनौर जिला यात्री"
    override val bijnorDistrictShort = "बिजनौर जिला"
    override val sawariWalletLabel = "सवारी वॉलेट"
    override val mySawariWallet = "मेरा सवारी वॉलेट"
    override val mySawariWalletSubtitle = "उपयोग योग्य क्रेडिट, वेलकम बोनस और तुरंत रिफंड"
    override val showBooking = "बुकिंग दिखाएँ"
    override val fullMap = "पूरा नक्शा"
    override val whereToGo = "आपको कहाँ जाना है?"
    override val pickupPoint = "पिकअप स्थान"
    override val dropDestination = "ड्रॉप स्थान"
    override val pickupPinLabel = "पिकअप पिन"
    override val dropPinLabel = "ड्रॉप पिन"
    override val tapMapOrSearch = "नक्शा खिसकाएँ या नीचे खोजें"
    override val searchPickupPlaceholder = "बिजनौर जिले में पिकअप स्थान खोजें..."
    override val searchDropPlaceholder = "बिजनौर जिले में ड्रॉप स्थान खोजें..."
    override val routeDistancePrefix = "सफर की दूरी"
    override val osrmRoutePrefix = "सड़क मार्ग दूरी"
    override val captainsOnlineSuffix = "कैप्टन ऑनलाइन"
    override val selectSeatsTitle = "सीट चुनें"
    override val seatsLabel = "सीटें"
    override val seatLabel = "सीट"
    override val offersAndPromoCodes = "ऑफ़र और प्रोमो कोड"
    override val removeAction = "हटाएँ"
    override val enterPromoPlaceholder = "प्रोमो कोड डालें"
    override val applyAction = "लागू करें"
    override val payUsingWalletPrefix = "वॉलेट से भुगतान करें"
    override val availableLabel = "उपलब्ध"
    override val walletInstantDeductionNote = "भुगतान केवल OTP वेरिफाई होने पर कटेगा • पहले रद्द करने पर कोई कटौती नहीं"
    override val noUsableWalletNote = "अभी वॉलेट बैलेंस नहीं है (लॉक्ड बोनस पहली सवारी के बाद अनलॉक होता है)"
    override val bookingsPausedBanner = "सवारी एडमिन द्वारा नई बुकिंग अस्थायी रूप से रोकी गई हैं। कृपया कुछ देर बाद प्रयास करें।"
    override val bookingsPausedButton = "बुकिंग अस्थायी रूप से बंद"
    override val bookSawariPrefix = "सवारी बुक करें"
    override val setDropPinToBook = "बुक करने के लिए ड्रॉप पिन चुनें"
    override val pastRidesTitle = "पिछली सवारियाँ"
    override val myTickets = "मेरी शिकायतें"
    override val cancelledStatus = "रद्द"
    override val completedStatus = "पूर्ण"
    override val favoritesTitle = "पसंदीदा स्थान"
    override val savePlaceAction = "+ स्थान सेव करें"
    override val savePickupAction = "पिकअप सेव करें"
    override val saveDropAction = "ड्रॉप सेव करें"
    override val favoriteLabelInputHint = "नाम (जैसे घर, ऑफिस, स्टेशन)"
    override val homeTag = "घर"
    override val workTag = "ऑफिस"
    override val otherTag = "सेव किया"
    override val noFavoritesHint = "1-टैप बुकिंग के लिए घर, ऑफिस या पसंदीदा जगह सेव करें"
    override val transparentFareTitle = "पारदर्शी किराया विवरण"
    override val baseFareLabel = "बेस किराया"
    override val distanceChargeLabel = "प्रति किमी दूरी शुल्क"
    override val longRangeLabel = "लंबी दूरी"
    override val withinBaseSlab = "बेस स्लैब के भीतर"
    override val peakDemandSurge = "पीक डिमांड सर्ज"
    override val waitingFeeLabel = "वेटिंग शुल्क"
    override val freeWaitingNote = "पहले 3 मिनट फ्री, फिर ₹2/मिनट"
    override val platformFeeLabel = "प्लेटफ़ॉर्म शुल्क"
    override val promoDiscountLabel = "प्रोमो छूट"
    override val paidViaWalletLabel = "सवारी वॉलेट से भुगतान"
    override val cashUpiToPayCaptain = "कैप्टन को नकद / UPI भुगतान"
    override val walletPaidTag = "वॉलेट से भुगतान"
    override val totalPayableLabel = "कुल देय राशि"
    override val bookRideCta = "सवारी कन्फर्म और बुक करें"
    override val viewFareBreakdown = "किराया विवरण"
    override val hideFareBreakdown = "विवरण छिपाएँ"
    override val liveCaptainTrackingBadge = "लाइव ट्रैकिंग"
    override val searchingNearbyPrefix = "नज़दीकी खोज रहे हैं"
    override val captainsSuffix = "कैप्टन..."
    override val cancelSearch = "खोज रद्द करें"
    override val cancelRide = "सवारी रद्द करें"
    override val captainArriving = "कैप्टन आ रहे हैं"
    override val captainAtPickup = "कैप्टन पिकअप पर पहुँचे"
    override val rideInProgress = "सवारी जारी है"
    override val reachedDropLocation = "ड्रॉप स्थान पर पहुँचे"
    override val paymentSummaryTitle = "भुगतान विवरण"
    override val chatLabel = "चैट"
    override val callLabel = "कॉल"
    override val callPassenger = "यात्री को कॉल करें"
    override val passengerPhoneUnavailable = "यात्री का फ़ोन नंबर उपलब्ध नहीं है।"
    override val rideStartOtpTitle = "सवारी शुरू OTP"
    override val shareOtpWithCaptain = "पिकअप पर कैप्टन को बताएँ"
    override val tripStartedCancelLocked = "सवारी शुरू हो चुकी है (OTP सत्यापित) — सुरक्षा हेतु रद्दीकरण लॉक है।"
    override val totalRideFareLabel = "कुल सवारी किराया"
    override val cashToPayLabel = "देय नकद राशि"
    override val payDirectlyToCaptain = "सीधे कैप्टन को दें (नकद या कैप्टन UPI)"
    override val paidFullViaWallet = "₹0 नकद बाकी — सवारी वॉलेट से पूरा भुगतान"
    override val waitingForCaptainConfirm = "कैप्टन द्वारा भुगतान पुष्टि की प्रतीक्षा..."
    override val paymentSettledRatePrompt = "भुगतान पूरा हुआ! आपकी सवारी कैसी रही"
    override val sosTitle = "आपातकालीन SOS — पुलिस (112) या सवारी हेल्पलाइन पर कॉल करें?"
    override val callPolice112 = "पुलिस को कॉल करें (112)"
    override val callSawariHelpline = "सवारी हेल्पलाइन पर कॉल करें"
    override val rideCompletedTitle = "सवारी पूरी हुई"
    override val rateYourCaptainTitle = "कैप्टन को रेटिंग दें"
    override val addTipTitle = "कैप्टन के लिए टिप जोड़ें"
    override val addTipSubtitle = "आपकी 100% टिप सीधे कैप्टन को मिलती है"
    override val noTipLabel = "कोई टिप नहीं"
    override val customTipLabel = "कस्टम टिप (₹)"
    override val hideCustomTip = "कस्टम टिप छिपाएँ"
    override val submitRatingAndTip = "रेटिंग और टिप भेजें"
    override val submitRatingOnly = "रेटिंग भेजें"
    override val captainOnDuty = "ऑन-ड्यूटी"
    override val captainOffline = "ऑफलाइन"
    override val dutyOnShort = "ऑन"
    override val dutyOffShort = "ऑफ"
    override val goOnDutyPrompt = "नज़दीकी सवारी अनुरोध पाने के लिए ऑन-ड्यूटी हों"
    override val incomingRideTitle = "नई सवारी अनुरोध!"
    override val acceptRide = "स्वीकार करें"
    override val rejectRide = "अस्वीकार"
    override val kmAwaySuffix = "किमी दूर"
    override val earningsAndAnalytics = "कमाई और विश्लेषण"
    override val todaysStats = "प्रदर्शन और 3-दिन का इतिहास"
    override val captainWallet = "कैप्टन वॉलेट"
    override val dutyPassAndPlans = "ड्यूटी पास और प्लान"
    override val dutyPassTitle = "सवारी ड्यूटी पास"
    override val dutyPassSubtitle = "अपने कैप्टन वॉलेट से तुरंत चालू करें"
    override val walletAndPayouts = "वॉलेट और पेआउट"
    override val pastRidesLabel = "पिछली सवारियाँ"
    override val allChallengesTab = "सभी चैलेंज"
    override val myChallengesTab = "मेरे चैलेंज"
    override val challengesTitle = "कैप्टन चैलेंज"
    override val fullScreenRideAlerts = "फुल-स्क्रीन राइड अलर्ट"
    override val fullScreenAlertsOn = "फुल-स्क्रीन अलर्ट (चालू)"
    override val enableFullScreenAlerts = "फुल-स्क्रीन अलर्ट चालू करें"
    override val enableAction = "चालू करें"
    override val dutyPassInactiveBanner = "ड्यूटी पास नहीं — कमीशन + प्लेटफ़ॉर्म शुल्क लगेगा (0% के लिए पास लें)"
    override val renewAction = "रिन्यू करें"
    override val getPassAction = "पास लें"
    override val supportAction = "सहायता"
    override val clearBalanceAction = "बैलेंस भरें →"
    override val topUpPayoutAction = "टॉप-अप / पेआउट →"
    override val awaitingPaymentTitle = "भुगतान प्रतीक्षित"
    override val atDropLocationTitle = "ड्रॉप पर पहुँचे"
    override val rideOngoingTitle = "सवारी जारी है"
    override val atPickupTitle = "पिकअप पर पहुँचे"
    override val headToPickupTitle = "पिकअप की ओर जाएँ"
    override val endTripAction = "ट्रिप समाप्त"
    override val detailsLabel = "विवरण"
    override val navigateToPickup = "पिकअप नेविगेशन (Google Maps)"
    override val navigateToDrop = "ड्रॉप नेविगेशन (Google Maps)"
    override val arrivedAtPickupCta = "पिकअप पर पहुँचे (3 मिनट फ्री टाइमर शुरू)"
    override val enter4DigitOtp = "4-अंकों का OTP डालें"
    override val completeRideCta = "सवारी पूरी करें"
    override val syncPaymentSummary = "भुगतान विवरण"
    override val yourEarningLabel = "आपकी कमाई"
    override val platformFeeUserPaid = "प्लेटफ़ॉर्म शुल्क (यात्री द्वारा)"
    override val totalToCollectLabel = "कुल वसूली राशि"
    override val collectAmountCta = "राशि प्राप्त करें"
    override val collectAmountFinishCta = "राशि प्राप्त करें और समाप्त करें"
    override val enterPassengerOtpTitle = "यात्री का 4-अंकों का OTP डालें"
    override val startRideCta = "सवारी शुरू करें"
    override val reachedDropConfirmTitle = "क्या ड्रॉप स्थान पर पहुँच गए?"
    override val reachedDropConfirmBody = "क्या आप यात्री के गंतव्य स्थान पर पहुँच चुके हैं?"
    override val congratulationsTitle = "बधाई हो!"
    override val rideCompletedSettled = "सवारी पूरी हुई और किराया सेटल हो गया"
    override val collectedCta = "राशि प्राप्त हुई"
    override val ratePassengerTitle = "यात्री को रेटिंग दें"
    override val negativeWalletTitle = "वॉलेट बैलेंस ऋणात्मक (Negative) है"
    override val negativeWalletBody = "ऑन-ड्यूटी होने से पहले कृपया अपना नेगेटिव वॉलेट बैलेंस (₹0 या अधिक) टॉप-अप करके क्लियर करें।"
    override val openWalletTopUp = "वॉलेट खोलें और टॉप-अप करें"
    override val challengeOnDutyRequiredTitle = "चैलेंज स्वीकार करने के लिए ऑन-ड्यूटी हों"
    override val challengeOnDutyRequiredBody = "आप केवल सक्रिय ऑन-ड्यूटी रहते हुए ही नए चैलेंज स्वीकार कर सकते हैं। पहले कैप्टन डैशबोर्ड से ऑन-ड्यूटी चालू करें।"
    override val acceptAndJoinChallenge = "चैलेंज स्वीकार करें"
    override val goOnDutyToAccept = "स्वीकार करने हेतु ऑन-ड्यूटी हों"
    override val noActiveChallengesTitle = "अभी कोई सक्रिय चैलेंज नहीं है"
    override val noActiveChallengesBody = "जब सवारी एडमिन नया राइड चैलेंज शुरू करेगा, तो आपको घंटी आइकन पर तुरंत अलर्ट मिलेगा।"
    override val noJoinedChallengesTitle = "आपने अभी कोई चैलेंज जॉइन नहीं किया है"
    override val noJoinedChallengesBody = "'सभी चैलेंज' देखें और फ्री ड्यूटी पास जीतने के लिए चैलेंज स्वीकार करें।"
    override val browseAllChallenges = "सभी चैलेंज देखें"
    override val targetLabel = "लक्ष्य"
    override val timeLimitLabel = "समय सीमा"
    override val rewardLabel = "इनाम"
    override val viewProgressAction = "प्रगति देखें"
    override val joinedBadge = "जॉइन किया"
    override val liveBadge = "लाइव"
    override val analyticsTitle = "कैप्टन विश्लेषण"
    override val periodDaily = "दैनिक"
    override val periodWeekly = "साप्ताहिक"
    override val periodMonthly = "मासिक"
    override val periodAllTime = "कुल समय"
    override val ridesVsEarningsTitle = "सवारी बनाम कमाई प्रगति"
    override val ridesGaugeLabel = "सवारियाँ"
    override val earningsGaugeLabel = "कमाई"
    override val tipsIncludedLabel = "टिप कमाई"
    override val avgPerRideLabel = "औसत / सवारी"
    override val totalDistanceLabel = "कुल दूरी"
    override val rideHistoryLast3DaysTitle = "सवारी इतिहास (पिछले 3 दिन)"
    override val rideHistoryLast3DaysEmpty = "पिछले 3 दिनों में कोई पूरी सवारी नहीं है।"
    override val reportIssue = "शिकायत दर्ज करें"
    override val helpLabel = "मदद"
    override val selfieVerificationTitle = "ऑन-ड्यूटी सेल्फी सत्यापन"
    override val captureSelfieGoOnDuty = "लाइव सेल्फी लें और ऑन-ड्यूटी हों"
    override val frontCameraRequired = "फ्रंट कैमरा आवश्यक है"
    override val grantCameraPermission = "कैमरा अनुमति दें"
    override val verifyingCaptainFace = "कैप्टन का चेहरा सत्यापित हो रहा है..."
    override val matchingFaceWithKyc = "KYC प्रोफ़ाइल से चेहरा मिलाया जा रहा है..."
    override val startingFrontCamera = "फ्रंट कैमरा शुरू हो रहा है..."
    override val livenessVerifiedTapBelow = "लाइवनेस सत्यापित! नीचे बटन दबाएँ।"
    override val selfieSecurityNote = "केवल लाइव फ्रंट कैमरा (गैलरी बंद है)। KYC प्रोफ़ाइल से मिलान कर दैनिक लॉग में सेव होगा।"
    override val adminOwnerPortalTitle = "सवारी ओनर पोर्टल"
    override val adminStaffPortalTitle = "स्टाफ पोर्टल"
    override val adminSubtitleOwner = "बिजनौर जिला रियल-टाइम संचालन"
    override val platformFeeEarningsTitle = "प्लेटफ़ॉर्म शुल्क कमाई"
    override val autoDispatchRadiusTitle = "ऑटो-डिस्पैच दायरा (किमी)"
    override val autoDispatchRadiusHint = "इस दायरे के भीतर सबसे नज़दीकी उपलब्ध कैप्टन को सवारी भेजें (1–30 किमी)।"
    override val referAndEarnTitle = "मेरे रेफरल"
    override val referralPausedNotice = "रेफरल प्रोग्राम एडमिन द्वारा अस्थायी रूप से रोका गया है। चालू होते ही इनाम फिर से मिलने लगेंगे।"
    override val passengerReferralHeroHeadline = "दोस्तों को बुलाएँ, बोनस वॉलेट कैश कमाएँ!"
    override val passengerReferralHeroSub = "रेफरल 15 दिन तक पेंडिंग रहेगा। 15 दिन में पहली सवारी पूरी होते ही यह सक्सेस होकर बोनस वॉलेट में जुड़ जाएगा।"
    override val captainReferralHeroHeadline = "साथी कैप्टन जोड़ें, बोनस वॉलेट कैश कमाएँ!"
    override val captainReferralHeroSub = "रेफरल 15 दिन तक पेंडिंग रहेगा। रेफर किए गए कैप्टन की पहली सवारी 15 दिन में पूरी होते ही बोनस वॉलेट में कैश जुड़ जाएगा।"
    override val yourReferralCodeLabel = "आपका सवारी रेफरल कोड"
    override val referralCodeHint = "साइन अप करते समय यह 10-अंकों का कोड डालें"
    override val copyCodeAction = "कोड कॉपी करें"
    override val codeCopiedToast = "रेफरल कोड कॉपी हो गया!"
    override val shareInviteAction = "इनवाइट शेयर करें"
    override val shareChooserTitle = "सवारी इनवाइट भेजें"
    override val referralStatsInvited = "कुल"
    override val referralStatsPending = "पेंडिंग"
    override val referralStatsEarned = "बोनस मिला"
    override val howItWorksTitle = "यह कैसे काम करता है (15-दिन नियम)"
    override val passengerStep1 = "बिजनौर में अपने दोस्तों और परिवार के साथ अपना रेफरल कोड शेयर करें।"
    override val passengerStep2 = "साइन अप के बाद रेफरल 15 दिन तक पेंडिंग रहेगा (पहली सवारी से पहले वॉलेट में पैसा नहीं जुड़ेगा)।"
    override val passengerStep3 = "15 दिन में पहली सवारी पूरी होते ही Success और बोनस वॉलेट में क्रेडिट! 15 दिन में न होने पर Failed दिखेगा।"
    override val captainStep1 = "बाइक, ई-रिक्शा, ऑटो और कार ड्राइवर साथियों के साथ अपना रेफरल कोड शेयर करें।"
    override val captainStep2 = "साइन अप व KYC के बाद रेफरल 15 दिन तक पेंडिंग रहेगा जब तक पहली सवारी पूरी न हो।"
    override val captainStep3 = "15 दिन में पहली सवारी पूरी होते ही Success और कैप्टन बोनस वॉलेट में क्रेडिट! न होने पर Failed दिखेगा।"
    override val haveReferralCodeTitle = "क्या आपके पास दोस्त का रेफरल कोड है?"
    override val haveReferralCodeDesc = "अपनी पहली सवारी से पहले दोस्त का 10-अंकों का सवारी नंबर डालें ताकि उन्हें रेफरल बोनस मिल सके।"
    override val enterFriendReferralCode = "दोस्त का 10-अंकों का रेफरल कोड"
    override val applyReferralCodeCta = "कोड लागू करें"
    override val referralLinkedBadge = "रेफरल जुड़ा है"
    override val yourReferralsTitle = "मेरी रेफरल लिस्ट"
    override val referralStatusRewarded = "सक्सेस"
    override val referralStatusPending = "पेंडिंग"
    override val referralEmptyTitle = "अभी कोई रेफरल नहीं"
    override val referralEmptyPassengerBody = "अपना कोड शेयर करें। 15 दिन में दोस्त की पहली सवारी पूरी होते ही बोनस वॉलेट में जुड़ जाएगा।"
    override val referralEmptyCaptainBody = "साथी ड्राइवरों को जोड़ें। 15 दिन में उनकी पहली सवारी पूरी होते ही रेफरल बोनस वॉलेट में जुड़ जाएगा।"
    override val freePassHoursSuffix = "घं. पास"
    override val navHomeTab = "होम"
    override val navBookRideTab = "सभी सेवाएँ"
    override val navWalletTab = "वॉलेट"
    override val navRideHistoryTab = "हिस्ट्री"
    override val liveLocationTitle = "आपकी लाइव लोकेशन"
    override val refreshLocationAction = "GPS रिफ्रेश"
    override val promoBannersTitle = "ऑफ़र और घोषणाएँ"
    override val activeNotificationsTitle = "सक्रिय सूचनाएँ"
    override val noActiveNotificationsTitle = "कोई नई सूचना नहीं"
    override val noActiveNotificationsBody = "लाइव राइड अपडेट, वॉलेट क्रेडिट और रेफरल अलर्ट यहाँ रीयल-टाइम में दिखेंगे।"
    override val rideHistoryEmptyTitle = "अभी कोई राइड नहीं"
    override val rideHistoryEmptyBody = "आपकी पूरी और रद्द की गई सवारी राइड्स का पूरा विवरण यहाँ दिखाई देगा।"
    override val navSearchRideTab = "राइड खोजें"
    override val captainSeekingRidesTitle = "आसपास की राइड खोजी जा रही है..."
    override val captainSeekingPausedTitle = "राइड खोज रुकी हुई है (ऑफ़लाइन)"
    override val captainGoOnlineSeekCta = "ऑन-ड्यूटी हों और राइड खोजें"
}

fun stringsFor(language: SawariLanguage): SawariStrings = when (language) {
    SawariLanguage.ENGLISH -> EnglishSawariStrings
    SawariLanguage.HINDI -> HindiSawariStrings
}

val LocalSawariStrings = staticCompositionLocalOf<SawariStrings> { EnglishSawariStrings }

fun SawariStrings.tr(en: String, hi: String): String =
    if (language == SawariLanguage.HINDI) hi else en

@Composable
fun sawariText(en: String, hi: String): String =
    if (LocalSawariStrings.current.language == SawariLanguage.HINDI) hi else en

@Composable
fun SawariLanguageTogglePill(
    language: SawariLanguage,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(14.dp),
        color = if (language == SawariLanguage.HINDI) SawariAmberSurface else CharcoalSurface,
        border = BorderStroke(
            width = 1.5.dp,
            color = if (language == SawariLanguage.HINDI) SawariAmberDark else SawariAmber
        ),
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .testTag("language_toggle_button")
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 8.dp else 10.dp,
                vertical = if (compact) 8.dp else 9.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Translate,
                contentDescription = "Switch Language",
                tint = SawariAmberDark,
                modifier = Modifier.size(if (compact) 16.dp else 17.dp)
            )
            Text(
                text = if (compact) {
                    if (language == SawariLanguage.ENGLISH) "हिन्दी" else "EN"
                } else {
                    if (language == SawariLanguage.ENGLISH) "EN | हिं" else "हिं | EN"
                },
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
