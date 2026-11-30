package Sawari.com.util

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.net.Uri
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import Sawari.com.model.SAWARI_UPI_ID
import Sawari.com.model.SAWARI_UPI_PAYEE_NAME
import java.net.URLEncoder
import java.util.Locale

data class InstalledUpiApp(
    val appName: String,
    val packageName: String,
    val activityName: String,
    val iconBitmap: ImageBitmap?
)

enum class UpiPaymentStatus {
    SUCCESS,
    SUBMITTED,
    FAILURE,
    CANCELLED
}

data class UpiPaymentCallbackResult(
    val status: UpiPaymentStatus,
    val utr12Digits: String = "",
    val txnId: String = "",
    val responseMessage: String = ""
)

private val POPULAR_UPI_PACKAGE_PRIORITY = listOf(
    "com.phonepe.app",
    "com.google.android.apps.nbu.paisa.user",
    "net.one97.paytm",
    "in.org.npci.upiapp",
    "in.amazon.mShop.android.shopping",
    "com.dreamplug.androidapp",
    "com.whatsapp",
    "com.naviapp",
    "money.super.payments",
    "com.fampay.in",
    "com.mobikwik_new",
    "com.freecharge.android",
    "com.myairtelapp",
    "com.jio.myjio",
    "com.enstage.wibmo.hdfc"
)

private val EXCLUDED_RESOLVER_PACKAGES = setOf(
    "android",
    "com.android.intentresolver",
    "com.android.systemui"
)

/**
 * Pure-Kotlin NPCI-compliant UPI deep link URI string builder.
 * Preserves '@' unencoded in `pa` (`sawariapp@axl`) and formats `am` to two decimal places
 * (`200.00`) so all Indian UPI apps (PhonePe, GPay, Paytm, BHIM, Amazon Pay, Cred, bank apps)
 * open directly to the pre-filled payment confirmation screen requiring only the Captain's UPI PIN.
 */
fun buildSawariUpiUriString(
    amountInr: Long,
    payeeVpa: String = SAWARI_UPI_ID,
    payeeName: String = SAWARI_UPI_PAYEE_NAME,
    note: String = "Sawari Wallet Add Money",
    txnRef: String = "SAWARI${System.currentTimeMillis()}"
): String {
    val safeAmount = amountInr.coerceAtLeast(1L)
    val formattedAmount = String.format(Locale.US, "%.2f", safeAmount.toDouble())
    val cleanVpa = payeeVpa.trim().ifBlank { SAWARI_UPI_ID }
    val cleanName = encodeUpiParam(payeeName.trim().ifBlank { SAWARI_UPI_PAYEE_NAME })
    val cleanNote = encodeUpiParam(note.trim().ifBlank { "Sawari Wallet Add Money" })
    val cleanRef = txnRef.filter { it.isLetterOrDigit() }.ifBlank { "SAWARI${System.currentTimeMillis()}" }
    return "upi://pay?pa=$cleanVpa&pn=$cleanName&tr=$cleanRef&tn=$cleanNote&am=$formattedAmount&cu=INR"
}

private fun encodeUpiParam(value: String): String =
    URLEncoder.encode(value, "UTF-8").replace("+", "%20")

fun buildSawariUpiUri(
    amountInr: Long,
    payeeVpa: String = SAWARI_UPI_ID,
    payeeName: String = SAWARI_UPI_PAYEE_NAME,
    note: String = "Sawari Wallet Add Money",
    txnRef: String = "SAWARI${System.currentTimeMillis()}"
): Uri = Uri.parse(
    buildSawariUpiUriString(
        amountInr = amountInr,
        payeeVpa = payeeVpa,
        payeeName = payeeName,
        note = note,
        txnRef = txnRef
    )
)

/**
 * Discovers ALL installed UPI apps on the Captain's device that can handle `upi://pay`.
 */
