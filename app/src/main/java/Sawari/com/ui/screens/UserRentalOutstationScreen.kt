package Sawari.com.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Commute
import androidx.compose.material.icons.rounded.DirectionsCar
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import Sawari.com.geo.BijnorGeoFence
import Sawari.com.geo.GeoPoint
import Sawari.com.model.ActiveCaptain
import Sawari.com.model.BijnorLocation
import Sawari.com.model.FavoriteLocation
import Sawari.com.model.OutstationCitySuggestion
import Sawari.com.model.OutstationRouteConfig
import Sawari.com.model.RentalOutstationBooking
import Sawari.com.model.SawariFeatureConfig
import Sawari.com.model.SawariRide
import Sawari.com.model.ServiceBookingStatus
import Sawari.com.model.TRIP_MODE_OUTSTATION
import Sawari.com.model.VehicleType
import Sawari.com.model.buildOutstationCitySuggestions
import Sawari.com.model.calculateDynamicOutstationQuote
import Sawari.com.model.formatIndianDialNumber
import Sawari.com.model.isBijnorDistrictTownName
import Sawari.com.model.isInsideBijnorDistrictQuery
import Sawari.com.ui.components.BijnorDistrictMapView
import Sawari.com.viewmodel.PinSelectionMode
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
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay
import kotlin.math.abs

private enum class OutstationStage {
    LOCATION_ENTRY,
    PIN_ON_MAP,
    BOOKING_DETAILS,
    SEARCHING,
    MY_BOOKINGS
}

private data class OutstationSearchSnapshot(
    val pickupAddress: String,
    val dropAddress: String,
    val destinationLabel: String,
    val distanceKm: Int,
    val fareInr: Long,
    val roundTrip: Boolean,
    val scheduledForMillis: Long
)

private enum class OutstationEntryField {
    PICKUP,
    DROP
}

