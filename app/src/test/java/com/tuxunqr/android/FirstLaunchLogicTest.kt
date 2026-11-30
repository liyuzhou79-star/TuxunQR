package com.tuxunqr.android

import com.tuxunqr.android.data.FirstLaunchLogic
import com.tuxunqr.android.data.StartDestinationLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * v1.0.72: the first-launch step order lives in one place
 * (FirstLaunchLogic), StartDestinationLogic delegates the
 * first-launch part to it, and the permissions intro's ask list
 * is computed there too. Since v1.0.70 the intro only ever asks
 * for the camera, but the logic stays general.
 */
class FirstLaunchLogicTest {

    @Test
    fun stepsRunThemeFirstThenPermissions() {
        assertEquals(
            listOf(
                FirstLaunchLogic.STEP_THEME,
                FirstLaunchLogic.STEP_PERMISSIONS
            ),
            FirstLaunchLogic.steps()
        )
    }

    @Test
    fun stepKeysMatchStartDestinationKeys() {
        // Two objects name the same steps; pin them together so
        // they can never drift apart.
        assertEquals(StartDestinationLogic.THEME_PICK, FirstLaunchLogic.STEP_THEME)
        assertEquals(StartDestinationLogic.PERMISSIONS, FirstLaunchLogic.STEP_PERMISSIONS)
    }

    @Test
    fun nextStepIsTheFirstUnfinishedStep() {
        // Nothing done: theme pick, even if the intro flag were set.
        assertEquals(
            FirstLaunchLogic.STEP_THEME,
            FirstLaunchLogic.nextStep(themeChosen = false, permissionsIntroDone = false)
        )
        assertEquals(
            FirstLaunchLogic.STEP_THEME,
            FirstLaunchLogic.nextStep(themeChosen = false, permissionsIntroDone = true)
        )
        // Theme done, intro pending: permissions intro.
        assertEquals(
            FirstLaunchLogic.STEP_PERMISSIONS,
            FirstLaunchLogic.nextStep(themeChosen = true, permissionsIntroDone = false)
        )
        // Both done: no step left.
        assertNull(
            FirstLaunchLogic.nextStep(themeChosen = true, permissionsIntroDone = true)
        )
    }

    @Test
    fun pendingRequestsSkipsGrantedKeepsOrderAndDedupes() {
        assertEquals(
            listOf("android.permission.CAMERA"),
            FirstLaunchLogic.pendingRequests(
                listOf("android.permission.CAMERA"),
                emptySet()
            )
        )
        assertEquals(
            emptyList<String>(),
            FirstLaunchLogic.pendingRequests(
                listOf("android.permission.CAMERA"),
                setOf("android.permission.CAMERA")
            )
        )
        assertEquals(
            listOf("b", "a"),
            FirstLaunchLogic.pendingRequests(
                listOf("b", "a", "b", "c"),
                setOf("c")
            )
        )
        assertEquals(
            emptyList<String>(),
            FirstLaunchLogic.pendingRequests(emptyList(), emptySet())
        )
    }
}
