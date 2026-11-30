package com.tuxunqr.android

import com.tuxunqr.android.data.CreateDraft
import com.tuxunqr.android.data.CreateTemplate
import com.tuxunqr.android.data.FullBackup
import com.tuxunqr.android.data.HistoryBackup
import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.SettingsSnapshot
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FullBackupTest {

    private val settings = SettingsSnapshot(
        theme = "PINK",
        vibrateOnScan = false,
        soundOnScan = true,
        invertScan = false,
        autoCopyOnScan = true,
        autoOpenUrlOnScan = false,
        continuousAutoSave = true,
        viewfinderSize = "LARGE",
        autoTorchOnLowLight = true,
        defaultEcLevel = "Q"
    )

    private val entries = listOf(
        HistoryEntry(2, HistoryEntry.KIND_SCAN, "https://example.com", "QR_CODE", 2000, true),
        HistoryEntry(1, HistoryEntry.KIND_CREATE, "hello", "QR_CODE", 1000, false)
    )

    private val templates = listOf(
        CreateTemplate(11, "WiFi · HomeNet", CreateDraft(type = "WIFI", ssid = "HomeNet")),
        CreateTemplate(12, "文字 · shop", CreateDraft(type = "TEXT", text = "shop"))
    )

    private fun ok(text: String): FullBackup.ParseResult.Ok =
        FullBackup.parseBackup(text) as FullBackup.ParseResult.Ok

    @Test
    fun v2RoundTripsEntriesSettingsAndTemplates() {
        val parsed = ok(FullBackup.toBackupJson(entries, settings, templates, 4242))
        assertEquals(entries, parsed.entries)
        assertEquals(0, parsed.skipped)
        assertEquals(settings, parsed.settings)
        assertEquals(templates, parsed.templates)
    }

    @Test
    fun v1HistoryBackupStillRestoresEntriesOnly() {
        val v1 = HistoryBackup.toBackupJson(entries, 1000)
        val parsed = ok(v1)
        assertEquals(entries, parsed.entries)
        assertNull(parsed.settings)
        assertNull(parsed.templates)
    }

    @Test
    fun foreignAndFutureFilesAreRefused() {
        assertTrue(
            FullBackup.parseBackup("""{"app":"other","kind":"full-backup"}""")
                is FullBackup.ParseResult.Error
        )
        assertTrue(
            FullBackup.parseBackup("""{"app":"tuxunqr","kind":"something"}""")
                is FullBackup.ParseResult.Error
        )
        val future = JSONObject(
            FullBackup.toBackupJson(entries, settings, templates, 1)
        ).put("version", 3).toString()
        val result = FullBackup.parseBackup(future)
        assertTrue(result is FullBackup.ParseResult.Error)
        assertTrue(
            (result as FullBackup.ParseResult.Error).message.contains("升級")
        )
        assertTrue(
            FullBackup.parseBackup("not json at all")
                is FullBackup.ParseResult.Error
        )
    }

    @Test
    fun brokenSettingsBlockSkipsSettingsOnly() {
        val root = JSONObject(
            FullBackup.toBackupJson(entries, settings, templates, 1)
        )
        // Drop one boolean: the whole settings block must be skipped,
        // while entries and templates still restore.
        root.getJSONObject("settings").remove("vibrateOnScan")
        val parsed = ok(root.toString())
        assertEquals(entries, parsed.entries)
        assertNull(parsed.settings)
        assertEquals(templates, parsed.templates)

        val badTheme = JSONObject(
            FullBackup.toBackupJson(entries, settings, templates, 1)
        )
        badTheme.getJSONObject("settings").put("theme", "RAINBOW")
        assertNull(ok(badTheme.toString()).settings)
    }

    @Test
    fun brokenTemplateRowsAreSkipped() {
        val root = JSONObject(
            FullBackup.toBackupJson(entries, settings, templates, 1)
        )
        root.getJSONArray("templates").put(JSONObject().put("name", "broken"))
        val parsed = ok(root.toString())
        assertEquals(templates, parsed.templates)
    }

    @Test
    fun mergeTemplatesDedupesAndCaps() {
        val existing = listOf(templates[0])
        val imported = listOf(
            templates[0], // same name + draft: duplicate
            templates[1], // new
            templates[1] // duplicate inside the import itself
        )
        val (merged, added) = FullBackup.mergeTemplates(existing, imported)
        assertEquals(listOf(templates[0], templates[1]), merged)
        assertEquals(1, added)

        val full = (1..20).map {
            CreateTemplate(it.toLong(), "T$it", CreateDraft(text = "t$it"))
        }
        val (capped, cappedAdded) = FullBackup.mergeTemplates(full, templates)
        assertEquals(20, capped.size)
        assertEquals(0, cappedAdded)
    }
}
