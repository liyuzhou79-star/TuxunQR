package com.tuxunqr.android

import com.tuxunqr.android.data.SettingsSnapshot
import com.tuxunqr.android.data.StartDestinationLogic
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

/**
 * v1.0.65: the start-page preference （主頁 / 直接掃描）. The
 * first-launch steps must always win over the preference, junk
 * stored values must fall back to the home page, and backups
 * written before the setting existed must still restore.
 */
class StartDestinationLogicTest {

    @Test
    fun preferenceNormalisesAnythingButScanToHome() {
        assertEquals(
            StartDestinationLogic.SCAN,
            StartDestinationLogic.preference("SCAN")
        )
        assertEquals(
            StartDestinationLogic.HOME,
            StartDestinationLogic.preference("HOME")
        )
        assertEquals(
            StartDestinationLogic.HOME,
            StartDestinationLogic.preference(null)
        )
        assertEquals(
            StartDestinationLogic.HOME,
            StartDestinationLogic.preference("")
        )
        assertEquals(
            StartDestinationLogic.HOME,
            StartDestinationLogic.preference("scan")
        )
        assertEquals(
            StartDestinationLogic.HOME,
            StartDestinationLogic.preference("junk")
        )
    }

    @Test
    fun firstLaunchStepsAlwaysWinOverThePreference() {
        // No theme yet: theme pick, whatever the preference says.
        assertEquals(
            StartDestinationLogic.THEME_PICK,
            StartDestinationLogic.startKey(
                themeChosen = false,
                permissionsIntroDone = false,
                storedPreference = "SCAN"
            )
        )
        assertEquals(
            StartDestinationLogic.THEME_PICK,
            StartDestinationLogic.startKey(
                themeChosen = false,
                permissionsIntroDone = true,
                storedPreference = "SCAN"
            )
        )
        // Theme chosen but intro pending: permissions intro next.
        assertEquals(
            StartDestinationLogic.PERMISSIONS,
            StartDestinationLogic.startKey(
                themeChosen = true,
                permissionsIntroDone = false,
                storedPreference = "SCAN"
            )
        )
    }

    @Test
    fun finishedFirstLaunchFollowsThePreference() {
        assertEquals(
            StartDestinationLogic.SCAN,
            StartDestinationLogic.startKey(
                themeChosen = true,
                permissionsIntroDone = true,
                storedPreference = "SCAN"
            )
        )
        assertEquals(
            StartDestinationLogic.HOME,
            StartDestinationLogic.startKey(
                themeChosen = true,
                permissionsIntroDone = true,
                storedPreference = "HOME"
            )
        )
        // No stored preference (every install before v1.0.65):
        // home page, exactly as the app has always opened.
        assertEquals(
            StartDestinationLogic.HOME,
            StartDestinationLogic.startKey(
                themeChosen = true,
                permissionsIntroDone = true,
                storedPreference = null
            )
        )
    }

    private fun snapshot(startDestination: String) = SettingsSnapshot(
        theme = "PURPLE",
        vibrateOnScan = true,
        soundOnScan = true,
        invertScan = true,
        autoCopyOnScan = false,
        autoOpenUrlOnScan = false,
        continuousAutoSave = true,
        viewfinderSize = "MEDIUM",
        autoTorchOnLowLight = false,
        defaultEcLevel = "M",
        keepScreenOnScan = true,
        powerSaveScan = false,
        startDestination = startDestination
    )

    @Test
    fun snapshotRoundTripsStartDestination() {
        val parsed = SettingsSnapshot.fromJson(snapshot("SCAN").toJson())
        assertNotNull(parsed)
        assertEquals("SCAN", parsed!!.startDestination)
    }

    @Test
    fun settingsBlockWithoutStartDestinationDefaultsToHome() {
        val legacy = JSONObject(snapshot("SCAN").toJson().toString())
        legacy.remove("startDestination")
        val parsed = SettingsSnapshot.fromJson(legacy)
        assertNotNull("legacy settings block must not be dropped", parsed)
        assertEquals("HOME", parsed!!.startDestination)
        // Everything else survived the fall-back.
        assertEquals("PURPLE", parsed.theme)
    }
}
