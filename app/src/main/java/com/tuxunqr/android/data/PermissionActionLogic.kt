package com.tuxunqr.android.data

/**
 * Which action buttons a runtime-permission row on the permissions
 * settings page shows. One place decides, so the page never grows a
 * second opinion:
 *
 * - granted: no button at all — the row just says it is granted.
 *   Granted wins even if the permission is still sitting in the
 *   declined list (the list is only consulted while ungranted).
 * - ungranted and previously declined inside the app: the system
 *   prompt route is a dead end (the user may have ticked "never ask
 *   again"), so only the system-settings route is offered.
 * - ungranted and never declined: offer the system prompt as the
 *   main action, plus the system-settings route as a fallback in
 *   case the prompt has been permanently denied outside the app's
 *   own bookkeeping (switched off in system settings, denied by a
 *   ROM-level prompt, …).
 */
object PermissionActionLogic {

    enum class Action { NONE, SETTINGS_ONLY, REQUEST_AND_SETTINGS }

    fun actionFor(granted: Boolean, declined: Boolean): Action = when {
        granted -> Action.NONE
        declined -> Action.SETTINGS_ONLY
        else -> Action.REQUEST_AND_SETTINGS
    }
}
