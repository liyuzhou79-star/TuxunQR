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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.173: the GS1 DataBar trio, enabled on the cpp engine
 * once the wrapper moved in-house with the JNI variant-name
 * patch (docs/ZXING_BUILD.md). Pinned across every app
 * surface that keys off a format name — display names, the
 * confirmation tier, classification, the recreate plan and
 * the history search label face. Recognition only: the
 * create side must refuse them honestly (the user ruled
 * generation out of scope, and no bundled writer exists).
 *
 * The native half of the evidence (the core readers return
 * variant formats; the patched name table now carries them)
 * is not JVM-testable and lives in docs/FORMAT_COVERAGE.md
 * with the desktop-reader measurements.
 */
class DataBar173Test {

    private val trio = listOf(
        "DATA_BAR", "DATA_BAR_EXPANDED", "DATA_BAR_LIMITED"
    )

    @Test
    fun displayNamesForTheTrio() {
        assertEquals("GS1 DataBar", FormatNames.displayName("DATA_BAR"))
        assertEquals(
            "GS1 DataBar 擴展",
            FormatNames.displayName("DATA_BAR_EXPANDED")
        )
        assertEquals(
            "GS1 DataBar 有限",
            FormatNames.displayName("DATA_BAR_LIMITED")
        )
    }

    @Test
    fun trioConfirmsOnTheOneDimensionalTier() {
        // Linear symbologies confirm after 3 consistent hits —
        // the texture-weak tier, same as every other bar format.
        for (format in trio) {
            assertEquals(
                format, ScanConfirmTracker.REQUIRED_1D,
                ScanConfirmTracker.requiredStreak(format)
            )
        }
    }

    @Test
    fun classificationTreatsDataBarPayloadsAsPlainData() {
        // A GS1 element string off a fresh-produce DataBar:
        // data, not a link, not a phone number.
        val gs1 = classifyContent("010952110153000117260131", "DATA_BAR")
        assertTrue(gs1 is ScanContent.PlainText)
        // The bare 14-digit GTIN shape likewise.
        val bare = classifyContent("09521101530001", "DATA_BAR_LIMITED")
        assertTrue(bare is ScanContent.PlainText)
    }

    @Test
    fun medicalDetectionKeepsItsCarrierSet() {
        // The UDI carrier set stayed CODE_128 / DATA_MATRIX /
        // QR_CODE in v1.0.173: a UDI-shaped GS1 string carried
        // by DataBar does NOT grow a UDI card (the v1.0.170
        // boundary, kept deliberately — no evidence review
        // widened it).
        assertNull(
            MedicalCodeLogic.detect(
                "0169712345678907" + "10LOT1", "DATA_BAR"
            )
        )
    }

    @Test
    fun recreateRefusesTheTrioHonestly() {
        for (format in trio) {
            val plan = RecreateCodeLogic.plan(format, "09521101530001")
            assertTrue(
                format, plan is RecreateCodeLogic.Plan.Blocked
            )
        }
    }

    @Test
    fun historySearchFindsTheTrioByDisplayName() {
        fun entry(content: String, format: String) = HistoryEntry(
            id = 1L, kind = HistoryEntry.KIND_SCAN,
            content = content, format = format, timestamp = 0L
        )
        assertTrue(
            HistorySearchLogic.matches(
                entry("09521101530001", "DATA_BAR"), "DataBar"
            )
        )
        assertTrue(
            HistorySearchLogic.matches(
                entry("0109521101530001", "DATA_BAR_EXPANDED"), "擴展"
            )
        )
        assertTrue(
            HistorySearchLogic.matches(
                entry("09521101530001", "DATA_BAR_LIMITED"), "GS1 DataBar 有限"
            )
        )
    }
}
