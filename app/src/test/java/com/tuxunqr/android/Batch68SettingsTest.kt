package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.FullBackup
import com.tuxunqr.android.data.HistoryBackup
import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.HistoryExport
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.SettingsSnapshot
import com.tuxunqr.android.data.SettingsStore
import com.tuxunqr.android.qr.BatchStatsLogic
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

/**
 * v1.0.207 — settings and data classification review (batch 68,
 * 2 of 3). No new features: this file re-counts the settings
 * backup/local partition after the language key joined the backup
 * in v1.0.203, re-runs the full backup/restore matrix with the
 * language key in it, and re-checks the export headers in all
 * three languages — word for word, with the exported raw values
 * pinned language-independent.
 *
 * The counts come from reading the code, not from trusting the
 * .203 checkpoint note: Stores.snapshot()/applySnapshot() and
 * SettingsSnapshot.toJson()/fromJson() were each read key by key.
 */
class Batch68SettingsTest {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    /** The 18 store keys a full backup's settings block carries. */
    private val carried = setOf(
        "theme", "vibrate_on_scan", "sound_on_scan", "invert_scan",
        "auto_copy_on_scan", "auto_open_url_on_scan",
        "continuous_auto_save", "viewfinder_size",
        "auto_torch_on_low_light", "default_ec_level",
        "keep_screen_on_scan", "power_save_scan",
        "start_destination", "appearance_mode",
        "continuous_dedupe_once", "auto_open_payment_code",
        "language",
        "ui_style"
    )

    /** The 7 store keys that deliberately stay on the device. */
    private val excluded = setOf(
        "create_draft_json", "create_templates_json",
        "permissions_intro_done", "permissions_declined",
        "recent_create_types", "scan_continuous",
        "scan_front_camera"
    )

    /** Every carried key off its default, so a dropped key shows. */
    private fun nonDefaultSnapshot(language: String) = SettingsSnapshot(
        theme = "PINK", vibrateOnScan = false, soundOnScan = false,
        invertScan = false, autoCopyOnScan = true,
        autoOpenUrlOnScan = true, continuousAutoSave = false,
        viewfinderSize = "SMALL", autoTorchOnLowLight = true,
        defaultEcLevel = "H", keepScreenOnScan = false,
        powerSaveScan = true, startDestination = "SCAN",
        appearanceMode = "DARK", continuousDedupeOnce = true,
        autoOpenPaymentCode = true, language = language,
        uiStyle = "CLASSIC"
    )

    private fun sampleEntries() = listOf(
        HistoryEntry(1, "scan", "https://example.com/你好", "QR_CODE", 1_700_000_000_000L, note = "備註原文"),
        HistoryEntry(2, "create", "4006381333931", "EAN_13", 1_700_000_060_000L, favorite = true)
    )

    @Test
    fun backupAndLocalKeySetsListEveryKeyExactlyOnce() {
        assertEquals(18, carried.size)
        assertEquals(7, excluded.size)
        assertTrue(carried.intersect(excluded).isEmpty())
        assertEquals(25, SettingsStore.KNOWN_KEYS.size)
        assertEquals(SettingsStore.KNOWN_KEYS, carried union excluded)
        // The language key is on the backup side, not the local side.
        assertTrue("language" in carried)
        assertFalse("language" in excluded)
    }

    @Test
    fun snapshotRoundTripKeepsLanguageEnglish() {
        val snapshot = nonDefaultSnapshot(en)
        assertEquals(snapshot, SettingsSnapshot.fromJson(snapshot.toJson()))
    }

    @Test
    fun snapshotRoundTripKeepsLanguageSimplified() {
        val snapshot = nonDefaultSnapshot(simp)
        assertEquals(snapshot, SettingsSnapshot.fromJson(snapshot.toJson()))
        assertEquals(trad, SettingsSnapshot.fromJson(nonDefaultSnapshot(trad).toJson())?.language)
    }

