package ca.skrzypek.zndrflips.play.ui.feedback

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Distinct tactile signatures for tabletop coin tosses, wins, streak overdrive,
 * priority windows, and short-circuit losses (API 26+).
 */
class HapticFeedbackManager(context: Context) {
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    fun playToss() {
        vibrateEffect(VibrationEffect.createOneShot(14L, 110))
    }

    fun playWin(streak: Int) {
        val effect = if (streak >= 3) {
            // Escalating double-pulse for Aether Surge
            VibrationEffect.createWaveform(
                longArrayOf(0L, 18L, 38L, 32L),
                intArrayOf(0, 160, 0, 235),
                -1,
            )
        } else {
            VibrationEffect.createWaveform(
                longArrayOf(0L, 14L, 32L, 22L),
                intArrayOf(0, 120, 0, 180),
                -1,
            )
        }
        vibrateEffect(effect)
    }

    fun playLoss() {
        vibrateEffect(VibrationEffect.createOneShot(46L, 95))
    }

    fun playPriorityWindow() {
        vibrateEffect(
            VibrationEffect.createWaveform(
                longArrayOf(0L, 20L, 55L, 20L),
                intArrayOf(0, 150, 0, 150),
                -1,
            )
        )
    }

    private fun vibrateEffect(effect: VibrationEffect) {
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        runCatching { vib.vibrate(effect) }
    }
}
