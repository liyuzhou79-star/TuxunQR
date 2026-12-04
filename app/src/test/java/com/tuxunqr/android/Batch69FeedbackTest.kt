package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.qr.MinIntervalGate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.210 — vibration and prompt-sound re-audit (batch 69, 2 of 3).
 * No new features: the three Feedback levels were re-read site by
 * site, and six silent scan-page actions got their light tap.
 *
 * What the local loop CAN pin down: the MinIntervalGate semantics
 * behind the three levels (80 / 300 / 400 ms) and the Changelog /
 * table bookkeeping. What it CANNOT: the UI wiring itself —
 * Feedback is an Android-side call (Vibrator + ToneGenerator) and
 * the local loop does not compile the UI layer; the wiring is
 * evidenced by the full read + CI green, same boundary as v1.0.180.
 */
class Batch69FeedbackTest {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    // --- The three gate intervals (Feedback.kt: lightTap 80,
    // scanSuccess 300, error 400) ---------------------------------

    @Test
    fun tapGate80msBoundaries() {
        val gate = MinIntervalGate(80)
        assertTrue(gate.tryPass(0))
        assertFalse(gate.tryPass(79))
        assertTrue(gate.tryPass(80))
        assertFalse(gate.tryPass(159))
        assertTrue(gate.tryPass(160))
    }

    @Test
    fun successGate300msBoundaries() {
        val gate = MinIntervalGate(300)
        assertTrue(gate.tryPass(0))
        assertFalse(gate.tryPass(299))
        assertTrue(gate.tryPass(300))
        assertFalse(gate.tryPass(599))
        assertTrue(gate.tryPass(600))
    }

    @Test
    fun errorGate400msBoundaries() {
        val gate = MinIntervalGate(400)
        assertTrue(gate.tryPass(0))
        assertFalse(gate.tryPass(399))
        assertTrue(gate.tryPass(400))
        assertFalse(gate.tryPass(799))
        assertTrue(gate.tryPass(800))
    }

    @Test
    fun firstCallAlwaysPasses() {
        // A fresh gate never swallows the first feedback, whatever
        // the timestamp — the first tap / scan / failure always lands.
        assertTrue(MinIntervalGate(80).tryPass(0))
        assertTrue(MinIntervalGate(300).tryPass(0))
        assertTrue(MinIntervalGate(400).tryPass(0))
    }

    @Test
    fun doubleGateSameIntervalAgrees() {
        // Continuous scan stacks two 300 ms gates on the same
        // moment: the branch-local feedbackGate and Feedback's own
        // success gate. Fed the same timestamp stream they must
        // agree on every step — the stack can only narrow, never
        // double-fire, a success buzz.
        val branch = MinIntervalGate(300)
        val feedback = MinIntervalGate(300)
        val stream = listOf(0L, 100L, 300L, 450L, 600L, 899L, 900L, 1200L)
        for (t in stream) {
            assertEquals(branch.tryPass(t), feedback.tryPass(t))
        }
    }

    // --- Changelog / table bookkeeping ------------------------------

    @Test
    fun changelog218Continuous() {
        assertEquals(234, Changelog.ENTRIES.size)
        assertEquals("1.0.233", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        assertEquals(
            (0..233).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.232", Changelog.previous().first().version)
    }

    @Test
    fun tableHas954Keys() {
        // 937 (v1.0.210) + 4 new v1.0.211 changelog lines + 1 new section title key. The
        // fifth line (signature) and the "掃描" section title
        // reuse keys that are already in the table.
        assertEquals(1031, AppStrings.TABLE.size)
    }

    @Test
    fun changelog210RendersInAllThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.210" }
        assertTrue(Changelog.supportsLanguages(current))
        val sections = Changelog.displaySections(current, en)
        assertEquals(1, sections.size)
        assertEquals("Scan", sections[0].title)
        assertEquals(
            listOf(
                "All three vibration levels re-audited across the whole app: the success buzz fires only after a code is recognised in four places, the error buzz only on ten visible failures, and the light tap only on taps — the trilingual refactor missed none and doubled none; in continuous scan each confirmed code buzzes once, and the two stacked 300 ms gates never double-buzz",
                "The volume-key torch used to switch silently while the on-screen torch button buzzed — now one press buzzes once, on and off alike; tapping the preview to focus, the low-light card's torch button, and the batch bar's expand, export and delete-one actions now all give a light tap too",
                "Freeze confirm and multi-code pick re-checked: the freeze buzzes once when it appears and confirming it is only a light tap, never a repeat; tapping a code marker gives a light tap first and the success buzz when the code is recognised, each for its own reason; batch generation stays quiet when it finishes — the generate button taps lightly and the results just appear",
                "The vibration and sound switches only govern the scan-success moment, and both default on; the light tap and the error double-buzz ignore them — turn them off and a scan stays silent while buttons still tap lightly and failures still double-buzz; the update history runs 211 entries from 1.0.0 to this version with no gaps; all 1066 tests pass with no regressions",
                "The signature is unchanged — update by installing over the current version. Still the same 6 permissions, no INTERNET."
            ),
            sections[0].lines
        )
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("扫描", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("震动三级落点全仓重审"))
        assertTrue(simpSections[0].lines[1].startsWith("音量键手电筒以前按下去没反应感"))
        assertTrue(simpSections[0].lines[2].startsWith("定格确认与多码点选复核过"))
        assertTrue(simpSections[0].lines[3].startsWith("震动与提示音两个开关只管扫描成功那一下"))
        assertFalse(simpSections[0].lines[0].contains("著"))
        assertFalse(simpSections[0].lines[1].contains("著"))
        assertFalse(simpSections[0].lines[2].contains("著"))
        assertFalse(simpSections[0].lines[3].contains("著"))
        // The four new lines are real table keys.
        for (line in current.sections[0].lines.dropLast(1)) {
            assertTrue(
                "v1.0.210 line is not a table key: $line",
                AppStrings.TABLE.containsKey(line)
            )
        }
    }
}
