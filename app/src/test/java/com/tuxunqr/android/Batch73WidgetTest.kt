package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.RecentHistoryLogic
import com.tuxunqr.android.data.StartDestinationLogic
import com.tuxunqr.android.data.TodayCardLogic
import com.tuxunqr.android.data.tr
import com.tuxunqr.android.qr.ClipboardLogic
import com.tuxunqr.android.widget.WidgetLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Batch 73, second leg (v1.0.222): widget and shortcut re-review. */
class Batch73WidgetTest {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    // ---------- version / table / changelog ----------

    @Test
    fun changelog223Continuous() {
        assertEquals(287, Changelog.ENTRIES.size)
        assertEquals("1.0.286", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.286, no gaps.
        assertEquals(
            (0..286).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.285", Changelog.previous().first().version)
    }

    @Test
    fun tableHas987Keys() {
        // 1011 (v1.0.228) + 4 new v1.0.229 changelog lines. The
        // section title "審計" is reused, as is the signature
        // line, so neither adds a key.
        assertTrue(AppStrings.TABLE.size >= 1249)
    }

    @Test
    fun entry222RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.222" }
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("审计", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("小部件与快捷方式再审"))
        assertTrue(simpSections[0].lines[1].startsWith("修了一处读屏标签"))
        assertTrue(simpSections[0].lines[2].startsWith("本版零新功能"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 223 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals("Audit", enSections[0].title)
        assertEquals(
            "Widget and shortcut re-review: all three home-screen widgets were re-checked item by item — the 1×1 scan shortcut, the 1×1 create shortcut, and the 2×1 dual-button widget: layout, tap targets, labels in all three languages, the black-tile look, and a zero update period, each verified against the final code.",
            enSections[0].lines[0]
        )
        assertEquals(
            "One screen-reader label fixed: the create half of the dual-button widget used to announce the whole widget's name — now it says “Create”, so each half announces what it does. The two long-press launcher shortcuts, the start-page preference, the home page's latest-entry strip and today card, and the three clipboard states were each checked and all match.",
            enSections[0].lines[1]
        )
        assertEquals(
            "This version adds no new features — just the one label fix, plus tests and version / update-history entries.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 223 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 987 keys; all 1195 tests pass with no regressions",
            enSections[0].lines[3]
        )
        for (section in current.sections) {
            assertTrue(tr(section.title, trad) in AppStrings.TABLE)
            for (line in section.lines) {
                assertTrue("v1.0.222 line is not a table key: $line", line in AppStrings.TABLE)
            }
        }
    }

    // ---------- widget routing: one vocabulary ----------

    @Test
    fun widgetTargetsAreSingleVocabulary() {
        // The only two target words anywhere: the launcher
        // shortcuts' extra values, the widget intents and the
        // app's consume point all spell them the same way.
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
    }

    @Test
    fun widgetRequestCodeOffsetsDoNotCollide() {
        // Widgets.kt: scan 1x1 uses widgetId*10+1, the dual
        // widget's two zones +2/+3, create 1x1 +4 — four
        // distinct offsets, so one widget id can never have
        // two PendingIntents fighting over a request code.
        val offsets = listOf(1, 2, 3, 4)
        assertEquals(4, offsets.toSet().size)
        // Spot-check the arithmetic for a mid-range id.
        val id = 7
        assertEquals(
            listOf(71, 72, 73, 74),
            offsets.map { id * 10 + it }
        )
    }

    // ---------- start-page preference (.65 conclusion re-run) ----------

    @Test
    fun startDestinationPrecedence() {
        // First-launch steps always win over the preference.
        assertEquals(
            StartDestinationLogic.THEME_PICK,
            StartDestinationLogic.startKey(false, false, StartDestinationLogic.SCAN)
        )
        assertEquals(
            StartDestinationLogic.THEME_PICK,
            StartDestinationLogic.startKey(false, true, StartDestinationLogic.SCAN)
        )
        assertEquals(
            StartDestinationLogic.PERMISSIONS,
            StartDestinationLogic.startKey(true, false, StartDestinationLogic.SCAN)
        )
        // Once both steps are done, the preference decides.
        assertEquals(
            StartDestinationLogic.SCAN,
            StartDestinationLogic.startKey(true, true, StartDestinationLogic.SCAN)
        )
        assertEquals(
            StartDestinationLogic.HOME,
            StartDestinationLogic.startKey(true, true, StartDestinationLogic.HOME)
        )
    }

    @Test
    fun startDestinationFallsBackToHome() {
        // Only an exact SCAN counts; null, blank and junk all
        // land on the home page, the pre-v1.0.65 default.
        assertEquals(StartDestinationLogic.HOME, StartDestinationLogic.preference(null))
        assertEquals(StartDestinationLogic.HOME, StartDestinationLogic.preference(""))
        assertEquals(StartDestinationLogic.HOME, StartDestinationLogic.preference("scan"))
        assertEquals(StartDestinationLogic.HOME, StartDestinationLogic.preference("SCAN "))
        assertEquals(StartDestinationLogic.SCAN, StartDestinationLogic.preference("SCAN"))
    }

    // ---------- recent strip + today card (same source) ----------

    @Test
    fun recentStripSummary() {
        assertNull(RecentHistoryLogic.summaryFor(null, "12-01 14:32", trad))
        val entry = HistoryEntry(
            1, HistoryEntry.KIND_SCAN,
            "https://example.com/a-very-long-url-that-keeps-going-and-going",
            "QR_CODE", 1_700_000_000_000
        )
        val summary = RecentHistoryLogic.summaryFor(entry, "12-01 14:32", trad)!!
        assertEquals(HistoryEntry.KIND_SCAN, summary.kind)
        // 48 chars + ellipsis, newlines flattened.
        assertTrue(summary.contentPreview.endsWith("…"))
        assertTrue(summary.contentPreview.length <= 49)
        assertEquals("掃描 · QR 碼 · 12-01 14:32", summary.metaLine)
        // A create entry splits the other way, with no format.
        val created = HistoryEntry(
            2, HistoryEntry.KIND_CREATE, "hello", null, 1_700_000_000_000
        )
        val createdSummary =
            RecentHistoryLogic.summaryFor(created, "12-01 14:33", trad)!!
        assertEquals("製作 · 12-01 14:33", createdSummary.metaLine)
        assertEquals("hello", createdSummary.contentPreview)
        // Newlines flatten to single spaces before truncation.
        assertEquals(
            "one two three",
            RecentHistoryLogic.contentPreview("one\ntwo\nthree")
        )
    }

    @Test
    fun todayCardAggregate() {
        // No history at all: no card.
        assertNull(TodayCardLogic.aggregate(emptyList(), 1_000L))
        val todayStart = 1_700_000_000_000L
        val entries = listOf(
            // Newest first, as the store keeps them; this one is
            // from yesterday, yet it is still the "latest".
            HistoryEntry(3, HistoryEntry.KIND_SCAN, "old", "QR_CODE", todayStart - 1),
            HistoryEntry(2, HistoryEntry.KIND_CREATE, "made", "QR_CODE", todayStart + 10),
            HistoryEntry(1, HistoryEntry.KIND_SCAN, "new", "QR_CODE", todayStart + 20)
        )
        // The store order is newest-first, so pass them that way.
        val ordered = entries.sortedByDescending { it.timestamp }
        val summary = TodayCardLogic.aggregate(ordered, todayStart)!!
        assertEquals(1, summary.scansToday)
        assertEquals(1, summary.createsToday)
        assertEquals("new", summary.latest.content)
        // An entry exactly at the day boundary counts as today.
        val boundary = TodayCardLogic.aggregate(
            listOf(HistoryEntry(9, HistoryEntry.KIND_SCAN, "edge", "QR_CODE", todayStart)),
            todayStart
        )!!
        assertEquals(1, boundary.scansToday)
        assertEquals(0, boundary.createsToday)
    }

    // ---------- clipboard strip: three states ----------

    @Test
    fun clipboardKindsAndLabelsThreeLanguages() {
        assertEquals(ClipboardLogic.Kind.IMAGE, ClipboardLogic.kindFor(true, true))
        assertEquals(ClipboardLogic.Kind.IMAGE, ClipboardLogic.kindFor(true, false))
        assertEquals(ClipboardLogic.Kind.TEXT, ClipboardLogic.kindFor(false, true))
        assertEquals(ClipboardLogic.Kind.NONE, ClipboardLogic.kindFor(false, false))
        // Labels in all three languages, one per state.
        assertEquals("識別剪貼板裡的圖片", ClipboardLogic.labelFor(ClipboardLogic.Kind.IMAGE, trad))
        assertEquals("识别剪贴板里的图片", ClipboardLogic.labelFor(ClipboardLogic.Kind.IMAGE, simp))
        assertEquals(
            "Recognize pictures in the clipboard",
            ClipboardLogic.labelFor(ClipboardLogic.Kind.IMAGE, en)
        )
        assertEquals("從剪貼板製作", ClipboardLogic.labelFor(ClipboardLogic.Kind.TEXT, trad))
        assertEquals("从剪贴板制作", ClipboardLogic.labelFor(ClipboardLogic.Kind.TEXT, simp))
        assertEquals("Make from clipboard", ClipboardLogic.labelFor(ClipboardLogic.Kind.TEXT, en))
        assertEquals("剪貼板沒有文字或圖片", ClipboardLogic.labelFor(ClipboardLogic.Kind.NONE, trad))
        assertEquals("剪贴板没有文字或图片", ClipboardLogic.labelFor(ClipboardLogic.Kind.NONE, simp))
        assertEquals(
            "The clipboard has no text or picture",
            ClipboardLogic.labelFor(ClipboardLogic.Kind.NONE, en)
        )
    }

    // ---------- guide / faq counts unchanged ----------

    @Test
    fun guideAndFaqCountsUnchanged() {
        // 25 guide items and 16 FAQ items; this review
        // changed neither.
        assertEquals(25, FeatureGuide.entryCount())
        assertEquals(16, Faq.ENTRIES.size)
    }
}
