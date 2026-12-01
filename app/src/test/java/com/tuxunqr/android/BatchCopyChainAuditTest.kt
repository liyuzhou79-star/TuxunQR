package com.tuxunqr.android

import com.tuxunqr.android.qr.BarcodeLogic
import com.tuxunqr.android.qr.BarcodeValidation
import com.tuxunqr.android.qr.BatchGenerateLogic
import com.tuxunqr.android.qr.RecreateLogic
import com.tuxunqr.android.qr.ScanContent
import com.tuxunqr.android.qr.ShareTextLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.95 closing audit of the batch and copy chains:
 *
 * 1. For every barcode format, the batch plan's per-line verdict
 *    is the single-create validation's verdict, verbatim — the
 *    batch path has no rule set of its own.
 * 2. The Ok set a plan produces (in order) is exactly what the
 *    save-all / share-all / record-history consumers filter out
 *    of it, and the batch key separates formats and contents.
 * 3. ShareTextLogic — the one assembly behind Share, result-page
 *    Copy-all, QrView Copy-all and the history share paths — is
 *    deterministic for all nine content types.
 * 4. A history entry recorded from a batch recreates into the
 *    create form with its own format, never a neighbour's.
 */
class BatchCopyChainAuditTest {

    /** format -> lines, each expected Ok (true) or Failed (false). */
    private val cases: Map<String, List<Pair<String, Boolean>>> = mapOf(
        "CODE_128" to listOf("ABC-123" to true, "你好" to false),
        "EAN_13" to listOf(
            "690123456789" to true,
            "6901234567893" to false,
            "12345" to false
        ),
        "UPC_A" to listOf("03600029145" to true, "036000291453" to false),
        "CODE_39" to listOf("CODE-39" to true, "CODE*39" to false),
        "ITF" to listOf(
            "123456" to true, "12345" to false, "1234A6" to false
        ),
        "CODABAR" to listOf(
            "12345" to true, "A12345" to false, "12A45" to false
        )
    )

    @Test
    fun batchVerdictsMatchSingleValidateForAllFormats() {
        for ((format, lines) in cases) {
            val planned = BatchGenerateLogic.plan(lines.map { it.first }, format)
            assertEquals("$format count", lines.size, planned.size)
            lines.forEachIndexed { i, (line, expectOk) ->
                val single = BarcodeLogic.validate(format, line)
                val p = planned[i]
                assertEquals(
                    "$format line $i ok-ness",
                    expectOk, p is BatchGenerateLogic.Planned.Ok
                )
                when (single) {
                    is BarcodeValidation.Ok -> {
                        p as BatchGenerateLogic.Planned.Ok
                        assertEquals("$format line $i value", single.value, p.payload)
                    }
                    is BarcodeValidation.Error -> {
                        p as BatchGenerateLogic.Planned.Failed
                        assertEquals("$format line $i reason", single.message, p.reason)
                    }
                }
            }
        }
    }

    @Test
    fun checkDigitCompletionIsIdenticalInBatchAndSingle() {
        // EAN-13: 12 digits gain the computed check digit.
        val ean = BatchGenerateLogic.plan(listOf("690123456789"), "EAN_13")
        assertEquals(
            "6901234567892",
            (ean[0] as BatchGenerateLogic.Planned.Ok).payload
        )
        // UPC-A: 11 digits gain the computed check digit.
        val upc = BatchGenerateLogic.plan(listOf("03600029145"), "UPC_A")
        assertEquals(
            "036000291452",
            (upc[0] as BatchGenerateLogic.Planned.Ok).payload
        )
        // Codabar: bare digits gain the A guards.
        val codabar = BatchGenerateLogic.plan(listOf("12345"), "CODABAR")
        assertEquals(
            "A12345A",
            (codabar[0] as BatchGenerateLogic.Planned.Ok).payload
        )
    }

