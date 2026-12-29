package Sawari.com.ui.screens

import android.graphics.Paint
import android.graphics.Typeface
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import Sawari.com.model.AdMobConfig
import Sawari.com.model.SAWARI_SPIN_WHEEL_SEGMENTS
import Sawari.com.model.SPIN_FREE_DAILY_QUOTA
import Sawari.com.model.SPIN_PAID_COST_INR
import Sawari.com.model.SawariUser
import Sawari.com.model.SpinDeductionOutcome
import Sawari.com.model.SpinWheelSegment
import Sawari.com.model.UserSpinState
import Sawari.com.model.computeSpinTargetRotationDeg
import Sawari.com.model.formatWalletInr
import Sawari.com.ui.components.Sawari3DGlassCard
import Sawari.com.ui.i18n.LocalSawariStrings
import Sawari.com.ui.i18n.SawariLanguage
import Sawari.com.ui.i18n.tr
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
import Sawari.com.util.SawariRewardedAdManager
import Sawari.com.util.SpinWheelSoundEngine
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

private enum class SpinClaimPhase {
    IDLE,
    DEDUCTING,
    SPINNING,
    NO_REWARD,
    PREPARING_AD,
    CREDITING_REWARD,
    CLAIMED,
    AD_INTERRUPTED,
    AD_RETRY
}

private fun formatSpinCountdown(remainingMs: Long): String {
    val totalSec = (remainingMs / 1000L).coerceAtLeast(0L)
    val hrs = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)
}

@Composable
fun SpinAndWinScreen(
    user: SawariUser,
    spinState: UserSpinState,
    spinAndWinEnabled: Boolean,
    adMobConfig: AdMobConfig? = null,
    rewardedAdManager: SawariRewardedAdManager,
    onStartSpin: (onDeducted: (SpinDeductionOutcome) -> Unit, onError: (String) -> Unit) -> Unit,
    onClaimReward: (segment: SpinWheelSegment, onClaimed: () -> Unit, onError: (String) -> Unit) -> Unit,
    onBack: () -> Unit
) {
    SpinAndWinScreen(
        walletBalanceDisplay = user.formattedWalletBalance,
        isCaptain = false,
        spinState = spinState,
        spinAndWinEnabled = spinAndWinEnabled,
        adMobConfig = adMobConfig,
        rewardedAdManager = rewardedAdManager,
        onStartSpin = onStartSpin,
        onClaimReward = onClaimReward,
        onBack = onBack
    )
}

