package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.CreateDraft
import com.tuxunqr.android.data.CreateTemplate
import com.tuxunqr.android.data.FullBackup
import com.tuxunqr.android.data.HistoryBackup
import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.HistoryExport
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.SettingsSnapshot
import com.tuxunqr.android.data.SettingsStore
import com.tuxunqr.android.data.tr
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.293 — M3E twenty-seventh version, backup / restore /
 * export deep re-check. Second version of the tenth M3E batch.
 *
 * Pins the one thing this version does: the backup, restore and
 * export faces are re-checked item by item — the full backup and
 * restore, the backup keys, CSV export, TXT export and the JSON
 * backup structure, the three export scopes with the exitBitmap
 * wiring, and the backup / restore / export entries in M3E, each
 * read against the code — and exactly 1 test-side gap is found
 * and fixed (the uiStyle field never entered the non-default
 * round-trip fixture), with zero production changes. The
 * source-level pins (the untouched production tree, the two
 * classic layouts, the history page's backup / export rows inside
 * their entrance blocks, the export dialog's shape and buttons,
 * the 28 exitBitmap call sites) live in hidden/i18n293_audit.py
 * as source checks; this file pins everything the JVM suite can
 * reach: the changelog, the table, the backup / restore / export
 * logic, and the backup pages' copy. The .292 nail stays at its
 * published numbers — a roll must never rewrite an old entry's
 * own words.
 *
 * Fourteenth batch (.305): >= guard (1325), non-closing version.
 */
