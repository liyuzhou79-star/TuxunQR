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
 * Layout beautification round (v1.0.322): fullscreen code view and
 * multi-code pick layer layout — the fullscreen viewer's close
 * button and bottom hint now sit on a translucent scrim (white
 * text on the white code image is no longer invisible), and the
 * pick layer's cancel button gets the same scrim. Layout and
 * style only: close button, hint line, cancel button, behaviour,
 * callbacks, copy, haptics and data are all unchanged, every other
 * page is untouched. This file pins what the JVM suite can reach
 * (changelog, the >= table guard, the three-language rendering,
 * the reused keys, guide / FAQ counts), and the source-level pins
 * (the close scrim disc, the hint chip, the cancel scrim, the
 * untouched zoom/pan wiring and markers, the untouched classic
 * layouts and production tree) live in hidden/sweep322.py and
 * hidden/i18n322_audit.py.
 *
 * Layout round (.325): >= guard (1408), non-closing version.
 */
class M3ECodeFullscreenPickLayout322Test {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    // ---------- version / table / changelog ----------

    @Test
    fun changelog323Continuous() {
        assertEquals(326, Changelog.ENTRIES.size)
        assertEquals("1.0.325", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.325, no gaps.
        assertEquals(
            (0..325).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.324", Changelog.previous().first().version)
        assertEquals(325, Changelog.previous().size)
    }

    @Test
    fun tableHasAtLeast1393Keys() {
        // 1389 (v1.0.321) + 4 new v1.0.322 changelog lines: the
        // section title "識別QR" is reused; the four lines are new.
        // Only the signature line is reused, so it adds nothing.
        // Layout round (.325): >= guard (1408), non-closing version.
        assertTrue(AppStrings.TABLE.size >= 1408)
    }

    @Test
    fun entry322RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.322" }
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("识别QR", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第五十六版：码图全屏页与多码点选层排版美化"))
        assertTrue(simpSections[0].lines[1].startsWith("只动排版与样式层"))
        assertTrue(simpSections[0].lines[2].startsWith("排版布局美化轮：.322"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 323 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals("Scan QR", enSections[0].title)
        assertEquals(
            "M3E, fifty-sixth version: fullscreen code view and multi-code pick layer layout beautified — the fullscreen viewer's close button and bottom hint now sit on a translucent scrim (white text on the white code image is no longer invisible), and the pick layer's cancel button gets the same scrim.",
            enSections[0].lines[0]
        )
        assertEquals(
            "Layout and style only: close button, hint line, cancel button, behaviour, callbacks, copy, haptics and data are all unchanged; every other page is untouched; no data migration, nothing deleted.",
            enSections[0].lines[1]
        )
        assertEquals(
            "Layout beautification round: v1.0.322, the fullscreen code view and multi-code pick layer, has shipped.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 323 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1393 keys; all 2283 tests pass with no regressions",
            enSections[0].lines[3]
        )
        for (section in current.sections) {
            assertTrue(tr(section.title, trad) in AppStrings.TABLE)
            for (line in section.lines) {
                assertTrue("v1.0.322 line is not a table key: $line", line in AppStrings.TABLE)
            }
        }
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // line would be swallowed). .322 is current, so it is
        // not in previous() — but the filter is written anyway,
        // so this loop keeps passing when the next version
        // lands (.252 lesson, applied here from the start).
        val thirdLine = current.sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.322" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.322 line 3 duplicates ${entry.version}",
                other == thirdLine
            )
        }
        // The .321 entry's counts stay pinned at its own version.
        val prev = Changelog.ENTRIES.first { it.version == "1.0.321" }
        assertTrue(prev.sections[0].lines[3].contains("322 條"))
        assertTrue(prev.sections[0].lines[3].contains("1389 條"))
        assertTrue(prev.sections[0].lines[3].contains("2275 例"))
    }

    @Test
    fun entry322ThirdLineIsUnique() {
        val third = Changelog.ENTRIES.first { it.version == "1.0.322" }
            .sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.322" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.322 line 3 duplicates ${entry.version}",
                other == third
            )
        }
    }

    @Test
    fun entry321RenderingNailUnchanged() {
        val prev = Changelog.ENTRIES.first { it.version == "1.0.321" }
        val line = prev.sections[0].lines[3]
        assertTrue(line.startsWith("更新記錄 1.0.0 至本版共 322 條"))
        assertTrue(line.contains("譯表 1389 條"))
        assertTrue(line.contains("全量測試 2275 例"))
        assertTrue(prev.sections[0].lines[0].startsWith("M3E 第五十五版"))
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
        val leg322 = Changelog.ENTRIES.first { it.version == "1.0.322" }
        assertTrue(leg322.sections[0].lines[3].contains("323 條"))
        assertTrue(leg322.sections[0].lines[3].contains("1393 條"))
        assertTrue(leg322.sections[0].lines[3].contains("2283 例"))
    }

    // ---------- i18n: reused titles + missing-key fallback ----------

    @Test
    fun fullscreenPickReusedKeysRender() {
        // The changelog section reuses "識別QR" and the changed
        // chrome reuses "關閉", "取消" and the fullscreen hint
        // line (no new key spent, the +4 roll stays intact) —
        // each must render in all three languages.
        val titles = mapOf(
            "識別QR" to ("识别QR" to "Scan QR"),
            "關閉" to ("关闭" to "Close"),
            "取消" to ("取消" to "Cancel"),
            "雙指捏合縮放，拖動查看，雙擊恢復" to
                ("双指捏合缩放，拖动查看，双击恢复" to "Pinch to zoom, drag to look around, double-tap to reset")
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
