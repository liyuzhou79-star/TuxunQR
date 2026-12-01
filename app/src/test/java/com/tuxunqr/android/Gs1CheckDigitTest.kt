package com.tuxunqr.android

import com.tuxunqr.android.qr.BarcodeLogic
import com.tuxunqr.android.qr.Gs1CheckDigit
import com.tuxunqr.android.qr.ResultCardLogic
import com.tuxunqr.android.qr.classifyContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.76 check-digit display: the GS1 algorithm pinned with
 * real-world samples (each sample's last digit hand-verified
 * against the same algorithm the create side uses), the three
 * display wordings, and the not-applicable cases.
 */
class Gs1CheckDigitTest {

    @Test
    fun realSamplesPass() {
        // ISBN-13 (The Pragmatic Programmer's ISBN), a China-
        // prefix EAN-13, an ISSN-prefixed (977) EAN-13, the
        // classic UPC-A sample and an EAN-8 sample.
        assertEquals(
            Gs1CheckDigit.Verdict.Valid,
            Gs1CheckDigit.verdict("EAN_13", "9780201379624")
        )
        assertEquals(
            Gs1CheckDigit.Verdict.Valid,
            Gs1CheckDigit.verdict("EAN_13", "6901234567892")
        )
        assertEquals(
            Gs1CheckDigit.Verdict.Valid,
            Gs1CheckDigit.verdict("EAN_13", "9770028083002")
        )
        assertEquals(
            Gs1CheckDigit.Verdict.Valid,
            Gs1CheckDigit.verdict("UPC_A", "036000291452")
        )
        assertEquals(
            Gs1CheckDigit.Verdict.Valid,
            Gs1CheckDigit.verdict("EAN_8", "96385074")
        )
    }

    @Test
    fun flippedLastDigitFailsWithTheExpectedDigit() {
        assertEquals(
            Gs1CheckDigit.Verdict.Invalid(4),
            Gs1CheckDigit.verdict("EAN_13", "9780201379625")
        )
        assertEquals(
            Gs1CheckDigit.Verdict.Invalid(2),
            Gs1CheckDigit.verdict("UPC_A", "036000291450")
        )
        assertEquals(
            Gs1CheckDigit.Verdict.Invalid(4),
            Gs1CheckDigit.verdict("EAN_8", "96385071")
        )
    }

    @Test
    fun algorithmAgreesWithTheCreateSideFunctions() {
        // The display verdict must never disagree with the
        // check digits BarcodeLogic computes when creating.
        for (first12 in listOf("978020137962", "690123456789", "400638133393")) {
            val full = first12 + BarcodeLogic.ean13CheckDigit(first12)
            assertEquals(
                Gs1CheckDigit.Verdict.Valid,
                Gs1CheckDigit.verdict("EAN_13", full)
            )
        }
        for (first11 in listOf("03600029145", "61414123456")) {
            val full = first11 + BarcodeLogic.upcACheckDigit(first11)
            assertEquals(
                Gs1CheckDigit.Verdict.Valid,
                Gs1CheckDigit.verdict("UPC_A", full)
            )
        }
        // EAN-8's own function: 9638507 -> 4 (the sample above).
        assertEquals(4, Gs1CheckDigit.ean8CheckDigit("9638507"))
    }

    @Test
    fun notApplicableCasesReturnNull() {
        assertNull(Gs1CheckDigit.verdict("QR_CODE", "9780201379624"))
        assertNull(Gs1CheckDigit.verdict("CODE_128", "036000291452"))
        assertNull(Gs1CheckDigit.verdict(null, "9780201379624"))
        assertNull(Gs1CheckDigit.verdict("EAN_13", "97802013796A4"))
        assertNull(Gs1CheckDigit.verdict("EAN_13", "978020137962"))
        assertNull(Gs1CheckDigit.verdict("EAN_8", "9638507"))
        assertNull(Gs1CheckDigit.verdict("EAN_13", ""))
        assertNull(Gs1CheckDigit.cardValue("QR_CODE", "hello"))
        assertNull(Gs1CheckDigit.historyWarning("QR_CODE", "hello"))
    }

    @Test
    fun displayWordingComesFromOnePlace() {
        assertEquals(
            "已核對",
            Gs1CheckDigit.cardValue("EAN_13", "9780201379624")
        )
        assertEquals(
            "對不上，可能是誤讀（正確應為 4）",
            Gs1CheckDigit.cardValue("EAN_13", "9780201379625")
        )
        // History rows warn only on a mismatch.
        assertNull(Gs1CheckDigit.historyWarning("EAN_13", "9780201379624"))
        assertEquals(
            "校驗位對不上",
            Gs1CheckDigit.historyWarning("EAN_13", "9780201379625")
        )
    }

    @Test
    fun resultCardCarriesTheCheckLine() {
        val model = ResultCardLogic.build(
            content = classifyContent("9780201379624", "EAN_13"),
            format = "EAN_13",
            generatedAtMs = 0L
        )
        assertTrue(
            model.fields.any { it.first == "校驗位" && it.second == "已核對" }
        )
        val bad = ResultCardLogic.build(
            content = classifyContent("9780201379625", "EAN_13"),
            format = "EAN_13",
            generatedAtMs = 0L
        )
        assertTrue(
            bad.fields.any {
                it.first == "校驗位" &&
                    it.second == "對不上，可能是誤讀（正確應為 4）"
            }
        )
    }
}
