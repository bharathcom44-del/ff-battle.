package com.example.ui.components

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import com.example.data.SoundPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Lightweight zero-asset PCM synthesizer for FF Battle audio feedback:
 * - Reward fanfare (ascending chime arpeggio with coin sparkle shimmer)
 * - Tactile esports button click, tab switch tick, and confirm lock tone
 * Respects device ringer mode and user SFX preference toggle.
 */
object RewardSoundPlayer {
    private const val SAMPLE_RATE = 22050
    private val sfxScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun playButtonClickAsync(context: Context) {
        val appContext = context.applicationContext
        if (!canPlay(appContext)) return
        sfxScope.launch {
            playSamples(synthesizeClick(freqStart = 880.0, freqEnd = 420.0, durationSec = 0.042, gain = 0.16))
        }
    }

    fun playTabSelectAsync(context: Context) {
        val appContext = context.applicationContext
        if (!canPlay(appContext)) return
        sfxScope.launch {
            playSamples(synthesizeClick(freqStart = 640.0, freqEnd = 960.0, durationSec = 0.036, gain = 0.12))
        }
    }

    fun playActionConfirmAsync(context: Context) {
        val appContext = context.applicationContext
        if (!canPlay(appContext)) return
        sfxScope.launch {
            playSamples(synthesizeConfirm())
        }
    }

    suspend fun playRewardFanfare(context: Context) = withContext(Dispatchers.Default) {
        if (!canPlay(context)) return@withContext
        playSamples(synthesizeFanfare())
    }

    private fun canPlay(context: Context): Boolean {
        if (!SoundPreferences.isSfxEnabled(context)) return false
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        return audioManager == null || audioManager.ringerMode == AudioManager.RINGER_MODE_NORMAL
    }

    private suspend fun playSamples(samples: ShortArray) {
        var track: AudioTrack? = null
        try {
            val minBuf = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(samples.size * 2)

            track = AudioTrack.Builder()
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
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(samples, 0, samples.size)
            track.play()
            val durationMs = (samples.size * 1000L / SAMPLE_RATE) + 45L
            kotlinx.coroutines.delay(durationMs)
        } catch (_: Throwable) {
            // Gracefully ignore on devices/emulators without audio output hardware.
        } finally {
            try {
                track?.stop()
                track?.release()
            } catch (_: Throwable) {
            }
        }
    }

    private fun synthesizeClick(
        freqStart: Double,
        freqEnd: Double,
        durationSec: Double,
        gain: Double,
    ): ShortArray {
        val totalSamples = (SAMPLE_RATE * durationSec).toInt().coerceAtLeast(64)
        var phase = 0.0
        return ShortArray(totalSamples) { i ->
            val progress = i.toDouble() / totalSamples
            val freq = freqStart + (freqEnd - freqStart) * progress
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val attack = (i.toDouble() / (0.003 * SAMPLE_RATE)).coerceIn(0.0, 1.0)
            val decay = exp(-6.5 * progress)
            val sample = (sin(phase) + 0.25 * sin(phase * 2.0)) * gain * attack * decay
            (sample.coerceIn(-0.95, 0.95) * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun synthesizeConfirm(): ShortArray {
        val notes = listOf(
            Tone(740.0, 0.00, 0.08, 0.18),
            Tone(1108.73, 0.055, 0.14, 0.20),
        )
        val totalSamples = (SAMPLE_RATE * 0.22).toInt()
        val mix = DoubleArray(totalSamples)
        for (note in notes) {
            val startIdx = (note.startSec * SAMPLE_RATE).toInt()
            val len = (note.durationSec * SAMPLE_RATE).toInt()
            for (i in 0 until len) {
                val idx = startIdx + i
                if (idx >= totalSamples) break
                val t = i.toDouble() / SAMPLE_RATE
                val attack = (i.toDouble() / (0.004 * SAMPLE_RATE)).coerceIn(0.0, 1.0)
                val decay = exp(-5.5 * t / note.durationSec)
                mix[idx] += (sin(2.0 * PI * note.freqHz * t) + 0.2 * sin(4.0 * PI * note.freqHz * t)) *
                    note.gain * attack * decay
            }
        }
        return ShortArray(totalSamples) { i ->
            (mix[i].coerceIn(-0.95, 0.95) * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun synthesizeFanfare(): ShortArray {
        val notes = listOf(
            Tone(523.25, 0.00, 0.20, 0.24), // C5
            Tone(659.25, 0.08, 0.22, 0.24), // E5
            Tone(783.99, 0.16, 0.24, 0.26), // G5
            Tone(1046.50, 0.24, 0.42, 0.30), // C6
            Tone(1318.51, 0.32, 0.44, 0.20), // E6 sparkle harmonic
            Tone(1567.98, 0.40, 0.38, 0.14), // G6 shimmer
        )
        val totalSeconds = 0.85
        val totalSamples = (SAMPLE_RATE * totalSeconds).toInt()
        val mix = DoubleArray(totalSamples)

        for (note in notes) {
            val startIdx = (note.startSec * SAMPLE_RATE).toInt()
            val len = (note.durationSec * SAMPLE_RATE).toInt()
            for (i in 0 until len) {
                val idx = startIdx + i
                if (idx >= totalSamples) break
                val t = i.toDouble() / SAMPLE_RATE
                val attack = (i.toDouble() / (0.008 * SAMPLE_RATE)).coerceIn(0.0, 1.0)
                val decay = exp(-4.8 * t / note.durationSec)
                val env = attack * decay
                val fundamental = sin(2.0 * PI * note.freqHz * t)
                val overtone = 0.28 * sin(2.0 * PI * note.freqHz * 2.0 * t)
                mix[idx] += (fundamental + overtone) * note.gain * env
            }
        }

        return ShortArray(totalSamples) { i ->
            (mix[i].coerceIn(-0.98, 0.98) * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private data class Tone(
        val freqHz: Double,
        val startSec: Double,
        val durationSec: Double,
        val gain: Double,
    )
}

/**
 * Convenience Compose handle for playing tactile button SFX + light haptics.
 */
class BattleSfxHandle(
    private val context: Context,
    private val haptic: androidx.compose.ui.hapticfeedback.HapticFeedback,
) {
    fun click() {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        RewardSoundPlayer.playButtonClickAsync(context)
    }

    fun tab() {
        RewardSoundPlayer.playTabSelectAsync(context)
    }

    fun confirm() {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        RewardSoundPlayer.playActionConfirmAsync(context)
    }
}

@Composable
fun rememberBattleSfx(): BattleSfxHandle {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    return remember(context, haptic) { BattleSfxHandle(context, haptic) }
}

