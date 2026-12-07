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
 * Batch 14, first leg (v1.0.304): payment and medical codes,
 * re-verified face by face against the design checklist —
 * WeChat / Alipay / UnionPay recognition, the auto-open payment
 * gates, the drug traceability code, the strict GS1 UDI, the
 * five-field split on the result page and the share card, the
 * history-row medical suffix, and the M3E presentation of the
 * payment banner and the medical card. Two real problems were
 * found and fixed in production (a UnionPay EMV payload with a
 * repeated top-level field was mislabelled); everything else
 * checked out with zero production changes, so this file pins
 * what the JVM suite can reach (changelog, the >= table guard,
 * the three-language fallback, the boundary probes, guide /
 * FAQ counts), and the source-level pins (the payment / medical
 * gates, the auto-open wiring, the five UDI rows in both
 * layouts, the copy wording, the collapse-proof enters) live in
 * hidden/sweep304.py and hidden/i18n304_audit.py.
 *
 * Fourteenth batch (.305): >= guard (1325), non-closing version.
 */
class M3EPaymentMedical304Test {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    // ---------- version / table / changelog ----------

    @Test
    fun changelog305Continuous() {
        assertEquals(306, Changelog.ENTRIES.size)
        assertEquals("1.0.305", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.305, no gaps.
        assertEquals(
            (0..305).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.304", Changelog.previous().first().version)
        assertEquals(305, Changelog.previous().size)
    }

    @Test
    fun tableHasAtLeast1321Keys() {
        // 1317 (v1.0.303) + 4 new v1.0.304 changelog lines: the
        // section title "審計" is reused; the four lines are new.
        // Only the signature line is reused, so it adds nothing.
        // Fourteenth batch (.305): >= guard (1325), non-closing version.
        assertTrue(AppStrings.TABLE.size >= 1325)
    }

    @Test
    fun entry304RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.304" }
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("审计", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第三十八版：支付码与医疗码专项复验"))
        assertTrue(simpSections[0].lines[1].startsWith("实修 2 处"))
        assertTrue(simpSections[0].lines[2].startsWith("第十四批第一版"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 305 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals("Audit", enSections[0].title)
        assertEquals(
            "M3E, thirty-eighth version: a focused re-check of payment and medical codes — WeChat / Alipay / UnionPay recognition, the three gates on auto-opening payment apps, the three gates on drug traceability codes, the strict GS1 element string for UDI, the five-field split on the result page and the share card, and the medical suffix on history rows, each checked item by item; 2 real problems found.",
            enSections[0].lines[0]
        )
        assertEquals(
            "Fixed 2: a UnionPay EMV payload with a repeated top-level field no longer counts — a duplicated template 15 and a duplicated country code (a later CN overwriting an earlier one) with a valid CRC used to be mislabelled UnionPay; every top-level field may now appear only once. Nothing else in production changed — Alipay is recognised only on qr.alipay.com, auto-open stays off by default and only fires on a fresh decode, the three drug-trace gates hold, and the UDI date gate with leap years and the variable-AI caps all hold.",
            enSections[0].lines[1]
        )
        assertEquals(
            "Fourteenth batch, first leg: v1.0.304, the payment and medical code re-check, has shipped; the table guard is back to >= (1321), exact equality is pinned only in the closing version.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 305 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1321 keys; all 2139 tests pass with no regressions",
            enSections[0].lines[3]
        )
        for (section in current.sections) {
            assertTrue(tr(section.title, trad) in AppStrings.TABLE)
            for (line in section.lines) {
                assertTrue("v1.0.304 line is not a table key: $line", line in AppStrings.TABLE)
            }
        }
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // line would be swallowed). .304 is current, so it is
        // not in previous() — but the filter is written anyway,
        // so this loop keeps passing when the next version
        // lands (.252 lesson, applied here from the start).
        val thirdLine = current.sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.304" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.304 line 3 duplicates ${entry.version}",
                other == thirdLine
            )
        }
        // The .303 entry's counts stay pinned at its own version.
        val prev = Changelog.ENTRIES.first { it.version == "1.0.303" }
        assertTrue(prev.sections[0].lines[3].contains("304 條"))
        assertTrue(prev.sections[0].lines[3].contains("1317 條"))
        assertTrue(prev.sections[0].lines[3].contains("2131 例"))
        // The .233 entry's counts stay pinned at its own version.
        val scan = Changelog.ENTRIES.first { it.version == "1.0.233" }
        assertTrue(scan.sections[0].lines[3].contains("234 條"))
        assertTrue(scan.sections[0].lines[3].contains("1031 條"))
        assertTrue(scan.sections[0].lines[3].contains("1352 例"))
    }

    @Test
    fun entry304ThirdLineIsUnique() {
        val third = Changelog.ENTRIES.first { it.version == "1.0.304" }
            .sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.304" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.304 line 3 duplicates ${entry.version}",
                other == third
            )
        }
    }

