package com.tuxunqr.android

import com.tuxunqr.android.qr.LineCopyLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** v1.0.46: line-by-line copy for multi-line text results. */
class LineCopyLogicTest {

    @Test
    fun keepsOrderAndNumbersKeptLinesFromOne() {
        val lines = LineCopyLogic.linesOf("第一行\n第二行\n第三行")
        assertEquals(listOf(1, 2, 3), lines.map { it.number })
        assertEquals(listOf("第一行", "第二行", "第三行"), lines.map { it.full })
    }

    @Test
    fun blankLinesAreSkippedWithoutTakingANumber() {
        val lines = LineCopyLogic.linesOf("甲\n\n   \n乙\n\n丙")
        assertEquals(listOf("甲", "乙", "丙"), lines.map { it.full })
        assertEquals(listOf(1, 2, 3), lines.map { it.number })
    }

    @Test
    fun crlfLineEndingsLoseTheCarriageReturn() {
        val lines = LineCopyLogic.linesOf("one\r\ntwo\r\nthree")
        assertEquals(listOf("one", "two", "three"), lines.map { it.full })
    }

    @Test
    fun fullLineIsVerbatimButPreviewIsTruncated() {
        val padded = "  前後有空格的一行  "
        val lines = LineCopyLogic.linesOf("$padded\n短")
        // Copying must be verbatim: surrounding spaces survive.
        assertEquals(padded, lines[0].full)

        val sixty = "x".repeat(60)
        val sixtyOne = "y".repeat(61)
        val rows = LineCopyLogic.linesOf("$sixty\n$sixtyOne")
        assertEquals(sixty, rows[0].preview)
        assertEquals("y".repeat(60) + "…", rows[1].preview)
        assertEquals(sixtyOne, rows[1].full)
    }

    @Test
    fun singleLineAndBlankTextsHaveNoSection() {
        assertFalse(LineCopyLogic.hasMultipleLines("只有一行"))
        assertFalse(LineCopyLogic.hasMultipleLines("一行\n\n"))
        assertFalse(LineCopyLogic.hasMultipleLines(""))
        assertFalse(LineCopyLogic.hasMultipleLines("\n\n  \n"))
        assertTrue(LineCopyLogic.linesOf("只有一行").size == 1)
        assertTrue(LineCopyLogic.hasMultipleLines("一\n二"))
    }

    @Test
    fun listingCapsAtFiftyAndReportsTheOverflow() {
        val raw = (1..51).joinToString("\n") { "第 $it 行" }
        val lines = LineCopyLogic.linesOf(raw)
        assertEquals(LineCopyLogic.MAX_LINES, lines.size)
        assertEquals(50, lines.last().number)
        assertEquals(1, LineCopyLogic.overflowCount(raw))
        assertEquals(0, LineCopyLogic.overflowCount("一\n二"))
        val exact = (1..50).joinToString("\n") { "行 $it" }
        assertEquals(50, LineCopyLogic.linesOf(exact).size)
        assertEquals(0, LineCopyLogic.overflowCount(exact))
    }
}
