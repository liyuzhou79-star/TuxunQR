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
import com.tuxunqr.android.qr.MinIntervalGate

/**
 * Haptic + sound feedback, one implementation for the whole app
 * (levels fixed in the v1.0.103 audit — pages must not invent
 * their own):
 *
 * - [lightTap] 25ms: ordinary taps — buttons, list rows,
 *   navigation entries, switch flips.
 * - [scanSuccess] 60ms + beep: a code was recognised. Reserved
 *   for scanning; saving/exporting successes stay silent.
 * - [error] double short buzz: an operation visibly failed
 *   (no code in the picked image, a save that did not write).
 *
 * Every level is rate-limited here, so callers can fire freely:
 * rapid repeats (double-taps, batch events) collapse instead of
 * machine-gunning the motor. High-frequency gestures (slider
 * drags, scrolling, typing) simply never call in.
 */
object Feedback {

    private val tapGate = MinIntervalGate(80)
    private val successGate = MinIntervalGate(300)
    private val errorGate = MinIntervalGate(400)

    fun scanSuccess(context: Context, vibrate: Boolean, sound: Boolean) {
        val now = System.currentTimeMillis()
        if (!successGate.tryPass(now)) return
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
        if (!tapGate.tryPass(System.currentTimeMillis())) return
        vibrateOnce(context, 25)
    }

    /** Failure feedback: two short buzzes with a gap. Not tied
     *  to the scan habit switches — it reports an operation's
     *  outcome, not a scan event. */
    fun error(context: Context) {
        if (!errorGate.tryPass(System.currentTimeMillis())) return
        try {
            vibrator(context)?.vibrate(
                VibrationEffect.createWaveform(
                    longArrayOf(0, 40, 60, 40),
                    -1
                )
            )
        } catch (e: Exception) {
            // no vibrator on this device; fine
        }
    }

    private fun vibrator(context: Context): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)
                ?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    private fun vibrateOnce(context: Context, millis: Long) {
        try {
            vibrator(context)?.vibrate(
                VibrationEffect.createOneShot(millis, VibrationEffect.DEFAULT_AMPLITUDE)
            )
        } catch (e: Exception) {
            // no vibrator on this device; fine
        }
    }
}
