package com.tuxunqr.android

import com.tuxunqr.android.data.FirstLaunchLogic
import com.tuxunqr.android.data.FullBackup
import com.tuxunqr.android.data.PermissionActionLogic
import com.tuxunqr.android.data.SettingsSnapshot
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.74 upgrade-migration drill, round 2: the three data shapes
 * the v1.0.70 permission removal created. Fixtures are written in
 * the exact shapes the old versions produced; nothing may be
 * lost, nothing may crash. Round 1 (v1.0.41) lives in
 * UpgradeMigrationDrillTest and keeps running unchanged.
 */
class UpgradeMigrationDrill2Test {

    // ---- 1. v1.0.69-era declined list with deleted permissions --

    private val camera = "android.permission.CAMERA"

    /** What a v1.0.69 install could hold in permissions_declined. */
    private val legacyDeclined = setOf(
        camera,
        "android.permission.POST_NOTIFICATIONS",
        "android.permission.READ_MEDIA_IMAGES",
        "android.permission.READ_EXTERNAL_STORAGE"
    )

    @Test
    fun deletedPermissionStringsInDeclinedListChangeNothing() {
        // The permissions page decides per catalogue row from
        // (granted, declined-for-that-row); leftover strings for
        // permissions the catalogue no longer lists are never
        // looked up. The camera row must decide exactly as it
        // would with a clean list, in every state.
        val cleanDeclined = setOf(camera)
        for (granted in listOf(true, false)) {
            assertEquals(
                PermissionActionLogic.actionFor(
                    granted, cleanDeclined.contains(camera)
                ),
                PermissionActionLogic.actionFor(
                    granted, legacyDeclined.contains(camera)
                )
            )
        }
        // And the concrete expectations for the camera row itself:
        // declined in the legacy era still means "settings only",
        // granted still means no button at all.
        assertEquals(
            PermissionActionLogic.Action.SETTINGS_ONLY,
            PermissionActionLogic.actionFor(false, legacyDeclined.contains(camera))
        )
        assertEquals(
            PermissionActionLogic.Action.NONE,
            PermissionActionLogic.actionFor(true, legacyDeclined.contains(camera))
        )
        // A row whose permission is not in the legacy list at all
        // is unaffected by the junk in it.
        assertEquals(
            PermissionActionLogic.Action.REQUEST_AND_SETTINGS,
            PermissionActionLogic.actionFor(false, legacyDeclined.contains("other"))
        )
    }

    @Test
    fun declinedListNeverFeedsTheFirstLaunchAskQueue() {
        // The intro's ask list is computed from today's catalogue
        // only (FirstLaunchLogic.pendingRequests takes no declined
        // input): deleted permissions can never come back as
        // something the app asks for again.
        assertEquals(
            listOf(camera),
            FirstLaunchLogic.pendingRequests(listOf(camera), emptySet())
        )
        assertEquals(
            emptyList<String>(),
            FirstLaunchLogic.pendingRequests(listOf(camera), setOf(camera))
        )
    }

    // ---- 2. Backup settings block with notification-era keys ----

    private fun settingsJsonWithUnknownKeys(): JSONObject {
        val base = SettingsSnapshot(
            theme = "BLUE",
            vibrateOnScan = false,
            soundOnScan = true,
            invertScan = true,
            autoCopyOnScan = true,
            autoOpenUrlOnScan = false,
            continuousAutoSave = false,
            viewfinderSize = "SMALL",
            autoTorchOnLowLight = true,
            defaultEcLevel = "H",
            keepScreenOnScan = false,
            powerSaveScan = true,
            startDestination = "SCAN",
            appearanceMode = "DARK"
        ).toJson()
        // No shipped backup ever carried a notification key (the
        // v1.0.70 audit found POST_NOTIFICATIONS was a bare
        // manifest declaration with no setting behind it), but an
        // unknown key must be ignored, never fatal — tested here
        // with notification-flavoured keys plus plain junk.
        base.put("notificationsEnabled", true)
        base.put("postNotifications", true)
        base.put("someFutureKey", "whatever")
        return base
    }

    @Test
    fun settingsBlockWithUnknownKeysParsesAndKeepsEveryKnownValue() {
        val parsed = SettingsSnapshot.fromJson(settingsJsonWithUnknownKeys())
        assertNotNull("unknown keys must not drop the settings block", parsed)
        parsed!!
        assertEquals("BLUE", parsed.theme)
        assertFalse(parsed.vibrateOnScan)
        assertTrue(parsed.soundOnScan)
        assertTrue(parsed.invertScan)
        assertTrue(parsed.autoCopyOnScan)
        assertFalse(parsed.autoOpenUrlOnScan)
        assertFalse(parsed.continuousAutoSave)
        assertEquals("SMALL", parsed.viewfinderSize)
        assertTrue(parsed.autoTorchOnLowLight)
        assertEquals("H", parsed.defaultEcLevel)
        assertFalse(parsed.keepScreenOnScan)
        assertTrue(parsed.powerSaveScan)
        assertEquals("SCAN", parsed.startDestination)
        assertEquals("DARK", parsed.appearanceMode)
        // Re-export writes only the known keys: the junk does not
        // travel into new backups.
        val reExported = parsed.toJson()
        assertFalse(reExported.has("notificationsEnabled"))
        assertFalse(reExported.has("postNotifications"))
        assertFalse(reExported.has("someFutureKey"))
        assertEquals(14, reExported.length())
    }