fun queryInstalledUpiApps(context: Context, upiUri: Uri): List<InstalledUpiApp> {
    val pm = context.packageManager
    val baseIntent = Intent(Intent.ACTION_VIEW, upiUri)

    val allResolved = LinkedHashMap<String, ResolveInfo>()
    val flagsToTry = listOf(PackageManager.MATCH_ALL, PackageManager.MATCH_DEFAULT_ONLY)
    for (flag in flagsToTry) {
        val matches = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(baseIntent, PackageManager.ResolveInfoFlags.of(flag.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(baseIntent, flag)
            }
        }.getOrDefault(emptyList())

        for (info in matches) {
            val activityInfo = info.activityInfo ?: continue
            val pkg = activityInfo.packageName ?: continue
            if (!activityInfo.exported) continue
            if (pkg == context.packageName || pkg in EXCLUDED_RESOLVER_PACKAGES) continue
            if (!allResolved.containsKey(pkg)) {
                allResolved[pkg] = info
            }
        }
    }

    return allResolved.values.map { info ->
        val activityInfo = info.activityInfo
        val label = runCatching { info.loadLabel(pm)?.toString()?.trim() }
            .getOrNull()
            .orEmpty()
            .ifBlank { activityInfo.packageName }
        val iconBitmap = runCatching {
            info.loadIcon(pm)?.toBitmap(width = 96, height = 96)?.asImageBitmap()
        }.getOrNull()
        InstalledUpiApp(
            appName = label,
            packageName = activityInfo.packageName,
            activityName = activityInfo.name,
            iconBitmap = iconBitmap
        )
    }.sortedWith(
        compareBy<InstalledUpiApp>(
            { app ->
                val idx = POPULAR_UPI_PACKAGE_PRIORITY.indexOf(app.packageName)
                if (idx >= 0) idx else Int.MAX_VALUE
            },
            { it.appName.lowercase(Locale.US) }
        )
    )
}

fun createTargetedUpiIntent(upiUri: Uri, app: InstalledUpiApp): Intent =
    Intent(Intent.ACTION_VIEW, upiUri).apply {
        setPackage(app.packageName)
        if (app.activityName.isNotBlank()) {
            setClassName(app.packageName, app.activityName)
        }
    }

fun createPackageOnlyUpiIntent(upiUri: Uri, packageName: String): Intent =
    Intent(Intent.ACTION_VIEW, upiUri).apply {
        setPackage(packageName)
    }

/**
 * Parses the standard NPCI UPI Intent callback string (e.g.
 * `txnId=...&responseCode=00&ApprovalRefNo=432198765432&Status=SUCCESS&txnRef=...`)
 * into a structured result and extracts any 12-digit numeric UTR when returned by the UPI app.
 */
fun parseUpiPaymentResponse(rawResponse: String?): UpiPaymentCallbackResult {
    if (rawResponse.isNullOrBlank()) {
        return UpiPaymentCallbackResult(
            status = UpiPaymentStatus.CANCELLED,
            responseMessage = "UPI payment cancelled or no status returned."
        )
    }

    val params = mutableMapOf<String, String>()
    rawResponse.split("&").forEach { pair ->
        val eq = pair.indexOf('=')
        if (eq > 0) {
            val k = pair.substring(0, eq).trim().lowercase(Locale.US)
            val v = pair.substring(eq + 1).trim()
            params[k] = v
        }
    }

    val statusRaw = (params["status"] ?: "").lowercase(Locale.US)
    val responseCode = (params["responsecode"] ?: "").trim()
    val approvalRef = params["approvalrefno"].orEmpty()
    val txnRef = params["txnref"].orEmpty()
    val txnId = params["txnid"].orEmpty()

    val status = when {
        statusRaw == "success" || (statusRaw.isBlank() && responseCode == "00") -> UpiPaymentStatus.SUCCESS
        statusRaw == "submitted" || statusRaw == "pending" -> UpiPaymentStatus.SUBMITTED
        statusRaw == "failure" || statusRaw == "failed" -> UpiPaymentStatus.FAILURE
        else -> UpiPaymentStatus.CANCELLED
    }

    // Attempt to extract a 12-digit UTR from ApprovalRefNo, txnRef, or txnId
    val utr12 = listOf(approvalRef, txnRef, txnId)
        .map { it.filter { ch -> ch.isDigit() } }
        .firstOrNull { it.length == 12 }
        .orEmpty()

    val msg = when (status) {
        UpiPaymentStatus.SUCCESS -> if (utr12.isNotBlank()) {
            "UPI payment successful! UTR $utr12 auto-filled — upload screenshot & submit."
        } else {
            "UPI payment successful! Enter your 12-digit UTR & upload screenshot below."
        }
        UpiPaymentStatus.SUBMITTED -> "UPI payment submitted. Once confirmed, enter your 12-digit UTR & screenshot below."
        UpiPaymentStatus.FAILURE -> "UPI payment failed. Please try again or choose another UPI app."
        UpiPaymentStatus.CANCELLED -> "UPI payment cancelled."
    }

    return UpiPaymentCallbackResult(
        status = status,
        utr12Digits = utr12,
        txnId = txnId,
        responseMessage = msg
    )
}