    @Test
    fun planOkSetAndBatchKeyAreWhatConsumersUse() {
        val lines = listOf("690123456789", "你好世界", "6901234567892")
        val planned = BatchGenerateLogic.plan(lines, "EAN_13")
        val okPayloads = planned.filterIsInstance<BatchGenerateLogic.Planned.Ok>()
            .map { it.payload }
        // Exactly the valid lines, in input order — the list the
        // save/share/history consumers take from the plan.
        assertEquals(listOf("6901234567892", "6901234567892"), okPayloads)
        assertEquals(
            lines.size,
            planned.count { it is BatchGenerateLogic.Planned.Ok } +
                planned.count { it is BatchGenerateLogic.Planned.Failed }
        )
        // The dedupe key separates formats and contents, so the
        // same lines re-planned under another format record as a
        // new batch, and edited lines do too.
        val key = BatchGenerateLogic.batchKey(lines, "EAN_13")
        assertEquals(key, BatchGenerateLogic.batchKey(lines, "EAN_13"))
        assertNotEquals(key, BatchGenerateLogic.batchKey(lines, "CODE_128"))
        assertNotEquals(
            key,
            BatchGenerateLogic.batchKey(lines + "6901234567892", "EAN_13")
        )
    }

    @Test
    fun shareTextIsDeterministicForAllNineTypes() {
        val samples: List<ScanContent> = listOf(
            ScanContent.Url("https://example.com", "https://example.com"),
            ScanContent.Wifi(
                "WIFI:T:WPA;S:Home;P:secret;;",
                "Home", "secret", "WPA", false
            ),
            ScanContent.Contact(
                "BEGIN:VCARD", "張三", listOf("13800000000"),
                emptyList(), null
            ),
            ScanContent.Phone("tel:13800000000", "13800000000"),
            ScanContent.Email("mailto:a@example.com", "a@example.com", "你好", null),
            ScanContent.Sms("smsto:10086:查詢", "10086", "查詢"),
            ScanContent.Geo("geo:31.23,121.47", 31.23, 121.47, null),
            ScanContent.CalendarEvent(
                "BEGIN:VEVENT", "開會", 1798194600000L, 1798198200000L,
                null, null
            ),
            ScanContent.PlainText("一段文字", "QR_CODE")
        )
        assertEquals(9, samples.size)
        for (content in samples) {
            val first = ShareTextLogic.textFor(content, "QR_CODE", "備註一則")
            repeat(3) {
                assertEquals(
                    "${content::class.simpleName} textFor not deterministic",
                    first,
                    ShareTextLogic.textFor(content, "QR_CODE", "備註一則")
                )
            }
        }
    }

    @Test
    fun batchEntriesRecreateWithTheirOwnFormat() {
        // An EAN-13 batch entry: the recorded payload already
        // carries the appended check digit, and recreating it
        // lands on the barcode form still set to EAN-13.
        val eanPlan = BatchGenerateLogic.plan(listOf("690123456789"), "EAN_13")
        val eanPayload = (eanPlan[0] as BatchGenerateLogic.Planned.Ok).payload
        val eanDraft = RecreateLogic.draftFromPayload(eanPayload, "EAN_13")
        assertEquals("BARCODE", eanDraft.type)
        assertEquals("EAN_13", eanDraft.barcodeFormat)
        assertEquals("6901234567892", eanDraft.barcodeInput)

        // A Code 128 batch entry keeps Code 128 — no cross-talk
        // with the EAN entry above.
        val c128Plan = BatchGenerateLogic.plan(listOf("HELLO-123"), "CODE_128")
        val c128Payload = (c128Plan[0] as BatchGenerateLogic.Planned.Ok).payload
        val c128Draft = RecreateLogic.draftFromPayload(c128Payload, "CODE_128")
        assertEquals("BARCODE", c128Draft.type)
        assertEquals("CODE_128", c128Draft.barcodeFormat)
        assertEquals("HELLO-123", c128Draft.barcodeInput)

        // A QR batch entry recreates through classification,
        // not the barcode form.
        val urlDraft = RecreateLogic.draftFromPayload("https://a.com", "QR_CODE")
        assertEquals("URL", urlDraft.type)
        assertEquals("https://a.com", urlDraft.url)
        assertTrue(urlDraft.barcodeFormat != "EAN_13")
    }
}
