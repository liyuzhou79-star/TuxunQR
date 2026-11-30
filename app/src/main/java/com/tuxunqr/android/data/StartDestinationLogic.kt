package com.tuxunqr.android.data

/**
 * Where a cold start lands (v1.0.65): the user can pick, in
 * 設置 → 通用， whether opening the app goes to the home page
 * (the long-standing behaviour) or straight to the scan page.
 *
 * The first-launch steps always win over the preference: with no
 * theme chosen yet the app opens on the theme pick, and until the
 * permissions intro is done it opens there — the same precedence
 * launcher shortcuts and widgets already follow (their target
 * stays pending until the first launch completes). The preference
 * only decides the first page once those steps are done.
 *
 * Pure logic, one place: normalising the stored value and
 * resolving the start key. The app root maps the key to a screen.
 */
object StartDestinationLogic {

    /** Preference values, also used as start keys. */
    const val HOME = "HOME"
    const val SCAN = "SCAN"

    /** Start keys for the first-launch steps. */
    const val THEME_PICK = "THEME_PICK"
    const val PERMISSIONS = "PERMISSIONS"

    /**
     * Normalise a stored preference: only an exact SCAN counts as
     * scan-first; anything else (null, blank, junk, HOME) is the
     * home page, matching the pre-v1.0.65 default.
     */
    fun preference(stored: String?): String =
        if (stored == SCAN) SCAN else HOME

    /**
     * The first screen of a cold start, as a key: [THEME_PICK],
     * [PERMISSIONS], [SCAN] or [HOME]. The first-launch steps are
     * checked before the preference, in the order they run — that
     * order and the next-step decision live in [FirstLaunchLogic]
     * (v1.0.72); only once both steps are done does the preference
     * decide between [SCAN] and [HOME].
     */
    fun startKey(
        themeChosen: Boolean,
        permissionsIntroDone: Boolean,
        storedPreference: String?
    ): String =
        FirstLaunchLogic.nextStep(themeChosen, permissionsIntroDone)
            ?: if (preference(storedPreference) == SCAN) SCAN else HOME
}
