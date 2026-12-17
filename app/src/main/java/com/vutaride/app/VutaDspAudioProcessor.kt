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
    @Volatile var gainsDb = FloatArray(31)
    @Volatile var bandCount = 10
    @Volatile var crystalizer = false
    @Volatile var agc = false
    @Volatile var preampDb = 0f
    @Volatile var xBass = false
    @Volatile var xBassDb = 0f
    @Volatile var enabled = true
    @Volatile var revision = 0
    @Volatile var paramFreq = floatArrayOf(80f, 250f, 1000f, 4000f, 10000f)
    @Volatile var paramGain = FloatArray(5)
    @Volatile var paramQ = floatArrayOf(0.8f, 1.0f, 1.0f, 1.0f, 0.8f)
    @Volatile var stereoWidth = 1.0f // 1.0 = original stereo; 0 = mono
    @Volatile var dynamicBassDb = 0f

    fun setParametric(freq: FloatArray, gain: FloatArray, q: FloatArray) {
        paramFreq = FloatArray(5) { i -> (freq.getOrElse(i) { 1000f }).coerceIn(20f, 20000f) }
        paramGain = FloatArray(5) { i -> gain.getOrElse(i) { 0f }.coerceIn(-12f, 12f) }
        paramQ = FloatArray(5) { i -> q.getOrElse(i) { 1f }.coerceIn(0.3f, 4f) }
        revision++
    }

    fun apply(gains: FloatArray, count: Int, crystal: Boolean, automaticGain: Boolean, preamp: Float,
              bass: Boolean = xBass, bassAmount: Float = xBassDb) {
        gainsDb = gains.copyOf(31).map { it.coerceIn(-12f, 12f) }.toFloatArray()
        bandCount = when { count >= 31 -> 31; count >= 20 -> 20; else -> 10 }
        crystalizer = crystal
        agc = automaticGain
        preampDb = preamp.coerceIn(-12f, 6f)
        xBass = bass
        xBassDb = bassAmount.coerceIn(0f, 6f)
        enabled = true
        revision++
    }
}

/** Lightweight FFT telemetry shared with the Audio Lab UI; meter data never changes playback gain. */
object VutaAudioMeter {
    @Volatile var rms: Float = 0f
    @Volatile var peak: Float = 0f
    @Volatile var spectrum: FloatArray = FloatArray(24)
    @Volatile var sequence: Long = 0L
    @Volatile var beatPulse: Float = 0f
    @Synchronized fun publish(level: Float, peakLevel: Float, bands: FloatArray, pulse: Float = 0f) {
        rms = level.coerceIn(0f, 1f)
        peak = peakLevel.coerceIn(0f, 1f)
        spectrum = bands.copyOf()
        beatPulse = pulse.coerceIn(0f, 1f)
        sequence++
    }
}

