package com.tuxunqr.android

import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.HistoryExport
import com.tuxunqr.android.data.HistoryLogic
import com.tuxunqr.android.qr.FriendCodeLogic
import com.tuxunqr.android.qr.Gs1CheckDigit
import com.tuxunqr.android.qr.Gs1Prefix
import com.tuxunqr.android.qr.LoginAuthLogic
import com.tuxunqr.android.qr.MedicalCodeLogic
import com.tuxunqr.android.qr.PaymentCodeLogic
import com.tuxunqr.android.qr.ScanContent
import com.tuxunqr.android.qr.SecretEnvelope
import com.tuxunqr.android.qr.classifyContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.172 audit of the batch-56 surfaces: the three new
 * formats flow through statistics and export unchanged; the
 * friend-code jump and the medical identification never
 * collide with the login / payment / envelope / GS1-hint
 * classifiers, in either direction.
 */
class Batch56AuditTest {

    private val friend = "tuxunchat://user/Tuxun"
    private val drug = "81234567890123456789"
    // The verified full-shape UDI from MedicalCodeLogicTest
    // (GTIN check digit valid, lot + serial present).
    private val udi = "01" + "69712345678907" + "17260131" +
        "10LOT2026A" + "\u001D" + "21SN0001XYZ"

    @Test
    fun friendCodeIsClaimedByNoOtherClassifier() {
        // The jump is a dispatch-layer decision on the raw
        // text, not a ScanContent variant: neither of the two
        // dispatch-level interceptors (envelope, login-auth)
        // claims a friend code, and the raw text survives
        // classification untouched for the jump to use. (The
        // generic parser buckets it as a URI — harmless: the
        // fresh-decode jump pre-empts the result page, and a
        // history reopen's open action fires the same
        // ACTION_VIEW by hand.)
        val classified = classifyContent(friend, "QR_CODE")
        assertFalse(classified is ScanContent.LoginAuth)
        assertFalse(classified is ScanContent.Encrypted)
        assertEquals(friend, classified.raw)
        assertNull(LoginAuthLogic.detect(friend))
        assertNull(PaymentCodeLogic.detect(friend))
        assertFalse(SecretEnvelope.isEnvelope(friend))
        assertNull(MedicalCodeLogic.detect(friend, "QR_CODE"))
        assertNull(Gs1Prefix.registrationPlace("QR_CODE", friend))
    }

    @Test
    fun medicalCodesCollideWithNothing() {
        // Both fixtures are real hits for their own detector —
        // the non-collisions below are meaningful, not vacuous.
        assertTrue(
            MedicalCodeLogic.detect(drug, "CODE_128") is
                MedicalCodeLogic.Hit.DrugTrace
        )
        assertTrue(
            MedicalCodeLogic.detect(udi, "QR_CODE") is
                MedicalCodeLogic.Hit.Udi
        )
        assertFalse(FriendCodeLogic.isFriendCode(drug))
        assertNull(PaymentCodeLogic.detect(drug))
        assertNull(LoginAuthLogic.detect(drug))
        assertFalse(SecretEnvelope.isEnvelope(drug))
        assertTrue(classifyContent(drug, "CODE_128") is ScanContent.PlainText)
        // The GS1 product hints (registration place, check
        // digit) are EAN/UPC-only: a Code 128 drug trace code
        // never grows a product line next to its medical card.
        assertNull(Gs1Prefix.registrationPlace("CODE_128", drug))
        assertNull(Gs1CheckDigit.cardValue("CODE_128", drug))

        assertFalse(FriendCodeLogic.isFriendCode(udi))
        assertNull(PaymentCodeLogic.detect(udi))
        assertNull(LoginAuthLogic.detect(udi))
    }

    @Test
    fun newFormatsFlowThroughStatisticsAndExport() {
        val entries = listOf(
            HistoryEntry(1, HistoryEntry.KIND_SCAN, "a", "MICRO_QR_CODE", 1),
            HistoryEntry(2, HistoryEntry.KIND_SCAN, "b", "RMQR_CODE", 2),
            HistoryEntry(3, HistoryEntry.KIND_SCAN, "c", "MAXICODE", 3),
            HistoryEntry(4, HistoryEntry.KIND_SCAN, "d", "MAXICODE", 4)
        )
        val dist = HistoryLogic.formatDistribution(entries)
            .associate { it.format to it.displayName }
        assertEquals("Micro QR 碼", dist["MICRO_QR_CODE"])
        assertEquals("rMQR 碼", dist["RMQR_CODE"])
        assertEquals("MaxiCode", dist["MAXICODE"])

        val rows = HistoryExport.rowsOf(entries)
        assertEquals(
            listOf("MICRO_QR_CODE", "RMQR_CODE", "MAXICODE", "MAXICODE"),
            rows.map { it.format }
        )
        assertEquals(listOf("a", "b", "c", "d"), rows.map { it.content })
    }

    @Test
    fun guideCarriesTheBatch56Features() {
        val titles = FeatureGuide.GROUPS.flatMap { it.entries }
            .map { it.title }
        assertTrue("藥品與醫療標識識別" in titles)
        assertTrue("TuxunChat 好友碼" in titles)
        assertEquals(25, FeatureGuide.entryCount())
    }
}