    @Test
    fun fullBackupWithUnknownSettingsKeysRestoresCleanly() {
        val root = JSONObject()
        root.put("app", FullBackup.APP_TAG)
        root.put("kind", FullBackup.KIND_TAG)
        root.put("version", FullBackup.VERSION)
        root.put("exportedAt", 1700000200000L)
        root.put(
            "entries",
            org.json.JSONArray(
                """
                [{"id":21,"kind":"scan","content":"drill2",
                  "format":"QR_CODE","timestamp":1700000100000,
                  "favorite":false}]
                """.trimIndent()
            )
        )
        root.put("settings", settingsJsonWithUnknownKeys())
        root.put("templates", org.json.JSONArray("[]"))
        val result = FullBackup.parseBackup(root.toString())
        assertTrue(result is FullBackup.ParseResult.Ok)
        val ok = result as FullBackup.ParseResult.Ok
        assertEquals(1, ok.entries.size)
        assertEquals(0, ok.skipped)
        assertNotNull(ok.settings)
        assertEquals("SCAN", ok.settings!!.startDestination)
        assertEquals("DARK", ok.settings!!.appearanceMode)
    }

    // ---- 3. Start destination / appearance mode round trips -----

    private fun backupWithSettings(settings: JSONObject): String {
        val root = JSONObject()
        root.put("app", FullBackup.APP_TAG)
        root.put("kind", FullBackup.KIND_TAG)
        root.put("version", FullBackup.VERSION)
        root.put("exportedAt", 1700000300000L)
        root.put("entries", org.json.JSONArray("[]"))
        root.put("settings", settings)
        root.put("templates", org.json.JSONArray("[]"))
        return root.toString()
    }

    private fun fullSettingsJson(): JSONObject = SettingsSnapshot(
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
        startDestination = "SCAN",
        appearanceMode = "DARK"
    ).toJson()

    @Test
    fun v1065ShapeBackupKeepsStartDestinationAndDefaultsAppearance() {
        // Written between v1.0.65 and v1.0.66: startDestination
        // exists, appearanceMode does not.
        val legacy = fullSettingsJson()
        legacy.remove("appearanceMode")
        val result = FullBackup.parseBackup(backupWithSettings(legacy))
        assertTrue(result is FullBackup.ParseResult.Ok)
        val settings = (result as FullBackup.ParseResult.Ok).settings
        assertNotNull(settings)
        assertEquals("SCAN", settings!!.startDestination)
        assertEquals("SYSTEM", settings.appearanceMode)
    }

    @Test
    fun v1067ShapeBackupKeepsBothNewValues() {
        val result = FullBackup.parseBackup(
            backupWithSettings(fullSettingsJson())
        )
        assertTrue(result is FullBackup.ParseResult.Ok)
        val settings = (result as FullBackup.ParseResult.Ok).settings
        assertNotNull(settings)
        assertEquals("SCAN", settings!!.startDestination)
        assertEquals("DARK", settings.appearanceMode)
    }

    @Test
    fun oldBackupValuesSurviveReExportAndSecondRestore() {
        // Old file → today's parser → today's export → today's
        // parser: the values an old backup carried must still be
        // there after the full loop.
        val legacy = fullSettingsJson()
        legacy.remove("appearanceMode")
        val first = FullBackup.parseBackup(backupWithSettings(legacy))
        assertTrue(first is FullBackup.ParseResult.Ok)
        val firstOk = first as FullBackup.ParseResult.Ok
        val reExported = FullBackup.toBackupJson(
            firstOk.entries, firstOk.settings!!, emptyList(), 1700000400000L
        )
        val second = FullBackup.parseBackup(reExported)
        assertTrue(second is FullBackup.ParseResult.Ok)
        val settings = (second as FullBackup.ParseResult.Ok).settings
        assertNotNull(settings)
        assertEquals("SCAN", settings!!.startDestination)
        assertEquals("SYSTEM", settings.appearanceMode)

        // Same loop for a both-keys backup: DARK must survive too.
        val both = FullBackup.parseBackup(
            backupWithSettings(fullSettingsJson())
        ) as FullBackup.ParseResult.Ok
        val reExported2 = FullBackup.toBackupJson(
            both.entries, both.settings!!, emptyList(), 1700000500000L
        )
        val second2 = FullBackup.parseBackup(reExported2)
        assertTrue(second2 is FullBackup.ParseResult.Ok)
        val settings2 = (second2 as FullBackup.ParseResult.Ok).settings
        assertNotNull(settings2)
        assertEquals("SCAN", settings2!!.startDestination)
        assertEquals("DARK", settings2.appearanceMode)
    }
}