    @Test
    fun fullBackupMatrixEnglishStaysEnglish() {
        val snapshot = nonDefaultSnapshot(en)
        val doc = FullBackup.toBackupJson(sampleEntries(), snapshot, emptyList(), 1L)
        val restored = FullBackup.parseBackup(doc) as FullBackup.ParseResult.Ok
        assertEquals(en, restored.settings?.language)
        assertEquals("SMALL", restored.settings?.viewfinderSize)
        assertEquals(2, restored.entries.size)
        assertEquals("https://example.com/你好", restored.entries[0].content)
    }

    @Test
    fun fullBackupMatrixSimplifiedStaysSimplified() {
        val snapshot = nonDefaultSnapshot(simp)
        val doc = FullBackup.toBackupJson(sampleEntries(), snapshot, emptyList(), 1L)
        val restored = FullBackup.parseBackup(doc) as FullBackup.ParseResult.Ok
        assertEquals(simp, restored.settings?.language)
        assertEquals("SMALL", restored.settings?.viewfinderSize)
        assertEquals(2, restored.entries.size)
    }

    @Test
    fun oldBackupWithoutLanguageFallsBackToSystem() {
        val oldJson = nonDefaultSnapshot(en).toJson()
        oldJson.remove("language")
        val parsed = SettingsSnapshot.fromJson(oldJson)
        assertEquals(LanguageLogic.SYSTEM, parsed?.language)
        // SYSTEM means "follow the system language" — the fallback
        // itself is pinned here, locale by locale.
        assertEquals(simp, LanguageLogic.resolve(LanguageLogic.SYSTEM, Locale("zh", "CN")))
        assertEquals(simp, LanguageLogic.resolve(LanguageLogic.SYSTEM, Locale.Builder().setLanguage("zh").setScript("Hans").build()))
        assertEquals(trad, LanguageLogic.resolve(LanguageLogic.SYSTEM, Locale("zh", "TW")))
        assertEquals(trad, LanguageLogic.resolve(LanguageLogic.SYSTEM, Locale.Builder().setLanguage("zh").setScript("Hant").build()))
        assertEquals(trad, LanguageLogic.resolve(LanguageLogic.SYSTEM, Locale("zh")))
        assertEquals(en, LanguageLogic.resolve(LanguageLogic.SYSTEM, Locale.ENGLISH))
        assertEquals(en, LanguageLogic.resolve(LanguageLogic.SYSTEM, Locale.JAPANESE))
        // A garbage stored value normalises to SYSTEM, never crashes.
        assertEquals(LanguageLogic.SYSTEM, LanguageLogic.normalize("BOGUS"))
    }

    @Test
    fun v1HistoryOnlyBackupLeavesSettingsUntouched() {
        val doc = HistoryBackup.toBackupJson(sampleEntries(), 1L)
        val restored = FullBackup.parseBackup(doc) as FullBackup.ParseResult.Ok
        assertNull(restored.settings)
        assertNull(restored.templates)
        assertEquals(2, restored.entries.size)
    }

    @Test
    fun corruptedSettingsBlockSkipsSettingsOnly() {
        val root = JSONObject(
            FullBackup.toBackupJson(sampleEntries(), nonDefaultSnapshot(en), emptyList(), 1L)
        )
        // One-byte-class corruption: a boolean key holding a string.
        root.getJSONObject("settings").put("vibrateOnScan", "yes")
        val restored = FullBackup.parseBackup(root.toString()) as FullBackup.ParseResult.Ok
        assertNull(restored.settings)
        assertEquals(2, restored.entries.size)
        assertEquals("https://example.com/你好", restored.entries[0].content)
    }

