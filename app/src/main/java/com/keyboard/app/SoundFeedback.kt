package com.keyboard.app

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.HapticFeedbackConstants
import android.view.SoundEffectConstants
import android.view.View

/**
 * Lightweight, zero-permission custom key click sound & vibration feedback engine.
 * Supports 4 click styles (System Click, Soft Pop, Typewriter, Mechanical)
 * and adjustable volume + vibration strength.
 */
class SoundFeedback(context: Context) {

    enum class SoundStyle(val id: Int, val label: String) {
        SYSTEM(0, "System Click"),
        SOFT_POP(1, "Soft Pop"),
        TYPEWRITER(2, "Typewriter"),
        MECHANICAL(3, "Mechanical")
    }

    enum class VibStrength(val id: Int, val label: String, val durationMs: Long, val amplitude: Int) {
        LIGHT(0, "Light", 10L, 60),
        MEDIUM(1, "Medium", 18L, 120),
        STRONG(2, "Strong", 28L, 200)
    }

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    private var toneGenerator: ToneGenerator? = null
    private var lastToneVolume = -1

    var soundEnabled: Boolean = false
        set(value) {
            field = value
            if (!value) {
                toneGenerator?.release()
                toneGenerator = null
                lastToneVolume = -1
            }
        }
    var soundStyle: SoundStyle = SoundStyle.SYSTEM
    var soundVolume: Int = 50 // 10..100
    var hapticEnabled: Boolean = false
    var vibStrength: VibStrength = VibStrength.MEDIUM

    fun playKeyFeedback(view: View, isSpecial: Boolean = false) {
        if (soundEnabled) {
            playClickSound(isSpecial)
        }
        if (hapticEnabled) {
            playVibration(view)
        }
    }

    private fun playClickSound(isSpecial: Boolean) {
        when (soundStyle) {
            SoundStyle.SYSTEM -> {
                val fx = if (isSpecial) SoundEffectConstants.CLICK else AudioManager.FX_KEYPRESS_STANDARD
                audioManager?.playSoundEffect(fx, soundVolume / 100f)
            }
            SoundStyle.SOFT_POP -> playTone(ToneGenerator.TONE_PROP_BEEP, 16)
            SoundStyle.TYPEWRITER -> playTone(if (isSpecial) ToneGenerator.TONE_DTMF_1 else ToneGenerator.TONE_DTMF_5, 18)
            SoundStyle.MECHANICAL -> playTone(if (isSpecial) ToneGenerator.TONE_PROP_ACK else ToneGenerator.TONE_DTMF_D, 14)
        }
    }

    private fun playTone(tone: Int, durationMs: Int) {
        try {
            val vol = soundVolume.coerceIn(10, 100)
            if (toneGenerator == null || lastToneVolume != vol) {
                toneGenerator?.release()
                toneGenerator = ToneGenerator(AudioManager.STREAM_SYSTEM, vol)
                lastToneVolume = vol
            }
            toneGenerator?.startTone(tone, durationMs)
        } catch (_: Exception) {
            // Fallback silently if audio stream is unavailable
        }
    }

    private fun playVibration(view: View) {
        val vib = vibrator
        if (vib != null && vib.hasVibrator()) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vib.vibrate(VibrationEffect.createOneShot(vibStrength.durationMs, vibStrength.amplitude))
                } else {
                    @Suppress("DEPRECATION")
                    vib.vibrate(vibStrength.durationMs)
                }
                return
            } catch (_: Exception) {
                // Fall back to view haptic
            }
        }
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
    }

    fun release() {
        toneGenerator?.release()
        toneGenerator = null
    }
}
