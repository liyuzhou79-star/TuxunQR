package com.tuxunqr.android

import com.tuxunqr.android.qr.MedicalCodeLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.170: medical / drug content recognition pins. The
 * gates are deliberately strict (evidence in
 * docs/FORMAT_COVERAGE.md): every positive here is a
 * documented real-world shape, and the negatives are the
 * near-misses that must NOT be labelled — a wrong medical
 * label is worse than none.
 */
class MedicalCodeLogicTest {

    // ---- drug traceability code ----

    @Test
    fun drugTraceMatchesTheDocumentedShape() {
        // Code 128C, 20 digits, leading 8 — the supervision /
        // traceability code on drug packs (the Mashang Fangxin
        // spec's own worked example starts 81234…).
        val hit = MedicalCodeLogic.detect(
            "81234567890123456789", "CODE_128"
        )
        assertTrue(hit is MedicalCodeLogic.Hit.DrugTrace)
        assertEquals(
            MedicalCodeLogic.Kind.DRUG_TRACE,
            MedicalCodeLogic.detectKind(
                "81234567890123456789", "CODE_128"
            )
        )
        assertEquals(
            "藥品追溯碼",
            MedicalCodeLogic.kindLabel(MedicalCodeLogic.Kind.DRUG_TRACE)
        )
    }

    @Test
    fun drugTraceRejectsNearMisses() {
        // Wrong leading digit.
        assertNull(MedicalCodeLogic.detect("71234567890123456789", "CODE_128"))
        // 19 and 21 digits.
        assertNull(MedicalCodeLogic.detect("8123456789012345678", "CODE_128"))
        assertNull(MedicalCodeLogic.detect("812345678901234567890", "CODE_128"))
        // A letter inside.
        assertNull(MedicalCodeLogic.detect("8123456789012345678A", "CODE_128"))
        // Same digits, wrong carrier: the documented carrier
        // is Code 128 — a QR or an ITF with these digits is
        // not the drug code.
        assertNull(MedicalCodeLogic.detect("81234567890123456789", "QR_CODE"))
        assertNull(MedicalCodeLogic.detect("81234567890123456789", "ITF"))
        assertNull(MedicalCodeLogic.detect("81234567890123456789", null))
        // Grouped human-readable form is not what decoders
        // return; spaces make it a different (unmatched) string.
        assertNull(
            MedicalCodeLogic.detect("81234 56789 01234 56789", "CODE_128")
        )
    }

    // ---- GS1 UDI ----

    // GTIN-14 with a verified GS1 check digit (…8907).
    private val gtin = "69712345678907"
    private val gs = "\u001D"

    @Test
    fun udiParsesTheFullShape() {
        val raw = "01" + gtin + "17260131" + "10LOT2026A" +
            gs + "21SN0001XYZ"
        val hit = MedicalCodeLogic.detect(raw, "DATA_MATRIX")
        assertTrue(hit is MedicalCodeLogic.Hit.Udi)
        val fields = (hit as MedicalCodeLogic.Hit.Udi).fields
        assertEquals(gtin, fields.gtin)
        assertEquals("LOT2026A", fields.lot)
        assertEquals("SN0001XYZ", fields.serial)
        assertEquals("260131", fields.expiry)
        assertNull(fields.productionDate)
        assertEquals("2026-01-31", MedicalCodeLogic.gs1DateDisplay("260131"))
        assertEquals(
            "醫療器械 UDI",
            MedicalCodeLogic.kindLabel(MedicalCodeLogic.Kind.GS1_UDI)
        )
    }

    @Test
    fun udiParsesSerialOnlyAndLotAtEndOfString() {
        // Serial as the only production identifier, no GS
        // needed when the variable field runs to the end.
        val withSerial = "01" + gtin + "21ABC123"
        assertTrue(
            MedicalCodeLogic.detect(withSerial, "QR_CODE")
                is MedicalCodeLogic.Hit.Udi
        )
        // Lot at the end, expiry before it (fixed fields need
        // no separator).
        val lotLast = "01" + gtin + "17260131" + "10LOT1"
        val hit = MedicalCodeLogic.detect(lotLast, "CODE_128")
        assertTrue(hit is MedicalCodeLogic.Hit.Udi)
        assertEquals(
            "LOT1", (hit as MedicalCodeLogic.Hit.Udi).fields.lot
        )
        // Production date is captured when present.
        val withDate = "01" + gtin + "11250102" + "10L9"
        val hit2 = MedicalCodeLogic.detect(withDate, "DATA_MATRIX")
        assertTrue(hit2 is MedicalCodeLogic.Hit.Udi)
        assertEquals(
            "250102",
            (hit2 as MedicalCodeLogic.Hit.Udi).fields.productionDate
        )
        assertEquals("2025-01-02", MedicalCodeLogic.gs1DateDisplay("250102"))
        // Day 00 means "end of month" in GS1: display the month.
        assertEquals("2026-01", MedicalCodeLogic.gs1DateDisplay("260100"))
    }

    @Test
    fun udiRejectsBrokenShapes() {
        // Check digit wrong (…8908 instead of …8907).
        assertNull(
            MedicalCodeLogic.detect(
                "0169712345678908" + "10LOT1", "DATA_MATRIX"
            )
        )
        // GTIN alone, no production identifier at all.
        assertNull(MedicalCodeLogic.detect("01" + gtin, "DATA_MATRIX"))
        // GTIN + expiry but neither lot nor serial: a product
        // label, not a unit identifier.
        assertNull(
            MedicalCodeLogic.detect("01" + gtin + "17260131", "DATA_MATRIX")
        )
        // Unknown AI in the stream.
        assertNull(
            MedicalCodeLogic.detect(
                "01" + gtin + "99XYZ" + "10LOT1", "DATA_MATRIX"
            )
        )
        // Illegal date (month 13).
        assertNull(
            MedicalCodeLogic.detect(
                "01" + gtin + "17261301" + "10LOT1", "DATA_MATRIX"
            )
        )
        // Trailing garbage after the last element.
        assertNull(
            MedicalCodeLogic.detect(
                "01" + gtin + "10LOT1" + gs + "21SN1" + gs + "Z",
                "DATA_MATRIX"
            )
        )
        // Wrong carriers: PDF417 / EAN are not GS1 UDI carriers
        // in this gate.
        assertNull(
            MedicalCodeLogic.detect("01" + gtin + "10LOT1", "PDF_417")
        )
        assertNull(
            MedicalCodeLogic.detect("01" + gtin + "10LOT1", "EAN_13")
        )
        // Ordinary content never matches.
        assertNull(
            MedicalCodeLogic.detect("https://example.com", "QR_CODE")
        )
        assertNull(MedicalCodeLogic.detect("hello world", "QR_CODE"))
    }

    @Test
    fun gtinCheckDigitArithmetic() {
        assertTrue(MedicalCodeLogic.gtinCheckDigitValid("69712345678907"))
        assertTrue(MedicalCodeLogic.gtinCheckDigitValid("06912345678902"))
        assertEquals(
            false, MedicalCodeLogic.gtinCheckDigitValid("69712345678908")
        )
        assertEquals(
            false, MedicalCodeLogic.gtinCheckDigitValid("6971234567890")
        )
        assertEquals(
            false, MedicalCodeLogic.gtinCheckDigitValid("6971234567890A")
        )
    }
}
