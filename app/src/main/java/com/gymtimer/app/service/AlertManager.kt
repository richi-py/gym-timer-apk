package com.gymtimer.app.service

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class AlertManager(private val context: Context) {

    private val scope = CoroutineScope(Dispatchers.Default)

    private fun getVibrator(): Vibrator? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        } catch (_: Throwable) {
            null
        }
    }

    fun playCountdownTick() {
        scope.launch {
            playTone(ToneGenerator.TONE_PROP_BEEP, 90)
            vibratePattern(longArrayOf(0, 45), intArrayOf(0, 120))
        }
    }

    fun playPhaseTransition() {
        scope.launch {
            vibratePattern(longArrayOf(0, 220, 110, 260), intArrayOf(0, 230, 0, 255))
            playTone(ToneGenerator.TONE_PROP_ACK, 180)
            delay(220)
            playTone(ToneGenerator.TONE_PROP_ACK, 260)
        }
    }

    fun playWorkoutComplete() {
        scope.launch {
            vibratePattern(longArrayOf(0, 180, 90, 180, 90, 400), intArrayOf(0, 210, 0, 230, 0, 255))
            playTone(ToneGenerator.TONE_PROP_BEEP2, 220)
            delay(260)
            playTone(ToneGenerator.TONE_PROP_ACK, 380)
        }
    }

    private fun playTone(toneType: Int, durationMs: Int) {
        var toneGenerator: ToneGenerator? = null
        try {
            toneGenerator = ToneGenerator(AudioManager.STREAM_MUSIC, 88)
            toneGenerator.startTone(toneType, durationMs)
            Thread.sleep((durationMs + 40).toLong())
        } catch (_: Throwable) {
            // Ignore on devices without audio focus or muted streams
        } finally {
            try {
                toneGenerator?.release()
            } catch (_: Throwable) {
            }
        }
    }

    private fun vibratePattern(timings: LongArray, amplitudes: IntArray) {
        try {
            val vibrator = getVibrator() ?: return
            if (!vibrator.hasVibrator()) return
            val effect = if (vibrator.hasAmplitudeControl()) {
                VibrationEffect.createWaveform(timings, amplitudes, -1)
            } else {
                VibrationEffect.createWaveform(timings, -1)
            }
            vibrator.vibrate(effect)
        } catch (_: Throwable) {
            // Ignore vibration failures
        }
    }
}
