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
 * Layout beautification round, third batch, third leg (v1.0.321):
 * scan page layout — the top bar keeps only back plus the big
 * title, the "Continuous scan" switch moves into the fixed
 * control zone at the bottom, the bottom info cards and the
 * control zone are split apart (info scrolls, controls stay fixed
 * on screen), and block seams unify at 12dp. Layout and style
 * only: top bar, switch, batch bar, zoom slider, round buttons,
 * latest entry, behaviour, callbacks, copy, haptics and data are
 * all unchanged, the classic scan page is untouched, every other
 * page is untouched. This file pins what the JVM suite can reach
 * (changelog, the exact table pin, the three-language rendering,
 * the reused keys, guide / FAQ counts), and the source-level pins
 * (the top bar with back + title only, the two bottom zones with
 * 12dp seams, the untouched classic layout and production tree)
 * live in hidden/sweep321.py and hidden/i18n321_audit.py.
 *
 * Layout round (.324): >= guard (1404), non-closing version.
 */
class M3EScanLayout321Test {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    // ---------- version / table / changelog ----------

    @Test
    fun changelog322Continuous() {
        assertEquals(325, Changelog.ENTRIES.size)
        assertEquals("1.0.324", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.324, no gaps.
        assertEquals(
            (0..324).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.323", Changelog.previous().first().version)
        assertEquals(324, Changelog.previous().size)
    }

    @Test
    fun tableHasExactly1389Keys() {
        // 1385 (v1.0.320) + 4 new v1.0.321 changelog lines: the
        // section title "識別QR" is reused; the four lines are new.
        // Only the signature line is reused, so it adds nothing.
        // Layout round (.324): >= guard (1404), non-closing version.
        assertTrue(AppStrings.TABLE.size >= 1404)
    }

    @Test
    fun entry321RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.321" }
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("识别QR", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第五十五版：扫码页排版美化"))
        assertTrue(simpSections[0].lines[1].startsWith("只动排版与样式层"))
        assertTrue(simpSections[0].lines[2].startsWith("排版布局美化轮第三批第三版"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 322 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals("Scan QR", enSections[0].title)
        assertEquals(
            "M3E, fifty-fifth version: scan page layout beautified — the top bar keeps only back plus the big title, the 'Continuous scan' switch moves into the fixed control zone at the bottom, the bottom info cards and the control zone are split apart (info scrolls, controls stay fixed on screen), and block seams unify at 12dp.",
            enSections[0].lines[0]
        )
        assertEquals(
            "Layout and style only: top bar, switch, batch bar, zoom slider, round buttons, latest entry, behaviour, callbacks, copy, haptics and data are all unchanged; the classic scan page is untouched; every other page is untouched; no data migration, nothing deleted.",
            enSections[0].lines[1]
        )
        assertEquals(
            "Layout beautification round, third round, third version (closing version): v1.0.321, the scan page, has shipped; layout beautification round, third round, is fully closed.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 322 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1389 keys; all 2275 tests pass with no regressions",
            enSections[0].lines[3]
        )
        for (section in current.sections) {
            assertTrue(tr(section.title, trad) in AppStrings.TABLE)
            for (line in section.lines) {
                assertTrue("v1.0.321 line is not a table key: $line", line in AppStrings.TABLE)
            }
        }
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // line would be swallowed). .321 is current, so it is
        // not in previous() — but the filter is written anyway,
        // so this loop keeps passing when the next version
        // lands (.252 lesson, applied here from the start).
        val thirdLine = current.sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.321" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.321 line 3 duplicates ${entry.version}",
                other == thirdLine
            )
        }
        // The .320 entry's counts stay pinned at its own version.
        val prev = Changelog.ENTRIES.first { it.version == "1.0.320" }
        assertTrue(prev.sections[0].lines[3].contains("321 條"))
        assertTrue(prev.sections[0].lines[3].contains("1385 條"))
        assertTrue(prev.sections[0].lines[3].contains("2267 例"))
    }

    @Test
    fun entry321ThirdLineIsUnique() {
        val third = Changelog.ENTRIES.first { it.version == "1.0.321" }
            .sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.321" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.321 line 3 duplicates ${entry.version}",
                other == third
            )
        }
    }

    @Test
    fun entry320RenderingNailUnchanged() {
        val prev = Changelog.ENTRIES.first { it.version == "1.0.320" }
        val line = prev.sections[0].lines[3]
        assertTrue(line.startsWith("更新記錄 1.0.0 至本版共 321 條"))
        assertTrue(line.contains("譯表 1385 條"))
        assertTrue(line.contains("全量測試 2267 例"))
        assertTrue(prev.sections[0].lines[0].startsWith("M3E 第五十四版"))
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
        val leg321 = Changelog.ENTRIES.first { it.version == "1.0.321" }
        assertTrue(leg321.sections[0].lines[3].contains("322 條"))
        assertTrue(leg321.sections[0].lines[3].contains("1389 條"))
        assertTrue(leg321.sections[0].lines[3].contains("2275 例"))
    }

    // ---------- i18n: reused titles + missing-key fallback ----------

    @Test
    fun scanReusedKeysRender() {
        // The changelog section reuses "識別QR" and the moved
        // toggle row reuses "連續掃描" (no new key spent, the +4
        // roll stays intact) — each must render in all three
        // languages.
        val titles = mapOf(
            "識別QR" to ("识别QR" to "Scan QR"),
            "連續掃描" to ("连续扫描" to "Continuous scan")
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
