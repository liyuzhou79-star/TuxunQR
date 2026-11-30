package com.tuxunqr.android

import com.tuxunqr.android.data.AppearanceLogic
import com.tuxunqr.android.data.SettingsSnapshot
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.67: the appearance mode decision — three modes against
 * both system states, normalisation of anything unexpected, and
 * the backup treatment (carried, old backups fall back).
 */
class AppearanceLogicTest {

    @Test
    fun modeMatrixIsExactlyThreeByTwo() {
        // SYSTEM follows the system, either way.
        assertTrue(AppearanceLogic.isDark(AppearanceLogic.SYSTEM, systemDark = true))
        assertFalse(AppearanceLogic.isDark(AppearanceLogic.SYSTEM, systemDark = false))
        // LIGHT pins light even on a dark system.
        assertFalse(AppearanceLogic.isDark(AppearanceLogic.LIGHT, systemDark = true))
        assertFalse(AppearanceLogic.isDark(AppearanceLogic.LIGHT, systemDark = false))
        // DARK pins dark even on a light system.
        assertTrue(AppearanceLogic.isDark(AppearanceLogic.DARK, systemDark = true))
        assertTrue(AppearanceLogic.isDark(AppearanceLogic.DARK, systemDark = false))
    }

    @Test
    fun unknownStoredValuesMeanSystem() {
        for (bad in listOf<String?>(null, "", "system", "AUTO", "DARK ")) {
            assertEquals(
                "stored <$bad>",
                AppearanceLogic.SYSTEM,
                AppearanceLogic.normalize(bad)
            )
            // And the decision falls back to following the system.
            assertTrue(AppearanceLogic.isDark(bad, systemDark = true))
            assertFalse(AppearanceLogic.isDark(bad, systemDark = false))
        }
        assertEquals(
            listOf("SYSTEM", "LIGHT", "DARK"),
            AppearanceLogic.MODES
        )
        assertEquals(AppearanceLogic.SYSTEM, AppearanceLogic.DEFAULT)
    }

    @Test
    fun snapshotCarriesTheMode() {
        val snapshot = SettingsSnapshot(
            theme = "PURPLE", vibrateOnScan = true, soundOnScan = true,
            invertScan = true, autoCopyOnScan = false,
            autoOpenUrlOnScan = false, continuousAutoSave = true,
            viewfinderSize = "MEDIUM", autoTorchOnLowLight = false,
            defaultEcLevel = "M", keepScreenOnScan = true,
            appearanceMode = "LIGHT"
        )
        assertEquals("LIGHT", snapshot.toJson().getString("appearanceMode"))
        assertEquals(snapshot, SettingsSnapshot.fromJson(snapshot.toJson()))
    }

    @Test
    fun oldBackupWithoutTheKeyFallsBackToSystem() {
        // A pre-v1.0.67 backup: the settings block has every
        // required key but no appearanceMode; the block must
        // still parse (not be dropped) with the default mode.
        val json = JSONObject(
            SettingsSnapshot(
                theme = "PINK", vibrateOnScan = false, soundOnScan = true,
                invertScan = true, autoCopyOnScan = false,
                autoOpenUrlOnScan = false, continuousAutoSave = true,
                viewfinderSize = "LARGE", autoTorchOnLowLight = true,
                defaultEcLevel = "H", keepScreenOnScan = false,
                appearanceMode = "DARK"
            ).toJson().toString()
        )
        json.remove("appearanceMode")
        val parsed = SettingsSnapshot.fromJson(json)
        assertTrue(parsed != null)
        assertEquals("SYSTEM", parsed!!.appearanceMode)
        assertEquals("PINK", parsed.theme)
    }
}
