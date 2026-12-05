package com.tuxunqr.android.data

/**
 * The home-page interface style (v1.0.266, M3E first version):
 * whether the home page renders the new Material 3 Expressive
 * layout or the classic layout the user fixed earlier. Pure
 * values; the store keeps the raw string and every reader
 * normalises through here, so a stored value from anywhere
 * (settings, a restored backup, a future version) can only ever
 * mean one of the two styles.
 *
 * EXPRESSIVE is the default: a fresh install, a pre-v1.0.266
 * backup without the key, and any unknown stored value all
 * render the new home page. CLASSIC keeps the old home page
 * exactly as it was — its code is kept, only routed around.
 */
enum class UiStyle {
    CLASSIC,
    EXPRESSIVE;

    companion object {
        /** All styles, in the order the theme page lists them. */
        val MODES = listOf(CLASSIC, EXPRESSIVE)

        const val DEFAULT_NAME = "EXPRESSIVE"

        /** Unknown stored values (null, blank, garbage) mean EXPRESSIVE. */
        fun fromName(name: String?): UiStyle =
            entries.firstOrNull { it.name == name } ?: EXPRESSIVE

        /** Same as [fromName]; mirrors AppearanceLogic.normalize. */
        fun normalize(stored: String?): UiStyle = fromName(stored)
    }
}
