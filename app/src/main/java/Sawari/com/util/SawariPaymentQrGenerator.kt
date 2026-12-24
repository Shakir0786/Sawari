package Sawari.com.util

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/**
 * Generates Razorpay Payment Gateway QR payloads and bitmaps for Sawari ride & service bills.
 * Uses dynamic Razorpay gateway QR/payment-link URLs when backend QR creation is configured,
 * or a Sawari Razorpay Checkout deep-link payload — with zero hardcoded UPI IDs.
 */
object SawariPaymentQrGenerator {

    fun buildRazorpayGatewayQrPayload(
        referenceId: String,
        amountInr: Long,
        gatewayQrPayload: String? = null,
        orderId: String? = null
    ): String {
        val dynamicGatewayPayload = gatewayQrPayload?.trim().orEmpty()
        if (dynamicGatewayPayload.isNotEmpty()) {
            return dynamicGatewayPayload
        }
        val safeAmount = amountInr.coerceAtLeast(1L)
        val shortTag = referenceId.trim().replace(Regex("[^A-Za-z0-9_-]"), "").takeLast(16).ifBlank { "ORDER" }
        val base = "sawari://pay/razorpay?ref=${encodeParam(shortTag)}&amount=$safeAmount&currency=INR"
        val cleanOrder = orderId?.trim().orEmpty()
        return if (cleanOrder.isNotEmpty()) {
            "$base&orderId=${encodeParam(cleanOrder)}"
        } else {
            base
        }
    }

    fun generateQrBitmap(
        payload: String,
        sizePx: Int = 512
    ): Bitmap? {
        if (payload.isBlank() || sizePx <= 0) return null
        return runCatching {
            val hints = mapOf(
                EncodeHintType.CHARACTER_SET to "UTF-8",
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
                EncodeHintType.MARGIN to 2
            )
            val bitMatrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val width = bitMatrix.width
            val height = bitMatrix.height
            val pixels = IntArray(width * height)
            for (y in 0 until height) {
                val offset = y * width
                for (x in 0 until width) {
                    pixels[offset + x] = if (bitMatrix[x, y]) Color.BLACK else Color.WHITE
                }
            }
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, width, 0, 0, width, height)
            }
        }.getOrNull()
    }

    private fun encodeParam(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.name()).replace("+", "%20")
}
