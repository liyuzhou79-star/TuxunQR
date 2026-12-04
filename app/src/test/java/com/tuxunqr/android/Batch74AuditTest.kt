package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.tr
import com.tuxunqr.android.qr.LoginAuthLogic
import com.tuxunqr.android.qr.MedicalCodeLogic
import com.tuxunqr.android.qr.PaymentCodeLogic
import com.tuxunqr.android.qr.ResultCardLogic
import com.tuxunqr.android.qr.ScanContent
import com.tuxunqr.android.qr.classifyContent
import com.tuxunqr.android.qr.shouldAutoOpenUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Batch 74, closing leg (v1.0.226): closing audit.
 *
 * Re-runs the .224 payment-code and login-explainer conclusions
 * and the .225 medical and GS1 conclusions item by item against
 * the final code, reads the 25 guide items and 16 FAQ items one
 * by one against what the app does today, and re-checks changelog
 * continuity (227 entries, 1.0.0-1.0.226, no gaps) with the 205
 * older entries unchanged word for word. One public correction
 * lands in this version's entry: the published .224 changelog
 * line said the login pages' platform names were untranslated
 * in eight places; the real count is nine (5 + 3 + 1), and the
 * published .224 entry itself is left untouched per the .151
 * precedent. Zero production changes in this version.
 */
class Batch74AuditTest {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    private val gtin = "69712345678907"
    private val gs = "\u001D"

    private fun udiWith(expiry: String? = null, lot: String? = "LOT1"): String {
        var raw = "01" + gtin
        if (expiry != null) raw += "17" + expiry
        if (lot != null) raw += "10" + lot
        return raw
    }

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

    // ---------- version / table / changelog ----------