class M3EBackupExportAuditTest {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    @Test
    fun changelog294Continuous() {
        assertEquals(306, Changelog.ENTRIES.size)
        assertEquals("1.0.305", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.305, no gaps.
        assertEquals(
            (0..305).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.304", Changelog.previous().first().version)
        assertEquals(305, Changelog.previous().size)
    }

    @Test
    fun tableHasAtLeast1277Keys() {
        // 1273 (v1.0.292) + 4 new v1.0.293 keys: the four new
        // changelog lines. The "M3E" section title and the
        // signature line are reused keys, so they add nothing.
        // Fourteenth batch (.305): >= guard (1325), non-closing version.
        assertTrue(AppStrings.TABLE.size >= 1325)
    }

    @Test
    fun entry293RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.293" }
        assertEquals("M3E", current.sections[0].title)
        assertEquals(5, current.sections[0].lines.size)
        val simpSections = Changelog.displaySections(current, simp)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第二十七版：备份／恢复／导出深度复查"))
        assertTrue(simpSections[0].lines[1].startsWith("测试侧缺口 1 处：uiStyle"))
        assertTrue(simpSections[0].lines[2].startsWith("除该修法外零生产改动："))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 294 条"))
        assertTrue(simpSections[0].lines[4].startsWith("签名不变"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertTrue(enSections[0].lines[0].startsWith("M3E, twenty-seventh version"))
        assertTrue(enSections[0].lines[1].startsWith("One test-side gap"))
        assertTrue(enSections[0].lines[2].startsWith("Nothing changes apart from that fix"))
        assertTrue(enSections[0].lines[3].startsWith("The update history runs 294 entries"))
        assertTrue(enSections[0].lines[4].startsWith("The signature is unchanged"))
        // Every line of the new entry must be a table key (entries
        // from v1.0.205 render through tr()).
        for (line in current.sections[0].lines) {
            assertTrue("v1.0.293 line is not a table key: $line", line in AppStrings.TABLE)
        }
        assertTrue("M3E" in AppStrings.TABLE)
    }

    @Test
    fun entry293ThirdLineIsUnique() {
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // key would swallow one of the two lines). Filter by
        // version, not by drop(1): previous() is ENTRIES.drop(1),
        // so once a newer version ships this entry would land in
        // previous() and a drop(1) loop would match itself
        // (.252 lesson).
        val current = Changelog.ENTRIES.first { it.version == "1.0.293" }
        val third = current.sections[0].lines[2]
        for (older in Changelog.ENTRIES.filter { it.version != "1.0.293" }) {
            val olderThird = older.sections[0].lines.getOrNull(2)
            assertFalse("third line collides with ${older.version}", olderThird == third)
        }
    }

    @Test
    fun entry292RenderingNailUnchanged() {
        // The v1.0.292 nail stays at its published numbers
        // (293 / 1273 / 2034) — a roll must never rewrite an old
        // entry's own words. Tenth-batch nails continue here: the
        // .293 numbers (294 / 1277 / 2040) are pinned below, and
        // .294 extends this test with its own numbers.
        val entry292 = Changelog.ENTRIES.first { it.version == "1.0.292" }
        val line292 = entry292.sections[0].lines[3]
        assertTrue(line292.startsWith("更新記錄 1.0.0 至本版共 293 條"))
        assertTrue(line292.contains("譯表 1273 條"))
        assertTrue(line292.contains("全量測試 2034 例"))
        assertTrue(entry292.sections[0].lines[0].startsWith("M3E 第二十六版"))
        val entry293 = Changelog.ENTRIES.first { it.version == "1.0.293" }
        val line293 = entry293.sections[0].lines[3]
        assertTrue(line293.startsWith("更新記錄 1.0.0 至本版共 294 條"))
        assertTrue(line293.contains("譯表 1277 條"))
        assertTrue(line293.contains("全量測試 2040 例"))
    }

    // ---- fixtures: every snapshot field non-default (v1.0.293) ----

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
        uiStyle = "CLASSIC"
    )

    private val entries = listOf(
        HistoryEntry(3, HistoryEntry.KIND_SCAN, "https://example.com", "QR_CODE", 3000, true, "收藏的網址", true),
        HistoryEntry(2, HistoryEntry.KIND_CREATE, "hello", "QR_CODE", 2000, false),
        HistoryEntry(1, HistoryEntry.KIND_SCAN, "01095211015300011725123110ABC123", "DATA_MATRIX", 1000, false, "器械 UDI", false)
    )

    private val templates = listOf(
        CreateTemplate(11, "WiFi · HomeNet", CreateDraft(type = "WIFI", ssid = "HomeNet")),
        CreateTemplate(12, "文字 · shop", CreateDraft(type = "TEXT", text = "shop"))
    )

    private fun ok(text: String): FullBackup.ParseResult.Ok =
        FullBackup.parseBackup(text) as FullBackup.ParseResult.Ok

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

    @Test
    fun backupExportLogicAndCopyKeys() {
        // ---- backup keys: 25 = 18 that travel + 7 local-only ----
        assertEquals(25, SettingsStore.KNOWN_KEYS.size)
        for (key in listOf(
            SettingsStore.KEY_THEME, SettingsStore.KEY_VIBRATE,
            SettingsStore.KEY_SOUND, SettingsStore.KEY_INVERT,
            SettingsStore.KEY_AUTO_COPY, SettingsStore.KEY_AUTO_OPEN,
            SettingsStore.KEY_CONT_AUTO_SAVE, SettingsStore.KEY_EC_LEVEL,
            SettingsStore.KEY_VIEWFINDER, SettingsStore.KEY_AUTO_TORCH,
            SettingsStore.KEY_KEEP_SCREEN_ON, SettingsStore.KEY_POWER_SAVE,
            SettingsStore.KEY_START_DESTINATION, SettingsStore.KEY_APPEARANCE_MODE,
            SettingsStore.KEY_CONT_DEDUPE_ONCE, SettingsStore.KEY_AUTO_OPEN_PAYMENT,
            SettingsStore.KEY_LANGUAGE, SettingsStore.KEY_UI_STYLE
        )) {
            assertTrue("backup key missing: $key", key in SettingsStore.KNOWN_KEYS)
        }
        for (key in listOf(
            SettingsStore.KEY_CREATE_DRAFT, SettingsStore.KEY_CREATE_TEMPLATES,
            SettingsStore.KEY_PERMS_DONE, SettingsStore.KEY_PERMS_DECLINED,
            SettingsStore.KEY_RECENT_CREATE_TYPES, SettingsStore.KEY_SCAN_CONTINUOUS,
            SettingsStore.KEY_SCAN_FRONT_CAMERA
        )) {
            assertTrue("local key missing: $key", key in SettingsStore.KNOWN_KEYS)
        }
        assertTrue("no backup key may hold a secret",
            SettingsStore.KNOWN_KEYS.none { "secret" in it || "password" in it })

        // ---- the snapshot: 18 fields, uiStyle non-default (.293) ----
        val snapshotJson = allNonDefaultSettings.toJson()
        assertEquals(18, snapshotJson.length())
        assertEquals("CLASSIC", snapshotJson.optString("uiStyle"))
        val parsed = ok(
            FullBackup.toBackupJson(entries, allNonDefaultSettings, templates, 4242)
        )
        assertEquals(entries, parsed.entries)
        assertEquals(0, parsed.skipped)
        assertEquals(allNonDefaultSettings, parsed.settings)
        assertEquals(templates, parsed.templates)

        // ---- an old backup missing the newer keys falls back ----
        val root = JSONObject(
            FullBackup.toBackupJson(entries, allNonDefaultSettings, templates, 1)
        )
        val settings = root.getJSONObject("settings")
        settings.remove("uiStyle")
        settings.remove("language")
        val oldParsed = ok(root.toString())
        assertEquals("EXPRESSIVE", oldParsed.settings?.uiStyle)
        assertEquals("SYSTEM", oldParsed.settings?.language)
        assertEquals("PINK", oldParsed.settings?.theme)

        // ---- v1 history-only backups restore entries and nothing else ----
        val v1 = ok(HistoryBackup.toBackupJson(entries, 1000))
        assertEquals(entries, v1.entries)
        assertNull(v1.settings)
        assertNull(v1.templates)

        // ---- damaged backups fail loudly, never silently ----
        assertTrue(FullBackup.parseBackup("not json at all") is FullBackup.ParseResult.Error)
        assertTrue(
            FullBackup.parseBackup("""{"app":"other","kind":"full-backup"}""")
                is FullBackup.ParseResult.Error
        )
        assertTrue(
            FullBackup.parseBackup("""{"app":"tuxunqr","kind":"something"}""")
                is FullBackup.ParseResult.Error
        )
        val future = JSONObject(
            FullBackup.toBackupJson(entries, allNonDefaultSettings, templates, 1)
        ).put("version", 3).toString()
        val futureResult = FullBackup.parseBackup(future)
        assertTrue(futureResult is FullBackup.ParseResult.Error)
        assertTrue((futureResult as FullBackup.ParseResult.Error).message.contains("升級"))
        val noEntries = JSONObject(
            FullBackup.toBackupJson(entries, allNonDefaultSettings, templates, 1)
        ).apply { remove("entries") }.toString()
        assertTrue(FullBackup.parseBackup(noEntries) is FullBackup.ParseResult.Error)

        // ---- a wrong-typed settings value skips settings only ----
        val badType = JSONObject(
            FullBackup.toBackupJson(entries, allNonDefaultSettings, templates, 1)
        )
        badType.getJSONObject("settings").put("vibrateOnScan", "yes")
        val badParsed = ok(badType.toString())
        assertEquals(entries, badParsed.entries)
        assertNull(badParsed.settings)
        assertEquals(templates, badParsed.templates)

        // ---- CSV: BOM, RFC 4180 round trip, header in three languages ----
        val rows = listOf(
            HistoryExport.ExportRow(
                HistoryEntry.KIND_SCAN, "QR_CODE",
                "a \"quoted\", comma\nand newline", 1700000000000L, true, "有備註"
            ),
            HistoryExport.ExportRow(
                HistoryEntry.KIND_CREATE, "CODE_128", "plain", 1700000001000L, false
            )
        )
        val csv = HistoryExport.formatCsvRows(rows, trad)
        assertTrue("CSV must start with the UTF-8 BOM", csv.startsWith("\uFEFF"))
        val records = parseCsv(csv)
        assertEquals(3, records.size)
        assertEquals(
            listOf("類型", "格式", "內容", "時間", "收藏", "備註"), records[0]
        )
        assertEquals("a \"quoted\", comma\nand newline", records[1][2])
        assertEquals("有備註", records[1][5])
        assertEquals("plain", records[2][2])
        val csvSimp = HistoryExport.formatCsvRows(rows, simp)
        assertEquals(
            listOf("类型", "格式", "内容", "时间", "收藏", "备注"),
            parseCsv(csvSimp)[0]
        )
        val csvEn = HistoryExport.formatCsvRows(rows, en)
        assertEquals(
            listOf("Type", "Format", "Content", "Time", "Favorite", "Note"),
            parseCsv(csvEn)[0]
        )
        // Five columns when no row carries a note.
        val noNoteCsv = HistoryExport.formatCsvRows(listOf(rows[1]), trad)
        assertEquals(2, parseCsv(noNoteCsv).size)
        assertEquals(
            listOf("類型", "格式", "內容", "時間", "收藏"), parseCsv(noNoteCsv)[0]
        )

        // ---- CSV formula guard: = + - @ and leading line breaks ----
        val guardRows = listOf(
            HistoryExport.ExportRow(HistoryEntry.KIND_SCAN, "QR_CODE", "=HYPERLINK(\"x\")", 1L),
            HistoryExport.ExportRow(HistoryEntry.KIND_SCAN, "QR_CODE", "\n=HYPERLINK(\"x\")", 2L),
            HistoryExport.ExportRow(HistoryEntry.KIND_SCAN, "QR_CODE", "+2+2", 3L),
            HistoryExport.ExportRow(HistoryEntry.KIND_SCAN, "QR_CODE", "-2-2", 4L),
            HistoryExport.ExportRow(HistoryEntry.KIND_SCAN, "QR_CODE", "@SUM(A1)", 5L),
            HistoryExport.ExportRow(HistoryEntry.KIND_SCAN, "QR_CODE", "  =SPACED", 6L),
            HistoryExport.ExportRow(HistoryEntry.KIND_SCAN, "QR_CODE", "hello =world", 7L)
        )
        val guardRecords = parseCsv(HistoryExport.formatCsvRows(guardRows, trad))
        for (i in 0..5) {
            assertTrue(
                "row ${i + 1} must be guarded: ${guardRecords[i + 1][2]}",
                guardRecords[i + 1][2].startsWith("'")
            )
        }
        assertEquals("hello =world", guardRecords[7][2])

        // ---- TXT: deliberately no BOM, header in three languages ----
        val txt = HistoryExport.formatTxtRows(rows, HistoryExport.txtHeader(2, trad), trad)
        assertFalse("TXT must not carry a BOM", txt.startsWith("\uFEFF"))
        assertTrue(txt.startsWith("TuxunQR 歷史記錄（共 2 條）"))
        assertTrue(txt.contains("a \"quoted\", comma\nand newline"))
        assertTrue(txt.contains("備註：有備註"))
        assertEquals(
            "TuxunQR 历史记录（共 2 条）",
            HistoryExport.txtHeader(2, simp)
        )
        assertEquals(
            "TuxunQR history (2 items)",
            HistoryExport.txtHeader(2, en)
        )

        // ---- the three export scopes share one formatting path ----
        val visible = listOf(entries[0], entries[2])
        val selected = setOf(entries[0].id, 999L)
        assertEquals(
            HistoryExport.rowsOf(entries),
            HistoryExport.rowsForScope(
                entries, visible, HistoryExport.ExportScope.ALL, selected
            )
        )
        assertEquals(
            HistoryExport.rowsOf(visible),
            HistoryExport.rowsForScope(
                entries, visible, HistoryExport.ExportScope.FILTERED, selected
            )
        )
        // SELECTED keeps visible order and never pulls back an id
        // the filter has hidden (999 is checked but not visible).
        val selectedRows = HistoryExport.rowsForScope(
            entries, visible, HistoryExport.ExportScope.SELECTED, selected
        )
        assertEquals(1, selectedRows.size)
        assertEquals(entries[0].content, selectedRows[0].content)
        assertEquals(
            emptyList<HistoryExport.ExportRow>(),
            HistoryExport.selectedRows(visible, emptySet())
        )

        // ---- backup / restore / export copy, read off the table ----
        assertEquals("备份", tr("備份", simp))
        assertEquals("Backup", tr("備份", en))
        assertEquals("恢复", tr("恢復", simp))
        assertEquals("Restore", tr("恢復", en))
        assertEquals("导出", tr("導出", simp))
        assertEquals("Export", tr("導出", en))
        assertEquals("备份好了：%s 条记录，设置和模板也一起存了", tr("備份好了：%s 條記錄，設置和模板也一起存了", simp))
        assertEquals("Backup done: %s records, plus settings and templates", tr("備份好了：%s 條記錄，設置和模板也一起存了", en))
        assertEquals("备份失败，请再试一次", tr("備份失敗，請再試一次", simp))
        assertEquals("Backup failed — please try again", tr("備份失敗，請再試一次", en))
        assertEquals("恢复完成：新增 %s 条", tr("恢復完成：新增 %s 條", simp))
        assertEquals("Restore done: %s new records", tr("恢復完成：新增 %s 條", en))
        assertEquals("，跳过 %s 条（重复或损坏）", tr("，跳過 %s 條（重複或損壞）", simp))
        assertEquals(", skipped %s (duplicates or damaged)", tr("，跳過 %s 條（重複或損壞）", en))
        assertEquals("，设置已恢复", tr("，設置已恢復", simp))
        assertEquals(", settings restored", tr("，設置已恢復", en))
        assertEquals("，模板新增 %s 个", tr("，模板新增 %s 個", simp))
        assertEquals(", %s templates added", tr("，模板新增 %s 個", en))
        assertEquals("导出历史记录", tr("導出歷史記錄", simp))
        assertEquals("Export history", tr("導出歷史記錄", en))
        assertEquals("选一种格式，接着挑保存位置。内容包括类型、格式、内容、时间和收藏，有备注时也会带上备注。", tr("選一種格式，接著挑保存位置。內容包括類型、格式、內容、時間和收藏，有備註時也會帶上備註。", simp))
        assertEquals("Pick a format, then pick where to save. The content covers type, format, content, time and favorites — and the note too, when there is one.", tr("選一種格式，接著挑保存位置。內容包括類型、格式、內容、時間和收藏，有備註時也會帶上備註。", en))
        assertEquals("全部记录（%s 条）", tr("全部記錄（%s 條）", simp))
        assertEquals("All records (%s items)", tr("全部記錄（%s 條）", en))
        assertEquals("目前筛选结果（%s 条）", tr("目前篩選結果（%s 條）", simp))
        assertEquals("Current filter results (%s items)", tr("目前篩選結果（%s 條）", en))
        assertEquals("所选记录（%s 条）", tr("所選記錄（%s 條）", simp))
        assertEquals("Selected records (%s items)", tr("所選記錄（%s 條）", en))
        assertEquals("已导出 %s 条记录", tr("已導出 %s 條記錄", simp))
        assertEquals("Exported %s records", tr("已導出 %s 條記錄", en))
        assertEquals("导出失败，请再试一次", tr("導出失敗，請再試一次", simp))
        assertEquals("Export failed. Please try again.", tr("導出失敗，請再試一次", en))
        assertEquals("现在有 %s 条，备份、恢复、导出都在历史页里", tr("現在有 %s 條，備份、恢復、導出都在歷史頁裡", simp))
        assertEquals("You have %s records now — backup, restore and export are all on the History page", tr("現在有 %s 條，備份、恢復、導出都在歷史頁裡", en))
        assertEquals("类型,格式,内容,时间,收藏", tr("類型,格式,內容,時間,收藏", simp))
        assertEquals("Type,Format,Content,Time,Favorite", tr("類型,格式,內容,時間,收藏", en))
        assertEquals(",备注", tr(",備註", simp))
        assertEquals(",Note", tr(",備註", en))
        assertEquals("TuxunQR 历史记录（共 %s 条）", tr("TuxunQR 歷史記錄（共 %s 條）", simp))
        assertEquals("TuxunQR history (%s items)", tr("TuxunQR 歷史記錄（共 %s 條）", en))
        assertEquals("这个文件不是 TuxunQR 的备份", tr("這個文件不是 TuxunQR 的備份", simp))
        assertEquals("This file isn't a TuxunQR backup", tr("這個文件不是 TuxunQR 的備份", en))
        assertEquals("这份备份来自更新的版本，请先升级 App 再恢复", tr("這份備份來自更新的版本，請先升級 App 再恢復", simp))
        assertEquals("This backup comes from a newer version — update the app first, then restore", tr("這份備份來自更新的版本，請先升級 App 再恢復", en))
        assertEquals("备份里没有历史记录", tr("備份裡沒有歷史記錄", simp))
        assertEquals("This backup has no history records", tr("備份裡沒有歷史記錄", en))
        assertEquals("这个文件太大了，不像一份备份", tr("這個文件太大了，不像一份備份", simp))
        assertEquals("This file is too big to be a backup", tr("這個文件太大了，不像一份備份", en))
        assertEquals("读不了这个文件，请换一份备份试试", tr("讀不了這個文件，請換一份備份試試", simp))
        assertEquals("Can't read this file — try a different backup", tr("讀不了這個文件，請換一份備份試試", en))
        assertEquals("导出所选", tr("導出所選", simp))
        assertEquals("Export selected", tr("導出所選", en))
        assertEquals("多选", tr("多選", simp))
        assertEquals("Select multiple", tr("多選", en))
        assertEquals("批量删除", tr("批量刪除", simp))
        assertEquals("Delete in bulk", tr("批量刪除", en))
        assertEquals("清空全部", tr("清空全部", simp))
        assertEquals("Clear all", tr("清空全部", en))
    }
}
