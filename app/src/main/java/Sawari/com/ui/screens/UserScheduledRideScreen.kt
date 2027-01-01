package Sawari.com.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Commute
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.ElectricRickshaw
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import Sawari.com.geo.BijnorGeoFence
import Sawari.com.geo.BijnorGeocodingService
import Sawari.com.geo.BijnorRoutingService
import Sawari.com.geo.GeoPoint
import Sawari.com.geo.MercatorMapProjection
import Sawari.com.geo.fetchFreshBijnorLocation
import Sawari.com.geo.hasLocationPermission
import Sawari.com.model.ActiveCaptain
import Sawari.com.model.BijnorLocation
import Sawari.com.model.BookingCategory
import Sawari.com.model.FareSettings
import Sawari.com.model.FavoriteLocation
import Sawari.com.model.SawariRide
import Sawari.com.model.ScheduledRideBooking
import Sawari.com.model.ServiceBookingStatus
import Sawari.com.model.defaultOutstationRoutes
import Sawari.com.model.detectOutstationDestination
import Sawari.com.model.formatIndianDialNumber
import Sawari.com.ui.components.BijnorDistrictMapView
import Sawari.com.ui.components.Sawari3DGlassCard
import Sawari.com.ui.i18n.LocalSawariStrings
import Sawari.com.ui.i18n.SawariLanguage
import Sawari.com.ui.i18n.localizedName
import Sawari.com.ui.i18n.tr
import Sawari.com.ui.theme.CharcoalSurface
import Sawari.com.ui.theme.ElevatedCard
import Sawari.com.ui.theme.GlassBorder
import Sawari.com.ui.theme.ObsidianBg
import Sawari.com.ui.theme.OnAmberText
import Sawari.com.ui.theme.SawariAmber
import Sawari.com.ui.theme.SawariAmberDark
import Sawari.com.ui.theme.SawariAmberSurface
import Sawari.com.ui.theme.SawariBlue
import Sawari.com.ui.theme.SawariBlueSurface
import Sawari.com.ui.theme.SawariCoral
import Sawari.com.ui.theme.SawariCoralSurface
import Sawari.com.ui.theme.SawariEmerald
import Sawari.com.ui.theme.SawariEmeraldBright
import Sawari.com.ui.theme.SawariEmeraldSurface
import Sawari.com.ui.theme.SubtleDivider
import Sawari.com.ui.theme.TextPrimary
import Sawari.com.ui.theme.TextSecondary
import Sawari.com.ui.theme.sawariTextFieldColors
import Sawari.com.viewmodel.PinSelectionMode
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

private enum class ScheduledStage {
    LOCATION_ENTRY,
    PIN_ON_MAP,
    BOOKING_DETAILS,
    SEARCHING,
    MY_BOOKINGS
}

private enum class ScheduledEntryField {
    PICKUP,
    DROP
}

private data class ScheduledSearchSnapshot(
    val category: BookingCategory,
    val pickupAddress: String,
    val dropAddress: String,
    val distanceKm: Double,
    val estimatedFareInr: Long,
    val scheduledForMillis: Long
)