/** Conservative, shared listening profiles. Curves are deliberately moderate to preserve headroom. */
object VutaAudioProfiles {
    val profiles: Map<String, FloatArray> = linkedMapOf(
        MusicPlaybackService.PRESET_BALANCED to floatArrayOf(0.8f,0.8f,0.6f,0.3f,0.2f,0f,0f,0f,0f,0f,0f,0f,0f,0f,0.2f,0.2f,0.3f,0.2f,0f,0f),
        MusicPlaybackService.PRESET_DEEP_BASS to floatArrayOf(3f,3f,2.8f,2.4f,1.8f,1.2f,0.8f,0.4f,0.2f,0f,0f,0f,0f,0f,0f,0f,0f,0f,0f,0f),
        MusicPlaybackService.PRESET_CRYSTAL to floatArrayOf(-0.8f,-0.8f,-0.6f,-0.3f,0f,0.2f,0.5f,0.8f,1.2f,1.4f,1.5f,1.5f,1.4f,1.2f,1f,0.8f,0.5f,0.2f,0f,-0.2f),
        MusicPlaybackService.PRESET_POWERFUL to floatArrayOf(2f,2f,1.7f,1.2f,0.8f,0.2f,-0.2f,-0.3f,0f,0.2f,0.4f,0.6f,0.8f,1f,1.2f,1.3f,1.2f,1f,0.6f,0.3f),
        MusicPlaybackService.PRESET_LIVE to floatArrayOf(1f,1.2f,1f,0.5f,0f,-0.2f,0f,0.3f,0.6f,0.8f,1f,1.2f,1.4f,1.5f,1.4f,1.3f,1.1f,0.8f,0.5f,0.2f),
        MusicPlaybackService.PRESET_HEADPHONE to floatArrayOf(1.2f,1.3f,1f,0.6f,0.3f,0f,-0.3f,-0.2f,0f,0.3f,0.5f,0.7f,0.9f,1.1f,1.2f,1.1f,0.8f,0.5f,0.2f,0f),
        MusicPlaybackService.PRESET_CAR to floatArrayOf(1.5f,1.2f,0.8f,0.3f,-0.2f,-0.3f,0f,0.5f,1f,1.2f,1.3f,1.2f,1f,0.8f,0.6f,0.4f,0.2f,0f,-0.2f,-0.3f),
        MusicPlaybackService.PRESET_WARM to floatArrayOf(1f,1f,0.8f,0.6f,0.4f,0.3f,0.2f,0.2f,0.2f,0.2f,0.1f,0f,-0.2f,-0.4f,-0.6f,-0.8f,-1f,-1f,-1.2f,-1.2f),
        MusicPlaybackService.PRESET_BASS to floatArrayOf(4f,4.5f,5f,4.5f,3.5f,2.5f,1.5f,0.5f,0f,0f,0f,0f,0f,0f,0f,0f,0f,0f,0f,0f),
        MusicPlaybackService.PRESET_TREBLE to floatArrayOf(0f,0f,0f,0f,0f,0f,0f,0.5f,1f,1.5f,2f,2.5f,3f,3.5f,4f,4f,3.5f,3f,2.5f,2f),
        MusicPlaybackService.PRESET_BRIGHT to floatArrayOf(2f,2.5f,3f,2.5f,1.5f,0.5f,0f,0f,0f,0.5f,1f,1.5f,2f,2.5f,3f,3.5f,4f,4f,3.5f,3f),
        MusicPlaybackService.PRESET_VOCAL to floatArrayOf(-2f,-2f,-1.5f,-1f,-0.5f,0.5f,1.5f,2f,2.5f,3f,3f,3f,2.5f,2f,1.5f,1f,0f,-0.5f,-1f,-1f),
        MusicPlaybackService.PRESET_POWER to floatArrayOf(4f,4.5f,5f,4f,3f,1.5f,0f,-1f,-1f,0f,0.5f,1f,2f,2.5f,3f,3f,2.5f,2f,1f,0f),
        MusicPlaybackService.PRESET_ORIGINAL to FloatArray(20),
        // DJ curve: kick/sub-bass + punch + vocal presence; limiter/headroom remain active.
        MusicPlaybackService.PRESET_DJ_MAX to floatArrayOf(3.5f,4.0f,4.2f,3.8f,3.0f,2.2f,1.2f,0.4f,-0.4f,-0.5f,0.0f,0.5f,1.0f,1.4f,1.8f,2.0f,1.8f,1.4f,0.8f,0.3f)
    )

    // Interpolate the established 20-point tonal profiles across the 31 ISO-style EQ centres.
    fun curve(name: String): FloatArray {
        val source = profiles[name] ?: profiles[MusicPlaybackService.PRESET_BALANCED]!!
        return FloatArray(31) { i ->
            val position = i * (source.size - 1).toFloat() / 30f
            val lo = position.toInt().coerceIn(0, source.lastIndex)
            val hi = (lo + 1).coerceAtMost(source.lastIndex)
            val fraction = position - lo
            source[lo] * (1f - fraction) + source[hi] * fraction
        }
    }
}

