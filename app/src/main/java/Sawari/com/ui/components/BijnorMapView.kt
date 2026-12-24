package Sawari.com.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CenterFocusStrong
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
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
    routeZeroMinTag: String? = null
) {
    val density = LocalDensity.current
    val tileSizePx = remember(density.density) {
        MercatorMapProjection.BASE_TILE_DP * density.density
    }

    val currentPinMode by rememberUpdatedState(pinMode)
    val currentInteractive by rememberUpdatedState(interactivePins)
    val currentOnPinMoved by rememberUpdatedState(onPinMoved)

    val tileVersion by MapTileCache.tileVersion.collectAsStateWithLifecycle()

    var viewportSize by remember { mutableStateOf(IntSize.Zero) }
    var recenterSeq by remember { mutableIntStateOf(0) }
    var fitRouteSeq by remember { mutableIntStateOf(0) }
    var lastHandledFocusSeq by remember { mutableIntStateOf(0) }
    var suppressNextAutoFit by remember { mutableStateOf(false) }
    var lastFittedPairKey by remember { mutableStateOf("") }
    var hasUserPannedOrZoomed by remember { mutableStateOf(false) }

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

    // Immediate zoom/focus to GPS, typed village/area, or selected search place
    LaunchedEffect(cameraFocusSeq, cameraFocusTarget, cameraFocusZoom) {
        if (cameraFocusSeq > 0 && cameraFocusSeq != lastHandledFocusSeq && cameraFocusTarget != null) {
            lastHandledFocusSeq = cameraFocusSeq
            val clamped = MercatorMapProjection.clampToBijnorBounds(
                cameraFocusTarget.latitude,
                cameraFocusTarget.longitude
            )
            camera = CameraPosition(
                centerLat = clamped.latitude,
                centerLng = clamped.longitude,
                zoom = cameraFocusZoom.coerceIn(MercatorMapProjection.MIN_ZOOM, MercatorMapProjection.MAX_ZOOM)
            )
            // Keep crisp house/street zoom when user is interactively picking/adjusting pins
            if (interactivePins) {
                suppressNextAutoFit = true
                if (pickupLatLng != null && dropLatLng != null) {
                    lastFittedPairKey = "${"%.4f".format(pickupLatLng.latitude)},${"%.4f".format(pickupLatLng.longitude)}|" +
                        "${"%.4f".format(dropLatLng.latitude)},${"%.4f".format(dropLatLng.longitude)}"
                }
            }
        }
    }

    // Fit camera bounds automatically on live ride tracking, Captain pickup overview, or when user explicitly taps "Route"
    LaunchedEffect(pickupLatLng, dropLatLng, activeCaptainLocation, routePoints, approachingRoutePoints, viewportSize, fitRouteSeq) {
        val fitTargetReady = pickupLatLng != null && (dropLatLng != null || activeCaptainLocation != null)
        if (fitTargetReady && viewportSize.width > 0 && viewportSize.height > 0) {
            val secondLat = dropLatLng?.latitude ?: activeCaptainLocation!!.latitude
            val secondLng = dropLatLng?.longitude ?: activeCaptainLocation!!.longitude
            val hasApproachingRoute = approachingRoutePoints.size >= 2
            val capFrameKey = if (!interactivePins && activeCaptainLocation != null && !hasUserPannedOrZoomed) {
                "${"%.2f".format(activeCaptainLocation.latitude)},${"%.2f".format(activeCaptainLocation.longitude)}"
            } else {
                ""
            }
            val pairKey = "${"%.4f".format(pickupLatLng!!.latitude)},${"%.4f".format(pickupLatLng.longitude)}|" +
                "${"%.4f".format(secondLat)},${"%.4f".format(secondLng)}|" +
                "cap=${activeCaptainLocation != null}|app=$hasApproachingRoute|$capFrameKey"
            val explicitFit = fitRouteSeq > 0
            // While interactively picking pins, preserve the zoomed-in house/street focus unless user taps "Route"
            if (interactivePins && !explicitFit) {
                if (suppressNextAutoFit || cameraFocusSeq > 0) {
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
                            dropLatLng?.let { add(it) }
                        }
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

    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .background(MapCanvasLight)
            .onSizeChanged { viewportSize = it }
            .pointerInput(tileSizePx) {
                detectTransformGestures { _, pan, zoomChange, _ ->
                    hasUserPannedOrZoomed = true
                    val nextZoom = if (zoomChange != 1f && zoomChange > 0f) {
                        (camera.zoom + log2(zoomChange.toDouble()))
                            .coerceIn(MercatorMapProjection.MIN_ZOOM, MercatorMapProjection.MAX_ZOOM)
                    } else {
                        camera.zoom
                    }
                    val zoomedCamera = camera.copy(zoom = nextZoom)
                    camera = MercatorMapProjection.panCameraByPixels(
                        camera = zoomedCamera,
                        panDxPx = pan.x,
                        panDyPx = pan.y,
                        tileSizePx = tileSizePx
                    )
                }
            }
            .pointerInput(tileSizePx) {
                detectTapGestures { tapOffset ->
                    if (!currentInteractive || currentPinMode == PinSelectionMode.NONE) return@detectTapGestures
                    if (viewportSize.width <= 0 || viewportSize.height <= 0) return@detectTapGestures
                    val tapped = MercatorMapProjection.screenToLatLng(
                        screenX = tapOffset.x,
                        screenY = tapOffset.y,
                        viewportWidthPx = viewportSize.width.toFloat(),
                        viewportHeightPx = viewportSize.height.toFloat(),
                        camera = camera,
                        tileSizePx = tileSizePx
                    )
                    suppressNextAutoFit = true
                    currentOnPinMoved(tapped, currentPinMode)
                }
            }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds()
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

            // 5. Online Captains Markers (skipping assigned live captain so markers don't double-render)
            val capRadius = 11.dp.toPx()
            onlineCaptains.forEach { cap ->
                val isAssignedSame = !activeCaptainId.isNullOrBlank() && cap.captainId == activeCaptainId
                if (isAssignedSame) return@forEach
                val pt = toScreen(cap.lat, cap.lng)
                if (pt.x in -40f..(w + 40f) && pt.y in -40f..(h + 40f)) {
                    val accent = when (cap.vehicleType.uppercase()) {
                        "BIKE" -> Color(0xFFF59E0B)
                        "E_RICKSHAW" -> Color(0xFF10B981)
                        "AUTO" -> Color(0xFFFBBF24)
                        else -> Color(0xFF38BDF8)
                    }
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.22f),
                        radius = capRadius + 2.dp.toPx(),
                        center = Offset(pt.x, pt.y + 2.dp.toPx())
                    )
                    drawCircle(color = Color(0xFF111827), radius = capRadius, center = pt)
                    drawCircle(
                        color = accent,
                        radius = capRadius,
                        center = pt,
                        style = Stroke(width = 2.4.dp.toPx())
                    )
                    drawCircle(color = accent, radius = 4.dp.toPx(), center = pt)
                }
            }

            // 6. Pickup Marker ("P" or Red Destination Teardrop Pin)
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
                    if (interactivePins && pinMode == PinSelectionMode.PICKUP) {
                        drawCircle(
                            color = Color(0xFF10B981).copy(alpha = 0.28f),
                            radius = r + 7.dp.toPx(),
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

            // 7. Drop Marker ("D" or Red Destination Pin + Optional "Drop location" badge)
            dropLatLng?.let { d ->
                val pt = toScreen(d.latitude, d.longitude)
                if (useRedDestinationPinForDrop) {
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
                    if (interactivePins && pinMode == PinSelectionMode.DROP) {
                        drawCircle(
                            color = Color(0xFFF59E0B).copy(alpha = 0.30f),
                            radius = r + 7.dp.toPx(),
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

            // 7b. Precision Floating Center Pin & Crosshair when panning map to pinpoint exact house/road
            if (interactivePins && pinMode != PinSelectionMode.NONE) {
                val cx = w / 2f
                val cy = h / 2f
                val isPickupPin = pinMode == PinSelectionMode.PICKUP
                val reticleColor = if (isPickupPin) Color(0xFF10B981) else Color(0xFFF59E0B)
                val pinHeadRadius = 12.dp.toPx()
                val pinStemHeight = 14.dp.toPx()
                val pinHeadCenterY = cy - pinStemHeight - pinHeadRadius

                // Ground target dot & crosshair at exact center coordinate
                drawCircle(
                    color = Color.Black.copy(alpha = 0.35f),
                    radius = 5.dp.toPx(),
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = reticleColor,
                    radius = 3.dp.toPx(),
                    center = Offset(cx, cy)
                )
                val armLen = 7.dp.toPx()
                drawLine(Color.White.copy(alpha = 0.85f), Offset(cx - armLen, cy), Offset(cx + armLen, cy), strokeWidth = 2.6.dp.toPx())
                drawLine(Color.White.copy(alpha = 0.85f), Offset(cx, cy - armLen), Offset(cx, cy + armLen), strokeWidth = 2.6.dp.toPx())
                drawLine(reticleColor, Offset(cx - armLen, cy), Offset(cx + armLen, cy), strokeWidth = 1.6.dp.toPx())
                drawLine(reticleColor, Offset(cx, cy - armLen), Offset(cx, cy + armLen), strokeWidth = 1.6.dp.toPx())

                // Vertical pin stem pointing straight to exact (cx, cy)
                drawLine(
                    color = Color(0xFF0F172A),
                    start = Offset(cx, pinHeadCenterY + pinHeadRadius - 1.dp.toPx()),
                    end = Offset(cx, cy - 2.dp.toPx()),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
                // Pin head badge ("P" / "D")
                drawCircle(
                    color = Color.Black.copy(alpha = 0.28f),
                    radius = pinHeadRadius + 1.5.dp.toPx(),
                    center = Offset(cx, pinHeadCenterY + 2.dp.toPx())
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
                    style = Stroke(width = 2.4.dp.toPx())
                )
                drawIntoCanvas { canvas ->
                    pinTextPaint.color = if (isPickupPin) android.graphics.Color.WHITE else android.graphics.Color.parseColor("#111827")
                    val baseline = pinHeadCenterY - (pinTextPaint.descent() + pinTextPaint.ascent()) / 2f
                    canvas.nativeCanvas.drawText(if (isPickupPin) "P" else "D", cx, baseline, pinTextPaint)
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
                    // User's live tracking view: pulsing radar + directional vehicle badge + LIVE pill
                    val r = 16.dp.toPx()
                    val accent = when (activeCaptainVehicleType?.uppercase()) {
                        "BIKE" -> Color(0xFFF59E0B)
                        "E_RICKSHAW" -> Color(0xFF10B981)
                        "AUTO" -> Color(0xFFFBBF24)
                        else -> Color(0xFF38BDF8)
                    }
                    val pulseR = r + 4.dp.toPx() + 14.dp.toPx() * radarPulse
                    val pulseAlpha = 0.36f * (1f - radarPulse)
                    drawCircle(
                        color = Color(0xFF10B981).copy(alpha = pulseAlpha),
                        radius = pulseR,
                        center = pt
                    )
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.28f),
                        radius = r + 1.8.dp.toPx(),
                        center = Offset(pt.x, pt.y + 2.dp.toPx())
                    )
                    drawCircle(color = Color(0xFF0F172A), radius = r, center = pt)
                    drawCircle(
                        color = accent,
                        radius = r,
                        center = pt,
                        style = Stroke(width = 2.8.dp.toPx())
                    )
                    if (effectiveBearing != null) {
                        val rad = Math.toRadians(effectiveBearing)
                        val tipLen = 8.5.dp.toPx()
                        val tailLen = 5.5.dp.toPx()
                        val wingLen = 5.5.dp.toPx()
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
                            pt.x - (tailLen * 0.4f) * sinA,
                            pt.y + (tailLen * 0.4f) * cosA
                        )
                        val arrowPath = Path().apply {
                            moveTo(tip.x, tip.y)
                            lineTo(rightWing.x, rightWing.y)
                            lineTo(notch.x, notch.y)
                            lineTo(leftWing.x, leftWing.y)
                            close()
                        }
                        drawPath(arrowPath, color = accent)
                    } else {
                        drawCircle(color = Color.White, radius = 5.dp.toPx(), center = pt)
                    }

                    val badgeText = if (activeCaptainLabel.isNotBlank()) {
                        "$activeCaptainLabel • LIVE"
                    } else {
                        "LIVE"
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
                    Text(
                        text = "Bijnor District Geo-Fence",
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
                    Text(
                        text = if (isSatellite) "Hybrid" else "Street",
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
                    camera = camera.copy(
                        zoom = (camera.zoom + 1.0).coerceIn(
                            MercatorMapProjection.MIN_ZOOM,
                            MercatorMapProjection.MAX_ZOOM
                        )
                    )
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
                    camera = camera.copy(
                        zoom = (camera.zoom - 1.0).coerceIn(
                            MercatorMapProjection.MIN_ZOOM,
                            MercatorMapProjection.MAX_ZOOM
                        )
                    )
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
                Text(
                    text = if (isSatellite) "HD Hybrid Map" else "HD Street Map",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }

        if (interactivePins && pinMode != PinSelectionMode.NONE) {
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
                        currentOnPinMoved(
                            GeoPoint(camera.centerLat, camera.centerLng),
                            currentPinMode
                        )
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
                            contentDescription = "Pin Center Location",
                            tint = if (pinMode == PinSelectionMode.PICKUP) SawariEmerald else SawariAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (pinMode == PinSelectionMode.PICKUP) {
                                "Pin Pickup Here"
                            } else {
                                "Pin Drop Here"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.ExtraBold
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
                            Text(
                                text = "Route",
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
