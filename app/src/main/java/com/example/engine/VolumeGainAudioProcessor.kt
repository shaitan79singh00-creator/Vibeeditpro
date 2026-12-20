package com.example.engine

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.tanh

/**
 * Custom Media3 PCM AudioProcessor that applies real voice/audio gain (0%..250% with soft
 * tanh limiting above 0.9 to prevent harsh digital clipping), plus smooth fade-in and fade-out.
 */
@OptIn(UnstableApi::class)
class VolumeGainAudioProcessor(
    @Volatile var gain: Float = 1.0f,
    @Volatile var voiceBoost: Float = 0.0f,
    @Volatile var fadeInSec: Float = 0.0f,
    @Volatile var fadeOutSec: Float = 0.0f,
    @Volatile var totalDurationMs: Long = 0L,
) : BaseAudioProcessor() {

    private var processedFrames: Long = 0L

    override fun onConfigure(
        inputAudioFormat: AudioProcessor.AudioFormat
    ): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        return inputAudioFormat
    }

    override fun onFlush() {
        processedFrames = 0L
    }

    override fun onReset() {
        processedFrames = 0L
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val sampleRate = inputAudioFormat.sampleRate.coerceAtLeast(1)
        val channelCount = inputAudioFormat.channelCount.coerceAtLeast(1)
        val bytesPerFrame = 2 * channelCount
        val frameCount = remaining / bytesPerFrame

        val outputBuffer = replaceOutputBuffer(remaining)
        outputBuffer.order(ByteOrder.LITTLE_ENDIAN)
        inputBuffer.order(ByteOrder.LITTLE_ENDIAN)

        val currentGain = gain.coerceIn(0f, 2.5f)
        val presenceLift = 1f + (voiceBoost.coerceIn(0f, 1f) * 0.25f)
        val totalDurationSec = (totalDurationMs / 1000f).coerceAtLeast(0f)
        val fadeIn = fadeInSec.coerceAtLeast(0f)
        val fadeOut = fadeOutSec.coerceAtLeast(0f)

        for (frame in 0 until frameCount) {
            val timeSec = processedFrames.toFloat() / sampleRate.toFloat()
            var fadeMultiplier = 1f
            if (fadeIn > 0.01f && timeSec < fadeIn) {
                fadeMultiplier *= (timeSec / fadeIn).coerceIn(0f, 1f)
            }
            if (fadeOut > 0.01f && totalDurationSec > fadeOut && timeSec > totalDurationSec - fadeOut) {
                fadeMultiplier *= ((totalDurationSec - timeSec) / fadeOut).coerceIn(0f, 1f)
            }

            val totalGain = currentGain * presenceLift * fadeMultiplier

            for (ch in 0 until channelCount) {
                val sampleShort = inputBuffer.short
                val normalized = sampleShort / 32768f
                val amplified = normalized * totalGain
                // Soft-clip limiter prevents harsh distortion when boosting quiet voices up to 200%
                val limited = if (amplified > 0.85f || amplified < -0.85f) {
                    tanh(amplified.toDouble()).toFloat()
                } else {
                    amplified
                }
                val outSample = (limited.coerceIn(-1f, 1f) * 32767f).toInt().toShort()
                outputBuffer.putShort(outSample)
            }
            processedFrames++
        }

        // Discard any stray trailing byte if present
        while (inputBuffer.hasRemaining()) {
            outputBuffer.put(inputBuffer.get())
        }

        outputBuffer.flip()
    }
}
