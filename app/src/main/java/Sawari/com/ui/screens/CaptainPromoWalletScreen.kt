package Sawari.com.ui.screens

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import Sawari.com.model.DutyPassPlan
import Sawari.com.model.MIN_CAPTAIN_WALLET_TOPUP_INR
import Sawari.com.model.OperationsSettings
import Sawari.com.model.PromoTransaction
import Sawari.com.model.SAWARI_UPI_ID
import Sawari.com.model.SAWARI_UPI_PAYEE_NAME
import Sawari.com.model.SawariCaptain
import Sawari.com.model.WalletTopUpRequest
import Sawari.com.model.formatSignedInr
import Sawari.com.model.formatWalletInr
import Sawari.com.ui.components.Base64ImageThumbnail
import Sawari.com.ui.components.FullScreenBase64ViewerDialog
import Sawari.com.ui.components.Sawari3DGlassCard
import Sawari.com.ui.theme.CharcoalSurface
import Sawari.com.ui.theme.ElevatedCard
import Sawari.com.ui.theme.GlassBorder
import Sawari.com.ui.theme.ObsidianBg
import Sawari.com.ui.theme.OnAmberText
import Sawari.com.ui.theme.SawariAmber
import Sawari.com.ui.theme.SawariAmberBright
import Sawari.com.ui.theme.SawariAmberDark
import Sawari.com.ui.theme.SawariAmberSurface
import Sawari.com.ui.theme.SawariCoral
import Sawari.com.ui.theme.SawariEmerald
import Sawari.com.ui.theme.SawariEmeraldSurface
import Sawari.com.ui.theme.TextPrimary
import Sawari.com.ui.theme.TextSecondary
import Sawari.com.ui.theme.sawariTextFieldColors
import Sawari.com.util.InstalledUpiApp
import Sawari.com.util.UpiPaymentStatus
import Sawari.com.util.buildSawariUpiUri
import Sawari.com.util.createPackageOnlyUpiIntent
import Sawari.com.util.createTargetedUpiIntent
import Sawari.com.util.parseUpiPaymentResponse
import Sawari.com.util.queryInstalledUpiApps
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun CaptainPromoWalletScreen(
    captain: SawariCaptain,
    dutyPassPlans: List<DutyPassPlan>,
    transactions: List<PromoTransaction>,
    topUpRequests: List<WalletTopUpRequest>,
    operationsSettings: OperationsSettings = OperationsSettings(),
    isBusy: Boolean,
    onCompressUri: (Context, Uri, (String) -> Unit) -> Unit,
    onSubmitWalletTopUp: (Long, String, String, () -> Unit) -> Unit,
    onBuyDutyPassFromWallet: (DutyPassPlan) -> Unit,
    onRequestPayout: (String, Long, () -> Unit) -> Unit,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit,
    embedded: Boolean = false
) {
    if (!embedded) {
        BackHandler(onBack = onBack)
    }

    val context = LocalContext.current
    val paidPlans = remember(dutyPassPlans) { dutyPassPlans.filter { it.isActive && it.activePrice > 0L } }

    // Live clock for 24h fake-proof cooldown countdown
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(15_000L)
        }
    }

    // Add Money to Wallet state (Min ₹200 + mandatory 12-digit UTR + mandatory screenshot)
    val quickTopUpAmounts = remember { listOf(200L, 300L, 500L) }
    var topUpAmountText by remember { mutableStateOf("200") }
    var topUpUtr by remember { mutableStateOf("") }
    var topUpScreenshotBase64 by remember { mutableStateOf("") }
    var previewScreenshot by remember { mutableStateOf<String?>(null) }
    var pendingConfirmDutyPass by remember { mutableStateOf<DutyPassPlan?>(null) }

    val parsedTopUpAmount = topUpAmountText.toLongOrNull() ?: 0L
    val isTopUpBelowMin = topUpAmountText.isNotEmpty() && parsedTopUpAmount < MIN_CAPTAIN_WALLET_TOPUP_INR
    val isTopUpAmountValid = parsedTopUpAmount >= MIN_CAPTAIN_WALLET_TOPUP_INR

    val pendingTopUpRequest = remember(topUpRequests) {
        topUpRequests.firstOrNull { it.status.equals("pending", ignoreCase = true) }
    }
    val isTopUpBlocked = captain.isTopUpBlocked(nowMillis)
    val topUpBlockRemainingMs = captain.topUpBlockRemainingMs(nowMillis)

    val canSubmitTopUp = !isTopUpBlocked &&
        pendingTopUpRequest == null &&
        isTopUpAmountValid &&
        topUpUtr.length == 12 &&
        topUpScreenshotBase64.isNotBlank() &&
        !isBusy

    val topUpScreenshotPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onCompressUri(context, uri) { compressed ->
                topUpScreenshotBase64 = compressed
            }
        }
    }

    var showUpiAppPicker by remember { mutableStateOf(false) }
    var installedUpiApps by remember { mutableStateOf<List<InstalledUpiApp>>(emptyList()) }
    var activeUpiAmount by remember { mutableLongStateOf(MIN_CAPTAIN_WALLET_TOPUP_INR) }
    var activeUpiUri by remember { mutableStateOf<Uri?>(null) }

    val upiPaymentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val rawResponse = result.data?.getStringExtra("response")
            ?: result.data?.extras?.let { extras ->
                extras.keySet().joinToString("&") { k -> "$k=${extras.get(k)?.toString().orEmpty()}" }
            }
        if (result.resultCode == Activity.RESULT_CANCELED && rawResponse.isNullOrBlank()) {
            onShowMessage("UPI payment cancelled.")
            return@rememberLauncherForActivityResult
        }
        val parsed = parseUpiPaymentResponse(rawResponse)
        if (parsed.status == UpiPaymentStatus.SUCCESS && parsed.utr12Digits.length == 12) {
            topUpUtr = parsed.utr12Digits
        }
        onShowMessage(parsed.responseMessage)
    }

    fun launchSystemUpiChooser(upiUri: Uri, amount: Long) {
        val payIntent = Intent(Intent.ACTION_VIEW, upiUri)
        val chooser = Intent.createChooser(payIntent, "Add ₹$amount via UPI")
        try {
            upiPaymentLauncher.launch(chooser)
        } catch (_: ActivityNotFoundException) {
            onShowMessage("No UPI app found on this device. Send ₹$amount to $SAWARI_UPI_ID and submit your UTR & screenshot below.")
        } catch (_: Exception) {
            onShowMessage("Could not open UPI app. Copy $SAWARI_UPI_ID to add ₹$amount and submit your proof below.")
        }
    }

    fun launchSelectedUpiApp(app: InstalledUpiApp, upiUri: Uri, amount: Long) {
        showUpiAppPicker = false
        try {
            upiPaymentLauncher.launch(createTargetedUpiIntent(upiUri, app))
        } catch (_: Exception) {
            try {
                upiPaymentLauncher.launch(createPackageOnlyUpiIntent(upiUri, app.packageName))
            } catch (_: Exception) {
                launchSystemUpiChooser(upiUri, amount)
            }
        }
    }

    fun openUpiAppSelector(amount: Long) {
        if (amount < MIN_CAPTAIN_WALLET_TOPUP_INR) {
            onShowMessage("Minimum wallet top-up is ₹$MIN_CAPTAIN_WALLET_TOPUP_INR")
            return
        }
        val upiUri = buildSawariUpiUri(
            amountInr = amount,
            payeeVpa = SAWARI_UPI_ID,
            payeeName = SAWARI_UPI_PAYEE_NAME,
            note = "Sawari Wallet Add Money"
        )
        val apps = queryInstalledUpiApps(context, upiUri)
        activeUpiAmount = amount
        activeUpiUri = upiUri
        if (apps.isNotEmpty()) {
            installedUpiApps = apps
            showUpiAppPicker = true
        } else {
            launchSystemUpiChooser(upiUri, amount)
        }
    }

    fun copySawariUpiId() {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("Sawari UPI ID", SAWARI_UPI_ID))
        onShowMessage("Copied UPI ID: $SAWARI_UPI_ID")
    }

    // Weekly payout state
    var captainUpiId by remember { mutableStateOf("") }
    var withdrawAmountText by remember { mutableStateOf("") }
    val minWithdrawal = operationsSettings.minCaptainWithdrawalInr.coerceAtLeast(1L)
    val parsedWithdrawAmount = withdrawAmountText.toLongOrNull() ?: 0L
    val isWithdrawBelowMin = parsedWithdrawAmount in 1L until minWithdrawal
    val canWithdraw = captainUpiId.trim().contains("@") &&
        captainUpiId.trim().length >= 5 &&
        parsedWithdrawAmount >= minWithdrawal &&
        parsedWithdrawAmount <= captain.promoWalletBalance &&
        !isBusy

    val fmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .then(if (!embedded) Modifier.statusBarsPadding().navigationBarsPadding() else Modifier)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = if (embedded) 16.dp else 20.dp, vertical = if (embedded) 14.dp else 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header (standalone mode only)
        if (!embedded) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("promo_wallet_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Column {
                    Text(
                        text = "Captain Wallet",
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Add money (min ₹200), buy Duty Passes instantly & request payouts",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
        }

        // Balance Hero Card
        val isNegativeBalance = captain.hasNegativeWalletBalance
        val balanceAccent = if (isNegativeBalance) SawariCoral else SawariEmerald
        Sawari3DGlassCard(highlighted = true, accentColor = balanceAccent) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = balanceAccent, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Available Captain Wallet Balance", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                }
                Text(
                    text = captain.formattedPromoWalletBalance,
                    style = MaterialTheme.typography.displaySmall,
                    color = balanceAccent,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.testTag("captain_promo_wallet_balance")
                )
                if (isNegativeBalance) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SawariCoral.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, SawariCoral),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("captain_negative_wallet_warning")
                    ) {
                        Text(
                            text = "Negative Balance Due: Please clear your negative wallet balance (top-up to ₹0 or positive) before going On-Duty. Cash ride Platform Fee adjustments are logged below.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SawariCoral,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                } else {
                    Text(
                        text = "Use your balance to activate Daily/Weekly Duty Passes instantly, settle Cash ride Platform Fees, or receive passenger wallet & promo ride credits.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        }

        // ---- ADD MONEY TO WALLET (MIN ₹200) WITH ANTI-SPAM LOCKS ----
        Sawari3DGlassCard(
            highlighted = true,
            accentColor = when {
                isTopUpBlocked -> SawariCoral
                pendingTopUpRequest != null -> SawariAmber
                else -> SawariEmerald
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = when {
                            isTopUpBlocked -> Icons.Rounded.Block
                            pendingTopUpRequest != null -> Icons.Rounded.HourglassTop
                            else -> Icons.Rounded.AddCircle
                        },
                        contentDescription = null,
                        tint = when {
                            isTopUpBlocked -> SawariCoral
                            pendingTopUpRequest != null -> SawariAmber
                            else -> SawariEmerald
                        }
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Add Money to Wallet (Min ₹$MIN_CAPTAIN_WALLET_TOPUP_INR)",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }

                when {
                    // 24-Hour Anti-Spam Block (Fake Proof)
                    isTopUpBlocked -> {
                        val hrs = topUpBlockRemainingMs / 3_600_000L
                        val mins = (topUpBlockRemainingMs % 3_600_000L) / 60_000L
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SawariCoral.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, SawariCoral.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("wallet_topup_blocked_banner")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Top-Up Submissions Temporarily Blocked (24h)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = SawariCoral,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Your previous payment proof was flagged as fake by Admin. New top-up submissions are locked for ${hrs}h ${mins}m.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary
                                )
                            }
                        }
                    }

                    // 1 Pending Request Lock
                    pendingTopUpRequest != null -> {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SawariAmber.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, SawariAmber.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("wallet_topup_pending_lock_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Top-Up Request of ₹${pendingTopUpRequest.amount} Pending Admin Verification",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = SawariAmberBright,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "UTR: ${pendingTopUpRequest.utrNumber}" +
                                        if (pendingTopUpRequest.createdAt > 0L) " • ${fmt.format(Date(pendingTopUpRequest.createdAt))}" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Only 1 pending top-up request is allowed at a time. Once Admin approves or rejects this request, you can submit another top-up.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                                if (pendingTopUpRequest.screenshotBase64.isNotBlank()) {
                                    Base64ImageThumbnail(
                                        base64 = pendingTopUpRequest.screenshotBase64,
                                        contentDescription = "Pending Top-Up Payment Screenshot",
                                        onClick = { previewScreenshot = pendingTopUpRequest.screenshotBase64 },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(92.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Active Add Money Form
                    else -> {
                        Text(
                            text = "Top up your wallet once (minimum ₹$MIN_CAPTAIN_WALLET_TOPUP_INR) and activate Daily or Weekly Duty Passes instantly anytime.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )

                        // Quick-select chips: ₹200, ₹300, ₹500
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            quickTopUpAmounts.forEach { preset ->
                                FilterChip(
                                    selected = parsedTopUpAmount == preset,
                                    onClick = { topUpAmountText = preset.toString() },
                                    label = { Text("₹$preset", fontWeight = FontWeight.Bold) },
                                    modifier = Modifier.testTag("wallet_topup_chip_$preset")
                                )
                            }
                        }

                        // Custom amount input enforcing minimum ₹200
                        OutlinedTextField(
                            value = topUpAmountText,
                            onValueChange = { raw -> topUpAmountText = raw.filter { it.isDigit() }.take(6) },
                            label = { Text("Top-Up Amount (Min ₹$MIN_CAPTAIN_WALLET_TOPUP_INR)") },
                            placeholder = { Text("Enter amount ≥ ₹$MIN_CAPTAIN_WALLET_TOPUP_INR") },
                            isError = isTopUpBelowMin,
                            supportingText = {
                                if (isTopUpBelowMin) {
                                    Text(
                                        text = "Minimum wallet top-up is ₹$MIN_CAPTAIN_WALLET_TOPUP_INR",
                                        color = SawariCoral,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.testTag("wallet_topup_min_error")
                                    )
                                } else {
                                    Text(
                                        text = "Minimum deposit: ₹$MIN_CAPTAIN_WALLET_TOPUP_INR",
                                        color = TextSecondary
                                    )
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = sawariTextFieldColors(focusedBorderColor = SawariEmerald),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("wallet_topup_amount_input")
                        )

                        // Add via UPI button + Copy Sawari UPI ID box
                        Button(
                            onClick = { openUpiAppSelector(parsedTopUpAmount) },
                            enabled = isTopUpAmountValid && !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("wallet_topup_add_upi_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SawariAmber,
                                contentColor = OnAmberText
                            )
                        ) {
                            Text(
                                text = if (isTopUpAmountValid) {
                                    "Add ₹$parsedTopUpAmount via UPI"
                                } else {
                                    "Add ₹$MIN_CAPTAIN_WALLET_TOPUP_INR+ via UPI"
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ElevatedCard,
                            border = BorderStroke(1.dp, GlassBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Sawari Official UPI ID",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                    Text(
                                        text = SAWARI_UPI_ID,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = SawariAmberBright,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                OutlinedButton(
                                    onClick = ::copySawariUpiId,
                                    border = BorderStroke(1.dp, SawariAmber),
                                    modifier = Modifier.testTag("wallet_topup_copy_upi_button")
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy UPI ID", tint = SawariAmber, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Copy UPI ID", color = SawariAmber, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        // 12-Digit UTR Number (Mandatory)
                        OutlinedTextField(
                            value = topUpUtr,
                            onValueChange = { raw -> topUpUtr = raw.filter { it.isDigit() }.take(12) },
                            label = { Text("12-Digit UTR / Transaction ID (Required)") },
                            placeholder = { Text("e.g. 432198765432") },
                            supportingText = {
                                Text(
                                    text = "${topUpUtr.length}/12 digits entered (duplicate UTRs are rejected)",
                                    color = if (topUpUtr.length == 12) SawariEmerald else TextSecondary
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = sawariTextFieldColors(focusedBorderColor = SawariEmerald),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("wallet_topup_utr_input")
                        )

                        // Mandatory Payment Screenshot Upload
                        if (topUpScreenshotBase64.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ElevatedCard,
                                border = BorderStroke(1.dp, SawariEmerald),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Base64ImageThumbnail(
                                        base64 = topUpScreenshotBase64,
                                        contentDescription = "Payment Screenshot",
                                        onClick = { previewScreenshot = topUpScreenshotBase64 },
                                        modifier = Modifier.size(64.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Payment Screenshot Attached",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = SawariEmerald,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "${(topUpScreenshotBase64.length * 3 / 4) / 1024} KB • Tap to preview",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                    }
                                    IconButton(onClick = { topUpScreenshotBase64 = "" }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Remove Screenshot", tint = SawariCoral)
                                    }
                                }
                            }
                        } else {
                            OutlinedButton(
                                onClick = {
                                    topUpScreenshotPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                enabled = !isBusy,
                                border = BorderStroke(1.dp, SawariAmber),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("wallet_topup_upload_screenshot_button")
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = SawariAmber, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Upload Payment Screenshot (Mandatory)", color = TextPrimary, fontWeight = FontWeight.SemiBold)
                            }
                            Text(
                                text = "Both 12-digit UTR and Payment Screenshot are required before submitting.",
                                style = MaterialTheme.typography.labelSmall,
                                color = SawariCoral
                            )
                        }

                        Button(
                            onClick = {
                                onSubmitWalletTopUp(parsedTopUpAmount, topUpUtr, topUpScreenshotBase64) {
                                    topUpUtr = ""
                                    topUpScreenshotBase64 = ""
                                }
                            },
                            enabled = canSubmitTopUp,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SawariEmerald,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("wallet_topup_submit_button")
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(
                                    Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onSecondary
                                )
                            } else {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Submit Top-Up Proof", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Recent Top-Up Requests summary (excluding pending which is already highlighted above)
                val pastTopUps = remember(topUpRequests) {
                    topUpRequests.filter { !it.status.equals("pending", ignoreCase = true) }.take(5)
                }
                if (pastTopUps.isNotEmpty()) {
                    Text(
                        text = "Recent Top-Up Requests",
                        style = MaterialTheme.typography.labelLarge,
                        color = SawariAmberBright,
                        fontWeight = FontWeight.Bold
                    )
                    pastTopUps.forEach { req ->
                        val statusColor = if (req.status == "approved") SawariEmerald else SawariCoral
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ElevatedCard,
                            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "₹${req.amount} • UTR ${req.utrNumber}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (req.isFakeProof) "FAKE PROOF" else req.status.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = statusColor,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (req.status == "rejected" && req.rejectionReason.isNotBlank()) {
                                    Text(
                                        text = "Reason: ${req.rejectionReason}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SawariCoral
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Option 1: Buy Duty Pass directly using Captain Wallet
        Sawari3DGlassCard(highlighted = paidPlans.isNotEmpty(), accentColor = SawariAmber) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Bolt, contentDescription = null, tint = SawariAmber)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Buy Duty Pass Instantly from Wallet",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = if (captain.hasValidDutyPass(nowMillis) || captain.dutyPassPaused) {
                        val queuedCount = captain.queuedDutyPasses.size
                        "Active pass running • New purchases queue in Standby ($queuedCount queued) and auto-activate upon expiry."
                    } else {
                        "Instant pass activation — deducts directly from your Captain Wallet after you confirm."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                if (paidPlans.isEmpty()) {
                    Text(
                        text = "No paid Duty Pass plans currently configured by Admin.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                } else {
                    val willQueuePass = captain.hasValidDutyPass(nowMillis) || captain.dutyPassPaused
                    paidPlans.forEach { plan ->
                        val canAfford = captain.promoWalletBalance >= plan.activePrice
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ElevatedCard,
                            border = BorderStroke(1.dp, if (canAfford) SawariAmber.copy(alpha = 0.55f) else GlassBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(plan.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                                    Text("${plan.formattedDuration()} • ₹${plan.activePrice}", style = MaterialTheme.typography.bodySmall, color = SawariAmberBright)
                                }
                                Button(
                                    onClick = { pendingConfirmDutyPass = plan },
                                    enabled = canAfford && !isBusy && !captain.dutyPassPaused,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SawariAmber,
                                        contentColor = OnAmberText
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("wallet_buy_pass_${plan.id}")
                                ) {
                                    Text(
                                        text = when {
                                            !canAfford -> "Need ₹${plan.activePrice - captain.promoWalletBalance} more"
                                            willQueuePass -> "Queue ₹${plan.activePrice}"
                                            else -> "Activate ₹${plan.activePrice}"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        pendingConfirmDutyPass?.let { planToConfirm ->
            DutyPassPurchaseConfirmDialog(
                plan = planToConfirm,
                captain = captain,
                willBeQueued = captain.hasValidDutyPass(nowMillis) || captain.dutyPassPaused,
                nextQueuePosition = captain.queuedDutyPasses.size + 1,
                isBusy = isBusy,
                onConfirm = {
                    pendingConfirmDutyPass = null
                    onBuyDutyPassFromWallet(planToConfirm)
                },
                onDismiss = { pendingConfirmDutyPass = null }
            )
        }

        // Option 2: Request Weekly Payout / Withdrawal
        Sawari3DGlassCard(highlighted = captain.promoWalletBalance > 0L, accentColor = SawariEmerald) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AccountBalance, contentDescription = null, tint = SawariEmerald)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Request Weekly UPI Payout",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedTextField(
                    value = captainUpiId,
                    onValueChange = { captainUpiId = it },
                    label = { Text("Your UPI ID") },
                    placeholder = { Text("e.g. name@ybl or 9876543210@paytm") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = sawariTextFieldColors(focusedBorderColor = SawariEmerald),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wallet_payout_upi_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = withdrawAmountText,
                        onValueChange = { withdrawAmountText = it.filter { ch -> ch.isDigit() }.take(6) },
                        label = { Text("Amount (₹)") },
                        placeholder = { Text("Max ₹${captain.promoWalletBalance}") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = sawariTextFieldColors(focusedBorderColor = SawariEmerald),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("wallet_payout_amount_input")
                    )
                    OutlinedButton(
                        onClick = { withdrawAmountText = captain.promoWalletBalance.toString() },
                        enabled = captain.promoWalletBalance > 0L,
                        border = BorderStroke(1.dp, SawariEmerald),
                        modifier = Modifier.height(54.dp)
                    ) {
                        Text("Max", color = SawariEmerald, fontWeight = FontWeight.Bold)
                    }
                }

                Text(
                    text = "Minimum withdrawal limit: ₹$minWithdrawal",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isWithdrawBelowMin) SawariCoral else SawariAmberBright,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.testTag("wallet_min_withdrawal_note")
                )

                Button(
                    onClick = {
                        onRequestPayout(captainUpiId, parsedWithdrawAmount) {
                            withdrawAmountText = ""
                        }
                    },
                    enabled = canWithdraw,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SawariEmerald,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("wallet_request_payout_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onSecondary
                        )
                    } else Text("Request Weekly Payout", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Full Transaction History Ledger
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.History, contentDescription = null, tint = SawariAmberBright, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Captain Wallet History (${transactions.size})",
                style = MaterialTheme.typography.titleMedium,
                color = SawariAmberBright,
                fontWeight = FontWeight.Bold
            )
        }

        if (transactions.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CharcoalSurface,
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "No wallet transactions yet. Top up your wallet or complete discounted rides to see history here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            transactions.forEach { tx ->
                val isCredit = tx.direction.equals("CREDIT", ignoreCase = true)
                val amountColor = if (isCredit) SawariEmerald else SawariCoral
                val statusColor = when (tx.status.lowercase()) {
                    "paid", "completed", "approved" -> SawariEmerald
                    "rejected" -> SawariCoral
                    else -> SawariAmber
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CharcoalSurface,
                    border = BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = tx.description.ifBlank { tx.type },
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = statusColor.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        text = tx.status.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = statusColor,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                if (tx.createdAt > 0L) {
                                    Text(
                                        text = fmt.format(Date(tx.createdAt)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "${if (isCredit) "+" else "-"}${formatWalletInr(tx.exactAmount)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = amountColor,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }

    if (showUpiAppPicker && activeUpiUri != null) {
        val currentUri = activeUpiUri!!
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showUpiAppPicker = false },
            sheetState = sheetState,
            containerColor = CharcoalSurface,
            modifier = Modifier.testTag("upi_app_picker_sheet")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Select UPI App (${installedUpiApps.size})",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Amount & UPI ID are pre-filled — just enter your UPI PIN",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = SawariEmeraldSurface,
                        border = BorderStroke(1.dp, SawariEmerald.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "₹$activeUpiAmount.00",
                            style = MaterialTheme.typography.titleSmall,
                            color = SawariEmerald,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                // Pre-filled destination confirmation strip
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SawariAmberSurface,
                    border = BorderStroke(1.dp, SawariAmber.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Pre-filled UPI details",
                            tint = SawariAmberDark,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Paying to: $SAWARI_UPI_PAYEE_NAME ($SAWARI_UPI_ID)",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Pre-filled amount: ₹$activeUpiAmount.00 INR",
                                style = MaterialTheme.typography.labelSmall,
                                color = SawariAmberDark,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                HorizontalDivider(color = GlassBorder)

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(installedUpiApps, key = { it.packageName }) { app ->
                        Surface(
                            onClick = { launchSelectedUpiApp(app, currentUri, activeUpiAmount) },
                            shape = RoundedCornerShape(14.dp),
                            color = ElevatedCard,
                            border = BorderStroke(1.dp, GlassBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 58.dp)
                                .testTag("upi_app_option_${app.packageName}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (app.iconBitmap != null) {
                                    Image(
                                        bitmap = app.iconBitmap,
                                        contentDescription = app.appName,
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(SawariAmberSurface),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AccountBalanceWallet,
                                            contentDescription = app.appName,
                                            tint = SawariAmberDark,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.appName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Add ₹$activeUpiAmount to $SAWARI_UPI_ID",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = "Open ${app.appName}",
                                    tint = SawariAmberDark,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        showUpiAppPicker = false
                        launchSystemUpiChooser(currentUri, activeUpiAmount)
                    },
                    border = BorderStroke(1.dp, SawariAmber),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("upi_system_chooser_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Apps,
                        contentDescription = null,
                        tint = SawariAmberDark,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "More UPI Apps (System Chooser)",
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(Modifier.height(8.dp))
            }
        }
    }

    previewScreenshot?.let { b64 ->
        FullScreenBase64ViewerDialog(
            title = "Top-Up Payment Screenshot",
            base64 = b64,
            onDismiss = { previewScreenshot = null }
        )
    }
}
