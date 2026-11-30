package Sawari.com.util

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import Sawari.com.model.RideStatus
import Sawari.com.model.SawariRide
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Pure formatter for WhatsApp / SMS Live Trip Share messages containing live GPS tracking link,
 * Captain details, vehicle registration number, and Pickup -> Drop route.
 */
fun buildLiveRideShareMessage(
    ride: SawariRide,
    liveLat: Double,
    liveLng: Double
): String {
    val cleanLat = if (liveLat != 0.0) liveLat else ride.pickupLat
    val cleanLng = if (liveLng != 0.0) liveLng else ride.pickupLng
    val mapsUrl = "https://maps.google.com/?q=$cleanLat,$cleanLng"
    val statusText = when (ride.status) {
        RideStatus.REACHED_DROP.wireValue -> "Reached Drop Location"
        RideStatus.ONGOING.wireValue -> "Ride In Progress"
        RideStatus.ACCEPTED.wireValue -> if (ride.arrivedAtPickupAt > 0L) "Captain Arrived at Pickup" else "Captain On The Way"
        else -> "Active Ride"
    }
    val captainLabel = ride.captainName.ifBlank { "Sawari Captain" }
    val vehicleLabel = listOf(ride.vehicleType, ride.captainVehicleNumber)
        .filter { it.isNotBlank() }
        .joinToString(" • ")
    val pickupLabel = ride.pickupAddress.ifBlank { "Pickup Point" }
    val dropLabel = ride.dropAddress.ifBlank { "Drop Point" }

    return buildString {
        appendLine("🚕 Sawari Live Ride Tracking")
        appendLine("Status: $statusText")
        appendLine("Passenger: ${ride.passengerName.ifBlank { "Sawari Rider" }}")
        appendLine("Captain: $captainLabel${if (ride.captainPhone.isNotBlank()) " (${ride.captainPhone})" else ""}")
        if (vehicleLabel.isNotBlank()) {
            appendLine("Vehicle: $vehicleLabel")
        }
        appendLine("Pickup: $pickupLabel")
        appendLine("Drop: $dropLabel")
        appendLine("Live GPS Location: $mapsUrl")
        append("Track my Sawari trip safely.")
    }
}

/**
 * Shares the live ride details directly to WhatsApp if installed (when [preferWhatsApp] is true),
 * seamlessly falling back to the standard Android share chooser for SMS/Telegram/any app.
 */
fun shareLiveRideLocation(
    context: Context,
    ride: SawariRide,
    liveLat: Double,
    liveLng: Double,
    preferWhatsApp: Boolean = true
) {
    val message = buildLiveRideShareMessage(ride, liveLat, liveLng)
    if (preferWhatsApp) {
        val whatsappPackages = listOf("com.whatsapp", "com.whatsapp.w4b")
        for (pkg in whatsappPackages) {
            val waIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
                setPackage(pkg)
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(waIntent)
                return
            } catch (_: ActivityNotFoundException) {
                // Try next package or fall back to generic share sheet
            }
        }
    }

    val chooser = Intent.createChooser(
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Sawari Live Ride Location")
            putExtra(Intent.EXTRA_TEXT, message)
        },
        "Share Live Ride Status"
    ).apply {
        if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(chooser)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "No sharing app found on this device.", Toast.LENGTH_SHORT).show()
    }
}

/**
 * Pure text summary of a completed Sawari Ride Receipt / Invoice.
 */
fun buildRideReceiptText(ride: SawariRide): String {
    val fmt = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
    val dateStr = if (ride.createdAt > 0L) fmt.format(Date(ride.createdAt)) else "Completed Trip"
    val shortId = ride.id.takeLast(8).uppercase(Locale.getDefault()).ifBlank { "TRIP" }
    val baseFare = (ride.totalRideFareInr - ride.waitingChargeInr).coerceAtLeast(0L)
    val totalPaid = (ride.fareInr + ride.tipInr).coerceAtLeast(0L)

    return buildString {
        appendLine("🧾 SAWARI RIDE RECEIPT #$shortId")
        appendLine("Date: $dateStr")
        appendLine("Passenger: ${ride.passengerName.ifBlank { "Sawari Rider" }}")
        appendLine("Captain: ${ride.captainName.ifBlank { "Sawari Captain" }} (${ride.captainVehicleNumber.ifBlank { ride.vehicleType }})")
        appendLine("Pickup: ${ride.pickupAddress}")
        appendLine("Drop: ${ride.dropAddress}")
        if (ride.distanceKm > 0.0) {
            appendLine("Distance: ${String.format(Locale.US, "%.1f", ride.distanceKm)} km")
        }
        appendLine("----------------------------")
        appendLine("Ride Fare: ₹$baseFare")
        if (ride.waitingChargeInr > 0L) appendLine("Waiting Charge: +₹${ride.waitingChargeInr}")
        if (ride.platformFeeInr > 0L) appendLine("Platform Fee (incl.): ₹${ride.platformFeeInr}")
        if (ride.discountInr > 0L) appendLine("Promo Discount (${ride.promoCode}): -₹${ride.discountInr}")
        if (ride.walletPaidAmount > 0L) appendLine("Paid via Sawari Wallet: ₹${ride.walletPaidAmount}")
        if (ride.effectiveCashToPayInr > 0L) appendLine("Paid Cash / UPI: ₹${ride.effectiveCashToPayInr}")
        if (ride.tipInr > 0L) appendLine("Captain Tip: ₹${ride.tipInr}")
        appendLine("----------------------------")
        appendLine("Total Paid: ₹$totalPaid")
        append("Thank you for riding with Sawari!")
    }
}

