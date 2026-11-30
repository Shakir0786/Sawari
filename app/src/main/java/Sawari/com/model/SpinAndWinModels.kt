package Sawari.com.model

import androidx.annotation.Keep
import com.google.firebase.database.IgnoreExtraProperties
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong
import kotlin.random.Random

const val SAWARI_ADMOB_APP_ID = "ca-app-pub-6790585358479864~1789501374"
const val SAWARI_SPIN_REWARDED_AD_UNIT_ID = "ca-app-pub-6790585358479864/5521309937"
const val SPIN_FREE_DAILY_QUOTA = 3
const val SPIN_RESET_WINDOW_MS = 24L * 3_600_000L
const val SPIN_PAID_COST_INR = 2.0

private val ADMOB_APP_ID_REGEX = Regex("^ca-app-pub-\\d+~\\d+$")
private val ADMOB_AD_UNIT_ID_REGEX = Regex("^ca-app-pub-\\d+/\\d+$")

fun isValidAdMobAppId(value: String): Boolean = ADMOB_APP_ID_REGEX.matches(value.trim())

fun isValidAdMobUnitId(value: String): Boolean = ADMOB_AD_UNIT_ID_REGEX.matches(value.trim())

/**
 * Central Firebase-managed Google AdMob configuration.
 * All IDs can be updated remotely from the Sawari Admin Panel under `/appConfig/admobConfig`
 * (or `/appConfig/adMobConfig`, `/appConfig/admob`, `/appConfig/spinAndWin`, `/appConfig/appSettings`).
 */
@Keep
@IgnoreExtraProperties
data class AdMobConfig(
    val appId: String = SAWARI_ADMOB_APP_ID,
    val rewardedAdUnitId: String = SAWARI_SPIN_REWARDED_AD_UNIT_ID,
    val bannerAdUnitId: String = "",
    val interstitialAdUnitId: String = "",
    val appOpenAdUnitId: String = "",
    val nativeAdUnitId: String = "",
    val updatedAt: Long = 0L
) {
    val effectiveAppId: String
        get() = appId.trim().takeIf { isValidAdMobAppId(it) } ?: SAWARI_ADMOB_APP_ID

    val effectiveRewardedAdUnitId: String
        get() = rewardedAdUnitId.trim().takeIf { isValidAdMobUnitId(it) } ?: SAWARI_SPIN_REWARDED_AD_UNIT_ID

    val effectiveBannerAdUnitId: String
        get() = bannerAdUnitId.trim().takeIf { isValidAdMobUnitId(it) }.orEmpty()

    val effectiveInterstitialAdUnitId: String
        get() = interstitialAdUnitId.trim().takeIf { isValidAdMobUnitId(it) }.orEmpty()

    val effectiveAppOpenAdUnitId: String
        get() = appOpenAdUnitId.trim().takeIf { isValidAdMobUnitId(it) }.orEmpty()

    val effectiveNativeAdUnitId: String
        get() = nativeAdUnitId.trim().takeIf { isValidAdMobUnitId(it) }.orEmpty()
}

/**
 * Resolves remote AdMob IDs fetched from Firebase central config, validating each ID format
 * and falling back safely to default Sawari IDs when optional fields are blank or invalid.
 */
fun resolveAdMobConfig(
    remoteAppId: String?,
    remoteRewardedAdUnitId: String?,
    remoteBannerAdUnitId: String? = null,
    remoteInterstitialAdUnitId: String? = null,
    remoteAppOpenAdUnitId: String? = null,
    remoteNativeAdUnitId: String? = null,
    updatedAt: Long = 0L
): AdMobConfig {
    val cleanAppId = remoteAppId?.trim().orEmpty()
    val cleanRewarded = remoteRewardedAdUnitId?.trim().orEmpty()
    val cleanBanner = remoteBannerAdUnitId?.trim().orEmpty()
    val cleanInterstitial = remoteInterstitialAdUnitId?.trim().orEmpty()
    val cleanAppOpen = remoteAppOpenAdUnitId?.trim().orEmpty()
    val cleanNative = remoteNativeAdUnitId?.trim().orEmpty()

    return AdMobConfig(
        appId = if (isValidAdMobAppId(cleanAppId)) cleanAppId else SAWARI_ADMOB_APP_ID,
        rewardedAdUnitId = if (isValidAdMobUnitId(cleanRewarded)) cleanRewarded else SAWARI_SPIN_REWARDED_AD_UNIT_ID,
        bannerAdUnitId = if (isValidAdMobUnitId(cleanBanner)) cleanBanner else "",
        interstitialAdUnitId = if (isValidAdMobUnitId(cleanInterstitial)) cleanInterstitial else "",
        appOpenAdUnitId = if (isValidAdMobUnitId(cleanAppOpen)) cleanAppOpen else "",
        nativeAdUnitId = if (isValidAdMobUnitId(cleanNative)) cleanNative else "",
        updatedAt = updatedAt
    )
}

