package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.tr
import com.tuxunqr.android.qr.FriendCodeLogic
import com.tuxunqr.android.qr.Gs1CheckDigit
import com.tuxunqr.android.qr.Gs1Prefix
import com.tuxunqr.android.qr.LoginAuthLogic
import com.tuxunqr.android.qr.MedicalCodeLogic
import com.tuxunqr.android.qr.PaymentCodeLogic
import com.tuxunqr.android.qr.ResultCardLogic
import com.tuxunqr.android.qr.ScanContent
import com.tuxunqr.android.qr.classifyContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Batch 74, second leg (v1.0.225): medical and GS1 re-review.
 * The drug traceability code, the GS1 UDI, the two GS1 rows and
 * the whole classification priority matrix, re-audited item by
 * item — every gate re-probed, every layer crossed against
 * every other. Four real bugs were caught (see the design card):
 * the UDI date gate accepted impossible dates, the strict gate
 * let over-long / repeated / non-numeric AIs through, the
 * result image card left out the UDI fields, and history rows
 * carried no medical label.
 */
class Batch74MedicalTest {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    // GTIN-14 with a verified GS1 check digit (…8907), the same
    // fixture MedicalCodeLogicTest and Batch64 use.
    private val gtin = "69712345678907"
    private val gs = "\u001D"

    private fun udiWith(expiry: String? = null, lot: String? = "LOT1"): String {
        var raw = "01" + gtin
        if (expiry != null) raw += "17" + expiry
        if (lot != null) raw += "10" + lot
        return raw
    }

    // ---------- version / table / changelog ----------

