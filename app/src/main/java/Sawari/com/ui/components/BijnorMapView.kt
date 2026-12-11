package Sawari.com.ui.components

import android.graphics.Paint
import android.graphics.Typeface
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
    activeCaptainLocation: GeoPoint? = null,
    activeCaptainVehicleType: String? = null,
    activeCaptainLabel: String = "",
    cameraFocusTarget: GeoPoint? = null,
    cameraFocusZoom: Double = MercatorMapProjection.DETAIL_PIN_ZOOM,
    cameraFocusSeq: Int = 0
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

    // Fit camera bounds automatically on live ride tracking, or when user explicitly taps "Route"
    LaunchedEffect(pickupLatLng, dropLatLng, routePoints, viewportSize, fitRouteSeq) {
        if (pickupLatLng != null && dropLatLng != null && viewportSize.width > 0 && viewportSize.height > 0) {
            val pairKey = "${"%.4f".format(pickupLatLng.latitude)},${"%.4f".format(pickupLatLng.longitude)}|" +
                "${"%.4f".format(dropLatLng.latitude)},${"%.4f".format(dropLatLng.longitude)}"
            val explicitFit = fitRouteSeq > 0
            // While interactively picking pins, preserve the zoomed-in house/street focus unless user taps "Route"
            if (interactivePins && !explicitFit) {
                if (suppressNextAutoFit || cameraFocusSeq > 0) {
                    suppressNextAutoFit = false
                    lastFittedPairKey = pairKey
                    return@LaunchedEffect
                }
            }
            if (pairKey != lastFittedPairKey || explicitFit) {
                lastFittedPairKey = pairKey
                val fitPoints = buildList {
                    if (routePoints.size >= 2) {
                        addAll(routePoints)
                    } else {
                        add(pickupLatLng)
                        add(dropLatLng)
                    }
                    activeCaptainLocation?.let { add(it) }
                }
                MercatorMapProjection.computeFitBoundsCamera(
                    points = fitPoints,
                    viewportWidthPx = viewportSize.width.toFloat(),
                    viewportHeightPx = viewportSize.height.toFloat(),
                    tileSizePx = tileSizePx,
                    paddingPx = with(density) { 56.dp.toPx() }
                )?.let { fitted ->
                    camera = fitted
                }
            }
        } else if (pickupLatLng == null || dropLatLng == null) {
            lastFittedPairKey = ""
        }
    }

    // Explicit GPS recenter trigger (zooms directly to crisp house/road level)
    LaunchedEffect(recenterSeq) {
        if (recenterSeq > 0) {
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

            // 5. Online Captains Markers
            val capRadius = 11.dp.toPx()
            onlineCaptains.forEach { cap ->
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

            // 6. Pickup Marker ("P")
            pickupLatLng?.let { p ->
                val pt = toScreen(p.latitude, p.longitude)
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
            }

            // 7. Drop Marker ("D")
            dropLatLng?.let { d ->
                val pt = toScreen(d.latitude, d.longitude)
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

            // 8. Active Assigned Captain Live GPS Marker
            activeCaptainLocation?.let { c ->
                val pt = toScreen(c.latitude, c.longitude)
                val r = 15.dp.toPx()
                val accent = when (activeCaptainVehicleType?.uppercase()) {
                    "BIKE" -> Color(0xFFF59E0B)
                    "E_RICKSHAW" -> Color(0xFF10B981)
                    "AUTO" -> Color(0xFFFBBF24)
                    else -> Color(0xFF38BDF8)
                }
                drawCircle(color = Color(0xFF10B981).copy(alpha = 0.28f), radius = r + 8.dp.toPx(), center = pt)
                drawCircle(color = Color(0xFF059669), radius = r, center = pt)
                drawCircle(
                    color = accent,
                    radius = r,
                    center = pt,
                    style = Stroke(width = 2.8.dp.toPx())
                )
                drawCircle(color = Color.White, radius = 5.dp.toPx(), center = pt)

                val badgeText = activeCaptainLabel.ifBlank { "LIVE" }
                drawIntoCanvas { canvas ->
                    val textW = labelTextPaint.measureText(badgeText)
                    val padH = 6.dp.toPx()
                    val padV = 3.dp.toPx()
                    val rectTop = pt.y + r + 4.dp.toPx()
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

        // Top-left Bijnor Boundary Pill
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

        // Right-side Map Controls (Satellite/Street Toggle + GPS + Zoom)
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

        // Bottom-end compact tile attribution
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
