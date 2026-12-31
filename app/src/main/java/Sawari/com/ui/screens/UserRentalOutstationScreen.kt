package Sawari.com.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Commute
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import Sawari.com.model.BijnorLocation
import Sawari.com.model.RentalOutstationBooking
import Sawari.com.model.SawariFeatureConfig
import Sawari.com.model.ServiceBookingStatus
import Sawari.com.model.TRIP_MODE_OUTSTATION
import Sawari.com.model.TRIP_MODE_RENTAL
import Sawari.com.model.VehicleType
import Sawari.com.model.calculateDynamicOutstationQuote
import Sawari.com.model.calculateHourlyRentalQuote
import Sawari.com.model.detectOutstationDestination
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
import Sawari.com.ui.theme.SawariEmerald
import Sawari.com.ui.theme.SawariEmeraldBright
import Sawari.com.ui.theme.SawariEmeraldSurface
import Sawari.com.ui.theme.TextPrimary
import Sawari.com.ui.theme.TextSecondary
import Sawari.com.ui.theme.sawariTextFieldColors
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserRentalOutstationScreen(
    currentPickup: BijnorLocation,
    featureConfig: SawariFeatureConfig,
    myBookings: List<RentalOutstationBooking>,
    isBusy: Boolean,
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
    BackHandler { onBack() }
    val context = LocalContext.current
    val strings = LocalSawariStrings.current
    val isHindi = strings.language == SawariLanguage.HINDI
    val dateFmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }
    val timeOnlyFmt = remember { SimpleDateFormat("hh:mm a", Locale.getDefault()) }

    val rentalPackages = featureConfig.activeRentalPackages
    val outstationRoutes = featureConfig.activeOutstationRoutes

    var selectedMode by remember { mutableStateOf(TRIP_MODE_RENTAL) }
    var selectedRentalIndex by remember { mutableIntStateOf(0) }
    var selectedOutstationId by remember { mutableStateOf<String?>(null) }
    var destinationDropdownExpanded by remember { mutableStateOf(false) }
    var autoSwitchedOutstationLabel by remember { mutableStateOf<String?>(null) }
    var isRoundTrip by remember { mutableStateOf(false) }
    var selectedVehicle by remember { mutableStateOf(VehicleType.AUTO) }
    var pickupAddress by remember { mutableStateOf("") }
    var dropAddress by remember { mutableStateOf("") }
    var manualOutstationDistanceKm by remember { mutableIntStateOf(60) }
    var manualDistanceText by remember { mutableStateOf("60") }

    // Schedule mode: 0 = Right Now, 1 = Scheduled Today, 2 = Scheduled Tomorrow
    val initialScheduleCal = remember {
        Calendar.getInstance().apply { add(Calendar.HOUR_OF_DAY, 1) }
    }
    var scheduleMode by remember { mutableIntStateOf(0) }
    var pickedHour by remember { mutableIntStateOf(initialScheduleCal.get(Calendar.HOUR_OF_DAY)) }
    var pickedMinute by remember { mutableIntStateOf(initialScheduleCal.get(Calendar.MINUTE)) }
    var showTimePickerDialog by remember { mutableStateOf(false) }

    var notes by remember { mutableStateOf("") }

    val allowedVehicles = remember(selectedMode) {
        if (selectedMode == TRIP_MODE_OUTSTATION) {
            listOf(VehicleType.MINI_CAB)
        } else {
            listOf(VehicleType.AUTO, VehicleType.MINI_CAB, VehicleType.E_RICKSHAW)
        }
    }
    val effectiveVehicle = if (selectedVehicle in allowedVehicles) selectedVehicle else allowedVehicles.first()

    val currentRental = rentalPackages.getOrElse(selectedRentalIndex) { rentalPackages.first() }
    val currentRentalQuote = remember(currentRental, effectiveVehicle) {
        calculateHourlyRentalQuote(currentRental, effectiveVehicle)
    }

    val currentRoute = outstationRoutes.firstOrNull { it.id == selectedOutstationId }
    val dynamicOutstationQuote = remember(
        currentRoute,
        dropAddress,
        manualOutstationDistanceKm,
        outstationRoutes,
        effectiveVehicle,
        isRoundTrip
    ) {
        calculateDynamicOutstationQuote(
            selectedRoute = currentRoute,
            manualDropAddress = dropAddress,
            manualDistanceKm = manualOutstationDistanceKm,
            availableRoutes = outstationRoutes,
            vehicleType = effectiveVehicle,
            isRoundTrip = isRoundTrip
        )
    }

    val computedFareInr = if (selectedMode == TRIP_MODE_RENTAL) {
        currentRentalQuote.packageFareInr
    } else {
        dynamicOutstationQuote?.fareInr ?: 0L
    }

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

    val canSubmit = !isBusy &&
        pickupAddress.isNotBlank() &&
        dropAddress.isNotBlank() &&
        (selectedMode == TRIP_MODE_RENTAL || dynamicOutstationQuote != null)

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
            text = {
                TimePicker(state = timePickerState)
            },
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
                    modifier = Modifier.testTag("rental_time_picker_confirm")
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
                        .testTag("rental_outstation_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back, tint = TextPrimary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.tr("Rentals & Outstation", "रेंटल और आउटस्टेशन"),
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = strings.tr(
                            "Hourly city packages & inter-city trips from Bijnor",
                            "बिजनौर से घंटे के पैकेज और बाहर की यात्राएं"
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
                .testTag("rental_outstation_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "mode_toggle") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val isRental = selectedMode == TRIP_MODE_RENTAL
                    Surface(
                        onClick = {
                            selectedMode = TRIP_MODE_RENTAL
                            autoSwitchedOutstationLabel = null
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isRental) SawariAmberSurface else CharcoalSurface,
                        border = BorderStroke(1.5.dp, if (isRental) SawariAmber else GlassBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("mode_hourly_rental_tab")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Timer, contentDescription = null, tint = if (isRental) SawariAmberDark else TextSecondary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = strings.tr("Hourly Rental", "घंटे का रेंटल"),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isRental) SawariAmberDark else TextSecondary,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            selectedMode = TRIP_MODE_OUTSTATION
                            selectedVehicle = VehicleType.MINI_CAB
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (!isRental) SawariBlueSurface else CharcoalSurface,
                        border = BorderStroke(1.5.dp, if (!isRental) SawariBlue else GlassBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("mode_outstation_tab")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Commute, contentDescription = null, tint = if (!isRental) SawariBlue else TextSecondary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = strings.tr("Outstation", "आउटस्टेशन"),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (!isRental) SawariBlue else TextSecondary,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            item(key = "package_selection") {
                Sawari3DGlassCard(
                    highlighted = true,
                    accentColor = if (selectedMode == TRIP_MODE_RENTAL) SawariAmber else SawariBlue
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (selectedMode == TRIP_MODE_RENTAL) {
                            Text(
                                text = strings.tr("Select Vehicle (Distinct Hourly Rates)", "वाहन चुनें (अलग घंटे की दरें)"),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    VehicleType.AUTO to strings.tr("Auto", "ऑटो"),
                                    VehicleType.MINI_CAB to strings.tr("Car", "कार"),
                                    VehicleType.E_RICKSHAW to strings.tr("E-Ricksha", "ई-रिक्शा")
                                ).forEach { (vehicle, shortLabel) ->
                                    val isSelected = effectiveVehicle == vehicle
                                    val previewQuote = calculateHourlyRentalQuote(currentRental, vehicle)
                                    Surface(
                                        onClick = { selectedVehicle = vehicle },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (isSelected) SawariEmeraldSurface else ElevatedCard,
                                        border = BorderStroke(
                                            if (isSelected) 1.5.dp else 1.dp,
                                            if (isSelected) SawariEmerald else GlassBorder
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("rental_vehicle_${vehicle.name.lowercase()}")
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 10.dp, horizontal = 8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = shortLabel,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (isSelected) SawariEmeraldBright else TextPrimary,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            Text(
                                                text = "₹${previewQuote.packageFareInr}",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = if (isSelected) SawariEmeraldBright else SawariAmberDark,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            Text(
                                                text = "+₹${previewQuote.extraKmRateInr}/km",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextSecondary
                                            )
                                        }
                                    }
                                }
                            }

                            Text(
                                text = strings.tr("Choose Hourly Package", "घंटे का पैकेज चुनें"),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.ExtraBold
                            )
                            rentalPackages.forEachIndexed { idx, pkg ->
                                val selected = idx == selectedRentalIndex
                                val pkgQuote = calculateHourlyRentalQuote(pkg, effectiveVehicle)
                                Surface(
                                    onClick = { selectedRentalIndex = idx },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) SawariAmberSurface else ElevatedCard,
                                    border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) SawariAmber else GlassBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("rental_pkg_${pkg.id}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(pkg.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.ExtraBold)
                                            Text(
                                                text = strings.tr(
                                                    "Includes ${pkg.hours} hrs & ${pkg.includedKm} km • ${pkgQuote.hourlyRateSummary}",
                                                    "${pkg.hours} घंटे और ${pkg.includedKm} किमी शामिल • ${pkgQuote.hourlyRateSummary}"
                                                ),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextSecondary
                                            )
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "₹${pkgQuote.packageFareInr}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = SawariAmberDark,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = strings.tr(
                                    "Select Outstation Destination (or Type Drop Below)",
                                    "बाहरी गंतव्य चुनें (या नीचे ड्रॉप पता लिखें)"
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.ExtraBold
                            )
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

                            autoSwitchedOutstationLabel?.let { detectedCity ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = SawariBlueSurface,
                                    border = BorderStroke(1.dp, SawariBlue.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("outstation_auto_switched_banner")
                                ) {
                                    Text(
                                        text = strings.tr(
                                            "Switched to Outstation automatically because $detectedCity is outside Bijnor District limits.",
                                            "$detectedCity बिजनौर ज़िले की सीमा से बाहर है, इसलिए अपने आप आउटस्टेशन मोड चुना गया।"
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SawariBlue,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = true,
                                    onClick = { selectedVehicle = VehicleType.MINI_CAB },
                                    label = {
                                        Text(
                                            text = strings.tr("Car Only (Outstation)", "केवल कार (आउटस्टेशन)"),
                                            fontWeight = FontWeight.Bold
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = SawariEmeraldSurface,
                                        selectedLabelColor = SawariEmeraldBright
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("outstation_vehicle_${VehicleType.MINI_CAB.name.lowercase()}")
                                )
                            }

                            ExposedDropdownMenuBox(
                                expanded = destinationDropdownExpanded,
                                onExpandedChange = { destinationDropdownExpanded = !destinationDropdownExpanded },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = currentRoute?.let { "${it.destinationCity} • ${it.distanceKm} km" } ?: "",
                                    onValueChange = {},
                                    readOnly = true,
                                    placeholder = {
                                        Text(
                                            text = strings.tr(
                                                "Choose from ${outstationRoutes.size} cities (or enter manual drop below)",
                                                "${outstationRoutes.size} शहरों में से चुनें (या नीचे शहर लिखें)"
                                            ),
                                            color = TextSecondary.copy(alpha = 0.72f)
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Place,
                                            contentDescription = strings.tr("Destination city", "गंतव्य शहर"),
                                            tint = SawariBlue
                                        )
                                    },
                                    trailingIcon = {
                                        if (currentRoute != null) {
                                            IconButton(
                                                onClick = {
                                                    val clearedCity = currentRoute.destinationCity
                                                    selectedOutstationId = null
                                                    autoSwitchedOutstationLabel = null
                                                    if (dropAddress.trim().equals(clearedCity.trim(), ignoreCase = true)) {
                                                        dropAddress = ""
                                                    }
                                                },
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .testTag("outstation_clear_route_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = strings.tr("Clear selected route", "चुना गया मार्ग हटाएं"),
                                                    tint = TextSecondary
                                                )
                                            }
                                        } else {
                                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = destinationDropdownExpanded)
                                        }
                                    },
                                    singleLine = true,
                                    colors = sawariTextFieldColors(focusedBorderColor = SawariBlue),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                        .testTag("outstation_destination_dropdown")
                                )

                                ExposedDropdownMenu(
                                    expanded = destinationDropdownExpanded,
                                    onDismissRequest = { destinationDropdownExpanded = false },
                                    modifier = Modifier.background(CharcoalSurface)
                                ) {
                                    outstationRoutes.forEach { route ->
                                        val previewQuote = calculateDynamicOutstationQuote(
                                            selectedRoute = route,
                                            manualDropAddress = "",
                                            manualDistanceKm = route.distanceKm,
                                            availableRoutes = outstationRoutes,
                                            vehicleType = effectiveVehicle,
                                            isRoundTrip = isRoundTrip
                                        )
                                        val displayFare = previewQuote?.fareInr ?: route.oneWayFareInr
                                        DropdownMenuItem(
                                            text = {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = "${strings.tr("Bijnor", "बिजनौर")} → ${route.destinationCity}",
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            color = TextPrimary,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                        Text(
                                                            text = "${route.distanceKm} km • ${strings.tr("Approx.", "लगभग")} ${route.estimatedDurationLabel}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = TextSecondary
                                                        )
                                                    }
                                                    Spacer(Modifier.width(10.dp))
                                                    Text(
                                                        text = "₹$displayFare",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = SawariBlue,
                                                        fontWeight = FontWeight.ExtraBold
                                                    )
                                                }
                                            },
                                            onClick = {
                                                selectedOutstationId = route.id
                                                dropAddress = route.destinationCity
                                                selectedVehicle = VehicleType.MINI_CAB
                                                autoSwitchedOutstationLabel = null
                                                destinationDropdownExpanded = false
                                            },
                                            modifier = Modifier.testTag("outstation_route_${route.id}")
                                        )
                                    }
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = strings.tr("Pickup Location *", "पिकअप स्थान *"),
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            OutlinedTextField(
                                value = pickupAddress,
                                onValueChange = { pickupAddress = it },
                                placeholder = {
                                    Text(
                                        text = strings.tr(
                                            "e.g. Shakti Chowk, Civil Lines, Bijnor",
                                            "जैसे शक्ति चौक, सिविल लाइन्स, बिजनौर"
                                        ),
                                        color = TextSecondary.copy(alpha = 0.72f)
                                    )
                                },
                                trailingIcon = if (currentPickup.displayName.isNotBlank()) {
                                    {
                                        IconButton(
                                            onClick = { pickupAddress = currentPickup.displayName },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("rental_use_gps_pickup_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.MyLocation,
                                                contentDescription = strings.tr("Use current GPS pickup address", "वर्तमान GPS पिकअप पता उपयोग करें"),
                                                tint = SawariAmberDark
                                            )
                                        }
                                    }
                                } else null,
                                singleLine = true,
                                colors = sawariTextFieldColors(focusedBorderColor = SawariAmberDark),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("rental_pickup_input")
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (selectedMode == TRIP_MODE_OUTSTATION && currentRoute != null) {
                                    strings.tr(
                                        "Drop Location in ${currentRoute.destinationCity} *",
                                        "${currentRoute.destinationCity} में ड्रॉप स्थान *"
                                    )
                                } else {
                                    strings.tr("Drop Location *", "ड्रॉप स्थान *")
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            OutlinedTextField(
                                value = dropAddress,
                                onValueChange = { nextDrop ->
                                    dropAddress = nextDrop
                                    if (selectedMode == TRIP_MODE_RENTAL) {
                                        val match = detectOutstationDestination(nextDrop, outstationRoutes)
                                        if (match != null) {
                                            selectedMode = TRIP_MODE_OUTSTATION
                                            selectedVehicle = VehicleType.MINI_CAB
                                            selectedOutstationId = match.matchedRoute?.id
                                            autoSwitchedOutstationLabel = match.cityLabel
                                        }
                                    } else {
                                        if (nextDrop.isBlank()) {
                                            selectedOutstationId = null
                                            autoSwitchedOutstationLabel = null
                                        } else {
                                            val activeRoute = outstationRoutes.firstOrNull { it.id == selectedOutstationId }
                                            if (activeRoute != null &&
                                                !nextDrop.contains(activeRoute.destinationCity, ignoreCase = true)
                                            ) {
                                                selectedOutstationId = null
                                            }
                                        }
                                    }
                                },
                                placeholder = {
                                    Text(
                                        text = if (selectedMode == TRIP_MODE_OUTSTATION) {
                                            if (currentRoute != null) {
                                                strings.tr(
                                                    "e.g. Railway Station, Bus Stand or landmark in ${currentRoute.destinationCity}",
                                                    "जैसे ${currentRoute.destinationCity} में रेलवे स्टेशन, बस स्टैंड"
                                                )
                                            } else {
                                                strings.tr(
                                                    "e.g. Type any city or manual drop address (Nainital, Delhi, etc.)",
                                                    "जैसे कोई भी शहर या पता लिखें (नैनीताल, दिल्ली आदि)"
                                                )
                                            }
                                        } else {
                                            strings.tr(
                                                "e.g. Bijnor Railway Station or final drop area",
                                                "जैसे बिजनौर रेलवे स्टेशन या अंतिम स्थान"
                                            )
                                        },
                                        color = TextSecondary.copy(alpha = 0.72f)
                                    )
                                },
                                singleLine = true,
                                colors = sawariTextFieldColors(
                                    focusedBorderColor = if (selectedMode == TRIP_MODE_OUTSTATION) SawariBlue else SawariAmberDark
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("rental_drop_input")
                            )
                        }

                        if (selectedMode == TRIP_MODE_OUTSTATION && dynamicOutstationQuote != null) {
                            if (dynamicOutstationQuote.isCustomManualEstimate) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = strings.tr(
                                            "Estimated One-Way Distance (km) for Manual Drop",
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
                                        listOf(30, 60, 100, 150, 250).forEach { km ->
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
                                        placeholder = {
                                            Text(
                                                text = strings.tr("Enter approx. distance in km (e.g. 85)", "अनुमानित दूरी किमी में लिखें (जैसे 85)"),
                                                color = TextSecondary.copy(alpha = 0.72f)
                                            )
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
                                            text = "${strings.tr("Bijnor", "बिजनौर")} → ${dynamicOutstationQuote.destinationLabel}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val tripTypeLabel = if (isRoundTrip) strings.tr("Round Trip", "आना-जाना") else strings.tr("One-Way", "एक तरफ़ा")
                                        Text(
                                            text = "${dynamicOutstationQuote.billableDistanceKm} km • ${strings.tr("Approx.", "लगभग")} ${dynamicOutstationQuote.estimatedDurationLabel} • ₹${dynamicOutstationQuote.perKmRateInr}/km ($tripTypeLabel)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "₹${dynamicOutstationQuote.fareInr}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = SawariBlue,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }

                        Text(strings.tr("Pickup Schedule", "पिकअप समय"), style = MaterialTheme.typography.labelLarge, color = TextPrimary, fontWeight = FontWeight.Bold)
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
                                        if (modeIdx != 0) {
                                            showTimePickerDialog = true
                                        }
                                    },
                                    label = { Text(label, fontWeight = FontWeight.Bold) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = SawariAmberSurface,
                                        selectedLabelColor = SawariAmberDark
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("rental_schedule_mode_$modeIdx")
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
                                    .testTag("rental_open_time_picker_button")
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
                                            "e.g. Extra stops, luggage, or passenger count",
                                            "जैसे अतिरिक्त स्टॉप, सामान या यात्रियों की संख्या"
                                        ),
                                        color = TextSecondary.copy(alpha = 0.72f)
                                    )
                                },
                                singleLine = true,
                                colors = sawariTextFieldColors(focusedBorderColor = SawariAmberDark),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("rental_notes_input")
                            )
                        }

                        if (!canSubmit && !isBusy) {
                            Text(
                                text = strings.tr(
                                    "Enter both pickup location and drop location to confirm.",
                                    "बुकिंग पक्की करने के लिए पिकअप और ड्रॉप दोनों स्थान दर्ज करें।"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = SawariAmberDark,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Button(
                            onClick = {
                                val pkgTitle = if (selectedMode == TRIP_MODE_RENTAL) {
                                    "${currentRental.title} (${if (effectiveVehicle == VehicleType.MINI_CAB) "Car" else effectiveVehicle.displayName})"
                                } else {
                                    val quote = dynamicOutstationQuote ?: return@Button
                                    "Bijnor → ${quote.destinationLabel} (${if (isRoundTrip) "Round Trip" else "One-Way"})"
                                }
                                val destCity = if (selectedMode == TRIP_MODE_OUTSTATION) {
                                    dynamicOutstationQuote?.destinationLabel ?: return@Button
                                } else {
                                    "Bijnor Local"
                                }
                                val includedKm = if (selectedMode == TRIP_MODE_RENTAL) {
                                    currentRental.includedKm
                                } else {
                                    dynamicOutstationQuote?.billableDistanceKm ?: 60
                                }
                                onCreateBooking(
                                    selectedMode,
                                    pkgTitle,
                                    effectiveVehicle,
                                    pickupAddress,
                                    dropAddress,
                                    destCity,
                                    if (selectedMode == TRIP_MODE_RENTAL) currentRental.hours else if (isRoundTrip) 8 else 4,
                                    includedKm,
                                    scheduledMillis,
                                    computedFareInr,
                                    selectedMode == TRIP_MODE_OUTSTATION && isRoundTrip,
                                    notes
                                ) {
                                    pickupAddress = ""
                                    dropAddress = ""
                                    selectedOutstationId = null
                                    autoSwitchedOutstationLabel = null
                                    notes = ""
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
                                .testTag("rental_outstation_submit_button")
                        ) {
                            Text(
                                text = when {
                                    selectedMode == TRIP_MODE_RENTAL -> strings.tr("Confirm Rental • ₹$computedFareInr", "रेंटल पक्का करें • ₹$computedFareInr")
                                    dynamicOutstationQuote != null -> strings.tr("Confirm Outstation • ₹$computedFareInr", "आउटस्टेशन पक्का करें • ₹$computedFareInr")
                                    else -> strings.tr("Enter Pickup & Drop to Confirm", "पिकअप और ड्रॉप दर्ज करें")
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            item(key = "my_rentals_header") {
                Text(
                    text = strings.tr("My Rental & Outstation Bookings (${myBookings.size})", "मेरी रेंटल और आउटस्टेशन बुकिंग (${myBookings.size})"),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            if (myBookings.isEmpty()) {
                item(key = "my_rentals_empty") {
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
                            Icon(Icons.Rounded.Commute, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(28.dp))
                            Text(
                                strings.tr("No rental or outstation bookings yet", "अभी कोई रेंटल या आउटस्टेशन बुकिंग नहीं है"),
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                strings.tr(
                                    "Keep a dedicated Captain with you for multi-stop city errands or outstation drops.",
                                    "शहर के कामों या बाहर की यात्रा के लिए समर्पित कैप्टन बुक करें।"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            } else {
                items(myBookings, key = { it.id }) { booking ->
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
                                Text(
                                    text = booking.packageTitle,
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
                            Text("${strings.tr("Pickup", "पिकअप")}: ${booking.pickupAddress}", style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (booking.dropAddress.isNotBlank()) {
                                Text("${strings.tr("Drop", "ड्रॉप")}: ${booking.dropAddress}", style = MaterialTheme.typography.bodySmall, color = TextPrimary, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }

                            if (booking.captainName.isNotBlank()) {
                                HorizontalDivider(color = GlassBorder)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${strings.tr("Assigned Captain", "नियुक्त कैप्टन")}: ${booking.captainName}", style = MaterialTheme.typography.labelMedium, color = SawariEmeraldBright, fontWeight = FontWeight.Bold)
                                        if (booking.captainVehicle.isNotBlank()) {
                                            Text(booking.captainVehicle, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                        }
                                    }
                                    if (booking.captainPhone.isNotBlank()) {
                                        IconButton(
                                            onClick = {
                                                val dialNum = Sawari.com.model.formatIndianDialNumber(booking.captainPhone)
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
                                            "✓ Paid Online ₹${booking.onlinePaidAmount.coerceAtLeast(booking.fareInr)} (${booking.paymentMethodDisplayLabel}) • Cash payment not required",
                                            "✓ ऑनलाइन भुगतान पूर्ण ₹${booking.onlinePaidAmount.coerceAtLeast(booking.fareInr)} (${booking.paymentMethodDisplayLabel}) • नकद देने की आवश्यकता नहीं"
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
                                    onClick = { onPayRentalOnline(booking) },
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

                            if (booking.status == ServiceBookingStatus.OPEN.wireValue ||
                                (booking.status == ServiceBookingStatus.ACCEPTED.wireValue && !booking.isPaidOnline)
                            ) {
                                OutlinedButton(
                                    onClick = { onCancelBooking(booking.id) },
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
            }
        }
    }
}
