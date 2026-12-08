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
 * Layout beautification round, third batch, first leg (v1.0.319):
 * permission page and first-launch theme page layout — the
 * permission page's six rows join into one group card (4dp seams,
 * position corners from the shapes tokens: big outer corners,
 * small flat adjoining corners); the first-launch theme page's
 * four-colour grid tightens to one 12dp grid (16dp row gap ->
 * 12dp) and its description-to-grid gap tightens to 16dp, the
 * same rhythm as the theme page grid on the settings side. Layout
 * and style only: permission rows, theme cards, behaviour,
 * callbacks, copy, haptics and data are all unchanged, the classic
 * permission page and first-launch theme page are untouched, every
 * other page is untouched. This file pins what the JVM suite can
 * reach (changelog, the >= table guard, the three-language
 * rendering, the reused title keys, guide / FAQ counts), and the
 * source-level pins (the six-row group with position corners, the
 * 12dp theme grid, the untouched classic layouts and production
 * tree) live in hidden/sweep319.py and hidden/i18n319_audit.py.
 *
 * Layout round (.319): >= guard (1381), non-closing version.
 */
class M3EPermissionsThemePickLayout319Test {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    // ---------- version / table / changelog ----------

    @Test
    fun changelog320Continuous() {
        assertEquals(320, Changelog.ENTRIES.size)
        assertEquals("1.0.319", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.319, no gaps.
        assertEquals(
            (0..319).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.318", Changelog.previous().first().version)
        assertEquals(319, Changelog.previous().size)
    }

    @Test
    fun tableHasAtLeast1381Keys() {
        // 1377 (v1.0.318) + 4 new v1.0.319 changelog lines: the
        // section title "權限" is reused; the four lines are new.
        // Only the signature line is reused, so it adds nothing.
        // Layout round (.319): >= guard (1381), non-closing version.
        assertTrue(AppStrings.TABLE.size >= 1381)
    }

    @Test
    fun entry319RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.319" }
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("权限", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第五十三版：权限页与首启主题页排版美化"))
        assertTrue(simpSections[0].lines[1].startsWith("只动排版与样式层"))
        assertTrue(simpSections[0].lines[2].startsWith("排版布局美化轮第三批第一版"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 320 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals("Permissions", enSections[0].title)
        assertEquals(
            "M3E, fifty-third version: permission page and first-launch theme page layout beautified — the permission page's six rows join into one group card (4dp seams inside the group, big outer corners, small flat adjoining corners), the first-launch theme page's four-colour grid gap tightens from 16dp to 12dp, and the description-to-grid gap tightens from 28dp to 16dp.",
            enSections[0].lines[0]
        )
        assertEquals(
            "Layout and style only: permission rows, theme cards, behaviour, callbacks, copy, haptics and data are all unchanged; the classic permission page and first-launch theme page are untouched; every other page is untouched; no data migration, nothing deleted.",
            enSections[0].lines[1]
        )
        assertEquals(
            "Layout beautification round, third round, first version: v1.0.319, the permission page and the first-launch theme page, has shipped; next is v1.0.320, the FAQ and feature-guide pages.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 320 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1381 keys; all 2259 tests pass with no regressions",
            enSections[0].lines[3]
        )
        for (section in current.sections) {
            assertTrue(tr(section.title, trad) in AppStrings.TABLE)
            for (line in section.lines) {
                assertTrue("v1.0.319 line is not a table key: $line", line in AppStrings.TABLE)
            }
        }
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // line would be swallowed). .319 is current, so it is
        // not in previous() — but the filter is written anyway,
        // so this loop keeps passing when the next version
        // lands (.252 lesson, applied here from the start).
        val thirdLine = current.sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.319" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.319 line 3 duplicates ${entry.version}",
                other == thirdLine
            )
        }
        // The .318 entry's counts stay pinned at its own version.
        val prev = Changelog.ENTRIES.first { it.version == "1.0.318" }
        assertTrue(prev.sections[0].lines[3].contains("319 條"))
        assertTrue(prev.sections[0].lines[3].contains("1377 條"))
        assertTrue(prev.sections[0].lines[3].contains("2251 例"))
    }

    @Test
    fun entry319ThirdLineIsUnique() {
        val third = Changelog.ENTRIES.first { it.version == "1.0.319" }
            .sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.319" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.319 line 3 duplicates ${entry.version}",
                other == third
            )
        }
    }

    @Test
    fun entry318RenderingNailUnchanged() {
        val prev = Changelog.ENTRIES.first { it.version == "1.0.318" }
        val line = prev.sections[0].lines[3]
        assertTrue(line.startsWith("更新記錄 1.0.0 至本版共 319 條"))
        assertTrue(line.contains("譯表 1377 條"))
        assertTrue(line.contains("全量測試 2251 例"))
        assertTrue(prev.sections[0].lines[0].startsWith("M3E 第五十二版"))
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
    }

    // ---------- i18n: reused titles + missing-key fallback ----------

    @Test
    fun permissionsThemePickKeysRender() {
        // The permission page and first-launch theme page titles
        // all reuse existing keys (no new key spent, the +4 roll
        // stays intact) — each must render in all three languages.
        val titles = mapOf(
            "權限" to ("权限" to "Permissions"),
            "先授權相機" to ("先授权相机" to "Allow the camera first"),
            "歡迎使用 TuxunQR" to ("欢迎使用 TuxunQR" to "Welcome to TuxunQR"),
            "開始使用" to ("开始使用" to "Get started")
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
