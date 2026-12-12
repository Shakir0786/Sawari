package Sawari.com.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import Sawari.com.model.ReferralRecord
import Sawari.com.model.ReferralSettings
import Sawari.com.model.ReferralUiStatus
import Sawari.com.model.buildCaptainReferralShareText
import Sawari.com.model.buildPassengerReferralShareText
import Sawari.com.model.computeReferralSummary
import Sawari.com.model.formatDisplayReferralCode
import Sawari.com.model.maskReferralPhone
import Sawari.com.ui.components.Sawari3DGlassCard
import Sawari.com.ui.i18n.LocalSawariStrings
import Sawari.com.ui.i18n.SawariLanguage
import Sawari.com.ui.theme.sawariTextFieldColors
import Sawari.com.ui.theme.CharcoalSurface
import Sawari.com.ui.theme.ElevatedCard
import Sawari.com.ui.theme.GlassBorder
import Sawari.com.ui.theme.ObsidianBg
import Sawari.com.ui.theme.OnAmberText
import Sawari.com.ui.theme.SawariAmber
import Sawari.com.ui.theme.SawariAmberBright
import Sawari.com.ui.theme.SawariAmberDark
import Sawari.com.ui.theme.SawariAmberSurface
import Sawari.com.ui.theme.SawariBlue
import Sawari.com.ui.theme.SawariBlueSurface
import Sawari.com.ui.theme.SawariCoral
import Sawari.com.ui.theme.SawariCoralSurface
import Sawari.com.ui.theme.SawariEmerald
import Sawari.com.ui.theme.SawariEmeraldBright
import Sawari.com.ui.theme.SawariEmeraldSurface
import Sawari.com.ui.theme.TextPrimary
import Sawari.com.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ReferralProgramScreen(
    isCaptain: Boolean,
    accountName: String,
    accountPhoneOrUid: String,
    referredByUid: String,
    hasCompletedFirstRide: Boolean,
    referralSettings: ReferralSettings,
    referrals: List<ReferralRecord>,
    isBusy: Boolean,
    onApplyReferralCode: ((String, () -> Unit) -> Unit)? = null,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val strings = LocalSawariStrings.current
    val isHindi = strings.language == SawariLanguage.HINDI
    val referralCode = remember(accountPhoneOrUid) { formatDisplayReferralCode(accountPhoneOrUid) }
    val nowMillis = remember(referrals) { System.currentTimeMillis() }
    val summary = remember(referrals, nowMillis) { computeReferralSummary(referrals, nowMillis) }
    var selectedFilter by rememberSaveable { mutableStateOf("ALL") }
    val filteredReferrals = remember(referrals, selectedFilter, nowMillis) {
        when (selectedFilter) {
            "SUCCESS" -> referrals.filter { it.effectiveStatus(nowMillis) == ReferralUiStatus.SUCCESS }
            "PENDING" -> referrals.filter { it.effectiveStatus(nowMillis) == ReferralUiStatus.PENDING }
            "FAILED" -> referrals.filter { it.effectiveStatus(nowMillis) == ReferralUiStatus.FAILED }
            else -> referrals
        }
    }
    var applyCodeInput by rememberSaveable { mutableStateOf("") }

    val accentColor = if (isCaptain) SawariEmerald else SawariAmberDark
    val accentSurface = if (isCaptain) SawariEmeraldSurface else SawariAmberSurface
    val isProgramEnabled = if (isCaptain) referralSettings.captainReferralEnabled else referralSettings.passengerReferralEnabled
    val activeRewardInr = if (isCaptain) referralSettings.effectiveCaptainRewardInr else referralSettings.effectivePassengerRewardInr

    val copyCode = {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("Sawari Referral Code", referralCode))
        onShowMessage("${strings.codeCopiedToast} ($referralCode)")
    }

    val shareInvite: () -> Unit = {
        val shareBody = if (isCaptain) {
            buildCaptainReferralShareText(
                captainName = accountName,
                referralCode = referralCode,
                settings = referralSettings,
                isHindi = isHindi,
                packageName = context.packageName
            )
        } else {
            buildPassengerReferralShareText(
                referrerName = accountName,
                referralCode = referralCode,
                settings = referralSettings,
                isHindi = isHindi,
                packageName = context.packageName
            )
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, strings.referAndEarnTitle)
            putExtra(Intent.EXTRA_TEXT, shareBody)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, strings.shareChooserTitle))
        }.onFailure {
            copyCode()
        }
        Unit
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // High-Contrast Top Header Bar
        Surface(
            color = CharcoalSurface,
            border = BorderStroke(1.dp, GlassBorder),
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("referral_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = strings.back,
                        tint = TextPrimary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.referAndEarnTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isCaptain) strings.captainPartnerTitle else strings.passengerUserTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = accentSurface,
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = "+₹$activeRewardInr",
                        style = MaterialTheme.typography.labelMedium,
                        color = accentColor,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Admin Paused Banner (when disabled in Firebase appConfig/referralSettings)
            if (!isProgramEnabled) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SawariAmberSurface,
                    border = BorderStroke(1.5.dp, SawariAmberDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = SawariAmberDark,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = strings.referralPausedNotice,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // 1. Compact Hero Reward Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.25.dp, accentColor.copy(alpha = 0.45f)),
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = if (isCaptain) {
                                    listOf(Color(0xFF065F46), Color(0xFF047857), Color(0xFF0F766E))
                                } else {
                                    listOf(Color(0xFF1E293B), Color(0xFF0F172A), Color(0xFF1E3A5F))
                                }
                            )
                        )
                        .padding(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = SawariAmber,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.CardGiftcard,
                                        contentDescription = null,
                                        tint = Color(0xFF0F172A),
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "₹$activeRewardInr Bonus Wallet Cash",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontSize = 18.sp,
                                    color = SawariAmber,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Text(
                                    text = if (isCaptain) strings.captainReferralHeroHeadline else strings.passengerReferralHeroHeadline,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontSize = 12.sp,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        Text(
                            text = if (isCaptain) strings.captainReferralHeroSub else strings.passengerReferralHeroSub,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.88f),
                            lineHeight = 16.sp
                        )

                        if (!isCaptain && referralSettings.welcomeBonusAmount > 0L) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, SawariAmber.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = if (isHindi) {
                                        "दोस्त को भी ₹${referralSettings.welcomeBonusAmount} वेलकम बोनस (${referralSettings.welcomeBonusValidityHours} घंटे वैध)"
                                    } else {
                                        "Friend also gets ₹${referralSettings.welcomeBonusAmount} Welcome Bonus (${referralSettings.welcomeBonusValidityHours}h)"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SawariAmber,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 2. Compact Referral Code + Side-by-Side Share & Copy Actions
            Sawari3DGlassCard(
                highlighted = true,
                accentColor = accentColor,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = strings.yourReferralCodeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.6.sp,
                        maxLines = 1
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = accentSurface,
                        border = BorderStroke(1.25.dp, accentColor.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = referralCode,
                                style = MaterialTheme.typography.titleLarge,
                                fontFamily = FontFamily.Monospace,
                                color = TextPrimary,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.6.sp,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.testTag("referral_code_display")
                            )
                            Text(
                                text = strings.referralCodeHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = shareInvite,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isCaptain) SawariEmerald else SawariAmber,
                                contentColor = if (isCaptain) MaterialTheme.colorScheme.onSecondary else OnAmberText
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("referral_share_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = strings.shareInviteAction,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isHindi) "शेयर करें" else "Share Link",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        OutlinedButton(
                            onClick = copyCode,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            border = BorderStroke(1.5.dp, accentColor),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = accentColor),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("referral_copy_code_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = strings.copyCodeAction,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = strings.copyCodeAction,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            // 3. Compact 4-Metric Referral Summary Row (Success, Pending, Failed, Bonus)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ReferralStatBox(
                    label = if (isHindi) "सक्सेस" else "Success",
                    value = "${summary.rewardedCount}",
                    accent = SawariEmerald,
                    surfaceColor = SawariEmeraldSurface,
                    modifier = Modifier.weight(1f)
                )
                ReferralStatBox(
                    label = strings.referralStatsPending,
                    value = "${summary.pendingCount}",
                    accent = SawariAmberDark,
                    surfaceColor = SawariAmberSurface,
                    modifier = Modifier.weight(1f)
                )
                ReferralStatBox(
                    label = if (isHindi) "फेल" else "Failed",
                    value = "${summary.failedCount}",
                    accent = SawariCoral,
                    surfaceColor = SawariCoralSurface,
                    modifier = Modifier.weight(1f)
                )
                ReferralStatBox(
                    label = if (isHindi) "बोनस" else "Bonus",
                    value = "₹${summary.totalEarnedInr}",
                    accent = SawariBlue,
                    surfaceColor = SawariBlueSurface,
                    modifier = Modifier.weight(1f)
                )
            }

            // 4. Passenger Post-Signup "Have a Referral Code?" or Linked Confirmation
            if (!isCaptain) {
                if (referredByUid.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = SawariEmeraldSurface,
                        border = BorderStroke(1.25.dp, SawariEmerald.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = null,
                                tint = SawariEmerald,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.referralLinkedBadge,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SawariEmeraldBright,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = maskReferralPhone(referredByUid),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                } else if (!hasCompletedFirstRide && isProgramEnabled && onApplyReferralCode != null) {
                    Sawari3DGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = strings.haveReferralCodeTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = strings.haveReferralCodeDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = applyCodeInput,
                                    onValueChange = { raw ->
                                        applyCodeInput = raw.filter { it.isDigit() }.take(10)
                                    },
                                    label = { Text(strings.enterFriendReferralCode) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    colors = sawariTextFieldColors(focusedBorderColor = SawariEmerald),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("referral_apply_input")
                                )
                                Button(
                                    onClick = {
                                        onApplyReferralCode(applyCodeInput) {
                                            applyCodeInput = ""
                                        }
                                    },
                                    enabled = !isBusy && applyCodeInput.length == 10,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SawariEmerald,
                                        contentColor = MaterialTheme.colorScheme.onSecondary
                                    ),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 52.dp)
                                        .testTag("referral_apply_button")
                                ) {
                                    if (isBusy) {
                                        CircularProgressIndicator(
                                            color = MaterialTheme.colorScheme.onSecondary,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    } else {
                                        Text(
                                            text = strings.applyReferralCodeCta,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. Compact How It Works (3-Step Guide)
            Sawari3DGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = strings.howItWorksTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.ExtraBold
                    )
                    ReferralStepRow(
                        stepNumber = "1",
                        text = if (isCaptain) strings.captainStep1 else strings.passengerStep1,
                        accent = accentColor,
                        surface = accentSurface
                    )
                    ReferralStepRow(
                        stepNumber = "2",
                        text = if (isCaptain) strings.captainStep2 else strings.passengerStep2,
                        accent = SawariBlue,
                        surface = SawariBlueSurface
                    )
                    ReferralStepRow(
                        stepNumber = "3",
                        text = if (isCaptain) strings.captainStep3 else strings.passengerStep3,
                        accent = SawariEmerald,
                        surface = SawariEmeraldSurface
                    )
                }
            }

            // 6. Your Referrals Live History
            Sawari3DGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.yourReferralsTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Surface(
                            shape = CircleShape,
                            color = ElevatedCard,
                            border = BorderStroke(1.dp, GlassBorder)
                        ) {
                            Text(
                                text = "${referrals.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }

                    // Compact Single-Line Status Filter Tabs (zero wrapping, zero clipping)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val filters = listOf(
                            Triple("ALL", if (isHindi) "सभी (${summary.totalInvited})" else "All (${summary.totalInvited})", SawariBlue),
                            Triple("SUCCESS", if (isHindi) "सक्सेस (${summary.rewardedCount})" else "Success (${summary.rewardedCount})", SawariEmerald),
                            Triple("PENDING", if (isHindi) "पेंडिंग (${summary.pendingCount})" else "Pending (${summary.pendingCount})", SawariAmberDark),
                            Triple("FAILED", if (isHindi) "फेल (${summary.failedCount})" else "Failed (${summary.failedCount})", SawariCoral)
                        )
                        filters.forEach { (key, label, chipColor) ->
                            val isSelected = selectedFilter == key
                            Surface(
                                onClick = { selectedFilter = key },
                                shape = CircleShape,
                                color = if (isSelected) chipColor.copy(alpha = 0.2f) else ElevatedCard,
                                border = BorderStroke(
                                    width = if (isSelected) 1.4.dp else 1.dp,
                                    color = if (isSelected) chipColor else GlassBorder
                                ),
                                modifier = Modifier.testTag("referral_filter_${key.lowercase()}")
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 11.sp,
                                    color = if (isSelected) chipColor else TextSecondary,
                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    if (filteredReferrals.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(accentSurface),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Groups,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Text(
                                text = if (referrals.isEmpty()) strings.referralEmptyTitle else {
                                    if (isHindi) "इस श्रेणी में कोई रेफरल नहीं" else "No referrals in this filter"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isCaptain) strings.referralEmptyCaptainBody else strings.referralEmptyPassengerBody,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        filteredReferrals.forEachIndexed { idx, record ->
                            if (idx > 0) {
                                HorizontalDivider(color = GlassBorder)
                            }
                            ReferralHistoryRow(
                                record = record,
                                isCaptain = isCaptain,
                                isHindi = isHindi,
                                nowMillis = nowMillis,
                                rewardedLabel = strings.referralStatusRewarded,
                                pendingLabel = strings.referralStatusPending,
                                passHoursSuffix = strings.freePassHoursSuffix
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun ReferralStatBox(
    label: String,
    value: String,
    accent: Color,
    surfaceColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = surfaceColor,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = accent,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 11.sp,
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun ReferralStepRow(
    stepNumber: String,
    text: String,
    accent: Color,
    surface: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(surface),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stepNumber,
                style = MaterialTheme.typography.labelLarge,
                color = accent,
                fontWeight = FontWeight.ExtraBold
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ReferralHistoryRow(
    record: ReferralRecord,
    isCaptain: Boolean,
    isHindi: Boolean,
    nowMillis: Long,
    rewardedLabel: String,
    pendingLabel: String,
    passHoursSuffix: String
) {
    val uiStatus = remember(record, nowMillis) { record.effectiveStatus(nowMillis) }
    val dateFmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }
    val displayTime = remember(record.rewardedAt, record.failedAt, record.createdAt, uiStatus) {
        val ts = when (uiStatus) {
            ReferralUiStatus.SUCCESS -> if (record.rewardedAt > 0L) record.rewardedAt else record.createdAt
            ReferralUiStatus.FAILED -> if (record.failedAt > 0L) record.failedAt else record.effectiveExpiresAt.takeIf { it > 0L } ?: record.createdAt
            ReferralUiStatus.PENDING -> record.createdAt
        }
        if (ts > 0L) dateFmt.format(Date(ts)) else ""
    }

    val statusTint = when (uiStatus) {
        ReferralUiStatus.SUCCESS -> SawariEmerald
        ReferralUiStatus.PENDING -> SawariAmberDark
        ReferralUiStatus.FAILED -> SawariCoral
    }
    val statusSurface = when (uiStatus) {
        ReferralUiStatus.SUCCESS -> SawariEmeraldSurface
        ReferralUiStatus.PENDING -> SawariAmberSurface
        ReferralUiStatus.FAILED -> SawariCoralSurface
    }
    val statusIcon = when (uiStatus) {
        ReferralUiStatus.SUCCESS -> Icons.Rounded.CheckCircle
        ReferralUiStatus.PENDING -> Icons.Rounded.HourglassTop
        ReferralUiStatus.FAILED -> Icons.Rounded.Cancel
    }
    val badgeText = when (uiStatus) {
        ReferralUiStatus.SUCCESS -> rewardedLabel
        ReferralUiStatus.PENDING -> pendingLabel
        ReferralUiStatus.FAILED -> if (isHindi) "फेल" else "FAILED"
    }
    val statusSubNote = when (uiStatus) {
        ReferralUiStatus.SUCCESS -> if (isHindi) "बोनस वॉलेट में क्रेडिट हो गया" else "Credited to Bonus Wallet"
        ReferralUiStatus.PENDING -> {
            val left = record.remainingWindowLabel(nowMillis)
            if (isHindi) "1st राइड पेंडिंग • $left (वॉलेट में अभी नहीं जुड़ा)" else "1st ride pending • $left (Not credited yet)"
        }
        ReferralUiStatus.FAILED -> if (isHindi) "15 दिन समाप्त — बोनस नहीं मिलेगा" else "15-day window expired • No bonus"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .testTag("referral_history_item_${record.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(statusSurface),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = statusIcon,
                contentDescription = badgeText,
                tint = statusTint,
                modifier = Modifier.size(22.dp)
            )
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = record.referredName.ifBlank { maskReferralPhone(record.referredPhone) },
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = buildString {
                    append(maskReferralPhone(record.referredPhone))
                    if (displayTime.isNotBlank()) {
                        append(" • ")
                        append(displayTime)
                    }
                },
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = statusSubNote,
                style = MaterialTheme.typography.labelSmall,
                color = statusTint,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = statusSurface
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = statusTint,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            if (uiStatus == ReferralUiStatus.SUCCESS) {
                val rewardLabel = when {
                    record.rewardAmountInr > 0L -> "+₹${record.rewardAmountInr}"
                    isCaptain && record.rewardHours > 0L -> "+${record.rewardHours}$passHoursSuffix"
                    else -> "+₹${record.rewardAmountInr}"
                }
                Text(
                    text = rewardLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = SawariEmerald,
                    fontWeight = FontWeight.ExtraBold
                )
            } else {
                Text(
                    text = "₹0",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
