package com.tuxunqr.android

import com.google.zxing.BarcodeFormat
import com.google.zxing.Result
import com.google.zxing.ResultMetadataType
import com.tuxunqr.android.qr.QrCodec
import com.tuxunqr.android.qr.ScanInfoLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.85: the result page's scan-info lines. Display mapping
 * is bounded by what ZXing core 3.5.3 really reports (verified
 * against the jar by encode/decode experiments): QR gives an
 * EC letter, Aztec a percentage, PDF417 a level digit, repairs
 * are counts that sit at 0 on clean decodes.
 */
class ScanInfoLogicTest {

    @Test
    fun qrEcLevelsGetTheirDamageTolerance() {
        fun line(level: String) = ScanInfoLogic.displayLines(
            "QR_CODE", mapOf("ERROR_CORRECTION_LEVEL" to level)
        )
        assertEquals(listOf("糾錯等級" to "L（約耐 7% 損傷）"), line("L"))
        assertEquals(listOf("糾錯等級" to "M（約耐 15% 損傷）"), line("M"))
        assertEquals(listOf("糾錯等級" to "Q（約耐 25% 損傷）"), line("Q"))
        assertEquals(listOf("糾錯等級" to "H（約耐 30% 損傷）"), line("H"))
        // A shape we do not recognise is not displayed, not guessed.
        assertTrue(line("X").isEmpty())
    }

    @Test
    fun aztecPercentageAndPdf417Level() {
        assertEquals(
            listOf("糾錯等級" to "35%"),
            ScanInfoLogic.displayLines("AZTEC", mapOf("ERROR_CORRECTION_LEVEL" to "35%"))
        )
        assertEquals(
            listOf("糾錯等級" to "第 2 級"),
            ScanInfoLogic.displayLines("PDF_417", mapOf("ERROR_CORRECTION_LEVEL" to "2"))
        )
        assertTrue(
            ScanInfoLogic.displayLines("PDF_417", mapOf("ERROR_CORRECTION_LEVEL" to "9")).isEmpty()
        )
        // EC metadata under an unrelated format is not shown.
        assertTrue(
            ScanInfoLogic.displayLines("EAN_13", mapOf("ERROR_CORRECTION_LEVEL" to "M")).isEmpty()
        )
    }

    @Test
    fun repairsShowOnlyAboveZero() {
        assertTrue(
            ScanInfoLogic.displayLines("QR_CODE", mapOf("ERRORS_CORRECTED" to "0")).isEmpty()
        )
        assertEquals(
            listOf("解碼修復" to "修復了 3 處錯誤"),
            ScanInfoLogic.displayLines("QR_CODE", mapOf("ERRORS_CORRECTED" to "3"))
        )
        assertEquals(
            listOf("解碼修復" to "修復了 1 處擦除"),
            ScanInfoLogic.displayLines("PDF_417", mapOf("ERASURES_CORRECTED" to "1"))
        )
        // Non-numeric counts are not evidence; dropped.
        assertTrue(
            ScanInfoLogic.displayLines("QR_CODE", mapOf("ERRORS_CORRECTED" to "many")).isEmpty()
        )
    }

    @Test
    fun supplementAndOrderingAndEmpty() {
        val lines = ScanInfoLogic.displayLines(
            "QR_CODE",
            mapOf(
                "ERRORS_CORRECTED" to "2",
                "UPC_EAN_EXTENSION" to "12345",
                "ERROR_CORRECTION_LEVEL" to "M",
                "SOMETHING_ELSE" to "ignored"
            )
        )
        assertEquals(
            listOf(
                "糾錯等級" to "M（約耐 15% 損傷）",
                "附加碼" to "12345",
                "解碼修復" to "修復了 2 處錯誤"
            ),
            lines
        )
        assertTrue(ScanInfoLogic.displayLines("QR_CODE", emptyMap()).isEmpty())
        assertTrue(ScanInfoLogic.displayLines(null, emptyMap()).isEmpty())
    }

    @Test
    fun extractionWhitelistsAndStringifies() {
        val result = Result("x", null, null, BarcodeFormat.QR_CODE)
        result.putMetadata(ResultMetadataType.ERROR_CORRECTION_LEVEL, "M")
        result.putMetadata(ResultMetadataType.ERRORS_CORRECTED, 3)
        result.putMetadata(ResultMetadataType.SYMBOLOGY_IDENTIFIER, "]Q2")
        result.putMetadata(ResultMetadataType.POSSIBLE_COUNTRY, "CN")
        result.putMetadata(ResultMetadataType.BYTE_SEGMENTS, listOf(byteArrayOf(1, 2)))
        val meta = QrCodec.metadataOf(result)
        assertEquals(
            mapOf("ERROR_CORRECTION_LEVEL" to "M", "ERRORS_CORRECTED" to "3"),
            meta
        )
    }

    @Test
    fun endToEndDecodesCarryMetadata() {
        val qr = QrCodec.encodeQrMatrix("https://example.com")
        val qrPx = QrCodec.matrixToPixels(qr)
        val qrDecoded = QrCodec.decodeFromPixels(qrPx, qr.width, qr.height)
        assertEquals("M", qrDecoded?.metadata?.get("ERROR_CORRECTION_LEVEL"))
        assertEquals("0", qrDecoded?.metadata?.get("ERRORS_CORRECTED"))

        val az = QrCodec.encodeMatrix("Hello Aztec", BarcodeFormat.AZTEC, 480, 480)
        val azPx = QrCodec.matrixToPixels(az)
        val azDecoded = QrCodec.decodeFromPixels(azPx, az.width, az.height)
        assertTrue(
            azDecoded?.metadata?.get("ERROR_CORRECTION_LEVEL")?.endsWith("%") == true
        )

        // EAN-13 only reports keys outside the whitelist
        // (country, symbology id), so its metadata stays empty.
        val ean = QrCodec.encodeBarcodeMatrix("6901234567892", BarcodeFormat.EAN_13)
        val eanPx = QrCodec.matrixToPixels(ean)
        val eanDecoded = QrCodec.decodeFromPixels(eanPx, ean.width, ean.height)
        assertEquals("6901234567892", eanDecoded?.text)
        assertTrue(eanDecoded?.metadata?.isEmpty() == true)
    }
}
