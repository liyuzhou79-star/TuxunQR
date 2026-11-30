package com.tuxunqr.android.data

/**
 * The appearance mode (v1.0.67): whether the app follows the
 * system dark setting, or pins light / dark regardless. Pure
 * values; the store keeps the raw string and every reader
 * normalises through here, so a stored value from anywhere
 * (settings, a restored backup, a future version) can only ever
 * mean one of the three modes.
 *
 * SYSTEM is the default and reproduces the pre-v1.0.67 behaviour
 * exactly: dark whenever the system is dark.
 */
object AppearanceLogic {

    const val SYSTEM = "SYSTEM"
    const val LIGHT = "LIGHT"
    const val DARK = "DARK"

    /** All modes, in the order the theme page lists them. */
    val MODES = listOf(SYSTEM, LIGHT, DARK)

    const val DEFAULT = SYSTEM

    /** Unknown stored values (null, blank, garbage) mean SYSTEM. */
    fun normalize(stored: String?): String =
        if (stored in MODES) stored!! else DEFAULT

    /** The one decision: does this mode render dark right now? */
    fun isDark(mode: String?, systemDark: Boolean): Boolean =
        when (normalize(mode)) {
            LIGHT -> false
            DARK -> true
            else -> systemDark
        }
}
