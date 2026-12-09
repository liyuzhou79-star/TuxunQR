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
 * Layout beautification round (v1.0.326): first-run permission
 * intro page layout — the page margin goes from 24dp to 16dp,
 * block gaps are unified to 12dp (each gap counted once), the
 * header's extra top space is removed, and the grant button
 * and the skip link form one group (4dp inside the group).
 * Layout and style only: behaviour, callbacks, copy, haptics
 * and data are all unchanged, the classic layout is untouched,
 * every other page is untouched.
 * This file pins what the JVM suite can reach (changelog, the
 * >= table guard, the three-language rendering, the reused
 * keys, guide / FAQ counts), and the source-level pins (the
 * 16dp margin, the unified 12dp gaps, the grouped buttons,
 * the untouched classic layout and production tree) live in
 * hidden/sweep326.py and hidden/i18n326_audit.py.
 *
 * Layout round (.326): >= guard (1412), non-closing version.
 */
class M3EFirstLaunchPermissionLayout326Test {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    // ---------- version / table / changelog ----------

    @Test
    fun changelog327Continuous() {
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
    fun tableHasAtLeast1412Keys() {
        // 1408 (v1.0.325) + 4 new v1.0.326 keys: four
        // changelog lines. The section title "識別QR" and the
        // signature line are reused, so they add nothing.
        // Layout round (.326): >= guard (1412), non-closing version.
        assertTrue(AppStrings.TABLE.size >= 1412)
    }

    @Test
    fun entry326RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.326" }
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("识别QR", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第六十版：首启权限引导页排版美化"))
        assertTrue(simpSections[0].lines[1].startsWith("只动排版与样式层"))
        assertTrue(simpSections[0].lines[2].startsWith("排版布局美化轮：.326"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 327 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals("Scan QR", enSections[0].title)
        assertEquals(
            "M3E, sixtieth version: the first-run permission intro page layout beautified — the page margin goes from 24dp to 16dp, block gaps are unified to 12dp (each gap counted once), the header's extra top space is removed, and the grant button and the skip link form one group (4dp inside the group).",
            enSections[0].lines[0]
        )
        assertEquals(
            "Layout and style only: all behaviour, callbacks, copy, haptics and data are unchanged; the classic first-run permission intro page is untouched; every other page is untouched; no data migration, nothing deleted.",
            enSections[0].lines[1]
        )
        assertEquals(
            "Layout beautification round: v1.0.326, the first-run permission intro page, has shipped.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 327 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1412 keys; all 2315 tests pass with no regressions",
            enSections[0].lines[3]
        )
        for (section in current.sections) {
            assertTrue(tr(section.title, trad) in AppStrings.TABLE)
            for (line in section.lines) {
                assertTrue("v1.0.326 line is not a table key: $line", line in AppStrings.TABLE)
            }
        }
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // line would be swallowed). .326 is current, so it is
        // not in previous() — but the filter is written anyway,
        // so this loop keeps passing when the next version
        // lands (.252 lesson, applied here from the start).
        val thirdLine = current.sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.326" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.326 line 3 duplicates ${entry.version}",
                other == thirdLine
            )
        }
        // The .325 entry's counts stay pinned at its own version.
        val prev = Changelog.ENTRIES.first { it.version == "1.0.325" }
        assertTrue(prev.sections[0].lines[3].contains("326 條"))
        assertTrue(prev.sections[0].lines[3].contains("1408 條"))
        assertTrue(prev.sections[0].lines[3].contains("2307 例"))
    }

    @Test
    fun entry326ThirdLineIsUnique() {
        val third = Changelog.ENTRIES.first { it.version == "1.0.326" }
            .sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.326" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.326 line 3 duplicates ${entry.version}",
                other == third
            )
        }
    }

    @Test
    fun entry325RenderingNailUnchanged() {
        val prev = Changelog.ENTRIES.first { it.version == "1.0.325" }
        val line = prev.sections[0].lines[3]
        assertTrue(line.startsWith("更新記錄 1.0.0 至本版共 326 條"))
        assertTrue(line.contains("譯表 1408 條"))
        assertTrue(line.contains("全量測試 2307 例"))
        assertTrue(prev.sections[0].lines[0].startsWith("M3E 第五十九版"))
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
        val leg324 = Changelog.ENTRIES.first { it.version == "1.0.324" }
        assertTrue(leg324.sections[0].lines[3].contains("325 條"))
        assertTrue(leg324.sections[0].lines[3].contains("1404 條"))
        assertTrue(leg324.sections[0].lines[3].contains("2299 例"))
        val leg325 = Changelog.ENTRIES.first { it.version == "1.0.325" }
        assertTrue(leg325.sections[0].lines[3].contains("326 條"))
        assertTrue(leg325.sections[0].lines[3].contains("1408 條"))
        assertTrue(leg325.sections[0].lines[3].contains("2307 例"))
        val leg326 = Changelog.ENTRIES.first { it.version == "1.0.326" }
        assertTrue(leg326.sections[0].lines[3].contains("327 條"))
        assertTrue(leg326.sections[0].lines[3].contains("1412 條"))
        assertTrue(leg326.sections[0].lines[3].contains("2315 例"))
    }

    // ---------- i18n: permission-intro keys + missing-key fallback ----------

    @Test
    fun permissionIntroKeysRenderInThreeLanguages() {
        // The first-run permission intro page's copy is table
        // keys — each must render in all three languages.
        // Renderings read from AppStrings.kt, not from memory.
        val keys = mapOf(
            "識別QR" to ("识别QR" to "Scan QR"),
            "先授權相機" to ("先授权相机" to "Allow the camera first"),
            "授權相機" to ("授权相机" to "Allow camera"),
            "先跳過，進主頁" to ("先跳过，进主页" to "Skip for now, go to Home"),
            "已授權" to ("已授权" to "Allowed"),
            "未授權" to ("未授权" to "Not allowed")
        )
        for ((traditional, pair) in keys) {
            assertTrue("$traditional not in table", traditional in AppStrings.TABLE)
            assertEquals(traditional, tr(traditional, trad))
            assertEquals(pair.first, tr(traditional, simp))
            assertEquals(pair.second, tr(traditional, en))
        }
        // The long description: pin the head of each rendering.
        val desc = "掃碼要用相機，所以先問你這一次。其他功能不用授權：從相冊挑圖走系統照片選擇器，你選哪張就只看哪張；存圖、震動、連 WiFi 都是系統自動給。不想給可以跳過，之後要用掃描時會再問你。"
        assertTrue(desc in AppStrings.TABLE)
        assertTrue(tr(desc, simp).startsWith("扫码要用相机，所以先问你这一次。"))
        assertTrue(tr(desc, en).startsWith("Scanning needs the camera, so we ask you this once."))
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
