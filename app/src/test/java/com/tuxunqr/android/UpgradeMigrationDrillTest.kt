package com.tuxunqr.android

import com.tuxunqr.android.data.CreateDraft
import com.tuxunqr.android.data.CreateTemplates
import com.tuxunqr.android.data.FullBackup
import com.tuxunqr.android.data.HistoryBackup
import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.SettingsSnapshot
import com.tuxunqr.android.data.SettingsStore
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.41 upgrade-migration drill: fixtures written in the exact
 * shapes old versions produced, run through today's read paths.
 * Nothing may be lost, nothing may crash, fields an old file
 * already had must come back with their original values, and
 * fields it predates must fall back to their own defaults.
 */
class UpgradeMigrationDrillTest {

    // ---- 1. v1 history backup (v1.0.3 shape) -------------------

    private val v1Backup = """
        {"app":"tuxunqr","kind":"history-backup","version":1,
         "exportedAt":1700000000000,
         "entries":[
           {"id":11,"kind":"scan","content":"https://example.com",
            "format":"QR_CODE","timestamp":1699999900000,"favorite":true},
           {"id":12,"kind":"create","content":"WIFI:T:WPA;S:OldNet;P:oldpass;;",
            "format":"QR_CODE","timestamp":1699999950000,"favorite":false}
         ]}
    """.trimIndent()

    @Test
    fun v1HistoryBackupReadsThroughFullBackupEntry() {
        val result = FullBackup.parseBackup(v1Backup)
        assertTrue(result is FullBackup.ParseResult.Ok)
        val ok = result as FullBackup.ParseResult.Ok
        assertEquals(2, ok.entries.size)
        assertEquals(0, ok.skipped)
        assertNull(ok.settings)
        assertNull(ok.templates)
        val first = ok.entries.first { it.id == 11L }
        assertEquals("https://example.com", first.content)
        assertTrue(first.favorite)
    }

    @Test
    fun v1HistoryBackupAlsoReadsThroughItsOwnParser() {
        val result = HistoryBackup.parseBackup(v1Backup)
        assertTrue(result is HistoryBackup.ParseResult.Ok)
        assertEquals(
            2, (result as HistoryBackup.ParseResult.Ok).entries.size
        )
    }

    // ---- 2. v1.0.0-era history.json ----------------------------

    private val v100HistoryJson = """
        [{"id":1,"kind":"scan","content":"hello v1","format":"QR_CODE",
          "timestamp":1699999000000},
         {"id":2,"kind":"create","content":"4006381333931",
          "timestamp":1699999100000}]
    """.trimIndent()

    @Test
    fun v100HistoryFileKeepsEveryEntry() {
        val entries = HistoryEntry.listFromJson(v100HistoryJson)
        assertEquals(2, entries.size)
        // favorite did not exist yet: default false, not a crash.
        assertFalse(entries[0].favorite)
        assertEquals("hello v1", entries[0].content)
        assertEquals("QR_CODE", entries[0].format)
        // The second entry has no format key at all.
        assertNull(entries[1].format)
        assertEquals(HistoryEntry.KIND_CREATE, entries[1].kind)
    }

    // ---- 3. Full chain: v1 backup → merge → current export -----

    @Test
    fun v1EntriesSurviveMergeAndCurrentRoundTrip() {
        val imported = (FullBackup.parseBackup(v1Backup)
            as FullBackup.ParseResult.Ok).entries
        val existing = listOf(
            // Same kind+timestamp+content as imported id 11: the
            // merge must not duplicate it.
            HistoryEntry(
                id = 99, kind = "scan", content = "https://example.com",
                format = "QR_CODE", timestamp = 1699999900000, favorite = false
            )
        )
        val merged = HistoryBackup.merge(existing, imported)
        assertEquals(2, merged.size)
        assertEquals(
            setOf("https://example.com", "WIFI:T:WPA;S:OldNet;P:oldpass;;"),
            merged.map { it.content }.toSet()
        )
        // Re-export with today's full backup and read it back.
        val settings = SettingsSnapshot(
            theme = "PURPLE", vibrateOnScan = true, soundOnScan = true,
            invertScan = true, autoCopyOnScan = false,
            autoOpenUrlOnScan = false, continuousAutoSave = true,
            viewfinderSize = "MEDIUM", autoTorchOnLowLight = false,
            defaultEcLevel = "M"
        )
        val exported = FullBackup.toBackupJson(
            merged, settings, emptyList(), 1700000100000
        )
        val back = FullBackup.parseBackup(exported)
        assertTrue(back is FullBackup.ParseResult.Ok)
        val backOk = back as FullBackup.ParseResult.Ok
        assertEquals(
            merged.map { it.content }.toSet(),
            backOk.entries.map { it.content }.toSet()
        )
        assertEquals(merged.size, backOk.entries.size)
    }

    // ---- 4. Old create draft (pre-event / pre-contact-fields) --

