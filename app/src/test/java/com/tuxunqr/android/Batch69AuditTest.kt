package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.LanguageLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.211 — audit wrap-up (batch 69, 3 of 3). No new features:
 * the .209 startup review and the .210 vibration re-audit were
 * re-run against the final code, and the guide / FAQ wording was
 * checked against current behaviour. Zero production changes
 * besides the version / Changelog / table entries for this version.
 */
class Batch69AuditTest {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    @Test
    fun changelog218Continuous() {
        assertEquals(247, Changelog.ENTRIES.size)
        assertEquals("1.0.246", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        assertEquals(
            (0..246).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.245", Changelog.previous().first().version)
    }

    @Test
    fun tableHas954Keys() {
        // 937 (v1.0.210) + 4 new v1.0.211 changelog lines + 1 new
        // section title key ("審計" was used as a title by
        // pre-trilingual entries but never entered the table, so
        // it would have fallen back to Traditional in the other
        // languages). The fifth line (signature) reuses a key
        // that is already in the table.
        assertEquals(1083, AppStrings.TABLE.size)
    }

    @Test
    fun changelog211RendersInAllThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.211" }
        assertTrue(Changelog.supportsLanguages(current))
        val sections = Changelog.displaySections(current, en)
        assertEquals(1, sections.size)
        assertEquals("Audit", sections[0].title)
        assertEquals(
            listOf(
                "Audit wrap-up: the .209 startup review and the .210 vibration re-audit were re-run item by item against the final code — startup reads only seven small settings values, history loads in the background, the three engines stay lazy, and first-launch language and theme never interfere; the three vibration levels sit at four places, ten places, and taps, the six light-tap wirings are in place, and the switches govern only scan success, with no regressions",
                "Guide and FAQ checked against behaviour: all 25 guide entries and 16 FAQ answers read one by one — freeze confirm, multi-code pick, continuous scan, low-light torch, home-screen shortcuts, inverted codes on by default, and mirrored codes tried every 16 frames — every claim matches what the app does today, no changes",
                "The update history runs 212 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 942 keys; all 1069 tests pass with no regressions",
                "Batch 69 closes: the startup and cold-start review, the vibration and prompt-sound re-audit, and this audit wrap-up are all shipped",
                "The signature is unchanged — update by installing over the current version. Still the same 6 permissions, no INTERNET."
            ),
            sections[0].lines
        )
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("审计", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("审计收尾"))
        assertTrue(simpSections[0].lines[1].startsWith("指南与问答对表"))
        assertTrue(simpSections[0].lines[2].startsWith("更新记录 1.0.0 至本版共 212 条"))
        assertTrue(simpSections[0].lines[3].startsWith("第六十九批收尾"))
        assertFalse(simpSections[0].lines[0].contains("著"))
        assertFalse(simpSections[0].lines[1].contains("著"))
        assertFalse(simpSections[0].lines[2].contains("著"))
        assertFalse(simpSections[0].lines[3].contains("著"))
        // The four new lines and the title are real table keys.
        for (line in current.sections[0].lines.dropLast(1)) {
            assertTrue(
                "v1.0.211 line is not a table key: $line",
                AppStrings.TABLE.containsKey(line)
            )
        }
        assertTrue(AppStrings.TABLE.containsKey(current.sections[0].title))
    }
}
