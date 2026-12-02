package com.tuxunqr.android

import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.qr.ScanConfirmTracker
import com.tuxunqr.android.qr.ZxingCppEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.178: batch-58 closing audit — the words about formats
 * and engines, checked against the single sources they
 * describe. Batch55AuditTest pins the FAQ's engine order
 * and headline facts; this one pins completeness: every
 * format the engine requests must be named in the FAQ's
 * enumeration (in the short form the FAQ uses), so adding
 * a format to the request set without updating the FAQ
 * fails here instead of drifting silently. The 7 + 12
 * split the FAQ states is also recomputed from the
 * confirmation tiers rather than trusted.
 */
class Batch58AuditTest {

    private val formatAnswer: String =
        Faq.ENTRIES.first { it.question == "能掃哪些碼？" }.answer

    /** The FAQ's short name for each requested format. */
    private val faqNames = mapOf(
        "QR_CODE" to "QR",
        "MICRO_QR_CODE" to "Micro QR",
        "RMQR_CODE" to "rMQR",
        "MAXICODE" to "MaxiCode",
        "DATA_MATRIX" to "Data Matrix",
        "PDF_417" to "PDF417",
        "AZTEC" to "Aztec",
        "EAN_13" to "EAN-13",
        "EAN_8" to "EAN-8",
        "UPC_A" to "UPC-A",
        "UPC_E" to "UPC-E",
        "CODE_128" to "Code 128",
        "CODE_39" to "Code 39",
        "CODE_93" to "Code 93",
        "ITF" to "ITF",
        "CODABAR" to "Codabar",
        "DATA_BAR" to "GS1 DataBar",
        "DATA_BAR_EXPANDED" to "GS1 DataBar 擴展",
        "DATA_BAR_LIMITED" to "GS1 DataBar 有限"
    )

    @Test
    fun faqEnumeratesEveryRequestedFormat() {
        val requested = ZxingCppEngine.requestedFormatNames
        assertEquals(
            "FAQ name table must cover the request set exactly",
            requested, faqNames.keys
        )
        for ((format, shortName) in faqNames) {
            assertTrue(
                "FAQ enumeration names $format as $shortName",
                formatAnswer.contains(shortName)
            )
        }
    }

    @Test
    fun faqSplitMatchesTheConfirmTiers() {
        val requested = ZxingCppEngine.requestedFormatNames
        val twoDimensional = requested.count {
            ScanConfirmTracker.requiredStreak(it) ==
                ScanConfirmTracker.REQUIRED_2D
        }
        val oneDimensional = requested.size - twoDimensional
        assertEquals(7, twoDimensional)
        assertEquals(12, oneDimensional)
        assertTrue(formatAnswer.contains("七種二維碼"))
        assertTrue(formatAnswer.contains("十二種條碼"))
    }
}
