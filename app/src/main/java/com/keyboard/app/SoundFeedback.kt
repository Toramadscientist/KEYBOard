package com.keyboard.app

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.HapticFeedbackConstants
import android.view.SoundEffectConstants
import android.view.View
import java.io.File
import java.util.concurrent.Executors

/**
 * Zero-latency key click sound & vibration feedback engine.
 * - Uses SoundPool for instant preloaded custom audio playback.
 * - Dispatches audio/vibration off the main touch thread to eliminate typing delay.
 */
class SoundFeedback(private val context: Context) {

    enum class SoundStyle(val id: Int) {
        SYSTEM(0),
        SOFT_POP(1),
        TYPEWRITER(2),
        MECHANICAL(3),
        CUSTOM(4)
    }

    enum class VibStrength(val id: Int, val durationMs: Long, val amplitude: Int) {
        LIGHT(0, 5L, 50),
        MEDIUM(1, 9L, 95),
        STRONG(2, 14L, 165)
    }

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    private val feedbackExecutor = Executors.newSingleThreadExecutor()

    private var soundPool: SoundPool? = null
    private var customSoundId: Int = 0
    private var customSoundLoaded: Boolean = false
    private var lastCustomModified: Long = -1L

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

    fun reloadCustomSound() {
        val file = File(context.filesDir, CUSTOM_SOUND_FILE)
        if (!file.exists()) {
            customSoundId = 0
            customSoundLoaded = false
            lastCustomModified = -1L
            return
        }
        val mod = file.lastModified()
        if (mod == lastCustomModified && customSoundLoaded) return
        lastCustomModified = mod

        if (soundPool == null) {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            soundPool = SoundPool.Builder()
                .setMaxStreams(4)
                .setAudioAttributes(attrs)
                .build().apply {
                    setOnLoadCompleteListener { _, sampleId, status ->
                        if (status == 0 && sampleId == customSoundId) {
                            customSoundLoaded = true
                        }
                    }
                }
        }
        customSoundLoaded = false
        customSoundId = soundPool?.load(file.absolutePath, 1) ?: 0
    }

    fun playKeyFeedback(view: View, isSpecial: Boolean = false) {
        if (hapticEnabled) {
            val vib = vibrator
            if (vib != null && vib.hasVibrator()) {
                val dur = vibStrength.durationMs
                val amp = vibStrength.amplitude
                feedbackExecutor.execute {
                    try {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && vibStrength == VibStrength.LIGHT) {
                            vib.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
                        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && vibStrength == VibStrength.MEDIUM) {
                            vib.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
                        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            vib.vibrate(VibrationEffect.createOneShot(dur, amp))
                        } else {
                            @Suppress("DEPRECATION")
                            vib.vibrate(dur)
                        }
                    } catch (_: Exception) {
                        view.post {
                            view.performHapticFeedback(
                                HapticFeedbackConstants.KEYBOARD_TAP,
                                HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING
                            )
                        }
                    }
                }
            } else {
                view.performHapticFeedback(
                    HapticFeedbackConstants.KEYBOARD_TAP,
                    HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING
                )
            }
        }

        if (soundEnabled) {
            val style = soundStyle
            val vol = soundVolume.coerceIn(10, 100)
            if (style == SoundStyle.CUSTOM && customSoundLoaded && customSoundId != 0) {
                val v = vol / 100f
                soundPool?.play(customSoundId, v, v, 1, 0, 1.0f)
            } else {
                feedbackExecutor.execute {
                    playClickSoundAsync(style, vol, isSpecial)
                }
            }
        }
    }

    private fun playClickSoundAsync(style: SoundStyle, vol: Int, isSpecial: Boolean) {
        when (style) {
            SoundStyle.SYSTEM, SoundStyle.CUSTOM -> {
                val fx = if (isSpecial) SoundEffectConstants.CLICK else AudioManager.FX_KEYPRESS_STANDARD
                audioManager?.playSoundEffect(fx, vol / 100f)
            }
            SoundStyle.SOFT_POP -> playTone(ToneGenerator.TONE_PROP_BEEP, 12, vol)
            SoundStyle.TYPEWRITER -> playTone(if (isSpecial) ToneGenerator.TONE_DTMF_1 else ToneGenerator.TONE_DTMF_5, 14, vol)
            SoundStyle.MECHANICAL -> playTone(if (isSpecial) ToneGenerator.TONE_PROP_ACK else ToneGenerator.TONE_DTMF_D, 11, vol)
        }
    }

    private fun playTone(tone: Int, durationMs: Int, vol: Int) {
        try {
            if (toneGenerator == null || lastToneVolume != vol) {
                toneGenerator?.release()
                toneGenerator = ToneGenerator(AudioManager.STREAM_SYSTEM, vol)
                lastToneVolume = vol
            }
            toneGenerator?.startTone(tone, durationMs)
        } catch (_: Exception) {}
    }

    fun release() {
        toneGenerator?.release()
        toneGenerator = null
        soundPool?.release()
        soundPool = null
        customSoundLoaded = false
        feedbackExecutor.shutdownNow()
    }

    companion object {
        const val CUSTOM_SOUND_FILE = "custom_click_sound.audio"
    }
}
