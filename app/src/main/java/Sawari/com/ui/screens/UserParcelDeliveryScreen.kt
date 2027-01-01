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
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ElectricRickshaw
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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
import Sawari.com.model.BijnorLocation
import Sawari.com.model.ParcelDeliveryOrder
import Sawari.com.model.ParcelDimensionUnit
import Sawari.com.model.ParcelVehicleType
import Sawari.com.model.ParcelWeightUnit
import Sawari.com.model.SawariFeatureConfig
import Sawari.com.model.ServiceBookingStatus
import Sawari.com.model.calculateParcelDeliveryFareInr
import Sawari.com.model.formatParcelWeightLabel
import Sawari.com.model.parseParcelDimensions
import Sawari.com.model.parseParcelWeightToGrams
import Sawari.com.model.resolveParcelVehicleTier
import Sawari.com.ui.components.BijnorDistrictMapView
import Sawari.com.ui.components.Sawari3DGlassCard
import Sawari.com.ui.i18n.LocalSawariStrings
import Sawari.com.ui.i18n.SawariLanguage
import Sawari.com.ui.i18n.tr
import Sawari.com.ui.theme.CharcoalSurface
import Sawari.com.ui.theme.ElevatedCard
import Sawari.com.ui.theme.GlassBorder
import Sawari.com.ui.theme.ObsidianBg
import Sawari.com.ui.theme.OnAmberText
import Sawari.com.ui.theme.SawariAmber
import Sawari.com.ui.theme.SawariAmberBright
import Sawari.com.ui.theme.SawariAmberDark
import Sawari.com.ui.theme.SawariAmberSurface
import Sawari.com.ui.theme.SawariBlue
import Sawari.com.ui.theme.SawariBlueSurface
import Sawari.com.ui.theme.SawariCoral
import Sawari.com.ui.theme.SawariEmerald
import Sawari.com.ui.theme.SawariEmeraldBright
import Sawari.com.ui.theme.SawariEmeraldSurface
import Sawari.com.ui.theme.SubtleDivider
import Sawari.com.ui.theme.TextPrimary
import Sawari.com.util.ImageCompressor
import Sawari.com.ui.theme.TextSecondary
import Sawari.com.ui.theme.sawariTextFieldColors
import Sawari.com.viewmodel.PinSelectionMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

private val parcelCategories = listOf(
    "Documents",
    "Medicine",
    "Food / Tiffin",
    "Shop Parcel",
    "Small Box"
)

private data class ParcelSearchSnapshot(
    val itemCategory: String,
    val vehicleTypeWire: String,
    val vehicleDisplayName: String,
    val weightLabel: String,
    val dimensionsLabel: String,
    val pickupAddress: String,
    val dropAddress: String,
    val distanceKm: Double,
    val receiverName: String,
    val receiverPhone: String,
    val fareInr: Long
)

private fun sanitizeDecimalInput(raw: String, maxChars: Int = 8): String {
    var seenDot = false
    return buildString {
        raw.forEach { ch ->
            when {
                ch.isDigit() -> append(ch)
                ch == '.' && !seenDot -> {
                    seenDot = true
                    append(ch)
                }
            }
        }
    }.take(maxChars)
}

