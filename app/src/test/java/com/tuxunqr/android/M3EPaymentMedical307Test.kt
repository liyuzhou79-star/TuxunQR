package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.tr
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
 * Batch 15, first leg (v1.0.307): payment and medical codes,
 * re-verified a second round against the design checklist —
 * WeChat / Alipay / UnionPay recognition, the auto-open payment
 * gates, the drug traceability code, the strict GS1 UDI, the
 * five-field split on the result page and the share card, the
 * history-row medical suffix, and the M3E presentation of the
 * payment banner and the medical card. One real problem was
 * found and fixed in production (a UnionPay EMV payload with
 * an empty template 15/16 was mislabelled); everything else
 * checked out with zero production changes, so this file pins
 * what the JVM suite can reach (changelog, the >= table guard,
 * the three-language fallback, the boundary probes, guide /
 * FAQ counts), and the source-level pins (the payment / medical
 * gates, the auto-open wiring, the five UDI rows in both
 * layouts, the copy wording, the collapse-proof enters) live in
 * hidden/sweep307.py and hidden/i18n307_audit.py.
 *
 * Sixteenth batch (.310): >= guard (1345), non-closing version.
 */
class M3EPaymentMedical307Test {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    // ---------- version / table / changelog ----------

    @Test
    fun changelog308Continuous() {
        assertEquals(311, Changelog.ENTRIES.size)
        assertEquals("1.0.310", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.310, no gaps.
        assertEquals(
            (0..310).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.309", Changelog.previous().first().version)
        assertEquals(310, Changelog.previous().size)
    }

    @Test
    fun tableHasAtLeast1329Keys() {
        // 1329 (v1.0.306) + 4 new v1.0.307 changelog lines: the
        // section title "審計" is reused; the four lines are new.
        // Only the signature line is reused, so it adds nothing.
        // Sixteenth batch (.310): >= guard (1345), non-closing version.
        assertTrue(AppStrings.TABLE.size >= 1345)
    }

    @Test
    fun entry307RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.307" }
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("审计", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第四十一版：支付码与医疗码再验第二轮"))
        assertTrue(simpSections[0].lines[1].startsWith("实修 1 处"))
        assertTrue(simpSections[0].lines[2].startsWith("第十五批第一版"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 308 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals("Audit", enSections[0].title)
        assertEquals(
            "M3E, forty-first version: the payment and medical code re-verification, second round — the three WeChat forms, the Alipay host matched exactly, strict EMV plus CRC-16 for UnionPay, the three drug-trace gates, and the strict GS1 element string for UDI, each checked item by item; 1 real problem found.",
            enSections[0].lines[0]
        )
        assertEquals(
            "Fixed 1: an empty UnionPay EMV template no longer counts — a field 15 or 16 whose value is empty (length 00) with a valid CRC used to be mislabelled UnionPay; only a non-empty template counts now. Nothing else in production changed — the v1.0.304 rejection of repeated top-level fields still holds, auto-open stays off by default and only fires on a fresh decode, and the UDI leap-year rule and variable-AI caps all hold.",
            enSections[0].lines[1]
        )
        assertEquals(
            "Fifteenth batch, first leg: v1.0.307, the payment and medical code re-verification, second round, has shipped; the table guard is back to >= (1333), exact equality is pinned only in the closing version.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 308 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1333 keys; all 2163 tests pass with no regressions",
            enSections[0].lines[3]
        )
        for (section in current.sections) {
            assertTrue(tr(section.title, trad) in AppStrings.TABLE)
            for (line in section.lines) {
                assertTrue("v1.0.307 line is not a table key: $line", line in AppStrings.TABLE)
            }
        }
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // line would be swallowed). .307 is current, so it is
        // not in previous() — but the filter is written anyway,
        // so this loop keeps passing when the next version
        // lands (.252 lesson, applied here from the start).
        val thirdLine = current.sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.307" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.307 line 3 duplicates ${entry.version}",
                other == thirdLine
            )
        }
        // The .306 entry's counts stay pinned at its own version.
        val prev = Changelog.ENTRIES.first { it.version == "1.0.306" }
        assertTrue(prev.sections[0].lines[3].contains("307 條"))
        assertTrue(prev.sections[0].lines[3].contains("1329 條"))
        assertTrue(prev.sections[0].lines[3].contains("2155 例"))
        // The .233 entry's counts stay pinned at its own version.
        val scan = Changelog.ENTRIES.first { it.version == "1.0.233" }
        assertTrue(scan.sections[0].lines[3].contains("234 條"))
        assertTrue(scan.sections[0].lines[3].contains("1031 條"))
        assertTrue(scan.sections[0].lines[3].contains("1352 例"))
    }

    @Test
    fun entry307ThirdLineIsUnique() {
        val third = Changelog.ENTRIES.first { it.version == "1.0.307" }
            .sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.307" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.307 line 3 duplicates ${entry.version}",
                other == third
            )
        }
    }

