package Sawari.com.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import Sawari.com.geo.BijnorGeoFence
import Sawari.com.model.BijnorLocation
import Sawari.com.model.FavoriteLocation
import Sawari.com.model.SawariRide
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
import Sawari.com.ui.theme.SawariCoral
import Sawari.com.ui.theme.SawariEmerald
import Sawari.com.ui.theme.SawariEmeraldBright
import Sawari.com.ui.theme.SubtleDivider
import Sawari.com.ui.theme.TextPrimary
import Sawari.com.ui.theme.TextSecondary
import Sawari.com.ui.theme.sawariTextFieldColors
import kotlin.math.abs

enum class RideBookingStage {
    LOCATION_ENTRY,
    PIN_ON_MAP,
    MAP_AND_VEHICLES
}

enum class RapidoEntryField {
    PICKUP,
    STOP,
    DROP
}

private data class SuggestedPlaceRow(
    val title: String,
    val subtitle: String,
    val location: BijnorLocation,
    val favoriteId: String? = null
)

/**
 * Full-screen Rapido-style Pickup / Drop / Stop location entry page.
 * Matches Screenshots 1 & 2 with top "For me" selector, unified Pickup->Drop card,
 * "Select on map" + "Add stops" pills, and scrollable recent & favorite suggestions.
 */