    private val oldDraftJson = """
        {"type":"WIFI","text":"","url":"","ssid":"HomeNet",
         "wifiPassword":"pw123456","wifiSecurity":"WPA","name":"",
         "phone":"","email":"","org":"","telNumber":"",
         "mailAddress":"","mailSubject":"","smsNumber":"","smsBody":"",
         "latitude":"","longitude":"","barcodeFormat":"CODE_128",
         "barcodeInput":"","batchMode":true,"fgChoice":"BLACK",
         "ecChoice":"Q","centerIcon":true}
    """.trimIndent()

    @Test
    fun oldDraftKeepsItsFieldsAndDefaultsTheNewOnes() {
        val draft = CreateDraft.fromJson(oldDraftJson)
        assertTrue(draft != null)
        draft!!
        assertEquals("WIFI", draft.type)
        assertEquals("HomeNet", draft.ssid)
        assertEquals("pw123456", draft.wifiPassword)
        assertTrue(draft.batchMode)
        assertEquals("BLACK", draft.fgChoice)
        assertEquals("Q", draft.ecChoice)
        assertTrue(draft.centerIcon)
        // Fields the old shape predates fall back to defaults.
        assertEquals("", draft.contactAddress)
        assertEquals("", draft.contactUrl)
        assertEquals("", draft.contactNote)
        assertEquals("", draft.eventTitle)
        assertEquals("", draft.eventStart)
        assertEquals(1024, draft.saveSize)
    }

    // ---- 5. Old templates list ---------------------------------

    @Test
    fun oldTemplatesSurviveAndBrokenOnesDropOut() {
        val text = """
            [{"id":7,"name":"WiFi · HomeNet","draft":$oldDraftJson},
             {"id":8,"name":"壞條目","draft":"not-an-object"}]
        """.trimIndent()
        val templates = CreateTemplates.listFromJson(text)
        assertEquals(1, templates.size)
        assertEquals(7L, templates[0].id)
        assertEquals("HomeNet", templates[0].draft.ssid)
        assertEquals(1024, templates[0].draft.saveSize)
    }

    // ---- 6. Old settings snapshots ------------------------------

    private fun settingsJson(extra: String) = JSONObject(
        """
        {"theme":"PINK","vibrateOnScan":false,"soundOnScan":false,
         "invertScan":false,"autoCopyOnScan":true,"autoOpenUrlOnScan":true,
         "continuousAutoSave":false,"viewfinderSize":"LARGE",
         "autoTorchOnLowLight":true,"defaultEcLevel":"H"$extra}
        """.trimIndent()
    )

    @Test
    fun snapshotMissingBothNewKeysFallsBackToTheirDefaults() {
        // v1.0.16-era shape: no keepScreenOnScan, no powerSaveScan.
        val snapshot = SettingsSnapshot.fromJson(settingsJson(""))
        assertTrue(snapshot != null)
        snapshot!!
        assertEquals("PINK", snapshot.theme)
        assertEquals("LARGE", snapshot.viewfinderSize)
        assertEquals("H", snapshot.defaultEcLevel)
        assertFalse(snapshot.vibrateOnScan)
        assertTrue(snapshot.autoTorchOnLowLight)
        assertTrue(snapshot.keepScreenOnScan)
        assertFalse(snapshot.powerSaveScan)
    }

    // ---- 7. SharedPreferences key set ---------------------------

    @Test
    fun preferenceKeysAreExactlyTheHistoricalSet() {
        // Every key an old install may hold data under. A rename
        // here means upgraded users silently lose that setting.
        assertEquals(
            setOf(
                "theme", "vibrate_on_scan", "sound_on_scan",
                "invert_scan", "auto_copy_on_scan",
                "auto_open_url_on_scan", "continuous_auto_save",
                "default_ec_level", "viewfinder_size",
                "auto_torch_on_low_light", "keep_screen_on_scan",
                "power_save_scan", "create_draft_json",
                "create_templates_json", "permissions_intro_done",
                "permissions_declined", "recent_create_types",
                "scan_continuous", "scan_front_camera",
                "language",
                "start_destination", "appearance_mode",
                "continuous_dedupe_once",
                "auto_open_payment_code",
                // v1.0.266: new key for the interface-style switch
                // (Latest M3E / Classic UI). Old installs simply
                // lack it and fall back to Latest M3E.
                "ui_style"
            ),
            SettingsStore.KNOWN_KEYS
        )
    }

    @Test
    fun snapshotMissingOnlyPowerSaveKeepsKeepScreenValue() {
        // v1.0.18–v1.0.37 shape: keepScreenOnScan present and off.
        val snapshot = SettingsSnapshot.fromJson(
            settingsJson(",\"keepScreenOnScan\":false")
        )
        assertTrue(snapshot != null)
        snapshot!!
        assertFalse(snapshot.keepScreenOnScan)
        assertFalse(snapshot.powerSaveScan)
    }
}
