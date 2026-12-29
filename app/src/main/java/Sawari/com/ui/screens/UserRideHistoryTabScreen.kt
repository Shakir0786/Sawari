package Sawari.com.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.google.android.gms.ads.nativead.NativeAd
import Sawari.com.geo.BijnorGeoFence
import Sawari.com.model.AdMobInterfaceSettings
import Sawari.com.model.ParcelDeliveryOrder
import Sawari.com.model.RideStatus
import Sawari.com.model.SawariRide
import Sawari.com.model.ServiceBookingStatus
import Sawari.com.model.VehicleType
import Sawari.com.ui.components.Sawari3DGlassCard
import Sawari.com.ui.components.SawariAdMobBannerCard
import Sawari.com.ui.components.SawariAdMobNativeAdCard
import Sawari.com.ui.i18n.LocalSawariStrings
import Sawari.com.ui.i18n.localizedName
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
import Sawari.com.ui.theme.SawariCoralSurface
import Sawari.com.ui.theme.SawariEmerald
import Sawari.com.ui.theme.SawariEmeraldBright
import Sawari.com.ui.theme.SawariEmeraldSurface
import Sawari.com.ui.theme.SubtleDivider
import Sawari.com.ui.theme.TextPrimary
import Sawari.com.ui.theme.TextSecondary
import Sawari.com.util.generateAndShareRideReceiptPdf
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class UserHistoryCategory {
    RIDES,
    PARCELS
}

private enum class RideHistoryFilter {
    ALL,
    COMPLETED,
    CANCELLED
}

private enum class UserParcelHistoryFilter {
    ALL,
    DELIVERED,
    ACTIVE,
    CANCELLED
}

/**
 * Dedicated Ride History tab displaying all completed and cancelled rides,
 * summary KPIs, status filters, fare/wallet/promo breakdowns, and 1-tap support per ride.
 */
