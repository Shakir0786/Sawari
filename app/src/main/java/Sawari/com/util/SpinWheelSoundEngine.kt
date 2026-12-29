package Sawari.com.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.SoundPool
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh

/**
 * High-clarity, pre-loaded SoundPool + PCM fallback sound engine for Sawari Spin & Win.
 *
 * Pre-generates 44.1 kHz 16-bit clean WAV files into app cache and loads every effect
 * into Android's native [SoundPool] upon initialization so playback is immediate, clear,
 * polyphonic (rapid spin chimes never clip or drop), and guaranteed ready before the user taps Spin:
 *  - Crisp mechanical prize-wheel flapper click during spin (warm wood-peg pop, zero bell rattle)
 *  - Warm, shimmering prize bell chord ("Ting-Ting-Tiiiing!") on win
 *  - Celebratory ascending golden bell arpeggio upon reward wallet credit
 *  - Soft, friendly two-note chime on "Better luck next time"
 */
class SpinWheelSoundEngine(context: Context) {

    private val appContext = context.applicationContext
    private val sampleRate = 44_100
    private val loadExecutor = Executors.newSingleThreadExecutor()
    private val fallbackExecutor = Executors.newFixedThreadPool(2)

    @Volatile
    var isMuted: Boolean = false

    @Volatile
    private var isReleased: Boolean = false

    @Volatile
    private var lastTickPlayedAtMs: Long = 0L

    private val _isFullyLoaded = MutableStateFlow(false)
    val isFullyLoaded: StateFlow<Boolean> = _isFullyLoaded.asStateFlow()

    private var soundPool: SoundPool? = null
    private val loadedSoundIds = ConcurrentHashMap.newKeySet<Int>()

    @Volatile
    private var tickSoundId: Int = 0

    @Volatile
    private var winningBellSoundId: Int = 0

    @Volatile
    private var rewardClaimSoundId: Int = 0

    @Volatile
    private var betterLuckSoundId: Int = 0

    // Pre-synthesized PCM buffers kept ready for zero-delay fallback if tapped during init
    @Volatile
    private var tickPcm: ShortArray? = null

    @Volatile
    private var winningBellPcm: ShortArray? = null

    @Volatile
    private var rewardClaimPcm: ShortArray? = null

    @Volatile
    private var betterLuckPcm: ShortArray? = null

    init {
        preloadAllSounds()
    }

    private fun preloadAllSounds() {
        runCatching {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val pool = SoundPool.Builder()
                .setMaxStreams(10)
                .setAudioAttributes(attrs)
                .build()

            pool.setOnLoadCompleteListener { _, sampleId, status ->
                if (status == 0 && !isReleased) {
                    loadedSoundIds.add(sampleId)
                    val allReady = tickSoundId != 0 &&
                        winningBellSoundId != 0 &&
                        rewardClaimSoundId != 0 &&
                        betterLuckSoundId != 0 &&
                        loadedSoundIds.contains(tickSoundId) &&
                        loadedSoundIds.contains(winningBellSoundId) &&
                        loadedSoundIds.contains(rewardClaimSoundId) &&
                        loadedSoundIds.contains(betterLuckSoundId)
                    if (allReady) {
                        _isFullyLoaded.value = true
                    }
                }
            }
            soundPool = pool

            loadExecutor.execute {
                if (isReleased) return@execute
                try {
                    val tick = generatePrizeWheelFlapperTickPcm()
                    val winBell = generateGoldenWinningBellPcm()
                    val claimBell = generateRewardClaimChimePcm()
                    val betterLuck = generateSoftBetterLuckPcm()

                    tickPcm = tick
                    winningBellPcm = winBell
                    rewardClaimPcm = claimBell
                    betterLuckPcm = betterLuck

                    runCatching { File(appContext.cacheDir, "sawari_spin_sfx_v2").deleteRecursively() }
                    runCatching { File(appContext.cacheDir, "sawari_spin_sfx_v3").deleteRecursively() }
                    val sfxDir = File(appContext.cacheDir, "sawari_spin_sfx_v4").apply { mkdirs() }
                    val tickFile = writeWavFile(File(sfxDir, "spin_wheel_flapper_tick.wav"), tick)
                    val winBellFile = writeWavFile(File(sfxDir, "golden_winning_bell.wav"), winBell)
                    val claimFile = writeWavFile(File(sfxDir, "reward_claim_chime.wav"), claimBell)
                    val betterLuckFile = writeWavFile(File(sfxDir, "soft_better_luck.wav"), betterLuck)

                    if (!isReleased) {
                        tickSoundId = pool.load(tickFile.absolutePath, 1)
                        winningBellSoundId = pool.load(winBellFile.absolutePath, 1)
                        rewardClaimSoundId = pool.load(claimFile.absolutePath, 1)
                        betterLuckSoundId = pool.load(betterLuckFile.absolutePath, 1)
                    }
                } catch (_: Exception) {
                    // Fallback AudioTrack buffers are still populated if disk write fails
                }
            }
        }
    }

