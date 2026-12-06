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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Backup / restore / export re-audit (v1.0.192): the gaps the
 * standing suites did not cover — a settings fixture that leaves
 * six snapshot fields at their defaults (so a dropped field would
 * go unnoticed), post-v1.0.170 data (new formats, medical content)
 * in the backup matrix, an old backup whose settings block lacks
 * the newer keys, and CSV exports carrying the new format names
 * and medical content.
 */
class Batch63BackupExportTest {

    // ---------- settings: all eighteen non-default ----------

    private val allNonDefaultSettings = SettingsSnapshot(
        theme = "PINK",
        vibrateOnScan = false,
        soundOnScan = true,
        invertScan = true,
        autoCopyOnScan = true,
        autoOpenUrlOnScan = true,
        continuousAutoSave = true,
        viewfinderSize = "LARGE",
        autoTorchOnLowLight = true,
        defaultEcLevel = "Q",
        keepScreenOnScan = false,
        powerSaveScan = true,
        startDestination = "SCAN",
        appearanceMode = "DARK",
        continuousDedupeOnce = true,
        autoOpenPaymentCode = true,
        language = "ENGLISH",
        // Added in v1.0.293: uiStyle is the eighteenth snapshot
        // field and the last one the fixture left at its default
        // (EXPRESSIVE) — a dropped uiStyle would have gone
        // unnoticed, the same blind spot v1.0.192 closed for the
        // other six newer keys.
        uiStyle = "CLASSIC"
    )

    private val templates = listOf(
        CreateTemplate(
            11, "WiFi · HomeNet",
            CreateDraft(type = "WIFI", ssid = "HomeNet", wifiHidden = true)
        ),
        CreateTemplate(
            12, "郵件 · 帶正文",
            CreateDraft(type = "EMAIL", mailBody = "正文在這裡")
        )
    )

    /** Post-v1.0.170 data: new formats, medical content, every flag. */
    private val entries = listOf(
        HistoryEntry(9, HistoryEntry.KIND_SCAN, "01095211015300011725123110ABC123", "DATA_MATRIX", 9000, true, "器械 UDI", true),
        HistoryEntry(8, HistoryEntry.KIND_SCAN, "81012345678901234567", "CODE_128", 8000, false, "藥品追溯碼", false),
        HistoryEntry(7, HistoryEntry.KIND_SCAN, "01123456789012", "DATA_BAR", 7000, false),
        HistoryEntry(6, HistoryEntry.KIND_SCAN, "(01)12345678901231", "DATA_BAR_EXPANDED", 6000, true),
        HistoryEntry(5, HistoryEntry.KIND_SCAN, "MICRO", "MICRO_QR_CODE", 5000, false),
        HistoryEntry(4, HistoryEntry.KIND_SCAN, "RMQR", "RMQR_CODE", 4000, false),
        HistoryEntry(3, HistoryEntry.KIND_SCAN, "MAXI", "MAXICODE", 3000, false),
        HistoryEntry(2, HistoryEntry.KIND_SCAN, "https://login.weixin.qq.com/l/abc123", "QR_CODE", 2000, false),
        HistoryEntry(1, HistoryEntry.KIND_SCAN, "TXE1AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA", "QR_CODE", 1000, true, "", true)
    )

    private fun ok(text: String): FullBackup.ParseResult.Ok =
        FullBackup.parseBackup(text) as FullBackup.ParseResult.Ok

    @Test
    fun allEighteenSettingsRoundTripNonDefault() {
        val parsed = ok(
            FullBackup.toBackupJson(entries, allNonDefaultSettings, templates, 4242)
        )
        assertEquals(allNonDefaultSettings, parsed.settings)
        assertEquals(0, parsed.skipped)
    }

    @Test
    fun fullBackupMatrixWithPost170Data() {
        val parsed = ok(
            FullBackup.toBackupJson(entries, allNonDefaultSettings, templates, 4242)
        )
        assertEquals(entries, parsed.entries)
        assertEquals(0, parsed.skipped)
        assertEquals(allNonDefaultSettings, parsed.settings)
        assertEquals(templates, parsed.templates)
    }

    @Test
    fun v1HistoryBackupStillRestoresPost170Entries() {
        val parsed = ok(HistoryBackup.toBackupJson(entries, 1000))
        assertEquals(entries, parsed.entries)
        assertEquals(0, parsed.skipped)
        assertNull(parsed.settings)
        assertNull(parsed.templates)
    }

    @Test
    fun oldBackupMissingNewerSettingsKeysRestoresWithDefaults() {
        val root = JSONObject(
            FullBackup.toBackupJson(entries, allNonDefaultSettings, templates, 1)
        )
        // Simulate a backup written before v1.0.18/.38/.65/.67/.75/.105:
        // the six newer settings keys are simply absent.
        val settings = root.getJSONObject("settings")
        for (key in listOf(
            "keepScreenOnScan", "powerSaveScan", "startDestination",
            "appearanceMode", "continuousDedupeOnce", "autoOpenPaymentCode"
        )) {
            settings.remove(key)
        }
        val parsed = ok(root.toString())
        assertEquals(entries, parsed.entries)
        assertEquals(templates, parsed.templates)
        val expected = allNonDefaultSettings.copy(
            keepScreenOnScan = true,
            powerSaveScan = false,
            startDestination = "HOME",
            appearanceMode = "SYSTEM",
            continuousDedupeOnce = false,
            autoOpenPaymentCode = false
        )
        assertEquals(expected, parsed.settings)
    }

    // ---------- CSV exports: new formats + medical content ----------

    /** Independent RFC 4180 reader (same shape as ExportInteropTest). */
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

    private fun row(content: String, format: String?, note: String = "") =
        HistoryExport.ExportRow(HistoryEntry.KIND_SCAN, format, content, 1700000000000L, false, note)

    @Test
    fun csvExportsNewFormatNamesAndMedicalContent() {
        val rows = listOf(
            row("01123456789012", "DATA_BAR"),
            row("(01)12345678901231", "DATA_BAR_EXPANDED"),
            row("01123456789012", "DATA_BAR_LIMITED"),
            row("MICRO", "MICRO_QR_CODE"),
            row("RMQR", "RMQR_CODE"),
            row("MAXI", "MAXICODE"),
            row("01095211015300011725123110ABC123", "DATA_MATRIX", "器械 UDI"),
            row("81012345678901234567", "CODE_128", "藥品追溯碼")
        )
        val records = parseCsv(HistoryExport.formatCsvRows(rows))
        assertEquals(rows.size + 1, records.size)
        rows.forEachIndexed { idx, r ->
            val rec = records[idx + 1]
            assertEquals(FormatNames.displayName(r.format), rec[1])
            assertEquals(r.content, rec[2])
            assertEquals(r.note, rec[5])
        }
        assertEquals("GS1 DataBar", records[1][1])
        assertEquals("GS1 DataBar 擴展", records[2][1])
        assertEquals("GS1 DataBar 有限", records[3][1])
        assertEquals("Micro QR 碼", records[4][1])
        assertEquals("rMQR 碼", records[5][1])
        assertEquals("MaxiCode", records[6][1])
    }

    @Test
    fun txtExportKeepsRawContentForNewFormats() {
        val rows = listOf(
            row("01123456789012", "DATA_BAR"),
            row("81012345678901234567", "CODE_128")
        )
        val txt = HistoryExport.formatTxtRows(rows, HistoryExport.txtHeader(2))
        assertTrue(txt.contains("01123456789012"))
        assertTrue(txt.contains("81012345678901234567"))
        assertTrue(txt.contains("GS1 DataBar"))
    }
}