@Composable
fun UserRideHistoryTabScreen(
    userRides: List<SawariRide>,
    userParcels: List<ParcelDeliveryOrder> = emptyList(),
    onOpenSupport: (SawariRide) -> Unit,
    onBookNewRide: () -> Unit,
    onBookParcel: () -> Unit = {},
    adMobSettings: AdMobInterfaceSettings? = null,
    nativeAd: NativeAd? = null,
    nativeAdEnabled: Boolean = false,
    rideReceiptsEnabled: Boolean = true,
    parcelDeliveryEnabled: Boolean = true,
    onShowMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val strings = LocalSawariStrings.current
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }
    var selectedFilter by remember { mutableStateOf(RideHistoryFilter.ALL) }
    var selectedParcelFilter by remember { mutableStateOf(UserParcelHistoryFilter.ALL) }

    val historyRides = remember(userRides) {
        userRides.filter {
            it.status == RideStatus.COMPLETED.wireValue || it.status == RideStatus.CANCELLED.wireValue
        }.sortedByDescending { maxOf(it.updatedAt, it.createdAt) }
    }
    var selectedCategory by remember(parcelDeliveryEnabled) {
        mutableStateOf(
            if (parcelDeliveryEnabled && historyRides.isEmpty() && userParcels.isNotEmpty()) {
                UserHistoryCategory.PARCELS
            } else {
                UserHistoryCategory.RIDES
            }
        )
    }
    val effectiveCategory = if (parcelDeliveryEnabled) selectedCategory else UserHistoryCategory.RIDES

    val completedRides = remember(historyRides) {
        historyRides.filter { it.status == RideStatus.COMPLETED.wireValue }
    }
    val cancelledRides = remember(historyRides) {
        historyRides.filter { it.status == RideStatus.CANCELLED.wireValue }
    }
    val totalSavedInr = remember(completedRides) { completedRides.sumOf { it.discountInr } }

    val visibleRides = remember(historyRides, completedRides, cancelledRides, selectedFilter) {
        when (selectedFilter) {
            RideHistoryFilter.ALL -> historyRides
            RideHistoryFilter.COMPLETED -> completedRides
            RideHistoryFilter.CANCELLED -> cancelledRides
        }
    }

    val deliveredParcels = remember(userParcels) {
        userParcels.filter {
            it.status == ServiceBookingStatus.DELIVERED.wireValue ||
                it.status == ServiceBookingStatus.COMPLETED.wireValue
        }
    }
    val activeParcels = remember(userParcels) {
        userParcels.filter {
            it.status == ServiceBookingStatus.OPEN.wireValue ||
                it.status == ServiceBookingStatus.ACCEPTED.wireValue ||
                it.status == ServiceBookingStatus.PICKED_UP.wireValue
        }
    }
    val cancelledParcels = remember(userParcels) {
        userParcels.filter { it.status == ServiceBookingStatus.CANCELLED.wireValue }
    }
    val visibleParcels = remember(userParcels, deliveredParcels, activeParcels, cancelledParcels, selectedParcelFilter) {
        when (selectedParcelFilter) {
            UserParcelHistoryFilter.ALL -> userParcels
            UserParcelHistoryFilter.DELIVERED -> deliveredParcels
            UserParcelHistoryFilter.ACTIVE -> activeParcels
            UserParcelHistoryFilter.CANCELLED -> cancelledParcels
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .testTag("user_ride_history_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Rides | Parcels Segmented Pill Switcher (hidden completely when Parcel service is disabled by Admin)
        if (parcelDeliveryEnabled) {
        item(key = "user_history_category_tabs") {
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
                    val ridesSelected = selectedCategory == UserHistoryCategory.RIDES
                    Surface(
                        onClick = { selectedCategory = UserHistoryCategory.RIDES },
                        shape = RoundedCornerShape(12.dp),
                        color = if (ridesSelected) SawariAmber else Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("user_history_mode_rides")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DirectionsCar,
                                contentDescription = null,
                                tint = if (ridesSelected) OnAmberText else TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            val isHindi = strings.language == Sawari.com.ui.i18n.SawariLanguage.HINDI
                            Text(
                                text = if (isHindi) "राइड्स (${historyRides.size})" else "Rides (${historyRides.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (ridesSelected) OnAmberText else TextSecondary,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    val parcelsSelected = selectedCategory == UserHistoryCategory.PARCELS
                    Surface(
                        onClick = { selectedCategory = UserHistoryCategory.PARCELS },
                        shape = RoundedCornerShape(12.dp),
                        color = if (parcelsSelected) SawariEmeraldSurface else Color.Transparent,
                        border = if (parcelsSelected) BorderStroke(1.dp, SawariEmerald.copy(alpha = 0.6f)) else null,
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("user_history_mode_parcels")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalShipping,
                                contentDescription = null,
                                tint = if (parcelsSelected) SawariEmeraldBright else TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            val isHindiParcels = strings.language == Sawari.com.ui.i18n.SawariLanguage.HINDI
                            Text(
                                text = if (isHindiParcels) "पार्सल (${userParcels.size})" else "Parcels (${userParcels.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (parcelsSelected) SawariEmeraldBright else TextSecondary,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }
        }

        if (effectiveCategory == UserHistoryCategory.PARCELS) {
            item(key = "user_parcel_history_summary") {
                Sawari3DGlassCard(
                    highlighted = true,
                    accentColor = SawariEmerald,
                    modifier = Modifier.fillMaxWidth()
                ) {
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
                            Icon(
                                imageVector = Icons.Rounded.LocalShipping,
                                contentDescription = null,
                                tint = SawariEmerald,
                                modifier = Modifier.size(20.dp)
                            )
                            val isHindiParcelSummary = strings.language == Sawari.com.ui.i18n.SawariLanguage.HINDI
                            Text(
                                text = if (isHindiParcelSummary) "पार्सल डिलीवरी इतिहास" else "Parcel Delivery History",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val isHindiKpi = strings.language == Sawari.com.ui.i18n.SawariLanguage.HINDI
                            RideHistoryKpiTile(
                                label = if (isHindiKpi) "डिलीवर" else "Delivered",
                                value = "${deliveredParcels.size}",
                                accent = SawariEmerald,
                                modifier = Modifier.weight(1f)
                            )
                            RideHistoryKpiTile(
                                label = if (isHindiKpi) "सक्रिय" else "Active",
                                value = "${activeParcels.size}",
                                accent = SawariBlue,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            item(key = "user_parcel_history_filters") {
                val isHindiParcelFilter = strings.language == Sawari.com.ui.i18n.SawariLanguage.HINDI
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedParcelFilter == UserParcelHistoryFilter.ALL,
                        onClick = { selectedParcelFilter = UserParcelHistoryFilter.ALL },
                        label = { Text(if (isHindiParcelFilter) "सभी (${userParcels.size})" else "All (${userParcels.size})", fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SawariAmberSurface,
                            selectedLabelColor = SawariAmberBright
                        ),
                        modifier = Modifier.testTag("user_parcel_history_filter_all")
                    )
                    FilterChip(
                        selected = selectedParcelFilter == UserParcelHistoryFilter.DELIVERED,
                        onClick = { selectedParcelFilter = UserParcelHistoryFilter.DELIVERED },
                        label = { Text(if (isHindiParcelFilter) "डिलीवर (${deliveredParcels.size})" else "Delivered (${deliveredParcels.size})", fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SawariEmeraldSurface,
                            selectedLabelColor = SawariEmeraldBright
                        ),
                        modifier = Modifier.testTag("user_parcel_history_filter_delivered")
                    )
                    FilterChip(
                        selected = selectedParcelFilter == UserParcelHistoryFilter.ACTIVE,
                        onClick = { selectedParcelFilter = UserParcelHistoryFilter.ACTIVE },
                        label = { Text(if (isHindiParcelFilter) "सक्रिय (${activeParcels.size})" else "Active (${activeParcels.size})", fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SawariBlueSurface,
                            selectedLabelColor = SawariBlue
                        ),
                        modifier = Modifier.testTag("user_parcel_history_filter_active")
                    )
                }
            }

            if (visibleParcels.isEmpty()) {
                item(key = "user_parcel_history_empty") {
                    val isHindiParcelEmpty = strings.language == Sawari.com.ui.i18n.SawariLanguage.HINDI
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = CharcoalSurface,
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("user_parcel_history_empty_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalShipping,
                                contentDescription = null,
                                tint = SawariEmerald,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = if (isHindiParcelEmpty) "अभी कोई पार्सल डिलीवरी नहीं" else "No parcel deliveries yet",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isHindiParcelEmpty) {
                                    "बिजनौर में दस्तावेज़, दवाइयाँ, खाना या पैकेज भेजें और यहाँ हर डिलीवरी ट्रैक करें।"
                                } else {
                                    "Send documents, medicines, food or packages across Bijnor and track every delivery here."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Button(
                                onClick = onBookParcel,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SawariEmerald,
                                    contentColor = MaterialTheme.colorScheme.onSecondary
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("user_parcel_history_book_button")
                            ) {
                                Text(
                                    if (isHindiParcelEmpty) "पार्सल डिलीवरी बुक करें" else "Book Parcel Delivery",
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            } else {
                itemsIndexed(visibleParcels, key = { _, parcel -> "user_parcel_${parcel.id}" }) { _, parcel ->
                    val accent = when (parcel.status) {
                        ServiceBookingStatus.DELIVERED.wireValue,
                        ServiceBookingStatus.COMPLETED.wireValue -> SawariEmerald
                        ServiceBookingStatus.PICKED_UP.wireValue -> SawariBlue
                        ServiceBookingStatus.ACCEPTED.wireValue -> SawariEmeraldBright
                        ServiceBookingStatus.CANCELLED.wireValue -> SawariCoral
                        else -> SawariAmberDark
                    }
                    val ts = maxOf(parcel.updatedAt, parcel.createdAt)
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = CharcoalSurface,
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("user_parcel_history_item_${parcel.id}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (ts > 0L) dateFmt.format(Date(ts)) else "Parcel Delivery",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                    Text(
                                        text = "${parcel.itemCategory} • ${parcel.effectiveVehicleDisplayName} • ${parcel.effectiveWeightLabel} • ${String.format(Locale.US, "%.1f", parcel.distanceKm)} km",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = accent.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        text = "₹${parcel.fareInr} • ${parcel.status.replace('_', ' ').uppercase(Locale.getDefault())}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accent,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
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
                                        text = parcel.pickupAddress,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(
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
                                        text = parcel.dropAddress,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            HorizontalDivider(color = SubtleDivider)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val isHindiParcelItem = strings.language == Sawari.com.ui.i18n.SawariLanguage.HINDI
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isHindiParcelItem) {
                                            "प्राप्तकर्ता: ${parcel.receiverName.ifBlank { "प्राप्तकर्ता" }} (${parcel.receiverPhone})"
                                        } else {
                                            "Receiver: ${parcel.receiverName.ifBlank { "Receiver" }} (${parcel.receiverPhone})"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (parcel.captainName.isNotBlank()) {
                                        Text(
                                            text = (if (isHindiParcelItem) "कैप्टन: " else "Captain: ") +
                                                "${parcel.captainName}${if (parcel.captainVehicle.isNotBlank()) " • ${parcel.captainVehicle}" else ""}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SawariEmeraldBright
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
        // Summary Stats Card
        item(key = "ride_history_summary") {
            Sawari3DGlassCard(
                highlighted = true,
                accentColor = SawariAmber,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(SawariAmberSurface),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = SawariAmberBright,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = strings.pastRidesTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val isHindiHistoryKpi = strings.language == Sawari.com.ui.i18n.SawariLanguage.HINDI
                        RideHistoryKpiTile(
                            label = if (isHindiHistoryKpi) "पूरी सवारी" else "Completed",
                            value = "${completedRides.size}",
                            accent = SawariEmeraldBright,
                            modifier = Modifier.weight(1f)
                        )
                        RideHistoryKpiTile(
                            label = if (isHindiHistoryKpi) "प्रोमो बचत" else "Promo Saved",
                            value = "₹$totalSavedInr",
                            accent = SawariBlue,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Firebase-Gated Ride History Banner Ad below Past Rides card and above All/Completed/Cancelled tabs
        if (adMobSettings?.canShowHistoryBanner == true) {
            item(key = "user_history_admob_banner") {
                SawariAdMobBannerCard(
                    settings = adMobSettings,
                    isEnabled = true,
                    adUnitIdOverride = adMobSettings.effectiveHistoryBannerAdUnitId,
                    testTagPrefix = "user_history_admob_banner"
                )
            }
        }

        // Filter Chips Row
        item(key = "ride_history_filters") {
            val isHindiFilter = strings.language == Sawari.com.ui.i18n.SawariLanguage.HINDI
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedFilter == RideHistoryFilter.ALL,
                    onClick = { selectedFilter = RideHistoryFilter.ALL },
                    label = { Text(if (isHindiFilter) "सभी (${historyRides.size})" else "All (${historyRides.size})", fontWeight = FontWeight.Bold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SawariAmberSurface,
                        selectedLabelColor = SawariAmberBright
                    ),
                    modifier = Modifier.testTag("ride_history_filter_all")
                )
                FilterChip(
                    selected = selectedFilter == RideHistoryFilter.COMPLETED,
                    onClick = { selectedFilter = RideHistoryFilter.COMPLETED },
                    label = { Text("${strings.completedStatus} (${completedRides.size})", fontWeight = FontWeight.Bold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SawariEmeraldSurface,
                        selectedLabelColor = SawariEmeraldBright
                    ),
                    modifier = Modifier.testTag("ride_history_filter_completed")
                )
                FilterChip(
                    selected = selectedFilter == RideHistoryFilter.CANCELLED,
                    onClick = { selectedFilter = RideHistoryFilter.CANCELLED },
                    label = { Text("${strings.cancelledStatus} (${cancelledRides.size})", fontWeight = FontWeight.Bold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SawariCoralSurface,
                        selectedLabelColor = SawariCoral
                    ),
                    modifier = Modifier.testTag("ride_history_filter_cancelled")
                )
            }
        }

        if (visibleRides.isEmpty()) {
            item(key = "ride_history_empty") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CharcoalSurface,
                    border = BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ride_history_empty_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(SawariAmberSurface),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DirectionsCar,
                                contentDescription = null,
                                tint = SawariAmberBright,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Text(
                            text = strings.rideHistoryEmptyTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = strings.rideHistoryEmptyBody,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(2.dp))
                        Button(
                            onClick = onBookNewRide,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SawariAmber,
                                contentColor = OnAmberText
                            ),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 0.dp),
                            modifier = Modifier
                                .height(50.dp)
                                .testTag("ride_history_book_now_button")
                        ) {
                            Text(
                                text = strings.bookARideTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
            if (nativeAdEnabled && nativeAd != null) {
                item(key = "user_history_native_ad_empty") {
                    SawariAdMobNativeAdCard(
                        nativeAd = nativeAd,
                        isEnabled = true,
                        testTag = "user_history_native_ad"
                    )
                }
            }
        } else {
            val nativeInsertAfterIndex = if (visibleRides.size >= 2) 1 else 0
            itemsIndexed(visibleRides, key = { _, ride -> ride.id }) { index, ride ->
                val isCancelled = ride.status == RideStatus.CANCELLED.wireValue
                val statusAccent = if (isCancelled) SawariCoral else SawariEmerald
                val statusBg = if (isCancelled) SawariCoralSurface else SawariEmeraldSurface
                val cleanPickup = BijnorGeoFence.sanitizeLocationLabel(
                    ride.pickupAddress, ride.pickupLat, ride.pickupLng, true
                )
                val cleanDrop = BijnorGeoFence.sanitizeLocationLabel(
                    ride.dropAddress, ride.dropLat, ride.dropLng, false
                )
                val vehicleLabel = VehicleType.fromRaw(ride.vehicleType).localizedName(strings.language)
                val ts = maxOf(ride.updatedAt, ride.createdAt)

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = CharcoalSurface,
                    border = BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ride_history_item_${ride.id}")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Top Row: Date + Vehicle + Status/Fare
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (ts > 0L) dateFmt.format(Date(ts)) else strings.pastRidesTitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                                Text(
                                    text = "$vehicleLabel • ${String.format(Locale.US, "%.1f", ride.distanceKm)} km",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = statusBg,
                                border = BorderStroke(1.dp, statusAccent.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = if (isCancelled) strings.cancelledStatus else "₹${ride.fareInr} • ${strings.completedStatus}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = statusAccent,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        // Route Pickup -> Drop
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(SawariEmerald)
                                )
                                Text(
                                    text = cleanPickup,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(SawariCoral)
                                )
                                Text(
                                    text = cleanDrop,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Payment Breakdown Strip (for completed rides)
                        val isHindiItem = strings.language == Sawari.com.ui.i18n.SawariLanguage.HINDI
                        if (!isCancelled) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (ride.walletPaidAmount > 0L) {
                                    HistoryChipBadge(
                                        text = if (isHindiItem) "वॉलेट ₹${ride.walletPaidAmount}" else "Wallet ₹${ride.walletPaidAmount}",
                                        color = SawariEmerald
                                    )
                                }
                                if (ride.discountInr > 0L) {
                                    HistoryChipBadge(
                                        text = if (isHindiItem) "प्रोमो -₹${ride.discountInr}" else "Promo -₹${ride.discountInr}",
                                        color = SawariAmberDark
                                    )
                                }
                                if (ride.tipInr > 0L) {
                                    HistoryChipBadge(
                                        text = if (isHindiItem) "टिप ₹${ride.tipInr}" else "Tip ₹${ride.tipInr}",
                                        color = SawariBlue
                                    )
                                }
                                val cashPaid = ride.effectiveCashToPayInr
                                if (cashPaid > 0L) {
                                    HistoryChipBadge(
                                        text = if (isHindiItem) "नकद ₹$cashPaid" else "Cash ₹$cashPaid",
                                        color = TextSecondary
                                    )
                                }
                            }
                        } else if (ride.cancellationReason.isNotBlank()) {
                            Text(
                                text = (if (isHindiItem) "कारण: " else "Reason: ") + ride.cancellationReason,
                                style = MaterialTheme.typography.labelSmall,
                                color = SawariCoral
                            )
                        }

                        HorizontalDivider(color = GlassBorder)

                        // Bottom Row: Captain Details + Rating + Support Button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isHindiItem) {
                                        "कैप्टन: ${ride.captainName.ifBlank { "असाइन नहीं" }}"
                                    } else {
                                        "Captain: ${ride.captainName.ifBlank { "Unassigned" }}"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (ride.captainVehicleNumber.isNotBlank()) {
                                        Text(
                                            text = ride.captainVehicleNumber,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                    }
                                    if (ride.rating > 0L) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Rounded.Star,
                                                contentDescription = "Rating",
                                                tint = SawariAmber,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = "${ride.rating}/5",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = SawariAmberDark,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (!isCancelled && rideReceiptsEnabled) {
                                    OutlinedButton(
                                        onClick = {
                                            generateAndShareRideReceiptPdf(
                                                context = context,
                                                ride = ride,
                                                onResultMessage = onShowMessage
                                            )
                                        },
                                        border = BorderStroke(1.dp, SawariBlue.copy(alpha = 0.65f)),
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("history_receipt_${ride.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ReceiptLong,
                                            contentDescription = "Share Ride Receipt PDF",
                                            tint = SawariBlue,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = if (strings.language == Sawari.com.ui.i18n.SawariLanguage.HINDI) "रसीद" else "Receipt",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = SawariBlue,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                OutlinedButton(
                                    onClick = { onOpenSupport(ride) },
                                    border = BorderStroke(1.dp, SawariCoral.copy(alpha = 0.65f)),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("ride_history_support_${ride.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ReportProblem,
                                        contentDescription = null,
                                        tint = SawariCoral,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = strings.reportIssue,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = SawariCoral,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                if (nativeAdEnabled && nativeAd != null && index == nativeInsertAfterIndex) {
                    Spacer(Modifier.height(12.dp))
                    SawariAdMobNativeAdCard(
                        nativeAd = nativeAd,
                        isEnabled = true,
                        testTag = "user_history_native_ad"
                    )
                }
            }
        }
        }

        item(key = "ride_history_bottom_spacer") {
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun RideHistoryKpiTile(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ElevatedCard,
        border = BorderStroke(1.dp, GlassBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = accent,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun HistoryChipBadge(
    text: String,
    color: androidx.compose.ui.graphics.Color
) {
    Surface(
        shape = CircleShape,
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
