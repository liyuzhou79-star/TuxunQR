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
 * Layout beautification round, third batch, second leg (v1.0.320):
 * FAQ page and feature-guide page layout — the FAQ's sixteen
 * questions gather into the guide page's four themed groups
 * （掃描／製作／歷史／其他， each with a small group title, 4dp
 * seams inside the group, big outer corners, small flat adjoining
 * corners); the feature guide's four group titles switch from the
 * medium style to the small style and its entries join into group
 * cards with the same position corners. Layout and style only:
 * question cards, guide entries, behaviour, callbacks, copy,
 * haptics and data are all unchanged, the classic FAQ page and
 * feature-guide page are untouched, every other page is
 * untouched. This file pins what the JVM suite can reach
 * (changelog, the >= table guard, the three-language rendering,
 * the reused group-title keys, guide / FAQ counts), and the
 * source-level pins (the four FAQ groups with position corners,
 * the guide titles and 4dp seams, the untouched classic layouts
 * and production tree) live in hidden/sweep320.py and
 * hidden/i18n320_audit.py.
 *
 * Layout round (.326): >= guard (1412), non-closing version.
 */
class M3EFaqGuideLayout320Test {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    // ---------- version / table / changelog ----------

    @Test
    fun changelog321Continuous() {
        assertEquals(327, Changelog.ENTRIES.size)
        assertEquals("1.0.326", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.326, no gaps.
        assertEquals(
            (0..326).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.325", Changelog.previous().first().version)
        assertEquals(326, Changelog.previous().size)
    }

    @Test
    fun tableHasAtLeast1385Keys() {
        // 1381 (v1.0.319) + 4 new v1.0.320 changelog lines: the
        // section title "常見問題" is reused; the four lines are new.
        // Only the signature line is reused, so it adds nothing.
        // Layout round (.326): >= guard (1412), non-closing version.
        assertTrue(AppStrings.TABLE.size >= 1412)
    }

    @Test
    fun entry320RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.320" }
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("常见问题", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第五十四版：常见问题／功能导览页排版美化"))
        assertTrue(simpSections[0].lines[1].startsWith("只动排版与样式层"))
        assertTrue(simpSections[0].lines[2].startsWith("排版布局美化轮第三批第二版"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 321 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals("FAQ", enSections[0].title)
        assertEquals(
            "M3E, fifty-fourth version: FAQ and feature-guide pages layout beautified — the FAQ's sixteen questions gather into four themed groups (Scan / Create / History / More, each with a small group title, 4dp seams inside the group, big outer corners, small flat adjoining corners), the feature guide's four group titles switch to the small style, and its entries join into group cards.",
            enSections[0].lines[0]
        )
        assertEquals(
            "Layout and style only: question cards, guide entries, behaviour, callbacks, copy, haptics and data are all unchanged; the classic FAQ page and feature-guide page are untouched; every other page is untouched; no data migration, nothing deleted.",
            enSections[0].lines[1]
        )
        assertEquals(
            "Layout beautification round, third round, second version: v1.0.320, the FAQ and feature-guide pages, has shipped; next is v1.0.321, the scan page (closing version).",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 321 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1385 keys; all 2267 tests pass with no regressions",
            enSections[0].lines[3]
        )
        for (section in current.sections) {
            assertTrue(tr(section.title, trad) in AppStrings.TABLE)
            for (line in section.lines) {
                assertTrue("v1.0.320 line is not a table key: $line", line in AppStrings.TABLE)
            }
        }
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // line would be swallowed). .320 is current, so it is
        // not in previous() — but the filter is written anyway,
        // so this loop keeps passing when the next version
        // lands (.252 lesson, applied here from the start).
        val thirdLine = current.sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.320" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.320 line 3 duplicates ${entry.version}",
                other == thirdLine
            )
        }
        // The .319 entry's counts stay pinned at its own version.
        val prev = Changelog.ENTRIES.first { it.version == "1.0.319" }
        assertTrue(prev.sections[0].lines[3].contains("320 條"))
        assertTrue(prev.sections[0].lines[3].contains("1381 條"))
        assertTrue(prev.sections[0].lines[3].contains("2259 例"))
    }

    @Test
    fun entry320ThirdLineIsUnique() {
        val third = Changelog.ENTRIES.first { it.version == "1.0.320" }
            .sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.320" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.320 line 3 duplicates ${entry.version}",
                other == third
            )
        }
    }

    @Test
    fun entry319RenderingNailUnchanged() {
        val prev = Changelog.ENTRIES.first { it.version == "1.0.319" }
        val line = prev.sections[0].lines[3]
        assertTrue(line.startsWith("更新記錄 1.0.0 至本版共 320 條"))
        assertTrue(line.contains("譯表 1381 條"))
        assertTrue(line.contains("全量測試 2259 例"))
        assertTrue(prev.sections[0].lines[0].startsWith("M3E 第五十三版"))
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
        val leg319 = Changelog.ENTRIES.first { it.version == "1.0.319" }
        assertTrue(leg319.sections[0].lines[3].contains("320 條"))
        assertTrue(leg319.sections[0].lines[3].contains("1381 條"))
        assertTrue(leg319.sections[0].lines[3].contains("2259 例"))
        val leg320 = Changelog.ENTRIES.first { it.version == "1.0.320" }
        assertTrue(leg320.sections[0].lines[3].contains("321 條"))
        assertTrue(leg320.sections[0].lines[3].contains("1385 條"))
        assertTrue(leg320.sections[0].lines[3].contains("2267 例"))
    }

    // ---------- i18n: reused titles + missing-key fallback ----------

    @Test
    fun faqGuideGroupTitlesRender() {
        // The FAQ groups reuse the guide page's four group-title
        // keys and the changelog section reuses "常見問題" (no new
        // key spent, the +4 roll stays intact) — each must render
        // in all three languages.
        val titles = mapOf(
            "掃描" to ("扫描" to "Scan"),
            "製作" to ("制作" to "Create"),
            "歷史" to ("历史" to "History"),
            "其他" to ("其他" to "More"),
            "常見問題" to ("常见问题" to "FAQ")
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