    @Test
    fun entry306RenderingNailUnchanged() {
        val prev = Changelog.ENTRIES.first { it.version == "1.0.306" }
        val line = prev.sections[0].lines[3]
        assertTrue(line.startsWith("更新記錄 1.0.0 至本版共 307 條"))
        assertTrue(line.contains("譯表 1329 條"))
        assertTrue(line.contains("全量測試 2155 例"))
        assertTrue(prev.sections[0].lines[0].startsWith("M3E 第四十版"))
        // The fifteenth batch's legs are pinned as a set, so a
        // roll that rewrites one leg shows up here.
        val leg306 = Changelog.ENTRIES.first { it.version == "1.0.306" }
        assertTrue(leg306.sections[0].lines[3].contains("307 條"))
        assertTrue(leg306.sections[0].lines[3].contains("1329 條"))
        assertTrue(leg306.sections[0].lines[3].contains("2155 例"))
        val leg305 = Changelog.ENTRIES.first { it.version == "1.0.305" }
        assertTrue(leg305.sections[0].lines[3].contains("306 條"))
        assertTrue(leg305.sections[0].lines[3].contains("1325 條"))
        assertTrue(leg305.sections[0].lines[3].contains("2147 例"))
        val leg304 = Changelog.ENTRIES.first { it.version == "1.0.304" }
        assertTrue(leg304.sections[0].lines[3].contains("305 條"))
        assertTrue(leg304.sections[0].lines[3].contains("1321 條"))
        assertTrue(leg304.sections[0].lines[3].contains("2139 例"))
    }

    // ---------- the .307 face: payment + medical boundaries ----------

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

    private val gtin = "69712345678907"
    private val gs = "\u001D"

