package Sawari.com.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import Sawari.com.geo.BijnorGeoFence
import Sawari.com.geo.GeoPoint
import Sawari.com.model.BijnorLocation
import Sawari.com.model.BookingCategory
import Sawari.com.model.FareSettings
import Sawari.com.model.ScheduledRideBooking
import Sawari.com.model.ServiceBookingStatus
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
import Sawari.com.ui.theme.TextPrimary
import Sawari.com.ui.theme.TextSecondary
import Sawari.com.ui.theme.sawariTextFieldColors
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val scheduledBijnorPresets = listOf(
    "Bijnor Railway Station",
    "Roadways Bus Stand",
    "Shakti Chowk, Civil Lines",
    "District Hospital Bijnor",
    "Collectorate Bijnor",
    "Bijnor Sugar Mill"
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

@Composable
fun UserScheduledRideScreen(
    currentPickup: BijnorLocation,
    fareSettings: FareSettings,
    myScheduledRides: List<ScheduledRideBooking>,
    isBusy: Boolean,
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
    BackHandler { onBack() }
    val context = LocalContext.current
    val strings = LocalSawariStrings.current
    val isHindi = strings.language == SawariLanguage.HINDI
    val dateFmt = remember { SimpleDateFormat("EEE, dd MMM • hh:mm a", Locale.getDefault()) }

    var pickupAddress by remember(currentPickup.displayName) {
        mutableStateOf(currentPickup.displayName.ifBlank { "Civil Lines, Bijnor" })
    }
    var dropAddress by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(BookingCategory.AUTO_FULL) }
    var selectedDayOffset by remember { mutableIntStateOf(1) } // 0 = Today, 1 = Tomorrow, 2 = +2 Days
    var selectedHourOfDay by remember { mutableIntStateOf(8) }
    var notes by remember { mutableStateOf("") }

    val selectableCategories = remember {
        listOf(
            BookingCategory.BIKE_TAXI,
            BookingCategory.E_RICKSHAW_FULL,
            BookingCategory.AUTO_FULL,
            BookingCategory.CAR_TAXI
        )
    }

    val scheduledMillis = remember(selectedDayOffset, selectedHourOfDay) {
        Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, selectedDayOffset)
            set(Calendar.HOUR_OF_DAY, selectedHourOfDay)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            // If chosen slot for Today is already in the past, push safely to +1 hour from now
            if (timeInMillis <= System.currentTimeMillis() + 10 * 60_000L) {
                timeInMillis = System.currentTimeMillis() + 60 * 60_000L
            }
        }.timeInMillis
    }

    val estimatedFareInr = remember(selectedCategory, fareSettings) {
        val slab = fareSettings.slabFor(selectedCategory)
        (slab.slab1BaseFareInr + slab.slab2RatePerKmInr * 3.0).toLong().coerceAtLeast(30L)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Top Header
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
                        .testTag("scheduled_ride_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = strings.back,
                        tint = TextPrimary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.tr("Schedule a Ride", "राइड शेड्यूल करें"),
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = strings.tr(
                            "Pre-book early morning trains, bus & hospital rides",
                            "सुबह की ट्रेन, बस और अस्पताल के लिए पहले से राइड बुक करें"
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = SawariAmberDark)
                            Text(
                                text = strings.tr("Trip Details", "यात्रा विवरण"),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        OutlinedTextField(
                            value = pickupAddress,
                            onValueChange = { pickupAddress = it },
                            label = { Text(strings.tr("Pickup Location", "पिकअप स्थान")) },
                            singleLine = true,
                            colors = sawariTextFieldColors(focusedBorderColor = SawariAmberDark),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("scheduled_pickup_input")
                        )

                        OutlinedTextField(
                            value = dropAddress,
                            onValueChange = { dropAddress = it },
                            label = { Text(strings.tr("Drop Location (e.g. Railway Station)", "ड्रॉप स्थान (जैसे रेलवे स्टेशन)")) },
                            singleLine = true,
                            colors = sawariTextFieldColors(focusedBorderColor = SawariAmberDark),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("scheduled_drop_input")
                        )

                        // Quick Bijnor Drop Presets
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            scheduledBijnorPresets.forEach { preset ->
                                FilterChip(
                                    selected = dropAddress.equals(preset, ignoreCase = true),
                                    onClick = { dropAddress = preset },
                                    label = { Text(preset, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = SawariAmberSurface,
                                        selectedLabelColor = SawariAmberDark
                                    )
                                )
                            }
                        }

                        Text(
                            text = strings.tr("Select Vehicle", "वाहन चुनें"),
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            selectableCategories.forEach { category ->
                                FilterChip(
                                    selected = selectedCategory == category,
                                    onClick = { selectedCategory = category },
                                    label = { Text(category.localizedName(strings.language), fontWeight = FontWeight.Bold) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = SawariEmeraldSurface,
                                        selectedLabelColor = SawariEmeraldBright
                                    ),
                                    modifier = Modifier.testTag("scheduled_vehicle_${category.name}")
                                )
                            }
                        }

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

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            scheduledTimeSlots.forEach { (label, hour) ->
                                FilterChip(
                                    selected = selectedHourOfDay == hour,
                                    onClick = { selectedHourOfDay = hour },
                                    label = { Text(label, fontWeight = FontWeight.SemiBold) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = SawariAmberSurface,
                                        selectedLabelColor = SawariAmberDark
                                    )
                                )
                            }
                        }

                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text(strings.tr("Notes (Optional: luggage, train time)", "नोट्स (वैकल्पिक: सामान, ट्रेन का समय)")) },
                            singleLine = true,
                            colors = sawariTextFieldColors(focusedBorderColor = SawariAmberDark),
                            modifier = Modifier.fillMaxWidth()
                        )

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
                                        text = strings.tr("Pay directly on ride completion", "राइड पूरी होने पर सीधे भुगतान करें"),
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
                                val resolvedPickup = BijnorGeoFence.resolveKnownLocationPoint(pickupAddress)
                                    ?: GeoPoint(currentPickup.lat, currentPickup.lng)
                                val resolvedDrop = BijnorGeoFence.resolveKnownLocationPoint(dropAddress)
                                    ?: GeoPoint(resolvedPickup.latitude + 0.012, resolvedPickup.longitude + 0.012)
                                onCreateScheduledRide(
                                    selectedCategory,
                                    pickupAddress,
                                    resolvedPickup.latitude,
                                    resolvedPickup.longitude,
                                    dropAddress,
                                    resolvedDrop.latitude,
                                    resolvedDrop.longitude,
                                    scheduledMillis,
                                    estimatedFareInr,
                                    notes
                                ) {
                                    dropAddress = ""
                                    notes = ""
                                }
                            },
                            enabled = !isBusy && pickupAddress.isNotBlank() && dropAddress.isNotBlank(),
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
                            Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = strings.tr("Confirm Scheduled Ride", "शेड्यूल राइड पक्की करें"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            item(key = "my_scheduled_header") {
                Text(
                    text = strings.tr("My Scheduled Rides (${myScheduledRides.size})", "मेरी शेड्यूल की गई राइड्स (${myScheduledRides.size})"),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            if (myScheduledRides.isEmpty()) {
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
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.DirectionsCar, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(28.dp))
                            Text(
                                strings.tr("No scheduled rides yet", "अभी कोई शेड्यूल राइड नहीं है"),
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                strings.tr(
                                    "Book ahead for guaranteed Captain pickup at your chosen time.",
                                    "अपनी चुनी हुई टाइमिंग पर सुनिश्चित कैप्टन पिकअप के लिए पहले से बुक करें।"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            } else {
                items(myScheduledRides, key = { it.id }) { booking ->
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
                                    fontWeight = FontWeight.ExtraBold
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
                                            onClick = {
                                                val dialNum = Sawari.com.model.formatIndianDialNumber(booking.assignedCaptainPhone)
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
                                            "✓ Paid Online ₹${booking.onlinePaidAmount.coerceAtLeast(booking.estimatedFareInr)} (${booking.paymentMethodDisplayLabel}) • Do not pay cash",
                                            "✓ ऑनलाइन भुगतान पूर्ण ₹${booking.onlinePaidAmount.coerceAtLeast(booking.estimatedFareInr)} (${booking.paymentMethodDisplayLabel}) • नकद न दें"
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
                                    onClick = { onPayScheduledOnline(booking) },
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

                            if (booking.status == ServiceBookingStatus.SCHEDULED.wireValue ||
                                (booking.status == ServiceBookingStatus.ACCEPTED.wireValue && !booking.isPaidOnline)
                            ) {
                                OutlinedButton(
                                    onClick = { onCancelScheduledRide(booking.id) },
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
            }
        }
    }
}
