package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.SettingsSnapshot
import com.tuxunqr.android.data.tr
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Batch 12, second leg (v1.0.299): haptics and motion review — the
 * three haptic levels through the single Feedback entry with
 * debounce, entrance stagger against MotionScheme.expressive(), the
 * dialog button silence rule, and press feedback. Two real
 * problems found and fixed (the clear-share-cache row's missing
 * light tap in both layouts, the new-layout generate button's 0.98
 * press scale moved to 0.97); this file pins what the JVM suite
 * can reach (changelog, table, the haptic switch labels, the
 * snapshot round trip carrying the two haptic switches, guide /
 * FAQ counts), and the source-level pins (the production tree
 * except the two fixed files, the 155 / 4 / 16 call sites with zero
 * bypasses, the 117 entrance blocks and 21 collapse-proof helpers,
 * the 15 silent dialog buttons, the 0.97 / 0.98 press scales) live
 * in hidden/i18n299_audit.py and hidden/sweep299.py.
 *
 * Fourteenth batch (.305): >= guard (1325), non-closing version.
 */
class M3EHapticsMotion299Test {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    // ---------- version / table / changelog ----------

    @Test
    fun changelog300Continuous() {
        assertEquals(306, Changelog.ENTRIES.size)
        assertEquals("1.0.305", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.305, no gaps.
        assertEquals(
            (0..305).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.304", Changelog.previous().first().version)
        assertEquals(305, Changelog.previous().size)
    }

    @Test
    fun tableHasAtLeast1301Keys() {
        // 1297 (v1.0.298) + 4 new v1.0.299 changelog lines: the
        // section title "審計" is reused; the four lines are new.
        // Only the signature line is reused, so it adds nothing.
        // Fourteenth batch (.305): >= guard (1325), non-closing version.
        assertTrue(AppStrings.TABLE.size >= 1325)
    }

    @Test
    fun entry299RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.299" }
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("审计", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第三十三版：震动与动效复查"))
        assertTrue(simpSections[0].lines[1].startsWith("实修 2 处"))
        assertTrue(simpSections[0].lines[2].startsWith("第十二批第二版"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 300 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals("Audit", enSections[0].title)
        assertEquals(
            "M3E, thirty-third version: haptics and motion review — the three haptic levels through one entry with debounce, entrance stagger against MotionScheme.expressive(), the dialog button silence rule, and press feedback, read item by item against the design cards: 155 light taps, 4 scan successes and 16 failures all go through Feedback, 117 entrance blocks and 21 helpers are all collapse-proof, and all 15 dialogs keep their confirm / cancel buttons silent; 2 real problems found.",
            enSections[0].lines[0]
        )
        assertEquals(
            "Two fixes: the settings page's \"Clear share cache\" row now gives a light tap on press in both layouts — before, only the snackbar afterwards answered the tap; and the create page's generate button in the new layout moves from a 0.98 press scale to 0.97, matching the other new-layout cards (the v1.0.290 design card recorded it as 0.97 by mistake — both layouts were measured at 0.98, and the classic layout stays at 0.98).",
            enSections[0].lines[1]
        )
        assertEquals(
            "Twelfth batch, second version: v1.0.299 haptics and motion review shipped; the table guard stays >= (1301), and the exact pin is reserved for the closing version v1.0.300.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 300 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1301 keys; all 2099 tests pass with no regressions",
            enSections[0].lines[3]
        )
        for (section in current.sections) {
            assertTrue(tr(section.title, trad) in AppStrings.TABLE)
            for (line in section.lines) {
                assertTrue("v1.0.299 line is not a table key: $line", line in AppStrings.TABLE)
            }
        }
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // line would be swallowed). .299 is current, so it is
        // not in previous() — but the filter is written anyway,
        // so this loop keeps passing when the next version
        // lands (.252 lesson, applied here from the start).
        val thirdLine = current.sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.299" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.299 line 3 duplicates ${entry.version}",
                other == thirdLine
            )
        }
        // The .298 entry's counts stay pinned at its own version.
        val prev = Changelog.ENTRIES.first { it.version == "1.0.298" }
        assertTrue(prev.sections[0].lines[3].contains("299 條"))
        assertTrue(prev.sections[0].lines[3].contains("1297 條"))
        assertTrue(prev.sections[0].lines[3].contains("2091 例"))
        // The .233 entry's counts stay pinned at its own version.
        val scan = Changelog.ENTRIES.first { it.version == "1.0.233" }
        assertTrue(scan.sections[0].lines[3].contains("234 條"))
        assertTrue(scan.sections[0].lines[3].contains("1031 條"))
        assertTrue(scan.sections[0].lines[3].contains("1352 例"))
    }

    @Test
    fun entry299ThirdLineIsUnique() {
        val third = Changelog.ENTRIES.first { it.version == "1.0.299" }
            .sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.299" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.299 line 3 duplicates ${entry.version}",
                other == third
            )
        }
    }

