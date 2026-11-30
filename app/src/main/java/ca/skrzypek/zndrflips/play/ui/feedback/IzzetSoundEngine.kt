package ca.skrzypek.zndrflips.play.ui.feedback

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Lightweight procedural Izzet sound synthesizer (zero external audio blobs):
 * - Metallic bronze coin ping on toss
 * - Rising harmonic aether chime on win (pitch climbs with streak)
 * - Soft low spark-out fizzle on loss
 *
 * Limits concurrency to one toss track and one outcome track and always releases
 * native AudioTrack resources in `finally` to prevent track exhaustion under rapid taps.
 */
class IzzetSoundEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val tossPcm: ShortArray by lazy {
        generateMetallicPing(durationMs = 75, baseFreqHz = 2350.0, overtoneHz = 3680.0)
    }
    private val lossPcm: ShortArray by lazy {
        generateSparkOut(durationMs = 140)
    }
    private val winPcmCache: Array<ShortArray> by lazy {
        Array(7) { idx ->
            val root = 620.0 * (1.0 + idx * 0.06)
            generateAetherChime(durationMs = 135, rootFreqHz = root)
        }
    }

    @Volatile
    private var tossJob: Job? = null

    @Volatile
    private var outcomeJob: Job? = null

    fun playToss(muted: Boolean) {
        if (muted) return
        tossJob?.cancel()
        tossJob = scope.launch {
            playBuffer(tossPcm)
        }
    }

    fun playWin(muted: Boolean, streak: Int) {
        if (muted) return
        val index = (streak.coerceIn(1, 7) - 1)
        outcomeJob?.cancel()
        outcomeJob = scope.launch {
            playBuffer(winPcmCache[index])
        }
    }

    fun playLoss(muted: Boolean) {
        if (muted) return
        outcomeJob?.cancel()
        outcomeJob = scope.launch {
            playBuffer(lossPcm)
        }
    }

    fun release() {
        tossJob?.cancel()
        outcomeJob?.cancel()
        scope.cancel()
    }

    private fun generateMetallicPing(
        durationMs: Int,
        baseFreqHz: Double,
        overtoneHz: Double,
    ): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val pcm = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = exp(-t * 42.0)
            val wave = 0.65 * sin(2.0 * PI * baseFreqHz * t) +
                0.35 * sin(2.0 * PI * overtoneHz * t)
            pcm[i] = (wave * env * AMPLITUDE_SOFT).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return pcm
    }

    private fun generateAetherChime(
        durationMs: Int,
        rootFreqHz: Double,
    ): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val pcm = ShortArray(count)
        val fifthFreq = rootFreqHz * 1.498
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = exp(-t * 18.0) * (1.0 - exp(-t * 180.0))
            val sweep = rootFreqHz + 45.0 * t
            val wave = 0.6 * sin(2.0 * PI * sweep * t) +
                0.4 * sin(2.0 * PI * fifthFreq * t)
            pcm[i] = (wave * env * AMPLITUDE_MEDIUM).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return pcm
    }

    private fun generateSparkOut(durationMs: Int): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val pcm = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = exp(-t * 20.0)
            val descendingHz = 280.0 - 950.0 * t
            val wave = sin(2.0 * PI * descendingHz.coerceAtLeast(95.0) * t)
            pcm[i] = (wave * env * AMPLITUDE_SOFT).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return pcm
    }

    private suspend fun playBuffer(pcm: ShortArray) {
        val track = runCatching {
            val byteLen = pcm.size * 2
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(byteLen)
                .build()
        }.getOrNull() ?: return

        try {
            track.write(pcm, 0, pcm.size)
            track.play()
            delay((pcm.size * 1000L) / SAMPLE_RATE + 35L)
        } finally {
            runCatching { track.stop() }
            runCatching { track.release() }
        }
    }

    companion object {
        private const val SAMPLE_RATE = 22050
        private const val AMPLITUDE_SOFT = 5200.0
        private const val AMPLITUDE_MEDIUM = 6800.0
    }
}
