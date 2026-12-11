package Sawari.com.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
    val summary = remember(referrals) { computeReferralSummary(referrals) }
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
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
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

            // 1. Hero Reward Card
            Surface(
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.45f)),
                shadowElevation = 10.dp,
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
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = SawariAmber,
                                modifier = Modifier.size(46.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.CardGiftcard,
                                        contentDescription = null,
                                        tint = Color(0xFF0F172A),
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isCaptain) {
                                        "₹$activeRewardInr Captain Wallet Cash"
                                    } else {
                                        "₹$activeRewardInr Wallet Cash"
                                    },
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = SawariAmber,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = if (isCaptain) strings.captainReferralHeroHeadline else strings.passengerReferralHeroHeadline,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Text(
                            text = if (isCaptain) strings.captainReferralHeroSub else strings.passengerReferralHeroSub,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f),
                            lineHeight = 19.sp
                        )

                        if (!isCaptain && referralSettings.welcomeBonusAmount > 0L) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, SawariAmber.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = if (isHindi) {
                                        "दोस्त को भी ₹${referralSettings.welcomeBonusAmount} वेलकम बोनस (${referralSettings.welcomeBonusValidityHours} घंटे वैध)"
                                    } else {
                                        "Your friend also gets ₹${referralSettings.welcomeBonusAmount} Welcome Bonus (${referralSettings.welcomeBonusValidityHours}h validity)"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SawariAmber,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 2. Your Referral Code + Copy & Share Actions Card
            Sawari3DGlassCard(
                highlighted = true,
                accentColor = accentColor,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = strings.yourReferralCodeLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp
                    )

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = accentSurface,
                        border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = referralCode,
                                style = MaterialTheme.typography.headlineMedium,
                                fontFamily = FontFamily.Monospace,
                                color = TextPrimary,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 2.sp,
                                modifier = Modifier.testTag("referral_code_display")
                            )
                            Text(
                                text = strings.referralCodeHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = shareInvite,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isCaptain) SawariEmerald else SawariAmber,
                                contentColor = if (isCaptain) MaterialTheme.colorScheme.onSecondary else OnAmberText
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 50.dp)
                                .testTag("referral_share_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = strings.shareInviteAction,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = strings.shareInviteAction,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        OutlinedButton(
                            onClick = copyCode,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            border = BorderStroke(1.5.dp, accentColor),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = accentColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("referral_copy_code_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = strings.copyCodeAction,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = strings.copyCodeAction,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 3. Live 3-Metric Referral Summary Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ReferralStatBox(
                    label = strings.referralStatsInvited,
                    value = "${summary.totalInvited}",
                    accent = SawariBlue,
                    surfaceColor = SawariBlueSurface,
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
                    label = strings.referralStatsEarned,
                    value = if (isCaptain && summary.totalEarnedInr == 0L && summary.totalEarnedHours > 0L) {
                        "${summary.totalEarnedHours}h"
                    } else {
                        "₹${summary.totalEarnedInr}"
                    },
                    accent = SawariEmerald,
                    surfaceColor = SawariEmeraldSurface,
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

            // 5. How It Works (3-Step Guide)
            Sawari3DGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = strings.howItWorksTitle,
                        style = MaterialTheme.typography.titleMedium,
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
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.yourReferralsTitle,
                            style = MaterialTheme.typography.titleMedium,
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
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if (referrals.isEmpty()) {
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
                                text = strings.referralEmptyTitle,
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
                        referrals.forEachIndexed { idx, record ->
                            if (idx > 0) {
                                HorizontalDivider(color = GlassBorder)
                            }
                            ReferralHistoryRow(
                                record = record,
                                isCaptain = isCaptain,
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
        shape = RoundedCornerShape(16.dp),
        color = surfaceColor,
        border = BorderStroke(1.25.dp, accent.copy(alpha = 0.4f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = accent,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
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
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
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
    rewardedLabel: String,
    pendingLabel: String,
    passHoursSuffix: String
) {
    val dateFmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }
    val displayTime = remember(record.rewardedAt, record.createdAt) {
        val ts = if (record.isRewarded && record.rewardedAt > 0L) record.rewardedAt else record.createdAt
        if (ts > 0L) dateFmt.format(Date(ts)) else ""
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
                .background(if (record.isRewarded) SawariEmeraldSurface else SawariAmberSurface),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (record.isRewarded) Icons.Rounded.CheckCircle else Icons.Rounded.HourglassTop,
                contentDescription = null,
                tint = if (record.isRewarded) SawariEmerald else SawariAmberDark,
                modifier = Modifier.size(22.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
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
        }

        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = if (record.isRewarded) SawariEmeraldSurface else SawariAmberSurface
            ) {
                Text(
                    text = if (record.isRewarded) rewardedLabel else pendingLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (record.isRewarded) SawariEmeraldBright else SawariAmberDark,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            if (record.isRewarded) {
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
            }
        }
    }
}
