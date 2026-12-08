package bharadwaj.juno.music.utils

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import bharadwaj.juno.music.constants.EnableHapticsKey
import bharadwaj.juno.music.constants.HapticIntensityKey

enum class HapticType {
    LIGHT,
    MEDIUM,
    HEAVY,
    MICRO_TICK,
    SLIDER_TICK,
    BOUNDARY
}

class HapticManager private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vibratorManager = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        vibratorManager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private var lastSliderTickTime = 0L
    private var lastHapticTime = 0L

    companion object {
        @Volatile
        private var instance: HapticManager? = null

        fun getInstance(context: Context): HapticManager {
            return instance ?: synchronized(this) {
                instance ?: HapticManager(context).also { instance = it }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun isHapticFeedbackEnabled(): Boolean {
        return try {
            Settings.System.getInt(
                appContext.contentResolver,
                Settings.System.HAPTIC_FEEDBACK_ENABLED,
                1
            ) != 0
        } catch (e: Exception) {
            true
        }
    }

    fun performHaptic(type: HapticType) {
        val now = System.currentTimeMillis()
        if (type != HapticType.SLIDER_TICK && now - lastHapticTime < 80L) {
            return
        }
        lastHapticTime = now

        val prefEnabled = appContext.dataStore.get(EnableHapticsKey, true)
        if (!prefEnabled) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return

        val intensity = appContext.dataStore.get(HapticIntensityKey, 0.6f)
        val baseAmplitude = (intensity * 255).toInt().coerceIn(1, 255)
        val hasAmplitudeControl = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try { v.hasAmplitudeControl() } catch (_: Exception) { false }
        } else false

        try {
            // First priority on API 29+: OEM-tuned predefined tactile effects
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                try {
                    val effectId = when (type) {
                        HapticType.LIGHT, HapticType.MICRO_TICK -> VibrationEffect.EFFECT_TICK
                        HapticType.MEDIUM, HapticType.SLIDER_TICK -> VibrationEffect.EFFECT_CLICK
                        HapticType.HEAVY, HapticType.BOUNDARY -> VibrationEffect.EFFECT_HEAVY_CLICK
                    }
                    v.vibrate(VibrationEffect.createPredefined(effectId))
                    return
                } catch (_: Exception) {
                    // Predefined effect not supported on this OEM's driver; fallback to custom waveform
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val duration = when (type) {
                    HapticType.LIGHT, HapticType.MICRO_TICK -> 20L
                    HapticType.MEDIUM -> 35L
                    HapticType.HEAVY, HapticType.BOUNDARY -> 50L
                    HapticType.SLIDER_TICK -> {
                        val now = System.currentTimeMillis()
                        if (now - lastSliderTickTime < 45) return
                        lastSliderTickTime = now
                        15L
                    }
                }

                val effect = if (hasAmplitudeControl) {
                    val amp = when (type) {
                        HapticType.LIGHT, HapticType.MICRO_TICK -> (baseAmplitude * 0.45f).toInt().coerceIn(1, 255)
                        HapticType.MEDIUM, HapticType.SLIDER_TICK -> (baseAmplitude * 0.75f).toInt().coerceIn(1, 255)
                        HapticType.HEAVY, HapticType.BOUNDARY -> baseAmplitude
                    }
                    VibrationEffect.createOneShot(duration, amp)
                } else {
                    // For devices without amplitude control (e.g. Motorola/Xiaomi/budget ERM phones)
                    VibrationEffect.createOneShot(duration, VibrationEffect.DEFAULT_AMPLITUDE)
                }
                v.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                when (type) {
                    HapticType.LIGHT, HapticType.MICRO_TICK -> v.vibrate(20)
                    HapticType.MEDIUM -> v.vibrate(35)
                    HapticType.HEAVY, HapticType.BOUNDARY -> v.vibrate(50)
                    HapticType.SLIDER_TICK -> {
                        val now = System.currentTimeMillis()
                        if (now - lastSliderTickTime >= 45) {
                            lastSliderTickTime = now
                            v.vibrate(15)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            // Ignore failure
        }
    }

    fun performTick() {
        performHaptic(HapticType.LIGHT)
    }

    fun performClick() {
        performHaptic(HapticType.LIGHT)
    }

    fun performMediumClick() {
        performHaptic(HapticType.MEDIUM)
    }

    fun performMicroTick() {
        performHaptic(HapticType.SLIDER_TICK)
    }

    fun performBoundaryFeedback() {
        performHaptic(HapticType.BOUNDARY)
    }
}
