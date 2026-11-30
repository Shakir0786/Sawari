package Sawari.com.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Compresses KYC images (Aadhaar, Driving License, RC, Live Selfie) to low-resolution
 * JPEG (max-width 600px, quality 50 / 0.5) and converts directly to Base64 strings
 * for database persistence without using Firebase Storage.
 */
object ImageCompressor {
    private const val MAX_WIDTH_PX = 600
    private const val INITIAL_JPEG_QUALITY = 50 // 0.5 quality
    private const val MAX_BASE64_LENGTH = 165_000

    suspend fun compressUriToBase64(context: Context, uri: Uri): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, boundsOptions)
                }

                var sampleSize = 1
                if (boundsOptions.outWidth > MAX_WIDTH_PX) {
                    while (boundsOptions.outWidth / (sampleSize * 2) >= MAX_WIDTH_PX) {
                        sampleSize *= 2
                    }
                }

                val decodeOptions = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                }
                val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOptions)
                } ?: return@withContext Result.failure(IllegalStateException("Unable to decode selected image."))

                compressBitmapInternal(decoded)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun compressBitmapToBase64(bitmap: Bitmap): Result<String> =
        withContext(Dispatchers.IO) {
            compressBitmapInternal(bitmap)
        }

    private fun compressBitmapInternal(source: Bitmap): Result<String> {
        return try {
            val scaled = if (source.width > MAX_WIDTH_PX) {
                val ratio = MAX_WIDTH_PX.toFloat() / source.width.toFloat()
                val targetHeight = max(1, (source.height * ratio).roundToInt())
                Bitmap.createScaledBitmap(source, MAX_WIDTH_PX, targetHeight, true)
            } else {
                source
            }

            var quality = INITIAL_JPEG_QUALITY
            var encoded: String
            do {
                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                val bytes = out.toByteArray()
                encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
                quality -= 10
            } while (encoded.length > MAX_BASE64_LENGTH && quality >= 20)

            if (scaled != source) {
                scaled.recycle()
            }
            Result.success(encoded)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun decodeBase64ToBitmap(base64: String): Bitmap? {
        if (base64.isBlank()) return null
        return try {
            val clean = base64.substringAfter("base64,", base64)
            val bytes = Base64.decode(clean, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }
}
