package com.tuxunqr.android

import com.google.zxing.BarcodeFormat
import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.HistoryExport
import com.tuxunqr.android.data.HistoryLogic
import com.tuxunqr.android.qr.BarcodeLogic
import com.tuxunqr.android.qr.BarcodeValidation
import com.tuxunqr.android.qr.BatchGenerateLogic
import com.tuxunqr.android.qr.DecodedCode
import com.tuxunqr.android.qr.FormatNames
import com.tuxunqr.android.qr.Gs1CheckDigit
import com.tuxunqr.android.qr.Gs1Prefix
import com.tuxunqr.android.qr.QrCodec
import com.tuxunqr.android.qr.RecreateCodeLogic
import com.tuxunqr.android.qr.ScanInfoLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * v1.0.86: chain audit for the batch-28 additions — ITF and
 * Codabar (v1.0.84) across create/batch/recognise/history/
 * stats/export/recreate, and the scan-info metadata lines
 * (v1.0.85) across decode paths. Wiring-level facts (single
 * metadataOf definition, no LuminanceSource rotation calls,
 * one displayLines call site) are grep-verified in the
 * checkpoint; this test pins the pure-logic invariants.
 */
class NewFormatsMetaChainAuditTest {

    private fun entry(id: Long, format: String, content: String) = HistoryEntry(
        id = id,
        kind = HistoryEntry.KIND_SCAN,
        content = content,
        format = format,
        timestamp = id * 1000
    )

    @Test
    fun allSixCreateFormatsRoundTrip() {
        // format to (typed input, expected decoded text)
        val cases = listOf(
            Triple("CODE_128", "Hello-123", "Hello-123"),
            Triple("EAN_13", "690123456789", "6901234567892"),
            Triple("UPC_A", "03600029145", "036000291452"),
            Triple("CODE_39", "HELLO-123", "HELLO-123"),
            Triple("ITF", "1234567890", "1234567890"),
            // The reader strips Codabar guards (format's own rule).
            Triple("CODABAR", "12345", "12345")
        )
        for ((format, input, expectedText) in cases) {
            val v = BarcodeLogic.validate(format, input)
            assertTrue("$format must validate", v is BarcodeValidation.Ok)
            val payload = (v as BarcodeValidation.Ok).value
            val matrix = QrCodec.encodeBarcodeMatrix(payload, BarcodeFormat.valueOf(format))
            val decoded = QrCodec.decodeFromPixels(
                QrCodec.matrixToPixels(matrix), matrix.width, matrix.height
            )
            assertEquals("$format format name", format, decoded?.format)
            assertEquals("$format text", expectedText, decoded?.text)
        }
    }

    @Test
    fun batchPlanFailsBadNewFormatLinesWithoutPayloads() {
        val itf = BatchGenerateLogic.plan(listOf("1234567890", "123"), "ITF")
        assertTrue(itf[0] is BatchGenerateLogic.Planned.Ok)
        assertEquals("1234567890", (itf[0] as BatchGenerateLogic.Planned.Ok).payload)
        assertTrue(itf[1] is BatchGenerateLogic.Planned.Failed)

        val codabar = BatchGenerateLogic.plan(listOf("12345", "A12345"), "CODABAR")
        assertEquals("A12345A", (codabar[0] as BatchGenerateLogic.Planned.Ok).payload)
        assertTrue(codabar[1] is BatchGenerateLogic.Planned.Failed)
    }

    @Test
    fun encoderItselfRefusesAnOddItfAsTheLastLineOfDefence() {
        // Validation is the gate, but if anything ever slipped
        // past it, the writer must refuse rather than emit an
        // undecodable code.
        try {
            QrCodec.encodeBarcodeMatrix("123", BarcodeFormat.ITF)
            fail("odd ITF must not encode")
        } catch (e: IllegalArgumentException) {
            // expected: the writer's own even-length rule
        }
    }