    @Test
    fun entry298RenderingNailUnchanged() {
        val prev = Changelog.ENTRIES.first { it.version == "1.0.298" }
        val line = prev.sections[0].lines[3]
        assertTrue(line.startsWith("更新記錄 1.0.0 至本版共 299 條"))
        assertTrue(line.contains("譯表 1297 條"))
        assertTrue(line.contains("全量測試 2091 例"))
        assertTrue(prev.sections[0].lines[0].startsWith("M3E 第三十二版"))
        // The batch's three versions are pinned as a set, so a
        // roll that rewrites one leg shows up here.
        val leg297 = Changelog.ENTRIES.first { it.version == "1.0.297" }
        assertTrue(leg297.sections[0].lines[3].contains("298 條"))
        assertTrue(leg297.sections[0].lines[3].contains("1293 條"))
        assertTrue(leg297.sections[0].lines[3].contains("2083 例"))
        val leg296 = Changelog.ENTRIES.first { it.version == "1.0.296" }
        assertTrue(leg296.sections[0].lines[3].contains("297 條"))
        assertTrue(leg296.sections[0].lines[3].contains("1289 條"))
        assertTrue(leg296.sections[0].lines[3].contains("2075 例"))
    }

    // ---------- haptics faces, JVM-reachable part ----------

    @Test
    fun hapticLabelsAreRealTableKeys() {
        // Every haptic-facing label the review read must be a real
        // table key, or the switch / row would show the raw key
        // text in the wrong language. Keys are the traditional
        // forms; the spot checks below pin all three renderings.
        val keys = listOf(
            "掃描成功震動", "掃描成功提示音",
            "清理分享緩存", "清空歷史"
        )
        assertEquals(4, keys.size)
        for (key in keys) {
            assertTrue("haptic label is not a table key: $key", key in AppStrings.TABLE)
        }
        assertEquals("扫描成功震动", tr("掃描成功震動", simp))
        assertEquals("Vibrate on scan success", tr("掃描成功震動", en))
        assertEquals("扫描成功提示音", tr("掃描成功提示音", simp))
        assertEquals("Scan success sound", tr("掃描成功提示音", en))
        assertEquals("清理分享缓存", tr("清理分享緩存", simp))
        assertEquals("Clear share cache", tr("清理分享緩存", en))
        assertEquals("清空历史", tr("清空歷史", simp))
        assertEquals("Clear history", tr("清空歷史", en))
    }

    @Test
    fun snapshotCarriesHapticSwitches() {
        // The two haptic switches travel in the full-backup
        // snapshot (SettingsSnapshot, 18 fields): both off here
        // — the defaults are both on, so off proves the values
        // are carried, not defaulted back on restore.
        val snapshot = SettingsSnapshot(
            theme = "PINK",
            vibrateOnScan = false,
            soundOnScan = false,
            invertScan = true,
            autoCopyOnScan = true,
            autoOpenUrlOnScan = true,
            continuousAutoSave = true,
            viewfinderSize = "LARGE",
            autoTorchOnLowLight = true,
            defaultEcLevel = "Q",
            keepScreenOnScan = false,
            powerSaveScan = true,
            startDestination = "SCAN",
            appearanceMode = "DARK",
            continuousDedupeOnce = true,
            autoOpenPaymentCode = true,
            language = "ENGLISH",
            uiStyle = "CLASSIC"
        )
        val json = snapshot.toJson()
        assertEquals(18, json.length())
        assertTrue(json.has("vibrateOnScan"))
        assertTrue(json.has("soundOnScan"))
        val restored = SettingsSnapshot.fromJson(json)
        assertNotNull(restored)
        assertEquals(false, restored!!.vibrateOnScan)
        assertEquals(false, restored.soundOnScan)
        assertEquals("CLASSIC", restored.uiStyle)
    }

    @Test
    fun guide25AndFaq16StillHold() {
        assertEquals(25, FeatureGuide.entryCount())
        assertEquals(16, Faq.ENTRIES.size)
    }
}