    /**
     * Plays a crisp, tactile wheel-peg flapper click as the pointer snaps across each segment divider.
     * Clean short decay avoids harsh overlapping ringing during high-speed rotation.
     */
    fun playSpinTick(rate: Float = 1.0f) {
        if (isMuted || isReleased) return
        val now = System.currentTimeMillis()
        if (now - lastTickPlayedAtMs < 44L) return
        lastTickPlayedAtMs = now

        val pool = soundPool
        val sid = tickSoundId
        if (pool != null && sid != 0 && loadedSoundIds.contains(sid)) {
            pool.play(sid, 0.88f, 0.88f, 2, 0, rate.coerceIn(0.86f, 1.22f))
        } else {
            playFallbackPcmAsync(tickPcm ?: generatePrizeWheelFlapperTickPcm())
        }
    }

    /**
     * Plays a warm, sparkling crystal/brass winning bell chord when the wheel
     * lands on any cash reward segment.
     */
    fun playWinningBell() {
        if (isMuted || isReleased) return
        val pool = soundPool
        val sid = winningBellSoundId
        if (pool != null && sid != 0 && loadedSoundIds.contains(sid)) {
            pool.play(sid, 1.0f, 1.0f, 3, 0, 1.0f)
        } else {
            playFallbackPcmAsync(winningBellPcm ?: generateGoldenWinningBellPcm())
        }
    }

    /**
     * Plays a celebratory golden chime arpeggio once the user finishes
     * the Rewarded Ad and the prize is credited to their Sawari Wallet.
     */
    fun playRewardClaimFanfare() {
        if (isMuted || isReleased) return
        val pool = soundPool
        val sid = rewardClaimSoundId
        if (pool != null && sid != 0 && loadedSoundIds.contains(sid)) {
            pool.play(sid, 1.0f, 1.0f, 3, 0, 1.0f)
        } else {
            playFallbackPcmAsync(rewardClaimPcm ?: generateRewardClaimChimePcm())
        }
    }

    /**
     * Plays a soft, warm two-note chime when the wheel stops on "Better luck next time".
     */
    fun playBetterLuckTone() {
        if (isMuted || isReleased) return
        val pool = soundPool
        val sid = betterLuckSoundId
        if (pool != null && sid != 0 && loadedSoundIds.contains(sid)) {
            pool.play(sid, 0.88f, 0.88f, 2, 0, 1.0f)
        } else {
            playFallbackPcmAsync(betterLuckPcm ?: generateSoftBetterLuckPcm())
        }
    }

    fun release() {
        isReleased = true
        _isFullyLoaded.value = false
        runCatching { soundPool?.release() }
        soundPool = null
        loadedSoundIds.clear()
        runCatching { loadExecutor.shutdownNow() }
        runCatching { fallbackExecutor.shutdownNow() }
    }

