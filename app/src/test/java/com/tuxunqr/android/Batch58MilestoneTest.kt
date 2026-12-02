package com.tuxunqr.android

import com.tuxunqr.android.qr.FormatNames
import com.tuxunqr.android.qr.ScanConfirmTracker
import com.tuxunqr.android.qr.ZxingCppEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.176: milestone re-verification after the engine's
 * wrapper moved in-house (v1.0.173 — the core library is
 * byte-identical, only the JNI name table gained the four
 * DataBar variant mappings). The corpus and bench numbers
 * live in the checkpoint (desktop-reader yardstick, not
 * reachable from this JVM suite); what this test pins are
 * the load-bearing invariants those drills stand on, so a
 * future edit cannot silently drop one of the nineteen
 * formats out of its confirmation tier or its display name:
 *
 *  - every requested format sits in its explicit
 *    confirmation tier (the 2D tier is the discriminating
 *    one: fall out of the 2D set and the streak silently
 *    rises to the stricter unknown-format default);
 *  - every requested format (and the in-house NOISE) has a
 *    real display name from the single FormatNames source —
 *    no raw enum string may reach a badge, row or export.
 */
class Batch58MilestoneTest {

    /** The app's nineteen, in app vocabulary. */
    private val nineteen = setOf(
        "QR_CODE", "MICRO_QR_CODE", "RMQR_CODE", "MAXICODE",
        "DATA_MATRIX", "AZTEC", "PDF_417",
        "EAN_13", "EAN_8", "UPC_A", "UPC_E",
        "CODE_128", "CODE_39", "CODE_93", "ITF", "CODABAR",
        "DATA_BAR", "DATA_BAR_EXPANDED", "DATA_BAR_LIMITED"
    )

    private val twoDimensional = setOf(
        "QR_CODE", "MICRO_QR_CODE", "RMQR_CODE", "MAXICODE",
        "DATA_MATRIX", "AZTEC", "PDF_417"
    )

    @Test
    fun requestedSetIsExactlyTheNineteen() {
        assertEquals(nineteen, ZxingCppEngine.requestedFormatNames)
        assertEquals(19, ZxingCppEngine.requestedFormatNames.size)
    }

    @Test
    fun everyRequestedFormatSitsInItsExplicitConfirmTier() {
        for (format in nineteen) {
            val expected =
                if (format in twoDimensional) {
                    ScanConfirmTracker.REQUIRED_2D
                } else {
                    ScanConfirmTracker.REQUIRED_1D
                }
            assertEquals(
                "confirm tier for $format",
                expected, ScanConfirmTracker.requiredStreak(format)
            )
        }
        // The noise code rides the 2D tier by explicit listing.
        assertEquals(
            ScanConfirmTracker.REQUIRED_2D,
            ScanConfirmTracker.requiredStreak("NOISE")
        )
        // And the tiers themselves are the batch-33 values:
        // two hits for 2D, three for 1D — the floor-tile
        // false-positive line must not move in a drill version.
        assertEquals(2, ScanConfirmTracker.REQUIRED_2D)
        assertEquals(3, ScanConfirmTracker.REQUIRED_1D)
    }

    @Test
    fun everyRequestedFormatHasARealDisplayName() {
        val expectedNames = mapOf(
            "QR_CODE" to "QR 碼",
            "MICRO_QR_CODE" to "Micro QR 碼",
            "RMQR_CODE" to "rMQR 碼",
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
            "DATA_BAR_LIMITED" to "GS1 DataBar 有限",
            "NOISE" to "噪點碼"
        )
        // The table covers the whole request set: a format
        // added to the engine request without a name row
        // fails here instead of leaking its raw string.
        assertTrue(expectedNames.keys.containsAll(nineteen))
        for ((format, name) in expectedNames) {
            assertEquals(
                "display name for $format",
                name, FormatNames.displayName(format)
            )
            assertTrue(name.isNotBlank())
        }
    }
}
