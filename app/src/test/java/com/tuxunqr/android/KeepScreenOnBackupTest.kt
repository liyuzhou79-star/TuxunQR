package com.tuxunqr.android

import com.tuxunqr.android.data.FullBackup
import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.SettingsSnapshot
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.18: the keep-screen-on scan setting travels in full backups,
 * and backups written before it existed still restore their whole
 * settings block (the missing key falls back to the default).
 */
class KeepScreenOnBackupTest {

    private fun snapshot(keepScreenOn: Boolean) = SettingsSnapshot(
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
        keepScreenOnScan = keepScreenOn
    )

    @Test
    fun snapshotJsonRoundTripsKeepScreenOn() {
        val parsed = SettingsSnapshot.fromJson(snapshot(false).toJson())
        assertNotNull(parsed)
        assertFalse(parsed!!.keepScreenOnScan)
        val parsedOn = SettingsSnapshot.fromJson(snapshot(true).toJson())
        assertTrue(parsedOn!!.keepScreenOnScan)
    }

    @Test
    fun settingsBlockWithoutKeepScreenOnKeyDefaultsToOn() {
        // A v1.0.16/1.0.17-era settings block: no keepScreenOnScan key.
        val legacy = JSONObject(snapshot(true).toJson().toString())
        legacy.remove("keepScreenOnScan")
        val parsed = SettingsSnapshot.fromJson(legacy)
        assertNotNull("legacy settings block must not be dropped", parsed)
        assertTrue(parsed!!.keepScreenOnScan)
    }

    @Test
    fun fullBackupRoundTripsKeepScreenOn() {
        val json = FullBackup.toBackupJson(
            entries = listOf(
                HistoryEntry(1, HistoryEntry.KIND_SCAN, "hello", "QR_CODE", 1000)
            ),
            settings = snapshot(false),
            templates = emptyList(),
            exportedAtMs = 2000
        )
        val result = FullBackup.parseBackup(json)
        assertTrue(result is FullBackup.ParseResult.Ok)
        val ok = result as FullBackup.ParseResult.Ok
        assertNotNull(ok.settings)
        assertFalse(ok.settings!!.keepScreenOnScan)
        assertEquals(1, ok.entries.size)
    }
}