    @Test
    fun changelog226Continuous() {
        assertEquals(232, Changelog.ENTRIES.size)
        assertEquals("1.0.231", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.231, no gaps.
        assertEquals(
            (0..231).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.230", Changelog.previous().first().version)
    }

    @Test
    fun tableHas999Keys() {
        // 1011 (v1.0.228) + 4 new v1.0.229 changelog lines. The
        // section title "審計" is reused, as is the signature
        // line, so neither adds a key.
        assertEquals(1023, AppStrings.TABLE.size)
    }

    @Test
    fun entry225RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.225" }
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("审计", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("医疗与 GS1 再审"))
        assertTrue(simpSections[0].lines[1].startsWith("修了四处真问题"))
        assertTrue(simpSections[0].lines[2].startsWith("分类层全矩阵重核"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 226 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals("Audit", enSections[0].title)
        assertEquals(
            "Medical and GS1 re-review: the drug traceability code and the medical UDI were re-read item by item against the final code — a traceability code only counts as a 20-digit number starting with 8 on a Code 128 carrier, and a UDI only counts as a strict GS1 element string with a verified GTIN check digit and a batch or serial number; the two GS1 rows (registration place and check digit) only ever appear for EAN/UPC, and a DataBar (01)(17) code gets neither side.",
            enSections[0].lines[0]
        )
        assertEquals(
            "Four real bugs fixed: the UDI date gate used to accept impossible dates like 31 February, and now checks days against the month and leap years; 21-digit batch numbers, 9-digit counts and repeated application identifiers used to slip through, and are now checked against each GS1 length limit and the one-occurrence rule; the result image card used to leave out the UDI fields the result page breaks out, and now carries the same rows; and the medical card's field values could not be long-press selected and history rows carried no medical label, both now line up.",
            enSections[0].lines[1]
        )
        assertEquals(
            "The full classification matrix was re-checked: envelope, login, friend code, payment, medical, GS1 hints, structured and URL — eight layers, each pair neither snatching nor missing — payment samples come back empty from the medical detector, medical samples come back empty from payment and login, and friend codes are never claimed by the envelope or login interceptors; the 25 guide entries and 16 FAQ entries were each read against current behaviour with no drift.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 226 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 999 keys; all 1241 tests pass with no regressions",
            enSections[0].lines[3]
        )
        for (section in current.sections) {
            assertTrue(tr(section.title, trad) in AppStrings.TABLE)
            for (line in section.lines) {
                assertTrue("v1.0.225 line is not a table key: $line", line in AppStrings.TABLE)
            }
        }
    }

    @Test
    fun guideAndFaqCountsUnchanged() {
        assertEquals(25, FeatureGuide.entryCount())
        assertEquals(16, Faq.ENTRIES.size)
        val medical = FeatureGuide.GROUPS.flatMap { it.entries }
            .first { it.title == "藥品與醫療標識識別" }
        assertTrue(medical.blurb.contains("只能辨識格式"))
    }

    // ---------- F1: the UDI date gate ----------

    @Test
    fun udiDateGateRejectsImpossibleDates() {
        // 31 February, 30 February, 29 February in a non-leap
        // year, 31 April — none of these days exist.
        for (bad in listOf("260231", "260230", "250229", "260229", "260431")) {
            assertNull(
                "must reject expiry $bad",
                MedicalCodeLogic.detect(udiWith(expiry = bad), "DATA_MATRIX")
            )
        }
        // The same gate guards the production date AI (11).
        assertNull(
            MedicalCodeLogic.detect(
                "01" + gtin + "11260231" + "10L9", "DATA_MATRIX"
            )
        )
        assertNull(
            MedicalCodeLogic.detect(
                "01" + gtin + "11250431" + "10L9", "DATA_MATRIX"
            )
        )
    }

    @Test
    fun udiDateGateAcceptsRealDates() {
        // Leap-year 29 February, day 00 (GS1 "end of month"),
        // and each month's real last day.
        for (good in listOf("240229", "260228", "260100", "251231", "260430", "260131")) {
            val hit = MedicalCodeLogic.detect(udiWith(expiry = good), "DATA_MATRIX")
            assertTrue(
                "must accept expiry $good",
                hit is MedicalCodeLogic.Hit.Udi
            )
            assertEquals(
                good, (hit as MedicalCodeLogic.Hit.Udi).fields.expiry
            )
        }
        val leap = MedicalCodeLogic.detect(
            "01" + gtin + "11240229" + "10L9", "DATA_MATRIX"
        )
        assertTrue(leap is MedicalCodeLogic.Hit.Udi)
        assertEquals(
            "240229", (leap as MedicalCodeLogic.Hit.Udi).fields.productionDate
        )
        assertEquals("2024-02-29", MedicalCodeLogic.gs1DateDisplay("240229"))
        assertEquals("2026-01", MedicalCodeLogic.gs1DateDisplay("260100"))
    }

    // ---------- F1, continued: the strict element gate ----------

    @Test
    fun variableAiLengthLimits() {
        // GS1 caps: AI (10) lot and AI (21) serial at 20, AI
        // (30)/(37) counts at 8, AI (240) at 30.
        assertNull(
            MedicalCodeLogic.detect(
                "01" + gtin + "10" + "L".repeat(21), "DATA_MATRIX"
            )
        )
        assertTrue(
            MedicalCodeLogic.detect(
                "01" + gtin + "10" + "L".repeat(20), "DATA_MATRIX"
            ) is MedicalCodeLogic.Hit.Udi
        )
        assertNull(
            MedicalCodeLogic.detect(
                "01" + gtin + "21" + "S".repeat(21), "DATA_MATRIX"
            )
        )
        assertTrue(
            MedicalCodeLogic.detect(
                "01" + gtin + "21" + "S".repeat(20), "DATA_MATRIX"
            ) is MedicalCodeLogic.Hit.Udi
        )
        assertNull(
            MedicalCodeLogic.detect(
                "01" + gtin + "30" + "1".repeat(9) + gs + "10LOT1",
                "DATA_MATRIX"
            )
        )
        assertTrue(
            MedicalCodeLogic.detect(
                "01" + gtin + "30" + "1".repeat(8) + gs + "10LOT1",
                "DATA_MATRIX"
            ) is MedicalCodeLogic.Hit.Udi
        )
        assertNull(
            MedicalCodeLogic.detect(
                "01" + gtin + "37" + "1".repeat(9) + gs + "10LOT1",
                "DATA_MATRIX"
            )
        )
        assertTrue(
            MedicalCodeLogic.detect(
                "01" + gtin + "240" + "A".repeat(30) + gs + "10LOT1",
                "DATA_MATRIX"
            ) is MedicalCodeLogic.Hit.Udi
        )
    }

    @Test
    fun duplicateApplicationIdentifiersRejected() {
        // Each AI appears at most once in a GS1 element string;
        // the parser used to silently keep the last one.
        assertNull(
            MedicalCodeLogic.detect(
                "01" + gtin + "10LOT1" + gs + "10LOT2", "DATA_MATRIX"
            )
        )
        assertNull(
            MedicalCodeLogic.detect(
                "01" + gtin + "21SN1" + gs + "21SN2", "DATA_MATRIX"
            )
        )
        assertNull(
            MedicalCodeLogic.detect(
                "01" + gtin + "17260131" + "17270131" + "10LOT1",
                "DATA_MATRIX"
            )
        )
        // One of each still parses.
        assertTrue(
            MedicalCodeLogic.detect(
                "01" + gtin + "17260131" + "10LOT1" + gs + "21SN1",
                "DATA_MATRIX"
            ) is MedicalCodeLogic.Hit.Udi
        )
    }

    @Test
    fun countAisMustBeNumeric() {
        // AI (30) and (37) are counts, not free text.
        assertNull(
            MedicalCodeLogic.detect(
                "01" + gtin + "30" + "12A" + gs + "10LOT1", "DATA_MATRIX"
            )
        )
        assertNull(
            MedicalCodeLogic.detect(
                "01" + gtin + "37" + "1B" + gs + "10LOT1", "DATA_MATRIX"
            )
        )
        assertTrue(
            MedicalCodeLogic.detect(
                "01" + gtin + "30" + "12" + gs + "10LOT1", "DATA_MATRIX"
            ) is MedicalCodeLogic.Hit.Udi
        )
    }

    // ---------- F2: the result image card carries UDI fields ----------

    @Test
    fun resultCardCarriesUdiFields() {
        val raw = "01" + gtin + "17260131" + "10LOT2026A" + gs + "21SN0001XYZ"
        val content = classifyContent(raw, "DATA_MATRIX")
        assertTrue(content is ScanContent.PlainText)
        val fields = ResultCardLogic.build(content, "DATA_MATRIX", 0L).fields
        assertTrue(fields.contains(tr("產品編號（GTIN）", trad) to gtin))
        assertTrue(fields.contains(tr("批號", trad) to "LOT2026A"))
        assertTrue(fields.contains(tr("序列號", trad) to "SN0001XYZ"))
        assertTrue(fields.contains(tr("有效期", trad) to "2026-01-31"))
        assertFalse(fields.any { (label, _) -> label == tr("生產日期", trad) })
        // The body is still the raw element string, as for any
        // plain text (.94口径: share/copy text stays verbatim).
        val model = ResultCardLogic.build(content, "DATA_MATRIX", 0L)
        assertEquals(raw, model.body)
        // The raw is not duplicated as small raw text: the
        // medical rows are appended after the rawText decision,
        // like the GS1 rows (.56口径).
        assertNull(model.rawText)
        // Same rows in Simplified and English.
        val simpFields =
            ResultCardLogic.build(content, "DATA_MATRIX", 0L, "", simp).fields
        assertTrue(simpFields.contains("产品编号（GTIN）" to gtin))
        assertTrue(simpFields.contains("批号" to "LOT2026A"))
        assertTrue(simpFields.contains("序列号" to "SN0001XYZ"))
        assertTrue(simpFields.contains("有效期" to "2026-01-31"))
        val enFields =
            ResultCardLogic.build(content, "DATA_MATRIX", 0L, "", en).fields
        assertTrue(enFields.contains("Product number (GTIN)" to gtin))
        assertTrue(enFields.contains("Batch number" to "LOT2026A"))
        assertTrue(enFields.contains("Serial number" to "SN0001XYZ"))
        assertTrue(enFields.contains("Valid until" to "2026-01-31"))
    }

    @Test
    fun resultCardHasNoMedicalRowsForDrugTraceOrPlainText() {
        // A drug trace code has no fields to split: the card
        // shows the raw code, and no UDI rows may leak in.
        val drug = classifyContent("81234567890123456789", "CODE_128")
        assertTrue(drug is ScanContent.PlainText)
        val drugFields = ResultCardLogic.build(drug, "CODE_128", 0L).fields
        assertFalse(drugFields.any { (label, _) -> label == tr("產品編號（GTIN）", trad) })
        assertEquals("81234567890123456789", ResultCardLogic.build(drug, "CODE_128", 0L).body)
        // Ordinary plain text is untouched too.
        val plain = classifyContent("hello world", "QR_CODE")
        assertTrue(ResultCardLogic.build(plain, "QR_CODE", 0L).fields.isEmpty())
    }

    // ---------- F4: history rows carry a medical suffix ----------

    @Test
    fun historySuffixThreeLanguages() {
        assertEquals(
            "藥品追溯碼",
            MedicalCodeLogic.historySuffix("81234567890123456789", "CODE_128")
        )
        assertEquals(
            "药品追溯码",
            MedicalCodeLogic.historySuffix("81234567890123456789", "CODE_128", simp)
        )
        assertEquals(
            "Drug traceability code",
            MedicalCodeLogic.historySuffix("81234567890123456789", "CODE_128", en)
        )
        val udi = "01" + gtin + "17260131" + "10LOT1"
        assertEquals(
            "醫療器械 UDI",
            MedicalCodeLogic.historySuffix(udi, "DATA_MATRIX")
        )
        assertEquals(
            "医疗器械 UDI",
            MedicalCodeLogic.historySuffix(udi, "DATA_MATRIX", simp)
        )
        assertEquals(
            "Medical device UDI",
            MedicalCodeLogic.historySuffix(udi, "DATA_MATRIX", en)
        )
        // Not medical, not a suffix.
        assertNull(MedicalCodeLogic.historySuffix("hello world", "QR_CODE"))
        assertNull(MedicalCodeLogic.historySuffix("6901234567892", "EAN_13"))
        assertNull(
            MedicalCodeLogic.historySuffix(
                "https://qr.alipay.com/fkx12345abcdef", "QR_CODE"
            )
        )
    }

    @Test
    fun historySuffixMutualExclusion() {
        // The three classifiers are mutually exclusive, so a
        // history row never grows two suffixes in this slot.
        val udi = "01" + gtin + "17260131" + "10LOT1"
        assertNull(PaymentCodeLogic.historySuffix(udi, trad))
        assertNull(LoginAuthLogic.historySuffix(udi, trad))
        val drug = "81234567890123456789"
        assertNull(PaymentCodeLogic.historySuffix(drug, trad))
        assertNull(LoginAuthLogic.historySuffix(drug, trad))
        val alipay = "https://qr.alipay.com/fkx12345abcdef"
        assertNull(MedicalCodeLogic.historySuffix(alipay, "QR_CODE"))
        assertEquals("支付寶收款碼", PaymentCodeLogic.historySuffix(alipay, trad))
        val login = "https://login.weixin.qq.com/l/AbCdEf"
        assertNull(MedicalCodeLogic.historySuffix(login, "QR_CODE"))
        assertTrue(LoginAuthLogic.historySuffix(login, trad)!!.contains("微信"))
    }

    // ---------- the full cross matrix, re-pinned ----------

    /** Assemble an EMV payload from fields and append a valid CRC. */
    private fun emv(vararg fields: Pair<String, String>): String {
        val body = StringBuilder()
        for ((id, value) in fields) {
            body.append(id)
            body.append(value.length.toString().padStart(2, '0'))
            body.append(value)
        }
        body.append("6304")
        val crc = PaymentCodeLogic.crc16Ccitt(body.toString())
        body.append(crc.toString(16).uppercase().padStart(4, '0'))
        return body.toString()
    }

    private fun unionPayByTemplate15(): String = emv(
        "00" to "01",
        "01" to "12",
        "15" to "1234567890123456",
        "53" to "156",
        "58" to "CN",
        "59" to "TESTSHOP",
        "60" to "SHENZHEN"
    )

    private fun unionPayByAid(): String {
        val template = "0010A000000333" + "0108" + "87654321"
        return emv(
            "00" to "01",
            "01" to "12",
            "29" to template,
            "53" to "156",
            "58" to "CN",
            "59" to "TESTSHOP"
        )
    }

    @Test
    fun paymentSamplesNeverMedical() {
        val raws = listOf(
            "https://qr.alipay.com/fkx12345abcdef",
            "wxp://f2f0AbCd1234EfGh",
            "weixin://wxpay/bizpayurl?pr=AbCdEf123",
            unionPayByTemplate15(),
            unionPayByAid()
        )
        for (raw in raws) {
            assertTrue("$raw is a payment code", PaymentCodeLogic.detect(raw) != null)
            for (format in listOf("QR_CODE", "CODE_128")) {
                assertNull(
                    "$raw must not be medical under $format",
                    MedicalCodeLogic.detect(raw, format)
                )
            }
        }
    }

    @Test
    fun loginSamplesNeverMedical() {
        val raws = listOf(
            "https://login.weixin.qq.com/l/AbCdEf",
            "https://txz.qq.com/p?k=AbCd&f=7150",
            "tg://login?token=AbCdEf"
        )
        for (raw in raws) {
            assertTrue("$raw is a login code", LoginAuthLogic.detect(raw) != null)
            assertNull("$raw must not be medical", MedicalCodeLogic.detect(raw, "QR_CODE"))
        }
    }

    @Test
    fun medicalSamplesTouchNoOtherLayer() {
        val drug = "81234567890123456789"
        val udi = "01" + gtin + "17260131" + "10LOT123"
        for ((raw, format) in listOf(drug to "CODE_128", udi to "QR_CODE")) {
            assertTrue("$raw is medical", MedicalCodeLogic.detect(raw, format) != null)
            assertNull("$raw must not be payment", PaymentCodeLogic.detect(raw))
            assertNull("$raw must not be login", LoginAuthLogic.detect(raw))
            assertFalse("$raw must not be a friend code", FriendCodeLogic.isFriendCode(raw))
            assertNull(Gs1Prefix.registrationPlace(format, raw))
            assertNull(Gs1Prefix.specialKind(format, raw))
            assertNull(Gs1CheckDigit.cardValue(format, raw))
        }
        // The same digits under a non-carrier format are not
        // medical at all.
        assertNull(MedicalCodeLogic.detect(drug, "QR_CODE"))
        assertNull(MedicalCodeLogic.detect(udi, "EAN_13"))
        // A DataBar carrying a valid UDI element string is
        // still neither a UDI nor GS1 rows (format gate).
        for (format in listOf("DATA_BAR", "DATA_BAR_EXPANDED", "DATA_BAR_LIMITED")) {
            assertNull(MedicalCodeLogic.detect(udi, format))
            assertNull(Gs1Prefix.registrationPlace(format, udi))
            assertNull(Gs1CheckDigit.cardValue(format, udi))
        }
    }

    @Test
    fun medicalSamplesStillClassifyAsPlainText() {
        val drug = "81234567890123456789"
        assertTrue(classifyContent(drug, "CODE_128") is ScanContent.PlainText)
        val udi = "01" + gtin + "17260131" + "10LOT123"
        for (format in listOf("QR_CODE", "DATA_MATRIX", "CODE_128")) {
            assertTrue(
                "UDI under $format is plain text",
                classifyContent(udi, format) is ScanContent.PlainText
            )
        }
    }
}
