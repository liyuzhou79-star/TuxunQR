package com.tuxunqr.android

import com.tuxunqr.android.data.FullBackup
import com.tuxunqr.android.data.SettingsSnapshot
import com.tuxunqr.android.qr.ScanOverlayLogic
import com.tuxunqr.android.ui.theme.ContrastLogic
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.20 second consistency audit, pinned as tests so the checks
 * keep running on every future version:
 *  - every user-facing setting is carried by the full backup,
 *  - the backup document shape stays exactly as designed,
 *  - the scan viewfinder frame stays visible in all four themes.
 */
class ConsistencyAuditTest {

    @Test
    fun settingsSnapshotCarriesExactlyTheUserSettings() {
        val keys = SettingsSnapshot(
            theme = "PURPLE", vibrateOnScan = true, soundOnScan = true,
            invertScan = true, autoCopyOnScan = false,
            autoOpenUrlOnScan = false, continuousAutoSave = true,
            viewfinderSize = "MEDIUM", autoTorchOnLowLight = false,
            defaultEcLevel = "M", keepScreenOnScan = true
        ).toJson().keys().asSequence().toSet()
        assertEquals(
            setOf(
                "theme", "vibrateOnScan", "soundOnScan", "invertScan",
                "autoCopyOnScan", "autoOpenUrlOnScan", "continuousAutoSave",
                "viewfinderSize", "autoTorchOnLowLight", "defaultEcLevel",
                "keepScreenOnScan", "powerSaveScan", "startDestination",
                "appearanceMode", "continuousDedupeOnce",
                "autoOpenPaymentCode", "language", "uiStyle"
            ),
            keys
        )
    }

    @Test
    fun settingsSnapshotRoundTripsEveryField() {
        // Every field at a non-default value; a field dropped from
        // toJson/fromJson shows up here immediately.
        val snapshot = SettingsSnapshot(
            theme = "BLUE", vibrateOnScan = false, soundOnScan = false,
            invertScan = false, autoCopyOnScan = true,
            autoOpenUrlOnScan = true, continuousAutoSave = false,
            viewfinderSize = "SMALL", autoTorchOnLowLight = true,
            defaultEcLevel = "H", keepScreenOnScan = false,
            powerSaveScan = true, startDestination = "SCAN",
            appearanceMode = "DARK", continuousDedupeOnce = true,
            autoOpenPaymentCode = true, language = "ENGLISH",
            uiStyle = "CLASSIC"
        )
        assertEquals(snapshot, SettingsSnapshot.fromJson(snapshot.toJson()))
    }

    @Test
    fun fullBackupRootShapeIsExactlyAsDesigned() {
        val json = FullBackup.toBackupJson(
            entries = emptyList(),
            settings = SettingsSnapshot(
                theme = null, vibrateOnScan = true, soundOnScan = true,
                invertScan = true, autoCopyOnScan = false,
                autoOpenUrlOnScan = false, continuousAutoSave = true,
                viewfinderSize = "MEDIUM", autoTorchOnLowLight = false,
                defaultEcLevel = "M", keepScreenOnScan = true
            ),
            templates = emptyList(),
            exportedAtMs = 1234
        )
        val root = JSONObject(json)
        assertEquals(
            setOf("app", "kind", "version", "exportedAt", "entries", "settings", "templates"),
            root.keys().asSequence().toSet()
        )
        assertEquals(FullBackup.APP_TAG, root.getString("app"))
        assertEquals(FullBackup.KIND_TAG, root.getString("kind"))
        assertEquals(FullBackup.VERSION, root.getInt("version"))
    }

    @Test
    fun viewfinderFrameStaysVisibleInAllFourThemes() {
        // The eight scheme primaries, copied from ui/theme/Theme.kt.
        val primaries = mapOf(
            "PURPLE light" to 0xFF6C4CE0L,
            "PURPLE dark" to 0xFFD0BCFFL,
            "MONO light" to 0xFF1B1B1BL,
            "MONO dark" to 0xFFE6E6E6L,
            "PINK light" to 0xFFC2185BL,
            "PINK dark" to 0xFFFFB1C8L,
            "BLUE light" to 0xFF1565C0L,
            "BLUE dark" to 0xFFA8C7FFL
        )
        for ((name, primary) in primaries) {
            val frame = ScanOverlayLogic.frameColorArgb(primary)
            assertTrue(
                "$name frame must reach 3:1 against black",
                ContrastLogic.ratio(frame, ScanOverlayLogic.BLACK_ARGB) >=
                    ScanOverlayLogic.MIN_FRAME_CONTRAST
            )
            if (name == "MONO light") {
                // The one scheme whose primary is itself near-black.
                assertEquals(ScanOverlayLogic.FALLBACK_FRAME_ARGB, frame)
            } else {
                assertEquals("$name keeps its theme colour", primary, frame)
            }
        }
    }
}