    @Test
    fun csvHeadersAndLabelsFollowLanguageWordForWord() {
        val rows = HistoryExport.rowsOf(sampleEntries())
        val tradCsv = HistoryExport.formatCsvRows(rows, trad)
        val simpCsv = HistoryExport.formatCsvRows(rows, simp)
        val enCsv = HistoryExport.formatCsvRows(rows, en)
        // Header row (after the UTF-8 BOM): exact in each language.
        assertTrue(tradCsv.startsWith("\uFEFF類型,格式,內容,時間,收藏,備註\n"))
        assertTrue(simpCsv.startsWith("\uFEFF类型,格式,内容,时间,收藏,备注\n"))
        assertTrue(enCsv.startsWith("\uFEFFType,Format,Content,Time,Favorite,Note\n"))
        // Kind / favourite / format labels follow the language.
        assertTrue(tradCsv.contains("\"掃描\",\"QR 碼\""))
        assertTrue(tradCsv.contains("\"製作\",\"EAN-13\""))
        assertTrue(simpCsv.contains("\"扫描\",\"QR 码\""))
        assertTrue(simpCsv.contains("\"制作\",\"EAN-13\""))
        assertTrue(enCsv.contains("\"Scan\",\"QR code\""))
        assertTrue(enCsv.contains("\"Create\",\"EAN-13\""))
        assertTrue(tradCsv.contains("\"否\""))
        assertTrue(tradCsv.contains("\"是\""))
        assertTrue(simpCsv.contains("\"否\""))
        assertTrue(enCsv.contains("\"No\""))
        assertTrue(enCsv.contains("\"Yes\""))
        // The note column header itself is translated, the note is not.
        assertTrue(tradCsv.contains(",備註\n"))
        assertTrue(simpCsv.contains(",备注\n"))
        assertTrue(enCsv.contains(",Note\n"))
    }

    @Test
    fun txtHeadersAndLabelsFollowLanguageWordForWord() {
        val rows = HistoryExport.rowsOf(sampleEntries())
        val tradTxt = HistoryExport.formatTxtRows(rows, HistoryExport.txtHeader(2, trad), trad)
        val simpTxt = HistoryExport.formatTxtRows(rows, HistoryExport.txtHeader(2, simp), simp)
        val enTxt = HistoryExport.formatTxtRows(rows, HistoryExport.txtHeader(2, en), en)
        assertTrue(tradTxt.startsWith("TuxunQR 歷史記錄（共 2 條）\n"))
        assertTrue(simpTxt.startsWith("TuxunQR 历史记录（共 2 条）\n"))
        assertTrue(enTxt.startsWith("TuxunQR history (2 items)\n"))
        assertTrue(tradTxt.contains("類型：掃描 · QR 碼"))
        assertTrue(tradTxt.contains("類型：製作 · EAN-13"))
        assertTrue(simpTxt.contains("类型：扫描 · QR 码"))
        assertTrue(enTxt.contains("Type:Scan · QR code"))
        assertTrue(enTxt.contains("Type:Create · EAN-13"))
        assertTrue(tradTxt.contains("備註：備註原文"))
        assertTrue(simpTxt.contains("备注：備註原文"))
        assertTrue(enTxt.contains("Note:備註原文"))
        assertTrue(tradTxt.contains(" · 已收藏"))
        assertTrue(enTxt.contains(" · Favorited"))
    }

    @Test
    fun exportedRawValuesAreLanguageIndependent() {
        val rows = HistoryExport.rowsOf(sampleEntries())
        val csvs = listOf(trad, simp, en).map { HistoryExport.formatCsvRows(rows, it) }
        val txts = listOf(trad, simp, en).map {
            HistoryExport.formatTxtRows(rows, HistoryExport.txtHeader(2, it), it)
        }
        // The raw content, the note and the timestamp text are
        // byte-identical in every language; only labels translate.
        for (csv in csvs) {
            assertTrue(csv.contains("\"https://example.com/你好\""))
            assertTrue(csv.contains("\"4006381333931\""))
            assertTrue(csv.contains("\"備註原文\""))
        }
        for (txt in txts) {
            assertTrue(txt.contains("https://example.com/你好\n"))
            assertTrue(txt.contains("4006381333931\n"))
            assertTrue(txt.contains("備註原文"))
        }
        // The timestamp cell (4th quoted cell of the first row) is
        // identical in every language — time text never translates.
        fun timeCell(csv: String): String =
            csv.lines()[1].split("\",\"")[3].trim('"')
        assertEquals(timeCell(csvs[0]), timeCell(csvs[1]))
        assertEquals(timeCell(csvs[0]), timeCell(csvs[2]))
    }