@OptIn(androidx.media3.common.util.UnstableApi::class)
class VutaDspAudioProcessor : BaseAudioProcessor() {
    private val frequencies31 = floatArrayOf(20f,25f,31.5f,40f,50f,63f,80f,100f,125f,160f,200f,250f,315f,400f,500f,630f,800f,1000f,1250f,1600f,2000f,2500f,3150f,4000f,5000f,6300f,8000f,10000f,12500f,16000f,20000f)
    private val indices20 = intArrayOf(2,3,5,7,8,10,12,14,16,17,18,20,21,23,24,26,27,28,29,30)
    private val indices10 = intArrayOf(2,5,8,11,14,17,20,23,26,29)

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
    private var paramFilters = Array(2) { emptyArray<Biquad>() }
    private var lowpass = DoubleArray(2)
    private var bassLow = DoubleArray(2)
    private var bassEnvelope = 0.0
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
    private val analysisWindow = FloatArray(512)
    private var analysisPosition = 0
    private var analysisSumSquares = 0.0
    private var analysisPeak = 0.0
    private var analysisSamples = 0
    private var previousAnalysisRms = 0.0

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT && inputAudioFormat.encoding != C.ENCODING_PCM_FLOAT) return AudioProcessor.AudioFormat.NOT_SET
        encoding = inputAudioFormat.encoding
        channels = inputAudioFormat.channelCount.coerceAtLeast(1)
        sampleRate = inputAudioFormat.sampleRate.coerceAtLeast(8000)
        lowpass = DoubleArray(channels)
        bassLow = DoubleArray(channels)
        // 5 ms look-ahead gives the linked limiter time to attenuate transients before they leave the DSP.
        delayFrames = (sampleRate * 0.005).toInt().coerceAtLeast(1)
        delay = Array(channels) { DoubleArray(delayFrames) }
        previousInput = DoubleArray(channels)
        rebuildFilters()
        return inputAudioFormat
    }

    private fun rebuildFilters() {
        val count = VutaDspSettings.bandCount
        val freqs = frequencies31
        val gains = VutaDspSettings.gainsDb
        val activeIndices = when (count) { 10 -> indices10; 20 -> indices20; else -> (0 until 31).toList().toIntArray() }
        val oldFilters = filters
        val oldBass = bassFilters
        filters = Array(channels) { ch -> Array(count) { i ->
            makePeaking(freqs[activeIndices[i]], gains[activeIndices[i]], 1.05).also { fresh ->
                if (ch < oldFilters.size && i < oldFilters[ch].size) fresh.copyStateFrom(oldFilters[ch][i])
            }
        } }
        bassFilters = Array(channels) { ch -> makePeaking(78f, VutaDspSettings.xBassDb, 0.72).also { fresh ->
            if (ch < oldBass.size) fresh.copyStateFrom(oldBass[ch])
        } }
        val oldParam = paramFilters
        paramFilters = Array(channels) { ch -> Array(5) { i ->
            makePeaking(VutaDspSettings.paramFreq[i], VutaDspSettings.paramGain[i], VutaDspSettings.paramQ[i].toDouble()).also { fresh ->
                if (ch < oldParam.size && i < oldParam[ch].size) fresh.copyStateFrom(oldParam[ch][i])
            }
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
        bassLow = DoubleArray(channels)
        bassEnvelope = 0.0
        delay = Array(channels) { DoubleArray(delayFrames) }
        delayIndex = 0
        previousInput = DoubleArray(channels)
        envelope = 0.08
        agcGain = 1.0
        smoothedPreamp = 1.0
        limiterGain = 1.0
        rebuildFilters()
    }

    private fun feedAnalyzer(sample: Double) {
        val v = sample.toFloat().coerceIn(-1f, 1f)
        analysisWindow[analysisPosition++] = v
        analysisSumSquares += v.toDouble() * v.toDouble()
        analysisPeak = maxOf(analysisPeak, kotlin.math.abs(v).toDouble())
        analysisSamples++
        if (analysisPosition >= analysisWindow.size) {
            val real = DoubleArray(512)
            val imag = DoubleArray(512)
            for (i in 0 until 512) {
                val hann = 0.5 - 0.5 * cos(2.0 * PI * i / 511.0)
                real[i] = analysisWindow[i] * hann
            }
            var j = 0
            for (i in 1 until 512) {
                var bit = 256
                while ((j and bit) != 0) { j = j xor bit; bit = bit shr 1 }
                j = j xor bit
                if (i < j) { val t = real[i]; real[i] = real[j]; real[j] = t }
            }
            var len = 2
            while (len <= 512) {
                val angle = -2.0 * PI / len
                val wr0 = cos(angle); val wi0 = sin(angle)
                var start = 0
                while (start < 512) {
                    var wr = 1.0; var wi = 0.0
                    for (k in 0 until len / 2) {
                        val even = start + k; val odd = even + len / 2
                        val tr = wr * real[odd] - wi * imag[odd]
                        val ti = wr * imag[odd] + wi * real[odd]
                        real[odd] = real[even] - tr; imag[odd] = imag[even] - ti
                        real[even] += tr; imag[even] += ti
                        val nextWr = wr * wr0 - wi * wi0
                        wi = wr * wi0 + wi * wr0; wr = nextWr
                    }
                    start += len
                }
                len = len shl 1
            }
            val bands = FloatArray(24)
            val nyquist = sampleRate / 2.0
            val minHz = 30.0
            val maxHz = minOf(18000.0, nyquist)
            for (b in bands.indices) {
                val loHz = minHz * (maxHz / minHz).pow(b.toDouble() / bands.size)
                val hiHz = minHz * (maxHz / minHz).pow((b + 1).toDouble() / bands.size)
                val lo = (loHz * 512 / sampleRate).toInt().coerceIn(1, 255)
                val hi = (hiHz * 512 / sampleRate).toInt().coerceIn(lo + 1, 256)
                var sum = 0.0; var n = 0
                for (bin in lo until hi) { sum += real[bin] * real[bin] + imag[bin] * imag[bin]; n++ }
                val magnitude = if (n > 0) kotlin.math.sqrt(sum / n) / 180.0 else 0.0
                bands[b] = (magnitude * 8.0).toFloat().coerceIn(0f, 1f)
            }
            val rms = if (analysisSamples > 0) kotlin.math.sqrt(analysisSumSquares / analysisSamples).toFloat() else 0f
            val pulse = if (rms > 0.025f && rms > previousAnalysisRms * 1.38) ((rms - previousAnalysisRms * 1.38) * 8.0).toFloat().coerceIn(0f, 1f) else 0f
            previousAnalysisRms = rms.toDouble() * 0.72 + previousAnalysisRms * 0.28
            VutaAudioMeter.publish(rms, analysisPeak.toFloat(), bands, pulse)
            analysisPosition = 0; analysisSumSquares = 0.0; analysisPeak = 0.0; analysisSamples = 0
        }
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
        val activeIndices = when (VutaDspSettings.bandCount) { 10 -> indices10; 20 -> indices20; else -> IntArray(31) { it } }
        val activeEqGains = activeIndices.map { gains[it] }
        val maxEqBoost = if (dspOn) (activeEqGains.maxOrNull() ?: 0f).coerceAtLeast(0f) else 0f
        val bassBoost = if (dspOn && VutaDspSettings.xBass) VutaDspSettings.xBassDb else 0f
        val dynamicBassHeadroom = if (dspOn) VutaDspSettings.dynamicBassDb else 0f
        val autoAttenuationDb = (maxEqBoost + bassBoost + dynamicBassHeadroom - 1.0f).coerceAtLeast(0f)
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
                if (ch == 0) feedAnalyzer(x)
                if (dspOn) {
                    if (VutaDspSettings.xBass) x = bassFilters[ch].run(x)
                    for (band in 0 until count) x = filters[ch][band].run(x)
                    for (band in 0 until 5) x = paramFilters[ch][band].run(x)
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
                // Dynamic bass punch: gently follows low-frequency energy instead of applying a fixed loudness boost.
                if (dspOn && VutaDspSettings.dynamicBassDb > 0f) {
                    val bassAlpha = exp(-2.0 * PI * 145.0 / sampleRate)
                    bassLow[ch] = (1.0 - bassAlpha) * x + bassAlpha * bassLow[ch]
                    val bassEnvCoeff = if (abs(bassLow[ch]) > bassEnvelope) exp(-dt / 0.018) else exp(-dt / 0.180)
                    if (ch == 0) bassEnvelope = bassEnvCoeff * bassEnvelope + (1.0 - bassEnvCoeff) * abs(bassLow[ch])
                    val dynamicAmount = (VutaDspSettings.dynamicBassDb / 20.0).let { 10.0.pow(it) - 1.0 }
                    val controlled = dynamicAmount / (1.0 + bassEnvelope * 7.0)
                    x += bassLow[ch] * controlled.coerceIn(0.0, 0.65)
                }
                samples[ch] = x
                framePeak = maxOf(framePeak, abs(x))
            }

            // Mid/side width control; mono and non-stereo sources are left untouched.
            if (channels >= 2 && dspOn) {
                val width = VutaDspSettings.stereoWidth.coerceIn(0f, 1.5f).toDouble()
                val mid = (samples[0] + samples[1]) * 0.5
                val side = (samples[0] - samples[1]) * 0.5 * width
                samples[0] = mid + side
                samples[1] = mid - side
                framePeak = maxOf(framePeak, abs(samples[0]), abs(samples[1]))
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
