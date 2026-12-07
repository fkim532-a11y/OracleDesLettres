package com.kim.oraclelettres.ui.components

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Les vibrations de l'application (le choix dans la grille, les souffles de la méditation).
 * Déclarées comme vibrations de média : sans précision, Android les range dans le « retour au toucher »
 * et les ignore quand celui-ci est éteint dans les réglages du téléphone (constaté le 18/11).
 */
object Vibration {

    fun play(context: Context, effect: VibrationEffect) {
        val v = vibrator(context) ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= 33) {
                v.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_MEDIA))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(effect, AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build())
            }
        }
    }

    private fun vibrator(context: Context): Vibrator? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Vibrator::class.java)
        }
}
