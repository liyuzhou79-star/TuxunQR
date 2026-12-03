package com.tuxunqr.android.qr

import com.tuxunqr.android.data.tr
import com.tuxunqr.android.data.LanguageLogic

/**
 * Pure-JVM scan-page polish logic for v1.0.11: the three-step
 * viewfinder size and the automatic-torch state machine. No
 * Android types, so both are unit-testable; the screens only
 * render and forward events.
 */
object ViewfinderLogic {

    const val SMALL = "SMALL"
    const val MEDIUM = "MEDIUM"
    const val LARGE = "LARGE"

    /** All steps, smallest first (the settings radio list order). */
    val STEPS = listOf(SMALL, MEDIUM, LARGE)

    const val DEFAULT = MEDIUM

    /** Frame edge length in dp for a stored step name. */
    fun dpFor(name: String?): Int = when (name) {
        SMALL -> 200
        LARGE -> 320
        else -> 264
    }

    /** Unknown stored values fall back to the default step. */
    fun normalize(name: String?): String =
        if (name in STEPS) name!! else DEFAULT

    fun label(
        name: String,
        language: String = LanguageLogic.TRADITIONAL
    ): String = tr(
        when (name) {
            SMALL -> "小"
            LARGE -> "大"
            else -> "中"
        },
        language
    )
}

/**
 * Decides when the torch follows the light on its own. Fed with
 * the [LowLightTracker] verdict (already hysteresis-filtered), it
 * answers TURN_ON / TURN_OFF / NONE. Manual control always wins:
 *
 * - the user turning the torch on takes it out of automatic
 *   hands, so getting brighter will not switch it back off;
 * - the user turning off a torch the machine had switched on
 *   suppresses automatic-on until the scene has been bright once
 *   (otherwise the light would come straight back on);
 * - the user turning off a manually-lit torch suppresses nothing.
 */
class AutoTorchLogic {

    enum class Action { NONE, TURN_ON, TURN_OFF }

    private var onByAuto = false
    private var onByUser = false
    private var suppressed = false

    /** Feed one low-light verdict; returns what to do with the torch. */
    fun onSample(isLowLight: Boolean): Action {
        if (isLowLight) {
            // A torch that is already lit — by the machine or by
            // the user — is never claimed as automatic.
            if (suppressed || onByAuto || onByUser) return Action.NONE
            onByAuto = true
            return Action.TURN_ON
        }
        suppressed = false
        if (onByAuto) {
            onByAuto = false
            return Action.TURN_OFF
        }
        return Action.NONE
    }

    /** The user toggled the torch by hand. */
    fun onManualToggle(turnedOn: Boolean) {
        if (turnedOn) {
            // The torch is the user's now; bright light must not
            // switch it off from under them.
            onByUser = true
            onByAuto = false
        } else {
            if (onByAuto) {
                // They just killed an automatic light: keep it off
                // until the scene has been bright once.
                suppressed = true
            }
            onByAuto = false
            onByUser = false
        }
    }

    /** Camera switched (or page re-entered): start from a clean slate. */
    fun reset() {
        onByAuto = false
        onByUser = false
        suppressed = false
    }
}

/**
 * v1.0.20 audit fix: the viewfinder frame is drawn in the theme's
 * primary colour over the camera preview and its black dim. One
 * scheme's primary — the mono theme's light-scheme near-black —
 * is nearly invisible against a dark scene (contrast ≈1.2), so a
 * primary that cannot reach a 3:1 contrast against black falls
 * back to white, which reads against any dark preview. Brighter
 * primaries keep the theme colour untouched.
 */
object ScanOverlayLogic {

    const val MIN_FRAME_CONTRAST = 3.0
    const val BLACK_ARGB = 0xFF000000L
    const val FALLBACK_FRAME_ARGB = 0xFFFFFFFFL

    /**
     * The one success green for every scan-page success surface
     * (frame flash, success icon, freeze markers, the freeze
     * confirm check). It has to read at both extremes of the
     * camera image: on black it carries the frame flash, on the
     * white confirm disc it is the check itself. The previous
     * green (0xFF4CAF50) measured 2.78:1 against white — under
     * the 3:1 graphical threshold — in the v1.0.139 audit; this
     * one measures 4.12:1 against white and 5.10:1 against
     * black, so both ends pass with margin.
     */
    const val SUCCESS_GREEN_ARGB = 0xFF388E3CL

    fun frameColorArgb(primaryArgb: Long): Long =
        if (com.tuxunqr.android.ui.theme.ContrastLogic
                .ratio(primaryArgb, BLACK_ARGB) >= MIN_FRAME_CONTRAST
        ) {
            primaryArgb
        } else {
            FALLBACK_FRAME_ARGB
        }
}
