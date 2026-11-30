package com.tuxunqr.android.util

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** Haptic + sound feedback for scan events, honouring the settings. */
object Feedback {

    fun scanSuccess(context: Context, vibrate: Boolean, sound: Boolean) {
        if (vibrate) {
            vibrateOnce(context, 60)
        }
        if (sound) {
            try {
                val generator = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 70)
                generator.startTone(ToneGenerator.TONE_PROP_BEEP, 110)
                Handler(Looper.getMainLooper()).postDelayed({ generator.release() }, 250)
            } catch (e: Exception) {
                // audio is a nicety; never let it break a scan
            }
        }
    }

    fun lightTap(context: Context) {
        vibrateOnce(context, 25)
    }

    private fun vibrateOnce(context: Context, millis: Long) {
        try {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)
                    ?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            vibrator?.vibrate(VibrationEffect.createOneShot(millis, VibrationEffect.DEFAULT_AMPLITUDE))
        } catch (e: Exception) {
            // no vibrator on this device; fine
        }
    }
}