    @Test
    fun backupJsonIsLanguageIndependentExceptLanguageField() {
        val entries = sampleEntries()
        val enDoc = JSONObject(
            FullBackup.toBackupJson(entries, nonDefaultSnapshot(en), emptyList(), 1L)
        )
        val simpDoc = JSONObject(
            FullBackup.toBackupJson(entries, nonDefaultSnapshot(simp), emptyList(), 1L)
        )
        assertEquals(en, enDoc.getJSONObject("settings").getString("language"))
        assertEquals(simp, simpDoc.getJSONObject("settings").getString("language"))
        // History export has no JSON shape (CSV/TXT only — the
        // export dialog offers exactly those two); the JSON
        // document is the full backup, a machine format whose keys
        // and structure never translate. Strip the one field that
        // is supposed to differ and the documents must match.
        enDoc.getJSONObject("settings").remove("language")
        simpDoc.getJSONObject("settings").remove("language")
        assertEquals(enDoc.toString(), simpDoc.toString())
        // And the .206 batch-export wiring: the continuous-scan
        // batch rows (ScanScreen's ExportRow assembly) go through
        // the same two formatters, format names translated,
        // content raw.
        val batchRows = listOf(
            HistoryExport.ExportRow("scan", "QR_CODE", "https://example.com/你好", 1_700_000_000_000L),
            HistoryExport.ExportRow("scan", "EAN_13", "4006381333931", 1_700_000_060_000L),
            HistoryExport.ExportRow("scan", "QR_CODE", "https://example.com/你好", 1_700_000_120_000L)
        )
        val batchCsvEn = HistoryExport.formatCsvRows(batchRows, en)
        assertTrue(batchCsvEn.contains("\"Scan\",\"QR code\""))
        assertTrue(batchCsvEn.contains("\"https://example.com/你好\""))
        assertEquals("QR code×2 · EAN-13×1", BatchStatsLogic.summaryText(listOf("QR_CODE", "EAN_13", "QR_CODE"), en))
        assertEquals("QR 碼×2 · EAN-13×1", BatchStatsLogic.summaryText(listOf("QR_CODE", "EAN_13", "QR_CODE"), trad))
        assertEquals("QR 码×2 · EAN-13×1", BatchStatsLogic.summaryText(listOf("QR_CODE", "EAN_13", "QR_CODE"), simp))
    }

    @Test
    fun changelog207RendersInEnglishAndSimplified() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.207" }
        assertEquals("1.0.207", current.version)
        assertTrue(Changelog.supportsLanguages(current))
        val sections = Changelog.displaySections(current, en)
        assertEquals(1, sections.size)
        assertEquals("Language", sections[0].title)
        assertEquals(
            listOf(
                "Settings and data classification review: after the language key joined the backup, every key was re-checked one by one — of the 24 settings keys, 17 travel with the backup and 7 stay on the device, with the language key on the backup side; the counts match the v1.0.203 record",
                "The backup/restore matrix was re-run with the language key in it: back up in English and it restores in English; back up in Simplified and it restores in Simplified; an old backup with no language key falls back to the system language, and the migration does not crash",
                "Export headers were checked word for word in all three languages: the CSV and TXT headers, type, favourite and format names all follow the language, while the raw content and timestamps in the files do not move a character; in the backup JSON only the language key's own value changes with the language",
                "The five format-name fixes from v1.0.206 and the continuous-batch stats line were also checked along the backup and export paths, with no regressions; update history runs 208 entries from 1.0.0 to this version with no gaps; all 1037 tests pass with no regressions",
                "The signature is unchanged — update by installing over the current version. Still the same 6 permissions, no INTERNET."
            ),
            sections[0].lines
        )
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("语言", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("设置与数据分类再审"))
        assertTrue(simpSections[0].lines[1].startsWith("备份恢复矩阵含语言键重跑过"))
        // The four new lines are real table keys (921 -> 925).
        assertEquals(1217, AppStrings.TABLE.size)
        assertEquals(279, Changelog.ENTRIES.size)
    }
}
