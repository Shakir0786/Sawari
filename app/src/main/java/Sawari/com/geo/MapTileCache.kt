package Sawari.com.geo

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

/**
 * High-clarity asynchronous tile fetcher & in-memory LRU cache for Sawari's native Compose map.
 *
 * Uses High-DPI (scale=2) Roadmap (`lyrs=m`) for crisp Indian village names, gullies, roads,
 * and house/building outlines, and High-DPI Hybrid Satellite (`lyrs=y`) for sharp aerial
 * imagery WITH all village, road, and landmark labels overlaid. Automatically falls back to
 * OpenStreetMap / Esri World Imagery if a primary tile endpoint is temporarily unreachable.
 */
object MapTileCache {
    private const val MAX_CACHED_TILES = 160
    private const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/125.0.0.0 Mobile Safari/537.36"
    private const val OSM_USER_AGENT = "SawariAndroidApp/1.0 (BijnorRideHailing)"
    private const val CONNECT_TIMEOUT_MS = 6_000
    private const val READ_TIMEOUT_MS = 8_000

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val concurrencyGate = Semaphore(permits = 8)

    private val cache = object : LruCache<String, ImageBitmap>(MAX_CACHED_TILES) {}
    private val inFlight = ConcurrentHashMap<String, Boolean>()
    private val failedUntilMs = ConcurrentHashMap<String, Long>()

    private val _tileVersion = MutableStateFlow(0)
    val tileVersion: StateFlow<Int> = _tileVersion.asStateFlow()

    fun tileKey(isSatellite: Boolean, z: Int, x: Int, y: Int): String =
        "${if (isSatellite) "hyb2" else "road2"}_${z}_${x}_${y}"

    /**
     * Ordered primary + fallback tile URLs for a given tile coordinate.
     * - Street mode: Google HD Roadmap (all villages, roads & house outlines) -> OSM fallback
     * - Satellite mode: Google HD Hybrid (aerial houses/roads + village labels) -> Esri Imagery fallback
     */
    fun tileUrlsFor(isSatellite: Boolean, z: Int, x: Int, y: Int): List<String> {
        val shard = (x + y) and 3
        return if (isSatellite) {
            listOf(
                "https://mt$shard.google.com/vt/lyrs=y&x=$x&y=$y&z=$z&scale=2&hl=en",
                "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/$z/$y/$x"
            )
        } else {
            listOf(
                "https://mt$shard.google.com/vt/lyrs=m&x=$x&y=$y&z=$z&scale=2&hl=en",
                "https://tile.openstreetmap.org/$z/$x/$y.png"
            )
        }
    }

    fun getCached(isSatellite: Boolean, z: Int, x: Int, y: Int): ImageBitmap? =
        cache.get(tileKey(isSatellite, z, x, y))

    fun requestTile(isSatellite: Boolean, z: Int, x: Int, y: Int) {
        val key = tileKey(isSatellite, z, x, y)
        if (cache.get(key) != null) return
        val now = System.currentTimeMillis()
        val retryAfter = failedUntilMs[key]
        if (retryAfter != null && now < retryAfter) return
        if (inFlight.putIfAbsent(key, true) != null) return

        scope.launch {
            try {
                concurrencyGate.withPermit {
                    val bitmap = downloadTileBitmap(isSatellite, z, x, y)
                    if (bitmap != null) {
                        cache.put(key, bitmap.asImageBitmap())
                        failedUntilMs.remove(key)
                        _tileVersion.value = _tileVersion.value + 1
                    } else {
                        failedUntilMs[key] = System.currentTimeMillis() + 8_000L
                    }
                }
            } catch (_: Exception) {
                failedUntilMs[key] = System.currentTimeMillis() + 8_000L
            } finally {
                inFlight.remove(key)
            }
        }
    }

    private fun downloadTileBitmap(isSatellite: Boolean, z: Int, x: Int, y: Int): Bitmap? {
        val candidates = tileUrlsFor(isSatellite, z, x, y)
        for (urlString in candidates) {
            // OSM standard tiles max out at z=19; skip OSM if z > 19
            if (urlString.contains("openstreetmap.org") && z > 19) continue
            val bmp = fetchSingleUrl(urlString)
            if (bmp != null) return bmp
        }
        return null
    }

    private fun fetchSingleUrl(urlString: String): Bitmap? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                requestMethod = "GET"
                val ua = if (urlString.contains("openstreetmap.org")) OSM_USER_AGENT else USER_AGENT
                setRequestProperty("User-Agent", ua)
                setRequestProperty("Accept", "image/png,image/jpeg,image/webp,image/*")
                instanceFollowRedirects = true
            }
            if (conn.responseCode != HttpURLConnection.HTTP_OK) return null
            val options = BitmapFactory.Options().apply {
                // ARGB_8888 keeps small village names, roads, and house outlines razor-sharp
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            conn.inputStream.use { stream ->
                BitmapFactory.decodeStream(stream, null, options)
            }
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }
}
