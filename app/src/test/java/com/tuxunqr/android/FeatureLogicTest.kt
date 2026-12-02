package com.tuxunqr.android

import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.HistoryExport
import com.tuxunqr.android.qr.BarcodeLogic
import com.tuxunqr.android.qr.BarcodeValidation
import com.tuxunqr.android.qr.BatchDeduper
import com.tuxunqr.android.qr.MinIntervalGate
import com.tuxunqr.android.qr.QrBuilders
import com.tuxunqr.android.qr.QrCodec
import com.tuxunqr.android.qr.ScanContent
import com.tuxunqr.android.qr.classifyContent
import com.tuxunqr.android.util.FileNames
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FeatureLogicTest {

    // ---------- Barcode validation ----------

    @Test
    fun ean13CheckDigitMatchesKnownVector() {
        // 4006381333931 is the classic published EAN-13 test number.
        assertEquals(1, BarcodeLogic.ean13CheckDigit("400638133393"))
        val ok = BarcodeLogic.validate("EAN_13", "400638133393")
        assertEquals(BarcodeValidation.Ok("4006381333931"), ok)
        assertEquals(ok, BarcodeLogic.validate("EAN_13", "4006381333931"))
    }

    @Test
    fun ean13WrongCheckDigitIsRejectedInPlainWords() {
        val result = BarcodeLogic.validate("EAN_13", "4006381333932")
        assertTrue(result is BarcodeValidation.Error)
        val message = (result as BarcodeValidation.Error).message
        assertTrue(message.contains("校驗位"))
        assertTrue(message.contains("1"))
    }

    @Test
    fun ean13WrongLengthAndNonDigitsRejected() {
        assertTrue(BarcodeLogic.validate("EAN_13", "12345") is BarcodeValidation.Error)
        assertTrue(BarcodeLogic.validate("EAN_13", "40063813339a") is BarcodeValidation.Error)
    }

    @Test
    fun upcACheckDigitMatchesKnownVector() {
        // 036000291452 is the classic published UPC-A test number.
        assertEquals(2, BarcodeLogic.upcACheckDigit("03600029145"))
        assertEquals(
            BarcodeValidation.Ok("036000291452"),
            BarcodeLogic.validate("UPC_A", "03600029145")
        )
        assertTrue(BarcodeLogic.validate("UPC_A", "036000291453") is BarcodeValidation.Error)
    }

    @Test
    fun code39UppercasesAndRejectsBadChars() {
        assertEquals(
            BarcodeValidation.Ok("HELLO-123"),
            BarcodeLogic.validate("CODE_39", "hello-123")
        )
        assertTrue(BarcodeLogic.validate("CODE_39", "ABC*DEF") is BarcodeValidation.Error)
    }

    @Test
    fun code128AcceptsAsciiRejectsCjk() {
        assertTrue(BarcodeLogic.validate("CODE_128", "abc 123!") is BarcodeValidation.Ok)
        assertTrue(BarcodeLogic.validate("CODE_128", "你好") is BarcodeValidation.Error)
    }

    @Test
    fun barcodeEncodeDecodeRoundTrip() {
        val ean = (BarcodeLogic.validate("EAN_13", "400638133393") as BarcodeValidation.Ok).value
        val matrix = QrCodec.encodeBarcodeMatrix(ean, BarcodeFormat.EAN_13)
        val decoded = QrCodec.decodeFromPixels(
            QrCodec.matrixToPixels(matrix), matrix.width, matrix.height
        )
        assertEquals(ean, decoded?.text)
        assertEquals("EAN_13", decoded?.format)

        val c128 = QrCodec.encodeBarcodeMatrix("TUXUN-2026", BarcodeFormat.CODE_128)
        val decoded128 = QrCodec.decodeFromPixels(
            QrCodec.matrixToPixels(c128), c128.width, c128.height
        )
        assertEquals("TUXUN-2026", decoded128?.text)
    }

    @Test
    fun qrEncodeWithEachEcLevelWorks() {
        for (level in ErrorCorrectionLevel.entries) {
            val matrix = QrCodec.encodeQrMatrix("https://example.com", ecLevel = level)
            val decoded = QrCodec.decodeFromPixels(
                QrCodec.matrixToPixels(matrix), matrix.width, matrix.height
            )
            assertEquals("https://example.com", decoded?.text)
        }
    }

    // ---------- Continuous scan helpers ----------

    @Test
    fun batchDeduperIgnoresRepeatsInsideWindow() {
        val deduper = BatchDeduper(windowMs = 3_000)
        assertTrue(deduper.tryRecord("abc", "QR_CODE", 0))
        assertFalse(deduper.tryRecord("abc", "QR_CODE", 1_000))
        assertTrue(deduper.tryRecord("xyz", "QR_CODE", 1_000))
        assertTrue(deduper.tryRecord("abc", "QR_CODE", 3_500))
        deduper.reset()
        assertTrue(deduper.tryRecord("abc", "QR_CODE", 3_600))
    }

    @Test
    fun minIntervalGateThrottles() {
        val gate = MinIntervalGate(300)
        assertTrue(gate.tryPass(0))
        assertFalse(gate.tryPass(100))
        assertTrue(gate.tryPass(300))
        assertFalse(gate.tryPass(599))
        assertTrue(gate.tryPass(600))
    }

    // ---------- New result types ----------

    @Test
    fun telClassifiesAsPhone() {
        val content = classifyContent(QrBuilders.buildTel("13800000000"), "QR_CODE")
        assertTrue(content is ScanContent.Phone)
        assertEquals("13800000000", (content as ScanContent.Phone).number)
    }

    @Test
    fun mailtoClassifiesAsEmailWithSubject() {
        val payload = QrBuilders.buildMailto("a@b.com", "你好世界")
        val content = classifyContent(payload, "QR_CODE")
        assertTrue(content is ScanContent.Email)
        content as ScanContent.Email
        assertEquals("a@b.com", content.address)
        assertEquals("你好世界", content.subject)
    }

    @Test
    fun smsClassifiesAsSms() {
        val content = classifyContent(QrBuilders.buildSms("13800000000", "你好"), "QR_CODE")
        assertTrue(content is ScanContent.Sms)
        content as ScanContent.Sms
        assertEquals("13800000000", content.number)
        assertEquals("你好", content.body)
    }

    @Test
    fun geoClassifiesAsGeo() {
        val content = classifyContent(QrBuilders.buildGeo(31.2304, 121.4737), "QR_CODE")
        assertTrue(content is ScanContent.Geo)
        content as ScanContent.Geo
        assertEquals(31.2304, content.latitude, 0.0001)
        assertEquals(121.4737, content.longitude, 0.0001)
    }

    @Test
    fun vEventClassifiesAsCalendar() {
        val payload = "BEGIN:VEVENT\n" +
            "SUMMARY:開會\n" +
            "DTSTART:20261201T100000\n" +
            "DTEND:20261201T110000\n" +
            "LOCATION:會議室\n" +
            "END:VEVENT"
        val content = classifyContent(payload, "QR_CODE")
        assertTrue(content is ScanContent.CalendarEvent)
        content as ScanContent.CalendarEvent
        assertEquals("開會", content.title)
        assertEquals("會議室", content.location)
        assertTrue(content.beginMs != null)
        assertTrue(content.endMs != null)
    }

    // ---------- History export ----------

    private fun sampleEntries() = listOf(
        HistoryEntry(2L, HistoryEntry.KIND_SCAN, "含,逗號\"引號\"\n換行", "QR_CODE", 1_700_000_000_000L, favorite = true),
        HistoryEntry(1L, HistoryEntry.KIND_CREATE, "https://a.com", "EAN_13", 1_600_000_000_000L)
    )

    @Test
    fun csvExportEscapesAndHasHeader() {
        val csv = HistoryExport.formatCsv(sampleEntries())
        assertTrue(csv.startsWith("\uFEFF類型,格式,內容,時間,收藏"))
        // quotes doubled, whole cell quoted, so the raw newline stays inside quotes
        assertTrue(csv.contains("\"含,逗號\"\"引號\"\"\n換行\""))
        assertTrue(csv.contains("\"是\""))
        assertTrue(csv.contains("\"否\""))
    }

    @Test
    fun txtExportIsReadable() {
        val txt = HistoryExport.formatTxt(sampleEntries())
        assertTrue(txt.contains("共 2 條"))
        assertTrue(txt.contains("https://a.com"))
        assertTrue(txt.contains("已收藏"))
    }

    @Test
    fun exportFileNameShape() {
        val name = HistoryExport.exportFileName(1_700_000_000_000L, "csv")
        assertTrue(name.startsWith("tuxunqr-history-"))
        assertTrue(name.endsWith(".csv"))
    }

    // ---------- Saved image file names ----------

    @Test
    fun codeImageFileNameHasTimestamp() {
        val name = FileNames.codeImageFileName(1_700_000_000_000L)
        assertTrue(Regex("tuxunqr-\\d{8}-\\d{6}\\.png").matches(name))
    }
}
