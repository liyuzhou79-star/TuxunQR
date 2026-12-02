package com.tuxunqr.android

import com.tuxunqr.android.data.FullBackup
import com.tuxunqr.android.data.HistoryBackup
import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.HistoryExport
import com.tuxunqr.android.data.HistoryLogic
import com.tuxunqr.android.qr.ResultCardLogic
import com.tuxunqr.android.qr.ScanContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.52: notes flow into search, export, backups and the result
 * card — and every one of those outputs stays byte-identical to
 * the pre-note shape when no note is involved.
 */
class NoteSearchExportTest {

    private fun entry(
        id: Long,
        content: String,
        note: String = "",
        kind: String = HistoryEntry.KIND_SCAN
    ) = HistoryEntry(id, kind, content, "QR_CODE", id * 1000L, note = note)

    // ---------- Search matches notes ----------

    @Test
    fun queryMatchesNoteOnly() {
        val entries = listOf(
            entry(2L, "https://a.com", note = "公司門口的 WiFi"),
            entry(1L, "https://b.com")
        )
        val hits = HistoryLogic.filter(
            entries, HistoryLogic.Mode.ALL, null, "公司門口"
        )
        assertEquals(listOf(2L), hits.map { it.id })
    }

    @Test
    fun queryMatchingNoteIsCaseInsensitiveAndStacksWithMode() {
        val entries = listOf(
            entry(3L, "x", note = "Home WiFi", kind = HistoryEntry.KIND_CREATE),
            entry(2L, "y", note = "home wifi"),
            entry(1L, "home wifi")
        )
        val all = HistoryLogic.filter(entries, HistoryLogic.Mode.ALL, null, "HOME WIFI")
        assertEquals(listOf(3L, 2L, 1L), all.map { it.id })
        val createsOnly = HistoryLogic.filter(
            entries, HistoryLogic.Mode.CREATES, null, "home wifi"
        )
        assertEquals(listOf(3L), createsOnly.map { it.id })
        val none = HistoryLogic.filter(entries, HistoryLogic.Mode.ALL, null, "不存在的詞")
        assertTrue(none.isEmpty())
    }

    // ---------- Export: old shape without notes ----------

    @Test
    fun notelessExportKeepsTheOldShape() {
        val entries = listOf(entry(2L, "https://a.com"), entry(1L, "plain"))
        val csv = HistoryExport.formatCsv(entries)
        assertTrue(csv.startsWith("\uFEFF類型,格式,內容,時間,收藏\n"))
        assertFalse(csv.contains("備註"))
        val txt = HistoryExport.formatTxt(entries)
        assertFalse(txt.contains("備註"))
    }

    // ---------- Export: notes appear when present ----------

    @Test
    fun csvGainsNoteColumnOnlyWhenSomeRowHasOne() {
        val entries = listOf(
            entry(2L, "https://a.com", note = "公司門口"),
            entry(1L, "plain")
        )
        val csv = HistoryExport.formatCsv(entries)
        val lines = csv.trimEnd('\n').split('\n')
        assertEquals("\uFEFF類型,格式,內容,時間,收藏,備註", lines[0])
        assertTrue(lines[1].endsWith(",\"公司門口\""))
        assertTrue(lines[2].endsWith(",\"\""))
    }

    @Test
    fun txtAddsNoteLineUnderItsContent() {
        val entries = listOf(
            entry(2L, "https://a.com", note = "公司門口"),
            entry(1L, "plain")
        )
        val txt = HistoryExport.formatTxt(entries)
        assertTrue(txt.contains("https://a.com\n備註：公司門口\n"))
        assertEquals(1, txt.split("備註：").size - 1)
    }

    // ---------- Backups carry notes ----------

    @Test
    fun historyBackupRoundTripsNotes() {
        val entries = listOf(
            entry(2L, "https://a.com", note = "公司門口"),
            entry(1L, "plain")
        )
        val json = HistoryBackup.toBackupJson(entries, 5000L)
        val parsed = HistoryBackup.parseBackup(json)
        assertTrue(parsed is HistoryBackup.ParseResult.Ok)
        val ok = parsed as HistoryBackup.ParseResult.Ok
        assertEquals(entries, ok.entries)
        assertEquals("公司門口", ok.entries[0].note)
    }

    @Test
    fun fullBackupRoundTripsNotes() {
        val entries = listOf(entry(1L, "https://a.com", note = "備註在這裡"))
        val settings = com.tuxunqr.android.data.SettingsSnapshot(
            theme = "PURPLE", vibrateOnScan = true, soundOnScan = true,
            invertScan = true, autoCopyOnScan = false, autoOpenUrlOnScan = false,
            continuousAutoSave = true, viewfinderSize = "MEDIUM",
            autoTorchOnLowLight = false, defaultEcLevel = "M"
        )
        val json = FullBackup.toBackupJson(entries, settings, emptyList(), 6000L)
        val parsed = FullBackup.parseBackup(json)
        assertTrue(parsed is FullBackup.ParseResult.Ok)
        val ok = parsed as FullBackup.ParseResult.Ok
        assertEquals("備註在這裡", ok.entries.single().note)
    }

    @Test
    fun oldBackupWithoutNoteKeyParsesToEmptyNote() {
        val legacy = """
            {"app":"tuxunqr","kind":"history-backup","version":1,"exportedAt":1,
             "entries":[{"id":1,"kind":"scan","content":"x","format":"QR_CODE","timestamp":1000,"favorite":false}]}
        """.trimIndent()
        val parsed = HistoryBackup.parseBackup(legacy)
        assertTrue(parsed is HistoryBackup.ParseResult.Ok)
        val ok = parsed as HistoryBackup.ParseResult.Ok
        assertEquals("", ok.entries.single().note)
    }

    // ---------- Result card note row ----------

    @Test
    fun wifiCardAppendsNoteAsLastField() {
        val content = ScanContent.Wifi(
            raw = "WIFI:T:WPA;S:Home;P:secret;;",
            ssid = "Home", password = "secret", security = "WPA", hidden = false
        )
        val model = ResultCardLogic.build(
            content, "QR_CODE", 0L, entryNote = "公司門口"
        )
        assertEquals("備註" to "公司門口", model.fields.last())
        assertEquals(4, model.fields.size)
        assertEquals("WIFI:T:WPA;S:Home;P:secret;;", model.rawText)
    }

    @Test
    fun plainTextCardWithNoteKeepsBodyAndNoRawDuplicate() {
        val content = ScanContent.PlainText("hello world", "QR_CODE")
        val model = ResultCardLogic.build(
            content, "QR_CODE", 0L, entryNote = "一句備註"
        )
        assertEquals(listOf("備註" to "一句備註"), model.fields)
        assertEquals("hello world", model.body)
        assertNull(model.rawText)
    }

    @Test
    fun cardWithoutNoteIsUnchanged() {
        val content = ScanContent.PlainText("hello world", "QR_CODE")
        val withDefault = ResultCardLogic.build(content, "QR_CODE", 0L)
        val withBlank = ResultCardLogic.build(content, "QR_CODE", 0L, entryNote = "")
        assertEquals(withDefault, withBlank)
        assertTrue(withDefault.fields.isEmpty())
    }
}
