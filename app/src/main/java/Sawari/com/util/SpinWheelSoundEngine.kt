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
 * High-volume, pre-loaded SoundPool + PCM fallback sound engine for Sawari Spin & Win.
 *
 * Pre-generates 44.1 kHz 16-bit normalized WAV files into app cache and loads every effect
 * into Android's native [SoundPool] upon initialization so playback is immediate, loud,
 * polyphonic (rapid spin ticks never drop), and guaranteed ready before the user taps Spin:
 *  - Loud punchy mechanical wheel peg ticks during spin
 *  - Loud, unmistakable brass winning bell ("DING-DING-DIIING!") on prize win
 *  - Celebratory winning bell + ascending fanfare upon reward wallet credit
 *  - Friendly two-note descent tone on "Better luck next time"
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
                .setMaxStreams(8)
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
                    val tick = generateLoudPegTickPcm()
                    val winBell = generateLoudWinningBellPcm()
                    val claimBell = generateLoudRewardClaimBellPcm()
                    val betterLuck = generateBetterLuckPcm()

                    tickPcm = tick
                    winningBellPcm = winBell
                    rewardClaimPcm = claimBell
                    betterLuckPcm = betterLuck

                    val sfxDir = File(appContext.cacheDir, "sawari_spin_sfx_v2").apply { mkdirs() }
                    val tickFile = writeWavFile(File(sfxDir, "spin_tick.wav"), tick)
                    val winBellFile = writeWavFile(File(sfxDir, "winning_bell.wav"), winBell)
                    val claimFile = writeWavFile(File(sfxDir, "reward_claim_bell.wav"), claimBell)
                    val betterLuckFile = writeWavFile(File(sfxDir, "better_luck.wav"), betterLuck)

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
     * Plays a loud, crisp wheel-peg click as the pointer snaps across each segment divider.
     * Supports rapid polyphonic ticks during fast spin without audio queue lag.
     */
    fun playSpinTick(rate: Float = 1.0f) {
        if (isMuted || isReleased) return
        val now = System.currentTimeMillis()
        if (now - lastTickPlayedAtMs < 36L) return
        lastTickPlayedAtMs = now

        val pool = soundPool
        val sid = tickSoundId
        if (pool != null && sid != 0 && loadedSoundIds.contains(sid)) {
            pool.play(sid, 1.0f, 1.0f, 2, 0, rate.coerceIn(0.85f, 1.25f))
        } else {
            playFallbackPcmAsync(tickPcm ?: generateLoudPegTickPcm())
        }
    }

    /**
     * Plays a loud, distinct metallic winning bell ("DING-DING-DIIING!") when the wheel
     * lands on any cash reward segment.
     */
    fun playWinningBell() {
        if (isMuted || isReleased) return
        val pool = soundPool
        val sid = winningBellSoundId
        if (pool != null && sid != 0 && loadedSoundIds.contains(sid)) {
            pool.play(sid, 1.0f, 1.0f, 3, 0, 1.0f)
        } else {
            playFallbackPcmAsync(winningBellPcm ?: generateLoudWinningBellPcm())
        }
    }

    /**
     * Plays a loud celebratory winning bell + ascending golden fanfare once the user finishes
     * the Rewarded Ad and the prize is credited to their Sawari Wallet.
     */
    fun playRewardClaimFanfare() {
        if (isMuted || isReleased) return
        val pool = soundPool
        val sid = rewardClaimSoundId
        if (pool != null && sid != 0 && loadedSoundIds.contains(sid)) {
            pool.play(sid, 1.0f, 1.0f, 3, 0, 1.0f)
        } else {
            playFallbackPcmAsync(rewardClaimPcm ?: generateLoudRewardClaimBellPcm())
        }
    }

    /**
     * Plays a gentle two-tone downward sound when the wheel stops on "Better luck next time".
     */
    fun playBetterLuckTone() {
        if (isMuted || isReleased) return
        val pool = soundPool
        val sid = betterLuckSoundId
        if (pool != null && sid != 0 && loadedSoundIds.contains(sid)) {
            pool.play(sid, 0.95f, 0.95f, 2, 0, 1.0f)
        } else {
            playFallbackPcmAsync(betterLuckPcm ?: generateBetterLuckPcm())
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
     * Loud, punchy carnival wheel-peg clack (65 ms) with resonant low-mid thump + crisp
     * upper-harmonic snap, soft-saturated and normalized near full-scale loudness.
     */
    private fun generateLoudPegTickPcm(): ShortArray {
        val durationSec = 0.065
        val count = (sampleRate * durationSec).toInt()
        val raw = DoubleArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate.toDouble()
            // Fast punchy attack + audible resonant body
            val bodyEnv = exp(-t * 58.0) * (1.0 - exp(-t * 1800.0))
            val snapEnv = exp(-t * 135.0)
            // Pitch-drop wood/plastic clack + bright metallic peg ping
            val thumpFreq = 460.0 + 380.0 * exp(-t * 110.0)
            val wave = 0.55 * sin(2.0 * PI * thumpFreq * t) * bodyEnv +
                0.70 * sin(2.0 * PI * 1420.0 * t) * bodyEnv +
                0.50 * sin(2.0 * PI * 2840.0 * t) * snapEnv +
                0.30 * sin(2.0 * PI * 4260.0 * t) * snapEnv
            raw[i] = tanh(wave * 1.9)
        }
        return normalizeToPcm(raw, peakFraction = 0.98)
    }

    /**
     * Loud, unmistakable jackpot brass winning bell ("DING! DING! DIIING!").
     * Synthesizes real metallic bell inharmonic partials (1.0x, 2.0x, 2.756x, 4.07x, 5.404x)
     * with sparkling triple bell strikes and long resonant ring-out at maximum safe loudness.
     */
    private fun generateLoudWinningBellPcm(): ShortArray {
        val durationSec = 1.35
        val count = (sampleRate * durationSec).toInt()
        val raw = DoubleArray(count)

        // Triple brass bell strikes: B5 -> E6 -> B6 (classic bright prize bell triad)
        val strikeStarts = doubleArrayOf(0.0, 0.16, 0.34)
        val strikeFreqs = doubleArrayOf(987.77, 1318.51, 1567.98)
        val strikeGains = doubleArrayOf(0.92, 1.00, 1.18)

        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate.toDouble()
            var mix = 0.0
            for (s in strikeStarts.indices) {
                val lt = t - strikeStarts[s]
                if (lt >= 0.0) {
                    val f = strikeFreqs[s]
                    val isFinal = s == strikeStarts.lastIndex
                    val decayFund = if (isFinal) 2.6 else 5.2
                    val attack = 1.0 - exp(-lt * 1200.0)
                    // Metallic bell strike transient + resonant bell overtones
                    val shimmer = 1.0 + 0.06 * sin(2.0 * PI * 7.5 * lt)
                    val fundamental = sin(2.0 * PI * f * lt) * exp(-lt * decayFund) * shimmer
                    val octave = 0.55 * sin(2.0 * PI * (f * 2.0) * lt) * exp(-lt * (decayFund * 1.35))
                    val thirdPartial = 0.36 * sin(2.0 * PI * (f * 2.756) * lt) * exp(-lt * (decayFund * 1.9))
                    val fourthPartial = 0.22 * sin(2.0 * PI * (f * 4.07) * lt) * exp(-lt * (decayFund * 2.6))
                    val clapperPing = 0.30 * sin(2.0 * PI * (f * 5.404) * lt) * exp(-lt * 32.0)

                    mix += strikeGains[s] * attack * (fundamental + octave + thirdPartial + fourthPartial + clapperPing)
                }
            }
            raw[i] = tanh(mix * 1.15)
        }
        return normalizeToPcm(raw, peakFraction = 0.99)
    }

    /**
     * Celebratory loud reward-claim bell & golden chime fanfare played once wallet credit succeeds.
     */
    private fun generateLoudRewardClaimBellPcm(): ShortArray {
        val durationSec = 1.40
        val count = (sampleRate * durationSec).toInt()
        val raw = DoubleArray(count)

        val notes = doubleArrayOf(783.99, 987.77, 1174.66, 1567.98) // G5 -> B5 -> D6 -> G6
        val spacing = 0.115

        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate.toDouble()
            var mix = 0.0
            for (n in notes.indices) {
                val lt = t - (n * spacing)
                if (lt >= 0.0) {
                    val f = notes[n]
                    val isLast = n == notes.lastIndex
                    val decay = if (isLast) 2.8 else 7.0
                    val attack = 1.0 - exp(-lt * 1000.0)
                    val bell = sin(2.0 * PI * f * lt) * exp(-lt * decay) +
                        0.50 * sin(2.0 * PI * (f * 2.0) * lt) * exp(-lt * (decay * 1.4)) +
                        0.28 * sin(2.0 * PI * (f * 2.756) * lt) * exp(-lt * (decay * 2.0))
                    mix += (if (isLast) 1.25 else 0.90) * attack * bell
                }
            }
            raw[i] = tanh(mix * 1.1)
        }
        return normalizeToPcm(raw, peakFraction = 0.99)
    }

    /**
     * Clear, friendly two-note downward tone when the wheel stops on "Better luck next time".
     */
    private fun generateBetterLuckPcm(): ShortArray {
        val durationSec = 0.46
        val count = (sampleRate * durationSec).toInt()
        val raw = DoubleArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate.toDouble()
            val firstNote = t < 0.20
            val lt = if (firstNote) t else (t - 0.20)
            val freq = if (firstNote) 440.0 else 329.63 // A4 -> E4
            val env = exp(-lt * 6.5) * (1.0 - exp(-lt * 220.0))
            val wave = 0.72 * sin(2.0 * PI * freq * lt) + 0.28 * sin(2.0 * PI * freq * 2.0 * lt)
            raw[i] = tanh(wave * env * 1.3)
        }
        return normalizeToPcm(raw, peakFraction = 0.90)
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
