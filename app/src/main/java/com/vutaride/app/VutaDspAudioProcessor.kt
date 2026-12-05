package com.vutaride.app

import android.content.Context
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.cos
import kotlin.math.tanh

/** User-facing DSP settings. Kept API-compatible with 1.8.2 and the existing playback service. */
object VutaDspSettings {
    @Volatile var gainsDb = FloatArray(20)
    @Volatile var bandCount = 10
    @Volatile var crystalizer = false
    @Volatile var agc = false
    @Volatile var preampDb = 0f
    @Volatile var xBass = false
    @Volatile var xBassDb = 0f
    @Volatile var enabled = true
    @Volatile var revision = 0

    fun apply(gains: FloatArray, count: Int, crystal: Boolean, automaticGain: Boolean, preamp: Float,
              bass: Boolean = xBass, bassAmount: Float = xBassDb) {
        gainsDb = gains.copyOf(20).map { it.coerceIn(-12f, 12f) }.toFloatArray()
        bandCount = if (count >= 20) 20 else 10
        crystalizer = crystal
        agc = automaticGain
        preampDb = preamp.coerceIn(-12f, 6f)
        xBass = bass
        xBassDb = bassAmount.coerceIn(0f, 6f)
        enabled = true
        revision++
    }
}

@OptIn(androidx.media3.common.util.UnstableApi::class)
class VutaDspAudioProcessor : BaseAudioProcessor() {
    private val frequencies20 = floatArrayOf(31f, 44f, 63f, 90f, 125f, 180f, 250f, 355f, 500f, 710f, 1000f, 1400f, 2000f, 2800f, 4000f, 5600f, 8000f, 11000f, 14000f, 16000f)
    private val frequencies10 = floatArrayOf(31f, 62f, 125f, 250f, 500f, 1000f, 2000f, 4000f, 8000f, 16000f)

    private data class Biquad(
        var b0: Double, var b1: Double, var b2: Double, var a1: Double, var a2: Double,
        var x1: Double = 0.0, var x2: Double = 0.0, var y1: Double = 0.0, var y2: Double = 0.0
    ) {
        fun run(x: Double): Double {
            val y = b0 * x + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2
            x2 = x1; x1 = x; y2 = y1; y1 = if (y.isFinite()) y else 0.0
            return y1
        }
        fun copyStateFrom(old: Biquad) { x1=old.x1; x2=old.x2; y1=old.y1; y2=old.y2 }
    }

