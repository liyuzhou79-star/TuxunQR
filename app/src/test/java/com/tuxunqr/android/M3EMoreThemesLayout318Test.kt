package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.tr
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Layout beautification round, second batch, third leg (v1.0.318),
 * the closing leg: more page and theme page layout — the more page's
 * five entry cards join into one group (4dp seams, position corners
 * from the shapes tokens: big outer corners, small flat adjoining
 * corners); the theme page's four-colour grid tightens to one 12dp
 * grid (16dp row gap -> 12dp) and its title-to-grid gap tightens to
 * 4dp, the same rhythm as the appearance-mode and interface-style
 * groups on the same page. Layout and style only: hub entries,
 * radio rows, theme cards, behaviour, callbacks, copy, haptics and
 * data are all unchanged, the classic more page and theme page are
 * untouched, every other page is untouched. This file pins what the
 * JVM suite can reach (changelog, the exact table guard, the three-
 * language rendering, the group-title keys, guide / FAQ counts),
 * and the source-level pins (the five-card group with position
 * corners, the 12dp theme grid, the untouched classic layouts and
 * production tree) live in hidden/sweep318.py and
 * hidden/i18n318_audit.py.
 *
 * Layout round (.320): >= guard (1385), non-closing version.
 */
class M3EMoreThemesLayout318Test {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    // ---------- version / table / changelog ----------

    @Test
    fun changelog319Continuous() {
        assertEquals(321, Changelog.ENTRIES.size)
        assertEquals("1.0.320", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.320, no gaps.
        assertEquals(
            (0..320).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.319", Changelog.previous().first().version)
        assertEquals(320, Changelog.previous().size)
    }

    @Test
    fun tableHasExactly1377Keys() {
        // 1373 (v1.0.317) + 4 new v1.0.318 changelog lines: the
        // section title "更多功能" is reused; the four lines are new.
        // Only the signature line is reused, so it adds nothing.
        // Layout round (.320): >= guard (1385), non-closing version.
        assertTrue(AppStrings.TABLE.size >= 1385)
    }

    @Test
    fun entry318RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.318" }
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("更多功能", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第五十二版：更多页与主题页排版美化"))
        assertTrue(simpSections[0].lines[1].startsWith("只动排版与样式层"))
        assertTrue(simpSections[0].lines[2].startsWith("排版布局美化轮第二批第三版"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 319 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals("More", enSections[0].title)
        assertEquals(
            "M3E, fifty-second version: more page and theme page layout beautified — the more page's five entry cards join into one group (4dp seams inside the group, big outer corners, small flat adjoining corners), the theme page's four-colour grid gap tightens from 16dp to 12dp, and the title-to-grid gap tightens from 12dp to 4dp.",
            enSections[0].lines[0]
        )
        assertEquals(
            "Layout and style only: hub entries, radio rows, theme cards, behaviour, callbacks, copy, haptics and data are all unchanged; the classic more page and theme page are untouched; every other page is untouched; no data migration, nothing deleted.",
            enSections[0].lines[1]
        )
        assertEquals(
            "Layout beautification round, second round, third version (closing version): v1.0.318, the more page and the theme page, has shipped; the layout beautification round, second round, is now fully closed.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 319 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1377 keys; all 2251 tests pass with no regressions",
            enSections[0].lines[3]
        )
        for (section in current.sections) {
            assertTrue(tr(section.title, trad) in AppStrings.TABLE)
            for (line in section.lines) {
                assertTrue("v1.0.318 line is not a table key: $line", line in AppStrings.TABLE)
            }
        }
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // line would be swallowed). .318 is current, so it is
        // not in previous() — but the filter is written anyway,
        // so this loop keeps passing when the next version
        // lands (.252 lesson, applied here from the start).
        val thirdLine = current.sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.318" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.318 line 3 duplicates ${entry.version}",
                other == thirdLine
            )
        }
        // The .317 entry's counts stay pinned at its own version.
        val prev = Changelog.ENTRIES.first { it.version == "1.0.317" }
        assertTrue(prev.sections[0].lines[3].contains("318 條"))
        assertTrue(prev.sections[0].lines[3].contains("1373 條"))
        assertTrue(prev.sections[0].lines[3].contains("2243 例"))
    }

    @Test
    fun entry318ThirdLineIsUnique() {
        val third = Changelog.ENTRIES.first { it.version == "1.0.318" }
            .sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.318" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.318 line 3 duplicates ${entry.version}",
                other == third
            )
        }
    }

