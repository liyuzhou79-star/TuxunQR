package com.tuxunqr.android

import com.tuxunqr.android.data.CreateDraft
import com.tuxunqr.android.data.CreateTemplate
import com.tuxunqr.android.data.FullBackup
import com.tuxunqr.android.data.HistoryBackup
import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.HistoryExport
import com.tuxunqr.android.data.SettingsSnapshot
import com.tuxunqr.android.qr.FormatNames
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * v1.0.162 export interoperability: the exported files as external
 * tools see them. CSV is verified with an independent RFC 4180
 * parser written for this test (not the app's own code), the UTF-8
 * BOM Excel needs is pinned, formula-leading cells are pinned to
 * their guarded shape, the backup JSON structure is pinned, and a
 * one-byte corruption sweep over real backup documents must never
 * throw — structural damage fails loudly, a flipped content byte
 * is the measured (undetectable, JSON-has-no-checksum) exception.
 */
class ExportInteropTest {

    // ---------- an independent RFC 4180 reader ----------

    /** Parses CSV text: quoted fields, doubled quotes, commas and
     *  newlines inside quotes, LF or CRLF record separators. */
    private fun parseCsv(text: String): List<List<String>> {
        val body = text.removePrefix("\uFEFF")
        val records = mutableListOf<List<String>>()
        var record = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0
        fun endRecord() {
            record.add(field.toString()); field.clear()
            records.add(record); record = mutableListOf()
        }
        while (i < body.length) {
            val c = body[i]
            when {
                inQuotes && c == '"' && i + 1 < body.length && body[i + 1] == '"' -> {
                    field.append('"'); i += 2
                }
                inQuotes && c == '"' -> { inQuotes = false; i++ }
                inQuotes -> { field.append(c); i++ }
                c == '"' -> { inQuotes = true; i++ }
                c == ',' -> { record.add(field.toString()); field.clear(); i++ }
                c == '\r' && i + 1 < body.length && body[i + 1] == '\n' -> { endRecord(); i += 2 }
                c == '\n' -> { endRecord(); i++ }
                else -> { field.append(c); i++ }
            }
        }
        if (field.isNotEmpty() || record.isNotEmpty()) endRecord()
        return records
    }

    private fun row(
        content: String,
        note: String = "",
        format: String? = "QR_CODE",
        ts: Long = 1700000000000L,
        fav: Boolean = false
    ) = HistoryExport.ExportRow(HistoryEntry.KIND_SCAN, format, content, ts, fav, note)

    private fun timeText(ts: Long): String =
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(ts))

    // ---------- BOM ----------

    @Test
    fun csvCarriesUtf8BomAndTxtDeliberatelyDoesNot() {
        val rows = listOf(row("中文內容"))
        val csv = HistoryExport.formatCsvRows(rows)
        assertEquals('\uFEFF', csv[0])
        val bytes = csv.toByteArray(Charsets.UTF_8)
        assertEquals(0xEF.toByte(), bytes[0])
        assertEquals(0xBB.toByte(), bytes[1])
        assertEquals(0xBF.toByte(), bytes[2])
        val txt = HistoryExport.formatTxtRows(rows, HistoryExport.txtHeader(1))
        assertFalse(txt.startsWith("\uFEFF"))
    }

    // ---------- RFC 4180 round trip ----------

    @Test
    fun csvRoundTripsNastyContentThroughAnRfc4180Reader() {
        val rows = listOf(
            row("含,逗號\"引號\"\n換行"),
            row("  前後空格  ", note = "備註,一行"),
            row("多行\r\n第二行", format = "EAN_13", fav = true),
            row("繁體內容與 English 123"),
            row("結尾引號\"")
        )
        val records = parseCsv(HistoryExport.formatCsvRows(rows))
        assertEquals(listOf("類型", "格式", "內容", "時間", "收藏", "備註"), records[0])
        assertEquals(rows.size + 1, records.size)
        rows.forEachIndexed { idx, r ->
            val rec = records[idx + 1]
            assertEquals(6, rec.size)
            assertEquals("掃描", rec[0])
            assertEquals(FormatNames.displayName(r.format), rec[1])
            assertEquals(r.content, rec[2])
            assertEquals(timeText(r.timestamp), rec[3])
            assertEquals(if (r.favorite) "是" else "否", rec[4])
            assertEquals(r.note, rec[5])
        }
    }

    @Test
    fun csvWithoutNotesKeepsFiveColumns() {
        val records = parseCsv(HistoryExport.formatCsvRows(listOf(row("abc"))))
        assertEquals(listOf("類型", "格式", "內容", "時間", "收藏"), records[0])
        assertEquals(5, records[1].size)
    }

    // ---------- formula guard ----------

    @Test
    fun formulaLeadingCellsAreGuardedSafeCellsUntouched() {
        val dangerous = listOf("=2+5", "  =SUM(A1:A2)", "+886912345678", "-2+3", "@SUM(A1)", "\t=1+1")
        for (content in dangerous) {
            val records = parseCsv(HistoryExport.formatCsvRows(listOf(row(content))))
            assertEquals("'$content", records[1][2])
        }
        // A formula-leading NOTE is guarded too.
        val noted = parseCsv(HistoryExport.formatCsvRows(listOf(row("safe", note = "=備註公式"))))
        assertEquals("'=備註公式", noted[1][5])
        val safe = listOf("x=1", "https://a.com/?a=b", "WIFI:T:WPA;S:x;;", "中文=值", "")
        for (content in safe) {
            val records = parseCsv(HistoryExport.formatCsvRows(listOf(row(content))))
            assertEquals(content, records[1][2])
        }
    }

    // ---------- backup JSON structure ----------

    private val entries = listOf(
        HistoryEntry(2, HistoryEntry.KIND_SCAN, "hello", "QR_CODE", 2000, true),
        HistoryEntry(1, HistoryEntry.KIND_CREATE, "世界", null, 1000, false)
    )

    @Test
    fun backupJsonStructureIsStable() {
        val root = JSONObject(HistoryBackup.toBackupJson(entries, 4242))
        assertEquals("tuxunqr", root.getString("app"))
        assertEquals("history-backup", root.getString("kind"))
        assertEquals(1, root.getInt("version"))
        assertEquals(4242L, root.getLong("exportedAt"))
        val arr = root.getJSONArray("entries")
        assertEquals(2, arr.length())
        val first = arr.getJSONObject(0)
        for (key in listOf("id", "kind", "content", "format", "timestamp", "favorite")) {
            assertTrue("entry key $key", first.has(key))
        }
        // And it round-trips through the app's own reader.
        val parsed = HistoryBackup.parseBackup(root.toString())
        assertTrue(parsed is HistoryBackup.ParseResult.Ok)
        assertEquals(entries, (parsed as HistoryBackup.ParseResult.Ok).entries)
    }

    @Test
    fun fullBackupV2StructureIsStableAndV1StillReads() {
        val settings = SettingsSnapshot(
            theme = "PINK", vibrateOnScan = false, soundOnScan = true,
            invertScan = false, autoCopyOnScan = true, autoOpenUrlOnScan = false,
            continuousAutoSave = true, viewfinderSize = "LARGE",
            autoTorchOnLowLight = true, defaultEcLevel = "Q"
        )
        val templates = listOf(CreateTemplate(11, "T", CreateDraft(type = "TEXT", text = "x")))
        val root = JSONObject(FullBackup.toBackupJson(entries, settings, templates, 7))
        assertEquals("full-backup", root.getString("kind"))
        assertEquals(2, root.getInt("version"))
        assertTrue(root.has("entries") && root.has("settings") && root.has("templates"))
        // A v1 history-only document still restores through FullBackup.
        val v1 = HistoryBackup.toBackupJson(entries, 1000)
        val parsed = FullBackup.parseBackup(v1)
        assertTrue(parsed is FullBackup.ParseResult.Ok)
        parsed as FullBackup.ParseResult.Ok
        assertEquals(entries, parsed.entries)
        assertEquals(null, parsed.settings)
        assertEquals(null, parsed.templates)
    }

    // ---------- one-byte corruption ----------

    @Test
    fun oneByteCorruptionNeverThrowsAndStructuralDamageFailsLoudly() {
        val doc = HistoryBackup.toBackupJson(
            listOf(HistoryEntry(1, HistoryEntry.KIND_SCAN, "hello", "QR_CODE", 1000, false)), 5
        )
        // Sweep: replace every character in turn; parsing must
        // always produce a sealed result, never an exception.
        for (i in doc.indices) {
            val replacement = if (doc[i] == 'X') 'Y' else 'X'
            val mutated = doc.substring(0, i) + replacement + doc.substring(i + 1)
            try {
                HistoryBackup.parseBackup(mutated)
            } catch (e: Exception) {
                fail("parseBackup threw at index $i (${doc[i]}): $e")
            }
        }
        // Flipping a byte of the app tag is structural: loud Error.
        val tagAt = doc.indexOf("tuxunqr")
        val tagBroken = doc.substring(0, tagAt) + "X" + doc.substring(tagAt + 1)
        assertTrue(HistoryBackup.parseBackup(tagBroken) is HistoryBackup.ParseResult.Error)
        // Truncation is loud too.
        assertTrue(
            HistoryBackup.parseBackup(doc.substring(0, doc.length / 2))
                is HistoryBackup.ParseResult.Error
        )
        // Measured exception, pinned honestly: a flipped byte INSIDE
        // a content string keeps valid JSON, so the entry restores
        // with altered content — the format carries no checksum.
        val contentAt = doc.indexOf("hello")
        val contentBroken = doc.substring(0, contentAt) + "X" + doc.substring(contentAt + 1)
        val parsed = HistoryBackup.parseBackup(contentBroken)
        assertTrue(parsed is HistoryBackup.ParseResult.Ok)
        assertEquals("Xello", (parsed as HistoryBackup.ParseResult.Ok).entries.single().content)
    }

    @Test
    fun wrongTypedSettingsValueSkipsSettingsNotTheRestore() {
        // The sweep's catch, pinned directly: a boolean settings
        // key holding a STRING (one flipped byte: false -> Xalse
        // class of damage) must skip the settings block and still
        // restore the entries — never throw, never half-apply.
        val settings = SettingsSnapshot(
            theme = null, vibrateOnScan = true, soundOnScan = true,
            invertScan = false, autoCopyOnScan = false, autoOpenUrlOnScan = false,
            continuousAutoSave = false, viewfinderSize = "MEDIUM",
            autoTorchOnLowLight = false, defaultEcLevel = "M"
        )
        val doc = FullBackup.toBackupJson(entries, settings, emptyList(), 5)
        val broken = doc.replace("\"vibrateOnScan\":true", "\"vibrateOnScan\":\"yes\"")
        assertTrue(broken != doc)
        val parsed = FullBackup.parseBackup(broken)
        assertTrue(parsed is FullBackup.ParseResult.Ok)
        parsed as FullBackup.ParseResult.Ok
        assertEquals(entries, parsed.entries)
        assertEquals(null, parsed.settings)
    }

    @Test
    fun fullBackupOneByteCorruptionNeverThrows() {
        val settings = SettingsSnapshot(
            theme = null, vibrateOnScan = true, soundOnScan = true,
            invertScan = false, autoCopyOnScan = false, autoOpenUrlOnScan = false,
            continuousAutoSave = false, viewfinderSize = "MEDIUM",
            autoTorchOnLowLight = false, defaultEcLevel = "M"
        )
        val doc = FullBackup.toBackupJson(
            listOf(HistoryEntry(1, HistoryEntry.KIND_SCAN, "hi", "QR_CODE", 1000, false)),
            settings, emptyList(), 5
        )
        for (i in doc.indices) {
            val replacement = if (doc[i] == 'X') 'Y' else 'X'
            val mutated = doc.substring(0, i) + replacement + doc.substring(i + 1)
            try {
                FullBackup.parseBackup(mutated)
            } catch (e: Exception) {
                fail("FullBackup.parseBackup threw at index $i (${doc[i]}): $e")
            }
        }
    }
}
