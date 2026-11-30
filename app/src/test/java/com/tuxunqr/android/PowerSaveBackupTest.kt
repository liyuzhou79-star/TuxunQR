package com.tuxunqr.android

import com.tuxunqr.android.data.SettingsSnapshot
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.38: the power-save scan setting travels in full backups,
 * and backups written before it existed still restore their
 * whole settings block (the missing key falls back to the
 * setting's own default, off).
 */
class PowerSaveBackupTest {

    private fun snapshot(powerSave: Boolean) = SettingsSnapshot(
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
        powerSaveScan = powerSave
    )

    @Test
    fun snapshotJsonRoundTripsPowerSaveScan() {
        val parsed = SettingsSnapshot.fromJson(snapshot(true).toJson())
        assertNotNull(parsed)
        assertTrue(parsed!!.powerSaveScan)
        val parsedOff = SettingsSnapshot.fromJson(snapshot(false).toJson())
        assertFalse(parsedOff!!.powerSaveScan)
    }

    @Test
    fun settingsBlockWithoutPowerSaveKeyDefaultsToOff() {
        val legacy = JSONObject(snapshot(true).toJson().toString())
        legacy.remove("powerSaveScan")
        val parsed = SettingsSnapshot.fromJson(legacy)
        assertNotNull("legacy settings block must not be dropped", parsed)
        assertFalse(parsed!!.powerSaveScan)
        // Everything else survived the fall-back.
        assertEquals("PURPLE", parsed.theme)
        assertTrue(parsed.keepScreenOnScan)
    }
}
