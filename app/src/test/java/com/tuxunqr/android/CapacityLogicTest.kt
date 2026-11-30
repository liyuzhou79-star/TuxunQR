package com.tuxunqr.android

import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.google.zxing.qrcode.encoder.Encoder
import com.tuxunqr.android.qr.CapacityLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class CapacityLogicTest {

    /** The hints the app itself encodes with (see QrCodec). */
    private fun appHints() = mapOf(
        EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.L,
        EncodeHintType.CHARACTER_SET to "UTF-8",
        EncodeHintType.MARGIN to 1
    )

    @Test
    fun utf8LengthCountsMixedTextByBytes() {
        assertEquals(0, CapacityLogic.utf8Length(""))
        assertEquals(3, CapacityLogic.utf8Length("abc"))
        assertEquals(6, CapacityLogic.utf8Length("中文"))
        assertEquals(4, CapacityLogic.utf8Length("a中"))
        assertEquals(9, CapacityLogic.utf8Length("ab中文c"))
        // An emoji is one surrogate pair = 4 UTF-8 bytes.
        assertEquals(4, CapacityLogic.utf8Length("😀"))
        assertEquals(8, CapacityLogic.utf8Length("中😀a"))
    }

    @Test
    fun estimateFindsSmallestFittingVersion() {
        // Version 1 at L effectively holds 16 bytes (ECI discount).
        val small = CapacityLogic.estimate("a".repeat(16), "L")
        assertEquals(1, small.version)
        assertEquals(100, small.usagePercent)
        assertEquals(CapacityLogic.Status.OK, small.status)
        // 17 bytes moves to version 2 (effective capacity 31).
        val next = CapacityLogic.estimate("a".repeat(17), "L")
        assertEquals(2, next.version)
        assertEquals(17 * 100 / 31, next.usagePercent)
    }

    @Test
    fun estimateAgreesWithZxingAtBoundaries() {
        val v1 = Encoder.encode("a".repeat(16), ErrorCorrectionLevel.L, appHints())
        assertEquals(1, v1.version.versionNumber)
        val v2 = Encoder.encode("a".repeat(17), ErrorCorrectionLevel.L, appHints())
        assertEquals(2, v2.version.versionNumber)
        assertEquals(1, CapacityLogic.estimate("a".repeat(16), "L").version)
        assertEquals(2, CapacityLogic.estimate("a".repeat(17), "L").version)
        // Mid-range spot check, measured against the real encoder.
        val v5 = Encoder.encode("a".repeat(105), ErrorCorrectionLevel.L, appHints())
        assertEquals(5, v5.version.versionNumber)
        assertEquals(5, CapacityLogic.estimate("a".repeat(105), "L").version)
        val v6 = Encoder.encode("a".repeat(106), ErrorCorrectionLevel.L, appHints())
        assertEquals(6, v6.version.versionNumber)
        assertEquals(6, CapacityLogic.estimate("a".repeat(106), "L").version)
    }

    @Test
    fun estimateFlagsNearAndOver() {
        assertEquals(2952, CapacityLogic.maxBytes("L"))
        assertEquals(1272, CapacityLogic.maxBytes("H"))
        val maxed = CapacityLogic.estimate("a".repeat(2952), "L")
        assertEquals(40, maxed.version)
        assertEquals(CapacityLogic.Status.NEAR, maxed.status)
        val over = CapacityLogic.estimate("a".repeat(2953), "L")
        assertNull(over.version)
        assertEquals(CapacityLogic.Status.OVER, over.status)
        assertTrue(over.usagePercent >= 100)
        // The real encoder (with the app's hints) also refuses 2953.
        try {
            Encoder.encode("a".repeat(2953), ErrorCorrectionLevel.L, appHints())
            fail("ZXing should refuse content past version 40")
        } catch (expected: Exception) {
            // expected
        }
    }

    @Test
    fun unknownEcLevelFallsBackToM() {
        assertEquals(
            CapacityLogic.estimate("test", "M"),
            CapacityLogic.estimate("test", "X")
        )
    }

    @Test
    fun barcodeLimitsPerFormat() {
        assertEquals(13, CapacityLogic.barcodeLimit("EAN_13"))
        assertEquals(12, CapacityLogic.barcodeLimit("UPC_A"))
        assertEquals(43, CapacityLogic.barcodeLimit("CODE_39"))
        assertEquals(80, CapacityLogic.barcodeLimit("CODE_128"))
        assertNull(CapacityLogic.barcodeLimit("QR_CODE"))
        assertEquals(3, CapacityLogic.barcodeCount("  abc  "))
        assertFalse(CapacityLogic.barcodeOverLimit("CODE_128", "a".repeat(80)))
        assertTrue(CapacityLogic.barcodeOverLimit("CODE_128", "a".repeat(81)))
        assertFalse(CapacityLogic.barcodeOverLimit("QR_CODE", "a".repeat(500)))
    }
}