    @Test
    fun entry303RenderingNailUnchanged() {
        val prev = Changelog.ENTRIES.first { it.version == "1.0.303" }
        val line = prev.sections[0].lines[3]
        assertTrue(line.startsWith("更新記錄 1.0.0 至本版共 304 條"))
        assertTrue(line.contains("譯表 1317 條"))
        assertTrue(line.contains("全量測試 2131 例"))
        assertTrue(prev.sections[0].lines[0].startsWith("M3E 第三十七版"))
        // The fourteenth batch's legs are pinned as a set, so a
        // roll that rewrites one leg shows up here.
        val leg303 = Changelog.ENTRIES.first { it.version == "1.0.303" }
        assertTrue(leg303.sections[0].lines[3].contains("304 條"))
        assertTrue(leg303.sections[0].lines[3].contains("1317 條"))
        assertTrue(leg303.sections[0].lines[3].contains("2131 例"))
        val leg302 = Changelog.ENTRIES.first { it.version == "1.0.302" }
        assertTrue(leg302.sections[0].lines[3].contains("303 條"))
        assertTrue(leg302.sections[0].lines[3].contains("1313 條"))
        assertTrue(leg302.sections[0].lines[3].contains("2123 例"))
        val leg301 = Changelog.ENTRIES.first { it.version == "1.0.301" }
        assertTrue(leg301.sections[0].lines[3].contains("302 條"))
        assertTrue(leg301.sections[0].lines[3].contains("1309 條"))
        assertTrue(leg301.sections[0].lines[3].contains("2115 例"))
    }

    // ---------- the .304 face: payment + medical boundaries ----------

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
        // --- UnionPay: repeated top-level ids are malformed
        // (the .304 fix — both used to pass with a valid CRC).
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
        // --- UnionPay: the rest of the strict gate still holds.
        // Template 16 counts the same as 15.
        assertEquals(
            PaymentCodeLogic.Kind.UNIONPAY,
            PaymentCodeLogic.detect(emv(
                "00" to "01", "01" to "12",
                "16" to "1234567890123456",
                "53" to "156", "58" to "CN", "59" to "TESTSHOP"
            ))
        )
        // AID template with no country field at all: not claimed.
        val template = "0010A000000333" + "0108" + "87654321"
        assertNull(
            PaymentCodeLogic.detect(emv(
                "00" to "01", "01" to "12", "29" to template,
                "53" to "156", "59" to "TESTSHOP"
            ))
        )
        // CRC field anywhere but last: not claimed.
        val prefix = StringBuilder()
        for ((id, value) in listOf(
            "00" to "01", "01" to "12",
            "15" to "1234567890123456",
            "53" to "156", "58" to "CN"
        )) {
            prefix.append(id)
            prefix.append(value.length.toString().padStart(2, '0'))
            prefix.append(value)
        }
        prefix.append("6304")
        val crc = PaymentCodeLogic.crc16Ccitt(prefix.toString())
        prefix.append(crc.toString(16).uppercase().padStart(4, '0'))
        prefix.append("5904SHOP")
        assertNull(PaymentCodeLogic.detect(prefix.toString()))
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
        // --- UDI: leap-year 2000, over-long AIs, separators,
        // duplicate GTIN AI, non-digit variant, leading GS.
        val leap2000 = MedicalCodeLogic.detect(
            "01" + gtin + "17000229" + "10LOT1", "DATA_MATRIX"
        )
        assertTrue(leap2000 is MedicalCodeLogic.Hit.Udi)
        assertEquals("000229", (leap2000 as MedicalCodeLogic.Hit.Udi).fields.expiry)
        assertNull(
            MedicalCodeLogic.detect(
                "01" + gtin + "240" + "A".repeat(31) + gs + "10LOT1",
                "DATA_MATRIX"
            )
        )
        assertNull(
            MedicalCodeLogic.detect(
                "01" + gtin + "251" + "A".repeat(31) + gs + "10LOT1",
                "DATA_MATRIX"
            )
        )
        assertTrue(
            MedicalCodeLogic.detect(
                "01" + gtin + "10LOT1" + gs, "DATA_MATRIX"
            ) is MedicalCodeLogic.Hit.Udi
        )
        assertTrue(
            MedicalCodeLogic.detect(
                gs + "01" + gtin + "10LOT1", "DATA_MATRIX"
            ) is MedicalCodeLogic.Hit.Udi
        )
        assertNull(
            MedicalCodeLogic.detect(
                "01" + gtin + "01" + gtin + "10LOT1", "DATA_MATRIX"
            )
        )
        assertNull(
            MedicalCodeLogic.detect(
                "01" + gtin + "20AB" + "10LOT1", "DATA_MATRIX"
            )
        )
        // --- The share card's fifth UDI row: production date.
        val raw = "01" + gtin + "11250102" + "17260131" + "10LOT1"
        val content = classifyContent(raw, "DATA_MATRIX")
        assertTrue(content is ScanContent.PlainText)
        val fields = ResultCardLogic.build(content, "DATA_MATRIX", 0L).fields
        assertTrue(fields.any { (label, value) -> label == "生產日期" && value == "2025-01-02" })
        assertTrue(fields.any { (label, value) -> label == "有效期" && value == "2026-01-31" })
        assertTrue(fields.any { (label, value) -> label == "產品編號（GTIN）" && value == gtin })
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