/**
 * Generates a crisp PDF invoice inside `context.cacheDir/receipts/` and shares it via
 * Android FileProvider (zero storage permissions required), falling back to text share if needed.
 */
fun generateAndShareRideReceiptPdf(
    context: Context,
    ride: SawariRide,
    onResultMessage: (String) -> Unit = {}
) {
    val pdfFile = runCatching { createRideReceiptPdfFile(context, ride) }.getOrNull()
    if (pdfFile != null && pdfFile.exists()) {
        val uriResult = runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
        }.getOrNull()
        if (uriResult != null) {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uriResult)
                putExtra(Intent.EXTRA_SUBJECT, "Sawari Ride Receipt #${ride.id.takeLast(8).uppercase(Locale.getDefault())}")
                putExtra(Intent.EXTRA_TEXT, buildRideReceiptText(ride))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Share Ride Receipt (PDF)").apply {
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(chooser)
                return
            } catch (_: ActivityNotFoundException) {
                // Fall back to plain text share below
            }
        }
    }

    // Fallback: share plain-text receipt
    val fallbackIntent = Intent.createChooser(
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Sawari Ride Receipt")
            putExtra(Intent.EXTRA_TEXT, buildRideReceiptText(ride))
        },
        "Share Ride Receipt"
    ).apply {
        if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(fallbackIntent)
    } catch (_: ActivityNotFoundException) {
        onResultMessage("Unable to open share sheet on this device.")
    }
}

