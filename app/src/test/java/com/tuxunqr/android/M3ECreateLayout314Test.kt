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
 * Layout beautification round, second leg (v1.0.314): create page
 * layout — the top section gains a small group title (the reused
 * "內容" key) over the type chips, the batch switch and the file
 * import; the form gathers into a group card titled with the
 * current type's name; the preview options gather into group cards
 * (appearance in one, save size + barcode height in another, same
 * card again in the batch results); the loose 24dp rhythm and the
 * two stray 20dp gaps tighten to a uniform 16dp. Layout and style
 * only: form contents, validation, batch generation, drafts and
 * templates, encryption, behaviour, callbacks, copy, haptics and
 * data are all unchanged, the classic create page is untouched,
 * every other page is untouched. This file pins what the JVM suite
 * can reach (changelog, the >= table guard, the three-language
 * rendering, the group-title keys, guide / FAQ counts), and the
 * source-level pins (the group titles and cards, the tightened
 * rhythm, the untouched classic layout and production tree) live
 * in hidden/sweep314.py and hidden/i18n314_audit.py.
 *
 * Layout round (.320): >= guard (1385), non-closing version.
 */
class M3ECreateLayout314Test {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    // ---------- version / table / changelog ----------

    @Test
    fun changelog315Continuous() {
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
    fun tableHasAtLeast1361Keys() {
        // 1357 (v1.0.313) + 4 new v1.0.314 changelog lines: the
        // section title "製作" is reused; the four lines are new.
        // Only the signature line is reused, so it adds nothing.
        // Layout round (.320): >= guard (1385), non-closing version.
        assertTrue(AppStrings.TABLE.size >= 1385)
    }

    @Test
    fun entry314RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.314" }
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("制作", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第四十八版：制作页排版美化"))
        assertTrue(simpSections[0].lines[1].startsWith("只动排版与样式层"))
        assertTrue(simpSections[0].lines[2].startsWith("排版布局美化轮第二版"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 315 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals("Create", enSections[0].title)
        assertEquals(
            "M3E, forty-eighth version: create page layout beautified — group titles added to the top section, the form and the preview options gathered into group cards, and the loose 24dp rhythm tightened to 16dp.",
            enSections[0].lines[0]
        )
        assertEquals(
            "Layout and style only: form contents, validation, batch generation, drafts and templates, encryption, behaviour, callbacks, copy, haptics and data are all unchanged; the classic create page is untouched; every other page is untouched; no data migration, nothing deleted.",
            enSections[0].lines[1]
        )
        assertEquals(
            "Layout beautification round, second version: v1.0.314, the create page, has shipped; next is v1.0.315, the result page (closing version).",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 315 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1361 keys; all 2219 tests pass with no regressions",
            enSections[0].lines[3]
        )
        for (section in current.sections) {
            assertTrue(tr(section.title, trad) in AppStrings.TABLE)
            for (line in section.lines) {
                assertTrue("v1.0.314 line is not a table key: $line", line in AppStrings.TABLE)
            }
        }
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // line would be swallowed). .314 is current, so it is
        // not in previous() — but the filter is written anyway,
        // so this loop keeps passing when the next version
        // lands (.252 lesson, applied here from the start).
        val thirdLine = current.sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.314" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.314 line 3 duplicates ${entry.version}",
                other == thirdLine
            )
        }
        // The .313 entry's counts stay pinned at its own version.
        val prev = Changelog.ENTRIES.first { it.version == "1.0.313" }
        assertTrue(prev.sections[0].lines[3].contains("314 條"))
        assertTrue(prev.sections[0].lines[3].contains("1357 條"))
        assertTrue(prev.sections[0].lines[3].contains("2211 例"))
    }

    @Test
    fun entry314ThirdLineIsUnique() {
        val third = Changelog.ENTRIES.first { it.version == "1.0.314" }
            .sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.314" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.314 line 3 duplicates ${entry.version}",
                other == third
            )
        }
    }

    @Test
    fun entry313RenderingNailUnchanged() {
        val prev = Changelog.ENTRIES.first { it.version == "1.0.313" }
        val line = prev.sections[0].lines[3]
        assertTrue(line.startsWith("更新記錄 1.0.0 至本版共 314 條"))
        assertTrue(line.contains("譯表 1357 條"))
        assertTrue(line.contains("全量測試 2211 例"))
        assertTrue(prev.sections[0].lines[0].startsWith("M3E 第四十七版"))
        // The layout round's legs are pinned as a set, so a
        // roll that rewrites one leg shows up here.
        val leg312 = Changelog.ENTRIES.first { it.version == "1.0.312" }
        assertTrue(leg312.sections[0].lines[3].contains("313 條"))
        assertTrue(leg312.sections[0].lines[3].contains("1353 條"))
        assertTrue(leg312.sections[0].lines[3].contains("2203 例"))
        val leg313 = Changelog.ENTRIES.first { it.version == "1.0.313" }
        assertTrue(leg313.sections[0].lines[3].contains("314 條"))
        assertTrue(leg313.sections[0].lines[3].contains("1357 條"))
        assertTrue(leg313.sections[0].lines[3].contains("2211 例"))
        val leg314 = Changelog.ENTRIES.first { it.version == "1.0.314" }
        assertTrue(leg314.sections[0].lines[3].contains("315 條"))
        assertTrue(leg314.sections[0].lines[3].contains("1361 條"))
        assertTrue(leg314.sections[0].lines[3].contains("2219 例"))
    }

    // ---------- i18n: group titles + missing-key fallback ----------

    @Test
    fun createGroupTitleKeysRender() {
        // The top group title above the type chips reuses the
        // existing "內容" key (no new key spent, the +4 roll
        // stays intact) — it must render in all three languages.
        assertTrue("內容" in AppStrings.TABLE)
        assertEquals("內容", tr("內容", trad))
        assertEquals("内容", tr("內容", simp))
        assertEquals("Content", tr("內容", en))
        // The .314 section title is the reused "製作" key.
        assertTrue("製作" in AppStrings.TABLE)
        assertEquals("制作", tr("製作", simp))
        assertEquals("Create", tr("製作", en))
        // The three older group titles on the page keep rendering
        // in all three languages — the new cards group under them.
        assertTrue("常用模板" in AppStrings.TABLE)
        assertEquals("常用模板", tr("常用模板", simp))
        assertEquals("Common templates", tr("常用模板", en))
        assertTrue("保存尺寸（像素）" in AppStrings.TABLE)
        assertEquals("保存尺寸（像素）", tr("保存尺寸（像素）", simp))
        assertEquals("Save size (pixels)", tr("保存尺寸（像素）", en))
        assertTrue("條碼高度" in AppStrings.TABLE)
        assertEquals("条码高度", tr("條碼高度", simp))
        assertEquals("Barcode height", tr("條碼高度", en))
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