data class SpinWheelSegment(
    val index: Int,
    val label: String,
    val amountInr: Double,
    val paise: Long,
    val weight: Int,
    val sliceColorHex: Long,
    val textColorHex: Long = 0xFFFFFFFFL,
    val wheelDisplayLines: List<String> = listOf(label)
) {
    val isNoReward: Boolean
        get() = amountInr <= 0.0 || paise <= 0L
}

/**
 * 8 Spin & Win wheel segments (7 cash amounts + 'Better luck next time') with weighted
 * probabilities so 'Better luck next time' and lower cash amounts occur much more frequently
 * than higher jackpot rewards.
 *
 * Total weight = 1000:
 * - 50 पैसे (₹0.50)       : 30.0%
 * - ₹1                     : 20.0%
 * - ₹1.50                  : 10.0%
 * - ₹2                     :  7.0%
 * - ₹5                     :  4.0%
 * - ₹10                    :  2.0%
 * - ₹20                    :  0.5%
 * - Better luck next time  : 26.5%
 */
val SAWARI_SPIN_WHEEL_SEGMENTS: List<SpinWheelSegment> = listOf(
    SpinWheelSegment(
        index = 0,
        label = "50 पैसे",
        amountInr = 0.50,
        paise = 50L,
        weight = 300,
        sliceColorHex = 0xFFF59E0BL, // Warm Amber
        textColorHex = 0xFF1F1600L
    ),
    SpinWheelSegment(
        index = 1,
        label = "₹1",
        amountInr = 1.00,
        paise = 100L,
        weight = 200,
        sliceColorHex = 0xFF10B981L, // Emerald
        textColorHex = 0xFFFFFFFFL
    ),
    SpinWheelSegment(
        index = 2,
        label = "₹1.50",
        amountInr = 1.50,
        paise = 150L,
        weight = 100,
        sliceColorHex = 0xFF2563EBL, // Royal Blue
        textColorHex = 0xFFFFFFFFL
    ),
    SpinWheelSegment(
        index = 3,
        label = "₹2",
        amountInr = 2.00,
        paise = 200L,
        weight = 70,
        sliceColorHex = 0xFFF97316L, // Vibrant Orange
        textColorHex = 0xFFFFFFFFL
    ),
    SpinWheelSegment(
        index = 4,
        label = "₹5",
        amountInr = 5.00,
        paise = 500L,
        weight = 40,
        sliceColorHex = 0xFF7C3AEDL, // Violet
        textColorHex = 0xFFFFFFFFL
    ),
    SpinWheelSegment(
        index = 5,
        label = "₹10",
        amountInr = 10.00,
        paise = 1000L,
        weight = 20,
        sliceColorHex = 0xFFE11D48L, // Crimson Rose
        textColorHex = 0xFFFFFFFFL
    ),
    SpinWheelSegment(
        index = 6,
        label = "₹20",
        amountInr = 20.00,
        paise = 2000L,
        weight = 5,
        sliceColorHex = 0xFF0F172AL, // Royal Obsidian Jackpot
        textColorHex = 0xFFFACC15L
    ),
    SpinWheelSegment(
        index = 7,
        label = "Better luck next time",
        amountInr = 0.0,
        paise = 0L,
        weight = 265,
        sliceColorHex = 0xFF334155L, // Deep Slate
        textColorHex = 0xFFF8FAFCL,
        wheelDisplayLines = listOf("Better luck", "next time")
    )
)

/**
 * Selects a wheel segment using weighted random probability.
 * [randomRoll] is clamped into [0.0, 1.0) so deterministic unit testing is straightforward.
 */
fun selectWeightedSpinSegment(
    randomRoll: Double = Random.nextDouble(),
    segments: List<SpinWheelSegment> = SAWARI_SPIN_WHEEL_SEGMENTS
): SpinWheelSegment {
    require(segments.isNotEmpty()) { "Spin wheel segments cannot be empty." }
    val totalWeight = segments.sumOf { it.weight.coerceAtLeast(1) }
    val safeRoll = randomRoll.coerceIn(0.0, 0.999999999)
    val target = safeRoll * totalWeight.toDouble()
    var cumulative = 0.0
    for (segment in segments) {
        cumulative += segment.weight.coerceAtLeast(1)
        if (target < cumulative) {
            return segment
        }
    }
    return segments.first()
}