    @Test
    fun paymentMedicalBoundaryProbes() {
        // --- Alipay: host equality only, lookalikes rejected.
        assertEquals(
            PaymentCodeLogic.Kind.ALIPAY,
            PaymentCodeLogic.detect("https://qr.alipay.com/fkx123")
        )
        assertEquals(
            PaymentCodeLogic.Kind.ALIPAY,
            PaymentCodeLogic.detect("https://QR.ALIPAY.COM/fkx123")
        )
        assertEquals(
            PaymentCodeLogic.Kind.ALIPAY,
            PaymentCodeLogic.detect("http://qr.alipay.com/fkx123")
        )
        assertEquals(
            PaymentCodeLogic.Kind.ALIPAY,
            PaymentCodeLogic.detect("https://user@qr.alipay.com/x")
        )
        assertNull(PaymentCodeLogic.detect("https://www.alipay.com/"))
        assertNull(PaymentCodeLogic.detect("https://qr.alipay.com.evil.example/x"))
        assertNull(PaymentCodeLogic.detect("https://example.com/?u=qr.alipay.com"))
        assertNull(PaymentCodeLogic.detect("https://qr.alipay.com:443/fkx123"))
        assertNull(PaymentCodeLogic.detect("https://qr.alipay.com./fkx123"))
        assertNull(PaymentCodeLogic.detect("qr.alipay.com/fkx123"))
        assertNull(PaymentCodeLogic.detect("https://qr.alipay.com@evil.example/x"))
        assertNull(PaymentCodeLogic.detect("https://alipay.com/"))
        // --- WeChat: the three forms, nothing else.
        assertEquals(
            PaymentCodeLogic.Kind.WECHAT,
            PaymentCodeLogic.detect("wxp://f2f123456")
        )
        assertEquals(
            PaymentCodeLogic.Kind.WECHAT,
            PaymentCodeLogic.detect("weixin://wxpay/bizpayurl?pr=abc")
        )
        assertEquals(
            PaymentCodeLogic.Kind.WECHAT,
            PaymentCodeLogic.detect("https://payapp.weixin.qq.com/x")
        )
        assertNull(PaymentCodeLogic.detect("https://payapp.weixin.qq.com.evil.example/x"))
        assertNull(PaymentCodeLogic.detect("weixin://wxpay"))
        assertNull(PaymentCodeLogic.detect("WXP://f2f123456"))
        // --- UnionPay: CRC-16/CCITT-FALSE canonical check value.
        assertEquals(0x29B1, PaymentCodeLogic.crc16Ccitt("123456789"))
        // Empty template 15 / 16 with a valid CRC: not UnionPay
        // (the .307 fix — both used to be mislabelled).
        assertNull(
            PaymentCodeLogic.detect(emv(
                "00" to "01", "01" to "12", "15" to "",
                "53" to "156", "58" to "CN", "59" to "TESTSHOP"
            ))
        )
        assertNull(
            PaymentCodeLogic.detect(emv(
                "00" to "01", "01" to "12", "16" to "",
                "53" to "156", "58" to "CN", "59" to "TESTSHOP"
            ))
        )
        // A non-empty 15 still claims (control).
        assertEquals(
            PaymentCodeLogic.Kind.UNIONPAY,
            PaymentCodeLogic.detect(emv(
                "00" to "01", "01" to "12",
                "15" to "1234567890123456",
                "53" to "156", "58" to "CN", "59" to "TESTSHOP"
            ))
        )
        // Template 16 counts the same as 15.
        assertEquals(
            PaymentCodeLogic.Kind.UNIONPAY,
            PaymentCodeLogic.detect(emv(
                "00" to "01", "01" to "12",
                "16" to "1234567890123456",
                "53" to "156", "58" to "CN", "59" to "TESTSHOP"
            ))
        )
        // Repeated top-level ids are still rejected (.304 fix).
        assertNull(
            PaymentCodeLogic.detect(emv(
                "00" to "01", "01" to "12",
                "15" to "1234567890123456",
                "15" to "1234567890123456",
                "53" to "156", "58" to "CN", "59" to "TESTSHOP"
            ))
        )
        assertNull(
            PaymentCodeLogic.detect(emv(
                "00" to "01", "01" to "12",
                "15" to "1234567890123456",
                "53" to "156", "58" to "US", "58" to "CN", "59" to "TESTSHOP"
            ))
        )
        // Lowercase CRC hex still verifies (int comparison);
        // a wrong CRC is still rejected.
        val body = StringBuilder()
        for ((id, value) in listOf(
            "00" to "01", "01" to "12",
            "15" to "1234567890123456",
            "53" to "156", "58" to "CN", "59" to "TESTSHOP"
        )) {
            body.append(id)
            body.append(value.length.toString().padStart(2, '0'))
            body.append(value)
        }
        body.append("6304")
        val crc = PaymentCodeLogic.crc16Ccitt(body.toString())
        body.append(crc.toString(16).lowercase().padStart(4, '0'))
        assertEquals(PaymentCodeLogic.Kind.UNIONPAY, PaymentCodeLogic.detect(body.toString()))
        val bad = emv(
            "00" to "01", "01" to "12",
            "15" to "1234567890123456",
            "53" to "156", "58" to "CN", "59" to "TESTSHOP"
        ).dropLast(1) + "0"
        assertNull(PaymentCodeLogic.detect(bad))
        // Dynamic payload indicator (00 = 02) is still not
        // claimed: a miss, not a mislabel — expanding the gate
        // is a user decision, recorded in the design card.
        assertNull(
            PaymentCodeLogic.detect(emv(
                "00" to "02", "01" to "12",
                "15" to "1234567890123456",
                "53" to "156", "58" to "CN", "59" to "TESTSHOP"
            ))
        )
        // detect() trims surrounding whitespace.
        assertEquals(
            PaymentCodeLogic.Kind.ALIPAY,
            PaymentCodeLogic.detect("  https://qr.alipay.com/fkx123  ")
        )
        // --- Drug trace: the three gates, negatives one by one.
        assertTrue(MedicalCodeLogic.isDrugTrace("81234567890123456789", "CODE_128"))
        assertFalse(MedicalCodeLogic.isDrugTrace("71234567890123456789", "CODE_128"))
        assertFalse(MedicalCodeLogic.isDrugTrace("8123456789012345678", "CODE_128"))
        assertFalse(MedicalCodeLogic.isDrugTrace("812345678901234567890", "CODE_128"))
        assertFalse(MedicalCodeLogic.isDrugTrace("8123456789012345678A", "CODE_128"))
        assertFalse(MedicalCodeLogic.isDrugTrace("81234567890123456789", "QR_CODE"))
        assertFalse(MedicalCodeLogic.isDrugTrace("81234567890123456789", "ITF"))
        assertFalse(MedicalCodeLogic.isDrugTrace("81234567890123456789", null))
        assertFalse(MedicalCodeLogic.isDrugTrace("8123 4567 8901 2345 6789", "CODE_128"))
        assertFalse(MedicalCodeLogic.isDrugTrace(" 81234567890123456789", "CODE_128"))
        // --- UDI: leap years incl. the century rule, month/day
        // caps, variable-AI caps, lot/serial, GTIN check digit.
        assertTrue(
            MedicalCodeLogic.detect(
                "01" + gtin + "17000229" + "10LOT1", "DATA_MATRIX"
            ) is MedicalCodeLogic.Hit.Udi
        )
        assertTrue(
            MedicalCodeLogic.detect(
                "01" + gtin + "17240229" + "10LOT1", "DATA_MATRIX"
            ) is MedicalCodeLogic.Hit.Udi
        )
        assertNull(
            MedicalCodeLogic.detect(
                "01" + gtin + "17230229" + "10LOT1", "DATA_MATRIX"
            )
        )
        assertNull(
            MedicalCodeLogic.detect(
                "01" + gtin + "17990229" + "10LOT1", "DATA_MATRIX"
            )
        )
        assertNull(
            MedicalCodeLogic.detect(
                "01" + gtin + "17261301" + "10LOT1", "DATA_MATRIX"
            )
        )
        assertNull(
            MedicalCodeLogic.detect(
                "01" + gtin + "17260132" + "10LOT1", "DATA_MATRIX"
            )
        )
        assertNull(
            MedicalCodeLogic.detect(
                "01" + gtin + "17260431" + "10LOT1", "DATA_MATRIX"
            )
        )
        assertTrue(
            MedicalCodeLogic.detect(
                "01" + gtin + "17260100" + "10LOT1", "DATA_MATRIX"
            ) is MedicalCodeLogic.Hit.Udi
        )
        assertNull(
            MedicalCodeLogic.detect(
                "01" + gtin + "30" + "123456789" + gs + "10LOT1", "DATA_MATRIX"
            )
        )
        assertTrue(
            MedicalCodeLogic.detect(
                "01" + gtin + "30" + "12345678" + gs + "10LOT1", "DATA_MATRIX"
            ) is MedicalCodeLogic.Hit.Udi
        )
        assertNull(
            MedicalCodeLogic.detect(
                "01" + gtin + "37" + "12A45678" + gs + "10LOT1", "DATA_MATRIX"
            )
        )
        assertTrue(
            MedicalCodeLogic.detect(
                "01" + gtin + "37" + "12345678" + gs + "10LOT1", "DATA_MATRIX"
            ) is MedicalCodeLogic.Hit.Udi
        )
        assertNull(
            MedicalCodeLogic.detect(
                "01" + gtin + "17260131", "DATA_MATRIX"
            )
        )
        val serialOnly = MedicalCodeLogic.detect("01" + gtin + "21SN123", "DATA_MATRIX")
        assertTrue(serialOnly is MedicalCodeLogic.Hit.Udi)
        assertEquals("SN123", (serialOnly as MedicalCodeLogic.Hit.Udi).fields.serial)
        assertFalse(MedicalCodeLogic.gtinCheckDigitValid("69712345678908"))
        assertTrue(MedicalCodeLogic.gtinCheckDigitValid(gtin))
        assertNull(
            MedicalCodeLogic.detect(
                "01" + "69712345678908" + "10LOT1", "DATA_MATRIX"
            )
        )
        assertNull(
            MedicalCodeLogic.detect(
                "01" + gtin + "99XX" + gs + "10LOT1", "DATA_MATRIX"
            )
        )
        assertNull(
            MedicalCodeLogic.detect(
                "01" + gtin + "10LOT1" + gs + "1", "DATA_MATRIX"
            )
        )
        assertTrue(
            MedicalCodeLogic.detect(
                "01" + gtin + "240" + "A".repeat(30) + gs + "10LOT1", "DATA_MATRIX"
            ) is MedicalCodeLogic.Hit.Udi
        )
        val prod = MedicalCodeLogic.detect("01" + gtin + "11250102" + "10LOT1", "DATA_MATRIX")
        assertTrue(prod is MedicalCodeLogic.Hit.Udi)
        assertEquals("250102", (prod as MedicalCodeLogic.Hit.Udi).fields.productionDate)
        assertNull(MedicalCodeLogic.detect("01" + gtin + "10LOT1", "EAN_13"))
        assertNull(MedicalCodeLogic.detect("01" + gtin + "10LOT1", null))
        // --- The share card's five UDI rows, value by value.
        val raw = "01" + gtin + "11250102" + "17260131" + "10LOT1" + gs + "21SN9"
        val content = classifyContent(raw, "DATA_MATRIX")
        assertTrue(content is ScanContent.PlainText)
        val fields = ResultCardLogic.build(content, "DATA_MATRIX", 0L).fields
        assertTrue(fields.any { (label, value) -> label == "產品編號（GTIN）" && value == gtin })
        assertTrue(fields.any { (label, value) -> label == "批號" && value == "LOT1" })
        assertTrue(fields.any { (label, value) -> label == "序列號" && value == "SN9" })
        assertTrue(fields.any { (label, value) -> label == "有效期" && value == "2026-01-31" })
        assertTrue(fields.any { (label, value) -> label == "生產日期" && value == "2025-01-02" })
    }