@Composable
fun UserParcelDeliveryScreen(
    currentPickup: BijnorLocation,
    featureConfig: SawariFeatureConfig,
    myParcels: List<ParcelDeliveryOrder>,
    isBusy: Boolean,
    isSatellite: Boolean = false,
    onToggleSatellite: () -> Unit = {},
    onSetGpsLocation: (Double, Double) -> Unit = { _, _ -> },
    onShowMessage: (String) -> Unit = {},
    onCreateParcelOrder: (
        pickupAddress: String,
        pickupLat: Double,
        pickupLng: Double,
        dropAddress: String,
        dropLat: Double,
        dropLng: Double,
        receiverName: String,
        receiverPhone: String,
        distanceKm: Double,
        itemCategory: String,
        vehicleType: ParcelVehicleType,
        weightGrams: Long,
        dimensionsLabel: String,
        instructions: String,
        fareInr: Long,
        onDone: () -> Unit
    ) -> Unit,
    onPayParcelOnline: (ParcelDeliveryOrder) -> Unit = {},
    onCancelParcelOrder: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalSawariStrings.current
    val isHindi = strings.language == SawariLanguage.HINDI
    val scope = rememberCoroutineScope()
    val geocodingService = remember(context) { BijnorGeocodingService(context) }
    val routingService = remember { BijnorRoutingService() }

    val visibleMyParcels = remember(myParcels) {
        myParcels.filterNot { parcel ->
            parcel.status == ServiceBookingStatus.CANCELLED.wireValue && parcel.captainUid.isBlank()
        }
    }

    var showSearchingScreen by remember { mutableStateOf(false) }
    var waitingForAcceptance by remember { mutableStateOf(false) }
    var trackingParcelId by remember { mutableStateOf<String?>(null) }
    var knownParcelIdsBeforeSubmit by remember { mutableStateOf<Set<String>>(emptySet()) }
    var searchStartedAtMillis by remember { mutableLongStateOf(0L) }
    var pendingSearchSnapshot by remember { mutableStateOf<ParcelSearchSnapshot?>(null) }

    val activeSearchParcel = remember(visibleMyParcels, trackingParcelId, knownParcelIdsBeforeSubmit) {
        when {
            trackingParcelId != null -> visibleMyParcels.firstOrNull {
                it.id == trackingParcelId && it.status == ServiceBookingStatus.OPEN.wireValue
            }
            else -> visibleMyParcels.firstOrNull {
                it.status == ServiceBookingStatus.OPEN.wireValue && it.id !in knownParcelIdsBeforeSubmit
            } ?: visibleMyParcels.firstOrNull {
                it.status == ServiceBookingStatus.OPEN.wireValue
            }
        }
    }

    val trackedParcel = remember(visibleMyParcels, trackingParcelId) {
        trackingParcelId?.let { id -> visibleMyParcels.firstOrNull { it.id == id } }
    }

    LaunchedEffect(visibleMyParcels, waitingForAcceptance, trackingParcelId) {
        if (!waitingForAcceptance) return@LaunchedEffect
        if (trackingParcelId == null) {
            val newlyCreated = visibleMyParcels
                .filter { it.status == ServiceBookingStatus.OPEN.wireValue && it.id !in knownParcelIdsBeforeSubmit }
                .maxByOrNull { it.createdAt }
            if (newlyCreated != null) {
                trackingParcelId = newlyCreated.id
                if (newlyCreated.createdAt > 0L) {
                    searchStartedAtMillis = newlyCreated.createdAt
                }
            }
            return@LaunchedEffect
        }
        val current = trackedParcel ?: return@LaunchedEffect
        when (current.status) {
            ServiceBookingStatus.ACCEPTED.wireValue,
            ServiceBookingStatus.PICKED_UP.wireValue -> {
                waitingForAcceptance = false
                trackingParcelId = null
                pendingSearchSnapshot = null
                showSearchingScreen = false
                onShowMessage(
                    strings.tr(
                        "Captain accepted your parcel! Share the 4-digit OTP at pickup.",
                        "कैप्टन ने आपका पार्सल स्वीकार कर लिया है! पिकअप पर 4-अंकीय OTP बताएं।"
                    )
                )
            }
            ServiceBookingStatus.CANCELLED.wireValue -> {
                waitingForAcceptance = false
                trackingParcelId = null
                pendingSearchSnapshot = null
                showSearchingScreen = false
            }
        }
    }

    BackHandler {
        if (showSearchingScreen) {
            showSearchingScreen = false
        } else {
            onBack()
        }
    }

    val initialHasGps = currentPickup.lat != 0.0 && currentPickup.lng != 0.0 &&
        (currentPickup.lat != BijnorGeoFence.DISTRICT_CENTER.latitude ||
            currentPickup.lng != BijnorGeoFence.DISTRICT_CENTER.longitude)

    var parcelPinMode by remember { mutableStateOf(PinSelectionMode.PICKUP) }
    var isFullMapMode by remember { mutableStateOf(false) }

    var pickupPoint by remember {
        mutableStateOf<GeoPoint?>(
            if (currentPickup.lat != 0.0 && currentPickup.lng != 0.0) {
                GeoPoint(currentPickup.lat, currentPickup.lng)
            } else {
                GeoPoint(BijnorGeoFence.DISTRICT_CENTER.latitude, BijnorGeoFence.DISTRICT_CENTER.longitude)
            }
        )
    }
    var dropPoint by remember { mutableStateOf<GeoPoint?>(null) }
    var parcelRoutePoints by remember { mutableStateOf<List<GeoPoint>>(emptyList()) }

    var focusTarget by remember { mutableStateOf<GeoPoint?>(pickupPoint) }
    var focusZoom by remember { mutableDoubleStateOf(if (initialHasGps) 16.0 else 12.6) }
    var focusSeq by remember { mutableIntStateOf(if (initialHasGps) 1 else 0) }

    var suppressPickupSearchText by remember { mutableStateOf<String?>(null) }
    var suppressDropSearchText by remember { mutableStateOf<String?>(null) }

    var pickupAddress by remember {
        mutableStateOf(
            if (initialHasGps && currentPickup.displayName.isNotBlank()) {
                val clean = BijnorGeoFence.sanitizeLocationLabel(
                    currentPickup.displayName,
                    currentPickup.lat,
                    currentPickup.lng,
                    isPickup = true
                )
                suppressPickupSearchText = clean
                clean
            } else {
                ""
            }
        )
    }
    var dropAddress by remember { mutableStateOf("") }

    var pickupSuggestions by remember { mutableStateOf<List<BijnorLocation>>(emptyList()) }
    var dropSuggestions by remember { mutableStateOf<List<BijnorLocation>>(emptyList()) }
    var isSearchingPickup by remember { mutableStateOf(false) }
    var isSearchingDrop by remember { mutableStateOf(false) }

    var receiverName by remember { mutableStateOf("") }
    var receiverPhone by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(parcelCategories.first()) }

    var calculatedDistanceKm by remember { mutableStateOf<Double?>(null) }
    var isCalculatingDistance by remember { mutableStateOf(false) }
    var distanceSourceLabel by remember { mutableStateOf("") }

    var weightUnit by remember { mutableStateOf(ParcelWeightUnit.GRAMS) }
    var weightInput by remember { mutableStateOf("") }

    var dimensionUnit by remember { mutableStateOf(ParcelDimensionUnit.CM) }
    var lengthInput by remember { mutableStateOf("") }
    var widthInput by remember { mutableStateOf("") }
    var heightInput by remember { mutableStateOf("") }

    var instructions by remember { mutableStateOf("") }
    var hasAutoRequestedLocation by rememberSaveable { mutableStateOf(false) }
    val dropFocusRequester = remember { FocusRequester() }

    fun focusParcelMap(point: GeoPoint, zoom: Double = MercatorMapProjection.DETAIL_PIN_ZOOM) {
        if (!BijnorGeoFence.isInsideBijnorBounds(point.latitude, point.longitude)) return
        focusTarget = point
        focusZoom = zoom
        focusSeq += 1
    }

    fun applyPickupGps(lat: Double, lng: Double) {
        if (!BijnorGeoFence.isInsideBijnorBounds(lat, lng)) {
            onShowMessage(
                strings.tr(
                    "Your GPS is outside Bijnor District. Select pickup on Bijnor map.",
                    "आपका GPS बिजनौर जिले से बाहर है। बिजनौर मैप पर पिकअप चुनें।"
                )
            )
            return
        }
        val gp = GeoPoint(lat, lng)
        pickupPoint = gp
        pickupSuggestions = emptyList()
        onSetGpsLocation(lat, lng)
        focusParcelMap(gp, zoom = MercatorMapProjection.DETAIL_PIN_ZOOM)

        val provisional = BijnorGeoFence.resolveNearestAreaName(lat, lng, isPickup = true)
        suppressPickupSearchText = provisional
        pickupAddress = provisional

        scope.launch {
            val resolvedRaw = geocodingService.reverseGeocodeInsideBijnor(lat, lng)
            val clean = BijnorGeoFence.sanitizeLocationLabel(
                rawLabel = resolvedRaw,
                lat = lat,
                lng = lng,
                isPickup = true
            )
            if (pickupPoint?.latitude == lat && pickupPoint?.longitude == lng) {
                suppressPickupSearchText = clean
                pickupAddress = clean
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fetchFreshBijnorLocation(
                context = context,
                onResult = { lat, lng -> applyPickupGps(lat, lng) }
            )
        }
    }

    fun requestGpsPickup() {
        parcelPinMode = PinSelectionMode.PICKUP
        if (hasLocationPermission(context)) {
            fetchFreshBijnorLocation(
                context = context,
                onResult = { lat, lng -> applyPickupGps(lat, lng) },
                onUnavailable = {
                    onShowMessage(
                        strings.tr(
                            "Turn on device GPS to auto-pin your current location.",
                            "अपनी वर्तमान लोकेशन पिन करने के लिए GPS चालू करें।"
                        )
                    )
                }
            )
        } else {
            locationPermissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }

    // Auto-pin current location immediately when Parcel Booking opens
    LaunchedEffect(Unit) {
        if (hasLocationPermission(context)) {
            fetchFreshBijnorLocation(
                context = context,
                onResult = { lat, lng -> applyPickupGps(lat, lng) }
            )
        } else if (!hasAutoRequestedLocation) {
            hasAutoRequestedLocation = true
            locationPermissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }

    fun applyParcelPinFromCoordinates(
        point: GeoPoint,
        targetMode: PinSelectionMode,
        autoAdvanceToDrop: Boolean,
        focusCamera: Boolean
    ) {
        if (!BijnorGeoFence.isInsideBijnorBounds(point.latitude, point.longitude)) {
            onShowMessage(
                strings.tr(
                    "Outside Bijnor District! Pin locations inside Bijnor boundary.",
                    "बिजनौर जिले से बाहर! कृपया बिजनौर सीमा के अंदर लोकेशन पिन करें।"
                )
            )
            return
        }
        val mode = if (targetMode == PinSelectionMode.NONE) parcelPinMode else targetMode
        val isPickup = mode == PinSelectionMode.PICKUP
        val tempLabel = BijnorGeoFence.resolveNearestProminentLocality(point.latitude, point.longitude, isPickup)
        if (isPickup) {
            pickupPoint = point
            pickupSuggestions = emptyList()
            suppressPickupSearchText = tempLabel
            pickupAddress = tempLabel
            if (autoAdvanceToDrop) {
                parcelPinMode = PinSelectionMode.DROP
                if (!isFullMapMode) {
                    scope.launch {
                        delay(80L)
                        runCatching { dropFocusRequester.requestFocus() }
                    }
                }
            }
        } else {
            dropPoint = point
            dropSuggestions = emptyList()
            suppressDropSearchText = tempLabel
            dropAddress = tempLabel
        }
        if (focusCamera) {
            focusParcelMap(point, zoom = MercatorMapProjection.DETAIL_PIN_ZOOM)
        }
        scope.launch {
            val resolvedRaw = geocodingService.reverseGeocodeInsideBijnor(point.latitude, point.longitude)
            val resolved = BijnorGeoFence.formatProminentLocalLabel(
                candidates = listOf(resolvedRaw),
                lat = point.latitude,
                lng = point.longitude,
                isPickup = isPickup
            )
            if (isPickup && pickupPoint?.latitude == point.latitude && pickupPoint?.longitude == point.longitude) {
                suppressPickupSearchText = resolved
                pickupAddress = resolved
            } else if (!isPickup && dropPoint?.latitude == point.latitude && dropPoint?.longitude == point.longitude) {
                suppressDropSearchText = resolved
                dropAddress = resolved
            }
        }
    }

    fun handleMapPinMoved(tapped: GeoPoint, targetMode: PinSelectionMode) {
        applyParcelPinFromCoordinates(
            point = tapped,
            targetMode = targetMode,
            autoAdvanceToDrop = false,
            focusCamera = false
        )
    }

    fun handleCenterPinConfirmed(point: GeoPoint, mode: PinSelectionMode) {
        val activeMode = if (mode == PinSelectionMode.NONE) parcelPinMode else mode
        applyParcelPinFromCoordinates(
            point = point,
            targetMode = activeMode,
            autoAdvanceToDrop = (activeMode == PinSelectionMode.PICKUP),
            focusCamera = true
        )
    }

    // Live Pickup text typing -> immediately jump map to area + show suggestions so user can zoom & pin exact spot
    LaunchedEffect(pickupAddress) {
        val clean = pickupAddress.trim()
        if (suppressPickupSearchText != null && clean == suppressPickupSearchText?.trim()) {
            suppressPickupSearchText = null
            return@LaunchedEffect
        }
        if (clean.length < 3) {
            pickupSuggestions = emptyList()
            isSearchingPickup = false
            return@LaunchedEffect
        }
        BijnorGeoFence.resolveKnownLocationPoint(clean)?.let { known ->
            pickupPoint = known
            focusParcelMap(known, zoom = 14.8)
        }
        delay(320L)
        isSearchingPickup = true
        val results = geocodingService.searchInsideBijnor(clean).getOrDefault(emptyList())
        isSearchingPickup = false
        pickupSuggestions = results.take(4)
        results.firstOrNull()?.let { top ->
            val gp = GeoPoint(top.lat, top.lng)
            pickupPoint = gp
            focusParcelMap(gp, zoom = 15.2)
        }
    }

    // Live Drop text typing -> immediately jump map to area + show suggestions so user can zoom & pin exact spot
    LaunchedEffect(dropAddress) {
        val clean = dropAddress.trim()
        if (suppressDropSearchText != null && clean == suppressDropSearchText?.trim()) {
            suppressDropSearchText = null
            return@LaunchedEffect
        }
        if (clean.length < 3) {
            dropSuggestions = emptyList()
            isSearchingDrop = false
            return@LaunchedEffect
        }
        BijnorGeoFence.resolveKnownLocationPoint(clean)?.let { known ->
            dropPoint = known
            focusParcelMap(known, zoom = 14.8)
        }
        delay(320L)
        isSearchingDrop = true
        val results = geocodingService.searchInsideBijnor(clean).getOrDefault(emptyList())
        isSearchingDrop = false
        dropSuggestions = results.take(4)
        results.firstOrNull()?.let { top ->
            val gp = GeoPoint(top.lat, top.lng)
            dropPoint = gp
            focusParcelMap(gp, zoom = 15.2)
        }
    }

    // Auto-calculate exact road route & distance whenever Pickup & Drop pins update
    LaunchedEffect(pickupPoint, dropPoint, pickupAddress, dropAddress) {
        val cleanPickup = pickupAddress.trim()
        val cleanDrop = dropAddress.trim()
        val pPt = pickupPoint
        val dPt = dropPoint
        if (pPt != null && dPt != null && (cleanPickup.isNotBlank() || cleanDrop.isNotBlank())) {
            isCalculatingDistance = true
            delay(250L)
            val route = routingService.fetchRoute(
                pickupLat = pPt.latitude,
                pickupLng = pPt.longitude,
                dropLat = dPt.latitude,
                dropLng = dPt.longitude
            )
            parcelRoutePoints = route.points
            calculatedDistanceKm = maxOf(1.0, route.distanceKm)
            distanceSourceLabel = if (route.isOsrmRoute) {
                strings.tr("Pinned OSRM road route", "पिन किया गया सड़क मार्ग")
            } else {
                strings.tr("Pinned Bijnor route", "पिन किया गया बिजनौर मार्ग")
            }
            isCalculatingDistance = false
        } else {
            parcelRoutePoints = emptyList()
            calculatedDistanceKm = null
            isCalculatingDistance = false
            distanceSourceLabel = ""
        }
    }

    val parsedWeightGrams = remember(weightInput, weightUnit) {
        parseParcelWeightToGrams(weightInput, weightUnit)
    }
    val isWeightInvalid = weightInput.isNotBlank() && parsedWeightGrams == null
    val isWeightValid = parsedWeightGrams != null && parsedWeightGrams >= 1L

    val parsedDimensions = remember(lengthInput, widthInput, heightInput, dimensionUnit) {
        parseParcelDimensions(lengthInput, widthInput, heightInput, dimensionUnit)
    }
    val hasAnyDimensionInput = lengthInput.isNotBlank() || widthInput.isNotBlank() || heightInput.isNotBlank()
    val hasAllDimensionInputs = lengthInput.isNotBlank() && widthInput.isNotBlank() && heightInput.isNotBlank()
    val isDimensionInvalid = (hasAllDimensionInputs && parsedDimensions == null) ||
        listOf(lengthInput, widthInput, heightInput).any { raw ->
            raw.isNotBlank() && (raw.toDoubleOrNull()?.let { it <= 0.0 || !it.isFinite() } ?: true)
        }

    val parcelSettings = featureConfig.parcelSettings

    val tierResult = remember(parsedWeightGrams, parsedDimensions, parcelSettings) {
        if (parsedWeightGrams != null && parsedDimensions != null) {
            resolveParcelVehicleTier(
                weightGrams = parsedWeightGrams,
                dimensions = parsedDimensions,
                parcelSettings = parcelSettings
            )
        } else {
            null
        }
    }

    val eligibleVehicle = tierResult?.eligibleVehicle

    val fareInr = remember(calculatedDistanceKm, parsedWeightGrams, eligibleVehicle, parcelSettings) {
        val dist = calculatedDistanceKm
        val weight = parsedWeightGrams
        val vehicle = eligibleVehicle
        if (dist != null && weight != null && vehicle != null) {
            calculateParcelDeliveryFareInr(
                distanceKm = dist,
                weightGrams = weight,
                vehicleType = vehicle,
                parcelSettings = parcelSettings
            )
        } else {
            null
        }
    }

    val cleanPhoneDigits = receiverPhone.filter { it.isDigit() }
    val canSubmit = !isBusy &&
        pickupAddress.isNotBlank() &&
        dropAddress.isNotBlank() &&
        pickupPoint != null &&
        dropPoint != null &&
        receiverName.isNotBlank() &&
        cleanPhoneDigits.length >= 10 &&
        isWeightValid &&
        parsedDimensions != null &&
        eligibleVehicle != null &&
        calculatedDistanceKm != null &&
        !isCalculatingDistance &&
        fareInr != null

    if (showSearchingScreen) {
        ParcelSearchingScreen(
            parcel = activeSearchParcel,
            snapshot = pendingSearchSnapshot,
            searchStartedAtMillis = searchStartedAtMillis,
            isBusy = isBusy,
            onViewParcels = { showSearchingScreen = false },
            onCancelRequest = {
                val targetId = activeSearchParcel?.id ?: trackingParcelId
                if (!targetId.isNullOrBlank()) {
                    onCancelParcelOrder(targetId)
                    waitingForAcceptance = false
                    trackingParcelId = null
                    pendingSearchSnapshot = null
                    showSearchingScreen = false
                }
            },
            onBack = { showSearchingScreen = false }
        )
        return
    }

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
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("parcel_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back, tint = TextPrimary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.tr("Send Parcel / Cargo", "पार्सल / सामान भेजें"),
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = strings.tr(
                            "Pin exact Pickup & Drop on map • Captain navigates via map",
                            "मैप पर सही पिकअप और ड्रॉप पिन करें • कैप्टन मैप से आएगा"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
        }

        // Interactive Map Container (always independent of LazyColumn scroll so pinch/pan/tap work smoothly)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(if (isFullMapMode) 1f else 0.36f)
                .clipToBounds()
                .testTag("parcel_interactive_map_container")
        ) {
            BijnorDistrictMapView(
                pickupLatLng = pickupPoint,
                dropLatLng = dropPoint,
                routePoints = parcelRoutePoints,
                onlineCaptains = emptyList(),
                isSatellite = isSatellite,
                pinMode = parcelPinMode,
                interactivePins = true,
                onToggleSatellite = onToggleSatellite,
                onPinMoved = ::handleMapPinMoved,
                onRequestGpsCenter = ::requestGpsPickup,
                controlsTopPadding = 4.dp,
                cameraFocusTarget = focusTarget,
                cameraFocusZoom = focusZoom,
                cameraFocusSeq = focusSeq,
                onCenterPinConfirmed = ::handleCenterPinConfirmed,
                centerPinTooltipText = if (parcelPinMode == PinSelectionMode.PICKUP) {
                    pickupAddress.takeIf { it.isNotBlank() }?.let {
                        BijnorGeoFence.formatProminentLocalLabel(
                            candidates = listOf(it),
                            lat = pickupPoint?.latitude,
                            lng = pickupPoint?.longitude,
                            isPickup = true
                        )
                    } ?: strings.tr("Pick up here", "यहाँ से उठाएं")
                } else {
                    dropAddress.takeIf { it.isNotBlank() }?.let {
                        BijnorGeoFence.formatProminentLocalLabel(
                            candidates = listOf(it),
                            lat = dropPoint?.latitude,
                            lng = dropPoint?.longitude,
                            isPickup = false
                        )
                    } ?: strings.tr("Drop here", "यहाँ पहुंचाएं")
                },
                modifier = Modifier.fillMaxSize()
            )

            Surface(
                onClick = { isFullMapMode = !isFullMapMode },
                shape = CircleShape,
                color = CharcoalSurface.copy(alpha = 0.96f),
                border = BorderStroke(1.2.dp, SawariAmber),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 10.dp, bottom = 10.dp)
                    .testTag("parcel_toggle_full_map_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = if (isFullMapMode) Icons.Rounded.ExpandLess else Icons.Rounded.Fullscreen,
                        contentDescription = if (isFullMapMode) strings.tr("Show Form", "फ़ॉर्म दिखाएं") else strings.tr("Full Map", "पूरा मैप"),
                        tint = SawariAmberBright,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (isFullMapMode) strings.tr("Show Form", "फ़ॉर्म दिखाएं") else strings.tr("Full Map", "पूरा मैप"),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (!isFullMapMode) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.64f),
                color = ObsidianBg
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("parcel_delivery_list"),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item(key = "parcel_booking_form") {
                        Sawari3DGlassCard(highlighted = true, accentColor = SawariEmerald) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.LocalShipping, contentDescription = null, tint = SawariEmerald)
                                    Text(
                                        text = strings.tr("Parcel Pickup & Drop Pins", "पार्सल पिकअप और ड्रॉप पिन"),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }

                                // Pin Mode Switcher (Pickup P vs Drop D)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        onClick = {
                                            parcelPinMode = PinSelectionMode.PICKUP
                                            pickupPoint?.let { focusParcelMap(it, 15.8) }
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (parcelPinMode == PinSelectionMode.PICKUP) SawariEmeraldSurface else ElevatedCard,
                                        border = BorderStroke(
                                            1.2.dp,
                                            if (parcelPinMode == PinSelectionMode.PICKUP) SawariEmerald else GlassBorder
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("parcel_pin_mode_pickup")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(Icons.Rounded.MyLocation, contentDescription = null, tint = SawariEmerald, modifier = Modifier.size(16.dp))
                                            Column {
                                                Text(strings.tr("Pickup Pin (P)", "पिकअप पिन (P)"), style = MaterialTheme.typography.labelSmall, color = SawariEmeraldBright, fontWeight = FontWeight.ExtraBold)
                                                Text(
                                                    text = if (pickupPoint != null) strings.tr("Pinned on map", "मैप पर पिन है") else strings.tr("Drag map", "मैप खिसकाएं"),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextSecondary
                                                )
                                            }
                                        }
                                    }
                                    Surface(
                                        onClick = {
                                            parcelPinMode = PinSelectionMode.DROP
                                            dropPoint?.let { focusParcelMap(it, 15.8) }
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (parcelPinMode == PinSelectionMode.DROP) SawariAmberSurface else ElevatedCard,
                                        border = BorderStroke(
                                            1.2.dp,
                                            if (parcelPinMode == PinSelectionMode.DROP) SawariAmber else GlassBorder
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("parcel_pin_mode_drop")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = SawariAmberDark, modifier = Modifier.size(16.dp))
                                            Column {
                                                Text(strings.tr("Drop Pin (D)", "ड्रॉप पिन (D)"), style = MaterialTheme.typography.labelSmall, color = SawariAmberDark, fontWeight = FontWeight.ExtraBold)
                                                Text(
                                                    text = if (dropPoint != null) strings.tr("Pinned on map", "मैप पर पिन है") else strings.tr("Drag map or type", "मैप खिसकाएं या लिखें"),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextSecondary
                                                )
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    parcelCategories.forEach { cat ->
                                        val catLabel = if (isHindi) {
                                            when (cat) {
                                                "Documents" -> "दस्तावेज़"
                                                "Medicine" -> "दवाई"
                                                "Food / Tiffin" -> "खाना / टिफ़िन"
                                                "Shop Parcel" -> "दुकान का सामान"
                                                "Small Box" -> "छोटा बॉक्स"
                                                else -> cat
                                            }
                                        } else cat
                                        FilterChip(
                                            selected = selectedCategory == cat,
                                            onClick = { selectedCategory = cat },
                                            label = { Text(catLabel, fontWeight = FontWeight.Bold) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = SawariEmeraldSurface,
                                                selectedLabelColor = SawariEmeraldBright
                                            ),
                                            modifier = Modifier.testTag("parcel_cat_$cat")
                                        )
                                    }
                                }

                                // Pickup Address with auto-GPS + live area search + map zoom-pin
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = strings.tr("Pickup Address *", "पिकअप पता *"),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (pickupPoint != null) {
                                            Text(
                                                text = strings.tr("✓ Map Pin Set", "✓ मैप पिन सेट"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = SawariEmeraldBright,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    OutlinedTextField(
                                        value = pickupAddress,
                                        onValueChange = {
                                            parcelPinMode = PinSelectionMode.PICKUP
                                            pickupAddress = it
                                        },
                                        placeholder = {
                                            Text(
                                                text = strings.tr(
                                                    "Type pickup area or tap GPS / map pin",
                                                    "पिकअप क्षेत्र लिखें या GPS / मैप पिन चुनें"
                                                ),
                                                color = TextSecondary.copy(alpha = 0.72f)
                                            )
                                        },
                                        trailingIcon = {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                    if (pickupAddress.isNotEmpty()) {
                                                        IconButton(
                                                            onClick = {
                                                                pickupAddress = ""
                                                                pickupSuggestions = emptyList()
                                                            },
                                                            modifier = Modifier.size(48.dp)
                                                        ) {
                                                            Icon(Icons.Rounded.Close, contentDescription = strings.tr("Clear Pickup", "पिकअप हटाएं"), tint = TextSecondary, modifier = Modifier.size(18.dp))
                                                        }
                                                    }
                                                    IconButton(
                                                        onClick = ::requestGpsPickup,
                                                        modifier = Modifier
                                                            .size(48.dp)
                                                            .testTag("parcel_use_gps_pickup_button")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.MyLocation,
                                                            contentDescription = strings.tr("Use current GPS pickup address", "वर्तमान GPS पिकअप पता उपयोग करें"),
                                                            tint = SawariEmerald
                                                        )
                                                    }
                                                }
                                            },
                                            singleLine = true,
                                            colors = sawariTextFieldColors(focusedBorderColor = SawariEmerald),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .onFocusChanged { state ->
                                                    if (state.isFocused) {
                                                        parcelPinMode = PinSelectionMode.PICKUP
                                                        pickupPoint?.let { focusParcelMap(it, 15.8) }
                                                    }
                                                }
                                                .testTag("parcel_pickup_input")
                                        )
                                    if (isSearchingPickup) {
                                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = SawariEmerald)
                                    }
                                    if (pickupSuggestions.isNotEmpty()) {
                                        ParcelPlaceSuggestionList(
                                            suggestions = pickupSuggestions,
                                            accentColor = SawariEmerald,
                                            onSelect = { place ->
                                                val gp = GeoPoint(place.lat, place.lng)
                                                pickupPoint = gp
                                                suppressPickupSearchText = place.displayName
                                                pickupAddress = place.displayName
                                                pickupSuggestions = emptyList()
                                                parcelPinMode = PinSelectionMode.DROP
                                                focusParcelMap(gp, zoom = MercatorMapProjection.DETAIL_PIN_ZOOM)
                                                if (!isFullMapMode) {
                                                    scope.launch {
                                                        delay(80L)
                                                        runCatching { dropFocusRequester.requestFocus() }
                                                    }
                                                }
                                            }
                                        )
                                    }
                                }

                                // Delivery Drop Address with live area search + map zoom-pin
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = strings.tr("Delivery Drop Address *", "डिलीवरी ड्रॉप पता *"),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (dropPoint != null) {
                                            Text(
                                                text = strings.tr("✓ Map Pin Set", "✓ मैप पिन सेट"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = SawariAmberBright,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    OutlinedTextField(
                                        value = dropAddress,
                                        onValueChange = {
                                            parcelPinMode = PinSelectionMode.DROP
                                            dropAddress = it
                                        },
                                        placeholder = {
                                            Text(
                                                text = strings.tr(
                                                    "Type drop area to view on map, then zoom & pin",
                                                    "ड्रॉप क्षेत्र लिखें, फिर मैप ज़ूम करके पिन सेट करें"
                                                ),
                                                color = TextSecondary.copy(alpha = 0.72f)
                                            )
                                        },
                                        trailingIcon = {
                                            if (dropAddress.isNotEmpty()) {
                                                IconButton(
                                                    onClick = {
                                                        dropAddress = ""
                                                        dropPoint = null
                                                        dropSuggestions = emptyList()
                                                    },
                                                    modifier = Modifier.size(48.dp)
                                                ) {
                                                    Icon(Icons.Rounded.Close, contentDescription = strings.tr("Clear Drop", "ड्रॉप हटाएं"), tint = TextSecondary, modifier = Modifier.size(18.dp))
                                                }
                                            }
                                        },
                                        singleLine = true,
                                        colors = sawariTextFieldColors(focusedBorderColor = SawariAmberDark),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .focusRequester(dropFocusRequester)
                                            .onFocusChanged { state ->
                                                if (state.isFocused) {
                                                    parcelPinMode = PinSelectionMode.DROP
                                                    dropPoint?.let { focusParcelMap(it, MercatorMapProjection.DETAIL_PIN_ZOOM) }
                                                }
                                            }
                                            .testTag("parcel_drop_input")
                                    )
                                    if (isSearchingDrop) {
                                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = SawariAmber)
                                    }
                                    if (dropSuggestions.isNotEmpty()) {
                                        ParcelPlaceSuggestionList(
                                            suggestions = dropSuggestions,
                                            accentColor = SawariAmber,
                                            onSelect = { place ->
                                                val gp = GeoPoint(place.lat, place.lng)
                                                dropPoint = gp
                                                suppressDropSearchText = place.displayName
                                                dropAddress = place.displayName
                                                dropSuggestions = emptyList()
                                                parcelPinMode = PinSelectionMode.DROP
                                                focusParcelMap(gp, zoom = MercatorMapProjection.DETAIL_PIN_ZOOM)
                                            }
                                        )
                                    }
                                    Text(
                                        text = strings.tr(
                                            "Tip: Type area above -> map jumps there -> zoom in & tap map (or 'Pin Here') to mark exact location.",
                                            "सुझाव: ऊपर क्षेत्र लिखें -> मैप वहाँ जाएगा -> ज़ूम करके सटीक जगह पिन करें।"
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = strings.tr("Receiver Name *", "प्राप्तकर्ता का नाम *"),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        OutlinedTextField(
                                            value = receiverName,
                                            onValueChange = { receiverName = it },
                                            placeholder = {
                                                Text(
                                                    text = strings.tr("e.g. Rahul Sharma", "जैसे राहुल शर्मा"),
                                                    color = TextSecondary.copy(alpha = 0.72f)
                                                )
                                            },
                                            singleLine = true,
                                            colors = sawariTextFieldColors(focusedBorderColor = SawariEmerald),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("parcel_receiver_name_input")
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = strings.tr("Receiver Phone *", "प्राप्तकर्ता का फ़ोन *"),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        OutlinedTextField(
                                            value = receiverPhone,
                                            onValueChange = { receiverPhone = it.filter { ch -> ch.isDigit() }.take(10) },
                                            placeholder = {
                                                Text(
                                                    text = strings.tr("10-digit mobile", "10 अंकों का मोबाइल"),
                                                    color = TextSecondary.copy(alpha = 0.72f)
                                                )
                                            },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                            colors = sawariTextFieldColors(focusedBorderColor = SawariEmerald),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("parcel_receiver_phone_input")
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (calculatedDistanceKm != null) SawariBlueSurface else ElevatedCard,
                                    border = BorderStroke(
                                        1.dp,
                                        if (calculatedDistanceKm != null) SawariBlue.copy(alpha = 0.55f) else GlassBorder
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("parcel_auto_distance_card")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Route,
                                            contentDescription = strings.tr("Auto-calculated distance", "स्वचालित दूरी"),
                                            tint = if (calculatedDistanceKm != null) SawariBlue else TextSecondary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = strings.tr("Distance (Auto-Calculated)", "दूरी (स्वचालित गणना)"),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = TextPrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = when {
                                                    isCalculatingDistance -> strings.tr(
                                                        "Calculating road distance between pinned spots...",
                                                        "पिन किए गए स्थानों के बीच सड़क की दूरी मापी जा रही है..."
                                                    )
                                                    calculatedDistanceKm != null -> distanceSourceLabel
                                                    else -> strings.tr(
                                                        "Pin Pickup & Drop on map to calculate distance automatically",
                                                        "दूरी की गणना के लिए मैप पर पिकअप और ड्रॉप पिन करें"
                                                    )
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextSecondary
                                            )
                                        }
                                        if (isCalculatingDistance) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(20.dp),
                                                strokeWidth = 2.dp,
                                                color = SawariBlue
                                            )
                                        } else if (calculatedDistanceKm != null) {
                                            Text(
                                                text = "${String.format(Locale.US, "%.1f", calculatedDistanceKm)} km",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = SawariBlue,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = strings.tr(
                                            "Parcel Weight * (Grams or Kg — No Upper Limit)",
                                            "पार्सल का वजन * (ग्राम या किग्रा — कोई सीमा नहीं)"
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        ParcelWeightUnit.entries.forEach { unit ->
                                            val unitLabel = if (isHindi) {
                                                when (unit) {
                                                    ParcelWeightUnit.GRAMS -> "ग्राम (g)"
                                                    ParcelWeightUnit.KILOGRAMS -> "किलोग्राम (kg)"
                                                }
                                            } else unit.displayLabel
                                            FilterChip(
                                                selected = weightUnit == unit,
                                                onClick = { weightUnit = unit },
                                                label = { Text(unitLabel, fontWeight = FontWeight.Bold) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = SawariAmberSurface,
                                                    selectedLabelColor = SawariAmberDark
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("parcel_weight_unit_${unit.shortLabel}")
                                            )
                                        }
                                    }
                                    OutlinedTextField(
                                        value = weightInput,
                                        onValueChange = { raw -> weightInput = sanitizeDecimalInput(raw, maxChars = 10) },
                                        placeholder = {
                                            Text(
                                                text = if (weightUnit == ParcelWeightUnit.GRAMS) {
                                                    strings.tr(
                                                        "Enter weight in grams (e.g. 250, 500, 1500)",
                                                        "ग्राम में वजन लिखें (जैसे 250, 500, 1500)"
                                                    )
                                                } else {
                                                    strings.tr(
                                                        "Enter weight in kg (e.g. 0.5, 15, 85)",
                                                        "किलोग्राम में वजन लिखें (जैसे 0.5, 15, 85)"
                                                    )
                                                },
                                                color = TextSecondary.copy(alpha = 0.72f)
                                            )
                                        },
                                        suffix = {
                                            Text(
                                                text = weightUnit.shortLabel,
                                                color = TextSecondary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        },
                                        isError = isWeightInvalid,
                                        supportingText = {
                                            val weightGuide = remember(parcelSettings, isHindi) {
                                                buildList {
                                                    add(if (isHindi) "1 ग्राम से शुरू" else "Starts from 1 g")
                                                    if (parcelSettings.bike.enabled) {
                                                        add("${if (isHindi) "बाइक" else "Bike"} ${parcelSettings.bike.formatMaxWeightLabel()}")
                                                    }
                                                    if (parcelSettings.eRickshaw.enabled) {
                                                        add("${if (isHindi) "ई-रिक्शा" else "E-Ricksha"} ${parcelSettings.eRickshaw.formatMaxWeightLabel()}")
                                                    }
                                                    if (parcelSettings.miniTruck.enabled) {
                                                        add("${if (isHindi) "मिनी-ट्रक" else "Mini-Truck"} ${parcelSettings.miniTruck.formatMaxWeightLabel()}")
                                                    }
                                                }.joinToString(" • ")
                                            }
                                            Text(
                                                text = when {
                                                    isWeightInvalid -> strings.tr(
                                                        "Please enter a valid positive weight starting from 1 gram.",
                                                        "कृपया कम से कम 1 ग्राम से अधिक मान्य वजन दर्ज करें।"
                                                    )
                                                    parsedWeightGrams != null -> "${strings.tr("Weight", "वजन")}: ${formatParcelWeightLabel(parsedWeightGrams)}"
                                                    else -> weightGuide
                                                },
                                                color = if (isWeightInvalid) SawariCoral else TextSecondary
                                            )
                                        },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        colors = sawariTextFieldColors(focusedBorderColor = SawariAmberDark),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("parcel_custom_weight_input")
                                    )
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Straighten,
                                            contentDescription = null,
                                            tint = SawariEmerald,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = strings.tr(
                                                "Parcel Dimensions * (Length × Width × Height)",
                                                "पार्सल का आकार * (लंबाई × चौड़ाई × ऊंचाई)"
                                            ),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        ParcelDimensionUnit.entries.forEach { unit ->
                                            val unitLabel = if (isHindi) {
                                                when (unit) {
                                                    ParcelDimensionUnit.CM -> "सेमी (cm)"
                                                    ParcelDimensionUnit.INCHES -> "इंच (in)"
                                                }
                                            } else unit.displayLabel
                                            FilterChip(
                                                selected = dimensionUnit == unit,
                                                onClick = { dimensionUnit = unit },
                                                label = { Text(unitLabel, fontWeight = FontWeight.Bold) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = SawariEmeraldSurface,
                                                    selectedLabelColor = SawariEmeraldBright
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("parcel_dim_unit_${unit.shortLabel}")
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = lengthInput,
                                            onValueChange = { lengthInput = sanitizeDecimalInput(it) },
                                            placeholder = {
                                                Text(
                                                    text = "${strings.tr("L", "लं")} (${dimensionUnit.shortLabel})",
                                                    color = TextSecondary.copy(alpha = 0.72f)
                                                )
                                            },
                                            singleLine = true,
                                            isError = isDimensionInvalid && lengthInput.isNotBlank(),
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            colors = sawariTextFieldColors(focusedBorderColor = SawariEmerald),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("parcel_dim_length_input")
                                        )
                                        OutlinedTextField(
                                            value = widthInput,
                                            onValueChange = { widthInput = sanitizeDecimalInput(it) },
                                            placeholder = {
                                                Text(
                                                    text = "${strings.tr("W", "चौ")} (${dimensionUnit.shortLabel})",
                                                    color = TextSecondary.copy(alpha = 0.72f)
                                                )
                                            },
                                            singleLine = true,
                                            isError = isDimensionInvalid && widthInput.isNotBlank(),
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            colors = sawariTextFieldColors(focusedBorderColor = SawariEmerald),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("parcel_dim_width_input")
                                        )
                                        OutlinedTextField(
                                            value = heightInput,
                                            onValueChange = { heightInput = sanitizeDecimalInput(it) },
                                            placeholder = {
                                                Text(
                                                    text = "${strings.tr("H", "ऊं")} (${dimensionUnit.shortLabel})",
                                                    color = TextSecondary.copy(alpha = 0.72f)
                                                )
                                            },
                                            singleLine = true,
                                            isError = isDimensionInvalid && heightInput.isNotBlank(),
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            colors = sawariTextFieldColors(focusedBorderColor = SawariEmerald),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("parcel_dim_height_input")
                                        )
                                    }
                                    val dimensionGuide = remember(parcelSettings, dimensionUnit, isHindi) {
                                        buildList {
                                            if (parcelSettings.bike.enabled) {
                                                add("${if (isHindi) "बाइक अधिकतम" else "Bike max"}: ${parcelSettings.bike.formatMaxDimensionsLabel(dimensionUnit)}")
                                            }
                                            if (parcelSettings.eRickshaw.enabled) {
                                                add("${if (isHindi) "ई-रिक्शा अधिकतम" else "E-Ricksha max"}: ${parcelSettings.eRickshaw.formatMaxDimensionsLabel(dimensionUnit)}")
                                            }
                                            if (parcelSettings.miniTruck.enabled) {
                                                val truckDims = parcelSettings.miniTruck.formatMaxDimensionsLabel(dimensionUnit)
                                                add(
                                                    if (truckDims == "No size cap") {
                                                        if (isHindi) "बड़े पार्सल: मिनी-ट्रक" else "Larger: Mini-Truck"
                                                    } else {
                                                        "${if (isHindi) "मिनी-ट्रक अधिकतम" else "Mini-Truck max"}: $truckDims"
                                                    }
                                                )
                                            }
                                        }.joinToString(" • ").ifBlank {
                                            if (isHindi) "वाहन क्षमता सीमा एडमिन से सिंक की गई है" else "Vehicle capacity limits synced from Admin"
                                        }
                                    }
                                    Text(
                                        text = when {
                                            isDimensionInvalid -> strings.tr(
                                                "Please enter positive numbers for Length, Width, and Height.",
                                                "कृपया लंबाई, चौड़ाई और ऊंचाई के लिए सही संख्या दर्ज करें।"
                                            )
                                            parsedDimensions != null -> "${strings.tr("Size", "आकार")}: ${parsedDimensions.formatLabel()}"
                                            hasAnyDimensionInput -> strings.tr(
                                                "Enter all three dimensions (Length, Width, Height) to match vehicle capacity.",
                                                "सही वाहन चुनने के लिए लंबाई, चौड़ाई और ऊंचाई तीनों दर्ज करें।"
                                            )
                                            else -> dimensionGuide
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isDimensionInvalid) SawariCoral else TextSecondary
                                    )
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = strings.tr("Eligible Delivery Vehicle *", "उपयुक्त डिलीवरी वाहन *"),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (tierResult == null) {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = ElevatedCard,
                                            border = BorderStroke(1.dp, GlassBorder),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("parcel_vehicle_pending_card")
                                        ) {
                                            Text(
                                                text = strings.tr(
                                                    "Enter parcel weight and dimensions (L × W × H) to display your eligible vehicle based on live Admin capacity rules.",
                                                    "नियमों के अनुसार उपयुक्त डिलीवरी वाहन देखने के लिए पार्सल का वजन और आकार (L × W × H) दर्ज करें।"
                                                ),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary,
                                                modifier = Modifier.padding(14.dp)
                                            )
                                        }
                                    } else if (eligibleVehicle == null) {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = SawariCoral.copy(alpha = 0.14f),
                                            border = BorderStroke(1.2.dp, SawariCoral.copy(alpha = 0.7f)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("parcel_vehicle_unavailable_card")
                                        ) {
                                            Text(
                                                text = tierResult.tierReason,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = SawariCoral,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(14.dp)
                                            )
                                        }
                                    } else {
                                        val vehicle = eligibleVehicle
                                        val tierConfig = parcelSettings.configFor(vehicle)
                                        val vehicleIcon = when (vehicle) {
                                            ParcelVehicleType.BIKE -> Icons.Rounded.TwoWheeler
                                            ParcelVehicleType.E_RICKSHAW -> Icons.Rounded.ElectricRickshaw
                                            ParcelVehicleType.MINI_TRUCK -> Icons.Rounded.LocalShipping
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = SawariEmeraldSurface,
                                            border = BorderStroke(1.5.dp, SawariEmerald),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("parcel_vehicle_${vehicle.wireValue.lowercase()}")
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = vehicleIcon,
                                                    contentDescription = vehicle.displayName,
                                                    tint = SawariEmeraldBright,
                                                    modifier = Modifier.size(26.dp)
                                                )
                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Text(
                                                            text = vehicle.displayName,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            color = SawariEmeraldBright,
                                                            fontWeight = FontWeight.ExtraBold
                                                        )
                                                        Surface(
                                                            shape = CircleShape,
                                                            color = SawariEmerald.copy(alpha = 0.22f)
                                                        ) {
                                                            Text(
                                                                text = strings.tr("MATCHED TIER", "उपयुक्त श्रेणी"),
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = SawariEmeraldBright,
                                                                fontWeight = FontWeight.Bold,
                                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                    }
                                                    Text(
                                                        text = "${strings.tr("Base", "बेस")} ₹${tierConfig.baseFareInr} • ₹${tierConfig.perKmInr}/km • ${tierResult.tierReason}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = TextSecondary
                                                    )
                                                }
                                                Text(
                                                    text = fareInr?.let { "₹$it" } ?: "--",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = SawariEmeraldBright,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                            }
                                        }
                                    }
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = strings.tr("Delivery Instructions (Optional)", "डिलीवरी निर्देश (वैकल्पिक)"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    OutlinedTextField(
                                        value = instructions,
                                        onValueChange = { instructions = it },
                                        placeholder = {
                                            Text(
                                                text = strings.tr(
                                                    "e.g. Call at gate, handle fragile items carefully",
                                                    "जैसे गेट पर कॉल करें, नाज़ुक सामान ध्यान से लाएं"
                                                ),
                                                color = TextSecondary.copy(alpha = 0.72f)
                                            )
                                        },
                                        singleLine = true,
                                        colors = sawariTextFieldColors(focusedBorderColor = SawariEmerald),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("parcel_instructions_input")
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = SawariAmberSurface,
                                    border = BorderStroke(1.dp, SawariAmber.copy(alpha = 0.55f)),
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
                                            val summaryParts = buildList {
                                                add(eligibleVehicle?.displayName ?: strings.tr("Select size & weight", "आकार और वजन दर्ज करें"))
                                                calculatedDistanceKm?.let {
                                                    add("${String.format(Locale.US, "%.1f", it)} km")
                                                } ?: add(strings.tr("Auto distance", "स्वचालित दूरी"))
                                                parsedWeightGrams?.let { add(formatParcelWeightLabel(it)) }
                                                parsedDimensions?.let { add(it.formatLabel()) }
                                            }
                                            Text(
                                                text = summaryParts.joinToString(" • "),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = SawariAmberDark,
                                                fontWeight = FontWeight.Bold
                                            )
                                            val formulaSubtitle = if (eligibleVehicle != null && calculatedDistanceKm != null) {
                                                val cfg = parcelSettings.configFor(eligibleVehicle)
                                                strings.tr(
                                                    "Base ₹${cfg.baseFareInr} + ${String.format(Locale.US, "%.1f", calculatedDistanceKm)} km × ₹${cfg.perKmInr}/km • OTP delivery",
                                                    "बेस ₹${cfg.baseFareInr} + ${String.format(Locale.US, "%.1f", calculatedDistanceKm)} km × ₹${cfg.perKmInr}/km • OTP डिलीवरी"
                                                )
                                            } else {
                                                strings.tr(
                                                    "Live Admin rates (Base + Per-km) • OTP verified delivery",
                                                    "लाइव दरें (बेस + प्रति किमी) • OTP सत्यापित डिलीवरी"
                                                )
                                            }
                                            Text(
                                                text = formulaSubtitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextSecondary
                                            )
                                        }
                                        Text(
                                            text = fareInr?.let { "₹$it" } ?: "₹--",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = SawariAmberDark,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }

                                Button(
                                    onClick = {
                                        val finalPickupPt = pickupPoint ?: return@Button
                                        val finalDropPt = dropPoint ?: return@Button
                                        val finalGrams = parsedWeightGrams ?: return@Button
                                        val finalDims = parsedDimensions ?: return@Button
                                        val finalVehicle = eligibleVehicle ?: return@Button
                                        val finalDistance = calculatedDistanceKm ?: return@Button
                                        val finalFare = fareInr ?: return@Button
                                        val snapshot = ParcelSearchSnapshot(
                                            itemCategory = selectedCategory,
                                            vehicleTypeWire = finalVehicle.wireValue,
                                            vehicleDisplayName = finalVehicle.displayName,
                                            weightLabel = formatParcelWeightLabel(finalGrams),
                                            dimensionsLabel = finalDims.formatLabel(),
                                            pickupAddress = pickupAddress,
                                            dropAddress = dropAddress,
                                            distanceKm = finalDistance,
                                            receiverName = receiverName,
                                            receiverPhone = cleanPhoneDigits,
                                            fareInr = finalFare
                                        )
                                        val previousIds = visibleMyParcels.map { it.id }.toSet()
                                        onCreateParcelOrder(
                                            pickupAddress,
                                            finalPickupPt.latitude,
                                            finalPickupPt.longitude,
                                            dropAddress,
                                            finalDropPt.latitude,
                                            finalDropPt.longitude,
                                            receiverName,
                                            cleanPhoneDigits,
                                            finalDistance,
                                            selectedCategory,
                                            finalVehicle,
                                            finalGrams,
                                            finalDims.formatLabel(),
                                            instructions,
                                            finalFare
                                        ) {
                                            knownParcelIdsBeforeSubmit = previousIds
                                            pendingSearchSnapshot = snapshot
                                            trackingParcelId = null
                                            searchStartedAtMillis = System.currentTimeMillis()
                                            waitingForAcceptance = true
                                            dropAddress = ""
                                            dropPoint = null
                                            dropSuggestions = emptyList()
                                            receiverName = ""
                                            receiverPhone = ""
                                            weightInput = ""
                                            lengthInput = ""
                                            widthInput = ""
                                            heightInput = ""
                                            instructions = ""
                                            showSearchingScreen = true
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
                                        .testTag("parcel_submit_button")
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
                                        Icon(Icons.Rounded.Inventory2, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = if (eligibleVehicle != null && fareInr != null) {
                                                strings.tr(
                                                    "Book ${eligibleVehicle.displayName} Parcel • ₹$fareInr",
                                                    "${eligibleVehicle.displayName} पार्सल बुक करें • ₹$fareInr"
                                                )
                                            } else {
                                                strings.tr("Enter Details to Book Parcel", "पार्सल बुक करने के लिए विवरण दर्ज करें")
                                            },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item(key = "my_parcels_header") {
                        Text(
                            text = strings.tr("My Parcel Deliveries (${visibleMyParcels.size})", "मेरी पार्सल डिलीवरी (${visibleMyParcels.size})"),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    if (visibleMyParcels.isEmpty()) {
                        item(key = "my_parcels_empty") {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = CharcoalSurface,
                                border = BorderStroke(1.dp, GlassBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.Inventory2, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(28.dp))
                                    Text(
                                        strings.tr("No parcel orders yet", "अभी कोई पार्सल ऑर्डर नहीं है"),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        strings.tr(
                                            "Send medicines, tiffin, documents or shop packages safely across Bijnor.",
                                            "बिजनौर में दवाइयां, टिफ़िन, दस्तावेज़ या दुकान का सामान सुरक्षित भेजें।"
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    } else {
                        items(visibleMyParcels, key = { it.id }) { parcel ->
                            val accent = when (parcel.status) {
                                ServiceBookingStatus.DELIVERED.wireValue -> SawariEmerald
                                ServiceBookingStatus.PICKED_UP.wireValue -> SawariBlue
                                ServiceBookingStatus.ACCEPTED.wireValue -> SawariEmeraldBright
                                ServiceBookingStatus.CANCELLED.wireValue -> SawariCoral
                                else -> SawariAmberDark
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = CharcoalSurface,
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("parcel_item_${parcel.id}")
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
                                            text = "${parcel.itemCategory} • ${parcel.effectiveVehicleDisplayName} • ${parcel.effectiveWeightLabel} • ₹${parcel.fareInr}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Surface(shape = CircleShape, color = accent.copy(alpha = 0.16f)) {
                                            val parcelStatusLabel = when (parcel.status) {
                                                ServiceBookingStatus.OPEN.wireValue -> strings.tr("OPEN", "सक्रिय")
                                                ServiceBookingStatus.ACCEPTED.wireValue -> strings.tr("ACCEPTED", "स्वीकृत")
                                                ServiceBookingStatus.PICKED_UP.wireValue -> strings.tr("PICKED UP", "उठा लिया")
                                                ServiceBookingStatus.DELIVERED.wireValue -> strings.tr("DELIVERED", "पहुँचा दिया")
                                                ServiceBookingStatus.CANCELLED.wireValue -> strings.tr("CANCELLED", "रद्द")
                                                else -> parcel.status.replace('_', ' ').uppercase(Locale.getDefault())
                                            }
                                            Text(
                                                text = parcelStatusLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = accent,
                                                fontWeight = FontWeight.ExtraBold,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    Text("${strings.tr("Pickup", "पिकअप")}: ${parcel.pickupAddress}", style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${strings.tr("Drop", "ड्रॉप")}: ${parcel.dropAddress}", style = MaterialTheme.typography.bodySmall, color = TextPrimary, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (parcel.hasExactPickupPin() && parcel.hasExactDropPin()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SawariEmeraldBright, modifier = Modifier.size(14.dp))
                                            Text(
                                                text = strings.tr("Exact Pickup & Drop Map Pins Saved", "सटीक पिकअप और ड्रॉप मैप पिन सहेजे गए"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = SawariEmeraldBright,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                    Text(
                                        text = buildString {
                                            append("${strings.tr("Distance", "दूरी")}: ${String.format(Locale.US, "%.1f", parcel.distanceKm)} km")
                                            if (parcel.dimensionsLabel.isNotBlank()) {
                                                append(" • ${strings.tr("Size", "आकार")}: ${parcel.dimensionsLabel}")
                                            }
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = SawariBlue,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text("${strings.tr("Receiver", "प्राप्तकर्ता")}: ${parcel.receiverName} (${parcel.receiverPhone})", style = MaterialTheme.typography.labelMedium, color = TextSecondary)

                                    when (parcel.status) {
                                        ServiceBookingStatus.ACCEPTED.wireValue -> {
                                            if (parcel.deliveryOtp.length == 4) {
                                                Surface(
                                                    shape = RoundedCornerShape(14.dp),
                                                    color = SawariAmber.copy(alpha = 0.16f),
                                                    border = BorderStroke(1.2.dp, SawariAmber),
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
                                                                text = strings.tr("PARCEL PICKUP OTP", "पार्सल पिकअप OTP"),
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = SawariAmberBright,
                                                                fontWeight = FontWeight.ExtraBold
                                                            )
                                                            Text(
                                                                text = strings.tr(
                                                                    "Share this OTP with Captain at pickup",
                                                                    "पिकअप पर कैप्टन को यह OTP बताएं"
                                                                ),
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = TextSecondary
                                                            )
                                                        }
                                                        Text(
                                                            text = parcel.deliveryOtp,
                                                            style = MaterialTheme.typography.headlineMedium,
                                                            color = SawariAmber,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            modifier = Modifier.testTag("user_parcel_otp_${parcel.id}")
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        ServiceBookingStatus.OPEN.wireValue -> {
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = ElevatedCard,
                                                border = BorderStroke(1.dp, GlassBorder),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = strings.tr(
                                                        "When a Captain accepts, a 4-digit Pickup OTP will appear here and in notifications.",
                                                        "कैप्टन के स्वीकार करने पर 4-अंकीय पिकअप OTP स्क्रीन और सूचना में दिखेगा।"
                                                    ),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextSecondary,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                                )
                                            }
                                        }
                                        ServiceBookingStatus.PICKED_UP.wireValue -> {
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = SawariEmeraldSurface,
                                                border = BorderStroke(1.dp, SawariEmerald.copy(alpha = 0.55f)),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = strings.tr(
                                                        "OTP Verified • Parcel In Progress (On the way to Drop)",
                                                        "OTP सत्यापित • पार्सल डिलीवरी के रास्ते में है"
                                                    ),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = SawariEmeraldBright,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                                )
                                            }
                                        }
                                    }

                                    if (parcel.pickupParcelPhotoBase64.isNotBlank() || parcel.dropParcelPhotoBase64.isNotBlank()) {
                                        val pickupBmp = remember(parcel.pickupParcelPhotoBase64) {
                                            if (parcel.pickupParcelPhotoBase64.isNotBlank()) {
                                                ImageCompressor.decodeBase64ToBitmap(parcel.pickupParcelPhotoBase64)
                                            } else null
                                        }
                                        val dropBmp = remember(parcel.dropParcelPhotoBase64) {
                                            if (parcel.dropParcelPhotoBase64.isNotBlank()) {
                                                ImageCompressor.decodeBase64ToBitmap(parcel.dropParcelPhotoBase64)
                                            } else null
                                        }
                                        if (pickupBmp != null || dropBmp != null) {
                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text(
                                                    text = strings.tr(
                                                        "Parcel Proof Photos (auto-deleted after 24h • bill stays saved)",
                                                        "पार्सल प्रमाण फ़ोटो (24 घंटे बाद स्वतः हट जाते हैं • बिल सुरक्षित रहता है)"
                                                    ),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextSecondary
                                                )
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    if (pickupBmp != null) {
                                                        Column(
                                                            modifier = Modifier.weight(1f),
                                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                                        ) {
                                                            Text(
                                                                text = strings.tr("Pickup Photo", "पिकअप फ़ोटो"),
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = SawariEmeraldBright,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                            Image(
                                                                bitmap = pickupBmp.asImageBitmap(),
                                                                contentDescription = strings.tr("Parcel Pickup Photo", "पार्सल पिकअप फ़ोटो"),
                                                                contentScale = ContentScale.Crop,
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .height(92.dp)
                                                                    .clip(RoundedCornerShape(10.dp))
                                                            )
                                                        }
                                                    }
                                                    if (dropBmp != null) {
                                                        Column(
                                                            modifier = Modifier.weight(1f),
                                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                                        ) {
                                                            Text(
                                                                text = strings.tr("Drop Photo", "ड्रॉप फ़ोटो"),
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = SawariBlue,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                            Image(
                                                                bitmap = dropBmp.asImageBitmap(),
                                                                contentDescription = strings.tr("Parcel Drop Photo", "पार्सल ड्रॉप फ़ोटो"),
                                                                contentScale = ContentScale.Crop,
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .height(92.dp)
                                                                    .clip(RoundedCornerShape(10.dp))
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    if (parcel.captainName.isNotBlank()) {
                                        HorizontalDivider(color = GlassBorder)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${strings.tr("Delivery Captain", "डिलीवरी कैप्टन")}: ${parcel.captainName}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = SawariEmeraldBright,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                if (parcel.captainVehicle.isNotBlank()) {
                                                    Text(parcel.captainVehicle, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                                }
                                            }
                                            if (parcel.captainPhone.isNotBlank()) {
                                                IconButton(
                                                    onClick = {
                                                        val dialNum = Sawari.com.model.formatIndianDialNumber(parcel.captainPhone)
                                                        if (dialNum.isNotBlank()) {
                                                            context.startActivity(
                                                                Intent(Intent.ACTION_DIAL, Uri.parse("tel:$dialNum"))
                                                            )
                                                        }
                                                    },
                                                    modifier = Modifier
                                                        .size(48.dp)
                                                        .clip(CircleShape)
                                                        .background(SawariEmeraldSurface)
                                                ) {
                                                    Icon(Icons.Rounded.Call, contentDescription = strings.tr("Call Delivery Captain", "डिलीवरी कैप्टन को कॉल करें"), tint = SawariEmerald)
                                                }
                                            }
                                        }
                                    }

                                    if (parcel.isPaidOnline) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = SawariEmeraldSurface,
                                            border = BorderStroke(1.dp, SawariEmerald.copy(alpha = 0.45f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = strings.tr(
                                                    "✓ Paid Online ₹${parcel.onlinePaidAmount.coerceAtLeast(parcel.fareInr)} (${parcel.paymentMethodDisplayLabel}) • Cash payment not required",
                                                    "✓ ऑनलाइन भुगतान पूर्ण ₹${parcel.onlinePaidAmount.coerceAtLeast(parcel.fareInr)} (${parcel.paymentMethodDisplayLabel}) • नकद देने की आवश्यकता नहीं"
                                                ),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = SawariEmeraldBright,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                            )
                                        }
                                    } else if ((parcel.status == ServiceBookingStatus.ACCEPTED.wireValue ||
                                            parcel.status == ServiceBookingStatus.PICKED_UP.wireValue) &&
                                        parcel.captainUid.isNotBlank() &&
                                        parcel.fareInr > 0L
                                    ) {
                                        Button(
                                            onClick = { onPayParcelOnline(parcel) },
                                            enabled = !isBusy,
                                            colors = ButtonDefaults.buttonColors(containerColor = SawariEmerald),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("pay_parcel_online_${parcel.id}")
                                        ) {
                                            Text(
                                                text = strings.tr(
                                                    "Pay ₹${parcel.fareInr} Online (Razorpay / UPI)",
                                                    "₹${parcel.fareInr} ऑनलाइन दें (Razorpay / UPI)"
                                                ),
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }

                                    if (parcel.status == ServiceBookingStatus.OPEN.wireValue) {
                                        Button(
                                            onClick = {
                                                trackingParcelId = parcel.id
                                                pendingSearchSnapshot = null
                                                searchStartedAtMillis = parcel.createdAt.takeIf { it > 0L } ?: System.currentTimeMillis()
                                                waitingForAcceptance = true
                                                showSearchingScreen = true
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = SawariAmber,
                                                contentColor = OnAmberText
                                            ),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("track_parcel_searching_${parcel.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.LocalShipping,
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

                                    if (parcel.status == ServiceBookingStatus.OPEN.wireValue ||
                                        (parcel.status == ServiceBookingStatus.ACCEPTED.wireValue && !parcel.isPaidOnline)
                                    ) {
                                        OutlinedButton(
                                            onClick = { onCancelParcelOrder(parcel.id) },
                                            enabled = !isBusy,
                                            border = BorderStroke(1.dp, SawariCoral.copy(alpha = 0.6f)),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("cancel_parcel_${parcel.id}")
                                        ) {
                                            Icon(Icons.Rounded.Close, contentDescription = null, tint = SawariCoral, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(strings.tr("Cancel Parcel", "पार्सल रद्द करें"), color = SawariCoral, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ParcelSearchingScreen(
    parcel: ParcelDeliveryOrder?,
    snapshot: ParcelSearchSnapshot?,
    searchStartedAtMillis: Long,
    isBusy: Boolean,
    onViewParcels: () -> Unit,
    onCancelRequest: () -> Unit,
    onBack: () -> Unit
) {
    val strings = LocalSawariStrings.current
    val vehicleType = ParcelVehicleType.fromRaw(parcel?.vehicleType ?: snapshot?.vehicleTypeWire)
    val vehicleDisplayName = parcel?.effectiveVehicleDisplayName?.takeIf { it.isNotBlank() }
        ?: snapshot?.vehicleDisplayName?.takeIf { it.isNotBlank() }
        ?: vehicleType.displayName
    val vehicleIcon = when (vehicleType) {
        ParcelVehicleType.BIKE -> Icons.Rounded.TwoWheeler
        ParcelVehicleType.E_RICKSHAW -> Icons.Rounded.ElectricRickshaw
        ParcelVehicleType.MINI_TRUCK -> Icons.Rounded.LocalShipping
    }
    val itemCategory = parcel?.itemCategory?.takeIf { it.isNotBlank() } ?: snapshot?.itemCategory.orEmpty()
    val weightLabel = parcel?.effectiveWeightLabel?.takeIf { it.isNotBlank() } ?: snapshot?.weightLabel.orEmpty()
    val dimensionsLabel = parcel?.dimensionsLabel?.takeIf { it.isNotBlank() } ?: snapshot?.dimensionsLabel.orEmpty()
    val pickupLabel = parcel?.pickupAddress?.takeIf { it.isNotBlank() } ?: snapshot?.pickupAddress.orEmpty()
    val dropLabel = parcel?.dropAddress?.takeIf { it.isNotBlank() } ?: snapshot?.dropAddress.orEmpty()
    val distanceKm = parcel?.distanceKm?.takeIf { it > 0.0 } ?: snapshot?.distanceKm ?: 0.0
    val receiverName = parcel?.receiverName?.takeIf { it.isNotBlank() } ?: snapshot?.receiverName.orEmpty()
    val receiverPhone = parcel?.receiverPhone?.takeIf { it.isNotBlank() } ?: snapshot?.receiverPhone.orEmpty()
    val fareInr = parcel?.fareInr?.takeIf { it > 0L } ?: snapshot?.fareInr ?: 0L
    val canCancel = !isBusy && !parcel?.id.isNullOrBlank()

    val effectiveStart = remember(parcel?.createdAt, searchStartedAtMillis) {
        when {
            parcel != null && parcel.createdAt > 0L -> parcel.createdAt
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

    val infiniteTransition = rememberInfiniteTransition(label = "parcel_radar")
    val ring1Progress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "parcel_ring1"
    )
    val ring2Progress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, delayMillis = 660, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "parcel_ring2"
    )
    val ring3Progress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, delayMillis = 1320, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "parcel_ring3"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("parcel_searching_screen")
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
                        .testTag("parcel_searching_back_button")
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
                        text = strings.tr("Parcel Delivery • $vehicleDisplayName", "पार्सल डिलीवरी • $vehicleDisplayName"),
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
            item(key = "parcel_radar_header") {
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
                                    contentDescription = strings.tr("Searching for $vehicleDisplayName Captain", "$vehicleDisplayName कैप्टन खोज रहे हैं"),
                                    tint = SawariAmberDark,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = strings.tr(
                            "Searching nearby $vehicleDisplayName Captains...",
                            "आस-पास $vehicleDisplayName कैप्टन खोज रहे हैं..."
                        ),
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = strings.tr(
                            "Please wait while an available Delivery Captain accepts your parcel order.",
                            "कृपया प्रतीक्षा करें जब तक कोई उपलब्ध डिलीवरी कैप्टन आपका पार्सल ऑर्डर स्वीकार करता है।"
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }

            item(key = "parcel_route_summary") {
                Sawari3DGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    accentColor = SawariEmerald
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
                                if (itemCategory.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = SawariEmeraldSurface
                                    ) {
                                        Text(
                                            text = itemCategory,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SawariEmeraldBright,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                val metaText = listOfNotNull(
                                    weightLabel.takeIf { it.isNotBlank() },
                                    dimensionsLabel.takeIf { it.isNotBlank() }
                                ).joinToString(" • ")
                                if (metaText.isNotBlank()) {
                                    Text(
                                        text = metaText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (fareInr > 0L) {
                                Spacer(Modifier.width(8.dp))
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

                        if (distanceKm > 0.0 || receiverName.isNotBlank()) {
                            HorizontalDivider(color = SubtleDivider)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (receiverName.isNotBlank()) {
                                    Text(
                                        text = buildString {
                                            append("${strings.tr("Receiver", "प्राप्तकर्ता")}: $receiverName")
                                            if (receiverPhone.isNotBlank()) append(" ($receiverPhone)")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (distanceKm > 0.0) {
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "${String.format(Locale.US, "%.1f", distanceKm)} km",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = SawariBlue,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "parcel_searching_hint") {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SawariEmeraldSurface,
                    border = BorderStroke(1.dp, SawariEmerald.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.tr(
                            "As soon as a Captain accepts, your 4-digit Pickup OTP, Captain name & phone number will appear automatically.",
                            "कैप्टन के स्वीकार करते ही आपका 4-अंकीय पिकअप OTP, कैप्टन का नाम और फोन नंबर अपने आप दिख जाएगा।"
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
                    onClick = onViewParcels,
                    border = BorderStroke(1.dp, SawariBlue.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("parcel_searching_view_orders_button")
                ) {
                    Text(
                        text = strings.tr("View My Parcels", "मेरे पार्सल देखें"),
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
                        .testTag("parcel_searching_cancel_button")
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
private fun ParcelPlaceSuggestionList(
    suggestions: List<BijnorLocation>,
    accentColor: androidx.compose.ui.graphics.Color,
    onSelect: (BijnorLocation) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ElevatedCard,
        border = BorderStroke(1.dp, GlassBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            suggestions.forEachIndexed { idx, place ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(place) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = place.displayName,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (idx < suggestions.lastIndex) {
                    HorizontalDivider(color = SubtleDivider)
                }
            }
        }
    }
}