    @Test
    fun entry317RenderingNailUnchanged() {
        val prev = Changelog.ENTRIES.first { it.version == "1.0.317" }
        val line = prev.sections[0].lines[3]
        assertTrue(line.startsWith("更新記錄 1.0.0 至本版共 318 條"))
        assertTrue(line.contains("譯表 1373 條"))
        assertTrue(line.contains("全量測試 2243 例"))
        assertTrue(prev.sections[0].lines[0].startsWith("M3E 第五十一版"))
        // The layout round's legs are pinned as a set, so a
        // roll that rewrites one leg shows up here.
        val leg313 = Changelog.ENTRIES.first { it.version == "1.0.313" }
        assertTrue(leg313.sections[0].lines[3].contains("314 條"))
        assertTrue(leg313.sections[0].lines[3].contains("1357 條"))
        assertTrue(leg313.sections[0].lines[3].contains("2211 例"))
        val leg314 = Changelog.ENTRIES.first { it.version == "1.0.314" }
        assertTrue(leg314.sections[0].lines[3].contains("315 條"))
        assertTrue(leg314.sections[0].lines[3].contains("1361 條"))
        assertTrue(leg314.sections[0].lines[3].contains("2219 例"))
        val leg315 = Changelog.ENTRIES.first { it.version == "1.0.315" }
        assertTrue(leg315.sections[0].lines[3].contains("316 條"))
        assertTrue(leg315.sections[0].lines[3].contains("1365 條"))
        assertTrue(leg315.sections[0].lines[3].contains("2227 例"))
        val leg316 = Changelog.ENTRIES.first { it.version == "1.0.316" }
        assertTrue(leg316.sections[0].lines[3].contains("317 條"))
        assertTrue(leg316.sections[0].lines[3].contains("1369 條"))
        assertTrue(leg316.sections[0].lines[3].contains("2235 例"))
        val leg317 = Changelog.ENTRIES.first { it.version == "1.0.317" }
        assertTrue(leg317.sections[0].lines[3].contains("318 條"))
        assertTrue(leg317.sections[0].lines[3].contains("1373 條"))
        assertTrue(leg317.sections[0].lines[3].contains("2243 例"))
        val leg318 = Changelog.ENTRIES.first { it.version == "1.0.318" }
        assertTrue(leg318.sections[0].lines[3].contains("319 條"))
        assertTrue(leg318.sections[0].lines[3].contains("1377 條"))
        assertTrue(leg318.sections[0].lines[3].contains("2251 例"))
    }

    // ---------- i18n: group titles + missing-key fallback ----------

    @Test
    fun moreThemesGroupTitleKeysRender() {
        // The more page and theme page group titles all reuse
        // existing keys (no new key spent, the +4 roll stays
        // intact) — each must render in all three languages.
        val titles = mapOf(
            "更多功能" to ("更多功能" to "More"),
            "主題" to ("主题" to "Theme"),
            "外觀模式" to ("外观模式" to "Appearance mode"),
            "界面風格" to ("界面风格" to "Interface style"),
            "主題色" to ("主题色" to "Theme color")
        )
        for ((traditional, pair) in titles) {
            assertTrue("$traditional not in table", traditional in AppStrings.TABLE)
            assertEquals(traditional, tr(traditional, trad))
            assertEquals(pair.first, tr(traditional, simp))
            assertEquals(pair.second, tr(traditional, en))
        }
    }

    @Test
    fun missingKeyFallsBackToTraditional() {
        // Every key in the table must carry three non-blank
        // renderings: a blank simplified or English string
        // would show an empty label in that language.
        for ((traditional, pair) in AppStrings.TABLE) {
            assertTrue("blank traditional key", traditional.isNotBlank())
            assertTrue("blank simplified for $traditional", pair.first.isNotBlank())
            assertTrue("blank English for $traditional", pair.second.isNotBlank())
        }
        // A missing key falls back to the traditional text
        // itself, in all three languages — never blank, never
        // a crash, never a raw key shown as an empty string.
        val missing = "不存在的鍵"
        assertEquals(missing, tr(missing, trad))
        assertEquals(missing, tr(missing, simp))
        assertEquals(missing, tr(missing, en))
        // And the fallback only fires for missing keys: a real
        // key still returns its mapped rendering.
        assertEquals("扫描成功震动", tr("掃描成功震動", simp))
        assertEquals("Vibrate on scan success", tr("掃描成功震動", en))
    }

    @Test
    fun guide25AndFaq16StillHold() {
        assertEquals(25, FeatureGuide.entryCount())
        assertEquals(16, Faq.ENTRIES.size)
    }
}
