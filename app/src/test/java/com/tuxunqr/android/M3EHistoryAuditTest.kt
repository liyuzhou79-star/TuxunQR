package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.HistoryBackup
import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.HistoryExport
import com.tuxunqr.android.data.HistoryLogic
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.tr
import com.tuxunqr.android.qr.LoginAuthLogic
import com.tuxunqr.android.qr.MedicalCodeLogic
import com.tuxunqr.android.qr.PaymentCodeLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.289 — M3E twenty-third version, history-page deep re-check.
 * First version of the ninth M3E batch.
 *
 * Pins the one thing this version does: the history page is
 * re-checked face by face — the 500-entry cap, notes, pinning,
 * favorites, multi-select, filtering / search / statistics, format
 * filtering with blank-format old records, the CSV export formula
 * guard, medical suffixes on history rows, the multi-select bar,
 * M3E presentation and trilingual copy, each read against the
 * code — and exactly 2 real issues are found and fixed: a search
 * box holding only a full-width space found no records at all
 * (the query normalised to nothing but was still treated as a
 * query), and bulk-deleting an entry while its single-delete undo
 * was still pending left the undo prompt on screen with nothing
 * to bring back. The source-level pins (the untouched classic
 * layout apart from the one bulk-delete line, the two fixed call
 * sites, the twelve entrance blocks, the collapse-proof helper,
 * the cap's three paths) live in hidden/i18n289_audit.py as
 * source checks; this file pins everything the JVM suite can
 * reach: the changelog, the table, the logic behind the page and
 * the history page's copy. The .288 nail stays at its published
 * numbers — a roll must never rewrite an old entry's own words.
 *
 * Thirteenth batch (.301): >= guard (1309), non-closing version.
 */
class M3EHistoryAuditTest {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    @Test
    fun changelog290Continuous() {
        assertEquals(302, Changelog.ENTRIES.size)
        assertEquals("1.0.301", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.301, no gaps.
        assertEquals(
            (0..301).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.300", Changelog.previous().first().version)
    }

    @Test
    fun tableHasAtLeast1261Keys() {
        // 1257 (v1.0.288) + 4 new v1.0.289 keys: the four new
        // changelog lines. The "M3E" section title and the
        // signature line are reused keys, so they add nothing.
        // Thirteenth batch (.301): >= guard (1309), non-closing version.
        assertTrue(AppStrings.TABLE.size >= 1309)
    }

    @Test
    fun entry289RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.289" }
        assertEquals("M3E", current.sections[0].title)
        assertEquals(5, current.sections[0].lines.size)
        val simpSections = Changelog.displaySections(current, simp)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第二十三版：历史页深度复查"))
        assertTrue(simpSections[0].lines[1].startsWith("真问题 2 处："))
        assertTrue(simpSections[0].lines[2].startsWith("除该修复外零生产改动："))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 290 条"))
        assertTrue(simpSections[0].lines[4].startsWith("签名不变"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertTrue(enSections[0].lines[0].startsWith("M3E, twenty-third version"))
        assertTrue(enSections[0].lines[1].startsWith("2 real issues"))
        assertTrue(enSections[0].lines[2].startsWith("Zero production changes apart from those fixes"))
        assertTrue(enSections[0].lines[3].startsWith("The update history runs 290 entries"))
        assertTrue(enSections[0].lines[4].startsWith("The signature is unchanged"))
        // Every line of the new entry must be a table key (entries
        // from v1.0.205 render through tr()).
        for (line in current.sections[0].lines) {
            assertTrue("v1.0.289 line is not a table key: $line", line in AppStrings.TABLE)
        }
        assertTrue("M3E" in AppStrings.TABLE)
    }

    @Test
    fun entry289ThirdLineIsUnique() {
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // key would swallow one of the two lines). Filter by
        // version, not by drop(1): previous() is ENTRIES.drop(1),
        // so once a newer version ships this entry would land in
        // previous() and a drop(1) loop would match itself
        // (.252 lesson).
        val current = Changelog.ENTRIES.first { it.version == "1.0.289" }
        val third = current.sections[0].lines[2]
        for (older in Changelog.ENTRIES.filter { it.version != "1.0.289" }) {
            val olderThird = older.sections[0].lines.getOrNull(2)
            assertFalse("third line collides with ${older.version}", olderThird == third)
        }
    }

    @Test
    fun entry288RenderingNailUnchanged() {
        // The v1.0.288 nail stays at its published numbers
        // (289 / 1257 / 2010) — a roll must never rewrite an old
        // entry's own words. The .287 nail (288 / 1253 / 2004)
        // stays too, and the new .289 numbers are pinned here.
        val entry287 = Changelog.ENTRIES.first { it.version == "1.0.287" }
        val line287 = entry287.sections[0].lines[3]
        assertTrue(line287.startsWith("更新記錄 1.0.0 至本版共 288 條"))
        assertTrue(line287.contains("譯表 1253 條"))
        assertTrue(line287.contains("全量測試 2004 例"))
        assertTrue(entry287.sections[0].lines[0].startsWith("M3E 第二十一版"))
        val entry288 = Changelog.ENTRIES.first { it.version == "1.0.288" }
        val line288 = entry288.sections[0].lines[3]
        assertTrue(line288.startsWith("更新記錄 1.0.0 至本版共 289 條"))
        assertTrue(line288.contains("譯表 1257 條"))
        assertTrue(line288.contains("全量測試 2010 例"))
        val entry289 = Changelog.ENTRIES.first { it.version == "1.0.289" }
        val line289 = entry289.sections[0].lines[3]
        assertTrue(line289.startsWith("更新記錄 1.0.0 至本版共 290 條"))
        assertTrue(line289.contains("譯表 1261 條"))
        assertTrue(line289.contains("全量測試 2016 例"))
    }

    private fun entry(
        id: Long,
        content: String,
        format: String? = "QR_CODE",
        timestamp: Long = 1_700_000_000_000L + id * 1000L,
        note: String = ""
    ): HistoryEntry = HistoryEntry(
        id = id,
        kind = HistoryEntry.KIND_SCAN,
        content = content,
        format = format,
        timestamp = timestamp,
        note = note
    )

    private fun filterAll(entries: List<HistoryEntry>, query: String): List<Long> =
        HistoryLogic.filter(entries, HistoryLogic.Mode.ALL, null, query)
            .map { it.id }.sorted()

    @Test
    fun historyPageLogicAndCopyKeys() {
        // ---- fix 1: a lone full-width space is no filter ----
        // U+3000 is not whitespace to isBlank(), but normalize()
        // folds it to a plain space and trim() then empties it —
        // the old code built a prepared query whose normalised
        // form was empty, and matches() refused every entry.
        // A half-width space, an empty query and a lone
        // full-width space must all show the whole list.
        val corpus = listOf(
            entry(1, "https://www.example.com/x"),
            entry(2, "微信收款碼測試"),
            entry(3, "只是文字")
        )
        assertEquals(listOf(1L, 2L, 3L), filterAll(corpus, "　"))
        assertEquals(listOf(1L, 2L, 3L), filterAll(corpus, " "))
        assertEquals(listOf(1L, 2L, 3L), filterAll(corpus, ""))
        // A full-width space around a real term still searches.
        assertEquals(listOf(2L), filterAll(corpus, "　微信"))
        // A genuine miss still finds nothing.
        assertEquals(emptyList<Long>(), filterAll(corpus, "zzzq"))

        // ---- blank-format old records read as QR ----
        // filter(), the format distribution and the display name
        // all map a null/blank format to the QR bucket (v1.0.234).
        val mixed = listOf(
            entry(11, "https://www.example.com/a", format = null),
            entry(12, "https://www.example.com/b", format = ""),
            entry(13, "https://www.example.com/c", format = "QR_CODE"),
            entry(14, "6923450657714", format = "EAN_13")
        )
        val qrOnly = HistoryLogic.filter(
            mixed, HistoryLogic.Mode.ALL, "QR_CODE", ""
        ).map { it.id }.sorted()
        assertEquals(listOf(11L, 12L, 13L), qrOnly)
        val eanOnly = HistoryLogic.filter(
            mixed, HistoryLogic.Mode.ALL, "EAN_13", ""
        ).map { it.id }
        assertEquals(listOf(14L), eanOnly)
        val dist = HistoryLogic.formatDistribution(mixed)
        assertEquals(4, dist.sumOf { it.count })
        assertEquals(3, dist.first { it.format == "QR_CODE" }.count)
        assertEquals(1, dist.first { it.format == "EAN_13" }.count)

        // ---- CSV formula guard (v1.0.162 / v1.0.234) ----
        // A cell whose first non-blank character is = + - @ gains
        // a leading apostrophe; blank includes a leading line
        // break. Plain content and doubled quotes are untouched.
        val rows = listOf(
            HistoryExport.ExportRow("scan", "QR_CODE", "=2+2", 1L),
            HistoryExport.ExportRow("scan", "QR_CODE", "+cmd", 1L),
            HistoryExport.ExportRow("scan", "QR_CODE", "-x", 1L),
            HistoryExport.ExportRow("scan", "QR_CODE", "@x", 1L),
            HistoryExport.ExportRow("scan", "QR_CODE", "\n=HYPERLINK(\"http://x\")", 1L),
            HistoryExport.ExportRow("scan", "QR_CODE", "hello", 1L),
            HistoryExport.ExportRow("scan", "QR_CODE", "say \"hi\"", 1L)
        )
        val csv = HistoryExport.formatCsvRows(rows, trad)
        assertTrue(csv.contains("\"'=2+2\""))
        assertTrue(csv.contains("\"'+cmd\""))
        assertTrue(csv.contains("\"'-x\""))
        assertTrue(csv.contains("\"'@x\""))
        assertTrue(csv.contains("'\n=HYPERLINK("))
        assertTrue(csv.contains("\"hello\""))
        assertTrue(csv.contains("say \"\"hi\"\""))

        // ---- medical suffix: one suffix per row, mutually exclusive ----
        val drug = "81234567890123456789"
        assertEquals("藥品追溯碼", MedicalCodeLogic.historySuffix(drug, "CODE_128"))
        assertNull(PaymentCodeLogic.historySuffix(drug, trad))
        assertNull(LoginAuthLogic.historySuffix(drug, trad))
        val udi = "01" + "69712345678907" + "17260131" + "10LOT1"
        assertEquals("醫療器械 UDI", MedicalCodeLogic.historySuffix(udi, "DATA_MATRIX"))
        assertNull(PaymentCodeLogic.historySuffix(udi, trad))
        assertNull(LoginAuthLogic.historySuffix(udi, trad))
        assertNull(MedicalCodeLogic.historySuffix("hello world", "QR_CODE"))

        // ---- 500-entry cap: merge keeps the newest 500 ----
        assertEquals(500, HistoryEntry.MAX_ENTRIES)
        val existing = (0 until 500).map {
            entry(100L + it, "c$it", timestamp = 1_700_000_000_000L + it)
        }
        val fresh = entry(9999, "newest one", timestamp = 1_800_000_000_000L)
        val merged = HistoryBackup.merge(existing, listOf(fresh))
        assertEquals(500, merged.size)
        assertTrue(merged.any { it.id == 9999L })
        // The oldest entry is the one dropped, not the fresh one.
        assertFalse(merged.any { it.id == 100L })

        // ---- history page copy keys still translated ----
        // Values are read off the table, not from memory.
        assertEquals("历史记录", tr("歷史記錄", simp))
        assertEquals("History", tr("歷史記錄", en))
        assertEquals("已选 %s 条", tr("已選 %s 條", simp))
        assertEquals("%s selected", tr("已選 %s 條", en))
        assertEquals("批量删除", tr("批量刪除", simp))
        assertEquals("Delete in bulk", tr("批量刪除", en))
        assertEquals("导出所选", tr("導出所選", simp))
        assertEquals("Export selected", tr("導出所選", en))
        assertEquals("退出多选", tr("退出多選", simp))
        assertEquals("Exit multi-select", tr("退出多選", en))
        assertEquals("批量收藏", tr("批量收藏", simp))
        assertEquals("Favorite in bulk", tr("批量收藏", en))
        assertEquals("批量置顶", tr("批量置頂", simp))
        assertEquals("Pin in bulk", tr("批量置頂", en))
        assertEquals("取消置顶", tr("取消置頂", simp))
        assertEquals("Unpin", tr("取消置頂", en))
        assertEquals("全部格式", tr("全部格式", simp))
        assertEquals("All formats", tr("全部格式", en))
        assertEquals("全部时间", tr("全部時間", simp))
        assertEquals("All time", tr("全部時間", en))
        assertEquals("近 7 天", tr("近 7 天", simp))
        assertEquals("Last 7 days", tr("近 7 天", en))
        assertEquals("最新优先", tr("最新優先", simp))
        assertEquals("Newest first", tr("最新優先", en))
        assertEquals("收藏优先", tr("收藏優先", simp))
        assertEquals("Favorites first", tr("收藏優先", en))
        assertEquals("没有符合条件的记录", tr("沒有符合條件的記錄", simp))
        assertEquals("No matching records", tr("沒有符合條件的記錄", en))
        assertEquals("还没有记录", tr("還沒有記錄", simp))
        assertEquals("No records yet", tr("還沒有記錄", en))
        assertEquals("置顶", tr("置頂", simp))
        assertEquals("Pin", tr("置頂", en))
        assertEquals("更早", tr("更早", simp))
        assertEquals("Earlier", tr("更早", en))
        assertEquals("已删除一条记录", tr("已刪除一條記錄", simp))
        assertEquals("Deleted one record", tr("已刪除一條記錄", en))
        assertEquals("撤销", tr("撤銷", simp))
        assertEquals("Undo", tr("撤銷", en))
        assertEquals("清空全部记录？", tr("清空全部記錄？", simp))
        assertEquals("Clear all records?", tr("清空全部記錄？", en))
        assertEquals("导出历史记录", tr("導出歷史記錄", simp))
        assertEquals("Export history", tr("導出歷史記錄", en))
        assertEquals("备份", tr("備份", simp))
        assertEquals("Backup", tr("備份", en))
        assertEquals("恢复", tr("恢復", simp))
        assertEquals("Restore", tr("恢復", en))
        assertEquals("搜索记录", tr("搜索記錄", simp))
        assertEquals("Search records", tr("搜索記錄", en))
        assertEquals("总数", tr("總數", simp))
        assertEquals("Total", tr("總數", en))
        assertEquals("格式分布", tr("格式分布", simp))
        assertEquals("Format breakdown", tr("格式分布", en))
        assertEquals("已复制", tr("已複製", simp))
        assertEquals("Copied", tr("已複製", en))
        assertEquals("清除筛选", tr("清除篩選", simp))
        assertEquals("Clear filters", tr("清除篩選", en))
        assertEquals("去扫一个", tr("去掃一個", simp))
        assertEquals("Go scan one", tr("去掃一個", en))
    }
}
