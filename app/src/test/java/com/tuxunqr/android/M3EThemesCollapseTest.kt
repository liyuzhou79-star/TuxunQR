package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.LanguageLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.275 — theme-page collapse fix, folded into the same version
 * as the sub-settings redraw (the user's real-device report on the
 * v1.0.274 theme page: under Follow system only 2 of the 4 theme
 * colours showed, Latest M3E could only be picked after switching
 * to light or dark, and the page snapped back folded after a tap).
 *
 * The fix itself is UI-level (ExpressiveThemesEnter no longer
 * drives layout through AnimatedVisibility) and is pinned by
 * hidden/i18n275_audit.py as source checks; this file pins what
 * the JVM suite can reach: the .275 entry carries the collapse-fix
 * wording in all three languages, and the .274 nail stays at its
 * published numbers.
 */
class M3EThemesCollapseTest {

    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    @Test
    fun entry275CarriesCollapseFixWordingAnd274NailUnchanged() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.275" }
        assertEquals("M3E", current.sections[0].title)
        assertEquals(5, current.sections[0].lines.size)
        // Third line is the collapse fix, in all three languages.
        assertTrue(current.sections[0].lines[2].startsWith("主題頁折疊修復"))
        val simpSections = Changelog.displaySections(current, simp)
        assertTrue(simpSections[0].lines[2].startsWith("主题页折叠修复"))
        assertTrue(simpSections[0].lines[2].contains("只改绘制、不改布局"))
        assertTrue(simpSections[0].lines[2].contains("不再缩回去"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertTrue(enSections[0].lines[2].startsWith("Theme page collapse fix"))
        assertTrue(enSections[0].lines[2].contains("only changes drawing, never layout"))
        assertTrue(enSections[0].lines[2].contains("no longer collapses"))
        for (line in current.sections[0].lines) {
            assertTrue("v1.0.275 line is not a table key: $line", line in AppStrings.TABLE)
        }
        // The v1.0.274 nail stays at its published numbers
        // (275 / 1201 / 1925) — a roll must never rewrite an old
        // entry's own words.
        val entry274 = Changelog.ENTRIES.first { it.version == "1.0.274" }
        val line274 = entry274.sections[0].lines[3]
        assertTrue(line274.startsWith("更新記錄 1.0.0 至本版共 275 條"))
        assertTrue(line274.contains("譯表 1201 條"))
        assertTrue(line274.contains("全量測試 1925 例"))
        assertTrue(entry274.sections[0].lines[0].startsWith("M3E 第九版"))
    }
}
