package Sawari.com.util

import Sawari.com.model.SAWARI_UPI_ID
import Sawari.com.model.SAWARI_UPI_PAYEE_NAME
import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/**
 * Generates exact-amount NPCI UPI payment QR codes for Sawari ride bills so passengers can
 * scan the Captain's screen and pay the exact fare (e.g. ₹100.00) directly to Sawari.
 */
object SawariPaymentQrGenerator {

    fun buildRidePaymentQrPayload(
        rideId: String,
        amountInr: Long,
        payeeVpa: String = SAWARI_UPI_ID,
        payeeName: String = SAWARI_UPI_PAYEE_NAME
    ): String {
        val safeAmount = amountInr.coerceAtLeast(1L)
        val cleanVpa = payeeVpa.trim().ifBlank { SAWARI_UPI_ID }
        val cleanName = encodeParam(payeeName.trim().ifBlank { SAWARI_UPI_PAYEE_NAME })
        val shortRideTag = rideId.trim().replace(Regex("[^A-Za-z0-9]"), "").takeLast(10).ifBlank { "RIDE" }
        val note = encodeParam("Sawari Ride $shortRideTag")
        val tr = encodeParam("SWR$shortRideTag")
        return "upi://pay?pa=$cleanVpa&pn=$cleanName&am=$safeAmount.00&cu=INR&tn=$note&tr=$tr"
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