private fun createRideReceiptPdfFile(context: Context, ride: SawariRide): File {
    val receiptsDir = File(context.cacheDir, "receipts").apply { mkdirs() }
    val safeId = ride.id.filter { it.isLetterOrDigit() }.takeLast(10).ifBlank { System.currentTimeMillis().toString() }
    val outFile = File(receiptsDir, "Sawari_Receipt_$safeId.pdf")

    val pdf = PdfDocument()
    try {
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = pdf.startPage(pageInfo)
        val canvas = page.canvas

        val headerBg = Paint().apply { color = AndroidColor.parseColor("#0F172A") }
        val accentPaint = Paint().apply { color = AndroidColor.parseColor("#F59E0B") }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.WHITE
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#FDE68A")
            textSize = 12f
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#0F172A")
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#334155")
            textSize = 12f
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#0F172A")
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val totalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#059669")
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val dividerPaint = Paint().apply {
            color = AndroidColor.parseColor("#CBD5E1")
            strokeWidth = 1f
        }

        // Top Banner
        canvas.drawRect(0f, 0f, 595f, 110f, headerBg)
        canvas.drawRect(0f, 106f, 595f, 112f, accentPaint)
        canvas.drawText("SAWARI RIDE RECEIPT", 40f, 54f, titlePaint)
        val fmt = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
        val dateText = if (ride.createdAt > 0L) fmt.format(Date(ride.createdAt)) else fmt.format(Date())
        canvas.drawText("Receipt #${safeId.uppercase(Locale.getDefault())}  •  $dateText", 40f, 82f, subtitlePaint)

        var y = 152f
        canvas.drawText("TRIP DETAILS", 40f, y, sectionPaint)
        y += 24f

        fun drawRow(label: String, value: String) {
            canvas.drawText(label, 40f, y, bodyPaint)
            canvas.drawText(value.take(48), 555f, y, valuePaint)
            y += 22f
        }

        drawRow("Passenger", ride.passengerName.ifBlank { "Sawari Rider" })
        drawRow("Captain", ride.captainName.ifBlank { "Sawari Captain" })
        drawRow("Vehicle", listOf(ride.vehicleType, ride.captainVehicleNumber).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { "Sawari Vehicle" })
        if (ride.distanceKm > 0.0) {
            drawRow("Distance", "${String.format(Locale.US, "%.1f", ride.distanceKm)} km")
        }
        y += 8f
        canvas.drawLine(40f, y, 555f, y, dividerPaint)
        y += 24f

        canvas.drawText("ROUTE", 40f, y, sectionPaint)
        y += 22f
        canvas.drawText("Pickup: ${ride.pickupAddress.take(72)}", 40f, y, bodyPaint)
        y += 20f
        canvas.drawText("Drop:   ${ride.dropAddress.take(72)}", 40f, y, bodyPaint)
        y += 26f
        canvas.drawLine(40f, y, 555f, y, dividerPaint)
        y += 28f

        canvas.drawText("FARE BREAKDOWN", 40f, y, sectionPaint)
        y += 24f

        val baseFare = (ride.totalRideFareInr - ride.waitingChargeInr).coerceAtLeast(0L)
        drawRow("Base & Distance Fare", "₹$baseFare")
        if (ride.waitingChargeInr > 0L) drawRow("Waiting Charge", "+₹${ride.waitingChargeInr}")
        if (ride.platformFeeInr > 0L) drawRow("Platform Fee (included)", "₹${ride.platformFeeInr}")
        if (ride.discountInr > 0L) drawRow("Promo Discount (${ride.promoCode})", "-₹${ride.discountInr}")
        if (ride.walletPaidAmount > 0L) drawRow("Paid via Sawari Wallet", "₹${ride.walletPaidAmount}")
        if (ride.effectiveCashToPayInr > 0L) drawRow("Paid Cash / UPI", "₹${ride.effectiveCashToPayInr}")
        if (ride.tipInr > 0L) drawRow("Captain Tip", "+₹${ride.tipInr}")

        y += 10f
        canvas.drawLine(40f, y, 555f, y, dividerPaint)
        y += 32f

        val totalPaid = (ride.fareInr + ride.tipInr).coerceAtLeast(0L)
        canvas.drawText("TOTAL PAID", 40f, y, sectionPaint)
        canvas.drawText("₹$totalPaid", 555f, y, totalPaint)

        y += 50f
        canvas.drawText("Thank you for riding with Sawari • Bijnor District Mobility", 40f, y, bodyPaint)

        pdf.finishPage(page)
        FileOutputStream(outFile).use { fos -> pdf.writeTo(fos) }
    } finally {
        pdf.close()
    }
    return outFile
}

/**
 * Safely opens Google Maps navigation directly to a Demand Hotspot coordinate.
 */
fun navigateToHotspotInMaps(context: Context, lat: Double, lng: Double, label: String) {
    val uri = Uri.parse("google.navigation:q=$lat,$lng")
    val navIntent = Intent(Intent.ACTION_VIEW, uri).apply {
        setPackage("com.google.android.apps.maps")
        if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(navIntent)
    } catch (_: ActivityNotFoundException) {
        val webIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$lat,$lng&query=${Uri.encode(label)}")
        ).apply {
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(webIntent) }
    }
}

/**
 * Opens Google Maps turn-by-turn navigation directly to exact pinned coordinates (or falls back
 * to Bijnor address search for legacy bookings without saved lat/lng).
 */
fun launchMapNavigation(
    context: Context,
    lat: Double,
    lng: Double,
    fallbackAddress: String = "",
    label: String = ""
) {
    val hasValidCoords = lat != 0.0 && lng != 0.0
    val navUri = if (hasValidCoords) {
        Uri.parse("google.navigation:q=$lat,$lng&mode=d")
    } else {
        val query = listOf(fallbackAddress.trim(), "Bijnor, Uttar Pradesh")
            .filter { it.isNotBlank() }
            .joinToString(", ")
        Uri.parse("google.navigation:q=${Uri.encode(query)}&mode=d")
    }
    val mapsIntent = Intent(Intent.ACTION_VIEW, navUri).apply {
        setPackage("com.google.android.apps.maps")
        if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(mapsIntent)
    } catch (_: ActivityNotFoundException) {
        val fallbackUri = if (hasValidCoords) {
            Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$lat,$lng&query=${Uri.encode(label.ifBlank { fallbackAddress })}")
        } else {
            Uri.parse("https://www.google.com/maps/dir/?api=1&destination=${Uri.encode("$fallbackAddress, Bijnor, Uttar Pradesh")}")
        }
        val webIntent = Intent(Intent.ACTION_VIEW, fallbackUri).apply {
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(webIntent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "Google Maps app not installed", Toast.LENGTH_SHORT).show()
        }
    }
}