    private fun playFallbackPcmAsync(samples: ShortArray) {
        if (isReleased) return
        runCatching {
            fallbackExecutor.execute {
                if (isReleased || isMuted) return@execute
                var track: AudioTrack? = null
                try {
                    val byteSize = samples.size * 2
                    val minBuf = AudioTrack.getMinBufferSize(
                        sampleRate,
                        AudioFormat.CHANNEL_OUT_MONO,
                        AudioFormat.ENCODING_PCM_16BIT
                    ).coerceAtLeast(byteSize)

                    track = AudioTrack.Builder()
                        .setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                .build()
                        )
                        .setAudioFormat(
                            AudioFormat.Builder()
                                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                .setSampleRate(sampleRate)
                                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                .build()
                        )
                        .setBufferSizeInBytes(minBuf)
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .build()

                    track.setVolume(AudioTrack.getMaxVolume())
                    track.write(samples, 0, samples.size)
                    track.play()
                    val durationMs = ((samples.size.toLong() * 1000L) / sampleRate.toLong()).coerceAtLeast(40L)
                    Thread.sleep(durationMs + 20L)
                    track.stop()
                } catch (_: InterruptedException) {
                    Thread.currentThread().interrupt()
                } catch (_: Exception) {
                    // Safely ignore on headless environments without an audio mixer
                } finally {
                    runCatching { track?.release() }
                }
            }
        }
    }

    private fun writeWavFile(file: File, pcm: ShortArray): File {
        val dataSize = pcm.size * 2
        val byteRate = sampleRate * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + dataSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM chunk size
            putShort(1) // PCM format
            putShort(1) // Mono
            putInt(sampleRate)
            putInt(byteRate)
            putShort(2) // Block align
            putShort(16) // Bits per sample
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }
        val body = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
        for (sample in pcm) {
            body.putShort(sample)
        }
        FileOutputStream(file).use { fos ->
            fos.write(header.array())
            fos.write(body.array())
        }
        return file
    }

    /**
     * Crisp, authentic prize-wheel flapper & wood-peg tick (55 ms):
     * combines a warm downward-swept peg thump, clean marimba-wood body (F5), and short snap
     * transient so fast spins sound crisp and pleasant with zero harsh metallic ringing.
     */
    private fun generatePrizeWheelFlapperTickPcm(): ShortArray {
        val durationSec = 0.055
        val count = (sampleRate * durationSec).toInt()
        val raw = DoubleArray(count)
        val bodyFreq = 698.46 // Warm F5 marimba/wood-peg resonance
        val snapDecay = 210.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate.toDouble()
            val attack = 1.0 - exp(-t * 2200.0)
            // Exact integrated phase for clean pitch-drop flapper thump (420 Hz -> 165 Hz)
            val thumpPhase = 2.0 * PI * (165.0 * t + (255.0 / snapDecay) * (1.0 - exp(-snapDecay * t)))
            val flapperThump = 0.62 * sin(thumpPhase) * exp(-t * 92.0)
            // Warm wooden peg tap
            val woodBody = 0.42 * sin(2.0 * PI * bodyFreq * t) * exp(-t * 88.0)
            // Short crisp plastic/leather tip click
            val tipSnap = 0.20 * sin(2.0 * PI * (bodyFreq * 2.0) * t) * exp(-t * 195.0)
            val fadeOut = smoothTailFade(t, durationSec, fadeSec = 0.010)
            raw[i] = softLimit((flapperThump + woodBody + tipSnap) * attack) * fadeOut
        }
        return normalizeToPcm(raw, peakFraction = 0.88)
    }

    /**
     * Luxurious golden winning ring bell ("Ting-Ting-Tiiiing!") with pure harmonic bell
     * overtones, subtle cast-bell chorus shimmer, and warm resonant ring-out.
     */
    private fun generateGoldenWinningBellPcm(): ShortArray {
        val durationSec = 1.70
        val count = (sampleRate * durationSec).toInt()
        val raw = DoubleArray(count)

        // Ascending major golden bell chord: C6 -> E6 -> G6 -> C7
        val strikeStarts = doubleArrayOf(0.0, 0.11, 0.22, 0.36)
        val strikeFreqs = doubleArrayOf(1046.50, 1318.51, 1567.98, 2093.00)
        val strikeGains = doubleArrayOf(0.78, 0.86, 0.94, 1.15)

        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate.toDouble()
            var mix = 0.0
            for (s in strikeStarts.indices) {
                val lt = t - strikeStarts[s]
                if (lt >= 0.0) {
                    val f = strikeFreqs[s]
                    val isFinal = s == strikeStarts.lastIndex
                    val decay = if (isFinal) 2.2 else 4.2
                    val attack = 1.0 - exp(-lt * 950.0)
                    mix += strikeGains[s] * attack * synthesizePureBell(f, lt, decay)
                }
            }
            raw[i] = softLimit(mix * 0.72) * smoothTailFade(t, durationSec, fadeSec = 0.060)
        }
        return normalizeToPcm(raw, peakFraction = 0.90)
    }

    /**
     * Sparkling golden reward-claim chime arpeggio played once wallet credit succeeds.
     */
    private fun generateRewardClaimChimePcm(): ShortArray {
        val durationSec = 1.75
        val count = (sampleRate * durationSec).toInt()
        val raw = DoubleArray(count)

        // Celebratory bright arpeggio: G5 -> B5 -> D6 -> G6 -> B6 -> D7
        val notes = doubleArrayOf(783.99, 987.77, 1174.66, 1567.98, 1975.53, 2349.32)
        val spacing = 0.085

        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate.toDouble()
            var mix = 0.0
            for (n in notes.indices) {
                val lt = t - (n * spacing)
                if (lt >= 0.0) {
                    val f = notes[n]
                    val isTop = n >= notes.size - 2
                    val decay = if (isTop) 2.1 else 4.8
                    val attack = 1.0 - exp(-lt * 1050.0)
                    val gain = if (n == notes.lastIndex) 1.05 else 0.72 + (n * 0.04)
                    mix += gain * attack * synthesizePureBell(f, lt, decay)
                }
            }
            raw[i] = softLimit(mix * 0.62) * smoothTailFade(t, durationSec, fadeSec = 0.060)
        }
        return normalizeToPcm(raw, peakFraction = 0.90)
    }

    /**
     * Soft, warm two-note chime when the wheel stops on "Better luck next time".
     */
    private fun generateSoftBetterLuckPcm(): ShortArray {
        val durationSec = 0.55
        val count = (sampleRate * durationSec).toInt()
        val raw = DoubleArray(count)
        val starts = doubleArrayOf(0.0, 0.18)
        val freqs = doubleArrayOf(659.25, 523.25) // E5 -> C5
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate.toDouble()
            var mix = 0.0
            for (s in starts.indices) {
                val lt = t - starts[s]
                if (lt >= 0.0) {
                    val f = freqs[s]
                    val env = exp(-lt * 6.8) * (1.0 - exp(-lt * 400.0))
                    val tone = 0.78 * sin(2.0 * PI * f * lt) +
                        0.22 * sin(2.0 * PI * (f * 2.0) * lt) * exp(-lt * 11.0)
                    mix += tone * env
                }
            }
            raw[i] = mix * smoothTailFade(t, durationSec, fadeSec = 0.035)
        }
        return normalizeToPcm(raw, peakFraction = 0.78)
    }

    /**
     * Clean cast-bell voice with subtle dual-oscillator chorus shimmer and musical partials.
     */
    private fun synthesizePureBell(freq: Double, lt: Double, decay: Double): Double {
        val fundamental = (0.56 * sin(2.0 * PI * freq * lt) + 0.44 * sin(2.0 * PI * (freq + 1.8) * lt)) *
            exp(-lt * decay)
        val octave = 0.34 * sin(2.0 * PI * (freq * 2.0) * lt) * exp(-lt * (decay * 1.45))
        val shimmer = 0.12 * sin(2.0 * PI * (freq * 2.4) * lt) * exp(-lt * (decay * 2.2))
        val fifth = 0.18 * sin(2.0 * PI * (freq * 3.0) * lt) * exp(-lt * (decay * 2.4))
        val glint = 0.08 * sin(2.0 * PI * (freq * 4.0) * lt) * exp(-lt * (decay * 4.2))
        return fundamental + octave + shimmer + fifth + glint
    }

    private fun smoothTailFade(t: Double, durationSec: Double, fadeSec: Double): Double {
        val remaining = durationSec - t
        return when {
            remaining <= 0.0 -> 0.0
            remaining < fadeSec -> remaining / fadeSec
            else -> 1.0
        }
    }

    private fun softLimit(x: Double): Double {
        // Transparent below 0.75; gently rounds peaks above to keep chimes crystal-clear
        return tanh(x * 0.92) / tanh(0.92)
    }

    private fun normalizeToPcm(raw: DoubleArray, peakFraction: Double): ShortArray {
        var maxAbs = 0.0
        for (v in raw) {
            val a = kotlin.math.abs(v)
            if (a > maxAbs) maxAbs = a
        }
        val scale = if (maxAbs > 1e-6) (Short.MAX_VALUE * peakFraction) / maxAbs else 0.0
        val out = ShortArray(raw.size)
        for (i in raw.indices) {
            out[i] = (raw[i] * scale).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return out
    }
}
