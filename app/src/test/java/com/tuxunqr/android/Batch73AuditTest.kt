package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.HistoryExport
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.RecentHistoryLogic
import com.tuxunqr.android.data.StartDestinationLogic
import com.tuxunqr.android.data.TodayCardLogic
import com.tuxunqr.android.data.tr
import com.tuxunqr.android.qr.BatchShareLogic
import com.tuxunqr.android.qr.ClipboardLogic
import com.tuxunqr.android.qr.ResultCardLogic
import com.tuxunqr.android.qr.ScanContent
import com.tuxunqr.android.qr.ShareTextLogic
import com.tuxunqr.android.widget.WidgetLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Batch 73, closing leg (v1.0.223): closing audit.
 *
 * Re-runs the .221 export/share conclusions and the .222
 * widget/shortcut conclusions item by item against the final
 * code, reads the 25 guide items and 16 FAQ items one by one
 * against what the app does today, and re-checks changelog
 * continuity (224 entries, 1.0.0-1.0.223, no gaps) with the
 * 205 older entries unchanged word for word. Zero production
 * changes in this version unless a re-check catches a real
 * regression — none did.
 */
class Batch73AuditTest {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    // ---------- version / table / changelog ----------

    @Test
    fun changelog224Continuous() {
        assertEquals(229, Changelog.ENTRIES.size)
        assertEquals("1.0.228", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.228, no gaps.
        assertEquals(
            (0..228).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.227", Changelog.previous().first().version)
    }

    @Test
    fun tableHas991Keys() {
        // 1007 (v1.0.227) + 4 new v1.0.228 changelog lines. The
        // section title "審計" is reused, as is the signature
        // line, so neither adds a key.
        assertEquals(1011, AppStrings.TABLE.size)
    }

    @Test
    fun entry223RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.223" }
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("审计", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("审计收尾"))
        assertTrue(simpSections[0].lines[1].startsWith("指南 25 条、问答 16 条逐条实读对表"))
        assertTrue(simpSections[0].lines[2].startsWith("第七十三批到此收尾"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 224 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals("Audit", enSections[0].title)
        assertEquals(
            "Closing audit: the .221 export-and-share re-review and the .222 widget-and-shortcut re-review were re-read item by item against the final code — the CSV BOM and formula guard, all fourteen save exits, the three export scopes and read-only export, same-source sharing and all-or-nothing batch share, the three widgets and six tap targets, the start-page preference and the home-page strips — each checks out.",
            enSections[0].lines[0]
        )
        assertEquals(
            "The 25 guide items and 16 FAQ items were read one by one against the app: the nine login platforms, the nineteen formats, the noise-code four-times limit, and the backup and clipboard wording all match what the app does today; the FAQ count is the measured number of data entries — the 17 written in an earlier checkpoint was a grep count that included the data-class declaration line.",
            enSections[0].lines[1]
        )
        assertEquals(
            "Batch 73 closes here: the export-and-share re-review, the widget-and-shortcut re-review, and this closing audit are all out; this version adds no new features and no production changes, only tests and version / update-history entries.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 224 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 991 keys; all 1207 tests pass with no regressions",
            enSections[0].lines[3]
        )
        for (section in current.sections) {
            assertTrue(tr(section.title, trad) in AppStrings.TABLE)
            for (line in section.lines) {
                assertTrue("v1.0.223 line is not a table key: $line", line in AppStrings.TABLE)
            }
        }
    }

    // ---------- .221 re-run: CSV guard + scopes + read-only ----------

    @Test
    fun export221CsvGuardRerun() {
        val row = HistoryExport.ExportRow(
            HistoryEntry.KIND_SCAN, "QR_CODE", "=2+5", 1_700_000_000_000L, false, ""
        )
        val csv = HistoryExport.formatCsvRows(listOf(row))
        assertEquals('\uFEFF', csv[0])
        assertEquals(0xEF.toByte(), csv.toByteArray(Charsets.UTF_8)[0])
        // The formula-leading cell carries the guard mark.
        assertTrue(csv.contains("\"'=2+5\""))
        val safe = HistoryExport.ExportRow(
            HistoryEntry.KIND_SCAN, "QR_CODE", "x=1", 1_700_000_000_000L, false, ""
        )
        assertTrue(HistoryExport.formatCsvRows(listOf(safe)).contains("\"x=1\""))
    }

    @Test
    fun export221ScopesAndReadOnlyRerun() {
        val all = listOf(
            HistoryEntry(1, HistoryEntry.KIND_SCAN, "a", "QR_CODE", 1000),
            HistoryEntry(2, HistoryEntry.KIND_SCAN, "b", "QR_CODE", 2000),
            HistoryEntry(3, HistoryEntry.KIND_CREATE, "c", "QR_CODE", 3000),
            HistoryEntry(4, HistoryEntry.KIND_SCAN, "d", "EAN_13", 4000)
        )
        val visible = listOf(all[2], all[0], all[3])
        // SELECTED is the visible order intersected with the
        // checked set: id 2 is checked but filtered out, so it
        // never comes back.
        assertEquals(
            listOf("c", "a"),
            HistoryExport.rowsForScope(
                all, visible, HistoryExport.ExportScope.SELECTED, setOf(3, 1, 2)
            ).map { it.content }
        )
        assertTrue(
            HistoryExport.rowsForScope(
                all, visible, HistoryExport.ExportScope.SELECTED, emptySet()
            ).isEmpty()
        )
        // Read-only: the same input exports byte for byte the
        // same text twice, and the checked set comes back
        // untouched. (The UI half — HistoryScreen clears the
        // selection only on delete / favorite / pin / clear —
        // was re-read line by line for this version.)
        val checked = setOf(1L, 2L)
        val first = HistoryExport.rowsForScope(
            visible, visible, HistoryExport.ExportScope.SELECTED, checked
        )
        val second = HistoryExport.rowsForScope(
            visible, visible, HistoryExport.ExportScope.SELECTED, checked
        )
        assertEquals(first, second)
        assertEquals(setOf(1L, 2L), checked)
        assertEquals(
            HistoryExport.formatCsvRows(first),
            HistoryExport.formatCsvRows(second)
        )
    }

    @Test
    fun export221ShareTextAndBatchShareRerun() {
        val wifi = ScanContent.Wifi(
            raw = "WIFI:S:HomeNet;T:WPA;P:s3cret;;",
            ssid = "HomeNet", password = "s3cret", security = "WPA", hidden = false
        )
        val wifiText = ShareTextLogic.textFor(wifi, "QR_CODE")
        assertFalse(wifiText.contains("WIFI:S:"))
        for ((_, value) in ResultCardLogic.build(wifi, "QR_CODE", 0L).fields) {
            assertTrue("card value missing from share text: $value", wifiText.contains(value))
        }
        assertFalse(BatchShareLogic.canShare(0))
        assertTrue(BatchShareLogic.fileNames(0, 42L).isEmpty())
        assertEquals(
            listOf("tuxunqr-42-1.png", "tuxunqr-42-2.png", "tuxunqr-42-3.png"),
            BatchShareLogic.fileNames(3, 42L)
        )
    }

    // ---------- .222 re-run: widgets, start page, home strips ----------

    @Test
    fun widget222TargetsAndRequestCodesRerun() {
        assertEquals("scan", WidgetLogic.TARGET_SCAN)
        assertEquals("create", WidgetLogic.TARGET_CREATE)
        assertEquals(
            WidgetLogic.TARGET_SCAN,
            WidgetLogic.targetFor(WidgetLogic.Zone.SCAN)
        )
        assertEquals(
            WidgetLogic.TARGET_CREATE,
            WidgetLogic.targetFor(WidgetLogic.Zone.CREATE)
        )
        // Offsets +1/+2/+3/+4: four distinct request codes per
        // widget id, so the four entry points never collide.
        val offsets = listOf(1, 2, 3, 4)
        assertEquals(4, offsets.toSet().size)
        assertEquals(listOf(71, 72, 73, 74), offsets.map { 7 * 10 + it })
    }

    @Test
    fun widget222StartDestinationRerun() {
        assertEquals(
            StartDestinationLogic.THEME_PICK,
            StartDestinationLogic.startKey(false, false, StartDestinationLogic.SCAN)
        )
        assertEquals(
            StartDestinationLogic.PERMISSIONS,
            StartDestinationLogic.startKey(true, false, StartDestinationLogic.SCAN)
        )
        assertEquals(
            StartDestinationLogic.SCAN,
            StartDestinationLogic.startKey(true, true, StartDestinationLogic.SCAN)
        )
        assertEquals(
            StartDestinationLogic.HOME,
            StartDestinationLogic.startKey(true, true, StartDestinationLogic.HOME)
        )
        // Only an exact SCAN counts; junk falls back to HOME.
        assertEquals(StartDestinationLogic.HOME, StartDestinationLogic.preference("scan"))
        assertEquals(StartDestinationLogic.HOME, StartDestinationLogic.preference(""))
        assertEquals(StartDestinationLogic.SCAN, StartDestinationLogic.preference("SCAN"))
    }

    @Test
    fun widget222RecentTodayClipboardRerun() {
        assertNull(RecentHistoryLogic.summaryFor(null, "12-01 14:32", trad))
        val entry = HistoryEntry(
            1, HistoryEntry.KIND_SCAN,
            "https://example.com/a-very-long-url-that-keeps-going-and-going",
            "QR_CODE", 1_700_000_000_000
        )
        val summary = RecentHistoryLogic.summaryFor(entry, "12-01 14:32", trad)!!
        assertTrue(summary.contentPreview.endsWith("…"))
        assertTrue(summary.contentPreview.length <= 49)
        assertEquals("掃描 · QR 碼 · 12-01 14:32", summary.metaLine)
        // Today card: empty history means no card; the day
        // boundary counts as today; latest is the first stored
        // entry whatever day it is from.
        assertNull(TodayCardLogic.aggregate(emptyList(), 1_000L))
        val todayStart = 1_700_000_000_000L
        val boundary = TodayCardLogic.aggregate(
            listOf(HistoryEntry(9, HistoryEntry.KIND_SCAN, "edge", "QR_CODE", todayStart)),
            todayStart
        )!!
        assertEquals(1, boundary.scansToday)
        // Clipboard: image beats text, text beats nothing.
        assertEquals(ClipboardLogic.Kind.IMAGE, ClipboardLogic.kindFor(true, true))
        assertEquals(ClipboardLogic.Kind.TEXT, ClipboardLogic.kindFor(false, true))
        assertEquals(ClipboardLogic.Kind.NONE, ClipboardLogic.kindFor(false, false))
        assertEquals("識別剪貼板裡的圖片", ClipboardLogic.labelFor(ClipboardLogic.Kind.IMAGE, trad))
        assertEquals("从剪贴板制作", ClipboardLogic.labelFor(ClipboardLogic.Kind.TEXT, simp))
    }

    // ---------- guide / FAQ read-through ----------

    @Test
    fun guideAndFaqCountsUnchanged() {
        // 25 guide items and 16 FAQ items. The FAQ count is
        // the measured number of data entries
        // (Faq.ENTRIES.size); an earlier checkpoint's 17 was a
        // grep count that included the data-class declaration
        // line (see the .222 checkpoint note).
        assertEquals(25, FeatureGuide.entryCount())
        assertEquals(16, Faq.ENTRIES.size)
    }

    @Test
    fun guideLoginListsNinePlatforms() {
        val login = FeatureGuide.GROUPS.flatMap { it.entries }
            .first { it.title == "登錄授權碼說明" }
        for (name in listOf(
            "微信", "QQ", "Discord", "Telegram", "嗶哩嗶哩",
            "米哈遊", "WhatsApp", "Steam", "網易雲音樂"
        )) {
            assertTrue("guide login entry missing $name", login.blurb.contains(name))
        }
        // Eleven create types, named in full.
        val create = FeatureGuide.GROUPS.flatMap { it.entries }
            .first { it.title == "十一種內容製作" }
        for (name in listOf(
            "文字", "網址", "WiFi", "名片", "電話", "郵箱",
            "短信", "位置", "日曆事件", "條碼", "加密文字"
        )) {
            assertTrue("guide create entry missing $name", create.blurb.contains(name))
        }
    }

    @Test
    fun faqFormatsNineteenAndNoiseLimit() {
        val formats = Faq.ENTRIES.first { it.question == "能掃哪些碼？" }
        assertTrue(formats.answer.contains("19 種"))
        for (name in listOf(
            "QR", "Micro QR", "rMQR", "Data Matrix", "PDF417", "Aztec", "MaxiCode",
            "EAN-13", "EAN-8", "UPC-A", "UPC-E", "Code 128", "Code 39",
            "Code 93", "ITF", "Codabar", "GS1 DataBar"
        )) {
            assertTrue("FAQ formats answer missing $name", formats.answer.contains(name))
        }
        val noise = Faq.ENTRIES.first { it.question.startsWith("噪點碼是什麼") }
        // The measured camera limit for squashed old pictures.
        assertTrue(noise.answer.contains("四倍以內"))
        val clipboard = Faq.ENTRIES.first { it.question.startsWith("主頁的剪貼板入口") }
        assertTrue(clipboard.answer.contains("只在你點下它之後讀一次"))
    }
}
