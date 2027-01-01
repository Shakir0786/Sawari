package Sawari.com.geo

import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sinh

data class WorldPoint(val x: Double, val y: Double)

data class TileCoord(val z: Int, val x: Int, val y: Int)

data class CameraPosition(
    val centerLat: Double,
    val centerLng: Double,
    val zoom: Double
)

/**
 * Pure Web Mercator (EPSG:3857) Slippy Map projection utilities used by Sawari's native
 * Jetpack Compose interactive map. Eliminates WebView/Chromium dependencies while preserving
 * exact OpenStreetMap & Esri tile alignment and tap-to-coordinate accuracy.
 */
object MercatorMapProjection {
    const val BASE_TILE_DP = 256.0
    const val MIN_ZOOM = 9.5
    const val OUTSTATION_MIN_ZOOM = 6.0
    const val MAX_ZOOM = 20.5
    const val MAX_TILE_Z = 20
    const val DEFAULT_ZOOM = 11.2
    const val DETAIL_PIN_ZOOM = 17.8

    private const val MAX_MERCATOR_LAT = 85.05112878
    private const val CLAMP_MIN_LAT = 29.00
    private const val CLAMP_MAX_LAT = 29.76
    private const val CLAMP_MIN_LNG = 77.98
    private const val CLAMP_MAX_LNG = 78.90
    private const val INDIA_MIN_LAT = 6.5
    private const val INDIA_MAX_LAT = 37.1
    private const val INDIA_MIN_LNG = 68.0
    private const val INDIA_MAX_LNG = 97.5

    fun worldSizePx(zoom: Double, tileSizePx: Double): Double =
        tileSizePx * 2.0.pow(zoom)

    fun latLngToWorldPx(
        lat: Double,
        lng: Double,
        zoom: Double,
        tileSizePx: Double
    ): WorldPoint {
        val worldSize = worldSizePx(zoom, tileSizePx)
        val clampedLat = lat.coerceIn(-MAX_MERCATOR_LAT, MAX_MERCATOR_LAT)
        val x = ((lng + 180.0) / 360.0) * worldSize
        val sinLat = sin(Math.toRadians(clampedLat))
        val y = (0.5 - ln((1.0 + sinLat) / (1.0 - sinLat)) / (4.0 * PI)) * worldSize
        return WorldPoint(x, y)
    }

    fun worldPxToLatLng(
        x: Double,
        y: Double,
        zoom: Double,
        tileSizePx: Double
    ): GeoPoint {
        val worldSize = worldSizePx(zoom, tileSizePx).coerceAtLeast(1.0)
        val lng = (x / worldSize) * 360.0 - 180.0
        val n = PI - 2.0 * PI * (y / worldSize)
        val lat = Math.toDegrees(atan(sinh(n)))
        return GeoPoint(
            latitude = lat.coerceIn(-MAX_MERCATOR_LAT, MAX_MERCATOR_LAT),
            longitude = lng.coerceIn(-180.0, 180.0)
        )
    }

    fun clampToBijnorBounds(lat: Double, lng: Double): GeoPoint = GeoPoint(
        latitude = lat.coerceIn(CLAMP_MIN_LAT, CLAMP_MAX_LAT),
        longitude = lng.coerceIn(CLAMP_MIN_LNG, CLAMP_MAX_LNG)
    )

    fun clampToIndiaBounds(lat: Double, lng: Double): GeoPoint = GeoPoint(
        latitude = lat.coerceIn(INDIA_MIN_LAT, INDIA_MAX_LAT),
        longitude = lng.coerceIn(INDIA_MIN_LNG, INDIA_MAX_LNG)
    )

    fun panCameraByPixels(
        camera: CameraPosition,
        panDxPx: Float,
        panDyPx: Float,
        tileSizePx: Double,
        unrestrictedPan: Boolean = false
    ): CameraPosition {
        val centerWorld = latLngToWorldPx(camera.centerLat, camera.centerLng, camera.zoom, tileSizePx)
        val nextLatLng = worldPxToLatLng(
            x = centerWorld.x - panDxPx,
            y = centerWorld.y - panDyPx,
            zoom = camera.zoom,
            tileSizePx = tileSizePx
        )
        val clamped = if (unrestrictedPan) {
            clampToIndiaBounds(nextLatLng.latitude, nextLatLng.longitude)
        } else {
            clampToBijnorBounds(nextLatLng.latitude, nextLatLng.longitude)
        }
        return camera.copy(centerLat = clamped.latitude, centerLng = clamped.longitude)
    }