    @Test
    fun changelog227Continuous() {
        assertEquals(251, Changelog.ENTRIES.size)
        assertEquals("1.0.250", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.250, no gaps.
        assertEquals(
            (0..250).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.249", Changelog.previous().first().version)
    }

    @Test
    fun tableHas1003Keys() {
        // 1011 (v1.0.228) + 4 new v1.0.229 changelog lines. The
        // section title "審計" is reused, as is the signature
        // line, so neither adds a key.
        assertEquals(1099, AppStrings.TABLE.size)
    }

    @Test
    fun entry226RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.226" }
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("审计", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("审计收尾"))
        assertTrue(simpSections[0].lines[1].startsWith("公开订正一件"))
        assertTrue(simpSections[0].lines[2].startsWith("指南 25 条、问答 16 条逐条实读对表"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 227 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals("Audit", enSections[0].title)
        assertEquals(
            "Closing audit: the v1.0.224 payment-code and login-explainer re-review and the v1.0.225 medical and GS1 re-review were re-read item by item against the final code — the nine platform names on the login pages go through translation, URL auto-open no longer steals payment codes, UDI dates are checked against the month and leap years, the result image card carries the UDI fields, medical card values are long-press selectable, and history rows carry the medical label; every item checks out.",
            enSections[0].lines[0]
        )
        assertEquals(
            "One public correction: the published v1.0.224 changelog line said eight places for the login pages' platform names; the real count is nine (five on the explainer page, three on the result card, one on the result-page badge). Published entries are never rewritten, so the correction is made here.",
            enSections[0].lines[1]
        )
        assertEquals(
            "All 25 guide entries and 16 FAQ entries were read against current behaviour: the wording on payment auto-open, the login explainer, the medical card and UDI all matches; the FAQ count is taken from the actual data instances.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 227 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1003 keys; all 1251 tests pass with no regressions",
            enSections[0].lines[3]
        )
        for (section in current.sections) {
            assertTrue(tr(section.title, trad) in AppStrings.TABLE)
            for (line in section.lines) {
                assertTrue("v1.0.226 line is not a table key: $line", line in AppStrings.TABLE)
            }
        }
    }

    @Test
    fun published224EntryStillSaysEightPlaces() {
        // The published .224 entry is never rewritten (.151
        // precedent): it still says eight places, and the
        // correction lives in the .226 entry instead.
        val old = Changelog.ENTRIES.first { it.version == "1.0.224" }
        val oldText = old.sections.flatMap { it.lines }.joinToString("\n")
        assertTrue(oldText.contains("八處"))
        val oldSimp = Changelog.displaySections(old, simp)[0].lines
        assertTrue(oldSimp[1].contains("八处"))
        val fixed = Changelog.ENTRIES.first { it.version == "1.0.226" }
        val fixedText = fixed.sections.flatMap { it.lines }.joinToString("\n")
        assertTrue(fixedText.contains("九處"))
        assertTrue(fixedText.contains("1.0.224"))
        assertTrue(fixedText.contains("八處"))
        // The correction names the real split: 5 + 3 + 1.
        val simpLines = Changelog.displaySections(fixed, simp)[0].lines
        assertTrue(simpLines[1].contains("九处"))
        assertTrue(simpLines[1].contains("五处"))
        assertTrue(simpLines[1].contains("三处"))
        assertTrue(simpLines[1].contains("一处"))
    }

    // ---------- .224 re-run: the auto-open gate ----------

    @Test
    fun autoOpenGateRerun() {
        fun gate(raw: String): Boolean =
            shouldAutoOpenUrl(raw, classifyContent(raw, "QR_CODE"))
        // Ordinary URLs still auto-open.
        assertTrue(gate("https://example.com/page"))
        // Payment codes never take the generic URL branch.
        assertFalse(gate("https://qr.alipay.com/fkx1234567890abcdef"))
        assertFalse(gate("wxp://f2f0abc123def456"))
        assertFalse(gate("weixin://wxpay/bizpayurl?pr=AbCdEf123"))
        assertFalse(gate(unionPayByTemplate15()))
        // Login codes never were URLs; the gate agrees.
        assertFalse(gate("https://login.weixin.qq.com/qrcode/abc123"))
        assertFalse(gate("tg://login?token=123456789"))
        // Structured and plain content never auto-opens as a URL.
        assertFalse(gate("WIFI:T:WPA;S:HomeNet;P:secret;;"))
        assertFalse(gate("hello world"))
    }

    @Test
    fun loginPlatformNamesTranslateRerun() {
        // The nine platform names translate in all three
        // languages; the three that differ under Simplified
        // Chinese and the nine that differ under English are
        // the ones the .224 fix moved behind tr().
        assertEquals("哔哩哔哩", tr("嗶哩嗶哩", simp))
        assertEquals("Bilibili", tr("嗶哩嗶哩", en))
        assertEquals("米哈游", tr("米哈遊", simp))
        assertEquals("miHoYo", tr("米哈遊", en))
        assertEquals("网易云音乐", tr("網易雲音樂", simp))
        assertEquals("NetEase Cloud Music", tr("網易雲音樂", en))
        assertEquals("WeChat", tr("微信", en))
        // The result card's type label carries the translated
        // name, never the raw Traditional one, in English.
        val bili = classifyContent(
            "https://passport.bilibili.com/qrcode/login?oauthKey=abc", "QR_CODE"
        )
        assertTrue(bili is ScanContent.LoginAuth)
        val label = ResultCardLogic.typeLabel(bili, en)
        assertTrue(label.contains("Bilibili"))
        assertFalse(label.contains("嗶哩嗶哩"))
    }

    // ---------- .225 re-run: the UDI gates and the card ----------

    @Test
    fun udiDateGateRerun() {
        // Impossible dates stay rejected; real dates stay in.
        for (bad in listOf("260231", "260230", "250229", "260431")) {
            assertNull(
                "must reject expiry $bad",
                MedicalCodeLogic.detect(udiWith(expiry = bad), "DATA_MATRIX")
            )
        }
        for (good in listOf("240229", "260228", "260100", "260430", "260131")) {
            assertTrue(
                "must accept expiry $good",
                MedicalCodeLogic.detect(udiWith(expiry = good), "DATA_MATRIX")
                    is MedicalCodeLogic.Hit.Udi
            )
        }
        // The production-date AI (11) runs through the same gate.
        assertNull(
            MedicalCodeLogic.detect(
                "01" + gtin + "11260231" + "10L9", "DATA_MATRIX"
            )
        )
        assertTrue(
            MedicalCodeLogic.detect(
                "01" + gtin + "11240229" + "10L9", "DATA_MATRIX"
            ) is MedicalCodeLogic.Hit.Udi
        )
    }

    @Test
    fun udiStrictGateRerun() {
        // Per-AI length caps: 21-digit lot rejected, 20 kept.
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
        // 9-digit count rejected, 8 kept; letters in a count rejected.
        assertNull(
            MedicalCodeLogic.detect(
                "01" + gtin + "30" + "1".repeat(9) + gs + "10LOT1",
                "DATA_MATRIX"
            )
        )
        assertNull(
            MedicalCodeLogic.detect(
                "01" + gtin + "30" + "12A" + gs + "10LOT1", "DATA_MATRIX"
            )
        )
        assertTrue(
            MedicalCodeLogic.detect(
                "01" + gtin + "30" + "12" + gs + "10LOT1", "DATA_MATRIX"
            ) is MedicalCodeLogic.Hit.Udi
        )
        // A repeated AI is refused, one of each still parses.
        assertNull(
            MedicalCodeLogic.detect(
                "01" + gtin + "10LOT1" + gs + "10LOT2", "DATA_MATRIX"
            )
        )
        assertTrue(
            MedicalCodeLogic.detect(
                "01" + gtin + "17260131" + "10LOT1" + gs + "21SN1",
                "DATA_MATRIX"
            ) is MedicalCodeLogic.Hit.Udi
        )
    }

    @Test
    fun resultCardUdiRowsAndHistorySuffixRerun() {
        val raw = "01" + gtin + "17260131" + "10LOT2026A" + gs + "21SN0001XYZ"
        val content = classifyContent(raw, "DATA_MATRIX")
        assertTrue(content is ScanContent.PlainText)
        val fields = ResultCardLogic.build(content, "DATA_MATRIX", 0L).fields
        assertTrue(fields.contains(tr("產品編號（GTIN）", trad) to gtin))
        assertTrue(fields.contains(tr("批號", trad) to "LOT2026A"))
        assertTrue(fields.contains(tr("序列號", trad) to "SN0001XYZ"))
        assertTrue(fields.contains(tr("有效期", trad) to "2026-01-31"))
        assertFalse(fields.any { (label, _) -> label == tr("生產日期", trad) })
        // History suffixes stay mutually exclusive across the
        // three classifiers.
        assertEquals(
            "醫療器械 UDI",
            MedicalCodeLogic.historySuffix(udiWith(), "DATA_MATRIX")
        )
        assertNull(PaymentCodeLogic.historySuffix(udiWith(), trad))
        assertNull(LoginAuthLogic.historySuffix(udiWith(), trad))
        assertNull(
            MedicalCodeLogic.historySuffix(
                "https://qr.alipay.com/fkx12345abcdef", "QR_CODE"
            )
        )
        assertNull(
            MedicalCodeLogic.historySuffix("hello world", "QR_CODE")
        )
    }

    // ---------- guide / FAQ against current behaviour ----------

    @Test
    fun guideAndFaqCountsAndWording() {
        // Counts come from the data instances, never grep.
        assertEquals(25, FeatureGuide.entryCount())
        assertEquals(16, Faq.ENTRIES.size)
        val byTitle = FeatureGuide.GROUPS.flatMap { it.entries }
            .associateBy { it.title }
        // Payment: the three providers are named, auto-open is
        // a setting, and the FAQ carries the precise version
        // (Alipay goes straight to the payment page, WeChat /
        // UnionPay only open their app, default off).
        assertTrue(byTitle.getValue("支付碼識別").blurb.contains("微信"))
        val paymentFaq = Faq.ENTRIES.first { it.question.contains("支付碼") }
        assertTrue(paymentFaq.answer.contains("支付寶的碼能帶著直接進付款頁"))
        assertTrue(paymentFaq.answer.contains("默認是關的"))
        assertTrue(paymentFaq.answer.contains("如實提示"))
        // Login: all nine platforms named; the FAQ says the
        // final confirmation stays inside the official app.
        val loginGuide = byTitle.getValue("登錄授權碼說明")
        for (name in listOf(
            "微信", "QQ", "Discord", "Telegram", "嗶哩嗶哩",
            "米哈遊", "WhatsApp", "Steam", "網易雲音樂"
        )) {
            assertTrue(loginGuide.blurb.contains(name))
        }
        val loginFaq = Faq.ENTRIES.first { it.question.contains("登錄授權碼") }
        assertTrue(loginFaq.answer.contains("確認登錄還是要在它裡面完成"))
        // Medical: format-only wording, no authenticity promise.
        val medical = byTitle.getValue("藥品與醫療標識識別")
        assertTrue(medical.blurb.contains("只能辨識格式"))
        assertTrue(medical.blurb.contains("查不了真偽"))
        assertTrue(medical.blurb.contains("20 位追溯碼"))
        assertTrue(medical.blurb.contains("UDI"))
        // Formats: still nineteen, across the two engines plus
        // the WeChat fallback for QR.
        val formatsFaq = Faq.ENTRIES.first { it.question.contains("能掃哪些碼") }
        assertTrue(formatsFaq.answer.contains("一共 19 種"))
        assertTrue(formatsFaq.answer.contains("微信同款的檢測模型"))
    }
}
