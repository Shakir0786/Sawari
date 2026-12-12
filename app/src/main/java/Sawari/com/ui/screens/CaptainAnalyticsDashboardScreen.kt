package Sawari.com.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import Sawari.com.geo.BijnorGeoFence
import Sawari.com.model.AnalyticsPeriod
import Sawari.com.model.CaptainPerformanceSnapshot
import Sawari.com.model.RideStatus
import Sawari.com.model.SawariCaptain
import Sawari.com.model.SawariRide
import Sawari.com.model.computeCaptainPerformanceMetrics
import Sawari.com.model.filterCaptainRidesLastThreeDays
import Sawari.com.ui.components.Sawari3DGlassCard
import Sawari.com.ui.i18n.LocalSawariStrings
import Sawari.com.ui.theme.CharcoalSurface
import Sawari.com.ui.theme.ElevatedCard
import Sawari.com.ui.theme.GlassBorder
import Sawari.com.ui.theme.ObsidianBg
import Sawari.com.ui.theme.SawariAmber
import Sawari.com.ui.theme.SawariAmberDark
import Sawari.com.ui.theme.SawariAmberSurface
import Sawari.com.ui.theme.SawariBlue
import Sawari.com.ui.theme.SawariCoral
import Sawari.com.ui.theme.SawariEmerald
import Sawari.com.ui.theme.SawariEmeraldSurface
import Sawari.com.ui.theme.TextPrimary
import Sawari.com.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CaptainAnalyticsDashboardScreen(
    captain: SawariCaptain,
    captainRides: List<SawariRide>,
    onReportRideIssue: (SawariRide) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalSawariStrings.current
    var selectedPeriod by remember { mutableStateOf(AnalyticsPeriod.DAILY) }

    val metricsByPeriod = remember(captainRides) {
        computeCaptainPerformanceMetrics(captainRides)
    }
    val currentMetrics = metricsByPeriod[selectedPeriod] ?: CaptainPerformanceSnapshot(
        period = selectedPeriod,
        completedRides = 0,
        ridesTarget = selectedPeriod.ridesTarget,
        totalEarningsInr = 0L,
        earningsTargetInr = selectedPeriod.earningsTargetInr,
        tipsInr = 0L,
        totalDistanceKm = 0.0
    )
    val lastThreeDaysRides = remember(captainRides) {
        filterCaptainRidesLastThreeDays(captainRides)
    }
    val dateFormatter = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // High-Contrast Header
        Surface(color = CharcoalSurface, border = BorderStroke(1.dp, GlassBorder)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("captain_analytics_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back, tint = TextPrimary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.analyticsTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${captain.name.ifBlank { "Captain" }} • ${captain.vehicleNumber.ifBlank { captain.vehicleType }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(6.dp))
                Surface(
                    shape = CircleShape,
                    color = if (captain.onlineActive) SawariEmeraldSurface else ElevatedCard,
                    border = BorderStroke(1.dp, if (captain.onlineActive) SawariEmerald else GlassBorder)
                ) {
                    Text(
                        text = if (captain.onlineActive) strings.captainOnDuty else strings.captainOffline,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (captain.onlineActive) SawariEmerald else TextSecondary,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                    )
                }
                Spacer(Modifier.width(8.dp))
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Compact Single-Line Period Selector Tabs (Daily / Weekly / Monthly / All-Time)
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CharcoalSurface,
                    border = BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val periodOptions = listOf(
                            AnalyticsPeriod.DAILY to strings.periodDaily,
                            AnalyticsPeriod.WEEKLY to strings.periodWeekly,
                            AnalyticsPeriod.MONTHLY to strings.periodMonthly,
                            AnalyticsPeriod.ALL_TIME to strings.periodAllTime
                        )
                        periodOptions.forEach { (period, label) ->
                            val isSelected = selectedPeriod == period
                            Surface(
                                onClick = { selectedPeriod = period },
                                shape = RoundedCornerShape(9.dp),
                                color = if (isSelected) SawariEmerald else Color.Transparent,
                                border = if (isSelected) BorderStroke(1.dp, SawariEmerald) else null,
                                modifier = Modifier
                                    .height(38.dp)
                                    .testTag("analytics_period_${period.name.lowercase()}")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 11.sp,
                                        color = if (isSelected) MaterialTheme.colorScheme.onSecondary else TextSecondary,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Dual Circular Progress Gauges: Rides vs Earnings
            item {
                Sawari3DGlassCard(highlighted = true, accentColor = SawariEmerald) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = strings.ridesVsEarningsTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularMetricGauge(
                                title = strings.ridesGaugeLabel,
                                valueText = "${currentMetrics.completedRides}",
                                subtitle = "Target ${currentMetrics.ridesTarget}",
                                progress = currentMetrics.ridesProgress,
                                activeColor = SawariBlue,
                                trackColor = SawariBlue.copy(alpha = 0.16f),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("analytics_rides_gauge")
                            )
                            Spacer(Modifier.width(12.dp))
                            CircularMetricGauge(
                                title = strings.earningsGaugeLabel,
                                valueText = "₹${currentMetrics.totalEarningsInr}",
                                subtitle = "Target ₹${currentMetrics.earningsTargetInr}",
                                progress = currentMetrics.earningsProgress,
                                activeColor = SawariEmerald,
                                trackColor = SawariEmerald.copy(alpha = 0.16f),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("analytics_earnings_gauge")
                            )
                        }

                        // Compact KPI Row (Avg / Ride, Tips Earned, Total Distance)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AnalyticsKpiTile(
                                icon = Icons.Rounded.AccountBalanceWallet,
                                label = strings.avgPerRideLabel,
                                value = "₹${currentMetrics.avgEarningPerRideInr}",
                                tint = SawariEmerald,
                                modifier = Modifier.weight(1f)
                            )
                            AnalyticsKpiTile(
                                icon = Icons.Rounded.VolunteerActivism,
                                label = strings.tipsIncludedLabel,
                                value = "₹${currentMetrics.tipsInr}",
                                tint = SawariAmberDark,
                                modifier = Modifier.weight(1f)
                            )
                            AnalyticsKpiTile(
                                icon = Icons.Rounded.Route,
                                label = strings.totalDistanceLabel,
                                value = "${"%.1f".format(currentMetrics.totalDistanceKm)} km",
                                tint = SawariBlue,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 3. Period Snapshot Strip (Quick comparison across all 4 windows)
            item {
                Sawari3DGlassCard {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val rows = listOf(
                            strings.periodDaily to metricsByPeriod[AnalyticsPeriod.DAILY],
                            strings.periodWeekly to metricsByPeriod[AnalyticsPeriod.WEEKLY],
                            strings.periodMonthly to metricsByPeriod[AnalyticsPeriod.MONTHLY],
                            strings.periodAllTime to metricsByPeriod[AnalyticsPeriod.ALL_TIME]
                        )
                        rows.forEach { (periodName, snap) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = periodName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${snap?.completedRides ?: 0} ${strings.ridesGaugeLabel}  •  ₹${snap?.totalEarningsInr ?: 0L}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SawariEmerald,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }

            // 4. Ride History (Strictly Last 3 Days)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = SawariAmberDark,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = strings.rideHistoryLast3DaysTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SawariAmberSurface,
                        border = BorderStroke(1.dp, SawariAmber)
                    ) {
                        Text(
                            text = "${lastThreeDaysRides.size} rides",
                            style = MaterialTheme.typography.labelSmall,
                            color = SawariAmberDark,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (lastThreeDaysRides.isEmpty()) {
                item {
                    Sawari3DGlassCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DirectionsCar,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = strings.rideHistoryLast3DaysEmpty,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(lastThreeDaysRides, key = { it.id }) { ride ->
                    val ts = if (ride.updatedAt > 0L) ride.updatedAt else ride.createdAt
                    val formattedTime = if (ts > 0L) dateFormatter.format(Date(ts)) else ""
                    val cleanPickup = BijnorGeoFence.sanitizeLocationLabel(
                        ride.pickupAddress, ride.pickupLat, ride.pickupLng, isPickup = true
                    )
                    val cleanDrop = BijnorGeoFence.sanitizeLocationLabel(
                        ride.dropAddress, ride.dropLat, ride.dropLng, isPickup = false
                    )
                    val isCompleted = ride.status.equals(RideStatus.COMPLETED.wireValue, ignoreCase = true)

                    Sawari3DGlassCard(
                        highlighted = isCompleted,
                        accentColor = if (isCompleted) SawariEmerald else SawariCoral
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = formattedTime.ifBlank { ride.status.uppercase() },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextSecondary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isCompleted) SawariEmeraldSurface else SawariCoral.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = if (isCompleted) "₹${ride.effectiveCaptainTotalWithTipInr}" else ride.status.uppercase(),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isCompleted) SawariEmerald else SawariCoral,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            Text(
                                text = "$cleanPickup -> $cleanDrop",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${"%.1f".format(ride.distanceKm)} km • ${ride.passengerName.ifBlank { "Passenger" }}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                    if (ride.tipInr > 0L) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = SawariAmberSurface
                                        ) {
                                            Text(
                                                text = "+₹${ride.tipInr} Tip",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = SawariAmberDark,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    if (ride.rating > 0L) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                Icons.Rounded.Star,
                                                contentDescription = null,
                                                tint = SawariAmber,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "${ride.rating}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextPrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                TextButton(
                                    onClick = { onReportRideIssue(ride) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.ReportProblem,
                                        contentDescription = strings.reportIssue,
                                        tint = SawariCoral,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = strings.reportIssue,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SawariCoral,
                                        fontWeight = FontWeight.Bold
                                    )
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
private fun CircularMetricGauge(
    title: String,
    valueText: String,
    subtitle: String,
    progress: Float,
    activeColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier
) {
    val animatedSweep by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f) * 360f,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "circular_gauge_sweep"
    )
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier.size(126.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokePx = 12.dp.toPx()
                val inset = strokePx / 2f
                val arcSize = Size(size.width - strokePx, size.height - strokePx)
                drawArc(
                    color = trackColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
                drawArc(
                    color = activeColor,
                    startAngle = -90f,
                    sweepAngle = animatedSweep.coerceAtLeast(if (progress > 0f) 10f else 0f),
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
                Text(
                    text = "${(progress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = activeColor,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = TextPrimary,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
    }
}

@Composable
private fun AnalyticsKpiTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ElevatedCard,
        border = BorderStroke(1.dp, GlassBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(shape = CircleShape, color = tint.copy(alpha = 0.14f)) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.padding(6.dp).size(16.dp)
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