    @Test
    fun newFormatsInHistoryStatsAndExports() {
        val entries = listOf(
            entry(1, "ITF", "1234567890"),
            entry(2, "CODABAR", "12345"),
            entry(3, "ITF", "9876543210"),
            entry(4, "QR_CODE", "https://example.com")
        )
        assertEquals("ITF", FormatNames.displayName("ITF"))
        assertEquals("Codabar", FormatNames.displayName("CODABAR"))

        assertTrue(HistoryLogic.distinctFormats(entries).containsAll(listOf("ITF", "CODABAR")))
        val dist = HistoryLogic.formatDistribution(entries)
        assertEquals(entries.size, dist.sumOf { it.count })
        assertEquals(2, dist.first { it.format == "ITF" }.count)
        assertEquals("ITF", dist.first { it.format == "ITF" }.displayName)
        assertEquals("Codabar", dist.first { it.format == "CODABAR" }.displayName)

        val csv = HistoryExport.formatCsv(entries)
        assertTrue(csv.contains("ITF"))
        assertTrue(csv.contains("Codabar"))
        val txt = HistoryExport.formatTxt(entries)
        assertTrue(txt.contains("ITF"))
        assertTrue(txt.contains("Codabar"))

        // Serialisation keeps the raw format strings untouched.
        val json = HistoryEntry.listToJson(entries)
        val back = HistoryEntry.listFromJson(json)
        assertEquals(entries.map { it.format }, back.map { it.format })
    }

    @Test
    fun recreatePlansAndGs1SilenceForNewFormats() {
        for (format in listOf("ITF", "CODABAR")) {
            val plan = RecreateCodeLogic.plan(format, "12345")
            assertTrue(plan is RecreateCodeLogic.Plan.Render)
            assertEquals(true, (plan as RecreateCodeLogic.Plan.Render).wide)
            // Check digits and registration places belong to the
            // EAN/UPC family only; new formats get no invented story.
            assertNull(Gs1CheckDigit.verdict(format, "1234567890"))
            assertNull(Gs1CheckDigit.cardValue(format, "1234567890"))
            assertNull(Gs1Prefix.registrationPlace(format, "1234567890"))
            assertNull(Gs1Prefix.specialKind(format, "1234567890"))
        }
    }

    @Test
    fun metadataLinesDoNotDependOnWhichPathDecoded() {
        // The pixel path (gallery / clipboard / shared image all
        // share it) extracts real metadata from a fresh decode.
        val matrix = QrCodec.encodeQrMatrix("https://example.com")
        val decoded = QrCodec.decodeFromPixels(
            QrCodec.matrixToPixels(matrix), matrix.width, matrix.height
        )
        assertEquals("M", decoded?.metadata?.get("ERROR_CORRECTION_LEVEL"))
        val fromPixels = ScanInfoLogic.displayLines(decoded?.format, decoded?.metadata ?: emptyMap())
        // A DecodedCode carrying the same map by hand (what the
        // camera path produces through the same extraction point)
        // renders exactly the same lines.
        val manual = DecodedCode("https://example.com", "QR_CODE", decoded!!.metadata)
        val fromManual = ScanInfoLogic.displayLines(manual.format, manual.metadata)
        assertEquals(fromPixels, fromManual)
        assertEquals(listOf("糾錯等級" to "M（約耐 15% 損傷）"), fromPixels)
    }

    @Test
    fun metadataNeverEntersHistorySerialisation() {
        val entries = listOf(entry(1, "QR_CODE", "https://example.com"))
        val json = HistoryEntry.listToJson(entries)
        assertTrue(!json.contains("metadata"))
        assertTrue(!json.contains("ERROR_CORRECTION_LEVEL"))
        // The history-reopened contract: no metadata, no section.
        assertTrue(ScanInfoLogic.displayLines("QR_CODE", emptyMap()).isEmpty())
        assertTrue(DecodedCode("x", "QR_CODE").metadata.isEmpty())
    }
}
