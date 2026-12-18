package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

class SoundEffectsEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val sampleRate = 22050
    @Volatile var isMuted: Boolean = false

    private val laserSamples = synthLaser()
    private val crashSamples = synthCrash()
    private val boostSamples = synthBoost()
    private val empSamples = synthEmp()
    private val pickupSamples = synthPickup()
    private val jumpSamples = synthJump()
    private val commsOpenSamples = synthCommsOpen()
    private val commsCloseSamples = synthCommsClose()
    private val pearPhoneSamples = synthPearChime()
    private val roboDroidSamples = synthRoboChime()

    fun playLaser() = playBuffer(laserSamples, 0.55f)
    fun playCrash(intensity: Float = 1f) = playBuffer(crashSamples, (0.45f + intensity * 0.5f).coerceIn(0.3f, 1.0f))
    fun playBoost() = playBuffer(boostSamples, 0.6f)
    fun playEmp() = playBuffer(empSamples, 0.75f)
    fun playPickup() = playBuffer(pickupSamples, 0.6f)
    fun playJump() = playBuffer(jumpSamples, 0.45f)
    fun playCommsOpen() = playBuffer(commsOpenSamples, 0.42f)
    fun playCommsClose() = playBuffer(commsCloseSamples, 0.35f)
    fun playPhoneChime(isPearOs: Boolean) {
        if (isPearOs) playBuffer(pearPhoneSamples, 0.45f) else playBuffer(roboDroidSamples, 0.45f)
    }

    private fun playBuffer(samples: ShortArray, volume: Float) {
        if (isMuted) return
        scope.launch {
            try {
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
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
                    .setBufferSizeInBytes(samples.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(samples, 0, samples.size)
                track.setVolume(volume)
                track.play()
                kotlinx.coroutines.delay((samples.size * 1000L / sampleRate) + 40L)
                track.stop()
                track.release()
            } catch (_: Exception) {
            }
        }
    }

    private fun synthLaser(): ShortArray {
        val count = (sampleRate * 0.16f).toInt()
        return ShortArray(count) { i ->
            val t = i.toFloat() / sampleRate
            val freq = 1150f * exp(-t * 14f) + 180f
            val env = exp(-t * 18f)
            (sin(2.0 * PI * freq * t) * env * 22000).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthCrash(): ShortArray {
        val count = (sampleRate * 0.36f).toInt()
        val rng = Random(99)
        var lp = 0f
        return ShortArray(count) { i ->
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 9.5f)
            val noise = rng.nextFloat() * 2f - 1f
            lp = lp * 0.72f + noise * 0.28f
            val thud = sin(2.0 * PI * (110f * exp(-t * 8f)) * t).toFloat()
            val mix = (lp * 0.7f + thud * 0.6f) * env
            (mix * 28000).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthBoost(): ShortArray {
        val count = (sampleRate * 0.32f).toInt()
        val rng = Random(12)
        return ShortArray(count) { i ->
            val t = i.toFloat() / sampleRate
            val freq = 140f + t * 520f
            val env = sin(PI * (t / 0.32f)).toFloat()
            val tone = sin(2.0 * PI * freq * t).toFloat() * 0.5f + (rng.nextFloat() * 2f - 1f) * 0.25f
            (tone * env * 19000).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthEmp(): ShortArray {
        val count = (sampleRate * 0.45f).toInt()
        return ShortArray(count) { i ->
            val t = i.toFloat() / sampleRate
            val freq = 420f * exp(-t * 5.5f) + 55f
            val env = exp(-t * 6.0f)
            (sin(2.0 * PI * freq * t) * env * 27000).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthPickup(): ShortArray {
        val count = (sampleRate * 0.22f).toInt()
        return ShortArray(count) { i ->
            val t = i.toFloat() / sampleRate
            val freq = if (t < 0.09f) 660f else 990f
            val env = exp(-t * 10f)
            (sin(2.0 * PI * freq * t) * env * 18000).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthJump(): ShortArray {
        val count = (sampleRate * 0.14f).toInt()
        return ShortArray(count) { i ->
            val t = i.toFloat() / sampleRate
            val freq = 220f + t * 900f
            val env = exp(-t * 16f)
            (sin(2.0 * PI * freq * t) * env * 16000).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthCommsOpen(): ShortArray {
        val count = (sampleRate * 0.15f).toInt()
        val rng = Random(303)
        return ShortArray(count) { i ->
            val t = i.toFloat() / sampleRate
            val tone = if (t < 0.055f) sin(2.0 * PI * 1380.0 * t) else sin(2.0 * PI * 1840.0 * t)
            val env = exp(-t * 14f)
            val staticClick = (rng.nextFloat() * 2f - 1f) * 0.22f * exp(-t * 28f)
            ((tone.toFloat() * 0.6f + staticClick) * env * 16000).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthCommsClose(): ShortArray {
        val count = (sampleRate * 0.09f).toInt()
        val rng = Random(404)
        return ShortArray(count) { i ->
            val t = i.toFloat() / sampleRate
            val tone = sin(2.0 * PI * 920.0 * t).toFloat()
            val noise = (rng.nextFloat() * 2f - 1f) * 0.35f
            val env = exp(-t * 26f)
            ((tone * 0.45f + noise) * env * 14000).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthPearChime(): ShortArray {
        val count = (sampleRate * 0.24f).toInt()
        return ShortArray(count) { i ->
            val t = i.toFloat() / sampleRate
            val note = when {
                t < 0.08f -> 1046.5f
                t < 0.16f -> 1318.5f
                else -> 1568.0f
            }
            val env = exp(-(t % 0.08f) * 14f)
            (sin(2.0 * PI * note * t) * env * 16500).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthRoboChime(): ShortArray {
        val count = (sampleRate * 0.20f).toInt()
        return ShortArray(count) { i ->
            val t = i.toFloat() / sampleRate
            val freq = if (t < 0.09f) 740f else 1108.7f
            val env = exp(-t * 11f)
            val shimmer = sin(2.0 * PI * (freq * 1.5f) * t).toFloat() * 0.25f
            ((sin(2.0 * PI * freq * t).toFloat() * 0.75f + shimmer) * env * 16500).toInt().coerceIn(-32767, 32767).toShort()
        }
    }
}