    // ---------- i18n: three renderings + missing-key fallback ----------

    @Test
    fun missingKeyFallsBackToTraditional() {
        // Every key in the table must carry three non-blank
        // renderings: a blank simplified or English string
        // would show an empty label in that language.
        for ((traditional, pair) in AppStrings.TABLE) {
            assertTrue("blank traditional key", traditional.isNotBlank())
            assertTrue("blank simplified for $traditional", pair.first.isNotBlank())
            assertTrue("blank English for $traditional", pair.second.isNotBlank())
        }
        // A missing key falls back to the traditional text
        // itself, in all three languages — never blank, never
        // a crash, never a raw key shown as an empty string.
        val missing = "不存在的鍵"
        assertEquals(missing, tr(missing, trad))
        assertEquals(missing, tr(missing, simp))
        assertEquals(missing, tr(missing, en))
        // And the fallback only fires for missing keys: a real
        // key still returns its mapped rendering.
        assertEquals("扫描成功震动", tr("掃描成功震動", simp))
        assertEquals("Vibrate on scan success", tr("掃描成功震動", en))
    }

    @Test
    fun guide25AndFaq16StillHold() {
        assertEquals(25, FeatureGuide.entryCount())
        assertEquals(16, Faq.ENTRIES.size)
    }
}