private data class OutstationDropRow(
    val title: String,
    val subtitle: String,
    val fareInr: Long? = null,
    val route: OutstationRouteConfig? = null,
    val dropValue: String,
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val isCustomManual: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserRentalOutstationScreen(
    currentPickup: BijnorLocation,
    featureConfig: SawariFeatureConfig,
    myBookings: List<RentalOutstationBooking>,
    isBusy: Boolean,
    pickupSearchResults: List<BijnorLocation> = emptyList(),
    isSearchingPickup: Boolean = false,
    outstationSearchResults: List<BijnorLocation> = emptyList(),
    isSearchingOutstation: Boolean = false,
    userFavorites: List<FavoriteLocation> = emptyList(),
    userRides: List<SawariRide> = emptyList(),
    onlineCaptains: List<ActiveCaptain> = emptyList(),
    isSatellite: Boolean = false,
    onToggleSatellite: () -> Unit = {},
    onSearchPickup: (String) -> Unit = {},
    onClearPickupSearch: () -> Unit = {},
    onSearchOutstation: (String) -> Unit = {},
    onClearOutstationSearch: () -> Unit = {},
    onResolveOutstationMapLabel: (Double, Double, (String) -> Unit) -> Unit = { lat, lng, cb ->
        cb(BijnorGeoFence.formatCoordinatesLabel(lat, lng))
    },
    onSaveFavorite: (String, String, Double, Double, String) -> Unit = { _, _, _, _, _ -> },
    onDeleteFavorite: (String) -> Unit = {},
    onShowMessage: (String) -> Unit = {},
    onCreateBooking: (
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
        onDone: () -> Unit
    ) -> Unit,
    onPayRentalOnline: (RentalOutstationBooking) -> Unit = {},
    onCancelBooking: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalSawariStrings.current
    val isHindi = strings.language == SawariLanguage.HINDI
    val dateFmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }
    val timeOnlyFmt = remember { SimpleDateFormat("hh:mm a", Locale.getDefault()) }

    val outstationRoutes = featureConfig.activeOutstationRoutes
    val localPlaceNames = remember {
        BijnorGeoFence.PROMINENT_LOCALITY_LOCATIONS.map { it.displayName }
    }
    val curatedOutstationSuggestions = remember(outstationRoutes) {
        buildOutstationCitySuggestions(outstationRoutes)
    }

    var stage by remember { mutableStateOf(OutstationStage.LOCATION_ENTRY) }
    var focusedField by remember { mutableStateOf(OutstationEntryField.DROP) }
    var pinOnMapTarget by remember { mutableStateOf(OutstationEntryField.DROP) }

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
        mutableStateOf(
            if (hasValidBijnorPickupCoords) {
                GeoPoint(currentPickup.lat, currentPickup.lng)
            } else {
                BijnorGeoFence.DISTRICT_CENTER
            }
        )
    }
    LaunchedEffect(currentPickup, hasValidBijnorPickupCoords, defaultPickupText) {
        if (pickupAddress.isBlank() && hasValidBijnorPickupCoords) {
            pickupPoint = GeoPoint(currentPickup.lat, currentPickup.lng)
            if (defaultPickupText.isNotBlank()) {
                pickupAddress = defaultPickupText
            }
        }
    }
    var dropAddress by remember { mutableStateOf("") }
    var selectedOutstationId by remember { mutableStateOf<String?>(null) }
    var isRoundTrip by remember { mutableStateOf(false) }
    var manualOutstationDistanceKm by remember { mutableIntStateOf(60) }
    var manualDistanceText by remember { mutableStateOf("60") }

    var pickupInput by remember { mutableStateOf("") }
    var dropInput by remember { mutableStateOf("") }
    var outstationValidationError by remember { mutableStateOf<String?>(null) }

    var riderLabel by remember { mutableStateOf(strings.tr("For me", "मेरे लिए")) }
    var showRiderDialog by remember { mutableStateOf(false) }

    // Schedule mode: 0 = Right Now, 1 = Scheduled Today, 2 = Scheduled Tomorrow
    val initialScheduleCal = remember {
        Calendar.getInstance().apply { add(Calendar.HOUR_OF_DAY, 1) }
    }
    var scheduleMode by remember { mutableIntStateOf(0) }
    var pickedHour by remember { mutableIntStateOf(initialScheduleCal.get(Calendar.HOUR_OF_DAY)) }
    var pickedMinute by remember { mutableIntStateOf(initialScheduleCal.get(Calendar.MINUTE)) }
    var showTimePickerDialog by remember { mutableStateOf(false) }
    var notes by remember { mutableStateOf("") }

    val pickupFocusRequester = remember { FocusRequester() }
    val dropFocusRequester = remember { FocusRequester() }

    val pleaseEnterOutstationMsg = strings.tr(
        "Please enter outstation name",
        "कृपया आउटस्टेशन का नाम दर्ज करें"
    )

    val outstationOnlySubMsg = strings.tr(
        "Destinations inside Bijnor District are not available for Outstation.",
        "बिजनौर ज़िले के अंदर की जगह आउटस्टेशन में नहीं चुनी जा सकती।"
    )

    val pickupInsideBijnorMsg = strings.tr(
        "Pickup / current location must be inside Bijnor District.",
        "वर्तमान / पिकअप लोकेशन बिजनौर ज़िले के अंदर होनी चाहिए।"
    )

    // Hide bookings that were cancelled BEFORE any Captain accepted them
    val visibleMyBookings = remember(myBookings) {
        myBookings.filterNot { booking ->
            booking.status == ServiceBookingStatus.CANCELLED.wireValue && booking.captainUid.isBlank()
        }
    }

    var waitingForAcceptance by remember { mutableStateOf(false) }
    var trackingBookingId by remember { mutableStateOf<String?>(null) }
    var knownBookingIdsBeforeSubmit by remember { mutableStateOf<Set<String>>(emptySet()) }
    var searchStartedAtMillis by remember { mutableLongStateOf(0L) }
    var pendingSearchSnapshot by remember { mutableStateOf<OutstationSearchSnapshot?>(null) }

    val effectivePickupLabel = remember(pickupAddress, defaultPickupText, isHindi) {
        pickupAddress.ifBlank {
            defaultPickupText.ifBlank {
                if (isHindi) "आपकी वर्तमान लोकेशन" else "Your Current Location"
            }
        }
    }

    val activeSearchBooking = remember(visibleMyBookings, trackingBookingId, knownBookingIdsBeforeSubmit) {
        when {
            trackingBookingId != null -> visibleMyBookings.firstOrNull {
                it.id == trackingBookingId && it.status == ServiceBookingStatus.OPEN.wireValue
            }
            else -> visibleMyBookings.firstOrNull {
                it.status == ServiceBookingStatus.OPEN.wireValue && it.id !in knownBookingIdsBeforeSubmit
            } ?: visibleMyBookings.firstOrNull {
                it.status == ServiceBookingStatus.OPEN.wireValue
            }
        }
    }

    val trackedBooking = remember(visibleMyBookings, trackingBookingId) {
        trackingBookingId?.let { id -> visibleMyBookings.firstOrNull { it.id == id } }
    }

    LaunchedEffect(visibleMyBookings, waitingForAcceptance, trackingBookingId) {
        if (!waitingForAcceptance) return@LaunchedEffect
        if (trackingBookingId == null) {
            val newlyCreated = visibleMyBookings
                .filter { it.status == ServiceBookingStatus.OPEN.wireValue && it.id !in knownBookingIdsBeforeSubmit }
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
                        "Captain accepted your outstation trip!",
                        "कैप्टन ने आपकी आउटस्टेशन यात्रा स्वीकार कर ली है!"
                    )
                )
                stage = OutstationStage.MY_BOOKINGS
            }
            ServiceBookingStatus.CANCELLED.wireValue -> {
                waitingForAcceptance = false
                trackingBookingId = null
                pendingSearchSnapshot = null
                if (stage == OutstationStage.SEARCHING) {
                    stage = OutstationStage.LOCATION_ENTRY
                }
            }
        }
    }

    BackHandler {
        when (stage) {
            OutstationStage.LOCATION_ENTRY -> onBack()
            OutstationStage.PIN_ON_MAP -> stage = OutstationStage.LOCATION_ENTRY
            OutstationStage.BOOKING_DETAILS -> {
                focusedField = OutstationEntryField.DROP
                stage = OutstationStage.LOCATION_ENTRY
            }
            OutstationStage.SEARCHING -> stage = OutstationStage.MY_BOOKINGS
            OutstationStage.MY_BOOKINGS -> stage = OutstationStage.LOCATION_ENTRY
        }
    }

    LaunchedEffect(stage, focusedField) {
        if (stage == OutstationStage.LOCATION_ENTRY) {
            onClearPickupSearch()
            onClearOutstationSearch()
            kotlinx.coroutines.delay(90L)
            runCatching {
                when (focusedField) {
                    OutstationEntryField.PICKUP -> pickupFocusRequester.requestFocus()
                    OutstationEntryField.DROP -> dropFocusRequester.requestFocus()
                }
            }
        }
    }

    val currentRoute = outstationRoutes.firstOrNull { it.id == selectedOutstationId }
    val dynamicOutstationQuote = remember(
        currentRoute,
        dropAddress,
        manualOutstationDistanceKm,
        outstationRoutes,
        isRoundTrip
    ) {
        calculateDynamicOutstationQuote(
            selectedRoute = currentRoute,
            manualDropAddress = dropAddress,
            manualDistanceKm = manualOutstationDistanceKm,
            availableRoutes = outstationRoutes,
            vehicleType = VehicleType.MINI_CAB,
            isRoundTrip = isRoundTrip
        )
    }

    val computedFareInr = dynamicOutstationQuote?.fareInr ?: 0L

    val scheduledMillis = remember(scheduleMode, pickedHour, pickedMinute) {
        val now = System.currentTimeMillis()
        when (scheduleMode) {
            0 -> now
            1 -> {
                val cal = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, pickedHour)
                    set(Calendar.MINUTE, pickedMinute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                if (cal.timeInMillis <= now + 60_000L) {
                    cal.add(Calendar.DAY_OF_YEAR, 1)
                }
                cal.timeInMillis
            }
            else -> {
                Calendar.getInstance().apply {
                    add(Calendar.DAY_OF_YEAR, 1)
                    set(Calendar.HOUR_OF_DAY, pickedHour)
                    set(Calendar.MINUTE, pickedMinute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
            }
        }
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

    // Build Drop suggestion rows strictly outside Bijnor District
    val trimmedDropQuery = dropInput.trim()
    val dropQueryIsInsideBijnor = remember(trimmedDropQuery, outstationRoutes, localPlaceNames) {
        trimmedDropQuery.length >= 2 && isInsideBijnorDistrictQuery(
            rawQuery = trimmedDropQuery,
            availableRoutes = outstationRoutes,
            localPlaceNames = localPlaceNames
        )
    }

    val filteredLiveOutstationResults = remember(outstationSearchResults) {
        outstationSearchResults.filter { loc ->
            !BijnorGeoFence.isInsideBijnorBounds(loc.lat, loc.lng) &&
                !isBijnorDistrictTownName(loc.displayName)
        }
    }
    val allLiveResultsInsideBijnor = remember(trimmedDropQuery, isSearchingOutstation, outstationSearchResults, filteredLiveOutstationResults) {
        trimmedDropQuery.length >= 2 &&
            !isSearchingOutstation &&
            outstationSearchResults.isNotEmpty() &&
            filteredLiveOutstationResults.isEmpty()
    }

    val dropRows: List<OutstationDropRow> = remember(
        trimmedDropQuery,
        dropQueryIsInsideBijnor,
        allLiveResultsInsideBijnor,
        isSearchingOutstation,
        curatedOutstationSuggestions,
        filteredLiveOutstationResults,
        isHindi
    ) {
        if (dropQueryIsInsideBijnor) {
            emptyList()
        } else if (trimmedDropQuery.length < 2) {
            curatedOutstationSuggestions.map { s ->
                OutstationDropRow(
                    title = s.cityName,
                    subtitle = s.subtitle,
                    fareInr = s.estimatedCarFareInr,
                    route = s.route,
                    dropValue = s.cityName,
                    lat = s.approxLat,
                    lng = s.approxLng
                )
            }
        } else {
            val lowerQ = trimmedDropQuery.lowercase()
            val seen = mutableSetOf<String>()
            val combined = mutableListOf<OutstationDropRow>()

            curatedOutstationSuggestions
                .filter { it.cityName.lowercase().contains(lowerQ) || it.subtitle.lowercase().contains(lowerQ) }
                .forEach { s ->
                    val key = s.cityName.trim().lowercase()
                    if (seen.add(key)) {
                        combined.add(
                            OutstationDropRow(
                                title = s.cityName,
                                subtitle = s.subtitle,
                                fareInr = s.estimatedCarFareInr,
                                route = s.route,
                                dropValue = s.cityName,
                                lat = s.approxLat,
                                lng = s.approxLng
                            )
                        )
                    }
                }

            filteredLiveOutstationResults.forEach { loc ->
                val parts = loc.displayName.split(",").map { it.trim() }.filter { it.isNotBlank() }
                val title = parts.firstOrNull() ?: loc.displayName
                val sub = parts.drop(1).joinToString(", ").ifBlank {
                    if (isHindi) "आउटस्टेशन स्थान" else "Outstation destination"
                }
                val key = title.lowercase()
                if (seen.add(key)) {
                    combined.add(
                        OutstationDropRow(
                            title = title,
                            subtitle = sub,
                            fareInr = null,
                            route = null,
                            dropValue = loc.displayName,
                            lat = loc.lat,
                            lng = loc.lng
                        )
                    )
                }
            }

            if (combined.isEmpty() && !allLiveResultsInsideBijnor && !isSearchingOutstation) {
                combined.add(
                    OutstationDropRow(
                        title = trimmedDropQuery,
                        subtitle = if (isHindi) {
                            "कस्टम आउटस्टेशन स्थान के रूप में चुनें"
                        } else {
                            "Use as custom outstation destination"
                        },
                        fareInr = null,
                        route = null,
                        dropValue = trimmedDropQuery,
                        isCustomManual = true
                    )
                )
            }
            combined
        }
    }

    // Build Pickup suggestion rows (local Bijnor places, matching regular Ride entry)
    val trimmedPickupQuery = pickupInput.trim()
    val pickupRows: List<BijnorLocation> = remember(
        trimmedPickupQuery,
        pickupSearchResults,
        userFavorites,
        userRides
    ) {
        if (trimmedPickupQuery.length >= 2) {
            pickupSearchResults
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
                if (ride.pickupAddress.isNotBlank() && BijnorGeoFence.isInsideBijnorBounds(ride.pickupLat, ride.pickupLng)) {
                    val clean = BijnorGeoFence.sanitizeLocationLabel(ride.pickupAddress, ride.pickupLat, ride.pickupLng, isPickup = true)
                    if (seen.add(clean.lowercase())) {
                        list.add(BijnorLocation(clean, ride.pickupLat, ride.pickupLng))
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

    fun acceptOutstationDrop(row: OutstationDropRow) {
        val isLocal = (row.lat != 0.0 && row.lng != 0.0 && BijnorGeoFence.isInsideBijnorBounds(row.lat, row.lng)) ||
            isInsideBijnorDistrictQuery(row.dropValue, outstationRoutes, localPlaceNames)
        if (isLocal) {
            outstationValidationError = pleaseEnterOutstationMsg
            onShowMessage(pleaseEnterOutstationMsg)
            return
        }
        outstationValidationError = null
        onClearOutstationSearch()
        dropAddress = row.dropValue
        selectedOutstationId = row.route?.id
        dropInput = ""
        if (pickupAddress.isBlank() && hasValidBijnorPickupCoords && defaultPickupText.isNotBlank()) {
            pickupAddress = defaultPickupText
            pickupPoint = GeoPoint(currentPickup.lat, currentPickup.lng)
        }
        stage = OutstationStage.BOOKING_DETAILS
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
                    text = strings.tr("Select Scheduled Pickup Time", "शेड्यूल पिकअप समय चुनें"),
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
                        if (scheduleMode == 0) scheduleMode = 1
                        showTimePickerDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SawariAmber,
                        contentColor = OnAmberText
                    ),
                    modifier = Modifier.testTag("outstation_time_picker_confirm")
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
        OutstationStage.LOCATION_ENTRY -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianBg)
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // 1. Rapido-style Top Bar: Back | Drop/Pickup | For me v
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
                            modifier = Modifier.testTag("outstation_entry_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = strings.back,
                                tint = TextPrimary
                            )
                        }
                        Text(
                            text = if (focusedField == OutstationEntryField.PICKUP) {
                                strings.tr("Pickup", "पिकअप")
                            } else {
                                strings.tr("Drop", "ड्रॉप")
                            },
                            style = MaterialTheme.typography.headlineSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.testTag("outstation_entry_title")
                        )
                    }

                    Surface(
                        onClick = { showRiderDialog = true },
                        shape = CircleShape,
                        color = CharcoalSurface,
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("outstation_for_me_selector")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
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

                // 2. Unified Dual Input Card (Green Pickup -> Red Drop)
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
                            // Pickup Row
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable {
                                        focusedField = OutstationEntryField.PICKUP
                                        outstationValidationError = null
                                    }
                                    .testTag("outstation_pickup_row"),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (focusedField == OutstationEntryField.PICKUP) {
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
                                                onValueChange = {
                                                    pickupInput = it
                                                    onSearchPickup(it)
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
                                                    .testTag("outstation_pickup_input")
                                            )
                                        }
                                        if (pickupInput.isNotEmpty()) {
                                            IconButton(
                                                onClick = {
                                                    pickupInput = ""
                                                    onClearPickupSearch()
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
                                                onClick = {
                                                    if (!hasValidBijnorPickupCoords) {
                                                        onShowMessage(pickupInsideBijnorMsg)
                                                    } else {
                                                        pickupAddress = defaultPickupText
                                                        pickupPoint = GeoPoint(currentPickup.lat, currentPickup.lng)
                                                        focusedField = OutstationEntryField.DROP
                                                    }
                                                },
                                                modifier = Modifier.testTag("outstation_pickup_gps_btn")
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
                                        color = TextPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(vertical = 12.dp)
                                    )
                                }
                            }

                            HorizontalDivider(color = SubtleDivider)

                            // Drop Row
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable { focusedField = OutstationEntryField.DROP }
                                    .testTag("outstation_drop_row"),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (focusedField == OutstationEntryField.DROP) {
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
                                                    val isLocal = next.trim().length >= 2 && isInsideBijnorDistrictQuery(
                                                        rawQuery = next,
                                                        availableRoutes = outstationRoutes,
                                                        localPlaceNames = localPlaceNames
                                                    )
                                                    if (isLocal) {
                                                        outstationValidationError = pleaseEnterOutstationMsg
                                                        onClearOutstationSearch()
                                                    } else {
                                                        outstationValidationError = null
                                                        onSearchOutstation(next)
                                                    }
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
                                                    .testTag("outstation_drop_input")
                                            )
                                        }
                                        if (dropInput.isNotEmpty()) {
                                            IconButton(
                                                onClick = {
                                                    dropInput = ""
                                                    outstationValidationError = null
                                                    onClearOutstationSearch()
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

                // 3. Action Pills Row: [Select on map] & [My Bookings]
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
                            outstationValidationError = null
                            stage = OutstationStage.PIN_ON_MAP
                        },
                        shape = CircleShape,
                        color = CharcoalSurface,
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("outstation_select_on_map_pill")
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
                        onClick = { stage = OutstationStage.MY_BOOKINGS },
                        shape = CircleShape,
                        color = if (visibleMyBookings.isNotEmpty()) SawariBlueSurface else CharcoalSurface,
                        border = BorderStroke(
                            1.dp,
                            if (visibleMyBookings.isNotEmpty()) SawariBlue.copy(alpha = 0.6f) else GlassBorder
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("outstation_my_bookings_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Commute,
                                contentDescription = null,
                                tint = if (visibleMyBookings.isNotEmpty()) SawariBlue else TextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (visibleMyBookings.isNotEmpty()) {
                                    strings.tr("My Bookings (${visibleMyBookings.size})", "मेरी बुकिंग (${visibleMyBookings.size})")
                                } else {
                                    strings.tr("My Bookings", "मेरी बुकिंग")
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = if (visibleMyBookings.isNotEmpty()) SawariBlue else TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Inline warning banner for Bijnor District drop locations
                val activeWarning = outstationValidationError
                    ?: if (focusedField == OutstationEntryField.DROP &&
                        (dropQueryIsInsideBijnor || allLiveResultsInsideBijnor)
                    ) {
                        pleaseEnterOutstationMsg
                    } else {
                        null
                    }

                if (activeWarning != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SawariCoralSurface,
                        border = BorderStroke(1.2.dp, SawariCoral.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .testTag("outstation_bijnor_warning_banner")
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = activeWarning,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = SawariCoral,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = outstationOnlySubMsg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }

                if ((focusedField == OutstationEntryField.DROP && isSearchingOutstation) ||
                    (focusedField == OutstationEntryField.PICKUP && isSearchingPickup)
                ) {
                    LinearProgressIndicator(
                        color = SawariBlue,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }

                // 4. Scrollable Suggestions List
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .imePadding(),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    if (focusedField == OutstationEntryField.PICKUP) {
                        if (trimmedPickupQuery.length < 2) {
                            item(key = "outstation_gps_pickup") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            if (!hasValidBijnorPickupCoords) {
                                                onShowMessage(pickupInsideBijnorMsg)
                                            } else {
                                                pickupAddress = defaultPickupText
                                                pickupPoint = GeoPoint(currentPickup.lat, currentPickup.lng)
                                                pickupInput = ""
                                                focusedField = OutstationEntryField.DROP
                                            }
                                        }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(SawariEmerald.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MyLocation,
                                            contentDescription = null,
                                            tint = SawariEmeraldBright,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = strings.tr("Your Current Location", "आपकी वर्तमान लोकेशन"),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = SawariEmeraldBright,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = strings.tr("Detect automatically using GPS", "GPS से स्वतः पता लगाएँ"),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                    }
                                }
                                HorizontalDivider(color = SubtleDivider, modifier = Modifier.padding(horizontal = 16.dp))
                            }
                        }

                        itemsIndexed(
                            items = pickupRows,
                            key = { idx, loc -> "pickup_${idx}_${loc.displayName}" }
                        ) { idx, loc ->
                            val parts = loc.displayName.split(",").map { it.trim() }.filter { it.isNotBlank() }
                            val title = parts.firstOrNull() ?: loc.displayName
                            val sub = parts.drop(1).joinToString(", ").ifBlank {
                                if (isHindi) "बिजनौर, उत्तर प्रदेश" else "Bijnor, Uttar Pradesh"
                            }
                            val fav = matchingFavorite(loc.lat, loc.lng, title)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (!BijnorGeoFence.isInsideBijnorBounds(loc.lat, loc.lng)) {
                                            onShowMessage(pickupInsideBijnorMsg)
                                        } else {
                                            pickupAddress = loc.displayName
                                            pickupPoint = GeoPoint(loc.lat, loc.lng)
                                            pickupInput = ""
                                            onClearPickupSearch()
                                            focusedField = OutstationEntryField.DROP
                                        }
                                    }
                                    .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp)
                                    .testTag("outstation_pickup_item_$idx"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(ElevatedCard),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.History,
                                        contentDescription = null,
                                        tint = TextSecondary,
                                        modifier = Modifier.size(19.dp)
                                    )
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
                                        if (fav != null) onDeleteFavorite(fav.id)
                                        else onSaveFavorite(title, loc.displayName, loc.lat, loc.lng, "SAVED")
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (fav != null) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                        contentDescription = strings.tr("Toggle favorite", "पसंदीदा बदलें"),
                                        tint = if (fav != null) SawariCoral else TextSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            HorizontalDivider(color = SubtleDivider, modifier = Modifier.padding(start = 66.dp, end = 16.dp))
                        }
                    } else {
                        // Drop field: strictly Outstation destinations outside Bijnor District
                        if (dropQueryIsInsideBijnor || allLiveResultsInsideBijnor) {
                            item(key = "outstation_only_prompt") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 24.dp, vertical = 28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Place,
                                        contentDescription = null,
                                        tint = SawariCoral,
                                        modifier = Modifier.size(34.dp)
                                    )
                                    Text(
                                        text = pleaseEnterOutstationMsg,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = strings.tr(
                                            "Try Haridwar, Meerut, Kotdwar, Dehradun, Delhi, Moradabad, or Nainital.",
                                            "हरिद्वार, मेरठ, कोटद्वार, देहरादून, दिल्ली, मुरादाबाद या नैनीताल खोजें।"
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        } else {
                            itemsIndexed(
                                items = dropRows,
                                key = { idx, row -> "drop_${idx}_${row.dropValue}" }
                            ) { idx, row ->
                                val fav = matchingFavorite(row.lat, row.lng, row.title)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { acceptOutstationDrop(row) }
                                        .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp)
                                        .testTag("outstation_drop_item_$idx"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(if (row.isCustomManual) SawariBlueSurface else ElevatedCard),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (row.isCustomManual) Icons.Rounded.LocationOn else Icons.Rounded.History,
                                            contentDescription = null,
                                            tint = if (row.isCustomManual) SawariBlue else TextSecondary,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = row.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = row.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (row.fareInr != null) {
                                        Surface(
                                            shape = CircleShape,
                                            color = SawariBlueSurface
                                        ) {
                                            Text(
                                                text = "₹${row.fareInr}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = SawariBlue,
                                                fontWeight = FontWeight.ExtraBold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            if (fav != null) {
                                                onDeleteFavorite(fav.id)
                                            } else {
                                                onSaveFavorite(row.title, row.dropValue, row.lat, row.lng, "OUTSTATION")
                                            }
                                        },
                                        modifier = Modifier.testTag("outstation_favorite_toggle_$idx")
                                    ) {
                                        Icon(
                                            imageVector = if (fav != null) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                            contentDescription = if (fav != null) {
                                                strings.tr("Remove favorite", "पसंदीदा से हटाएँ")
                                            } else {
                                                strings.tr("Save to favorites", "पसंदीदा में सेव करें")
                                            },
                                            tint = if (fav != null) SawariCoral else TextSecondary,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }
                                }
                                HorizontalDivider(color = SubtleDivider, modifier = Modifier.padding(start = 66.dp, end = 16.dp))
                            }
                        }
                    }
                }
            }
        }

        OutstationStage.PIN_ON_MAP -> {
            val isDropMap = pinOnMapTarget == OutstationEntryField.DROP
            var mapHintError by remember { mutableStateOf<String?>(null) }

            Box(modifier = Modifier.fillMaxSize()) {
                BijnorDistrictMapView(
                    pickupLatLng = pickupPoint,
                    dropLatLng = null,
                    onlineCaptains = if (isDropMap) emptyList() else onlineCaptains,
                    isSatellite = isSatellite,
                    pinMode = if (isDropMap) PinSelectionMode.DROP else PinSelectionMode.PICKUP,
                    interactivePins = true,
                    allowOutsideBijnorBounds = isDropMap,
                    onToggleSatellite = onToggleSatellite,
                    onPinMoved = { _, _ -> mapHintError = null },
                    onRequestGpsCenter = {},
                    controlsTopPadding = 34.dp,
                    showDistrictBanner = isDropMap,
                    showDefaultMapControls = true,
                    showTileAttribution = false,
                    centerPinTooltipText = if (isDropMap) {
                        strings.tr("Drop outside Bijnor", "बिजनौर के बाहर ड्रॉप करें")
                    } else {
                        strings.tr("Pick up here", "यहाँ से पिकअप")
                    },
                    centerPinConfirmLabel = if (isDropMap) {
                        strings.tr("Confirm Outstation Drop", "आउटस्टेशन ड्रॉप कन्फर्म")
                    } else {
                        strings.tr("Confirm Pickup", "पिकअप कन्फर्म")
                    },
                    onCenterPinConfirmed = { pt, _ ->
                        if (isDropMap) {
                            if (BijnorGeoFence.isInsideBijnorBounds(pt.latitude, pt.longitude)) {
                                mapHintError = pleaseEnterOutstationMsg
                                onShowMessage(pleaseEnterOutstationMsg)
                            } else {
                                mapHintError = null
                                onResolveOutstationMapLabel(pt.latitude, pt.longitude) { label ->
                                    if (isInsideBijnorDistrictQuery(label, outstationRoutes, localPlaceNames)) {
                                        mapHintError = pleaseEnterOutstationMsg
                                        onShowMessage(pleaseEnterOutstationMsg)
                                    } else {
                                        dropAddress = label
                                        selectedOutstationId = null
                                        if (pickupAddress.isBlank() && hasValidBijnorPickupCoords && defaultPickupText.isNotBlank()) {
                                            pickupAddress = defaultPickupText
                                            pickupPoint = GeoPoint(currentPickup.lat, currentPickup.lng)
                                        }
                                        stage = OutstationStage.BOOKING_DETAILS
                                    }
                                }
                            }
                        } else {
                            if (!BijnorGeoFence.isInsideBijnorBounds(pt.latitude, pt.longitude)) {
                                mapHintError = pickupInsideBijnorMsg
                                onShowMessage(pickupInsideBijnorMsg)
                            } else {
                                mapHintError = null
                                pickupPoint = pt
                                pickupAddress = BijnorGeoFence.resolveNearestProminentLocality(pt.latitude, pt.longitude, isPickup = true)
                                focusedField = OutstationEntryField.DROP
                                stage = OutstationStage.LOCATION_ENTRY
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )

                Surface(
                    onClick = { stage = OutstationStage.LOCATION_ENTRY },
                    shape = CircleShape,
                    color = CharcoalSurface.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, GlassBorder),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .statusBarsPadding()
                        .align(Alignment.TopStart)
                        .padding(top = 12.dp, start = 14.dp)
                        .size(48.dp)
                        .testTag("outstation_pin_map_back_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.back,
                            tint = TextPrimary
                        )
                    }
                }

                if (mapHintError != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SawariCoralSurface,
                        border = BorderStroke(1.2.dp, SawariCoral),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .statusBarsPadding()
                            .align(Alignment.TopCenter)
                            .padding(top = 72.dp, start = 16.dp, end = 16.dp)
                    ) {
                        Text(
                            text = mapHintError.orEmpty(),
                            style = MaterialTheme.typography.titleSmall,
                            color = SawariCoral,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }

        OutstationStage.BOOKING_DETAILS -> {
            val canSubmit = !isBusy &&
                pickupAddress.isNotBlank() &&
                BijnorGeoFence.isInsideBijnorBounds(pickupPoint.latitude, pickupPoint.longitude) &&
                dropAddress.isNotBlank() &&
                !isInsideBijnorDistrictQuery(dropAddress, outstationRoutes, localPlaceNames) &&
                dynamicOutstationQuote != null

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
                                focusedField = OutstationEntryField.DROP
                                stage = OutstationStage.LOCATION_ENTRY
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("outstation_details_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back, tint = TextPrimary)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.tr("Outstation", "आउटस्टेशन"),
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = strings.tr(
                                    "Car trips outside Bijnor District",
                                    "बिजनौर ज़िले से बाहर कार यात्रा"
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
                        .testTag("outstation_details_list"),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item(key = "outstation_route_card") {
                        Sawari3DGlassCard(highlighted = true, accentColor = SawariBlue) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Editable Pickup -> Drop Summary
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = ElevatedCard,
                                    border = BorderStroke(1.dp, GlassBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    focusedField = OutstationEntryField.PICKUP
                                                    stage = OutstationStage.LOCATION_ENTRY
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
                                                text = pickupAddress.ifBlank { defaultPickupText },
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
                                                    focusedField = OutstationEntryField.DROP
                                                    stage = OutstationStage.LOCATION_ENTRY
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

                                // Trip Type Chips
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterChip(
                                        selected = !isRoundTrip,
                                        onClick = { isRoundTrip = false },
                                        label = { Text(strings.tr("One-Way Drop", "एक तरफ़ा"), fontWeight = FontWeight.Bold) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = SawariBlueSurface,
                                            selectedLabelColor = SawariBlue
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                    FilterChip(
                                        selected = isRoundTrip,
                                        onClick = { isRoundTrip = true },
                                        label = { Text(strings.tr("Round Trip", "आना-जाना"), fontWeight = FontWeight.Bold) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = SawariEmeraldSurface,
                                            selectedLabelColor = SawariEmeraldBright
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                // Car Only Badge (No Auto, No E-Rickshaw)
                                FilterChip(
                                    selected = true,
                                    onClick = {},
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.DirectionsCar,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = strings.tr("Car Only (Outstation)", "केवल कार (आउटस्टेशन)"),
                                            fontWeight = FontWeight.Bold
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = SawariEmeraldSurface,
                                        selectedLabelColor = SawariEmeraldBright,
                                        selectedLeadingIconColor = SawariEmeraldBright
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("outstation_vehicle_mini_cab")
                                )

                                // Manual distance input only for custom outstation cities
                                if (dynamicOutstationQuote?.isCustomManualEstimate == true) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = strings.tr(
                                                "Estimated One-Way Distance (km)",
                                                "अनुमानित एक-तरफ़ा दूरी (किमी)"
                                            ),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            listOf(40, 60, 100, 150, 250).forEach { km ->
                                                FilterChip(
                                                    selected = manualOutstationDistanceKm == km,
                                                    onClick = {
                                                        manualOutstationDistanceKm = km
                                                        manualDistanceText = km.toString()
                                                    },
                                                    label = { Text("$km km", fontWeight = FontWeight.Bold) },
                                                    colors = FilterChipDefaults.filterChipColors(
                                                        selectedContainerColor = SawariBlueSurface,
                                                        selectedLabelColor = SawariBlue
                                                    )
                                                )
                                            }
                                        }
                                        OutlinedTextField(
                                            value = manualDistanceText,
                                            onValueChange = { raw ->
                                                val digits = raw.filter { it.isDigit() }.take(4)
                                                manualDistanceText = digits
                                                digits.toIntOrNull()?.takeIf { it >= 15 }?.let {
                                                    manualOutstationDistanceKm = it.coerceAtMost(1000)
                                                }
                                            },
                                            suffix = { Text("km", color = TextSecondary, fontWeight = FontWeight.Bold) },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            colors = sawariTextFieldColors(focusedBorderColor = SawariBlue),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("outstation_manual_distance_input")
                                        )
                                    }
                                }

                                // Dynamic Fare Card
                                dynamicOutstationQuote?.let { quote ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = SawariBlueSurface,
                                        border = BorderStroke(1.25.dp, SawariBlue.copy(alpha = 0.65f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("outstation_dynamic_fare_card")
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
                                                    text = "$effectivePickupLabel → ${quote.destinationLabel}",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = TextPrimary,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                val tripTypeLabel = if (isRoundTrip) strings.tr("Round Trip", "आना-जाना") else strings.tr("One-Way", "एक तरफ़ा")
                                                Text(
                                                    text = "${quote.billableDistanceKm} km • ${strings.tr("Approx.", "लगभग")} ${quote.estimatedDurationLabel} • ₹${quote.perKmRateInr}/km ($tripTypeLabel)",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextSecondary
                                                )
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = "₹${quote.fareInr}",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = SawariBlue,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                }

                                // Pickup Schedule
                                Text(
                                    text = strings.tr("Pickup Schedule", "पिकअप समय"),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val schedModes = if (isHindi) {
                                        listOf("अभी" to 0, "आज" to 1, "कल" to 2)
                                    } else {
                                        listOf("Right Now" to 0, "Today" to 1, "Tomorrow" to 2)
                                    }
                                    schedModes.forEach { (label, modeIdx) ->
                                        FilterChip(
                                            selected = scheduleMode == modeIdx,
                                            onClick = {
                                                scheduleMode = modeIdx
                                                if (modeIdx != 0) showTimePickerDialog = true
                                            },
                                            label = { Text(label, fontWeight = FontWeight.Bold) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = SawariAmberSurface,
                                                selectedLabelColor = SawariAmberDark
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("outstation_schedule_mode_$modeIdx")
                                        )
                                    }
                                }

                                if (scheduleMode != 0) {
                                    val selectedTimeLabel = remember(scheduledMillis) {
                                        timeOnlyFmt.format(Date(scheduledMillis))
                                    }
                                    Surface(
                                        onClick = { showTimePickerDialog = true },
                                        shape = RoundedCornerShape(14.dp),
                                        color = SawariAmberSurface,
                                        border = BorderStroke(1.25.dp, SawariAmber.copy(alpha = 0.65f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("outstation_open_time_picker_button")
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
                                                    contentDescription = strings.tr("Scheduled pickup time", "शेड्यूल पिकअप समय"),
                                                    tint = SawariAmberDark,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    val dayText = if (scheduleMode == 1) strings.tr("Today", "आज") else strings.tr("Tomorrow", "कल")
                                                    Text(
                                                        text = strings.tr(
                                                            "Scheduled Pickup: $dayText at $selectedTimeLabel",
                                                            "शेड्यूल पिकअप: $dayText, $selectedTimeLabel"
                                                        ),
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = TextPrimary,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = dateFmt.format(Date(scheduledMillis)),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = TextSecondary,
                                                        maxLines = 1,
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
                                }

                                // Trip Notes
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = strings.tr("Trip Notes (Optional)", "यात्रा नोट्स (वैकल्पिक)"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    OutlinedTextField(
                                        value = notes,
                                        onValueChange = { notes = it },
                                        placeholder = {
                                            Text(
                                                text = strings.tr(
                                                    "e.g. Luggage, extra stops, or passenger count",
                                                    "जैसे सामान, अतिरिक्त स्टॉप या यात्रियों की संख्या"
                                                ),
                                                color = TextSecondary.copy(alpha = 0.72f)
                                            )
                                        },
                                        singleLine = true,
                                        colors = sawariTextFieldColors(focusedBorderColor = SawariAmberDark),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("outstation_notes_input")
                                    )
                                }

                                // Confirm Button
                                Button(
                                    onClick = {
                                        if (!BijnorGeoFence.isInsideBijnorBounds(pickupPoint.latitude, pickupPoint.longitude)) {
                                            onShowMessage(pickupInsideBijnorMsg)
                                            return@Button
                                        }
                                        if (isInsideBijnorDistrictQuery(dropAddress, outstationRoutes, localPlaceNames)) {
                                            onShowMessage(pleaseEnterOutstationMsg)
                                            return@Button
                                        }
                                        val quote = dynamicOutstationQuote ?: return@Button
                                        val snapshot = OutstationSearchSnapshot(
                                            pickupAddress = effectivePickupLabel,
                                            dropAddress = dropAddress,
                                            destinationLabel = quote.destinationLabel,
                                            distanceKm = quote.billableDistanceKm,
                                            fareInr = computedFareInr,
                                            roundTrip = isRoundTrip,
                                            scheduledForMillis = scheduledMillis
                                        )
                                        val previousIds = visibleMyBookings.map { it.id }.toSet()
                                        val pkgTitle = "$effectivePickupLabel → ${quote.destinationLabel} (${if (isRoundTrip) "Round Trip" else "One-Way"})"
                                        onCreateBooking(
                                            TRIP_MODE_OUTSTATION,
                                            pkgTitle,
                                            VehicleType.MINI_CAB,
                                            effectivePickupLabel,
                                            dropAddress,
                                            quote.destinationLabel,
                                            if (isRoundTrip) 8 else 4,
                                            quote.billableDistanceKm,
                                            scheduledMillis,
                                            computedFareInr,
                                            isRoundTrip,
                                            notes
                                        ) {
                                            knownBookingIdsBeforeSubmit = previousIds
                                            pendingSearchSnapshot = snapshot
                                            trackingBookingId = null
                                            searchStartedAtMillis = System.currentTimeMillis()
                                            waitingForAcceptance = true
                                            dropAddress = ""
                                            selectedOutstationId = null
                                            notes = ""
                                            stage = OutstationStage.SEARCHING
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
                                        .testTag("outstation_submit_button")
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
                                        Text(
                                            text = if (dynamicOutstationQuote != null) {
                                                strings.tr(
                                                    "Confirm Outstation • ₹$computedFareInr",
                                                    "आउटस्टेशन पक्का करें • ₹$computedFareInr"
                                                )
                                            } else {
                                                strings.tr("Select Outstation Drop", "आउटस्टेशन ड्रॉप चुनें")
                                            },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (visibleMyBookings.isNotEmpty()) {
                        item(key = "details_my_bookings_header") {
                            Text(
                                text = strings.tr("My Outstation Bookings (${visibleMyBookings.size})", "मेरी आउटस्टेशन बुकिंग (${visibleMyBookings.size})"),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        items(visibleMyBookings, key = { "det_${it.id}" }) { booking ->
                            OutstationBookingCard(
                                booking = booking,
                                isBusy = isBusy,
                                dateFmt = dateFmt,
                                onPayOnline = { onPayRentalOnline(booking) },
                                onCallCaptain = { phone ->
                                    val dialNum = formatIndianDialNumber(phone)
                                    if (dialNum.isNotBlank()) {
                                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$dialNum")))
                                    }
                                },
                                onTrackSearching = if (booking.status == ServiceBookingStatus.OPEN.wireValue) {
                                    {
                                        trackingBookingId = booking.id
                                        pendingSearchSnapshot = null
                                        searchStartedAtMillis = booking.createdAt.takeIf { it > 0L } ?: System.currentTimeMillis()
                                        waitingForAcceptance = true
                                        stage = OutstationStage.SEARCHING
                                    }
                                } else null,
                                onCancel = { onCancelBooking(booking.id) }
                            )
                        }
                    }
                }
            }
        }

        OutstationStage.SEARCHING -> {
            OutstationSearchingScreen(
                booking = activeSearchBooking,
                snapshot = pendingSearchSnapshot,
                searchStartedAtMillis = searchStartedAtMillis,
                isBusy = isBusy,
                dateFmt = dateFmt,
                onViewBookings = { stage = OutstationStage.MY_BOOKINGS },
                onCancelRequest = {
                    val targetId = activeSearchBooking?.id ?: trackingBookingId
                    if (!targetId.isNullOrBlank()) {
                        onCancelBooking(targetId)
                        waitingForAcceptance = false
                        trackingBookingId = null
                        pendingSearchSnapshot = null
                        stage = OutstationStage.LOCATION_ENTRY
                    }
                },
                onBack = { stage = OutstationStage.MY_BOOKINGS }
            )
        }

        OutstationStage.MY_BOOKINGS -> {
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
                            onClick = { stage = OutstationStage.LOCATION_ENTRY },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("outstation_bookings_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back, tint = TextPrimary)
                        }
                        Text(
                            text = strings.tr("My Outstation Bookings (${visibleMyBookings.size})", "मेरी आउटस्टेशन बुकिंग (${visibleMyBookings.size})"),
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
                    if (visibleMyBookings.isEmpty()) {
                        item(key = "my_bookings_empty") {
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
                                    Icon(Icons.Rounded.Commute, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(30.dp))
                                    Text(
                                        text = strings.tr("No outstation bookings yet", "अभी कोई आउटस्टेशन बुकिंग नहीं है"),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = strings.tr(
                                            "Book a comfortable Car trip from Bijnor to any city outside the district.",
                                            "बिजनौर से किसी भी बाहरी शहर के लिए आरामदायक कार बुक करें।"
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                    Button(
                                        onClick = {
                                            focusedField = OutstationEntryField.DROP
                                            stage = OutstationStage.LOCATION_ENTRY
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = SawariAmber,
                                            contentColor = OnAmberText
                                        ),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text(strings.tr("Book Outstation", "आउटस्टेशन बुक करें"), fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                            }
                        }
                    } else {
                        items(visibleMyBookings, key = { it.id }) { booking ->
                            OutstationBookingCard(
                                booking = booking,
                                isBusy = isBusy,
                                dateFmt = dateFmt,
                                onPayOnline = { onPayRentalOnline(booking) },
                                onCallCaptain = { phone ->
                                    val dialNum = formatIndianDialNumber(phone)
                                    if (dialNum.isNotBlank()) {
                                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$dialNum")))
                                    }
                                },
                                onTrackSearching = if (booking.status == ServiceBookingStatus.OPEN.wireValue) {
                                    {
                                        trackingBookingId = booking.id
                                        pendingSearchSnapshot = null
                                        searchStartedAtMillis = booking.createdAt.takeIf { it > 0L } ?: System.currentTimeMillis()
                                        waitingForAcceptance = true
                                        stage = OutstationStage.SEARCHING
                                    }
                                } else null,
                                onCancel = { onCancelBooking(booking.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OutstationSearchingScreen(
    booking: RentalOutstationBooking?,
    snapshot: OutstationSearchSnapshot?,
    searchStartedAtMillis: Long,
    isBusy: Boolean,
    dateFmt: SimpleDateFormat,
    onViewBookings: () -> Unit,
    onCancelRequest: () -> Unit,
    onBack: () -> Unit
) {
    val strings = LocalSawariStrings.current
    val pickupLabel = booking?.pickupAddress?.takeIf { it.isNotBlank() }
        ?: snapshot?.pickupAddress?.takeIf { it.isNotBlank() }
        ?: strings.tr("Your Current Location", "आपकी वर्तमान लोकेशन")
    val dropLabel = booking?.dropAddress?.takeIf { it.isNotBlank() }
        ?: snapshot?.dropAddress?.takeIf { it.isNotBlank() }
        ?: booking?.destinationCity?.takeIf { it.isNotBlank() }
        ?: snapshot?.destinationLabel.orEmpty()
    val distanceKm = booking?.includedKm?.takeIf { it > 0 } ?: snapshot?.distanceKm ?: 0
    val fareInr = booking?.fareInr?.takeIf { it > 0L } ?: snapshot?.fareInr ?: 0L
    val isRoundTrip = booking?.roundTrip ?: snapshot?.roundTrip ?: false
    val scheduledForMillis = booking?.scheduledForMillis ?: snapshot?.scheduledForMillis ?: 0L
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

    val infiniteTransition = rememberInfiniteTransition(label = "outstation_radar")
    val ring1Progress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring1"
    )
    val ring2Progress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, delayMillis = 660, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring2"
    )
    val ring3Progress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, delayMillis = 1320, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring3"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("outstation_searching_screen")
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
                        .testTag("outstation_searching_back_button")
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
                        text = strings.tr("Outstation • Car Only", "आउटस्टेशन • केवल कार"),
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
            item(key = "radar_header") {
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
                                    imageVector = Icons.Rounded.DirectionsCar,
                                    contentDescription = strings.tr("Searching for Car Captain", "कार कैप्टन खोज रहे हैं"),
                                    tint = SawariAmberDark,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = strings.tr(
                            "Searching nearby Car Captains...",
                            "आस-पास कार कैप्टन खोज रहे हैं..."
                        ),
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = strings.tr(
                            "Please wait while an available Outstation Car Captain accepts your trip request.",
                            "कृपया प्रतीक्षा करें जब तक कोई उपलब्ध आउटस्टेशन कार कैप्टन आपकी यात्रा स्वीकार करता है।"
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }

            item(key = "route_summary") {
                Sawari3DGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    accentColor = SawariBlue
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
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isRoundTrip) SawariEmeraldSurface else SawariBlueSurface
                                ) {
                                    Text(
                                        text = if (isRoundTrip) {
                                            strings.tr("Round Trip", "आना-जाना")
                                        } else {
                                            strings.tr("One-Way", "एक तरफ़ा")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isRoundTrip) SawariEmeraldBright else SawariBlue,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                if (distanceKm > 0) {
                                    Text(
                                        text = "$distanceKm km",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextSecondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            if (fareInr > 0L) {
                                Text(
                                    text = "₹$fareInr",
                                    style = MaterialTheme.typography.titleLarge,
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
                                        text = strings.tr("Outstation Drop", "आउटस्टेशन ड्रॉप"),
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
                                val isImmediate = abs(scheduledForMillis - effectiveStart) < 5 * 60_000L
                                Text(
                                    text = if (isImmediate) {
                                        strings.tr("Pickup: Right Now", "पिकअप: अभी तुरंत")
                                    } else {
                                        "${strings.tr("Pickup", "पिकअप")}: ${dateFmt.format(Date(scheduledForMillis))}"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            item(key = "searching_hint") {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SawariEmeraldSurface,
                    border = BorderStroke(1.dp, SawariEmerald.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.tr(
                            "This screen will automatically update with Captain name, car details & phone number as soon as a Captain accepts.",
                            "कैप्टन के स्वीकार करते ही यह स्क्रीन अपने आप कैप्टन का नाम, गाड़ी और फोन नंबर दिखा देगी।"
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
                        .testTag("outstation_searching_view_bookings_button")
                ) {
                    Text(
                        text = strings.tr("View My Bookings", "मेरी बुकिंग देखें"),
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
                        .testTag("outstation_searching_cancel_button")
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
private fun OutstationBookingCard(
    booking: RentalOutstationBooking,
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
            .testTag("rental_booking_item_${booking.id}")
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
                val displayBookingTitle = if (booking.packageTitle.startsWith("Bijnor →") && booking.pickupAddress.isNotBlank()) {
                    "${booking.pickupAddress} →${booking.packageTitle.removePrefix("Bijnor →")}"
                } else {
                    booking.packageTitle
                }
                Text(
                    text = displayBookingTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f)
                )
                Surface(shape = CircleShape, color = statusColor.copy(alpha = 0.16f)) {
                    val statusLabel = when (booking.status) {
                        ServiceBookingStatus.OPEN.wireValue -> strings.tr("OPEN", "सक्रिय")
                        ServiceBookingStatus.ACCEPTED.wireValue -> strings.tr("ACCEPTED", "स्वीकृत")
                        ServiceBookingStatus.COMPLETED.wireValue -> strings.tr("COMPLETED", "पूर्ण")
                        ServiceBookingStatus.CANCELLED.wireValue -> strings.tr("CANCELLED", "रद्द")
                        else -> booking.status.uppercase(Locale.getDefault())
                    }
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Text(
                text = "${VehicleType.fromRaw(booking.vehicleType).localizedName(strings.language)} • ${strings.tr("Est.", "अनुमानित")} ₹${booking.fareInr} • ${if (booking.scheduledForMillis > 0L) dateFmt.format(Date(booking.scheduledForMillis)) else strings.tr("Soon", "जल्द")}",
                style = MaterialTheme.typography.labelMedium,
                color = SawariAmberDark,
                fontWeight = FontWeight.Bold
            )
            Text(
                "${strings.tr("Pickup", "पिकअप")}: ${booking.pickupAddress}",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (booking.dropAddress.isNotBlank()) {
                Text(
                    "${strings.tr("Drop", "ड्रॉप")}: ${booking.dropAddress}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (booking.captainName.isNotBlank()) {
                HorizontalDivider(color = GlassBorder)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "${strings.tr("Assigned Captain", "नियुक्त कैप्टन")}: ${booking.captainName}",
                            style = MaterialTheme.typography.labelMedium,
                            color = SawariEmeraldBright,
                            fontWeight = FontWeight.Bold
                        )
                        if (booking.captainVehicle.isNotBlank()) {
                            Text(booking.captainVehicle, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                    }
                    if (booking.captainPhone.isNotBlank()) {
                        IconButton(
                            onClick = { onCallCaptain(booking.captainPhone) },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(SawariEmeraldSurface)
                        ) {
                            Icon(
                                Icons.Rounded.Call,
                                contentDescription = strings.tr("Call Captain", "कैप्टन को कॉल करें"),
                                tint = SawariEmerald
                            )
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
                            "Paid Online ₹${booking.onlinePaidAmount.coerceAtLeast(booking.fareInr)} (${booking.paymentMethodDisplayLabel}) • Cash payment not required",
                            "ऑनलाइन भुगतान पूर्ण ₹${booking.onlinePaidAmount.coerceAtLeast(booking.fareInr)} (${booking.paymentMethodDisplayLabel}) • नकद देने की आवश्यकता नहीं"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = SawariEmeraldBright,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            } else if (booking.status == ServiceBookingStatus.ACCEPTED.wireValue &&
                booking.captainUid.isNotBlank() &&
                booking.fareInr > 0L
            ) {
                Button(
                    onClick = onPayOnline,
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = SawariEmerald),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pay_rental_online_${booking.id}")
                ) {
                    Text(
                        text = strings.tr(
                            "Pay ₹${booking.fareInr} Online (Razorpay / UPI)",
                            "₹${booking.fareInr} ऑनलाइन दें (Razorpay / UPI)"
                        ),
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            if (booking.status == ServiceBookingStatus.OPEN.wireValue && onTrackSearching != null) {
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
                        .testTag("track_outstation_searching_${booking.id}")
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

            if (booking.status == ServiceBookingStatus.OPEN.wireValue ||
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
                        .testTag("cancel_rental_${booking.id}")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, tint = SawariCoral, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.tr("Cancel Booking", "बुकिंग रद्द करें"), color = SawariCoral, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
