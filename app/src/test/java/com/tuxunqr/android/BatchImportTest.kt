package com.tuxunqr.android

import com.tuxunqr.android.qr.BatchGenerateLogic
import com.tuxunqr.android.qr.BatchImportLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** v1.0.37: batch content imported from a text file. */
class BatchImportTest {

    @Test
    fun importIntoAnEmptyBoxTakesEveryLine() {
        val outcome = BatchImportLogic.merge("", "蘋果\n香蕉\n橙")
        assertEquals("蘋果\n香蕉\n橙", outcome.text)
        assertEquals(3, outcome.addedLines)
        assertEquals(3, outcome.totalLines)
        assertFalse(outcome.truncated)
    }

    @Test
    fun importAppendsAfterWhatWasTyped() {
        val outcome = BatchImportLogic.merge("第一行", "第二行\n第三行")
        assertEquals("第一行\n第二行\n第三行", outcome.text)
        assertEquals(2, outcome.addedLines)
        assertEquals(3, outcome.totalLines)
    }

    @Test
    fun blankLinesAndPaddingAreSkippedLikeManualInput() {
        val outcome = BatchImportLogic.merge("", "  甲  \n\n   \n乙\n")
        assertEquals("甲\n乙", outcome.text)
        assertEquals(2, outcome.addedLines)
    }

    @Test
    fun windowsLineEndingsSplitCleanly() {
        val outcome = BatchImportLogic.merge("", "甲\r\n乙\r\n丙")
        assertEquals("甲\n乙\n丙", outcome.text)
        assertEquals(3, outcome.addedLines)
    }

    @Test
    fun theBatchCapTruncatesAndSaysSo() {
        val current = (1..40).joinToString("\n") { "舊$it" }
        val file = (1..20).joinToString("\n") { "新$it" }
        val outcome = BatchImportLogic.merge(current, file)
        assertEquals(BatchGenerateLogic.MAX_LINES, outcome.totalLines)
        assertEquals(10, outcome.addedLines)
        assertTrue(outcome.truncated)
        assertTrue(outcome.text.endsWith("新10"))
    }

    @Test
    fun aFullBoxAcceptsNothingMore() {
        val current = (1..BatchGenerateLogic.MAX_LINES).joinToString("\n") { "行$it" }
        val outcome = BatchImportLogic.merge(current, "多餘的一行")
        assertEquals(0, outcome.addedLines)
        assertEquals(BatchGenerateLogic.MAX_LINES, outcome.totalLines)
        assertTrue(outcome.truncated)
        assertEquals(current, outcome.text)
    }

    @Test
    fun anEmptyFileChangesNothing() {
        val outcome = BatchImportLogic.merge("已有", " \n\n")
        assertEquals("已有", outcome.text)
        assertEquals(0, outcome.addedLines)
        assertEquals(1, outcome.totalLines)
        assertFalse(outcome.truncated)
    }
}