@Composable
fun SpinAndWinScreen(
    walletBalanceDisplay: String,
    isCaptain: Boolean = false,
    spinState: UserSpinState,
    spinAndWinEnabled: Boolean,
    adMobConfig: AdMobConfig? = null,
    rewardedAdManager: SawariRewardedAdManager,
    onStartSpin: (onDeducted: (SpinDeductionOutcome) -> Unit, onError: (String) -> Unit) -> Unit,
    onClaimReward: (segment: SpinWheelSegment, onClaimed: () -> Unit, onError: (String) -> Unit) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val scope = rememberCoroutineScope()
    val strings = LocalSawariStrings.current
    val isHindi = strings.language == SawariLanguage.HINDI
    val walletName = if (isCaptain) strings.tr("Captain Wallet", "कैप्टन वॉलेट") else strings.tr("Sawari Wallet", "सवारी वॉलेट")
    val participantRoleLabel = if (isCaptain) strings.tr("captain", "कैप्टन") else strings.tr("passenger", "यात्री")

    val soundEngine = remember(context) { SpinWheelSoundEngine(context) }
    DisposableEffect(soundEngine) {
        onDispose { soundEngine.release() }
    }

    var isMuted by remember { mutableStateOf(false) }
    var claimPhase by remember { mutableStateOf(SpinClaimPhase.IDLE) }
    var landedSegment by remember { mutableStateOf<SpinWheelSegment?>(null) }
    var statusBannerText by remember { mutableStateOf<String?>(null) }
    var statusBannerIsError by remember { mutableStateOf(false) }

    val wheelRotation = remember { Animatable(0f) }
    val isAdReady by rewardedAdManager.isAdReady.collectAsStateWithLifecycle()
    val isAdLoading by rewardedAdManager.isAdLoading.collectAsStateWithLifecycle()

    // Live 1-second clock for 24h free-spin reset countdown
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    // Strict feature flag + central remote AdMob config guard
    LaunchedEffect(spinAndWinEnabled, adMobConfig) {
        rewardedAdManager.syncConfig(
            isFeatureEnabled = spinAndWinEnabled,
            config = adMobConfig
        )
        if (!spinAndWinEnabled) {
            onBack()
        }
    }

    val freeSpinsLeft = spinState.effectiveFreeSpinsRemaining(nowMs)
    val resetCountdownMs = spinState.nextResetRemainingMs(nowMs)
    val isBusySpinning = claimPhase == SpinClaimPhase.DEDUCTING ||
        claimPhase == SpinClaimPhase.SPINNING ||
        claimPhase == SpinClaimPhase.PREPARING_AD ||
        claimPhase == SpinClaimPhase.CREDITING_REWARD

    BackHandler(enabled = true) {
        if (!isBusySpinning) {
            onBack()
        }
    }

    fun triggerRewardedAdForSegment(segment: SpinWheelSegment) {
        val hostActivity = activity
        if (hostActivity == null || hostActivity.isFinishing || hostActivity.isDestroyed) {
            claimPhase = SpinClaimPhase.AD_RETRY
            statusBannerText = strings.tr(
                "Unable to open video ad right now. Tap Retry to claim ${segment.label}.",
                "अभी वीडियो विज्ञापन नहीं खुल पा रहा है। ${segment.label} क्लेम करने के लिए पुनः प्रयास करें।"
            )
            statusBannerIsError = true
            return
        }
        claimPhase = SpinClaimPhase.PREPARING_AD
        statusBannerText = strings.tr(
            "Opening Rewarded Video Ad to claim ${segment.label}...",
            "${segment.label} क्लेम करने के लिए वीडियो विज्ञापन खुल रहा है..."
        )
        statusBannerIsError = false

        rewardedAdManager.showRewardedAd(
            activity = hostActivity,
            isFeatureEnabled = spinAndWinEnabled,
            config = adMobConfig,
            onUserEarnedReward = {
                // Strictly credit wallet ONLY inside AdMob's onUserEarnedReward callback
                claimPhase = SpinClaimPhase.CREDITING_REWARD
                onClaimReward(
                    segment,
                    {
                        soundEngine.playRewardClaimFanfare()
                        claimPhase = SpinClaimPhase.CLAIMED
                        statusBannerText = strings.tr(
                            "${segment.label} has been credited directly to your Bonus Wallet!",
                            "${segment.label} सीधे आपके बोनस वॉलेट में जमा हो गए हैं!"
                        )
                        statusBannerIsError = false
                    },
                    { errMsg ->
                        claimPhase = SpinClaimPhase.AD_RETRY
                        statusBannerText = errMsg
                        statusBannerIsError = true
                    }
                )
            },
            onAdDismissedWithoutReward = {
                claimPhase = SpinClaimPhase.AD_INTERRUPTED
                statusBannerText = strings.tr(
                    "Video closed early. Watch the full Rewarded Ad to credit ${segment.label} to your wallet.",
                    "वीडियो जल्दी बंद हो गया। वॉलेट में ${segment.label} पाने के लिए पूरा विज्ञापन देखें।"
                )
                statusBannerIsError = true
            },
            onAdUnavailable = { errMsg ->
                claimPhase = SpinClaimPhase.AD_RETRY
                statusBannerText = strings.tr(
                    "Ad unavailable ($errMsg). Tap below to watch the ad and claim ${segment.label}.",
                    "विज्ञापन उपलब्ध नहीं है ($errMsg)। विज्ञापन देखकर ${segment.label} पाने के लिए नीचे टैप करें।"
                )
                statusBannerIsError = true
            }
        )
    }

    fun handleSpinClick() {
        if (isBusySpinning || !spinAndWinEnabled) return
        if (
            claimPhase == SpinClaimPhase.AD_INTERRUPTED ||
            claimPhase == SpinClaimPhase.AD_RETRY ||
            claimPhase == SpinClaimPhase.NO_REWARD
        ) {
            landedSegment = null
        }

        claimPhase = SpinClaimPhase.DEDUCTING
        statusBannerText = null
        statusBannerIsError = false

        // Strictly deduct 1 free spin OR ₹2 from wallet IMMEDIATELY on tap before spinning starts
        onStartSpin(
            { outcome ->
                landedSegment = outcome.segment
                claimPhase = SpinClaimPhase.SPINNING
                scope.launch {
                    val segmentCount = SAWARI_SPIN_WHEEL_SEGMENTS.size
                    val sweep = 360f / segmentCount.toFloat()
                    val startDeg = wheelRotation.value
                    val targetDeg = computeSpinTargetRotationDeg(
                        currentRotationDeg = startDeg,
                        winningIndex = outcome.segment.index,
                        segmentCount = segmentCount,
                        fullRotations = 6
                    )
                    val totalDelta = (targetDeg - startDeg).coerceAtLeast(1f)
                    var lastTickStep = floor(startDeg / sweep).toInt()

                    wheelRotation.animateTo(
                        targetValue = targetDeg,
                        animationSpec = tween(
                            durationMillis = 4200,
                            easing = CubicBezierEasing(0.12f, 0.84f, 0.22f, 1.0f)
                        )
                    ) {
                        val step = floor(value / sweep).toInt()
                        if (step != lastTickStep) {
                            lastTickStep = step
                            val progress = ((value - startDeg) / totalDelta).coerceIn(0f, 1f)
                            val dynamicRate = 1.18f - (0.28f * progress)
                            soundEngine.playSpinTick(rate = dynamicRate)
                        }
                    }

                    // Wheel stopped cleanly on landed segment
                    if (outcome.segment.isNoReward) {
                        soundEngine.playBetterLuckTone()
                        claimPhase = SpinClaimPhase.NO_REWARD
                        statusBannerText = strings.tr(
                            "Better luck next time! Spin again for another chance to win cash.",
                            "अगली बार बेहतर किस्मत! नकद जीतने के लिए फिर से स्पिन करें।"
                        )
                        statusBannerIsError = false
                    } else {
                        // Loud, distinct winning bell sound effect when user wins a prize
                        soundEngine.playWinningBell()
                        claimPhase = SpinClaimPhase.PREPARING_AD
                        statusBannerText = strings.tr(
                            "You won ${outcome.segment.label}! Watch the video ad to claim.",
                            "आपने ${outcome.segment.label} जीते! क्लेम करने के लिए वीडियो विज्ञापन देखें।"
                        )
                        statusBannerIsError = false
                        delay(800L)
                        triggerRewardedAdForSegment(outcome.segment)
                    }
                }
            },
            { errMsg ->
                claimPhase = SpinClaimPhase.IDLE
                statusBannerText = errMsg
                statusBannerIsError = true
            }
        )
    }

    // Continuous RGB rainbow cycle + neon glow pulse for the animated wheel
    val rgbTransition = rememberInfiniteTransition(label = "wheel_rgb_lighting")
    val rgbHueShift by rgbTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rgb_hue_shift"
    )
    val rimPulse by rgbTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 520),
            repeatMode = RepeatMode.Reverse
        ),
        label = "rim_pulse"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { if (!isBusySpinning) onBack() },
                    enabled = !isBusySpinning,
                    modifier = Modifier.testTag("spin_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = strings.back,
                        tint = TextPrimary
                    )
                }
                Column {
                    Text(
                        text = strings.tr("Spin & Win", "स्पिन एंड विन"),
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = strings.tr("Win instant Bonus Wallet cash", "तुरंत बोनस वॉलेट कैश जीतें"),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = SawariEmeraldSurface,
                    border = BorderStroke(1.dp, SawariEmerald.copy(alpha = 0.5f)),
                    modifier = Modifier.testTag("spin_wallet_balance_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalanceWallet,
                            contentDescription = strings.tr("Wallet Balance", "वॉलेट बैलेंस"),
                            tint = SawariEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = walletBalanceDisplay,
                            style = MaterialTheme.typography.labelLarge,
                            color = SawariEmeraldBright,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                IconButton(
                    onClick = {
                        isMuted = !isMuted
                        soundEngine.isMuted = isMuted
                    },
                    modifier = Modifier.testTag("spin_sound_toggle_button")
                ) {
                    Icon(
                        imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = if (isMuted) {
                            strings.tr("Unmute Spin Sounds", "आवाज़ चालू करें")
                        } else {
                            strings.tr("Mute Spin Sounds", "आवाज़ बंद करें")
                        },
                        tint = if (isMuted) TextSecondary else SawariAmberDark
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Free Spins Quota & 24h Countdown Card
            Sawari3DGlassCard(
                highlighted = true,
                accentColor = if (freeSpinsLeft > 0) SawariAmber else SawariBlue,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .testTag("spin_quota_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Stars,
                                contentDescription = null,
                                tint = SawariAmberDark,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = if (freeSpinsLeft > 0) {
                                    strings.tr(
                                        "$freeSpinsLeft / $SPIN_FREE_DAILY_QUOTA Free Spins Available",
                                        "$freeSpinsLeft / $SPIN_FREE_DAILY_QUOTA मुफ़्त स्पिन उपलब्ध"
                                    )
                                } else {
                                    strings.tr(
                                        "0 Free Spins Left • Paid Spin ₹2",
                                        "0 मुफ़्त स्पिन शेष • पेड स्पिन ₹2"
                                    )
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.testTag("spin_free_count_text")
                            )
                        }

                        if (resetCountdownMs > 0L) {
                            Surface(
                                shape = CircleShape,
                                color = SawariBlueSurface,
                                border = BorderStroke(1.dp, SawariBlue.copy(alpha = 0.4f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Timer,
                                        contentDescription = null,
                                        tint = SawariBlue,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = formatSpinCountdown(resetCountdownMs),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SawariBlue,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // 3 Free Spin Token Pills + Total Won Badge
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            repeat(SPIN_FREE_DAILY_QUOTA) { idx ->
                                val available = idx < freeSpinsLeft
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (available) SawariAmberSurface else ElevatedCard,
                                    border = BorderStroke(
                                        1.dp,
                                        if (available) SawariAmber else GlassBorder
                                    )
                                ) {
                                    Text(
                                        text = if (available) {
                                            strings.tr("FREE #${idx + 1}", "मुफ़्त #${idx + 1}")
                                        } else {
                                            strings.tr("USED", "उपयोग")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (available) SawariAmberDark else TextSecondary,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = "${strings.tr("Won", "जीता")}: ${formatWalletInr(spinState.totalWonInr)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = SawariEmerald,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            // Interactive 8-Segment RGB Illuminated Spin Wheel + Top Pointer
            val hubRgbAccent = Color.hsv(rgbHueShift % 360f, 0.90f, 1.0f)
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.94f)
                    .widthIn(max = 350.dp)
                    .aspectRatio(1f)
                    .testTag("spin_wheel_canvas"),
                contentAlignment = Alignment.Center
            ) {
                SawariSpinWheelCanvas(
                    rotationDeg = wheelRotation.value,
                    rgbHueShift = rgbHueShift,
                    rimPulse = rimPulse,
                    isSpinning = claimPhase == SpinClaimPhase.SPINNING,
                    isHindi = isHindi,
                    segments = SAWARI_SPIN_WHEEL_SEGMENTS,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 14.dp)
                )

                // Top 12 o'clock Golden Pointer with RGB accent glow
                Canvas(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .size(width = 38.dp, height = 36.dp)
                ) {
                    val path = Path().apply {
                        moveTo(size.width / 2f, size.height)
                        lineTo(0f, 4f)
                        lineTo(size.width, 4f)
                        close()
                    }
                    drawPath(
                        path = path,
                        color = hubRgbAccent.copy(alpha = 0.45f),
                        style = Stroke(width = 9f)
                    )
                    drawPath(path = path, color = Color(0xFFFFD54F))
                    drawPath(
                        path = path,
                        color = Color(0xFF92400E),
                        style = Stroke(width = 3.5f)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 4.5f,
                        center = Offset(size.width / 2f, 11f)
                    )
                }

                // Center Hub Emblem with synced RGB neon ring
                Surface(
                    onClick = { handleSpinClick() },
                    enabled = !isBusySpinning,
                    shape = CircleShape,
                    color = Color(0xFF0F172A),
                    border = BorderStroke(3.dp, hubRgbAccent),
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .padding(top = 14.dp)
                        .size(68.dp)
                        .testTag("spin_wheel_center_hub")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isBusySpinning) {
                            CircularProgressIndicator(
                                color = hubRgbAccent,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(26.dp)
                            )
                        } else {
                            Text(
                                text = strings.tr("SPIN", "स्पिन"),
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFFFACC15),
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
            }

            // Dynamic Status / Claim Result Card
            AnimatedVisibility(
                visible = statusBannerText != null || landedSegment != null,
                enter = fadeIn() + scaleIn(initialScale = 0.94f)
            ) {
                val seg = landedSegment
                val isClaimed = claimPhase == SpinClaimPhase.CLAIMED
                val isNoReward = claimPhase == SpinClaimPhase.NO_REWARD
                val needsAdRetry = claimPhase == SpinClaimPhase.AD_INTERRUPTED || claimPhase == SpinClaimPhase.AD_RETRY
                val cardAccent = when {
                    isClaimed -> SawariEmerald
                    isNoReward -> SawariBlue
                    statusBannerIsError -> SawariCoral
                    else -> SawariAmber
                }
                val cardBg = when {
                    isClaimed -> SawariEmeraldSurface
                    isNoReward -> SawariBlueSurface
                    statusBannerIsError -> SawariCoralSurface
                    else -> SawariAmberSurface
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cardBg,
                    border = BorderStroke(1.25.dp, cardAccent.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                        .testTag("spin_result_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (
                            seg != null && (
                                isClaimed ||
                                    isNoReward ||
                                    needsAdRetry ||
                                    claimPhase == SpinClaimPhase.PREPARING_AD ||
                                    claimPhase == SpinClaimPhase.CREDITING_REWARD
                                )
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (isClaimed) Icons.Rounded.CheckCircle else Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = cardAccent,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = when {
                                        isNoReward -> strings.tr("Better luck next time", "अगली बार बेहतर किस्मत")
                                        isClaimed -> strings.tr("Reward Claimed: ${seg.label}", "इनाम प्राप्त: ${seg.label}")
                                        else -> strings.tr("Prize Landed: ${seg.label}", "इनाम मिला: ${seg.label}")
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        if (!statusBannerText.isNullOrBlank()) {
                            Text(
                                text = statusBannerText.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (statusBannerIsError) SawariCoral else TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            )
                        }

                        if (needsAdRetry && seg != null) {
                            Button(
                                onClick = { triggerRewardedAdForSegment(seg) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SawariEmerald,
                                    contentColor = MaterialTheme.colorScheme.onSecondary
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("spin_watch_ad_retry_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = strings.tr(
                                        "Watch Full Video Ad to Claim ${seg.label}",
                                        "${seg.label} क्लेम करने के लिए पूरा वीडियो विज्ञापन देखें"
                                    ),
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }

            // Primary Spin CTA Button
            val spinCtaText = when {
                claimPhase == SpinClaimPhase.DEDUCTING -> strings.tr("Starting Spin...", "स्पिन शुरू हो रहा है...")
                claimPhase == SpinClaimPhase.SPINNING -> strings.tr("Spinning Wheel...", "पहिया घूम रहा है...")
                claimPhase == SpinClaimPhase.PREPARING_AD -> strings.tr("Loading Rewarded Video Ad...", "वीडियो विज्ञापन लोड हो रहा है...")
                claimPhase == SpinClaimPhase.CREDITING_REWARD -> strings.tr("Crediting Reward to Wallet...", "इनाम वॉलेट में जमा हो रहा है...")
                freeSpinsLeft > 0 -> strings.tr("SPIN FREE ($freeSpinsLeft Left)", "मुफ़्त स्पिन करें ($freeSpinsLeft शेष)")
                else -> strings.tr(
                    "SPIN NOW (${formatWalletInr(SPIN_PAID_COST_INR)} from Wallet)",
                    "अभी स्पिन करें (वॉलेट से ${formatWalletInr(SPIN_PAID_COST_INR)})"
                )
            }

            Button(
                onClick = { handleSpinClick() },
                enabled = !isBusySpinning && spinAndWinEnabled,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (freeSpinsLeft > 0) SawariAmber else SawariEmerald,
                    contentColor = if (freeSpinsLeft > 0) OnAmberText else Color.White
                ),
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(vertical = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .height(56.dp)
                    .testTag("spin_wheel_button")
            ) {
                if (isBusySpinning) {
                    CircularProgressIndicator(
                        color = if (freeSpinsLeft > 0) OnAmberText else Color.White,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Casino,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = spinCtaText,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            // Ad Readiness Indicator Pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isAdReady -> SawariEmerald
                                isAdLoading -> SawariAmber
                                else -> TextSecondary
                            }
                        )
                )
                Text(
                    text = when {
                        adMobConfig == null -> strings.tr("Fetching AdMob configuration...", "विज्ञापन सेटिंग लोड हो रही है...")
                        isAdReady -> strings.tr("Rewarded Ad Ready • Watch full video after spin to claim", "विज्ञापन तैयार है • इनाम पाने के लिए स्पिन के बाद पूरा वीडियो देखें")
                        isAdLoading -> strings.tr("Preparing Rewarded Video Ad...", "वीडियो विज्ञापन तैयार हो रहा है...")
                        else -> strings.tr("Rewarded Ad will load automatically after spin", "स्पिन के बाद विज्ञापन अपने आप लोड होगा")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }

            // Rules Card (explanatory text only — visual reward boxes removed)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CharcoalSurface,
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .testTag("spin_rules_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = strings.tr("Wheel Rewards & Rules", "स्पिन व्हील इनाम और नियम"),
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.ExtraBold
                    )

                    Text(
                        text = strings.tr(
                            "• Every $participantRoleLabel gets 3 Free Spins every 24 hours.\n" +
                                "• After free spins are used, each extra spin costs ₹2 deducted immediately from your $walletName.\n" +
                                "• After the wheel stops on a cash prize, watch the full Rewarded Video Ad to credit your won prize directly to your Bonus Wallet.",
                            "• हर $participantRoleLabel को हर 24 घंटे में 3 मुफ़्त स्पिन मिलते हैं।\n" +
                                "• मुफ़्त स्पिन खत्म होने के बाद हर अतिरिक्त स्पिन के लिए $walletName से तुरंत ₹2 कटेंगे।\n" +
                                "• नकद इनाम पर पहिया रुकने के बाद पूरा वीडियो विज्ञापन देखें ताकि जीती हुई राशि सीधे आपके बोनस वॉलेट में जमा हो सके।"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun SawariSpinWheelCanvas(
    rotationDeg: Float,
    rgbHueShift: Float,
    rimPulse: Float,
    isSpinning: Boolean,
    isHindi: Boolean,
    segments: List<SpinWheelSegment>,
    modifier: Modifier = Modifier
) {
    val textPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }

    Canvas(modifier = modifier) {
        val diameter = size.minDimension
        val fullRadius = diameter / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        val haloPadding = fullRadius * 0.085f
        val radius = fullRadius - haloPadding
        val rimThickness = radius * 0.125f
        val wheelRadius = radius - rimThickness

        // 1. Animated RGB Outer Neon Glow Halo
        val haloHueA = (rgbHueShift) % 360f
        val haloHueB = (rgbHueShift + 120f) % 360f
        val haloHueC = (rgbHueShift + 240f) % 360f
        val glowIntensity = if (isSpinning) 0.58f + 0.25f * rimPulse else 0.38f + 0.18f * rimPulse

        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.72f to Color.Transparent,
                    0.86f to Color.hsv(haloHueA, 0.95f, 1.0f).copy(alpha = glowIntensity),
                    0.94f to Color.hsv(haloHueB, 0.95f, 1.0f).copy(alpha = glowIntensity * 0.65f),
                    1.00f to Color.Transparent
                ),
                center = center,
                radius = fullRadius
            ),
            radius = fullRadius,
            center = center
        )

        // 2. Rotating Full-Spectrum RGB Rim Ring
        val rgbRimColors = listOf(
            Color.hsv((rgbHueShift + 0f) % 360f, 0.96f, 1.0f),
            Color.hsv((rgbHueShift + 60f) % 360f, 0.96f, 1.0f),
            Color.hsv((rgbHueShift + 120f) % 360f, 0.96f, 1.0f),
            Color.hsv((rgbHueShift + 180f) % 360f, 0.96f, 1.0f),
            Color.hsv((rgbHueShift + 240f) % 360f, 0.96f, 1.0f),
            Color.hsv((rgbHueShift + 300f) % 360f, 0.96f, 1.0f),
            Color.hsv((rgbHueShift + 360f) % 360f, 0.96f, 1.0f)
        )
        drawCircle(
            brush = Brush.sweepGradient(colors = rgbRimColors, center = center),
            radius = radius,
            center = center
        )

        // Dark metallic LED bezel channel to make RGB lights pop vividly
        drawCircle(
            color = Color(0xFF0B1120),
            radius = radius - (rimThickness * 0.18f),
            center = center
        )
        drawCircle(
            color = Color.hsv(haloHueC, 0.9f, 1.0f).copy(alpha = 0.7f),
            radius = wheelRadius + 3.5f,
            center = center,
            style = Stroke(width = 3f)
        )

        // 3. 24 Chasing RGB LED Bulbs around the Wheel Bezel
        val bulbCount = 24
        val bulbOrbit = radius - (rimThickness * 0.52f)
        val bulbRadius = (rimThickness * 0.22f).coerceAtLeast(3.5f)
        val chaseBoost = if (isSpinning) (rotationDeg * 1.4f) else 0f
        for (i in 0 until bulbCount) {
            val angleRad = (i * (360.0 / bulbCount) - 90.0) * PI / 180.0
            val bx = center.x + (bulbOrbit * cos(angleRad)).toFloat()
            val by = center.y + (bulbOrbit * sin(angleRad)).toFloat()
            val bulbHue = (((rgbHueShift + chaseBoost) + i * (360f / bulbCount)) % 360f + 360f) % 360f
            val lit = if (i % 2 == 0) rimPulse else (1f - rimPulse)
            val ledColor = Color.hsv(bulbHue, 0.95f, 1.0f)

            // Soft RGB LED aura
            drawCircle(
                color = ledColor.copy(alpha = 0.35f + 0.40f * lit),
                radius = bulbRadius * 1.95f,
                center = Offset(bx, by)
            )
            // Bright colored LED bulb
            drawCircle(
                color = ledColor.copy(alpha = 0.75f + 0.25f * lit),
                radius = bulbRadius,
                center = Offset(bx, by)
            )
            // Specular hot core
            drawCircle(
                color = Color.White.copy(alpha = 0.55f + 0.45f * lit),
                radius = bulbRadius * 0.42f,
                center = Offset(bx, by)
            )
        }

        // 4. Rotating 8-Slice Prize Wheel + Multi-Line Crisp Radial Text
        val sweep = 360f / segments.size.toFloat()
        val topLeft = Offset(center.x - wheelRadius, center.y - wheelRadius)
        val arcSize = Size(wheelRadius * 2f, wheelRadius * 2f)

        rotate(degrees = rotationDeg, pivot = center) {
            segments.forEachIndexed { idx, segment ->
                val startAngle = -90f + idx * sweep
                drawArc(
                    color = Color(segment.sliceColorHex),
                    startAngle = startAngle,
                    sweepAngle = sweep,
                    useCenter = true,
                    topLeft = topLeft,
                    size = arcSize
                )
                drawArc(
                    color = Color.White.copy(alpha = 0.48f),
                    startAngle = startAngle,
                    sweepAngle = sweep,
                    useCenter = true,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = 2.5f)
                )

                // Draw segment prize text rotated along the slice bisector (supports multi-line for "Better luck next time")
                val midAngleDeg = startAngle + sweep / 2f
                val canvas = drawContext.canvas.nativeCanvas
                canvas.save()
                canvas.rotate(midAngleDeg + 90f, center.x, center.y)
                textPaint.color = segment.textColorHex.toInt()
                val lines = if (isHindi && segment.isNoReward) {
                    listOf("अगली बार", "बेहतर किस्मत")
                } else {
                    segment.wheelDisplayLines
                }
                if (lines.size > 1) {
                    val fontSize = (wheelRadius * 0.098f).coerceIn(19f, 30f)
                    textPaint.textSize = fontSize
                    val lineSpacing = fontSize * 1.18f
                    val baseY = center.y - (wheelRadius * 0.67f)
                    lines.forEachIndexed { lineIdx, lineText ->
                        canvas.drawText(lineText, center.x, baseY + (lineIdx * lineSpacing), textPaint)
                    }
                } else {
                    textPaint.textSize = (wheelRadius * 0.145f).coerceIn(25f, 42f)
                    val textY = center.y - (wheelRadius * 0.62f)
                    canvas.drawText(segment.label, center.x, textY, textPaint)
                }
                canvas.restore()
            }

            // Peg pins on each wedge boundary with glowing RGB highlight
            segments.indices.forEach { idx ->
                val edgeRad = (-90.0 + idx * sweep) * PI / 180.0
                val px = center.x + ((wheelRadius - 6f) * cos(edgeRad)).toFloat()
                val py = center.y + ((wheelRadius - 6f) * sin(edgeRad)).toFloat()
                val pegHue = (rgbHueShift + idx * (360f / segments.size)) % 360f
                drawCircle(
                    color = Color.hsv(pegHue, 0.85f, 1.0f),
                    radius = 5.5f,
                    center = Offset(px, py)
                )
                drawCircle(
                    color = Color.White,
                    radius = 2.5f,
                    center = Offset(px, py)
                )
            }
        }
    }
}
