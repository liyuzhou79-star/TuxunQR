package com.tuxunqr.android

import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.HistorySearchLogic
import com.tuxunqr.android.qr.FormatNames
import com.tuxunqr.android.qr.MedicalCodeLogic
import com.tuxunqr.android.qr.RecreateCodeLogic
import com.tuxunqr.android.qr.ScanConfirmTracker
import com.tuxunqr.android.qr.ScanContent
import com.tuxunqr.android.qr.classifyContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.170: the three newly enabled symbologies (Micro QR,
 * rMQR, MaxiCode) pinned across every app surface that keys
 * off a format name — display names, the confirmation tier,
 * classification, the recreate plan and the history search
 * label face. Recognition only: the create side must refuse
 * them honestly (the user ruled generation out of scope,
 * and no bundled writer exists for them anyway).
 */
class FormatCoverage170Test {

    @Test
    fun displayNamesForTheNewThree() {
        assertEquals("Micro QR 碼", FormatNames.displayName("MICRO_QR_CODE"))
        assertEquals("rMQR 碼", FormatNames.displayName("RMQR_CODE"))
        assertEquals("MaxiCode", FormatNames.displayName("MAXICODE"))
        // The original thirteen keep their names.
        assertEquals("QR 碼", FormatNames.displayName("QR_CODE"))
        assertEquals("Data Matrix", FormatNames.displayName("DATA_MATRIX"))
        assertEquals("噪點碼", FormatNames.displayName("NOISE"))
    }

    @Test
    fun newThreeConfirmOnTheTwoDimensionalTier() {
        // 2D symbologies confirm after 2 consistent hits;
        // before this pin they would have fallen to the
        // stricter unknown-format tier (3), which their
        // sparser decode cadence might never reach.
        for (format in listOf("MICRO_QR_CODE", "RMQR_CODE", "MAXICODE")) {
            assertEquals(
                format, ScanConfirmTracker.REQUIRED_2D,
                ScanConfirmTracker.requiredStreak(format)
            )
        }
        assertEquals(
            ScanConfirmTracker.REQUIRED_1D,
            ScanConfirmTracker.requiredStreak("EAN_13")
        )
    }

    @Test
    fun classificationTreatsNewFormatsByShape() {
        // A URL inside a Micro QR classifies as a URL, like a
        // QR: the format name has no Java enum constant, the
        // classifier's null-format path covers it.
        val micro = classifyContent(
            "https://example.com/micro", "MICRO_QR_CODE"
        )
        assertTrue(micro is ScanContent.Url)
        val rmqr = classifyContent(
            "https://example.com/rmqr", "RMQR_CODE"
        )
        assertTrue(rmqr is ScanContent.Url)
        // MaxiCode payloads are structured postal data, not
        // links: plain text even when they contain digits and
        // brackets.
        val maxi = classifyContent(
            "[)>01 96123450000", "MAXICODE"
        )
        assertTrue(maxi is ScanContent.PlainText)
    }

    @Test
    fun recreateRefusesTheNewThreeHonestly() {
        for (format in listOf("MICRO_QR_CODE", "RMQR_CODE", "MAXICODE")) {
            val plan = RecreateCodeLogic.plan(format, "some payload")
            assertTrue(
                format, plan is RecreateCodeLogic.Plan.Blocked
            )
        }
    }

    @Test
    fun historySearchFindsNewFormatsAndMedicalLabels() {
        fun entry(content: String, format: String) = HistoryEntry(
            id = 1L, kind = HistoryEntry.KIND_SCAN,
            content = content, format = format, timestamp = 0L
        )
        assertTrue(
            HistorySearchLogic.matches(
                entry("Wikipedia", "MICRO_QR_CODE"), "Micro QR"
            )
        )
        assertTrue(
            HistorySearchLogic.matches(
                entry("rMQR sample", "RMQR_CODE"), "rmqr"
            )
        )
        assertTrue(
            HistorySearchLogic.matches(
                entry("postal data", "MAXICODE"), "MaxiCode"
            )
        )
        // Medical labels are searchable faces too.
        assertTrue(
            HistorySearchLogic.matches(
                entry("81234567890123456789", "CODE_128"), "藥品追溯碼"
            )
        )
        assertTrue(
            HistorySearchLogic.matches(
                entry(
                    "0169712345678907" + "10LOT1", "DATA_MATRIX"
                ),
                "醫療器械"
            )
        )
        // And a plain Code 128 does not pick up the drug label.
        assertEquals(
            false,
            HistorySearchLogic.matches(
                entry("12345678901234567890", "CODE_128"), "藥品追溯碼"
            )
        )
    }

    @Test
    fun medicalLabelsDoNotLeakIntoUnrelatedContent() {
        // A drug-shaped payload in a 2D carrier is not a drug
        // trace code, and search must agree with the detector.
        assertEquals(
            null,
            MedicalCodeLogic.detectKind(
                "81234567890123456789", "DATA_MATRIX"
            )
        )
    }
}
