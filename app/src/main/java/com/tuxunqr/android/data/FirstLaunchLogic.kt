package com.tuxunqr.android.data

/**
 * The first-launch steps, in the order they run (v1.0.72): pick a
 * theme first, then the permissions intro. This object is the one
 * place that owns the step order and the "which step is next"
 * decision; [StartDestinationLogic.startKey] asks here before it
 * looks at the start-page preference, so the two can never drift
 * apart.
 *
 * Since the v1.0.70 permission audit the intro asks for exactly
 * one runtime permission (the camera); [pendingRequests] is the
 * one place that works out what the intro's ask button still has
 * to ask for.
 */
object FirstLaunchLogic {

    /** Step keys — identical to the same-named start keys in [StartDestinationLogic]. */
    const val STEP_THEME = "THEME_PICK"
    const val STEP_PERMISSIONS = "PERMISSIONS"

    /** The first-launch steps in running order. */
    fun steps(): List<String> = listOf(STEP_THEME, STEP_PERMISSIONS)

    /**
     * The first unfinished step, or null when the first launch is
     * complete. The theme pick always comes before the permissions
     * intro, whatever the state of the later step.
     */
    fun nextStep(themeChosen: Boolean, permissionsIntroDone: Boolean): String? =
        when {
            !themeChosen -> STEP_THEME
            !permissionsIntroDone -> STEP_PERMISSIONS
            else -> null
        }

    /**
     * What the permissions intro still has to ask for: the runtime
     * permissions that are not granted yet, in catalogue order,
     * without duplicates.
     */
    fun pendingRequests(
        runtimePermissions: List<String>,
        granted: Set<String>
    ): List<String> = runtimePermissions.filter { it !in granted }.distinct()
}