    fun screenToLatLng(
        screenX: Float,
        screenY: Float,
        viewportWidthPx: Float,
        viewportHeightPx: Float,
        camera: CameraPosition,
        tileSizePx: Double
    ): GeoPoint {
        val centerWorld = latLngToWorldPx(camera.centerLat, camera.centerLng, camera.zoom, tileSizePx)
        val worldX = centerWorld.x + (screenX - viewportWidthPx / 2.0)
        val worldY = centerWorld.y + (screenY - viewportHeightPx / 2.0)
        return worldPxToLatLng(worldX, worldY, camera.zoom, tileSizePx)
    }

    fun visibleTiles(
        camera: CameraPosition,
        viewportWidthPx: Float,
        viewportHeightPx: Float,
        tileSizePx: Double
    ): List<TileCoord> {
        if (viewportWidthPx <= 0f || viewportHeightPx <= 0f) return emptyList()
        val tileZ = floor(camera.zoom).toInt().coerceIn(9, MAX_TILE_Z)
        val maxIdx = (1 shl tileZ) - 1
        val renderedTilePx = tileSizePx * 2.0.pow(camera.zoom - tileZ)
        val centerWorld = latLngToWorldPx(camera.centerLat, camera.centerLng, camera.zoom, tileSizePx)
        val left = centerWorld.x - viewportWidthPx / 2.0
        val top = centerWorld.y - viewportHeightPx / 2.0
        val right = centerWorld.x + viewportWidthPx / 2.0
        val bottom = centerWorld.y + viewportHeightPx / 2.0

        val minTx = floor(left / renderedTilePx).toInt().coerceIn(0, maxIdx)
        val maxTx = ceil(right / renderedTilePx).toInt().coerceIn(0, maxIdx)
        val minTy = floor(top / renderedTilePx).toInt().coerceIn(0, maxIdx)
        val maxTy = ceil(bottom / renderedTilePx).toInt().coerceIn(0, maxIdx)

        val result = ArrayList<TileCoord>((maxTx - minTx + 1) * (maxTy - minTy + 1))
        for (ty in minTy..maxTy) {
            for (tx in minTx..maxTx) {
                result.add(TileCoord(tileZ, tx, ty))
            }
        }
        return result
    }

    fun computeFitBoundsCamera(
        points: List<GeoPoint>,
        viewportWidthPx: Float,
        viewportHeightPx: Float,
        tileSizePx: Double,
        paddingPx: Float = 96f,
        maxZoom: Double = 14.5
    ): CameraPosition? {
        if (points.isEmpty()) return null
        val minLat = points.minOf { it.latitude }
        val maxLat = points.maxOf { it.latitude }
        val minLng = points.minOf { it.longitude }
        val maxLng = points.maxOf { it.longitude }
        val center = clampToBijnorBounds((minLat + maxLat) / 2.0, (minLng + maxLng) / 2.0)

        if (viewportWidthPx <= paddingPx * 2f || viewportHeightPx <= paddingPx * 2f) {
            return CameraPosition(center.latitude, center.longitude, 12.2)
        }
        val availW = (viewportWidthPx - paddingPx * 2f).toDouble().coerceAtLeast(64.0)
        val availH = (viewportHeightPx - paddingPx * 2f).toDouble().coerceAtLeast(64.0)

        val nwAtZero = latLngToWorldPx(maxLat, minLng, 0.0, tileSizePx)
        val seAtZero = latLngToWorldPx(minLat, maxLng, 0.0, tileSizePx)
        val spanW = (seAtZero.x - nwAtZero.x).coerceAtLeast(1e-6)
        val spanH = (seAtZero.y - nwAtZero.y).coerceAtLeast(1e-6)

        val zoomW = log2(availW / spanW)
        val zoomH = log2(availH / spanH)
        val bestZoom = minOf(zoomW, zoomH).coerceIn(MIN_ZOOM, maxZoom)
        return CameraPosition(center.latitude, center.longitude, bestZoom)
    }
}
