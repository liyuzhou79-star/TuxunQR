package com.tuxunqr.android

import com.tuxunqr.android.data.PermissionActionLogic
import org.junit.Assert.assertEquals
import org.junit.Test

class PermissionActionLogicTest {

    @Test
    fun grantedShowsNoButton() {
        assertEquals(
            PermissionActionLogic.Action.NONE,
            PermissionActionLogic.actionFor(granted = true, declined = false)
        )
    }

    @Test
    fun grantedWinsOverDeclinedList() {
        // Still listed as declined from an earlier refusal, but the
        // permission is granted now (e.g. switched on in system
        // settings): the row must show no button.
        assertEquals(
            PermissionActionLogic.Action.NONE,
            PermissionActionLogic.actionFor(granted = true, declined = true)
        )
    }

    @Test
    fun declinedInAppOffersSettingsOnly() {
        assertEquals(
            PermissionActionLogic.Action.SETTINGS_ONLY,
            PermissionActionLogic.actionFor(granted = false, declined = true)
        )
    }

    @Test
    fun neverDeclinedOffersPromptAndSettings() {
        assertEquals(
            PermissionActionLogic.Action.REQUEST_AND_SETTINGS,
            PermissionActionLogic.actionFor(granted = false, declined = false)
        )
    }
}