@Composable
fun RapidoRideEntryScreen(
    pickupLocation: BijnorLocation,
    stopLocation: BijnorLocation?,
    dropLocation: BijnorLocation?,
    initialField: RapidoEntryField = RapidoEntryField.DROP,
    searchResults: List<BijnorLocation>,
    isSearchingPlaces: Boolean,
    userFavorites: List<FavoriteLocation>,
    userRides: List<SawariRide>,
    riderLabel: String,
    onRiderLabelChange: (String) -> Unit,
    onSearchQuery: (String) -> Unit,
    onClearSearch: () -> Unit,
    onSelectPickupPlace: (BijnorLocation) -> Unit,
    onSelectStopPlace: (BijnorLocation?) -> Unit,
    onSelectDropPlace: (BijnorLocation) -> Unit,
    onUseCurrentGpsPickup: () -> Unit,
    onSelectOnMap: (RapidoEntryField) -> Unit,
    onSaveFavorite: (String, String, Double, Double, String) -> Unit,
    onDeleteFavorite: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val strings = LocalSawariStrings.current
    val isHindi = strings.language == SawariLanguage.HINDI

    var focusedField by remember(initialField) { mutableStateOf(initialField) }
    var showStopRow by remember(stopLocation, initialField) {
        mutableStateOf(stopLocation != null || initialField == RapidoEntryField.STOP)
    }
    var pickupInput by remember { mutableStateOf("") }
    var stopInput by remember { mutableStateOf("") }
    var dropInput by remember { mutableStateOf("") }
    var showRiderDialog by remember { mutableStateOf(false) }

    val pickupFocusRequester = remember { FocusRequester() }
    val stopFocusRequester = remember { FocusRequester() }
    val dropFocusRequester = remember { FocusRequester() }

    LaunchedEffect(focusedField) {
        onClearSearch()
        kotlinx.coroutines.delay(80L)
        runCatching {
            when (focusedField) {
                RapidoEntryField.PICKUP -> pickupFocusRequester.requestFocus()
                RapidoEntryField.STOP -> stopFocusRequester.requestFocus()
                RapidoEntryField.DROP -> dropFocusRequester.requestFocus()
            }
        }
    }

    val activeQuery = when (focusedField) {
        RapidoEntryField.PICKUP -> pickupInput
        RapidoEntryField.STOP -> stopInput
        RapidoEntryField.DROP -> dropInput
    }

    val topTitle = when (focusedField) {
        RapidoEntryField.PICKUP -> strings.tr("Pickup", "पिकअप")
        RapidoEntryField.STOP -> strings.tr("Add Stop", "स्टॉप जोड़ें")
        RapidoEntryField.DROP -> strings.tr("Drop", "ड्रॉप")
    }

    val pickupDisplayText = remember(pickupLocation, isHindi) {
        val cleaned = BijnorGeoFence.sanitizeLocationLabel(
            rawLabel = pickupLocation.displayName,
            lat = pickupLocation.lat,
            lng = pickupLocation.lng,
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

    val stopDisplayText = remember(stopLocation) {
        stopLocation?.let {
            BijnorGeoFence.sanitizeLocationLabel(it.displayName, it.lat, it.lng, isPickup = false)
        }.orEmpty()
    }

    val dropDisplayText = remember(dropLocation) {
        dropLocation?.let {
            BijnorGeoFence.sanitizeLocationLabel(it.displayName, it.lat, it.lng, isPickup = false)
        }.orEmpty()
    }

    val matchingFavorite: (Double, Double, String) -> FavoriteLocation? = remember(userFavorites) {
        { lat, lng, title ->
            userFavorites.firstOrNull { fav ->
                (abs(fav.lat - lat) < 0.0008 && abs(fav.lng - lng) < 0.0008) ||
                    fav.address.equals(title, ignoreCase = true) ||
                    fav.label.equals(title, ignoreCase = true)
            }
        }
    }

    val displayRows: List<SuggestedPlaceRow> = remember(
        activeQuery,
        searchResults,
        userFavorites,
        userRides,
        isHindi
    ) {
        val trimmed = activeQuery.trim()
        if (trimmed.length >= 2) {
            searchResults.map { loc ->
                val parts = loc.displayName.split(",").map { it.trim() }.filter { it.isNotBlank() }
                val title = parts.firstOrNull() ?: loc.displayName
                val sub = parts.drop(1).joinToString(", ").ifBlank {
                    if (isHindi) "बिजनौर, उत्तर प्रदेश" else "Bijnor, Uttar Pradesh"
                }
                val fav = matchingFavorite(loc.lat, loc.lng, title)
                SuggestedPlaceRow(
                    title = title,
                    subtitle = sub,
                    location = loc,
                    favoriteId = fav?.id
                )
            }
        } else {
            val seen = mutableSetOf<String>()
            val combined = mutableListOf<SuggestedPlaceRow>()

            // 1. Saved Favorites first
            userFavorites.forEach { fav ->
                val key = fav.address.trim().lowercase()
                if (seen.add(key)) {
                    combined.add(
                        SuggestedPlaceRow(
                            title = fav.label.ifBlank { fav.address.substringBefore(",") },
                            subtitle = fav.address,
                            location = BijnorLocation(
                                displayName = "${fav.label} • ${fav.address}",
                                lat = fav.lat,
                                lng = fav.lng
                            ),
                            favoriteId = fav.id
                        )
                    )
                }
            }

            // 2. Recent Ride Drops & Pickups
            userRides.take(15).forEach { ride ->
                val candidates = listOf(
                    Triple(ride.dropAddress, ride.dropLat, ride.dropLng),
                    Triple(ride.pickupAddress, ride.pickupLat, ride.pickupLng)
                )
                candidates.forEach { (addr, lat, lng) ->
                    if (addr.isNotBlank() && BijnorGeoFence.isInsideBijnorBounds(lat, lng)) {
                        val clean = BijnorGeoFence.sanitizeLocationLabel(addr, lat, lng, isPickup = false)
                        val key = clean.lowercase()
                        if (seen.add(key)) {
                            val parts = clean.split(",").map { it.trim() }.filter { it.isNotBlank() }
                            val title = parts.firstOrNull() ?: clean
                            val sub = parts.drop(1).joinToString(", ").ifBlank {
                                if (isHindi) "बिजनौर, उत्तर प्रदेश" else "Bijnor, Uttar Pradesh"
                            }
                            val fav = matchingFavorite(lat, lng, title)
                            combined.add(
                                SuggestedPlaceRow(
                                    title = title,
                                    subtitle = sub,
                                    location = BijnorLocation(clean, lat, lng),
                                    favoriteId = fav?.id
                                )
                            )
                        }
                    }
                }
            }

            // 3. Prominent Local Bijnor Landmarks & Towns
            BijnorGeoFence.PROMINENT_LOCALITY_LOCATIONS.forEach { loc ->
                val key = loc.displayName.trim().lowercase()
                if (seen.add(key)) {
                    val parts = loc.displayName.split(",").map { it.trim() }.filter { it.isNotBlank() }
                    val title = parts.firstOrNull() ?: loc.displayName
                    val sub = parts.drop(1).joinToString(", ").ifBlank {
                        if (isHindi) "बिजनौर, उत्तर प्रदेश" else "Bijnor, Uttar Pradesh"
                    }
                    val fav = matchingFavorite(loc.lat, loc.lng, title)
                    combined.add(
                        SuggestedPlaceRow(
                            title = title,
                            subtitle = sub,
                            location = loc,
                            favoriteId = fav?.id
                        )
                    )
                }
            }
            combined
        }
    }

    fun handleSelectLocation(loc: BijnorLocation) {
        onClearSearch()
        when (focusedField) {
            RapidoEntryField.PICKUP -> {
                pickupInput = ""
                onSelectPickupPlace(loc)
                if (dropLocation == null) {
                    focusedField = RapidoEntryField.DROP
                }
            }
            RapidoEntryField.STOP -> {
                stopInput = ""
                onSelectStopPlace(loc)
                if (dropLocation == null) {
                    focusedField = RapidoEntryField.DROP
                }
            }
            RapidoEntryField.DROP -> {
                dropInput = ""
                onSelectDropPlace(loc)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // 1. Rapido Top Bar: Back Arrow | Title ("Drop" / "Pickup") | "For me v" pill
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
                    modifier = Modifier.testTag("rapido_entry_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = strings.back,
                        tint = TextPrimary
                    )
                }
                Text(
                    text = topTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.testTag("rapido_entry_title")
                )
            }

            Surface(
                onClick = { showRiderDialog = true },
                shape = CircleShape,
                color = CharcoalSurface,
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("rapido_for_me_selector")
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

        // 2. Unified Dual/Triple Input Card (Green Pickup -> [Optional Amber Stop] -> Red Drop)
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
                // Vertical dots & dashed route line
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
                            .height(if (showStopRow) 24.dp else 26.dp)
                    ) {
                        drawLine(
                            color = Color(0xFF64748B),
                            start = Offset(size.width / 2f, 2f),
                            end = Offset(size.width / 2f, size.height - 2f),
                            strokeWidth = 3f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                        )
                    }
                    if (showStopRow) {
                        Box(
                            modifier = Modifier
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(SawariAmber),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(4.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                            )
                        }
                        Canvas(
                            modifier = Modifier
                                .width(2.dp)
                                .height(24.dp)
                        ) {
                            drawLine(
                                color = Color(0xFF64748B),
                                start = Offset(size.width / 2f, 2f),
                                end = Offset(size.width / 2f, size.height - 2f),
                                strokeWidth = 3f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                            )
                        }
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
                    // Pickup row
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { focusedField = RapidoEntryField.PICKUP }
                            .testTag("rapido_pickup_row"),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (focusedField == RapidoEntryField.PICKUP) {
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
                                            onSearchQuery(it)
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
                                            .testTag("rapido_pickup_input")
                                    )
                                }
                                if (pickupInput.isNotEmpty()) {
                                    IconButton(
                                        onClick = {
                                            pickupInput = ""
                                            onClearSearch()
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
                                        onClick = { onUseCurrentGpsPickup() },
                                        modifier = Modifier.testTag("rapido_pickup_gps_btn")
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
                                text = pickupDisplayText,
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

                    // Optional Intermediate Stop Row
                    if (showStopRow) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { focusedField = RapidoEntryField.STOP }
                                .testTag("rapido_stop_row"),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (focusedField == RapidoEntryField.STOP) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(modifier = Modifier.weight(1f)) {
                                        if (stopInput.isEmpty()) {
                                            Text(
                                                text = strings.tr("Add stop location", "स्टॉप लोकेशन लिखें"),
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = TextSecondary
                                            )
                                        }
                                        BasicTextField(
                                            value = stopInput,
                                            onValueChange = {
                                                stopInput = it
                                                onSearchQuery(it)
                                            },
                                            singleLine = true,
                                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                                color = TextPrimary,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            cursorBrush = SolidColor(SawariAmberBright),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .focusRequester(stopFocusRequester)
                                                .testTag("rapido_stop_input")
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            stopInput = ""
                                            onSelectStopPlace(null)
                                            showStopRow = false
                                            onClearSearch()
                                            focusedField = RapidoEntryField.DROP
                                        }
                                    ) {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = strings.tr("Remove stop", "स्टॉप हटाएं"),
                                            tint = TextSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = stopDisplayText.ifBlank { strings.tr("Stop location", "स्टॉप लोकेशन") },
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = if (stopDisplayText.isNotBlank()) TextPrimary else TextSecondary,
                                        fontWeight = if (stopDisplayText.isNotBlank()) FontWeight.SemiBold else FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            stopInput = ""
                                            onSelectStopPlace(null)
                                            showStopRow = false
                                        }
                                    ) {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = strings.tr("Remove stop", "स्टॉप हटाएं"),
                                            tint = TextSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = SubtleDivider)
                    }

                    // Drop row
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { focusedField = RapidoEntryField.DROP }
                            .testTag("rapido_drop_row"),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (focusedField == RapidoEntryField.DROP) {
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
                                        onValueChange = {
                                            dropInput = it
                                            onSearchQuery(it)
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
                                            .testTag("rapido_drop_input")
                                    )
                                }
                                if (dropInput.isNotEmpty()) {
                                    IconButton(
                                        onClick = {
                                            dropInput = ""
                                            onClearSearch()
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
                                text = dropDisplayText.ifBlank { strings.tr("Drop location", "ड्रॉप लोकेशन") },
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (dropDisplayText.isNotBlank()) TextPrimary else TextSecondary,
                                fontWeight = if (dropDisplayText.isNotBlank()) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                        }
                    }
                }
            }
        }

        // 3. Action Pills Row: [Select on map] & [Add stops]
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = { onSelectOnMap(focusedField) },
                shape = CircleShape,
                color = CharcoalSurface,
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("rapido_select_on_map_pill")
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
                onClick = {
                    showStopRow = true
                    focusedField = RapidoEntryField.STOP
                },
                shape = CircleShape,
                color = if (showStopRow) SawariAmberSurface else CharcoalSurface,
                border = BorderStroke(1.dp, if (showStopRow) SawariAmber else GlassBorder),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("rapido_add_stops_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddCircle,
                        contentDescription = null,
                        tint = if (showStopRow) SawariAmberBright else TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (stopLocation != null) {
                            strings.tr("Edit stop", "स्टॉप बदलें")
                        } else {
                            strings.tr("Add stops", "स्टॉप जोड़ें")
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = if (showStopRow) SawariAmberBright else TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (isSearchingPlaces) {
            LinearProgressIndicator(
                color = SawariAmber,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            )
        }

        // 4. Scrollable Places List (Recents / Favorites / Live Search Results) above Soft Keyboard
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .imePadding(),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            if (focusedField == RapidoEntryField.PICKUP && activeQuery.trim().length < 2) {
                item(key = "use_gps_pickup_item") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onUseCurrentGpsPickup()
                                if (dropLocation == null) {
                                    focusedField = RapidoEntryField.DROP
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

            if (activeQuery.trim().length >= 2 && !isSearchingPlaces && displayRows.isEmpty()) {
                item(key = "no_places_found") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = strings.tr(
                                "No matching place found in Bijnor",
                                "बिजनौर में कोई मिलती-जुलती जगह नहीं मिली"
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        OutlinedButton(
                            onClick = { onSelectOnMap(focusedField) },
                            shape = CircleShape,
                            border = BorderStroke(1.dp, SawariAmber),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(
                                text = strings.tr("Select on map instead", "मैप पर लोकेशन चुनें"),
                                color = SawariAmberBright,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            itemsIndexed(
                items = displayRows,
                key = { idx, item -> "${idx}_${item.title}_${item.location.lat}" }
            ) { idx, row ->
                val isFav = row.favoriteId != null
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { handleSelectLocation(row.location) }
                        .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp)
                        .testTag("rapido_place_item_$idx"),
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
                    IconButton(
                        onClick = {
                            if (row.favoriteId != null) {
                                onDeleteFavorite(row.favoriteId)
                            } else {
                                onSaveFavorite(
                                    row.title,
                                    row.location.displayName,
                                    row.location.lat,
                                    row.location.lng,
                                    "SAVED"
                                )
                            }
                        },
                        modifier = Modifier.testTag("rapido_favorite_toggle_$idx")
                    ) {
                        Icon(
                            imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = if (isFav) {
                                strings.tr("Remove favorite", "पसंदीदा से हटाएँ")
                            } else {
                                strings.tr("Save to favorites", "पसंदीदा में सेव करें")
                            },
                            tint = if (isFav) SawariCoral else TextSecondary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
                HorizontalDivider(color = SubtleDivider, modifier = Modifier.padding(start = 66.dp, end = 16.dp))
            }
        }
    }

    if (showRiderDialog) {
        val defaultSelf = strings.tr("For me", "मेरे लिए")
        var customName by remember(riderLabel) {
            mutableStateOf(if (riderLabel == defaultSelf || riderLabel == "For me" || riderLabel == "मेरे लिए") "" else riderLabel)
        }
        AlertDialog(
            onDismissRequest = { showRiderDialog = false },
            containerColor = CharcoalSurface,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            icon = {
                Icon(Icons.Rounded.Person, contentDescription = null, tint = SawariAmberBright)
            },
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
                            onRiderLabelChange(defaultSelf)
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
                            color = SawariAmberBright,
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
                        val trimmedName = customName.trim()
                        onRiderLabelChange(if (trimmedName.isNotEmpty()) trimmedName else defaultSelf)
                        showRiderDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SawariAmber, contentColor = OnAmberText)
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
}
