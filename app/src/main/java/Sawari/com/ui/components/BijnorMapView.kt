package Sawari.com.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import Sawari.com.geo.BijnorGeoFence
import Sawari.com.geo.CameraPosition
import Sawari.com.geo.GeoPoint
import Sawari.com.geo.MapTileCache
import Sawari.com.geo.MercatorMapProjection
import Sawari.com.model.ActiveCaptain
import Sawari.com.model.VehicleType
import Sawari.com.ui.theme.CharcoalSurface
import Sawari.com.ui.theme.GlassBorder
import Sawari.com.ui.theme.MapCanvasLight
import Sawari.com.ui.theme.SawariAmber
import Sawari.com.ui.theme.SawariEmerald
import Sawari.com.ui.theme.TextPrimary
import Sawari.com.ui.theme.TextSecondary
import Sawari.com.viewmodel.PinSelectionMode
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log2
import kotlin.math.pow

@Composable
fun BijnorDistrictMapView(
    pickupLatLng: GeoPoint?,
    dropLatLng: GeoPoint?,
    routePoints: List<GeoPoint> = emptyList(),
    onlineCaptains: List<ActiveCaptain>,
    isSatellite: Boolean,
    pinMode: PinSelectionMode,
    interactivePins: Boolean,
    onToggleSatellite: () -> Unit,
    onPinMoved: (GeoPoint, PinSelectionMode) -> Unit,
    onRequestGpsCenter: () -> Unit,
    modifier: Modifier = Modifier,
    controlsTopPadding: Dp = 0.dp,
    activeCaptainId: String? = null,
    activeCaptainLocation: GeoPoint? = null,
    activeCaptainVehicleType: String? = null,
    activeCaptainLabel: String = "",
    activeCaptainBearingDeg: Double? = null,
    approachingRoutePoints: List<GeoPoint> = emptyList(),
    cameraFocusTarget: GeoPoint? = null,
    cameraFocusZoom: Double = MercatorMapProjection.DETAIL_PIN_ZOOM,
    cameraFocusSeq: Int = 0,
    showDistrictBanner: Boolean = true,
    showDefaultMapControls: Boolean = true,
    showTileAttribution: Boolean = true,
    showPickupHereBadge: Boolean = false,
    showPickupGeofenceCircle: Boolean = false,
    useRedDestinationPinForPickup: Boolean = false,
    useRedDestinationPinForDrop: Boolean = false,
    dropBadgeLabel: String? = null,
    dashedRoute: Boolean = false,
    routeZeroMinTag: String? = null,
    onCenterPinConfirmed: ((GeoPoint, PinSelectionMode) -> Unit)? = null,
    centerPinTooltipText: String? = null,
    centerPinConfirmLabel: String? = null,
    stopLatLng: GeoPoint? = null,
    pickupPillText: String? = null,
    dropPillText: String? = null,
    onEditPickupPillClick: (() -> Unit)? = null,
    onEditDropPillClick: (() -> Unit)? = null,
    tapToPinEnabled: Boolean = false,
    showCompactZoomControls: Boolean = false,
    showCenterPinConfirmBar: Boolean = true,
    allowOutsideBijnorBounds: Boolean = false
) {
    val density = LocalDensity.current
    val tileSizePx = remember(density.density) {
        MercatorMapProjection.BASE_TILE_DP * density.density
    }

    val currentPinMode by rememberUpdatedState(pinMode)
    val currentInteractive by rememberUpdatedState(interactivePins)
    val currentTapToPinEnabled by rememberUpdatedState(tapToPinEnabled)
    val currentAllowOutsideBijnor by rememberUpdatedState(allowOutsideBijnorBounds)
    val currentOnPinMoved by rememberUpdatedState(onPinMoved)
    val currentOnCenterPinConfirmed by rememberUpdatedState(onCenterPinConfirmed)

    val tileVersion by MapTileCache.tileVersion.collectAsStateWithLifecycle()

    var viewportSize by remember { mutableStateOf(IntSize.Zero) }
    val currentViewportSize by rememberUpdatedState(viewportSize)
    var recenterSeq by remember { mutableIntStateOf(0) }
    var fitRouteSeq by remember { mutableIntStateOf(0) }
    var lastHandledFitRouteSeq by remember { mutableIntStateOf(0) }
    var lastHandledFocusSeq by remember { mutableIntStateOf(0) }
    var suppressNextAutoFit by remember { mutableStateOf(false) }
    var lastFittedPairKey by remember { mutableStateOf("") }
    var hasUserPannedOrZoomed by remember { mutableStateOf(false) }
    var isMapInteracting by remember { mutableStateOf(false) }
    var userCameraGeneration by remember { mutableIntStateOf(0) }
    var prevInteractivePins by remember { mutableStateOf(interactivePins) }

    LaunchedEffect(interactivePins) {
        if (prevInteractivePins && !interactivePins) {
            hasUserPannedOrZoomed = false
            suppressNextAutoFit = false
            fitRouteSeq += 1
        }
        prevInteractivePins = interactivePins
    }

    LaunchedEffect(activeCaptainId) {
        if (!activeCaptainId.isNullOrBlank()) {
            hasUserPannedOrZoomed = false
            lastFittedPairKey = ""
        }
    }

    // Smooth double-precision interpolation & movement bearing for live approaching Captain
    var animStartCaptain by remember { mutableStateOf(activeCaptainLocation) }
    var animTargetCaptain by remember { mutableStateOf(activeCaptainLocation) }
    val captainMoveProgress = remember { Animatable(1f) }
    var liveMovementBearing by remember { mutableStateOf<Double?>(null) }

    LaunchedEffect(activeCaptainLocation) {
        val next = activeCaptainLocation
        if (next == null) {
            animStartCaptain = null
            animTargetCaptain = null
            liveMovementBearing = null
            captainMoveProgress.snapTo(1f)
            return@LaunchedEffect
        }
        val prevEnd = animTargetCaptain
        val prevStart = animStartCaptain
        if (prevEnd == null || prevStart == null) {
            animStartCaptain = next
            animTargetCaptain = next
            captainMoveProgress.snapTo(1f)
        } else if (prevEnd.latitude != next.latitude || prevEnd.longitude != next.longitude) {
            val t = captainMoveProgress.value.toDouble().coerceIn(0.0, 1.0)
            val curLat = prevStart.latitude + (prevEnd.latitude - prevStart.latitude) * t
            val curLng = prevStart.longitude + (prevEnd.longitude - prevStart.longitude) * t
            val movedMeters = BijnorGeoFence.calculateStraightDistanceMeters(curLat, curLng, next.latitude, next.longitude)
            if (movedMeters >= 2.0) {
                liveMovementBearing = BijnorGeoFence.calculateBearingDegrees(curLat, curLng, next.latitude, next.longitude)
            }
            if (movedMeters > 1500.0) {
                // Large jump (initial sync / teleport): snap immediately
                animStartCaptain = next
                animTargetCaptain = next
                captainMoveProgress.snapTo(1f)
            } else {
                animStartCaptain = GeoPoint(curLat, curLng)
                animTargetCaptain = next
                captainMoveProgress.snapTo(0f)
                captainMoveProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    val animatedCaptainPoint = remember(animStartCaptain, animTargetCaptain, captainMoveProgress.value, activeCaptainLocation) {
        val start = animStartCaptain
        val end = animTargetCaptain ?: activeCaptainLocation
        if (start != null && end != null) {
            val t = captainMoveProgress.value.toDouble().coerceIn(0.0, 1.0)
            GeoPoint(
                latitude = start.latitude + (end.latitude - start.latitude) * t,
                longitude = start.longitude + (end.longitude - start.longitude) * t
            )
        } else {
            activeCaptainLocation
        }
    }

    val radarTransition = rememberInfiniteTransition(label = "captain_live_radar")
    val radarPulse by radarTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "captain_radar_pulse"
    )

    var camera by remember {
        mutableStateOf(
            CameraPosition(
                centerLat = cameraFocusTarget?.latitude ?: pickupLatLng?.latitude ?: BijnorGeoFence.DISTRICT_CENTER.latitude,
                centerLng = cameraFocusTarget?.longitude ?: pickupLatLng?.longitude ?: BijnorGeoFence.DISTRICT_CENTER.longitude,
                zoom = when {
                    cameraFocusTarget != null -> cameraFocusZoom.coerceIn(MercatorMapProjection.MIN_ZOOM, MercatorMapProjection.MAX_ZOOM)
                    pickupLatLng != null -> 14.2
                    else -> MercatorMapProjection.DEFAULT_ZOOM
                }
            )
        )
    }
    val currentCamera by rememberUpdatedState(camera)

    // Immediate zoom/focus to GPS, typed village/area, or selected search place
    LaunchedEffect(cameraFocusSeq, cameraFocusTarget, cameraFocusZoom) {
        if (cameraFocusSeq > 0 && cameraFocusSeq != lastHandledFocusSeq && cameraFocusTarget != null) {
            lastHandledFocusSeq = cameraFocusSeq
            val clamped = if (allowOutsideBijnorBounds) {
                MercatorMapProjection.clampToIndiaBounds(
                    cameraFocusTarget.latitude,
                    cameraFocusTarget.longitude
                )
            } else {
                MercatorMapProjection.clampToBijnorBounds(
                    cameraFocusTarget.latitude,
                    cameraFocusTarget.longitude
                )
            }
            val minZ = if (allowOutsideBijnorBounds) MercatorMapProjection.OUTSTATION_MIN_ZOOM else MercatorMapProjection.MIN_ZOOM
            camera = CameraPosition(
                centerLat = clamped.latitude,
                centerLng = clamped.longitude,
                zoom = cameraFocusZoom.coerceIn(minZ, MercatorMapProjection.MAX_ZOOM)
            )
            // Keep crisp house/street zoom when user is interactively picking/adjusting pins
            if (interactivePins) {
                hasUserPannedOrZoomed = true
                suppressNextAutoFit = true
                if (pickupLatLng != null && dropLatLng != null) {
                    lastFittedPairKey = "${"%.4f".format(pickupLatLng.latitude)},${"%.4f".format(pickupLatLng.longitude)}|" +
                        "${"%.4f".format(dropLatLng.latitude)},${"%.4f".format(dropLatLng.longitude)}"
                }
            }
        }
    }

    // Fit camera bounds automatically on live ride tracking, Captain pickup overview, or when user explicitly taps "Route"
    LaunchedEffect(pickupLatLng, stopLatLng, dropLatLng, activeCaptainLocation, routePoints, approachingRoutePoints, viewportSize, fitRouteSeq) {
        val pickup = pickupLatLng
        val capLoc = activeCaptainLocation
        if (pickup != null && (dropLatLng != null || capLoc != null) && viewportSize.width > 0 && viewportSize.height > 0) {
            val secondLat = dropLatLng?.latitude ?: capLoc?.latitude ?: return@LaunchedEffect
            val secondLng = dropLatLng?.longitude ?: capLoc?.longitude ?: return@LaunchedEffect
            val hasApproachingRoute = approachingRoutePoints.size >= 2
            val capFrameKey = if (!interactivePins && capLoc != null && !hasUserPannedOrZoomed) {
                "${"%.2f".format(capLoc.latitude)},${"%.2f".format(capLoc.longitude)}"
            } else {
                ""
            }
            val stopKey = stopLatLng?.let { "${"%.4f".format(it.latitude)},${"%.4f".format(it.longitude)}" }.orEmpty()
            val pairKey = "${"%.4f".format(pickup.latitude)},${"%.4f".format(pickup.longitude)}|" +
                "${"%.4f".format(secondLat)},${"%.4f".format(secondLng)}|" +
                "stop=$stopKey|cap=${capLoc != null}|app=$hasApproachingRoute|$capFrameKey"
            val explicitFit = fitRouteSeq > lastHandledFitRouteSeq
            if (explicitFit) {
                lastHandledFitRouteSeq = fitRouteSeq
            }
            // While interactively picking pins, preserve the zoomed-in house/street focus unless user taps "Route"
            if (interactivePins && !explicitFit) {
                if (suppressNextAutoFit || cameraFocusSeq > 0 || hasUserPannedOrZoomed) {
                    suppressNextAutoFit = false
                    lastFittedPairKey = pairKey
                    return@LaunchedEffect
                }
            }
            if (!interactivePins && cameraFocusSeq > 0 && !explicitFit && dropLatLng == null) {
                return@LaunchedEffect
            }
            if ((pairKey != lastFittedPairKey && (!hasUserPannedOrZoomed || !interactivePins && activeCaptainLocation != null && !lastFittedPairKey.contains("cap=true"))) || explicitFit) {
                lastFittedPairKey = pairKey
                val fitPoints = buildList {
                    if (hasApproachingRoute && activeCaptainLocation != null) {
                        // Frame arriving Captain + Pickup route cleanly so the user sees the Captain coming live!
                        addAll(approachingRoutePoints)
                        add(pickupLatLng)
                        add(activeCaptainLocation)
                    } else {
                        if (routePoints.size >= 2) {
                            addAll(routePoints)
                        } else {
                            add(pickupLatLng)
                            stopLatLng?.let { add(it) }
                            dropLatLng?.let { add(it) }
                        }
                        stopLatLng?.let { add(it) }
                        activeCaptainLocation?.let { add(it) }
                    }
                }
                MercatorMapProjection.computeFitBoundsCamera(
                    points = fitPoints,
                    viewportWidthPx = viewportSize.width.toFloat(),
                    viewportHeightPx = viewportSize.height.toFloat(),
                    tileSizePx = tileSizePx,
                    paddingPx = with(density) { 68.dp.toPx() }
                )?.let { fitted ->
                    camera = fitted
                }
            }
        } else if (pickupLatLng == null || (dropLatLng == null && activeCaptainLocation == null)) {
            lastFittedPairKey = ""
        }
    }

    // Explicit GPS recenter trigger (or live Captain+Pickup frame when ride is active)
    LaunchedEffect(recenterSeq) {
        if (recenterSeq > 0) {
            hasUserPannedOrZoomed = false
            if (!interactivePins && activeCaptainLocation != null && pickupLatLng != null) {
                fitRouteSeq += 1
            } else {
                val target = pickupLatLng ?: BijnorGeoFence.DISTRICT_CENTER
                val clamped = MercatorMapProjection.clampToBijnorBounds(target.latitude, target.longitude)
                camera = CameraPosition(
                    centerLat = clamped.latitude,
                    centerLng = clamped.longitude,
                    zoom = if (pickupLatLng != null) MercatorMapProjection.DETAIL_PIN_ZOOM else MercatorMapProjection.DEFAULT_ZOOM
                )
                if (interactivePins) {
                    suppressNextAutoFit = true
                }
            }
        }
    }

    // Request visible OpenStreetMap or Esri Satellite tiles asynchronously whenever viewport/camera/style changes
    LaunchedEffect(camera, isSatellite, viewportSize) {
        if (viewportSize.width <= 0 || viewportSize.height <= 0) return@LaunchedEffect
        val tiles = MercatorMapProjection.visibleTiles(
            camera = camera,
            viewportWidthPx = viewportSize.width.toFloat(),
            viewportHeightPx = viewportSize.height.toFloat(),
            tileSizePx = tileSizePx
        )
        tiles.forEach { coord ->
            MapTileCache.requestTile(isSatellite, coord.z, coord.x, coord.y)
        }
    }

    val pinTextPaint = remember(density.density) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 12f * density.density
        }
    }
    val labelTextPaint = remember(density.density) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 10f * density.density
            color = android.graphics.Color.WHITE
        }
    }
    val labelBgPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#0F172A")
            style = Paint.Style.FILL
        }
    }
    val labelBorderPaint = remember(density.density) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#10B981")
            style = Paint.Style.STROKE
            strokeWidth = 1.25f * density.density
        }
    }

    // Rapido-style Camera Idle Listener: commits center pin coordinate once map drag/zoom settles
    LaunchedEffect(userCameraGeneration, isMapInteracting, interactivePins, pinMode) {
        if (userCameraGeneration <= 0 || isMapInteracting) return@LaunchedEffect
        if (!currentInteractive || currentPinMode == PinSelectionMode.NONE) return@LaunchedEffect
        kotlinx.coroutines.delay(380L)
        suppressNextAutoFit = true
        currentOnPinMoved(
            GeoPoint(camera.centerLat, camera.centerLng),
            currentPinMode
        )
    }

    val pinLiftFraction by animateFloatAsState(
        targetValue = if (isMapInteracting && interactivePins && pinMode != PinSelectionMode.NONE) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "rapido_center_pin_lift"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .background(MapCanvasLight)
            .onSizeChanged { viewportSize = it }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds()
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val anyPressed = event.changes.any { it.pressed }
                            if (!anyPressed) {
                                if (isMapInteracting) isMapInteracting = false
                            } else if (event.changes.any { it.position != it.previousPosition && it.previousPressed }) {
                                if (!isMapInteracting) isMapInteracting = true
                            }
                        }
                    }
                }
                .pointerInput(tileSizePx) {
                    detectTransformGestures { _, pan, zoomChange, _ ->
                        hasUserPannedOrZoomed = true
                        val minZoom = if (currentAllowOutsideBijnor) MercatorMapProjection.OUTSTATION_MIN_ZOOM else MercatorMapProjection.MIN_ZOOM
                        val nextZoom = if (zoomChange != 1f && zoomChange > 0f) {
                            (camera.zoom + log2(zoomChange.toDouble()))
                                .coerceIn(minZoom, MercatorMapProjection.MAX_ZOOM)
                        } else {
                            camera.zoom
                        }
                        val zoomedCamera = camera.copy(zoom = nextZoom)
                        camera = MercatorMapProjection.panCameraByPixels(
                            camera = zoomedCamera,
                            panDxPx = pan.x,
                            panDyPx = pan.y,
                            tileSizePx = tileSizePx,
                            unrestrictedPan = currentAllowOutsideBijnor
                        )
                        if (pan != Offset.Zero || zoomChange != 1f) {
                            userCameraGeneration += 1
                        }
                    }
                }
                .pointerInput(tileSizePx) {
                    detectTapGestures(
                        onTap = { tapOffset ->
                            val mode = currentPinMode
                            val vp = currentViewportSize
                            if ((!currentTapToPinEnabled && !currentInteractive) ||
                                mode == PinSelectionMode.NONE ||
                                vp.width <= 0 ||
                                vp.height <= 0
                            ) {
                                return@detectTapGestures
                            }
                            val cam = currentCamera
                            val tappedPoint = MercatorMapProjection.screenToLatLng(
                                screenX = tapOffset.x,
                                screenY = tapOffset.y,
                                viewportWidthPx = vp.width.toFloat(),
                                viewportHeightPx = vp.height.toFloat(),
                                camera = cam,
                                tileSizePx = tileSizePx
                            )
                            val targetPoint = if (currentAllowOutsideBijnor) {
                                MercatorMapProjection.clampToIndiaBounds(tappedPoint.latitude, tappedPoint.longitude)
                            } else if (BijnorGeoFence.isInsideBijnorBounds(tappedPoint.latitude, tappedPoint.longitude)) {
                                tappedPoint
                            } else {
                                MercatorMapProjection.clampToBijnorBounds(tappedPoint.latitude, tappedPoint.longitude)
                            }
                            hasUserPannedOrZoomed = true
                            suppressNextAutoFit = true
                            if (currentInteractive) {
                                camera = cam.copy(
                                    centerLat = targetPoint.latitude,
                                    centerLng = targetPoint.longitude
                                )
                            }
                            currentOnPinMoved(targetPoint, mode)
                        }
                    )
                }
                .testTag("bijnor_native_map_canvas")
        ) {
            // Read tileVersion inside Canvas draw scope so newly arrived tiles trigger clean redraws
            @Suppress("UNUSED_VARIABLE")
            val redrawTrigger = tileVersion

            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas

            clipRect {
            val cam = camera
            val centerWorld = MercatorMapProjection.latLngToWorldPx(
                cam.centerLat,
                cam.centerLng,
                cam.zoom,
                tileSizePx
            )
            val topLeftWorldX = centerWorld.x - w / 2.0
            val topLeftWorldY = centerWorld.y - h / 2.0

            fun toScreen(lat: Double, lng: Double): Offset {
                val wp = MercatorMapProjection.latLngToWorldPx(lat, lng, cam.zoom, tileSizePx)
                return Offset(
                    x = (wp.x - topLeftWorldX).toFloat(),
                    y = (wp.y - topLeftWorldY).toFloat()
                )
            }

            // 1. Base background + subtle fallback grid while tiles load
            drawRect(color = if (isSatellite) Color(0xFF1F2D27) else Color(0xFFE8EEF5))
            val gridColor = if (isSatellite) Color(0xFF2E4239) else Color(0xFFD5DFEA)
            val gridStep = (tileSizePx / 2.0).toFloat().coerceAtLeast(64f)
            val startGridX = (-(topLeftWorldX % gridStep)).toFloat()
            val startGridY = (-(topLeftWorldY % gridStep)).toFloat()
            var gx = startGridX
            while (gx < w) {
                drawLine(gridColor, Offset(gx, 0f), Offset(gx, h), strokeWidth = 1f)
                gx += gridStep
            }
            var gy = startGridY
            while (gy < h) {
                drawLine(gridColor, Offset(0f, gy), Offset(w, gy), strokeWidth = 1f)
                gy += gridStep
            }

            // 2. Live HD Street / Hybrid Satellite Map Tiles (up to zoom 20 with 3-level ancestor fallback)
            val tileZ = floor(cam.zoom).toInt().coerceIn(9, MercatorMapProjection.MAX_TILE_Z)
            val maxIdx = (1 shl tileZ) - 1
            val renderedTilePx = tileSizePx * 2.0.pow(cam.zoom - tileZ)
            val minTx = floor(topLeftWorldX / renderedTilePx).toInt().coerceIn(0, maxIdx)
            val maxTx = ceil((topLeftWorldX + w) / renderedTilePx).toInt().coerceIn(0, maxIdx)
            val minTy = floor(topLeftWorldY / renderedTilePx).toInt().coerceIn(0, maxIdx)
            val maxTy = ceil((topLeftWorldY + h) / renderedTilePx).toInt().coerceIn(0, maxIdx)

            for (ty in minTy..maxTy) {
                for (tx in minTx..maxTx) {
                    val dstLeft = floor(tx * renderedTilePx - topLeftWorldX).toInt()
                    val dstTop = floor(ty * renderedTilePx - topLeftWorldY).toInt()
                    val dstRight = ceil((tx + 1) * renderedTilePx - topLeftWorldX).toInt()
                    val dstBottom = ceil((ty + 1) * renderedTilePx - topLeftWorldY).toInt()
                    val dstSize = IntSize(
                        width = (dstRight - dstLeft).coerceAtLeast(1),
                        height = (dstBottom - dstTop).coerceAtLeast(1)
                    )
                    val dstOffset = IntOffset(dstLeft, dstTop)

                    val tileBitmap = MapTileCache.getCached(isSatellite, tileZ, tx, ty)
                    if (tileBitmap != null) {
                        drawImage(
                            image = tileBitmap,
                            dstOffset = dstOffset,
                            dstSize = dstSize,
                            filterQuality = FilterQuality.High
                        )
                    } else {
                        // Draw nearest cached ancestor tile (up to 3 zoom levels up) for zero-blank smooth zooming
                        var drawnFallback = false
                        for (dz in 1..3) {
                            val parentZ = tileZ - dz
                            if (parentZ < 9) break
                            val shift = 1 shl dz
                            val parentTx = tx shr dz
                            val parentTy = ty shr dz
                            val parentBitmap = MapTileCache.getCached(isSatellite, parentZ, parentTx, parentTy)
                            if (parentBitmap != null) {
                                val subW = (parentBitmap.width / shift).coerceAtLeast(1)
                                val subH = (parentBitmap.height / shift).coerceAtLeast(1)
                                val subX = (tx and (shift - 1)) * subW
                                val subY = (ty and (shift - 1)) * subH
                                drawImage(
                                    image = parentBitmap,
                                    srcOffset = IntOffset(subX, subY),
                                    srcSize = IntSize(subW, subH),
                                    dstOffset = dstOffset,
                                    dstSize = dstSize,
                                    filterQuality = FilterQuality.High
                                )
                                drawnFallback = true
                                break
                            }
                        }
                        if (!drawnFallback && tileZ < MercatorMapProjection.MAX_TILE_Z) {
                            // Subtle zoom-out fallback check (nothing else to draw while loading)
                        }
                    }
                }
            }

            // 3. Bijnor District Geo-Fence Boundary Polygon
            val poly = BijnorGeoFence.DISTRICT_BOUNDARY_POLYGON
            if (poly.size >= 3) {
                val polyPath = Path().apply {
                    val start = toScreen(poly[0].latitude, poly[0].longitude)
                    moveTo(start.x, start.y)
                    for (i in 1 until poly.size) {
                        val pt = toScreen(poly[i].latitude, poly[i].longitude)
                        lineTo(pt.x, pt.y)
                    }
                    close()
                }
                drawPath(polyPath, color = Color(0xFF10B981).copy(alpha = 0.08f))
                drawPath(
                    path = polyPath,
                    color = Color(0xFFF59E0B),
                    style = Stroke(
                        width = 2.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f), 0f)
                    )
                )
            }

            // 4. OSRM / Fallback Route Polyline
            val effectiveRoute = when {
                routePoints.size >= 2 -> routePoints
                pickupLatLng != null && dropLatLng != null -> listOf(pickupLatLng, dropLatLng)
                activeCaptainLocation != null && pickupLatLng != null -> listOf(activeCaptainLocation, pickupLatLng)
                else -> emptyList()
            }
            if (effectiveRoute.size >= 2) {
                val routePath = Path().apply {
                    val first = toScreen(effectiveRoute[0].latitude, effectiveRoute[0].longitude)
                    moveTo(first.x, first.y)
                    for (i in 1 until effectiveRoute.size) {
                        val p = toScreen(effectiveRoute[i].latitude, effectiveRoute[i].longitude)
                        lineTo(p.x, p.y)
                    }
                }
                if (dashedRoute) {
                    drawPath(
                        path = routePath,
                        color = Color(0xFF0F766E).copy(alpha = 0.85f),
                        style = Stroke(
                            width = 3.2.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 12f), 0f)
                        )
                    )
                } else {
                    drawPath(
                        path = routePath,
                        color = Color(0xFF1E3A8A).copy(alpha = 0.38f),
                        style = Stroke(
                            width = 8.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                    drawPath(
                        path = routePath,
                        color = Color(0xFF2563EB),
                        style = Stroke(
                            width = 4.5.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }
                if (!routeZeroMinTag.isNullOrBlank()) {
                    val midPoint = effectiveRoute[effectiveRoute.size / 2]
                    val midScreen = toScreen(midPoint.latitude, midPoint.longitude)
                    drawIntoCanvas { canvas ->
                        val textW = labelTextPaint.measureText(routeZeroMinTag)
                        val padH = 8.dp.toPx()
                        val padV = 4.dp.toPx()
                        val fm = labelTextPaint.fontMetrics
                        val textH = fm.descent - fm.ascent
                        val rectH = textH + padV * 2f
                        val left = midScreen.x + 8.dp.toPx()
                        val top = midScreen.y - rectH / 2f
                        val right = left + textW + padH * 2f
                        val bottom = top + rectH
                        val corner = 6.dp.toPx()
                        val tagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = android.graphics.Color.parseColor("#1D4ED8")
                            style = Paint.Style.FILL
                        }
                        canvas.nativeCanvas.drawRoundRect(left, top, right, bottom, corner, corner, tagPaint)
                        val baseline = top + padV - fm.ascent
                        canvas.nativeCanvas.drawText(routeZeroMinTag, (left + right) / 2f, baseline, labelTextPaint)
                    }
                }
            }

            // 4b. Live Approaching Captain Route (Captain -> Pickup while Captain is arriving)
            if (approachingRoutePoints.size >= 2) {
                val appPath = Path().apply {
                    val first = toScreen(approachingRoutePoints[0].latitude, approachingRoutePoints[0].longitude)
                    moveTo(first.x, first.y)
                    for (i in 1 until approachingRoutePoints.size) {
                        val p = toScreen(approachingRoutePoints[i].latitude, approachingRoutePoints[i].longitude)
                        lineTo(p.x, p.y)
                    }
                }
                drawPath(
                    path = appPath,
                    color = Color(0xFF10B981).copy(alpha = 0.28f),
                    style = Stroke(
                        width = 7.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
                drawPath(
                    path = appPath,
                    color = Color(0xFF059669),
                    style = Stroke(
                        width = 3.8.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 10f), 0f)
                    )
                )
            }

            // 5. Online Captains Markers (distinct top-down Bike / Auto / E-Rickshaw / Car icons; skip assigned captain)
            onlineCaptains.forEach { cap ->
                val isAssignedSame = !activeCaptainId.isNullOrBlank() && cap.captainId == activeCaptainId
                if (isAssignedSame) return@forEach
                val pt = toScreen(cap.lat, cap.lng)
                if (pt.x in -40f..(w + 40f) && pt.y in -40f..(h + 40f)) {
                    val vType = resolveMapVehicleType(cap.vehicleType)
                    val accent = when (vType) {
                        VehicleType.BIKE -> Color(0xFFF59E0B)
                        VehicleType.E_RICKSHAW -> Color(0xFF10B981)
                        VehicleType.AUTO -> Color(0xFFFBBF24)
                        else -> Color(0xFF38BDF8)
                    }
                    val badgeR = 13.dp.toPx()
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.25f),
                        radius = badgeR + 1.5.dp.toPx(),
                        center = Offset(pt.x, pt.y + 1.8.dp.toPx())
                    )
                    drawCircle(color = Color(0xFF0F172A).copy(alpha = 0.92f), radius = badgeR, center = pt)
                    drawCircle(
                        color = accent,
                        radius = badgeR,
                        center = pt,
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                    drawTopDownVehicleMarker(
                        center = pt,
                        vehicleType = vType,
                        bearingDeg = cap.bearingDeg ?: 0.0,
                        scale = 0.72f
                    )
                }
            }

            // 6. Pickup Marker ("P" or Red Destination Teardrop Pin)
            // Hidden while actively positioning Pickup via the Rapido fixed center pin so markers don't duplicate
            val hideStaticPickupMarker = interactivePins && pinMode == PinSelectionMode.PICKUP
            if (!hideStaticPickupMarker) {
            pickupLatLng?.let { p ->
                val pt = toScreen(p.latitude, p.longitude)
                if (useRedDestinationPinForPickup) {
                    val headR = 11.dp.toPx()
                    val stemH = 14.dp.toPx()
                    val headCenter = Offset(pt.x, pt.y - stemH)
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.22f),
                        radius = 4.5.dp.toPx(),
                        center = pt
                    )
                    val pinPath = Path().apply {
                        moveTo(pt.x, pt.y)
                        lineTo(pt.x - headR * 0.72f, headCenter.y + headR * 0.45f)
                        lineTo(pt.x + headR * 0.72f, headCenter.y + headR * 0.45f)
                        close()
                    }
                    drawPath(pinPath, color = Color(0xFFDC2626))
                    drawCircle(color = Color(0xFFDC2626), radius = headR, center = headCenter)
                    drawCircle(color = Color(0xFF7F1D1D), radius = 4.dp.toPx(), center = headCenter)
                } else {
                    if (showPickupGeofenceCircle) {
                        val zoneRadius = 74.dp.toPx()
                        drawCircle(
                            color = Color(0xFF10B981).copy(alpha = 0.16f),
                            radius = zoneRadius,
                            center = pt
                        )
                        drawCircle(
                            color = Color(0xFF059669).copy(alpha = 0.45f),
                            radius = zoneRadius,
                            center = pt,
                            style = Stroke(
                                width = 1.6.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                            )
                        )
                    }
                    val r = 14.dp.toPx()
                    if ((interactivePins || tapToPinEnabled) && pinMode == PinSelectionMode.PICKUP) {
                        drawCircle(
                            color = Color(0xFF10B981).copy(alpha = 0.28f * (1f - radarPulse * 0.5f)),
                            radius = r + 7.dp.toPx() + 8.dp.toPx() * radarPulse,
                            center = pt
                        )
                    }
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.25f),
                        radius = r + 1.5.dp.toPx(),
                        center = Offset(pt.x, pt.y + 2.dp.toPx())
                    )
                    drawCircle(color = Color(0xFF10B981), radius = r, center = pt)
                    drawCircle(
                        color = Color.White,
                        radius = r,
                        center = pt,
                        style = Stroke(width = 2.8.dp.toPx())
                    )
                    drawIntoCanvas { canvas ->
                        pinTextPaint.color = android.graphics.Color.WHITE
                        val baseline = pt.y - (pinTextPaint.descent() + pinTextPaint.ascent()) / 2f
                        canvas.nativeCanvas.drawText("P", pt.x, baseline, pinTextPaint)
                    }
                    if (showPickupHereBadge) {
                        val badgeLabel = "Pick up here"
                        drawIntoCanvas { canvas ->
                            val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = android.graphics.Color.parseColor("#059669")
                                style = Paint.Style.FILL
                            }
                            val textW = labelTextPaint.measureText(badgeLabel)
                            val padH = 10.dp.toPx()
                            val padV = 5.dp.toPx()
                            val fm = labelTextPaint.fontMetrics
                            val textH = fm.descent - fm.ascent
                            val rectH = textH + padV * 2f
                            val bottom = pt.y - r - 8.dp.toPx()
                            val top = bottom - rectH
                            val left = pt.x - textW / 2f - padH
                            val right = pt.x + textW / 2f + padH
                            val corner = rectH / 2f
                            canvas.nativeCanvas.drawRoundRect(left, top, right, bottom, corner, corner, badgePaint)
                            val baseline = top + padV - fm.ascent
                            canvas.nativeCanvas.drawText(badgeLabel, pt.x, baseline, labelTextPaint)
                        }
                    }
                }
            }
            }

            // 7. Drop Marker ("D" or Red Destination Pin + Optional "Drop location" badge)
            // Hidden while actively positioning Drop via the Rapido fixed center pin so markers don't duplicate
            val hideStaticDropMarker = interactivePins && pinMode == PinSelectionMode.DROP
            if (!hideStaticDropMarker) {
            dropLatLng?.let { d ->
                val pt = toScreen(d.latitude, d.longitude)
                if (useRedDestinationPinForDrop) {
                    val headR = 11.dp.toPx()
                    val stemH = 14.dp.toPx()
                    val headCenter = Offset(pt.x, pt.y - stemH)
                    if (tapToPinEnabled && pinMode == PinSelectionMode.DROP) {
                        drawCircle(
                            color = Color(0xFFEF4444).copy(alpha = 0.34f * (1f - radarPulse * 0.5f)),
                            radius = 12.dp.toPx() + 10.dp.toPx() * radarPulse,
                            center = pt
                        )
                    }
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.22f),
                        radius = 4.5.dp.toPx(),
                        center = pt
                    )
                    val pinPath = Path().apply {
                        moveTo(pt.x, pt.y)
                        lineTo(pt.x - headR * 0.72f, headCenter.y + headR * 0.45f)
                        lineTo(pt.x + headR * 0.72f, headCenter.y + headR * 0.45f)
                        close()
                    }
                    drawPath(pinPath, color = Color(0xFFDC2626))
                    drawCircle(color = Color(0xFFDC2626), radius = headR, center = headCenter)
                    drawCircle(color = Color(0xFF7F1D1D), radius = 4.dp.toPx(), center = headCenter)
                    if (!dropBadgeLabel.isNullOrBlank()) {
                        drawIntoCanvas { canvas ->
                            val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = android.graphics.Color.parseColor("#DC2626")
                                style = Paint.Style.FILL
                            }
                            val textW = labelTextPaint.measureText(dropBadgeLabel)
                            val padH = 10.dp.toPx()
                            val padV = 5.dp.toPx()
                            val fm = labelTextPaint.fontMetrics
                            val textH = fm.descent - fm.ascent
                            val rectH = textH + padV * 2f
                            val bottom = headCenter.y - headR - 8.dp.toPx()
                            val top = bottom - rectH
                            val left = pt.x - textW / 2f - padH
                            val right = pt.x + textW / 2f + padH
                            val corner = rectH / 2f
                            canvas.nativeCanvas.drawRoundRect(left, top, right, bottom, corner, corner, badgePaint)
                            val baseline = top + padV - fm.ascent
                            canvas.nativeCanvas.drawText(dropBadgeLabel, pt.x, baseline, labelTextPaint)
                        }
                    }
                } else {
                    val r = 15.dp.toPx()
                    if ((interactivePins || tapToPinEnabled) && pinMode == PinSelectionMode.DROP) {
                        drawCircle(
                            color = Color(0xFFF59E0B).copy(alpha = 0.32f * (1f - radarPulse * 0.5f)),
                            radius = r + 7.dp.toPx() + 8.dp.toPx() * radarPulse,
                            center = pt
                        )
                    }
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.25f),
                        radius = r + 1.5.dp.toPx(),
                        center = Offset(pt.x, pt.y + 2.dp.toPx())
                    )
                    drawCircle(color = Color(0xFFF59E0B), radius = r, center = pt)
                    drawCircle(
                        color = Color.White,
                        radius = r,
                        center = pt,
                        style = Stroke(width = 2.8.dp.toPx())
                    )
                    drawIntoCanvas { canvas ->
                        pinTextPaint.color = android.graphics.Color.parseColor("#111827")
                        val baseline = pt.y - (pinTextPaint.descent() + pinTextPaint.ascent()) / 2f
                        canvas.nativeCanvas.drawText("D", pt.x, baseline, pinTextPaint)
                    }
                }
            }
            }

            // 7a. Optional Intermediate Stop Marker ("S" Amber Circle)
            stopLatLng?.let { s ->
                val pt = toScreen(s.latitude, s.longitude)
                val r = 13.dp.toPx()
                drawCircle(
                    color = Color.Black.copy(alpha = 0.25f),
                    radius = r + 1.5.dp.toPx(),
                    center = Offset(pt.x, pt.y + 2.dp.toPx())
                )
                drawCircle(color = Color(0xFFF59E0B), radius = r, center = pt)
                drawCircle(
                    color = Color.White,
                    radius = r,
                    center = pt,
                    style = Stroke(width = 2.4.dp.toPx())
                )
                drawIntoCanvas { canvas ->
                    pinTextPaint.color = android.graphics.Color.parseColor("#111827")
                    val baseline = pt.y - (pinTextPaint.descent() + pinTextPaint.ascent()) / 2f
                    canvas.nativeCanvas.drawText("S", pt.x, baseline, pinTextPaint)
                }
            }

            // 7b. Rapido-style Fixed Center Pin with lift/drop animation & live tooltip
            if (interactivePins && pinMode != PinSelectionMode.NONE) {
                val cx = w / 2f
                val cy = h / 2f
                val isPickupPin = pinMode == PinSelectionMode.PICKUP
                val reticleColor = if (isPickupPin) Color(0xFF10B981) else Color(0xFFF59E0B)
                val liftPx = 11.dp.toPx() * pinLiftFraction
                val pinHeadRadius = 14.dp.toPx()
                val pinStemHeight = 16.dp.toPx()
                val tipY = cy - liftPx
                val pinHeadCenterY = tipY - pinStemHeight - pinHeadRadius

                // Ground shadow shrinks smoothly when lifted during map drag
                val shadowRadius = (6.5.dp.toPx() * (1f - 0.35f * pinLiftFraction))
                val shadowAlpha = 0.38f * (1f - 0.45f * pinLiftFraction)
                drawCircle(
                    color = Color.Black.copy(alpha = shadowAlpha),
                    radius = shadowRadius,
                    center = Offset(cx, cy)
                )
                // Ground target anchor dot
                if (!isMapInteracting) {
                    drawCircle(
                        color = reticleColor.copy(alpha = 0.25f * (1f - radarPulse)),
                        radius = (5.dp.toPx() + 9.dp.toPx() * radarPulse),
                        center = Offset(cx, cy)
                    )
                }
                drawCircle(
                    color = Color.White,
                    radius = 4.2.dp.toPx(),
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = reticleColor,
                    radius = 2.6.dp.toPx(),
                    center = Offset(cx, cy)
                )

                // Vertical pin stem pointing straight to exact (cx, cy)
                drawLine(
                    color = Color(0xFF0F172A),
                    start = Offset(cx, pinHeadCenterY + pinHeadRadius - 1.dp.toPx()),
                    end = Offset(cx, tipY - 1.dp.toPx()),
                    strokeWidth = 3.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
                // Pin head badge ("P" / "D")
                drawCircle(
                    color = Color.Black.copy(alpha = 0.30f),
                    radius = pinHeadRadius + 1.8.dp.toPx(),
                    center = Offset(cx, pinHeadCenterY + 2.5.dp.toPx())
                )
                drawCircle(
                    color = reticleColor,
                    radius = pinHeadRadius,
                    center = Offset(cx, pinHeadCenterY)
                )
                drawCircle(
                    color = Color.White,
                    radius = pinHeadRadius,
                    center = Offset(cx, pinHeadCenterY),
                    style = Stroke(width = 2.8.dp.toPx())
                )
                drawIntoCanvas { canvas ->
                    pinTextPaint.color = if (isPickupPin) android.graphics.Color.WHITE else android.graphics.Color.parseColor("#111827")
                    val baseline = pinHeadCenterY - (pinTextPaint.descent() + pinTextPaint.ascent()) / 2f
                    canvas.nativeCanvas.drawText(if (isPickupPin) "P" else "D", cx, baseline, pinTextPaint)
                }

                // Rapido floating tooltip pill directly above the fixed center pin
                val pillLabel = when {
                    isMapInteracting -> "Release to pin"
                    !centerPinTooltipText.isNullOrBlank() -> centerPinTooltipText.take(28)
                    isPickupPin -> "Pick up here"
                    else -> "Drop here"
                }
                drawIntoCanvas { canvas ->
                    val maxPillTextW = (w - 40.dp.toPx()).coerceAtLeast(80f)
                    val measuredW = labelTextPaint.measureText(pillLabel).coerceAtMost(maxPillTextW)
                    val padH = 10.dp.toPx()
                    val padV = 4.5.dp.toPx()
                    val fm = labelTextPaint.fontMetrics
                    val textH = fm.descent - fm.ascent
                    val rectH = textH + padV * 2f
                    val bottom = pinHeadCenterY - pinHeadRadius - 7.dp.toPx()
                    val top = (bottom - rectH).coerceAtLeast(6.dp.toPx())
                    val left = (cx - measuredW / 2f - padH).coerceAtLeast(10.dp.toPx())
                    val right = (cx + measuredW / 2f + padH).coerceAtMost(w - 10.dp.toPx())
                    val corner = rectH / 2f
                    val pillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = android.graphics.Color.parseColor("#0F172A")
                        style = Paint.Style.FILL
                    }
                    val pillBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = if (isPickupPin) android.graphics.Color.parseColor("#10B981") else android.graphics.Color.parseColor("#F59E0B")
                        style = Paint.Style.STROKE
                        strokeWidth = 1.4.dp.toPx()
                    }
                    canvas.nativeCanvas.drawRoundRect(left, top, right, top + rectH, corner, corner, pillBg)
                    canvas.nativeCanvas.drawRoundRect(left, top, right, top + rectH, corner, corner, pillBorder)
                    val baseline = top + padV - fm.ascent
                    val displayText = if (labelTextPaint.measureText(pillLabel) > maxPillTextW) {
                        pillLabel.take(22) + "…"
                    } else {
                        pillLabel
                    }
                    canvas.nativeCanvas.drawText(displayText, (left + right) / 2f, baseline, labelTextPaint)
                }
            }

            // 8. Active Assigned Captain Live GPS Marker (smoothly animated + directional + pulsing radar)
            animatedCaptainPoint?.let { c ->
                val pt = toScreen(c.latitude, c.longitude)
                val effectiveBearing = activeCaptainBearingDeg
                    ?: liveMovementBearing
                    ?: pickupLatLng?.let { p ->
                        BijnorGeoFence.calculateBearingDegrees(c.latitude, c.longitude, p.latitude, p.longitude)
                    }
                if (activeCaptainBearingDeg != null && activeCaptainLabel.isBlank()) {
                    // Captain's own navigation arrow view
                    val r = 17.dp.toPx()
                    drawCircle(
                        color = Color(0xFF2563EB).copy(alpha = 0.18f),
                        radius = r + 8.dp.toPx(),
                        center = pt
                    )
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.22f),
                        radius = r + 1.5.dp.toPx(),
                        center = Offset(pt.x, pt.y + 2.dp.toPx())
                    )
                    drawCircle(color = Color.White, radius = r, center = pt)
                    val rad = Math.toRadians(activeCaptainBearingDeg)
                    val tipLen = 10.dp.toPx()
                    val tailLen = 7.dp.toPx()
                    val wingLen = 7.dp.toPx()
                    val sinA = kotlin.math.sin(rad).toFloat()
                    val cosA = kotlin.math.cos(rad).toFloat()
                    val tip = Offset(pt.x + tipLen * sinA, pt.y - tipLen * cosA)
                    val leftWing = Offset(
                        pt.x - tailLen * sinA - wingLen * cosA,
                        pt.y + tailLen * cosA - wingLen * sinA
                    )
                    val rightWing = Offset(
                        pt.x - tailLen * sinA + wingLen * cosA,
                        pt.y + tailLen * cosA + wingLen * sinA
                    )
                    val notch = Offset(
                        pt.x - (tailLen * 0.45f) * sinA,
                        pt.y + (tailLen * 0.45f) * cosA
                    )
                    val arrowPath = Path().apply {
                        moveTo(tip.x, tip.y)
                        lineTo(rightWing.x, rightWing.y)
                        lineTo(notch.x, notch.y)
                        lineTo(leftWing.x, leftWing.y)
                        close()
                    }
                    drawPath(arrowPath, color = Color(0xFF1D4ED8))
                } else {
                    // User's live tracking view: pulsing radar + directional Bike/Auto/E-Rickshaw/Car icon + LIVE pill
                    val vType = resolveMapVehicleType(activeCaptainVehicleType)
                    val r = 19.dp.toPx()
                    val accent = when (vType) {
                        VehicleType.BIKE -> Color(0xFFF59E0B)
                        VehicleType.E_RICKSHAW -> Color(0xFF10B981)
                        VehicleType.AUTO -> Color(0xFFFBBF24)
                        else -> Color(0xFF38BDF8)
                    }
                    val pulseR = r + 5.dp.toPx() + 14.dp.toPx() * radarPulse
                    val pulseAlpha = 0.36f * (1f - radarPulse)
                    drawCircle(
                        color = Color(0xFF10B981).copy(alpha = pulseAlpha),
                        radius = pulseR,
                        center = pt
                    )
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.30f),
                        radius = r + 2.dp.toPx(),
                        center = Offset(pt.x, pt.y + 2.2.dp.toPx())
                    )
                    drawCircle(color = Color(0xFF0F172A), radius = r, center = pt)
                    drawCircle(
                        color = accent,
                        radius = r,
                        center = pt,
                        style = Stroke(width = 2.6.dp.toPx())
                    )
                    drawTopDownVehicleMarker(
                        center = pt,
                        vehicleType = vType,
                        bearingDeg = effectiveBearing ?: 0.0,
                        scale = 1.05f
                    )

                    val shortVehicleLabel = when (vType) {
                        VehicleType.BIKE -> "Bike"
                        VehicleType.E_RICKSHAW -> "E-Rickshaw"
                        VehicleType.AUTO -> "Auto"
                        VehicleType.MINI_CAB -> "Car"
                        VehicleType.MINI_TRUCK -> "Truck"
                    }
                    val badgeText = if (activeCaptainLabel.isNotBlank()) {
                        "$activeCaptainLabel • $shortVehicleLabel • LIVE"
                    } else {
                        "$shortVehicleLabel • LIVE"
                    }
                    drawIntoCanvas { canvas ->
                        val textW = labelTextPaint.measureText(badgeText)
                        val padH = 7.dp.toPx()
                        val padV = 3.5.dp.toPx()
                        val rectTop = pt.y + r + 5.dp.toPx()
                        val fm = labelTextPaint.fontMetrics
                        val textH = fm.descent - fm.ascent
                        val rectH = textH + padV * 2f
                        val left = pt.x - textW / 2f - padH
                        val right = pt.x + textW / 2f + padH
                        val bottom = rectTop + rectH
                        val corner = 8.dp.toPx()
                        canvas.nativeCanvas.drawRoundRect(left, rectTop, right, bottom, corner, corner, labelBgPaint)
                        canvas.nativeCanvas.drawRoundRect(left, rectTop, right, bottom, corner, corner, labelBorderPaint)
                        val baseline = rectTop + padV - fm.ascent
                        canvas.nativeCanvas.drawText(badgeText, pt.x, baseline, labelTextPaint)
                    }
                }
            }
            }
        }

        // Rapido-style Floating Editable Pickup & Drop Pill Labels anchored near map pins
        if (!interactivePins && viewportSize.width > 0 && viewportSize.height > 0) {
            val cam = camera
            val centerWorld = MercatorMapProjection.latLngToWorldPx(
                cam.centerLat,
                cam.centerLng,
                cam.zoom,
                tileSizePx
            )
            val topLeftWorldX = centerWorld.x - viewportSize.width / 2.0
            val topLeftWorldY = centerWorld.y - viewportSize.height / 2.0
            val pillHalfW = with(density) { 82.dp.roundToPx() }
            val pillOffsetY = with(density) { 54.dp.roundToPx() }
            val minX = with(density) { 8.dp.roundToPx() }
            val maxX = (viewportSize.width - pillHalfW * 2 - minX).coerceAtLeast(minX)
            val minY = with(density) { (10.dp + controlsTopPadding).roundToPx() }
            val maxY = (viewportSize.height - with(density) { 64.dp.roundToPx() }).coerceAtLeast(minY)

            if (pickupLatLng != null && !pickupPillText.isNullOrBlank() && onEditPickupPillClick != null) {
                val wp = MercatorMapProjection.latLngToWorldPx(
                    pickupLatLng.latitude,
                    pickupLatLng.longitude,
                    cam.zoom,
                    tileSizePx
                )
                val sx = (wp.x - topLeftWorldX).toInt()
                val sy = (wp.y - topLeftWorldY).toInt()
                val px = (sx - pillHalfW).coerceIn(minX, maxX)
                val py = (sy - pillOffsetY).coerceIn(minY, maxY)
                Surface(
                    onClick = onEditPickupPillClick,
                    shape = RoundedCornerShape(14.dp),
                    color = CharcoalSurface.copy(alpha = 0.96f),
                    border = BorderStroke(1.2.dp, SawariEmerald.copy(alpha = 0.75f)),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .offset { IntOffset(px, py) }
                        .widthIn(max = 175.dp)
                        .testTag("map_floating_pickup_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = pickupPillText,
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit Pickup",
                            tint = SawariEmerald,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }

            if (dropLatLng != null && !dropPillText.isNullOrBlank() && onEditDropPillClick != null) {
                val wp = MercatorMapProjection.latLngToWorldPx(
                    dropLatLng.latitude,
                    dropLatLng.longitude,
                    cam.zoom,
                    tileSizePx
                )
                val sx = (wp.x - topLeftWorldX).toInt()
                val sy = (wp.y - topLeftWorldY).toInt()
                val px = (sx - pillHalfW).coerceIn(minX, maxX)
                val py = (sy - pillOffsetY).coerceIn(minY, maxY)
                Surface(
                    onClick = onEditDropPillClick,
                    shape = RoundedCornerShape(14.dp),
                    color = CharcoalSurface.copy(alpha = 0.96f),
                    border = BorderStroke(1.2.dp, SawariAmber.copy(alpha = 0.8f)),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .offset { IntOffset(px, py) }
                        .widthIn(max = 175.dp)
                        .testTag("map_floating_drop_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = dropPillText,
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit Drop",
                            tint = SawariAmber,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }

        // Top-left Bijnor Boundary Pill
        if (showDistrictBanner) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 14.dp + controlsTopPadding, start = 14.dp, end = 14.dp),
                shape = CircleShape,
                color = CharcoalSurface.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, GlassBorder),
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(SawariEmerald, CircleShape)
                    )
                    Spacer(Modifier.width(6.dp))
                    val isHindiMap = Sawari.com.ui.i18n.LocalSawariStrings.current.language == Sawari.com.ui.i18n.SawariLanguage.HINDI
                    Text(
                        text = if (isHindiMap) "बिजनौर जिला जियो-फेंस" else "Bijnor District Geo-Fence",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Right-side Map Controls (Satellite/Street Toggle + GPS + Zoom)
        if (showDefaultMapControls) {
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 14.dp + controlsTopPadding, start = 14.dp, end = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.End
        ) {
            Surface(
                onClick = onToggleSatellite,
                shape = RoundedCornerShape(14.dp),
                color = CharcoalSurface.copy(alpha = 0.9f),
                border = BorderStroke(1.dp, if (isSatellite) SawariAmber else GlassBorder),
                shadowElevation = 8.dp,
                modifier = Modifier.testTag("map_style_toggle")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isSatellite) Icons.Rounded.Public else Icons.Rounded.Layers,
                        contentDescription = "Toggle Street or Satellite Map",
                        tint = if (isSatellite) SawariAmber else TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    val isHindiStyle = Sawari.com.ui.i18n.LocalSawariStrings.current.language == Sawari.com.ui.i18n.SawariLanguage.HINDI
                    Text(
                        text = if (isSatellite) {
                            if (isHindiStyle) "सैटेलाइट" else "Hybrid"
                        } else {
                            if (isHindiStyle) "स्ट्रीट" else "Street"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSatellite) SawariAmber else TextPrimary
                    )
                }
            }

            Surface(
                onClick = {
                    recenterSeq += 1
                    onRequestGpsCenter()
                },
                shape = CircleShape,
                color = CharcoalSurface.copy(alpha = 0.9f),
                border = BorderStroke(1.dp, GlassBorder),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("gps_center_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.MyLocation,
                        contentDescription = "Center on My Location in Bijnor",
                        tint = SawariEmerald,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Surface(
                onClick = {
                    hasUserPannedOrZoomed = true
                    camera = camera.copy(
                        zoom = (camera.zoom + 1.0).coerceIn(
                            MercatorMapProjection.MIN_ZOOM,
                            MercatorMapProjection.MAX_ZOOM
                        )
                    )
                    if (interactivePins && pinMode != PinSelectionMode.NONE) {
                        userCameraGeneration += 1
                    }
                },
                shape = CircleShape,
                color = CharcoalSurface.copy(alpha = 0.9f),
                border = BorderStroke(1.dp, GlassBorder),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("map_zoom_in_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Zoom In",
                        tint = TextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Surface(
                onClick = {
                    hasUserPannedOrZoomed = true
                    val minZ = if (allowOutsideBijnorBounds) MercatorMapProjection.OUTSTATION_MIN_ZOOM else MercatorMapProjection.MIN_ZOOM
                    camera = camera.copy(
                        zoom = (camera.zoom - 1.0).coerceIn(
                            minZ,
                            MercatorMapProjection.MAX_ZOOM
                        )
                    )
                    if (interactivePins && pinMode != PinSelectionMode.NONE) {
                        userCameraGeneration += 1
                    }
                },
                shape = CircleShape,
                color = CharcoalSurface.copy(alpha = 0.9f),
                border = BorderStroke(1.dp, GlassBorder),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("map_zoom_out_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Zoom Out",
                        tint = TextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        } else if (showCompactZoomControls) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 8.dp, end = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onToggleSatellite,
                    shape = CircleShape,
                    color = CharcoalSurface.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, if (isSatellite) SawariAmber else GlassBorder),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("map_compact_style_toggle")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isSatellite) Icons.Rounded.Public else Icons.Rounded.Layers,
                            contentDescription = "Toggle Street or Satellite Map",
                            tint = if (isSatellite) SawariAmber else TextPrimary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                Surface(
                    onClick = {
                        hasUserPannedOrZoomed = true
                        val minZ = if (allowOutsideBijnorBounds) MercatorMapProjection.OUTSTATION_MIN_ZOOM else MercatorMapProjection.MIN_ZOOM
                        camera = camera.copy(
                            zoom = (camera.zoom - 1.0).coerceIn(
                                minZ,
                                MercatorMapProjection.MAX_ZOOM
                            )
                        )
                    },
                    shape = CircleShape,
                    color = CharcoalSurface.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, GlassBorder),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("map_compact_zoom_out_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = "Zoom Out",
                            tint = TextPrimary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                Surface(
                    onClick = {
                        hasUserPannedOrZoomed = true
                        camera = camera.copy(
                            zoom = (camera.zoom + 1.0).coerceIn(
                                MercatorMapProjection.MIN_ZOOM,
                                MercatorMapProjection.MAX_ZOOM
                            )
                        )
                    },
                    shape = CircleShape,
                    color = CharcoalSurface.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, GlassBorder),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("map_compact_zoom_in_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Zoom In",
                            tint = TextPrimary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }

        // Bottom-end compact tile attribution
        if (showTileAttribution) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 8.dp, bottom = 6.dp),
                shape = RoundedCornerShape(8.dp),
                color = CharcoalSurface.copy(alpha = 0.82f)
            ) {
                val isHindiTile = Sawari.com.ui.i18n.LocalSawariStrings.current.language == Sawari.com.ui.i18n.SawariLanguage.HINDI
                Text(
                    text = if (isSatellite) {
                        if (isHindiTile) "HD सैटेलाइट नक्शा" else "HD Hybrid Map"
                    } else {
                        if (isHindiTile) "HD स्ट्रीट नक्शा" else "HD Street Map"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }

        if (interactivePins && pinMode != PinSelectionMode.NONE && showCenterPinConfirmBar) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 10.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = {
                        suppressNextAutoFit = true
                        val centerPt = GeoPoint(camera.centerLat, camera.centerLng)
                        val confirmHandler = currentOnCenterPinConfirmed
                        if (confirmHandler != null) {
                            confirmHandler(centerPt, currentPinMode)
                        } else {
                            currentOnPinMoved(centerPt, currentPinMode)
                        }
                    },
                    shape = CircleShape,
                    color = CharcoalSurface.copy(alpha = 0.96f),
                    border = BorderStroke(
                        1.2.dp,
                        if (pinMode == PinSelectionMode.PICKUP) SawariEmerald else SawariAmber
                    ),
                    shadowElevation = 6.dp,
                    modifier = Modifier.testTag("map_pin_center_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CenterFocusStrong,
                            contentDescription = "Confirm Center Location",
                            tint = if (pinMode == PinSelectionMode.PICKUP) SawariEmerald else SawariAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        val isHindiPin = Sawari.com.ui.i18n.LocalSawariStrings.current.language == Sawari.com.ui.i18n.SawariLanguage.HINDI
                        Text(
                            text = centerPinConfirmLabel ?: if (pinMode == PinSelectionMode.PICKUP) {
                                if (isHindiPin) "पिकअप कन्फर्म" else "Confirm Pickup"
                            } else {
                                if (isHindiPin) "ड्रॉप कन्फर्म" else "Confirm Drop"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (pickupLatLng != null && dropLatLng != null) {
                    Surface(
                        onClick = { fitRouteSeq += 1 },
                        shape = CircleShape,
                        color = CharcoalSurface.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, GlassBorder),
                        shadowElevation = 4.dp,
                        modifier = Modifier.testTag("map_fit_route_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Route,
                                contentDescription = "Fit Full Route",
                                tint = TextPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                            val isHindiRoute = Sawari.com.ui.i18n.LocalSawariStrings.current.language == Sawari.com.ui.i18n.SawariLanguage.HINDI
                            Text(
                                text = if (isHindiRoute) "रूट" else "Route",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun resolveMapVehicleType(raw: String?): VehicleType {
    val clean = raw?.trim()?.uppercase().orEmpty()
    return when {
        clean.contains("AUTO") -> VehicleType.AUTO
        clean.contains("RICKSHAW") || clean.contains("ERICK") -> VehicleType.E_RICKSHAW
        clean.contains("CAR") || clean.contains("CAB") || clean.contains("TAXI") ||
            clean.contains("SEDAN") || clean.contains("SUV") -> VehicleType.MINI_CAB
        clean.contains("TRUCK") -> VehicleType.MINI_TRUCK
        else -> VehicleType.fromRaw(raw)
    }
}

/**
 * Draws a crisp, unmistakable top-down vector icon for Bike, Auto-Rickshaw, E-Rickshaw,
 * Car/Taxi, or Mini-Truck rotated along the captain's live heading bearing.
 */
private fun DrawScope.drawTopDownVehicleMarker(
    center: Offset,
    vehicleType: VehicleType,
    bearingDeg: Double,
    scale: Float = 1f
) {
    val dpUnit = density * scale
    fun u(v: Float): Float = v * dpUnit

    withTransform({
        rotate(degrees = bearingDeg.toFloat(), pivot = center)
    }) {
        val cx = center.x
        val cy = center.y

        when (vehicleType) {
            VehicleType.BIKE -> {
                // Soft directional headlight beam
                val beam = Path().apply {
                    moveTo(cx, cy - u(10.5f))
                    lineTo(cx - u(5.5f), cy - u(17f))
                    lineTo(cx + u(5.5f), cy - u(17f))
                    close()
                }
                drawPath(beam, color = Color(0xFFFDE68A).copy(alpha = 0.28f))
                // Rear & front wheels
                drawRoundRect(
                    color = Color(0xFF334155),
                    topLeft = Offset(cx - u(1.7f), cy + u(5.5f)),
                    size = Size(u(3.4f), u(6.2f)),
                    cornerRadius = CornerRadius(u(1.6f), u(1.6f))
                )
                drawRoundRect(
                    color = Color(0xFF334155),
                    topLeft = Offset(cx - u(1.6f), cy - u(11.8f)),
                    size = Size(u(3.2f), u(5.6f)),
                    cornerRadius = CornerRadius(u(1.6f), u(1.6f))
                )
                // Wide handlebar
                drawLine(
                    color = Color(0xFFE2E8F0),
                    start = Offset(cx - u(6.5f), cy - u(6.2f)),
                    end = Offset(cx + u(6.5f), cy - u(6.2f)),
                    strokeWidth = u(2.0f),
                    cap = StrokeCap.Round
                )
                // Fuel tank & chassis body (bright orange/amber)
                drawRoundRect(
                    color = Color(0xFFF59E0B),
                    topLeft = Offset(cx - u(3.2f), cy - u(6.5f)),
                    size = Size(u(6.4f), u(13.2f)),
                    cornerRadius = CornerRadius(u(3.0f), u(3.0f))
                )
                // Rider helmet + seat contrast
                drawCircle(
                    color = Color(0xFFFFFFFF),
                    radius = u(2.6f),
                    center = Offset(cx, cy - u(0.8f))
                )
                drawCircle(
                    color = Color(0xFF1E293B),
                    radius = u(1.7f),
                    center = Offset(cx, cy + u(2.5f))
                )
                // Glowing headlight
                drawCircle(
                    color = Color(0xFFFEF08A),
                    radius = u(1.6f),
                    center = Offset(cx, cy - u(9.2f))
                )
            }

            VehicleType.AUTO -> {
                // Classic Indian 3-wheeler Yellow-Black Auto-Rickshaw top-down
                // Front wheel + mudguard
                drawRoundRect(
                    color = Color(0xFFFBBF24),
                    topLeft = Offset(cx - u(2.1f), cy - u(12.2f)),
                    size = Size(u(4.2f), u(4.5f)),
                    cornerRadius = CornerRadius(u(2.1f), u(2.1f))
                )
                // Rear wheels edge hints
                drawRoundRect(
                    color = Color(0xFF334155),
                    topLeft = Offset(cx - u(7.8f), cy + u(4.5f)),
                    size = Size(u(2.2f), u(5.0f)),
                    cornerRadius = CornerRadius(u(1f), u(1f))
                )
                drawRoundRect(
                    color = Color(0xFF334155),
                    topLeft = Offset(cx + u(5.6f), cy + u(4.5f)),
                    size = Size(u(2.2f), u(5.0f)),
                    cornerRadius = CornerRadius(u(1f), u(1f))
                )
                // Tapered yellow-amber front body + wide rear cabin
                val autoHull = Path().apply {
                    moveTo(cx - u(2.8f), cy - u(9.5f))
                    lineTo(cx + u(2.8f), cy - u(9.5f))
                    lineTo(cx + u(6.8f), cy - u(3.5f))
                    lineTo(cx + u(6.8f), cy + u(10.0f))
                    lineTo(cx - u(6.8f), cy + u(10.0f))
                    lineTo(cx - u(6.8f), cy - u(3.5f))
                    close()
                }
                drawPath(autoHull, color = Color(0xFFF59E0B))
                // Black fabric canopy hood over passenger cabin
                drawRoundRect(
                    color = Color(0xFF1F2937),
                    topLeft = Offset(cx - u(6.2f), cy - u(3.8f)),
                    size = Size(u(12.4f), u(13.0f)),
                    cornerRadius = CornerRadius(u(2.4f), u(2.4f))
                )
                // Yellow roof stripe for instant Auto recognition
                drawRoundRect(
                    color = Color(0xFFFDE047),
                    topLeft = Offset(cx - u(5.0f), cy - u(2.2f)),
                    size = Size(u(10.0f), u(1.8f)),
                    cornerRadius = CornerRadius(u(0.9f), u(0.9f))
                )
                // Curved windshield
                drawLine(
                    color = Color(0xFFBAE6FD),
                    start = Offset(cx - u(4.2f), cy - u(5.8f)),
                    end = Offset(cx + u(4.2f), cy - u(5.8f)),
                    strokeWidth = u(2.0f),
                    cap = StrokeCap.Round
                )
                // Headlight
                drawCircle(color = Color(0xFFFEF9C3), radius = u(1.4f), center = Offset(cx, cy - u(9.8f)))
            }

            VehicleType.E_RICKSHAW -> {
                // Eco Emerald-Teal E-Rickshaw top-down with bright canopy & ribbed roof
                // Front wheel cowl
                drawRoundRect(
                    color = Color(0xFF059669),
                    topLeft = Offset(cx - u(2.0f), cy - u(12.4f)),
                    size = Size(u(4.0f), u(4.4f)),
                    cornerRadius = CornerRadius(u(2.0f), u(2.0f))
                )
                // Front tapered cowl
                val eNose = Path().apply {
                    moveTo(cx - u(3.0f), cy - u(9.5f))
                    lineTo(cx + u(3.0f), cy - u(9.5f))
                    lineTo(cx + u(7.2f), cy - u(4.0f))
                    lineTo(cx - u(7.2f), cy - u(4.0f))
                    close()
                }
                drawPath(eNose, color = Color(0xFF10B981))
                // Wide rectangular canopy roof (signature E-Rickshaw silhouette)
                drawRoundRect(
                    color = Color(0xFF34D399),
                    topLeft = Offset(cx - u(7.4f), cy - u(4.2f)),
                    size = Size(u(14.8f), u(15.2f)),
                    cornerRadius = CornerRadius(u(2.2f), u(2.2f))
                )
                // Roof support trim & center eco stripe
                drawRoundRect(
                    color = Color(0xFF065F46),
                    topLeft = Offset(cx - u(5.6f), cy - u(2.2f)),
                    size = Size(u(11.2f), u(11.2f)),
                    cornerRadius = CornerRadius(u(1.4f), u(1.4f))
                )
                // Two bright roof bars / solar ribs
                drawLine(
                    color = Color(0xFFA7F3D0),
                    start = Offset(cx - u(4.2f), cy + u(1.0f)),
                    end = Offset(cx + u(4.2f), cy + u(1.0f)),
                    strokeWidth = u(1.5f),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color(0xFFA7F3D0),
                    start = Offset(cx - u(4.2f), cy + u(5.2f)),
                    end = Offset(cx + u(4.2f), cy + u(5.2f)),
                    strokeWidth = u(1.5f),
                    cap = StrokeCap.Round
                )
                // Curved front glass windshield
                drawLine(
                    color = Color(0xFFE0F2FE),
                    start = Offset(cx - u(5.0f), cy - u(5.4f)),
                    end = Offset(cx + u(5.0f), cy - u(5.4f)),
                    strokeWidth = u(2.0f),
                    cap = StrokeCap.Round
                )
                // Bright EV headlight
                drawCircle(color = Color(0xFFFEF08A), radius = u(1.5f), center = Offset(cx, cy - u(9.8f)))
            }

            VehicleType.MINI_CAB -> {
                // Sleek 4-wheeler Car / Taxi top-down
                // Side mirrors
                drawRoundRect(
                    color = Color(0xFFE2E8F0),
                    topLeft = Offset(cx - u(8.2f), cy - u(4.5f)),
                    size = Size(u(2.2f), u(2.0f)),
                    cornerRadius = CornerRadius(u(0.8f), u(0.8f))
                )
                drawRoundRect(
                    color = Color(0xFFE2E8F0),
                    topLeft = Offset(cx + u(6.0f), cy - u(4.5f)),
                    size = Size(u(2.2f), u(2.0f)),
                    cornerRadius = CornerRadius(u(0.8f), u(0.8f))
                )
                // Main sculpted car body
                drawRoundRect(
                    color = Color(0xFFF8FAFC),
                    topLeft = Offset(cx - u(6.5f), cy - u(12.5f)),
                    size = Size(u(13.0f), u(25.0f)),
                    cornerRadius = CornerRadius(u(4.2f), u(4.2f))
                )
                // Sky-blue roof accent & cabin glass
                drawRoundRect(
                    color = Color(0xFF0F172A),
                    topLeft = Offset(cx - u(5.0f), cy - u(6.2f)),
                    size = Size(u(10.0f), u(14.2f)),
                    cornerRadius = CornerRadius(u(2.6f), u(2.6f))
                )
                // Metallic roof panel inside glass frame
                drawRoundRect(
                    color = Color(0xFF38BDF8),
                    topLeft = Offset(cx - u(4.0f), cy - u(1.8f)),
                    size = Size(u(8.0f), u(6.8f)),
                    cornerRadius = CornerRadius(u(1.6f), u(1.6f))
                )
                // Headlights & Taillights
                drawCircle(color = Color(0xFFFEF08A), radius = u(1.3f), center = Offset(cx - u(3.8f), cy - u(11.3f)))
                drawCircle(color = Color(0xFFFEF08A), radius = u(1.3f), center = Offset(cx + u(3.8f), cy - u(11.3f)))
                drawCircle(color = Color(0xFFEF4444), radius = u(1.2f), center = Offset(cx - u(3.8f), cy + u(11.3f)))
                drawCircle(color = Color(0xFFEF4444), radius = u(1.2f), center = Offset(cx + u(3.8f), cy + u(11.3f)))
            }

            VehicleType.MINI_TRUCK -> {
                // Mini-Truck cab + cargo bed top-down
                drawRoundRect(
                    color = Color(0xFF94A3B8),
                    topLeft = Offset(cx - u(6.6f), cy - u(2.5f)),
                    size = Size(u(13.2f), u(14.5f)),
                    cornerRadius = CornerRadius(u(1.8f), u(1.8f))
                )
                drawRoundRect(
                    color = Color(0xFFF59E0B),
                    topLeft = Offset(cx - u(6.0f), cy - u(12.2f)),
                    size = Size(u(12.0f), u(9.0f)),
                    cornerRadius = CornerRadius(u(2.6f), u(2.6f))
                )
                drawRoundRect(
                    color = Color(0xFF0F172A),
                    topLeft = Offset(cx - u(4.8f), cy - u(10.0f)),
                    size = Size(u(9.6f), u(3.4f)),
                    cornerRadius = CornerRadius(u(1.2f), u(1.2f))
                )
            }
        }
    }
}