private val scheduledTimeSlots = listOf(
    "6:00 AM" to 6,
    "8:00 AM" to 8,
    "10:00 AM" to 10,
    "1:00 PM" to 13,
    "4:00 PM" to 16,
    "7:00 PM" to 19,
    "9:00 PM" to 21
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserScheduledRideScreen(
    currentPickup: BijnorLocation,
    fareSettings: FareSettings,
    myScheduledRides: List<ScheduledRideBooking>,
    isBusy: Boolean,
    placeSearchResults: List<BijnorLocation> = emptyList(),
    isSearchingPlaces: Boolean = false,
    userFavorites: List<FavoriteLocation> = emptyList(),
    userRides: List<SawariRide> = emptyList(),
    onlineCaptains: List<ActiveCaptain> = emptyList(),
    isSatellite: Boolean = false,
    onToggleSatellite: () -> Unit = {},
    onSearchPlaces: (String) -> Unit = {},
    onClearPlaceSearch: () -> Unit = {},
    onSetGpsLocation: (Double, Double) -> Unit = { _, _ -> },
    onSaveFavorite: (String, String, Double, Double, String) -> Unit = { _, _, _, _, _ -> },
    onDeleteFavorite: (String) -> Unit = {},
    onShowMessage: (String) -> Unit = {},
    onCreateScheduledRide: (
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
        onDone: () -> Unit
    ) -> Unit,
    onPayScheduledOnline: (ScheduledRideBooking) -> Unit = {},
    onCancelScheduledRide: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalSawariStrings.current
    val isHindi = strings.language == SawariLanguage.HINDI
    val scope = rememberCoroutineScope()
    val geocodingService = remember(context) { BijnorGeocodingService(context) }
    val routingService = remember { BijnorRoutingService() }
    val knownOutstationRoutes = remember { defaultOutstationRoutes() }
    val dateFmt = remember { SimpleDateFormat("EEE, dd MMM • hh:mm a", Locale.getDefault()) }
    val timeOnlyFmt = remember { SimpleDateFormat("hh:mm a", Locale.getDefault()) }

    var stage by remember { mutableStateOf(ScheduledStage.LOCATION_ENTRY) }
    var focusedField by remember { mutableStateOf(ScheduledEntryField.DROP) }
    var pinOnMapTarget by remember { mutableStateOf(ScheduledEntryField.DROP) }

    val defaultPickupText = remember(currentPickup, isHindi) {
        val cleaned = BijnorGeoFence.sanitizeLocationLabel(
            rawLabel = currentPickup.displayName,
            lat = currentPickup.lat,
            lng = currentPickup.lng,
            isPickup = true
        )
        if (cleaned.startsWith("Current Pickup Location", ignoreCase = true) ||
            cleaned.startsWith("Bijnor District Center", ignoreCase = true)
        ) {
            if (isHindi) "आपकी वर्तमान लोकेशन" else "Your Current Location"
        } else {
            cleaned
        }
    }

    val hasValidBijnorPickupCoords = remember(currentPickup) {
        (currentPickup.lat != 0.0 || currentPickup.lng != 0.0) &&
            BijnorGeoFence.isInsideBijnorBounds(currentPickup.lat, currentPickup.lng)
    }

    var pickupAddress by remember {
        mutableStateOf(
            if (hasValidBijnorPickupCoords && currentPickup.displayName.isNotBlank()) defaultPickupText else ""
        )
    }
    var pickupPoint by remember {
        mutableStateOf<GeoPoint?>(
            if (hasValidBijnorPickupCoords) {
                GeoPoint(currentPickup.lat, currentPickup.lng)
            } else {
                null
            }
        )
    }
    LaunchedEffect(currentPickup, hasValidBijnorPickupCoords, defaultPickupText) {
        if (pickupPoint == null && hasValidBijnorPickupCoords) {
            pickupPoint = GeoPoint(currentPickup.lat, currentPickup.lng)
            if (pickupAddress.isBlank() && defaultPickupText.isNotBlank()) {
                pickupAddress = defaultPickupText
            }
        }
    }
    var dropAddress by remember { mutableStateOf("") }
    var dropPoint by remember { mutableStateOf<GeoPoint?>(null) }

    var pickupInput by remember { mutableStateOf("") }
    var dropInput by remember { mutableStateOf("") }
    var locationWarning by remember { mutableStateOf<String?>(null) }

    var routeDistanceKm by remember { mutableDoubleStateOf(3.0) }
    var isCalculatingDistance by remember { mutableStateOf(false) }

    var selectedCategory by remember { mutableStateOf(BookingCategory.AUTO_FULL) }
    var selectedDayOffset by remember { mutableIntStateOf(1) } // 0 = Today, 1 = Tomorrow, 2 = +2 Days
    var pickedHour by remember { mutableIntStateOf(8) }
    var pickedMinute by remember { mutableIntStateOf(0) }
    var showTimePickerDialog by remember { mutableStateOf(false) }
    var notes by remember { mutableStateOf("") }

    var riderLabel by remember { mutableStateOf(strings.tr("For me", "मेरे लिए")) }
    var showRiderDialog by remember { mutableStateOf(false) }

    val pickupFocusRequester = remember { FocusRequester() }
    val dropFocusRequester = remember { FocusRequester() }

    val bijnorOnlyMsg = strings.tr(
        "Scheduled rides are available inside Bijnor District only. Use Outstation for outside trips.",
        "शेड्यूल राइड केवल बिजनौर ज़िले के अंदर उपलब्ध है। बाहर जाने के लिए आउटस्टेशन चुनें।"
    )
    val pickupInsideBijnorMsg = strings.tr(
        "Pickup / current location must be inside Bijnor District.",
        "पिकअप / वर्तमान लोकेशन बिजनौर ज़िले के अंदर होनी चाहिए।"
    )
    val futureTimeMsg = strings.tr(
        "Please pick a scheduled time at least 10 minutes ahead.",
        "कृपया कम से कम 10 मिनट बाद का समय चुनें।"
    )

    // Hide bookings that were cancelled BEFORE any Captain accepted them
    val visibleMyScheduled = remember(myScheduledRides) {
        myScheduledRides.filterNot { booking ->
            booking.status == ServiceBookingStatus.CANCELLED.wireValue && booking.assignedCaptainUid.isBlank()
        }
    }

    var waitingForAcceptance by remember { mutableStateOf(false) }
    var trackingBookingId by remember { mutableStateOf<String?>(null) }
    var knownBookingIdsBeforeSubmit by remember { mutableStateOf<Set<String>>(emptySet()) }
    var searchStartedAtMillis by remember { mutableLongStateOf(0L) }
    var pendingSearchSnapshot by remember { mutableStateOf<ScheduledSearchSnapshot?>(null) }

    val activeSearchBooking = remember(visibleMyScheduled, trackingBookingId, knownBookingIdsBeforeSubmit) {
        when {
            trackingBookingId != null -> visibleMyScheduled.firstOrNull {
                it.id == trackingBookingId && it.status == ServiceBookingStatus.SCHEDULED.wireValue
            }
            else -> visibleMyScheduled.firstOrNull {
                it.status == ServiceBookingStatus.SCHEDULED.wireValue && it.id !in knownBookingIdsBeforeSubmit
            } ?: visibleMyScheduled.firstOrNull {
                it.status == ServiceBookingStatus.SCHEDULED.wireValue
            }
        }
    }

    val trackedBooking = remember(visibleMyScheduled, trackingBookingId) {
        trackingBookingId?.let { id -> visibleMyScheduled.firstOrNull { it.id == id } }
    }

    LaunchedEffect(visibleMyScheduled, waitingForAcceptance, trackingBookingId) {
        if (!waitingForAcceptance) return@LaunchedEffect
        if (trackingBookingId == null) {
            val newlyCreated = visibleMyScheduled
                .filter { it.status == ServiceBookingStatus.SCHEDULED.wireValue && it.id !in knownBookingIdsBeforeSubmit }
                .maxByOrNull { it.createdAt }
            if (newlyCreated != null) {
                trackingBookingId = newlyCreated.id
                if (newlyCreated.createdAt > 0L) {
                    searchStartedAtMillis = newlyCreated.createdAt
                }
            }
            return@LaunchedEffect
        }
        val current = trackedBooking ?: return@LaunchedEffect
        when (current.status) {
            ServiceBookingStatus.ACCEPTED.wireValue -> {
                waitingForAcceptance = false
                trackingBookingId = null
                pendingSearchSnapshot = null
                onShowMessage(
                    strings.tr(
                        "Captain accepted your scheduled ride!",
                        "कैप्टन ने आपकी शेड्यूल राइड स्वीकार कर ली है!"
                    )
                )
                stage = ScheduledStage.MY_BOOKINGS
            }
            ServiceBookingStatus.CANCELLED.wireValue -> {
                waitingForAcceptance = false
                trackingBookingId = null
                pendingSearchSnapshot = null
                if (stage == ScheduledStage.SEARCHING) {
                    stage = ScheduledStage.LOCATION_ENTRY
                }
            }
        }
    }

    BackHandler {
        when (stage) {
            ScheduledStage.LOCATION_ENTRY -> onBack()
            ScheduledStage.PIN_ON_MAP -> stage = ScheduledStage.LOCATION_ENTRY
            ScheduledStage.BOOKING_DETAILS -> {
                focusedField = ScheduledEntryField.DROP
                stage = ScheduledStage.LOCATION_ENTRY
            }
            ScheduledStage.SEARCHING -> stage = ScheduledStage.MY_BOOKINGS
            ScheduledStage.MY_BOOKINGS -> stage = ScheduledStage.LOCATION_ENTRY
        }
    }

    LaunchedEffect(stage, focusedField) {
        if (stage == ScheduledStage.LOCATION_ENTRY) {
            onClearPlaceSearch()
            delay(90L)
            runCatching {
                when (focusedField) {
                    ScheduledEntryField.PICKUP -> pickupFocusRequester.requestFocus()
                    ScheduledEntryField.DROP -> dropFocusRequester.requestFocus()
                }
            }
        }
    }

    // Calculate real road distance inside Bijnor whenever Pickup & Drop pins change
    LaunchedEffect(pickupPoint, dropPoint) {
        val pPt = pickupPoint
        val dPt = dropPoint
        if (pPt != null && dPt != null &&
            BijnorGeoFence.isInsideBijnorBounds(pPt.latitude, pPt.longitude) &&
            BijnorGeoFence.isInsideBijnorBounds(dPt.latitude, dPt.longitude)
        ) {
            isCalculatingDistance = true
            val route = routingService.fetchRoute(
                pickupLat = pPt.latitude,
                pickupLng = pPt.longitude,
                dropLat = dPt.latitude,
                dropLng = dPt.longitude
            )
            routeDistanceKm = maxOf(1.0, route.distanceKm)
            isCalculatingDistance = false
        } else {
            routeDistanceKm = 3.0
            isCalculatingDistance = false
        }
    }

    val gpsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fetchFreshBijnorLocation(
                context = context,
                onResult = { lat, lng ->
                    if (!BijnorGeoFence.isInsideBijnorBounds(lat, lng)) {
                        onShowMessage(pickupInsideBijnorMsg)
                    } else {
                        onSetGpsLocation(lat, lng)
                        pickupPoint = GeoPoint(lat, lng)
                        pickupAddress = BijnorGeoFence.resolveNearestAreaName(lat, lng, isPickup = true)
                        locationWarning = null
                        focusedField = ScheduledEntryField.DROP
                    }
                }
            )
        }
    }

    fun requestCurrentGpsPickup() {
        if (hasLocationPermission(context)) {
            fetchFreshBijnorLocation(
                context = context,
                onResult = { lat, lng ->
                    if (!BijnorGeoFence.isInsideBijnorBounds(lat, lng)) {
                        onShowMessage(pickupInsideBijnorMsg)
                    } else {
                        onSetGpsLocation(lat, lng)
                        pickupPoint = GeoPoint(lat, lng)
                        val label = BijnorGeoFence.resolveNearestAreaName(lat, lng, isPickup = true)
                        pickupAddress = label
                        locationWarning = null
                        focusedField = ScheduledEntryField.DROP
                        scope.launch {
                            val geocoded = geocodingService.reverseGeocodeInsideBijnor(lat, lng)
                            val clean = BijnorGeoFence.sanitizeLocationLabel(geocoded, lat, lng, isPickup = true)
                            if (pickupPoint?.latitude == lat && pickupPoint?.longitude == lng) {
                                pickupAddress = clean
                            }
                        }
                    }
                },
                onUnavailable = {
                    if (hasValidBijnorPickupCoords && defaultPickupText.isNotBlank()) {
                        pickupAddress = defaultPickupText
                        pickupPoint = GeoPoint(currentPickup.lat, currentPickup.lng)
                        locationWarning = null
                        focusedField = ScheduledEntryField.DROP
                    } else {
                        onShowMessage(pickupInsideBijnorMsg)
                    }
                }
            )
        } else {
            gpsPermissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }

    val selectableCategories = remember {
        listOf(
            BookingCategory.BIKE_TAXI,
            BookingCategory.E_RICKSHAW_FULL,
            BookingCategory.AUTO_FULL,
            BookingCategory.CAR_TAXI
        )
    }

    val scheduledMillis = remember(selectedDayOffset, pickedHour, pickedMinute) {
        Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, selectedDayOffset)
            set(Calendar.HOUR_OF_DAY, pickedHour)
            set(Calendar.MINUTE, pickedMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val isScheduledTimeTooSoon = scheduledMillis <= System.currentTimeMillis() + 10 * 60_000L

    val estimatedFareInr = remember(selectedCategory, routeDistanceKm, fareSettings) {
        BijnorGeoFence.calculateSlabFareInr(
            category = selectedCategory,
            distanceKm = routeDistanceKm,
            seatsCount = 1,
            fareSettings = fareSettings
        )
    }

    val matchingFavorite: (Double, Double, String) -> FavoriteLocation? = remember(userFavorites) {
        { lat, lng, title ->
            userFavorites.firstOrNull { fav ->
                (lat != 0.0 && lng != 0.0 && abs(fav.lat - lat) < 0.005 && abs(fav.lng - lng) < 0.005) ||
                    fav.address.equals(title, ignoreCase = true) ||
                    fav.label.equals(title, ignoreCase = true)
            }
        }
    }

    val activeQuery = if (focusedField == ScheduledEntryField.PICKUP) pickupInput.trim() else dropInput.trim()
    val filteredLocalSearchResults = remember(placeSearchResults) {
        placeSearchResults.filter { loc ->
            BijnorGeoFence.isInsideBijnorBounds(loc.lat, loc.lng)
        }
    }
    val suggestedPlaces: List<BijnorLocation> = remember(
        activeQuery,
        filteredLocalSearchResults,
        userFavorites,
        userRides
    ) {
        if (activeQuery.length >= 2) {
            val seen = mutableSetOf<String>()
            val matches = mutableListOf<BijnorLocation>()
            val lower = activeQuery.lowercase()
            filteredLocalSearchResults.forEach { loc ->
                if (seen.add(loc.displayName.trim().lowercase())) {
                    matches.add(loc)
                }
            }
            BijnorGeoFence.PROMINENT_LOCALITY_LOCATIONS
                .filter { it.displayName.lowercase().contains(lower) }
                .forEach { loc ->
                    if (seen.add(loc.displayName.trim().lowercase())) {
                        matches.add(loc)
                    }
                }
            matches
        } else {
            val seen = mutableSetOf<String>()
            val list = mutableListOf<BijnorLocation>()
            userFavorites.forEach { fav ->
                if (BijnorGeoFence.isInsideBijnorBounds(fav.lat, fav.lng)) {
                    val key = fav.address.trim().lowercase()
                    if (seen.add(key)) {
                        list.add(BijnorLocation("${fav.label} • ${fav.address}", fav.lat, fav.lng))
                    }
                }
            }
            userRides.take(10).forEach { ride ->
                val lat = if (focusedField == ScheduledEntryField.PICKUP) ride.pickupLat else ride.dropLat
                val lng = if (focusedField == ScheduledEntryField.PICKUP) ride.pickupLng else ride.dropLng
                val addr = if (focusedField == ScheduledEntryField.PICKUP) ride.pickupAddress else ride.dropAddress
                if (addr.isNotBlank() && BijnorGeoFence.isInsideBijnorBounds(lat, lng)) {
                    val clean = BijnorGeoFence.sanitizeLocationLabel(
                        addr,
                        lat,
                        lng,
                        isPickup = focusedField == ScheduledEntryField.PICKUP
                    )
                    if (seen.add(clean.lowercase())) {
                        list.add(BijnorLocation(clean, lat, lng))
                    }
                }
            }
            BijnorGeoFence.PROMINENT_LOCALITY_LOCATIONS.forEach { loc ->
                if (seen.add(loc.displayName.trim().lowercase())) {
                    list.add(loc)
                }
            }
            list
        }
    }

    fun selectPlace(place: BijnorLocation) {
        if (!BijnorGeoFence.isInsideBijnorBounds(place.lat, place.lng)) {
            locationWarning = bijnorOnlyMsg
            onShowMessage(bijnorOnlyMsg)
            return
        }
        locationWarning = null
        onClearPlaceSearch()
        val point = GeoPoint(place.lat, place.lng)
        if (focusedField == ScheduledEntryField.PICKUP) {
            pickupAddress = place.displayName
            pickupPoint = point
            pickupInput = ""
            if (dropAddress.isNotBlank() && dropPoint != null) {
                stage = ScheduledStage.BOOKING_DETAILS
            } else {
                focusedField = ScheduledEntryField.DROP
            }
        } else {
            if (pickupPoint == null && hasValidBijnorPickupCoords && defaultPickupText.isNotBlank()) {
                pickupAddress = defaultPickupText
                pickupPoint = GeoPoint(currentPickup.lat, currentPickup.lng)
            }
            if (pickupPoint == null || pickupAddress.isBlank()) {
                onShowMessage(pickupInsideBijnorMsg)
                focusedField = ScheduledEntryField.PICKUP
                return
            }
            dropAddress = place.displayName
            dropPoint = point
            dropInput = ""
            stage = ScheduledStage.BOOKING_DETAILS
        }
    }

    if (showTimePickerDialog) {
        val timePickerState = rememberTimePickerState(
            initialHour = pickedHour,
            initialMinute = pickedMinute,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showTimePickerDialog = false },
            containerColor = CharcoalSurface,
            title = {
                Text(
                    text = strings.tr("Select Pickup Time", "पिकअप समय चुनें"),
                    color = TextPrimary,
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                Button(
                    onClick = {
                        pickedHour = timePickerState.hour
                        pickedMinute = timePickerState.minute
                        showTimePickerDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SawariAmber,
                        contentColor = OnAmberText
                    ),
                    modifier = Modifier.testTag("scheduled_time_picker_confirm")
                ) {
                    Text(strings.tr("Set Time", "समय सेट करें"), fontWeight = FontWeight.ExtraBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePickerDialog = false }) {
                    Text(strings.cancel, color = TextSecondary)
                }
            }
        )
    }

    if (showRiderDialog) {
        val defaultSelf = strings.tr("For me", "मेरे लिए")
        var customName by remember(riderLabel) {
            mutableStateOf(
                if (riderLabel == defaultSelf || riderLabel == "For me" || riderLabel == "मेरे लिए") "" else riderLabel
            )
        }
        AlertDialog(
            onDismissRequest = { showRiderDialog = false },
            containerColor = CharcoalSurface,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            icon = { Icon(Icons.Rounded.Person, contentDescription = null, tint = SawariAmber) },
            title = {
                Text(
                    text = strings.tr("Who is taking this ride?", "यह सवारी किसके लिए है?"),
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        onClick = {
                            riderLabel = defaultSelf
                            showRiderDialog = false
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = SawariAmberSurface,
                        border = BorderStroke(1.dp, SawariAmber),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = defaultSelf,
                            style = MaterialTheme.typography.titleSmall,
                            color = SawariAmberDark,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        )
                    }
                    OutlinedTextField(
                        value = customName,
                        onValueChange = { customName = it.take(24) },
                        label = { Text(strings.tr("Friend / Family member name", "दोस्त या परिवार का नाम")) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = sawariTextFieldColors(focusedBorderColor = SawariAmberDark),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val t = customName.trim()
                        riderLabel = if (t.isNotEmpty()) t else defaultSelf
                        showRiderDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SawariAmber,
                        contentColor = OnAmberText
                    )
                ) {
                    Text(strings.save, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRiderDialog = false }) {
                    Text(strings.cancel, color = TextSecondary)
                }
            }
        )
    }

    when (stage) {
        ScheduledStage.LOCATION_ENTRY -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianBg)
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // Top Bar: Back | Drop/Pickup | For me
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 6.dp, end = 16.dp, top = 8.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("scheduled_ride_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = strings.back,
                                tint = TextPrimary
                            )
                        }
                        Column {
                            Text(
                                text = if (focusedField == ScheduledEntryField.PICKUP) {
                                    strings.tr("Pickup", "पिकअप")
                                } else {
                                    strings.tr("Schedule Ride", "राइड शेड्यूल करें")
                                },
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.testTag("scheduled_entry_title")
                            )
                            Text(
                                text = strings.tr("Bijnor District • Pre-book ride", "बिजनौर ज़िला • पहले से राइड बुक करें"),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }

                    Surface(
                        onClick = { showRiderDialog = true },
                        shape = CircleShape,
                        color = CharcoalSurface,
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("scheduled_for_me_selector")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = riderLabel.ifBlank { strings.tr("For me", "मेरे लिए") },
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = strings.tr("Change rider", "राइडर बदलें"),
                                tint = TextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Unified Dual Input Card (Green Pickup -> Red Drop)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CharcoalSurface,
                    border = BorderStroke(1.dp, GlassBorder),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.width(22.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(SawariEmerald),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                )
                            }
                            Canvas(
                                modifier = Modifier
                                    .width(2.dp)
                                    .height(26.dp)
                            ) {
                                drawLine(
                                    color = Color(0xFF64748B),
                                    start = Offset(size.width / 2f, 2f),
                                    end = Offset(size.width / 2f, size.height - 2f),
                                    strokeWidth = 3f,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(SawariCoral),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                )
                            }
                        }

                        Spacer(Modifier.width(10.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable {
                                        focusedField = ScheduledEntryField.PICKUP
                                        locationWarning = null
                                    }
                                    .testTag("scheduled_pickup_row"),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (focusedField == ScheduledEntryField.PICKUP) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(modifier = Modifier.weight(1f)) {
                                            if (pickupInput.isEmpty()) {
                                                Text(
                                                    text = strings.tr("Pickup location", "पिकअप लोकेशन"),
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    color = TextSecondary
                                                )
                                            }
                                            BasicTextField(
                                                value = pickupInput,
                                                onValueChange = { next ->
                                                    pickupInput = next
                                                    locationWarning = if (next.trim().length >= 3 && detectOutstationDestination(next, knownOutstationRoutes) != null) {
                                                        bijnorOnlyMsg
                                                    } else null
                                                    onSearchPlaces(next)
                                                },
                                                singleLine = true,
                                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                                    color = TextPrimary,
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                cursorBrush = SolidColor(SawariEmeraldBright),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .focusRequester(pickupFocusRequester)
                                                    .testTag("scheduled_pickup_input")
                                            )
                                        }
                                        if (pickupInput.isNotEmpty()) {
                                            IconButton(
                                                onClick = {
                                                    pickupInput = ""
                                                    locationWarning = null
                                                    onClearPlaceSearch()
                                                }
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Close,
                                                    contentDescription = strings.tr("Clear", "हटाएं"),
                                                    tint = TextSecondary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        } else {
                                            IconButton(
                                                onClick = { requestCurrentGpsPickup() },
                                                modifier = Modifier.testTag("scheduled_pickup_gps_btn")
                                            ) {
                                                Icon(
                                                    Icons.Rounded.MyLocation,
                                                    contentDescription = strings.tr("Use GPS location", "वर्तमान GPS लोकेशन"),
                                                    tint = SawariEmeraldBright,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    Text(
                                        text = pickupAddress.ifBlank { defaultPickupText.ifBlank { strings.tr("Pickup location", "पिकअप लोकेशन") } },
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = if (pickupAddress.isNotBlank() || hasValidBijnorPickupCoords) TextPrimary else TextSecondary,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(vertical = 12.dp)
                                    )
                                }
                            }

                            HorizontalDivider(color = SubtleDivider)

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable {
                                        focusedField = ScheduledEntryField.DROP
                                        locationWarning = null
                                    }
                                    .testTag("scheduled_drop_row"),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (focusedField == ScheduledEntryField.DROP) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(modifier = Modifier.weight(1f)) {
                                            if (dropInput.isEmpty()) {
                                                Text(
                                                    text = strings.tr("Drop location", "ड्रॉप लोकेशन"),
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    color = TextSecondary
                                                )
                                            }
                                            BasicTextField(
                                                value = dropInput,
                                                onValueChange = { next ->
                                                    dropInput = next
                                                    locationWarning = if (next.trim().length >= 3 && detectOutstationDestination(next, knownOutstationRoutes) != null) {
                                                        bijnorOnlyMsg
                                                    } else null
                                                    onSearchPlaces(next)
                                                },
                                                singleLine = true,
                                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                                    color = TextPrimary,
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                cursorBrush = SolidColor(SawariCoral),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .focusRequester(dropFocusRequester)
                                                    .testTag("scheduled_drop_input")
                                            )
                                        }
                                        if (dropInput.isNotEmpty()) {
                                            IconButton(
                                                onClick = {
                                                    dropInput = ""
                                                    locationWarning = null
                                                    onClearPlaceSearch()
                                                }
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Close,
                                                    contentDescription = strings.tr("Clear", "हटाएं"),
                                                    tint = TextSecondary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    Text(
                                        text = dropAddress.ifBlank { strings.tr("Drop location", "ड्रॉप लोकेशन") },
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = if (dropAddress.isNotBlank()) TextPrimary else TextSecondary,
                                        fontWeight = if (dropAddress.isNotBlank()) FontWeight.SemiBold else FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(vertical = 12.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Action Pills: [Select on map] & [My Scheduled (count)]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = {
                            pinOnMapTarget = focusedField
                            locationWarning = null
                            stage = ScheduledStage.PIN_ON_MAP
                        },
                        shape = CircleShape,
                        color = CharcoalSurface,
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("scheduled_select_on_map_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = TextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = strings.tr("Select on map", "मैप पर चुनें"),
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Surface(
                        onClick = { stage = ScheduledStage.MY_BOOKINGS },
                        shape = CircleShape,
                        color = if (visibleMyScheduled.isNotEmpty()) SawariBlueSurface else CharcoalSurface,
                        border = BorderStroke(
                            1.dp,
                            if (visibleMyScheduled.isNotEmpty()) SawariBlue.copy(alpha = 0.6f) else GlassBorder
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("scheduled_my_bookings_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = if (visibleMyScheduled.isNotEmpty()) SawariBlue else TextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (visibleMyScheduled.isNotEmpty()) {
                                    strings.tr("My Rides (${visibleMyScheduled.size})", "मेरी राइड्स (${visibleMyScheduled.size})")
                                } else {
                                    strings.tr("My Rides", "मेरी राइड्स")
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = if (visibleMyScheduled.isNotEmpty()) SawariBlue else TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (locationWarning != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SawariCoralSurface,
                        border = BorderStroke(1.2.dp, SawariCoral.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .testTag("scheduled_bijnor_warning_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = SawariCoral,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = locationWarning.orEmpty(),
                                style = MaterialTheme.typography.labelMedium,
                                color = SawariCoral,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                if (isSearchingPlaces) {
                    LinearProgressIndicator(
                        color = SawariAmber,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .imePadding(),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    if (focusedField == ScheduledEntryField.PICKUP && activeQuery.length < 2) {
                        item(key = "scheduled_gps_pickup") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { requestCurrentGpsPickup() }
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                                    .testTag("scheduled_use_gps_row"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = SawariEmeraldSurface,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.MyLocation,
                                            contentDescription = null,
                                            tint = SawariEmeraldBright,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.tr("Your Current Location", "आपकी वर्तमान लोकेशन"),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (hasValidBijnorPickupCoords) defaultPickupText else pickupInsideBijnorMsg,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (hasValidBijnorPickupCoords) TextSecondary else SawariCoral,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            HorizontalDivider(color = SubtleDivider, modifier = Modifier.padding(start = 68.dp))
                        }
                    }

                    if (suggestedPlaces.isEmpty() && activeQuery.length >= 2 && !isSearchingPlaces) {
                        item(key = "scheduled_no_bijnor_match") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Place, contentDescription = null, tint = SawariCoral, modifier = Modifier.size(34.dp))
                                Text(
                                    text = strings.tr(
                                        "No place found inside Bijnor District",
                                        "बिजनौर ज़िले के अंदर कोई स्थान नहीं मिला"
                                    ),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = bijnorOnlyMsg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        items(
                            items = suggestedPlaces,
                            key = { "sched_place_${focusedField.name}_${it.displayName}_${it.lat}_${it.lng}" }
                        ) { place ->
                            val existingFav = matchingFavorite(place.lat, place.lng, place.displayName)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectPlace(place) }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = ElevatedCard,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (activeQuery.length < 2) Icons.Rounded.History else Icons.Rounded.Place,
                                            contentDescription = null,
                                            tint = if (focusedField == ScheduledEntryField.PICKUP) SawariEmerald else SawariCoral,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                val parts = place.displayName.split(",").map { it.trim() }.filter { it.isNotBlank() }
                                val title = parts.firstOrNull() ?: place.displayName
                                val sub = parts.drop(1).joinToString(", ").ifBlank {
                                    strings.tr("Bijnor District", "बिजनौर ज़िला")
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = sub,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (existingFav != null) {
                                            onDeleteFavorite(existingFav.id)
                                        } else {
                                            onSaveFavorite(title, place.displayName, place.lat, place.lng, "PLACE")
                                        }
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = if (existingFav != null) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                        contentDescription = strings.tr("Save favorite", "पसंदीदा सहेजें"),
                                        tint = if (existingFav != null) SawariCoral else TextSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            HorizontalDivider(color = SubtleDivider, modifier = Modifier.padding(start = 68.dp))
                        }
                    }
                }
            }
        }

        ScheduledStage.PIN_ON_MAP -> {
            val isPickingPickup = pinOnMapTarget == ScheduledEntryField.PICKUP
            val initialCenter = if (isPickingPickup) {
                pickupPoint ?: BijnorGeoFence.DISTRICT_CENTER
            } else {
                dropPoint ?: pickupPoint ?: BijnorGeoFence.DISTRICT_CENTER
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianBg)
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                Surface(color = CharcoalSurface, shadowElevation = 2.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { stage = ScheduledStage.LOCATION_ENTRY },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back, tint = TextPrimary)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isPickingPickup) {
                                    strings.tr("Pin Pickup on Bijnor Map", "बिजनौर मैप पर पिकअप पिन करें")
                                } else {
                                    strings.tr("Pin Drop on Bijnor Map", "बिजनौर मैप पर ड्रॉप पिन करें")
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = strings.tr(
                                    "Drag map to position pin inside Bijnor District",
                                    "बिजनौर ज़िले के अंदर पिन रखने के लिए मैप खिसकाएं"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    BijnorDistrictMapView(
                        pickupLatLng = pickupPoint,
                        dropLatLng = dropPoint,
                        routePoints = emptyList(),
                        onlineCaptains = onlineCaptains,
                        isSatellite = isSatellite,
                        allowOutsideBijnorBounds = false,
                        pinMode = if (isPickingPickup) PinSelectionMode.PICKUP else PinSelectionMode.DROP,
                        interactivePins = true,
                        onToggleSatellite = onToggleSatellite,
                        onPinMoved = { point, _ ->
                            if (!BijnorGeoFence.isInsideBijnorBounds(point.latitude, point.longitude)) {
                                onShowMessage(bijnorOnlyMsg)
                            }
                        },
                        onRequestGpsCenter = { requestCurrentGpsPickup() },
                        cameraFocusTarget = initialCenter,
                        cameraFocusZoom = 14.5,
                        cameraFocusSeq = 1,
                        onCenterPinConfirmed = { point, _ ->
                            if (!BijnorGeoFence.isInsideBijnorBounds(point.latitude, point.longitude)) {
                                onShowMessage(bijnorOnlyMsg)
                                return@BijnorDistrictMapView
                            }
                            val fallbackLabel = BijnorGeoFence.resolveNearestAreaName(
                                point.latitude,
                                point.longitude,
                                isPickup = isPickingPickup
                            )
                            if (isPickingPickup) {
                                pickupPoint = point
                                pickupAddress = fallbackLabel
                                locationWarning = null
                                stage = ScheduledStage.LOCATION_ENTRY
                                focusedField = ScheduledEntryField.DROP
                                scope.launch {
                                    val geocoded = geocodingService.reverseGeocodeInsideBijnor(point.latitude, point.longitude)
                                    val clean = BijnorGeoFence.sanitizeLocationLabel(geocoded, point.latitude, point.longitude, isPickup = true)
                                    if (pickupPoint?.latitude == point.latitude && pickupPoint?.longitude == point.longitude) {
                                        pickupAddress = clean
                                    }
                                }
                            } else {
                                if (pickupPoint == null && hasValidBijnorPickupCoords && defaultPickupText.isNotBlank()) {
                                    pickupAddress = defaultPickupText
                                    pickupPoint = GeoPoint(currentPickup.lat, currentPickup.lng)
                                }
                                if (pickupPoint == null || pickupAddress.isBlank()) {
                                    onShowMessage(pickupInsideBijnorMsg)
                                    focusedField = ScheduledEntryField.PICKUP
                                    stage = ScheduledStage.LOCATION_ENTRY
                                    return@BijnorDistrictMapView
                                }
                                dropPoint = point
                                dropAddress = fallbackLabel
                                locationWarning = null
                                stage = ScheduledStage.BOOKING_DETAILS
                                scope.launch {
                                    val geocoded = geocodingService.reverseGeocodeInsideBijnor(point.latitude, point.longitude)
                                    val clean = BijnorGeoFence.sanitizeLocationLabel(geocoded, point.latitude, point.longitude, isPickup = false)
                                    if (dropPoint?.latitude == point.latitude && dropPoint?.longitude == point.longitude) {
                                        dropAddress = clean
                                    }
                                }
                            }
                        },
                        centerPinTooltipText = if (isPickingPickup) {
                            strings.tr("Pick up here", "यहाँ से उठाएं")
                        } else {
                            strings.tr("Drop here", "यहाँ पहुंचाएं")
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        ScheduledStage.BOOKING_DETAILS -> {
            val canSubmit = !isBusy &&
                !isCalculatingDistance &&
                pickupAddress.isNotBlank() &&
                dropAddress.isNotBlank() &&
                pickupPoint != null &&
                dropPoint != null &&
                !isScheduledTimeTooSoon

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianBg)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                Surface(color = CharcoalSurface, shadowElevation = 2.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                focusedField = ScheduledEntryField.DROP
                                stage = ScheduledStage.LOCATION_ENTRY
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("scheduled_details_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back, tint = TextPrimary)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.tr("Schedule Ride Details", "शेड्यूल राइड विवरण"),
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = strings.tr(
                                    "Pre-book Bijnor District ride at your chosen time",
                                    "बिजनौर ज़िले में अपने समय पर राइड बुक करें"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("scheduled_ride_list"),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item(key = "schedule_form") {
                        Sawari3DGlassCard(highlighted = true, accentColor = SawariAmber) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Tappable Pickup -> Drop route summary
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = ElevatedCard,
                                    border = BorderStroke(1.dp, GlassBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    focusedField = ScheduledEntryField.PICKUP
                                                    stage = ScheduledStage.LOCATION_ENTRY
                                                }
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(SawariEmerald)
                                            )
                                            Text(
                                                text = pickupAddress,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = TextPrimary,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = strings.tr("Edit", "बदलें"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = SawariBlue,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        HorizontalDivider(color = SubtleDivider)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    focusedField = ScheduledEntryField.DROP
                                                    stage = ScheduledStage.LOCATION_ENTRY
                                                }
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(SawariCoral)
                                            )
                                            Text(
                                                text = dropAddress,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = TextPrimary,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = strings.tr("Change", "बदलें"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = SawariBlue,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                // Vehicle Selector with live distance slab fare on each option
                                Text(
                                    text = strings.tr("Select Vehicle", "वाहन चुनें"),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    selectableCategories.forEach { category ->
                                        val isSelected = selectedCategory == category
                                        val catFare = BijnorGeoFence.calculateSlabFareInr(
                                            category = category,
                                            distanceKm = routeDistanceKm,
                                            seatsCount = 1,
                                            fareSettings = fareSettings
                                        )
                                        val vIcon = when (category) {
                                            BookingCategory.BIKE_TAXI -> Icons.Rounded.TwoWheeler
                                            BookingCategory.E_RICKSHAW_FULL -> Icons.Rounded.ElectricRickshaw
                                            BookingCategory.AUTO_FULL -> Icons.Rounded.Commute
                                            else -> Icons.Rounded.DirectionsCar
                                        }
                                        Surface(
                                            onClick = { selectedCategory = category },
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (isSelected) SawariEmeraldSurface else ElevatedCard,
                                            border = BorderStroke(
                                                if (isSelected) 1.5.dp else 1.dp,
                                                if (isSelected) SawariEmerald else GlassBorder
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("scheduled_vehicle_${category.name}")
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                Icon(
                                                    imageVector = vIcon,
                                                    contentDescription = null,
                                                    tint = if (isSelected) SawariEmeraldBright else TextSecondary,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = category.localizedName(strings.language),
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = TextPrimary,
                                                        fontWeight = FontWeight.ExtraBold
                                                    )
                                                    Text(
                                                        text = "${String.format(Locale.US, "%.1f", routeDistanceKm)} km • ${strings.tr("Guaranteed pre-booked pickup", "निश्चित समय पर पिकअप")}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = TextSecondary
                                                    )
                                                }
                                                Text(
                                                    text = "₹$catFare",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = if (isSelected) SawariEmeraldBright else SawariAmberDark,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                            }
                                        }
                                    }
                                }

                                // Day Selector
                                Text(
                                    text = strings.tr("Pickup Date & Time", "पिकअप की तारीख और समय"),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val dayOptions = if (isHindi) {
                                        listOf("आज" to 0, "कल" to 1, "+2 दिन" to 2)
                                    } else {
                                        listOf("Today" to 0, "Tomorrow" to 1, "+2 Days" to 2)
                                    }
                                    dayOptions.forEach { (label, offset) ->
                                        FilterChip(
                                            selected = selectedDayOffset == offset,
                                            onClick = { selectedDayOffset = offset },
                                            label = { Text(label, fontWeight = FontWeight.Bold) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = SawariBlueSurface,
                                                selectedLabelColor = SawariBlue
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("scheduled_day_$offset")
                                        )
                                    }
                                }

                                // Quick Time Presets
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    scheduledTimeSlots.forEach { (label, hour) ->
                                        FilterChip(
                                            selected = pickedHour == hour && pickedMinute == 0,
                                            onClick = {
                                                pickedHour = hour
                                                pickedMinute = 0
                                            },
                                            label = { Text(label, fontWeight = FontWeight.SemiBold) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = SawariAmberSurface,
                                                selectedLabelColor = SawariAmberDark
                                            )
                                        )
                                    }
                                }

                                // Exact TimePicker Card (non-clipping Change button matching Outstation)
                                val selectedTimeLabel = remember(scheduledMillis) {
                                    timeOnlyFmt.format(Date(scheduledMillis))
                                }
                                Surface(
                                    onClick = { showTimePickerDialog = true },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isScheduledTimeTooSoon) SawariCoralSurface else SawariAmberSurface,
                                    border = BorderStroke(
                                        1.25.dp,
                                        if (isScheduledTimeTooSoon) SawariCoral.copy(alpha = 0.7f) else SawariAmber.copy(alpha = 0.65f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("scheduled_open_time_picker_button")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Schedule,
                                                contentDescription = null,
                                                tint = if (isScheduledTimeTooSoon) SawariCoral else SawariAmberDark,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                val dayText = when (selectedDayOffset) {
                                                    0 -> strings.tr("Today", "आज")
                                                    1 -> strings.tr("Tomorrow", "कल")
                                                    else -> strings.tr("+2 Days", "+2 दिन")
                                                }
                                                Text(
                                                    text = strings.tr(
                                                        "Pickup: $dayText at $selectedTimeLabel",
                                                        "पिकअप: $dayText, $selectedTimeLabel"
                                                    ),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = TextPrimary,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = if (isScheduledTimeTooSoon) futureTimeMsg else dateFmt.format(Date(scheduledMillis)),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isScheduledTimeTooSoon) SawariCoral else TextSecondary,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = CharcoalSurface,
                                            border = BorderStroke(1.dp, SawariAmber.copy(alpha = 0.7f))
                                        ) {
                                            Text(
                                                text = strings.tr("Change", "बदलें"),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = SawariAmberDark,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = notes,
                                    onValueChange = { notes = it },
                                    label = { Text(strings.tr("Notes (Optional: luggage, train time)", "नोट्स (वैकल्पिक: सामान, ट्रेन का समय)")) },
                                    singleLine = true,
                                    colors = sawariTextFieldColors(focusedBorderColor = SawariAmberDark),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("scheduled_notes_input")
                                )

                                // Live Fare Summary Card
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = SawariEmeraldSurface,
                                    border = BorderStroke(1.dp, SawariEmerald.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = dateFmt.format(Date(scheduledMillis)),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = SawariEmeraldBright,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = if (isCalculatingDistance) {
                                                    strings.tr("Calculating road distance...", "सड़क की दूरी की गणना हो रही है...")
                                                } else {
                                                    strings.tr(
                                                        "${String.format(Locale.US, "%.1f", routeDistanceKm)} km • Pay Cash or Razorpay after Captain accepts",
                                                        "${String.format(Locale.US, "%.1f", routeDistanceKm)} किमी • कैप्टन स्वीकार करने पर नकद या ऑनलाइन दें"
                                                    )
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextSecondary
                                            )
                                        }
                                        Text(
                                            text = "${strings.tr("Est.", "अनुमानित")} ₹$estimatedFareInr",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = SawariEmerald,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }

                                Button(
                                    onClick = {
                                        val pPt = pickupPoint
                                        val dPt = dropPoint
                                        if (pPt == null || !BijnorGeoFence.isInsideBijnorBounds(pPt.latitude, pPt.longitude)) {
                                            onShowMessage(pickupInsideBijnorMsg)
                                            return@Button
                                        }
                                        if (dPt == null || !BijnorGeoFence.isInsideBijnorBounds(dPt.latitude, dPt.longitude)) {
                                            onShowMessage(bijnorOnlyMsg)
                                            return@Button
                                        }
                                        if (isScheduledTimeTooSoon) {
                                            onShowMessage(futureTimeMsg)
                                            return@Button
                                        }
                                        val effectiveNotes = buildString {
                                            val selfEng = "For me"
                                            val selfHi = "मेरे लिए"
                                            if (riderLabel.isNotBlank() && riderLabel != selfEng && riderLabel != selfHi) {
                                                append("Rider: $riderLabel")
                                            }
                                            if (notes.isNotBlank()) {
                                                if (isNotEmpty()) append(" • ")
                                                append(notes.trim())
                                            }
                                        }
                                        val snapshot = ScheduledSearchSnapshot(
                                            category = selectedCategory,
                                            pickupAddress = pickupAddress,
                                            dropAddress = dropAddress,
                                            distanceKm = routeDistanceKm,
                                            estimatedFareInr = estimatedFareInr,
                                            scheduledForMillis = scheduledMillis
                                        )
                                        val previousIds = visibleMyScheduled.map { it.id }.toSet()
                                        onCreateScheduledRide(
                                            selectedCategory,
                                            pickupAddress,
                                            pPt.latitude,
                                            pPt.longitude,
                                            dropAddress,
                                            dPt.latitude,
                                            dPt.longitude,
                                            scheduledMillis,
                                            estimatedFareInr,
                                            effectiveNotes
                                        ) {
                                            knownBookingIdsBeforeSubmit = previousIds
                                            pendingSearchSnapshot = snapshot
                                            trackingBookingId = null
                                            searchStartedAtMillis = System.currentTimeMillis()
                                            waitingForAcceptance = true
                                            dropAddress = ""
                                            dropPoint = null
                                            notes = ""
                                            stage = ScheduledStage.SEARCHING
                                        }
                                    },
                                    enabled = canSubmit,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SawariAmber,
                                        contentColor = OnAmberText
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("scheduled_submit_button")
                                ) {
                                    if (isBusy) {
                                        CircularProgressIndicator(
                                            color = OnAmberText,
                                            strokeWidth = 2.5.dp,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = strings.tr("Searching...", "खोज रहे हैं..."),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    } else {
                                        Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = strings.tr(
                                                "Confirm Scheduled Ride • ₹$estimatedFareInr",
                                                "शेड्यूल राइड पक्की करें • ₹$estimatedFareInr"
                                            ),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (visibleMyScheduled.isNotEmpty()) {
                        item(key = "details_my_scheduled_header") {
                            Text(
                                text = strings.tr("My Scheduled Rides (${visibleMyScheduled.size})", "मेरी शेड्यूल की गई राइड्स (${visibleMyScheduled.size})"),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        items(visibleMyScheduled, key = { "det_${it.id}" }) { booking ->
                            ScheduledRideBookingCard(
                                booking = booking,
                                isBusy = isBusy,
                                dateFmt = dateFmt,
                                onPayOnline = { onPayScheduledOnline(booking) },
                                onCallCaptain = { phone ->
                                    val dialNum = formatIndianDialNumber(phone)
                                    if (dialNum.isNotBlank()) {
                                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$dialNum")))
                                    }
                                },
                                onTrackSearching = if (booking.status == ServiceBookingStatus.SCHEDULED.wireValue) {
                                    {
                                        trackingBookingId = booking.id
                                        pendingSearchSnapshot = null
                                        searchStartedAtMillis = booking.createdAt.takeIf { it > 0L } ?: System.currentTimeMillis()
                                        waitingForAcceptance = true
                                        stage = ScheduledStage.SEARCHING
                                    }
                                } else null,
                                onCancel = { onCancelScheduledRide(booking.id) }
                            )
                        }
                    }
                }
            }
        }

        ScheduledStage.SEARCHING -> {
            ScheduledSearchingScreen(
                booking = activeSearchBooking,
                snapshot = pendingSearchSnapshot,
                searchStartedAtMillis = searchStartedAtMillis,
                isBusy = isBusy,
                dateFmt = dateFmt,
                onViewBookings = { stage = ScheduledStage.MY_BOOKINGS },
                onCancelRequest = {
                    val targetId = activeSearchBooking?.id ?: trackingBookingId
                    if (!targetId.isNullOrBlank()) {
                        onCancelScheduledRide(targetId)
                        waitingForAcceptance = false
                        trackingBookingId = null
                        pendingSearchSnapshot = null
                        stage = ScheduledStage.LOCATION_ENTRY
                    }
                },
                onBack = { stage = ScheduledStage.MY_BOOKINGS }
            )
        }

        ScheduledStage.MY_BOOKINGS -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianBg)
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                Surface(color = CharcoalSurface, shadowElevation = 2.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { stage = ScheduledStage.LOCATION_ENTRY },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("scheduled_bookings_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back, tint = TextPrimary)
                        }
                        Text(
                            text = strings.tr("My Scheduled Rides (${visibleMyScheduled.size})", "मेरी शेड्यूल की गई राइड्स (${visibleMyScheduled.size})"),
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (visibleMyScheduled.isEmpty()) {
                        item(key = "my_scheduled_empty") {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = CharcoalSurface,
                                border = BorderStroke(1.dp, GlassBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.DirectionsCar, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(30.dp))
                                    Text(
                                        strings.tr("No scheduled rides yet", "अभी कोई शेड्यूल राइड नहीं है"),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        strings.tr(
                                            "Book ahead for guaranteed Captain pickup at your chosen time inside Bijnor District.",
                                            "बिजनौर ज़िले में अपने समय पर सुनिश्चित कैप्टन पिकअप के लिए पहले से बुक करें।"
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        textAlign = TextAlign.Center
                                    )
                                    Button(
                                        onClick = {
                                            focusedField = ScheduledEntryField.DROP
                                            stage = ScheduledStage.LOCATION_ENTRY
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = SawariAmber,
                                            contentColor = OnAmberText
                                        ),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text(strings.tr("Schedule a Ride", "राइड शेड्यूल करें"), fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                            }
                        }
                    } else {
                        items(visibleMyScheduled, key = { it.id }) { booking ->
                            ScheduledRideBookingCard(
                                booking = booking,
                                isBusy = isBusy,
                                dateFmt = dateFmt,
                                onPayOnline = { onPayScheduledOnline(booking) },
                                onCallCaptain = { phone ->
                                    val dialNum = formatIndianDialNumber(phone)
                                    if (dialNum.isNotBlank()) {
                                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$dialNum")))
                                    }
                                },
                                onTrackSearching = if (booking.status == ServiceBookingStatus.SCHEDULED.wireValue) {
                                    {
                                        trackingBookingId = booking.id
                                        pendingSearchSnapshot = null
                                        searchStartedAtMillis = booking.createdAt.takeIf { it > 0L } ?: System.currentTimeMillis()
                                        waitingForAcceptance = true
                                        stage = ScheduledStage.SEARCHING
                                    }
                                } else null,
                                onCancel = { onCancelScheduledRide(booking.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScheduledSearchingScreen(
    booking: ScheduledRideBooking?,
    snapshot: ScheduledSearchSnapshot?,
    searchStartedAtMillis: Long,
    isBusy: Boolean,
    dateFmt: SimpleDateFormat,
    onViewBookings: () -> Unit,
    onCancelRequest: () -> Unit,
    onBack: () -> Unit
) {
    val strings = LocalSawariStrings.current
    val category = if (booking != null) {
        BookingCategory.fromRaw(booking.bookingCategory, booking.vehicleType)
    } else {
        snapshot?.category ?: BookingCategory.AUTO_FULL
    }
    val vehicleLabel = category.localizedName(strings.language)
    val vehicleIcon = when (category) {
        BookingCategory.BIKE_TAXI -> Icons.Rounded.TwoWheeler
        BookingCategory.E_RICKSHAW_FULL -> Icons.Rounded.ElectricRickshaw
        BookingCategory.AUTO_FULL -> Icons.Rounded.Commute
        else -> Icons.Rounded.DirectionsCar
    }
    val pickupLabel = booking?.pickupAddress?.takeIf { it.isNotBlank() } ?: snapshot?.pickupAddress.orEmpty()
    val dropLabel = booking?.dropAddress?.takeIf { it.isNotBlank() } ?: snapshot?.dropAddress.orEmpty()
    val fareInr = booking?.estimatedFareInr?.takeIf { it > 0L } ?: snapshot?.estimatedFareInr ?: 0L
    val scheduledForMillis = booking?.scheduledForMillis?.takeIf { it > 0L } ?: snapshot?.scheduledForMillis ?: 0L
    val distanceKm = snapshot?.distanceKm ?: 0.0
    val canCancel = !isBusy && !booking?.id.isNullOrBlank()

    val effectiveStart = remember(booking?.createdAt, searchStartedAtMillis) {
        when {
            booking != null && booking.createdAt > 0L -> booking.createdAt
            searchStartedAtMillis > 0L -> searchStartedAtMillis
            else -> System.currentTimeMillis()
        }
    }
    var elapsedSeconds by remember(effectiveStart) {
        mutableIntStateOf(((System.currentTimeMillis() - effectiveStart).coerceAtLeast(0L) / 1000L).toInt())
    }
    LaunchedEffect(effectiveStart) {
        while (true) {
            elapsedSeconds = ((System.currentTimeMillis() - effectiveStart).coerceAtLeast(0L) / 1000L).toInt()
            delay(1000L)
        }
    }
    val formattedTimer = remember(elapsedSeconds) {
        val mins = elapsedSeconds / 60
        val secs = elapsedSeconds % 60
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }

    val infiniteTransition = rememberInfiniteTransition(label = "scheduled_radar")
    val ring1Progress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sched_ring1"
    )
    val ring2Progress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, delayMillis = 660, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sched_ring2"
    )
    val ring3Progress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, delayMillis = 1320, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sched_ring3"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("scheduled_searching_screen")
    ) {
        Surface(color = CharcoalSurface, shadowElevation = 2.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("scheduled_searching_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = strings.back,
                        tint = TextPrimary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.tr("Searching Captain", "कैप्टन खोज रहे हैं"),
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = strings.tr("Scheduled Ride • $vehicleLabel", "शेड्यूल राइड • $vehicleLabel"),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = SawariAmberSurface,
                    border = BorderStroke(1.dp, SawariAmber.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(SawariAmberDark)
                        )
                        Text(
                            text = formattedTimer,
                            style = MaterialTheme.typography.labelSmall,
                            color = SawariAmberDark,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
            }
        }

        LinearProgressIndicator(
            modifier = Modifier.fillMaxWidth(),
            color = SawariAmber,
            trackColor = SawariAmberSurface
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item(key = "sched_radar_header") {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier.size(196.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        listOf(ring1Progress, ring2Progress, ring3Progress).forEach { progress ->
                            Box(
                                modifier = Modifier
                                    .size(78.dp)
                                    .scale(1f + (progress * 1.45f))
                                    .alpha((1f - progress) * 0.55f)
                                    .clip(CircleShape)
                                    .background(SawariAmber.copy(alpha = 0.28f))
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = SawariAmberSurface,
                            border = BorderStroke(2.dp, SawariAmber),
                            shadowElevation = 6.dp,
                            modifier = Modifier.size(82.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = vehicleIcon,
                                    contentDescription = strings.tr("Searching for $vehicleLabel Captain", "$vehicleLabel कैप्टन खोज रहे हैं"),
                                    tint = SawariAmberDark,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = strings.tr(
                            "Searching nearby $vehicleLabel Captains...",
                            "आस-पास $vehicleLabel कैप्टन खोज रहे हैं..."
                        ),
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = strings.tr(
                            "Please wait while an available Captain accepts your scheduled ride.",
                            "कृपया प्रतीक्षा करें जब तक कोई उपलब्ध कैप्टन आपकी शेड्यूल राइड स्वीकार करता है।"
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }

            item(key = "sched_route_summary") {
                Sawari3DGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    accentColor = SawariAmber
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = SawariBlueSurface
                                ) {
                                    Text(
                                        text = vehicleLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SawariBlue,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                if (distanceKm > 0.0) {
                                    Text(
                                        text = "${String.format(Locale.US, "%.1f", distanceKm)} km",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextSecondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            if (fareInr > 0L) {
                                Text(
                                    text = "${strings.tr("Est.", "अनुमानित")} ₹$fareInr",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = SawariAmberDark,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        HorizontalDivider(color = SubtleDivider)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(11.dp)
                                        .clip(CircleShape)
                                        .background(SawariEmerald)
                                )
                                Box(
                                    modifier = Modifier
                                        .width(2.dp)
                                        .height(22.dp)
                                        .background(GlassBorder)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(11.dp)
                                        .clip(CircleShape)
                                        .background(SawariCoral)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Column {
                                    Text(
                                        text = strings.tr("Pickup", "पिकअप"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                    Text(
                                        text = pickupLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Column {
                                    Text(
                                        text = strings.tr("Drop", "ड्रॉप"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                    Text(
                                        text = dropLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        if (scheduledForMillis > 0L) {
                            HorizontalDivider(color = SubtleDivider)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = SawariBlue,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${strings.tr("Scheduled Pickup", "शेड्यूल पिकअप")}: ${dateFmt.format(Date(scheduledForMillis))}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            item(key = "sched_searching_hint") {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SawariEmeraldSurface,
                    border = BorderStroke(1.dp, SawariEmerald.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.tr(
                            "As soon as a Captain accepts, their name, vehicle details & phone number will appear automatically.",
                            "कैप्टन के स्वीकार करते ही उनका नाम, वाहन विवरण और फोन नंबर अपने आप दिख जाएगा।"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = SawariEmeraldBright,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }
        }

        Surface(color = CharcoalSurface, shadowElevation = 6.dp) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onViewBookings,
                    border = BorderStroke(1.dp, SawariBlue.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("scheduled_searching_view_bookings_button")
                ) {
                    Text(
                        text = strings.tr("View My Scheduled Rides", "मेरी शेड्यूल राइड्स देखें"),
                        color = SawariBlue,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                OutlinedButton(
                    onClick = onCancelRequest,
                    enabled = canCancel,
                    border = BorderStroke(1.dp, SawariCoral.copy(alpha = if (canCancel) 0.7f else 0.3f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("scheduled_searching_cancel_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = if (canCancel) SawariCoral else TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = strings.tr("Cancel Request", "अनुरोध रद्द करें"),
                        color = if (canCancel) SawariCoral else TextSecondary,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
private fun ScheduledRideBookingCard(
    booking: ScheduledRideBooking,
    isBusy: Boolean,
    dateFmt: SimpleDateFormat,
    onPayOnline: () -> Unit,
    onCallCaptain: (String) -> Unit,
    onTrackSearching: (() -> Unit)? = null,
    onCancel: () -> Unit
) {
    val strings = LocalSawariStrings.current
    val statusColor = when (booking.status) {
        ServiceBookingStatus.ACCEPTED.wireValue -> SawariEmerald
        ServiceBookingStatus.COMPLETED.wireValue -> SawariBlue
        ServiceBookingStatus.CANCELLED.wireValue -> SawariCoral
        else -> SawariAmberDark
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CharcoalSurface,
        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("scheduled_booking_item_${booking.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (booking.scheduledForMillis > 0L) dateFmt.format(Date(booking.scheduledForMillis)) else strings.tr("Scheduled", "शेड्यूल की गई"),
                    style = MaterialTheme.typography.labelLarge,
                    color = SawariAmberDark,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = CircleShape,
                    color = statusColor.copy(alpha = 0.16f)
                ) {
                    val localizedStatus = when (booking.status) {
                        ServiceBookingStatus.SCHEDULED.wireValue -> strings.tr("SCHEDULED", "शेड्यूल्ड")
                        ServiceBookingStatus.ACCEPTED.wireValue -> strings.tr("ACCEPTED", "स्वीकृत")
                        ServiceBookingStatus.COMPLETED.wireValue -> strings.tr("COMPLETED", "पूर्ण")
                        ServiceBookingStatus.CANCELLED.wireValue -> strings.tr("CANCELLED", "रद्द")
                        else -> booking.status.uppercase(Locale.getDefault())
                    }
                    Text(
                        text = localizedStatus,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Text(
                text = "${strings.tr("From", "पिकअप")}: ${booking.pickupAddress}",
                style = MaterialTheme.typography.bodySmall,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${strings.tr("To", "ड्रॉप")}: ${booking.dropAddress}",
                style = MaterialTheme.typography.bodySmall,
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${BookingCategory.fromRaw(booking.bookingCategory, booking.vehicleType).localizedName(strings.language)} • ${strings.tr("Est.", "अनुमानित")} ₹${booking.estimatedFareInr}",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )

            if (booking.assignedCaptainName.isNotBlank()) {
                HorizontalDivider(color = GlassBorder)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${strings.tr("Assigned Captain", "नियुक्त कैप्टन")}: ${booking.assignedCaptainName}",
                            style = MaterialTheme.typography.labelMedium,
                            color = SawariEmeraldBright,
                            fontWeight = FontWeight.Bold
                        )
                        if (booking.assignedCaptainVehicle.isNotBlank()) {
                            Text(
                                text = booking.assignedCaptainVehicle,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                    if (booking.assignedCaptainPhone.isNotBlank()) {
                        IconButton(
                            onClick = { onCallCaptain(booking.assignedCaptainPhone) },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(SawariEmeraldSurface)
                        ) {
                            Icon(Icons.Rounded.Call, contentDescription = strings.tr("Call Captain", "कैप्टन को कॉल करें"), tint = SawariEmerald)
                        }
                    }
                }
            }

            if (booking.isPaidOnline) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SawariEmeraldSurface,
                    border = BorderStroke(1.dp, SawariEmerald.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.tr(
                            "Paid Online ₹${booking.onlinePaidAmount.coerceAtLeast(booking.estimatedFareInr)} (${booking.paymentMethodDisplayLabel}) • Do not pay cash",
                            "ऑनलाइन भुगतान पूर्ण ₹${booking.onlinePaidAmount.coerceAtLeast(booking.estimatedFareInr)} (${booking.paymentMethodDisplayLabel}) • नकद न दें"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = SawariEmeraldBright,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            } else if (booking.status == ServiceBookingStatus.ACCEPTED.wireValue &&
                booking.assignedCaptainUid.isNotBlank() &&
                booking.estimatedFareInr > 0L
            ) {
                Button(
                    onClick = onPayOnline,
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = SawariEmerald),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pay_scheduled_online_${booking.id}")
                ) {
                    Text(
                        text = strings.tr(
                            "Pay ₹${booking.estimatedFareInr} Online (Razorpay / UPI)",
                            "₹${booking.estimatedFareInr} ऑनलाइन दें (Razorpay / UPI)"
                        ),
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            if (booking.status == ServiceBookingStatus.SCHEDULED.wireValue && onTrackSearching != null) {
                Button(
                    onClick = onTrackSearching,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SawariAmber,
                        contentColor = OnAmberText
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("track_scheduled_searching_${booking.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DirectionsCar,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = strings.tr("View Live Search Status", "लाइव खोज स्थिति देखें"),
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            if (booking.status == ServiceBookingStatus.SCHEDULED.wireValue ||
                (booking.status == ServiceBookingStatus.ACCEPTED.wireValue && !booking.isPaidOnline)
            ) {
                OutlinedButton(
                    onClick = onCancel,
                    enabled = !isBusy,
                    border = BorderStroke(1.dp, SawariCoral.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("cancel_scheduled_${booking.id}")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, tint = SawariCoral, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.tr("Cancel Booking", "बुकिंग रद्द करें"), color = SawariCoral, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
