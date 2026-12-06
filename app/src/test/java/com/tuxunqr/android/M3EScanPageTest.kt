package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.tr
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.267 — M3E second version, scan page.
 *
 * Pins the one thing this version does: the scan page is redrawn
 * in the latest M3E behind the interface-style switch while the
 * classic scan page is kept and only routed around. The scan page
 * keeps its camera pipeline, freeze confirmation, multi-code
 * picker, torch, continuous mode and low-light hint exactly as
 * they were. The UI-level pins (the two layouts, the switch
 * wiring) live in hidden/i18n267_audit.py as source checks; this
 * file pins everything the JVM suite can reach: the changelog,
 * the table and the scan page's copy. The .266 / .265 / .233
 * nails stay at their published numbers — a roll must never
 * rewrite an old entry's own words.
 */
class M3EScanPageTest {

    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    @Test
    fun changelog268Continuous() {
        assertEquals(272, Changelog.ENTRIES.size)
        assertEquals("1.0.271", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.271, no gaps.
        assertEquals(
            (0..271).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.270", Changelog.previous().first().version)
    }

    @Test
    fun tableHasAtLeast1173Keys() {
        // 1169 (v1.0.266) + 4 new v1.0.267 keys: the four new
        // changelog lines. The "M3E" section title and the
        // signature line are reused keys, so they add nothing.
        // Rolled in v1.0.267: 1169 + 4 new scan-page changelog
        // lines = 1173. Third batch (.271): the table size is
        // pinned with a >= guard (1189), exact number only in .272.
        assertTrue(AppStrings.TABLE.size >= 1189)
    }

    @Test
    fun entry267RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.267" }
        assertEquals("M3E", current.sections[0].title)
        assertEquals(5, current.sections[0].lines.size)
        val simpSections = Changelog.displaySections(current, simp)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第二版：扫码页按最新 M3E 重画"))
        assertTrue(simpSections[0].lines[1].startsWith("界面风格开关接线到扫码页"))
        assertTrue(simpSections[0].lines[2].startsWith("扫码页只换实现不换行为"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 268 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertTrue(enSections[0].lines[0].startsWith("M3E, second version"))
        assertTrue(enSections[0].lines[1].startsWith("The interface style switch"))
        assertTrue(enSections[0].lines[2].startsWith("The scan page changes implementation only"))
        assertTrue(enSections[0].lines[3].startsWith("The update history"))
        assertTrue(enSections[0].lines[4].startsWith("The signature"))
        // Every line of the new entry must be a table key (entries
        // from v1.0.205 render through tr()).
        for (line in current.sections[0].lines) {
            assertTrue("v1.0.267 line is not a table key: $line", line in AppStrings.TABLE)
        }
        assertTrue("M3E" in AppStrings.TABLE)
    }

    @Test
    fun entry267ThirdLineIsUnique() {
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // key would swallow one of the two lines). Filter by
        // version, not by drop(1): previous() is ENTRIES.drop(1),
        // so once a newer version ships this entry would land in
        // previous() and a drop(1) loop would match itself
        // (.252 lesson).
        val current = Changelog.ENTRIES.first { it.version == "1.0.267" }
        val third = current.sections[0].lines[2]
        for (older in Changelog.ENTRIES.filter { it.version != "1.0.267" }) {
            val olderThird = older.sections[0].lines.getOrNull(2)
            assertFalse("third line collides with ${older.version}", olderThird == third)
        }
    }

    @Test
    fun entry266RenderingNailUnchanged() {
        // The v1.0.266 nail stays at its published numbers
        // (267 / 1169 / 1877) — a roll must never rewrite an old
        // entry's own words.
        val entry = Changelog.ENTRIES.first { it.version == "1.0.266" }
        val line = entry.sections[0].lines[3]
        assertTrue(line.startsWith("更新記錄 1.0.0 至本版共 267 條"))
        assertTrue(line.contains("譯表 1169 條"))
        assertTrue(line.contains("全量測試 1877 例"))
        assertTrue(entry.sections[0].lines[0].startsWith("M3E 第一版"))
    }

    @Test
    fun scanPageCopyKeysStillTranslated() {
        // The scan page rewrite changes implementation only: its
        // user-facing copy stays the same table keys in all three
        // languages, so no label was renamed or dropped.
        assertEquals("识别QR", tr("識別QR", simp))
        assertEquals("Scan QR", tr("識別QR", en))
        assertEquals("连续扫描", tr("連續掃描", simp))
        assertEquals("Continuous scan", tr("連續掃描", en))
        assertEquals("手电筒", tr("手電筒", simp))
        assertEquals("Torch", tr("手電筒", en))
        assertEquals("相册导入", tr("相冊導入", simp))
        assertEquals("Gallery import", tr("相冊導入", en))
        assertEquals("太暗了，开手电筒看得更清", tr("太暗了，開手電筒看得更清", simp))
        assertTrue(tr("太暗了，開手電筒看得更清", en).startsWith("Too dark"))
    }
}
