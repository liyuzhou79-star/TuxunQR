package com.tuxunqr.android

import com.tuxunqr.android.qr.BarcodeLogic
import com.tuxunqr.android.qr.BarcodeValidation
import com.tuxunqr.android.qr.BatchGenerateLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.93: the batch plan's per-line verdicts for a mixed
 * good/bad input set, across QR_CODE / CODE_128 / EAN_13.
 * Barcode lines must land exactly where the single-create
 * validation ([BarcodeLogic.validate], the same call the create
 * form uses) lands — value for value, message for message — so
 * batch and single can never drift into two rule sets.
 */
class BatchPlanFormatTest {

    private val lines = listOf(
        "690123456789",   // 12 digits: EAN-13 check digit gets appended
        "6901234567892",  // 13 digits, check digit right (…89 → 2)
        "6901234567893",  // 13 digits, check digit wrong
        "你好世界",         // not ASCII, not digits
        "HELLO-123"       // plain ASCII
    )

    private fun okPayload(p: BatchGenerateLogic.Planned): String =
        (p as BatchGenerateLogic.Planned.Ok).payload

    private fun failedReason(p: BatchGenerateLogic.Planned): String =
        (p as BatchGenerateLogic.Planned.Failed).reason

    @Test
    fun qrPlanPassesEveryLineVerbatim() {
        val planned = BatchGenerateLogic.plan(lines, "QR_CODE")
        assertEquals(lines.size, planned.size)
        planned.forEachIndexed { i, p ->
            assertTrue("line $i should be Ok", p is BatchGenerateLogic.Planned.Ok)
            assertEquals(lines[i], okPayload(p))
        }
    }

    @Test
    fun ean13PlanAppendsAndRejectsLikeSingleCreate() {
        val planned = BatchGenerateLogic.plan(lines, "EAN_13")
        // 12 digits: check digit appended, same as single create.
        assertEquals("6901234567892", okPayload(planned[0]))
        // 13 digits with the right check digit pass untouched.
        assertEquals("6901234567892", okPayload(planned[1]))
        // 13 digits with a wrong check digit fail with the
        // single-create wording, digit included.
        assertEquals(
            "最後一位校驗位不對，按你填的前 12 位算，應該是 2",
            failedReason(planned[2])
        )
        assertEquals("EAN-13 只能填數字", failedReason(planned[3]))
        assertEquals("EAN-13 只能填數字", failedReason(planned[4]))
    }

    @Test
    fun code128PlanAcceptsAsciiRejectsChinese() {
        val planned = BatchGenerateLogic.plan(lines, "CODE_128")
        assertEquals("690123456789", okPayload(planned[0]))
        assertEquals("6901234567892", okPayload(planned[1]))
        // A wrong EAN check digit is just text to Code 128.
        assertEquals("6901234567893", okPayload(planned[2]))
        assertEquals(
            "Code 128 只能用常見英文字母、數字和符號，這個字符編不進去：你",
            failedReason(planned[3])
        )
        assertEquals("HELLO-123", okPayload(planned[4]))
    }

    @Test
    fun sameLineDifferentFormatsDifferentVerdicts() {
        val qr = BatchGenerateLogic.plan(lines, "QR_CODE")
        val ean = BatchGenerateLogic.plan(lines, "EAN_13")
        val c128 = BatchGenerateLogic.plan(lines, "CODE_128")
        // Line 3 (wrong EAN check digit): fine as QR and Code 128,
        // refused as EAN-13 — the chosen format really drives it.
        assertTrue(qr[2] is BatchGenerateLogic.Planned.Ok)
        assertTrue(c128[2] is BatchGenerateLogic.Planned.Ok)
        assertTrue(ean[2] is BatchGenerateLogic.Planned.Failed)
        // Line 4 (Chinese): fine as QR, refused by both barcodes.
        assertTrue(qr[3] is BatchGenerateLogic.Planned.Ok)
        assertTrue(ean[3] is BatchGenerateLogic.Planned.Failed)
        assertTrue(c128[3] is BatchGenerateLogic.Planned.Failed)
    }

    @Test
    fun planVerdictsMatchSingleValidateVerbatim() {
        for (format in listOf("EAN_13", "CODE_128")) {
            val planned = BatchGenerateLogic.plan(lines, format)
            lines.forEachIndexed { i, line ->
                when (val v = BarcodeLogic.validate(format, line)) {
                    is BarcodeValidation.Ok -> {
                        assertTrue("$format line $i", planned[i] is BatchGenerateLogic.Planned.Ok)
                        assertEquals(v.value, okPayload(planned[i]))
                    }
                    is BarcodeValidation.Error -> {
                        assertTrue("$format line $i", planned[i] is BatchGenerateLogic.Planned.Failed)
                        assertEquals(v.message, failedReason(planned[i]))
                    }
                }
            }
        }
    }
}