    private var filters = Array(2) { emptyArray<Biquad>() }
    private var bassFilters = emptyArray<Biquad>()
    private var lowpass = DoubleArray(2)
    private var envelope = 0.08
    private var agcGain = 1.0
    private var smoothedPreamp = 1.0
    private var limiterGain = 1.0
    private var delay: Array<DoubleArray> = emptyArray()
    private var delayIndex = 0
    private var previousInput = DoubleArray(2)
    private var delayFrames = 1
    private var channels = 2
    private var sampleRate = 48000
    private var encoding = C.ENCODING_PCM_16BIT
    private var lastRevision = -1

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT && inputAudioFormat.encoding != C.ENCODING_PCM_FLOAT) return AudioProcessor.AudioFormat.NOT_SET
        encoding = inputAudioFormat.encoding
        channels = inputAudioFormat.channelCount.coerceAtLeast(1)
        sampleRate = inputAudioFormat.sampleRate.coerceAtLeast(8000)
        lowpass = DoubleArray(channels)
        // 5 ms look-ahead gives the linked limiter time to attenuate transients before they leave the DSP.
        delayFrames = (sampleRate * 0.005).toInt().coerceAtLeast(1)
        delay = Array(channels) { DoubleArray(delayFrames) }
        previousInput = DoubleArray(channels)
        rebuildFilters()
        return inputAudioFormat
    }

    private fun rebuildFilters() {
        val count = VutaDspSettings.bandCount
        val freqs = if (count == 20) frequencies20 else frequencies10
        val gains = VutaDspSettings.gainsDb
        val activeIndices = if (count == 20) (0 until 20).toList() else listOf(0,2,4,6,8,10,12,14,16,19)
        val oldFilters = filters
        val oldBass = bassFilters
        filters = Array(channels) { ch -> Array(count) { i ->
            makePeaking(freqs[i], gains[activeIndices[i]], 1.05).also { fresh ->
                if (ch < oldFilters.size && i < oldFilters[ch].size) fresh.copyStateFrom(oldFilters[ch][i])
            }
        } }
        bassFilters = Array(channels) { ch -> makePeaking(78f, VutaDspSettings.xBassDb, 0.72).also { fresh ->
            if (ch < oldBass.size) fresh.copyStateFrom(oldBass[ch])
        } }
    }

    private fun makePeaking(freq: Float, gainDb: Float, q: Double): Biquad {
        val a = 10.0.pow(gainDb.toDouble() / 40.0)
        val f = freq.coerceAtMost(sampleRate * 0.45f)
        val w = 2.0 * PI * f / sampleRate
        val alpha = sin(w) / (2.0 * q)
        val c = cos(w)
        val a0 = 1.0 + alpha / a
        return Biquad((1.0 + alpha * a) / a0, (-2.0 * c) / a0, (1.0 - alpha * a) / a0,
            (-2.0 * c) / a0, (1.0 - alpha / a) / a0)
    }

    override fun onFlush() {
        lastRevision = -1
        lowpass = DoubleArray(channels)
        delay = Array(channels) { DoubleArray(delayFrames) }
        delayIndex = 0
        previousInput = DoubleArray(channels)
        envelope = 0.08
        agcGain = 1.0
        smoothedPreamp = 1.0
        limiterGain = 1.0
        rebuildFilters()
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val bytes = inputBuffer.remaining()
        val output = replaceOutputBuffer(bytes).order(ByteOrder.nativeOrder())
        val input = inputBuffer.order(ByteOrder.nativeOrder())
        val bytesPerSample = if (encoding == C.ENCODING_PCM_FLOAT) 4 else 2
        val frameBytes = channels * bytesPerSample
        val frames = bytes / frameBytes
        val count = VutaDspSettings.bandCount
        if (lastRevision != VutaDspSettings.revision || filters.firstOrNull()?.size != count) {
            rebuildFilters(); lastRevision = VutaDspSettings.revision
        }

        val dspOn = VutaDspSettings.enabled
        val userPreamp = VutaDspSettings.preampDb
        val gains = VutaDspSettings.gainsDb
        // Conservative automatic headroom: reserve space for the strongest EQ/Bass boost.
        // The linked limiter remains the final safety net for programme-dependent peaks.
        val activeEqGains = if (VutaDspSettings.bandCount >= 20) gains.toList() else listOf(0,2,4,6,8,10,12,14,16,19).map { gains[it] }
        val maxEqBoost = if (dspOn) (activeEqGains.maxOrNull() ?: 0f).coerceAtLeast(0f) else 0f
        val bassBoost = if (dspOn && VutaDspSettings.xBass) VutaDspSettings.xBassDb else 0f
        val autoAttenuationDb = (maxEqBoost + bassBoost - 1.0f).coerceAtLeast(0f)
        val targetPreamp = 10.0.pow((userPreamp - autoAttenuationDb).toDouble() / 20.0)

        val crystal = dspOn && VutaDspSettings.crystalizer
        val agcOn = dspOn && VutaDspSettings.agc
        val dt = 1.0 / sampleRate
        val envAttack = exp(-dt / 0.080)
        val envRelease = exp(-dt / 0.900)
        val hpAlpha = exp(-2.0 * PI * 900.0 / sampleRate)
        val preampSmooth = exp(-dt / 0.020)
        val limiterRelease = exp(-dt / 0.120)
        val limiterCeiling = 0.89125094 // -1 dBFS internal ceiling
        val samples = DoubleArray(channels)
        val delayed = DoubleArray(channels)

        repeat(frames) {
            var framePeak = 0.0
            smoothedPreamp = preampSmooth * smoothedPreamp + (1.0 - preampSmooth) * (if (dspOn) targetPreamp else 1.0)
            for (ch in 0 until channels) {
                var x = if (encoding == C.ENCODING_PCM_FLOAT) input.getFloat().toDouble() else input.getShort().toDouble() / 32768.0
                if (!x.isFinite()) x = 0.0
                if (dspOn) {
                    if (VutaDspSettings.xBass) x = bassFilters[ch].run(x)
                    for (band in 0 until count) x = filters[ch][band].run(x)
                    x *= smoothedPreamp
                    if (crystal) {
                        lowpass[ch] = (1.0 - hpAlpha) * x + hpAlpha * lowpass[ch]
                        val high = x - lowpass[ch]
                        // Kept deliberately subtle; disabled by default for reference listening.
                        x += (tanh(high * 2.0) - high * 0.70) * 0.08
                    }
                } else {
                    x *= smoothedPreamp
                }
                samples[ch] = x
                framePeak = maxOf(framePeak, abs(x))
            }

            if (agcOn) {
                val coeff = if (framePeak > envelope) envAttack else envRelease
                envelope = coeff * envelope + (1.0 - coeff) * framePeak
                val desired = if (envelope > 1e-5) (0.18 / envelope).coerceIn(0.90, 1.10) else 1.0
                val gainCoeff = exp(-dt / 0.250)
                agcGain = gainCoeff * agcGain + (1.0 - gainCoeff) * desired
            } else agcGain = 1.0

            // Stereo-linked peak control. The 4x linear interpolation is an estimate, not a certified true-peak meter.
            var estimatedPeak = framePeak * agcGain
            for (ch in 0 until channels) {
                val current = samples[ch] * agcGain
                val previous = previousInput[ch]
                for (phase in 1..3) {
                    val t = phase * 0.25
                    estimatedPeak = maxOf(estimatedPeak, abs(previous + (current - previous) * t))
                }
                previousInput[ch] = current
            }
            val wantedGain = if (estimatedPeak > limiterCeiling) limiterCeiling / estimatedPeak else 1.0
            // Fast attack, controlled release. 5 ms audio delay provides look-ahead against sudden peaks.
            limiterGain = if (wantedGain < limiterGain) wantedGain
                else limiterRelease * limiterGain + (1.0 - limiterRelease) * wantedGain

            for (ch in 0 until channels) {
                delayed[ch] = delay[ch][delayIndex]
                delay[ch][delayIndex] = samples[ch] * agcGain
            }
            delayIndex = (delayIndex + 1) % delayFrames

            for (ch in 0 until channels) {
                val y = (delayed[ch] * limiterGain).coerceIn(-0.99997, 0.99997)
                if (encoding == C.ENCODING_PCM_FLOAT) output.putFloat(y.toFloat())
                else output.putShort((y * 32767.0).toInt().toShort())
            }
        }
        inputBuffer.position(inputBuffer.limit())
        output.flip()
    }
}

@OptIn(androidx.media3.common.util.UnstableApi::class)
class VutaRenderersFactory(context: Context) : DefaultRenderersFactory(context) {
    override fun buildAudioSink(context: Context, enableFloatOutput: Boolean, enableAudioOutputPlaybackParams: Boolean): AudioSink? {
        return DefaultAudioSink.Builder(context)
            .setEnableFloatOutput(true)
            .setAudioProcessors(arrayOf(VutaDspAudioProcessor()))
            .build()
    }
}
