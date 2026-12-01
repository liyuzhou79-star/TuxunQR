package com.tuxunqr.android

import com.google.zxing.BarcodeFormat
import com.tuxunqr.android.qr.BarcodeLogic
import com.tuxunqr.android.qr.BarcodeValidation
import com.tuxunqr.android.qr.CapacityLogic
import com.tuxunqr.android.qr.QrCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.84: ITF and Codabar join barcode creation. Validation
 * mirrors the ZXing writers' own hard rules (verified against
 * the 3.5.3 jar): ITF needs an even digit count up to 80;
 * Codabar data is digits plus -$:/.+ fenced by A–D guards,
 * which the writer auto-adds as "A" when both are missing and
 * refuses when only one end has one.
 */
class BarcodeFormatsTest {

    private fun ok(format: String, input: String): String =
        (BarcodeLogic.validate(format, input) as BarcodeValidation.Ok).value

    private fun err(format: String, input: String): String =
        (BarcodeLogic.validate(format, input) as BarcodeValidation.Error).message

    @Test
    fun supportedListAndLabelsCoverSixFormats() {
        assertEquals(
            listOf("CODE_128", "EAN_13", "UPC_A", "CODE_39", "ITF", "CODABAR"),
            BarcodeLogic.SUPPORTED
        )
        assertEquals("ITF", BarcodeLogic.label("ITF"))
        assertEquals("Codabar", BarcodeLogic.label("CODABAR"))
    }

    @Test
    fun itfAcceptsEvenDigitCountsVerbatim() {
        assertEquals("12", ok("ITF", "12"))
        assertEquals("1234567890", ok("ITF", " 1234567890 "))
        assertEquals("1".repeat(80), ok("ITF", "1".repeat(80)))
    }

    @Test
    fun itfRefusesOddNonDigitEmptyAndOverlong() {
        assertTrue(err("ITF", "123").contains("偶數位"))
        assertTrue(err("ITF", "123").contains("3 位"))
        assertTrue(err("ITF", "12A4").contains("只能填數字"))
        assertTrue(err("ITF", "").contains("先填內容"))
        assertTrue(err("ITF", "1".repeat(82)).contains("最多 80 位"))
    }

    @Test
    fun codabarAutoGuardsBareData() {
        assertEquals("A12345A", ok("CODABAR", "12345"))
        assertEquals("A12345A", ok("CODABAR", " 12345 "))
    }

    @Test
    fun codabarKeepsExplicitGuards() {
        assertEquals("A12345A", ok("CODABAR", "A12345A"))
        assertEquals("B123-45C", ok("CODABAR", "B123-45C"))
        assertEquals("D9D", ok("CODABAR", "D9D"))
    }

    @Test
    fun codabarUppercasesLowercaseInput() {
        assertEquals("A12345A", ok("CODABAR", "a12345a"))
        assertEquals("A12345A", ok("CODABAR", "12345".lowercase()))
    }

    @Test
    fun codabarAcceptsTheFullDataCharset() {
        assertEquals("A0-9\$:/.+A", ok("CODABAR", "0-9\$:/.+"))
    }

    @Test
    fun codabarRefusesOneSidedGuards() {
        assertTrue(err("CODABAR", "A12345").contains("兩頭都有"))
        assertTrue(err("CODABAR", "12345B").contains("兩頭都有"))
        assertTrue(err("CODABAR", "A").contains("兩頭都有"))
    }

    @Test
    fun codabarRefusesBadCharactersByName() {
        assertTrue(err("CODABAR", "12E45").contains("「E」"))
        assertTrue(err("CODABAR", "12 45").contains("「 」"))
        // A guard letter in the middle is data-position: refused.
        assertTrue(err("CODABAR", "12A45").contains("「A」"))
    }

    @Test
    fun codabarRefusesGuardsWithNoData() {
        assertTrue(err("CODABAR", "AA").contains("中間要填"))
        assertTrue(err("CODABAR", "").contains("先填內容"))
    }

    @Test
    fun itfRoundTripsThroughTheRealCodec() {
        val matrix = QrCodec.encodeBarcodeMatrix("1234567890", BarcodeFormat.ITF)
        val pixels = QrCodec.matrixToPixels(matrix)
        val decoded = QrCodec.decodeFromPixels(pixels, matrix.width, matrix.height)
        assertEquals("1234567890", decoded?.text)
        assertEquals("ITF", decoded?.format)
    }

    @Test
    fun codabarRoundTripsWithGuardsStrippedByTheReader() {
        // The writer encodes the guards; the ZXing reader strips
        // them back off, so a created A12345A scans as 12345.
        // That is the format's own rule, pinned here on purpose.
        val value = ok("CODABAR", "12345")
        val matrix = QrCodec.encodeBarcodeMatrix(value, BarcodeFormat.CODABAR)
        val pixels = QrCodec.matrixToPixels(matrix)
        val decoded = QrCodec.decodeFromPixels(pixels, matrix.width, matrix.height)
        assertEquals("12345", decoded?.text)
        assertEquals("CODABAR", decoded?.format)
    }

    @Test
    fun capacityLimitsForTheNewFormats() {
        assertEquals(80, CapacityLogic.barcodeLimit("ITF"))
        assertEquals(40, CapacityLogic.barcodeLimit("CODABAR"))
        assertTrue(!CapacityLogic.barcodeOverLimit("ITF", "1".repeat(80)))
        assertTrue(CapacityLogic.barcodeOverLimit("ITF", "1".repeat(82)))
        assertTrue(!CapacityLogic.barcodeOverLimit("CODABAR", "1".repeat(40)))
        assertTrue(CapacityLogic.barcodeOverLimit("CODABAR", "1".repeat(41)))
    }
}
