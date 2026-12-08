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
 * Layout beautification round, second batch, second leg (v1.0.317):
 * settings page layout — all seven groups' rows gather into group
 * cards through one shared row container (SettingsRowCard in
 * Common.kt, surfaceContainerLow, position corners from the shapes
 * tokens: big outer corners, small flat adjoining corners, 4dp
 * seams inside each group); the hub's seven entries join into one
 * group (4dp seams, position corners); the data page group titles
 * are unified on titleSmallEmphasized + primary; the title-to-first-
 * card, in-group, between-group and page-tail rhythm is 4 / 4 / 16 /
 * 16dp; the theme page colour grid is untouched (its 16dp grid gap
 * is the .318 closing leg's work). Layout and style only: switches,
 * radio rows, hub entries, theme rows, behaviour, callbacks, copy,
 * haptics and data are all unchanged, the classic settings pages are
 * untouched, every other page is untouched. This file pins what the
 * JVM suite can reach (changelog, the >= table guard, the three-
 * language rendering, the group-title keys, guide / FAQ counts),
 * and the source-level pins (the shared row container, the 43
 * carded rows, the tightened rhythm, the untouched classic layouts
 * and production tree) live in hidden/sweep317.py and
 * hidden/i18n317_audit.py.
 *
 * Layout round (.320): >= guard (1385), non-closing version.
 */
class M3ESettingsLayout317Test {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    // ---------- version / table / changelog ----------

    @Test
    fun changelog318Continuous() {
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
    fun tableHasAtLeast1373Keys() {
        // 1369 (v1.0.316) + 4 new v1.0.317 changelog lines: the
        // section title "設置" is reused; the four lines are new.
        // Only the signature line is reused, so it adds nothing.
        // Layout round (.320): >= guard (1385), non-closing version.
        assertTrue(AppStrings.TABLE.size >= 1385)
    }

    @Test
    fun entry317RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.317" }
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("设置", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第五十一版：设置页排版美化"))
        assertTrue(simpSections[0].lines[1].startsWith("只动排版与样式层"))
        assertTrue(simpSections[0].lines[2].startsWith("排版布局美化轮第二批第二版"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 318 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals("Settings", enSections[0].title)
        assertEquals(
            "M3E, fifty-first version: settings page layout beautified — all seven groups' rows gather into group cards (4dp seams inside the group, big outer corners, small flat adjoining corners), the hub's seven cards join into one group, and the data page group titles are unified on the emphasised type scale.",
            enSections[0].lines[0]
        )
        assertEquals(
            "Layout and style only: switches, radio rows, hub entries, theme rows, behaviour, callbacks, copy, haptics and data are all unchanged; the classic settings pages are untouched; every other page is untouched; no data migration, nothing deleted.",
            enSections[0].lines[1]
        )
        assertEquals(
            "Layout beautification round, second round, second version: v1.0.317, the settings page, has shipped; the next version is v1.0.318, the more page and the theme page (closing version).",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 318 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1373 keys; all 2243 tests pass with no regressions",
            enSections[0].lines[3]
        )
        for (section in current.sections) {
            assertTrue(tr(section.title, trad) in AppStrings.TABLE)
            for (line in section.lines) {
                assertTrue("v1.0.317 line is not a table key: $line", line in AppStrings.TABLE)
            }
        }
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // line would be swallowed). .317 is current, so it is
        // not in previous() — but the filter is written anyway,
        // so this loop keeps passing when the next version
        // lands (.252 lesson, applied here from the start).
        val thirdLine = current.sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.317" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.317 line 3 duplicates ${entry.version}",
                other == thirdLine
            )
        }
        // The .316 entry's counts stay pinned at its own version.
        val prev = Changelog.ENTRIES.first { it.version == "1.0.316" }
        assertTrue(prev.sections[0].lines[3].contains("317 條"))
        assertTrue(prev.sections[0].lines[3].contains("1369 條"))
        assertTrue(prev.sections[0].lines[3].contains("2235 例"))
    }

    @Test
    fun entry317ThirdLineIsUnique() {
        val third = Changelog.ENTRIES.first { it.version == "1.0.317" }
            .sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.317" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.317 line 3 duplicates ${entry.version}",
                other == third
            )
        }
    }

    @Test
    fun entry316RenderingNailUnchanged() {
        val prev = Changelog.ENTRIES.first { it.version == "1.0.316" }
        val line = prev.sections[0].lines[3]
        assertTrue(line.startsWith("更新記錄 1.0.0 至本版共 317 條"))
        assertTrue(line.contains("譯表 1369 條"))
        assertTrue(line.contains("全量測試 2235 例"))
        assertTrue(prev.sections[0].lines[0].startsWith("M3E 第五十版"))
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
    }

    // ---------- i18n: group titles + missing-key fallback ----------

    @Test
    fun settingsGroupTitleKeysRender() {
        // The seven settings groups' titles all reuse existing
        // keys (no new key spent, the +4 roll stays intact) — each
        // must render in all three languages.
        val titles = mapOf(
            "設置" to ("设置" to "Settings"),
            "掃描" to ("扫描" to "Scan"),
            "製作" to ("制作" to "Create"),
            "通用" to ("通用" to "General"),
            "外觀" to ("外观" to "Appearance"),
            "數據" to ("数据" to "Data"),
            "主題" to ("主题" to "Theme"),
            "取景框大小" to ("取景框大小" to "Viewfinder size"),
            "預設糾錯等級" to ("预设纠错等级" to "Default error correction level"),
            "打開 App 時" to ("打开 App 时" to "When opening the app"),
            "語言" to ("语言" to "Language"),
            "使用小結" to ("使用小结" to "Usage summary"),
            "本機數據" to ("本机数据" to "On-device data"),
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