/**
 * Computes the clockwise target wheel rotation (in degrees) from [currentRotationDeg]
 * so that [winningIndex] lands squarely centered under the 12 o'clock (-90°) pointer
 * after [fullRotations] complete turns.
 */
fun computeSpinTargetRotationDeg(
    currentRotationDeg: Float,
    winningIndex: Int,
    segmentCount: Int = SAWARI_SPIN_WHEEL_SEGMENTS.size,
    fullRotations: Int = 6
): Float {
    val safeCount = segmentCount.coerceAtLeast(1)
    val sweep = 360f / safeCount.toFloat()
    val safeIndex = ((winningIndex % safeCount) + safeCount) % safeCount
    // Slice i starts at (-90 + i * sweep) and its center is at (-90 + (i + 0.5) * sweep).
    // Rotating clockwise by R moves that center to (-90 + (i + 0.5) * sweep + R).
    // To align the center back to -90° (top pointer), we need R ≡ -(i + 0.5) * sweep (mod 360).
    val desiredMod = ((360f - ((safeIndex + 0.5f) * sweep)) % 360f + 360f) % 360f
    val currentMod = ((currentRotationDeg % 360f) + 360f) % 360f
    var delta = desiredMod - currentMod
    if (delta <= 0f) delta += 360f
    return currentRotationDeg + (fullRotations.coerceAtLeast(1) * 360f) + delta
}

@Keep
@IgnoreExtraProperties
data class UserSpinState(
    val freeSpinsUsedInWindow: Int = 0,
    val windowStartAt: Long = 0L,
    val totalSpins: Long = 0L,
    val totalWonInr: Double = 0.0,
    val lastSpinAt: Long = 0L
) {
    fun isWindowExpired(nowMillis: Long = System.currentTimeMillis()): Boolean =
        windowStartAt <= 0L || (nowMillis - windowStartAt) >= SPIN_RESET_WINDOW_MS

    fun effectiveFreeSpinsRemaining(nowMillis: Long = System.currentTimeMillis()): Int {
        if (isWindowExpired(nowMillis)) return SPIN_FREE_DAILY_QUOTA
        return (SPIN_FREE_DAILY_QUOTA - freeSpinsUsedInWindow).coerceIn(0, SPIN_FREE_DAILY_QUOTA)
    }

    fun nextResetRemainingMs(nowMillis: Long = System.currentTimeMillis()): Long {
        if (isWindowExpired(nowMillis)) return 0L
        if (freeSpinsUsedInWindow <= 0) return 0L
        return (windowStartAt + SPIN_RESET_WINDOW_MS - nowMillis).coerceAtLeast(0L)
    }
}

data class SpinDeductionOutcome(
    val usedFreeSpin: Boolean,
    val paidAmountInr: Double,
    val remainingFreeSpins: Int,
    val segment: SpinWheelSegment
)

/**
 * Formats an INR wallet amount cleanly: whole rupees render as "₹10", fractional paise
 * render as "₹10.50" or "₹0.50".
 */
fun formatWalletInr(amount: Double): String {
    val roundedPaise = (amount * 100.0).roundToLong()
    val sign = if (roundedPaise < 0L) "-" else ""
    val absPaise = abs(roundedPaise)
    val rupees = absPaise / 100L
    val paise = absPaise % 100L
    return if (paise == 0L) {
        "${sign}₹$rupees"
    } else {
        String.format(Locale.US, "%s₹%d.%02d", sign, rupees, paise)
    }
}

/**
 * Resolves whether Spin & Win is enabled for Captains from Firebase RTDB flags.
 * Dedicated Captain flags take strict precedence so Admin can enable/disable Captain Spin & Win
 * independently from Passengers; if no dedicated Captain flag is configured, falls back to the
 * shared `spin_and_win_enabled` flag. Strictly defaults to `false` when unset.
 */
fun resolveCaptainSpinAndWinEnabled(
    captainConfigDirect: Boolean?,
    captainSpinNode: Boolean?,
    captainSettingsFlag: Boolean?,
    captainRootFlag: Boolean?,
    sharedSpinAndWinEnabled: Boolean?
): Boolean =
    captainConfigDirect
        ?: captainSpinNode
        ?: captainSettingsFlag
        ?: captainRootFlag
        ?: sharedSpinAndWinEnabled
        ?: false

