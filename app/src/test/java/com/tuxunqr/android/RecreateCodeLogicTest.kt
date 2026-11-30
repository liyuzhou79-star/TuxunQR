package com.tuxunqr.android

import com.google.zxing.BarcodeFormat
import com.tuxunqr.android.qr.QrCodec
import com.tuxunqr.android.qr.RecreateCodeLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecreateCodeLogicTest {

    private fun render(format: String?, raw: String): RecreateCodeLogic.Plan.Render =
        RecreateCodeLogic.plan(format, raw) as RecreateCodeLogic.Plan.Render

    @Test
    fun qrAndMissingFormatRenderAsQr() {
        assertEquals(
            RecreateCodeLogic.Plan.Render("QR_CODE", false),
            render("QR_CODE", "https://example.com")
        )
        // Old history entries carry no format; they were QR codes.
        assertEquals(
            RecreateCodeLogic.Plan.Render("QR_CODE", false),
            render(null, "hello")
        )
        assertEquals(
            RecreateCodeLogic.Plan.Render("QR_CODE", false),
            render("", "hello")
        )
    }

    @Test
    fun twoDFormatsKeepTheirFormat() {
        assertEquals(
            RecreateCodeLogic.Plan.Render("DATA_MATRIX", false),
            render("DATA_MATRIX", "HELLO-DM")
        )
        assertEquals(
            RecreateCodeLogic.Plan.Render("AZTEC", false),
            render("AZTEC", "HELLO-AZTEC")
        )
        assertEquals(
            RecreateCodeLogic.Plan.Render("PDF_417", true),
            render("PDF_417", "HELLO-PDF")
        )
    }

    @Test
    fun oneDFormatsRenderWide() {
        for (format in listOf(
            "CODE_128", "CODE_39", "CODE_93", "EAN_13", "EAN_8",
            "UPC_A", "UPC_E", "ITF", "CODABAR"
        )) {
            assertEquals(
                RecreateCodeLogic.Plan.Render(format, true),
                render(format, "123456789012")
            )
        }
    }

    @Test
    fun blockedCasesSayWhy() {
        assertTrue(
            RecreateCodeLogic.plan("QR_CODE", "  ")
                is RecreateCodeLogic.Plan.Blocked
        )
        val tooLong = RecreateCodeLogic.plan(
            "QR_CODE", "x".repeat(RecreateCodeLogic.MAX_QR_CHARS + 1)
        )
        assertTrue(tooLong is RecreateCodeLogic.Plan.Blocked)
        assertTrue(
            RecreateCodeLogic.plan("RSS_14", "123")
                is RecreateCodeLogic.Plan.Blocked
        )
        // Exactly at the ceiling still renders.
        assertTrue(
            RecreateCodeLogic.plan(
                "QR_CODE", "x".repeat(RecreateCodeLogic.MAX_QR_CHARS)
            ) is RecreateCodeLogic.Plan.Render
        )
    }

    /** Encode with the same codec CodeRender uses, then decode back. */
    private fun roundTrip(format: BarcodeFormat, text: String, w: Int, h: Int): Pair<String?, String?> {
        val matrix = QrCodec.encodeMatrix(text, format, w, h)
        // Printed codes carry a quiet zone; add one like a real label.
        val pad = 16
        val width = matrix.width + pad * 2
        val height = matrix.height + pad * 2
        val pixels = IntArray(width * height) { 0xFFFFFFFF.toInt() }
        for (y in 0 until matrix.height) {
            for (x in 0 until matrix.width) {
                if (matrix[x, y]) pixels[(y + pad) * width + (x + pad)] =
                    0xFF000000.toInt()
            }
        }
        val decoded = QrCodec.decodeFromPixels(pixels, width, height)
        return decoded?.text to decoded?.format
    }

    @Test
    fun recreated2DCodesDecodeBack() {
        assertEquals(
            "HELLO-DM-1234" to "DATA_MATRIX",
            roundTrip(BarcodeFormat.DATA_MATRIX, "HELLO-DM-1234", 480, 480)
        )
        assertEquals(
            "HELLO-AZTEC-1234" to "AZTEC",
            roundTrip(BarcodeFormat.AZTEC, "HELLO-AZTEC-1234", 480, 480)
        )
        assertEquals(
            "HELLO-PDF-1234" to "PDF_417",
            roundTrip(BarcodeFormat.PDF_417, "HELLO-PDF-1234", 960, 480)
        )
    }

    @Test
    fun recreatedBarcodesDecodeBack() {
        val code128 = QrCodec.encodeBarcodeMatrix("HELLO-128", BarcodeFormat.CODE_128)
        val decoded128 = QrCodec.decodeFromPixels(
            QrCodec.matrixToPixels(code128), code128.width, code128.height
        )
        assertEquals("HELLO-128", decoded128?.text)
        assertEquals("CODE_128", decoded128?.format)

        val ean = QrCodec.encodeBarcodeMatrix("4006381333931", BarcodeFormat.EAN_13)
        val decodedEan = QrCodec.decodeFromPixels(
            QrCodec.matrixToPixels(ean), ean.width, ean.height
        )
        assertEquals("4006381333931", decodedEan?.text)
        assertEquals("EAN_13", decodedEan?.format)
    }
}
