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
 * Layout beautification round (v1.0.323): login authorisation
 * explainer page layout — the title zone's two lines close to a
 * 4dp seam, the two explainer cards join into one group (4dp
 * inside, positional corners), the button group counts its
 * spacing once (4dp inside, no per-button padding), and the
 * page footer closes to 16dp. Layout and style only: title
 * zone, explainer cards, button group, footer, behaviour,
 * callbacks, copy, haptics and data are all unchanged, the
 * classic page is untouched, every other page is untouched.
 * This file pins what the JVM suite can reach (changelog, the
 * >= table guard, the three-language rendering, the reused
 * keys, guide / FAQ counts), and the source-level pins (the
 * title seam, the explainer group shapes, the button group
 * seam, the footer, the untouched classic layout and
 * production tree) live in hidden/sweep323.py and
 * hidden/i18n323_audit.py.
 *
 * Layout round (.324): >= guard (1404), non-closing version.
 */
class M3ELoginAuthLayout323Test {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    // ---------- version / table / changelog ----------

    @Test
    fun changelog324Continuous() {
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
    fun tableHasAtLeast1397Keys() {
        // 1393 (v1.0.322) + 4 new v1.0.323 changelog lines: the
        // section title "識別QR" is reused; the four lines are new.
        // Only the signature line is reused, so it adds nothing.
        // Layout round (.324): >= guard (1404), non-closing version.
        assertTrue(AppStrings.TABLE.size >= 1404)
    }

    @Test
    fun entry323RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.323" }
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("识别QR", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第五十七版：登录授权说明页排版美化"))
        assertTrue(simpSections[0].lines[1].startsWith("只动排版与样式层"))
        assertTrue(simpSections[0].lines[2].startsWith("排版布局美化轮：.323"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 324 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals("Scan QR", enSections[0].title)
        assertEquals(
            "M3E, fifty-seventh version: login authorisation explainer layout beautified — the title zone's two lines close to a 4dp seam, the two explainer cards join into one group (4dp inside, positional corners), the button group counts its spacing once (4dp inside), and the page footer closes to 16dp.",
            enSections[0].lines[0]
        )
        assertEquals(
            "Layout and style only: title zone, explainer cards, button group, page footer, behaviour, callbacks, copy, haptics and data are all unchanged; the classic login authorisation page is untouched; every other page is untouched; no data migration, nothing deleted.",
            enSections[0].lines[1]
        )
        assertEquals(
            "Layout beautification round: v1.0.323, the login authorisation explainer page, has shipped.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 324 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1397 keys; all 2291 tests pass with no regressions",
            enSections[0].lines[3]
        )
        for (section in current.sections) {
            assertTrue(tr(section.title, trad) in AppStrings.TABLE)
            for (line in section.lines) {
                assertTrue("v1.0.323 line is not a table key: $line", line in AppStrings.TABLE)
            }
        }
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // line would be swallowed). .323 is current, so it is
        // not in previous() — but the filter is written anyway,
        // so this loop keeps passing when the next version
        // lands (.252 lesson, applied here from the start).
        val thirdLine = current.sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.323" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.323 line 3 duplicates ${entry.version}",
                other == thirdLine
            )
        }
        // The .322 entry's counts stay pinned at its own version.
        val prev = Changelog.ENTRIES.first { it.version == "1.0.322" }
        assertTrue(prev.sections[0].lines[3].contains("323 條"))
        assertTrue(prev.sections[0].lines[3].contains("1393 條"))
        assertTrue(prev.sections[0].lines[3].contains("2283 例"))
    }

    @Test
    fun entry323ThirdLineIsUnique() {
        val third = Changelog.ENTRIES.first { it.version == "1.0.323" }
            .sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.323" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.323 line 3 duplicates ${entry.version}",
                other == third
            )
        }
    }

    @Test
    fun entry322RenderingNailUnchanged() {
        val prev = Changelog.ENTRIES.first { it.version == "1.0.322" }
        val line = prev.sections[0].lines[3]
        assertTrue(line.startsWith("更新記錄 1.0.0 至本版共 323 條"))
        assertTrue(line.contains("譯表 1393 條"))
        assertTrue(line.contains("全量測試 2283 例"))
        assertTrue(prev.sections[0].lines[0].startsWith("M3E 第五十六版"))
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
        val leg323 = Changelog.ENTRIES.first { it.version == "1.0.323" }
        assertTrue(leg323.sections[0].lines[3].contains("324 條"))
        assertTrue(leg323.sections[0].lines[3].contains("1397 條"))
        assertTrue(leg323.sections[0].lines[3].contains("2291 例"))
    }

    // ---------- i18n: reused titles + missing-key fallback ----------

    @Test
    fun loginAuthReusedKeysRender() {
        // The changelog section reuses "識別QR" and the login
        // page reuses its own titles (no new key spent, the +4
        // roll stays intact) — each must render in all three
        // languages.
        val titles = mapOf(
            "識別QR" to ("识别QR" to "Scan QR"),
            "登錄授權碼" to ("登录授权码" to "Login authorisation code"),
            "為什麼辦不了" to ("为什么办不了" to "Why it can't be done"),
            "該怎麼辦" to ("该怎么办" to "What to do"),
            "原始內容" to ("原始内容" to "Original content"),
            "這條記錄" to ("这条记录" to "This entry"),
            "複製內容" to ("复制内容" to "Copy content"),
            "返回掃描" to ("返回扫描" to "Back to scan")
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
