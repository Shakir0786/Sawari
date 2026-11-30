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
 * Lightweight, memory-bounded asynchronous tile fetcher & in-memory LRU cache for
 * OpenStreetMap Street tiles and Esri World Imagery Satellite tiles.
 * Avoids Chromium/WebView disk cache backends completely while keeping tile memory small
 * via RGB_565 decoding (~128 KB per 256x256 tile).
 */
object MapTileCache {
    private const val MAX_CACHED_TILES = 128
    private const val USER_AGENT = "SawariAndroidApp/1.0 (BijnorRideHailing)"
    private const val CONNECT_TIMEOUT_MS = 6_000
    private const val READ_TIMEOUT_MS = 8_000

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val concurrencyGate = Semaphore(permits = 6)

    private val cache = object : LruCache<String, ImageBitmap>(MAX_CACHED_TILES) {}
    private val inFlight = ConcurrentHashMap<String, Boolean>()
    private val failedUntilMs = ConcurrentHashMap<String, Long>()

    private val _tileVersion = MutableStateFlow(0)
    val tileVersion: StateFlow<Int> = _tileVersion.asStateFlow()

    fun tileKey(isSatellite: Boolean, z: Int, x: Int, y: Int): String =
        "${if (isSatellite) "sat" else "osm"}_${z}_${x}_${y}"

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
                        failedUntilMs[key] = System.currentTimeMillis() + 15_000L
                    }
                }
            } catch (_: Exception) {
                failedUntilMs[key] = System.currentTimeMillis() + 15_000L
            } finally {
                inFlight.remove(key)
            }
        }
    }

    private fun downloadTileBitmap(isSatellite: Boolean, z: Int, x: Int, y: Int): Bitmap? {
        val urlString = if (isSatellite) {
            "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/$z/$y/$x"
        } else {
            "https://tile.openstreetmap.org/$z/$x/$y.png"
        }
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                requestMethod = "GET"
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "image/png,image/jpeg,image/*")
                instanceFollowRedirects = true
            }
            if (conn.responseCode != HttpURLConnection.HTTP_OK) return null
            val options = BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.RGB_565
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
