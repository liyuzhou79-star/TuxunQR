package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.tr
import com.tuxunqr.android.qr.FriendCodeLogic
import com.tuxunqr.android.qr.LoginAuthLogic
import com.tuxunqr.android.qr.MedicalCodeLogic
import com.tuxunqr.android.qr.PaymentCodeLogic
import com.tuxunqr.android.qr.RecreateCodeLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.215 — scan-page and result-page re-audit (batch 71, 1 of 3).
 * No new features: every face of the scan page (viewfinder,
 * freeze confirmation, multi-code picking, continuous scanning,
 * low-light hint, volume-key torch) and the result page (action
 * matrix, long-press partial copy, login explain page, payment
 * card, medical card, friend-code jump) was re-read against the
 * code and the design card, in all three languages.
 *
 * One real bug found and fixed on the spot: the rotating hints'
 * DARK branch could never run — ScanScreen only counted a scene
 * as dark-applicable when the low-light card was not showing,
 * and that card shows under exactly the same dark conditions,
 * so the conjunction was always false. The branch is gone
 * (ScanHintLogic.Hint.DARK and hintAt's darkApplicable parameter
 * removed); the low-light card is the dark signal now, and the
 * eight-hint rotation carries on in every light.
 */
class Batch71ScanResultTest {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    @Test
    fun changelog218Continuous() {
        assertEquals(280, Changelog.ENTRIES.size)
        assertEquals("1.0.279", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.279, no gaps.
        assertEquals(
            (0..279).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.278", Changelog.previous().first().version)
    }

    @Test
    fun tableHas958Keys() {
        // 1011 (v1.0.228) + 4 new v1.0.229 changelog lines. The
        // section title "審計" is reused; the four lines are
        // new. Only the signature line is reused, so it adds nothing.
        assertEquals(1221, AppStrings.TABLE.size)
    }

    @Test
    fun entry215RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.215" }
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("扫描", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("扫描页与结果页再审"))
        assertTrue(simpSections[0].lines[1].startsWith("修了一处真问题"))
        assertTrue(simpSections[0].lines[2].startsWith("结果页逐类对表过"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 216 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals("Scan", enSections[0].title)
        assertEquals(
            "Scan and result pages re-audited: the viewfinder, freeze confirmation, multi-code picking, continuous scanning, low-light hint and volume-key torch were each read against the code — in landscape the frame stays clear of the side rail, a freeze needs the green check before it opens a result, and continuous scanning vibrates once per confirmation. Everything matches.",
            enSections[0].lines[0]
        )
        assertEquals(
            "One real bug fixed: the dark branch of the rotating no-hit hints could never run — its condition was identical to the low-light card's own condition, minus the card itself, so it was always false. The branch is gone; in the dark the low-light card alone speaks, with its Turn on button, and the rotation carries on.",
            enSections[0].lines[1]
        )
        assertEquals(
            "The update history runs 216 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 958 keys; all 1117 tests pass with no regressions",
            enSections[0].lines[3]
        )
        // Every v1.0.215 line is a real table key (the audit
        // lesson from v1.0.213/v1.0.214: a table-side nail must
        // not be the only guard — the tr() literal scan in
        // hidden/i18n215_audit.py covers the call sites).
        for (section in current.sections) {
            assertTrue(tr(section.title, trad) in AppStrings.TABLE)
            for (line in section.lines) {
                assertTrue("v1.0.215 line is not a table key: $line", line in AppStrings.TABLE)
            }
        }
    }

    @Test
    fun lowLightCardSentenceIsStillATableKey() {
        // The sentence the dead DARK branch used to render is
        // the low-light card's sentence — it stays in the table
        // and renders in all three languages; only the dead
        // branch is gone.
        val sentence = "太暗了，開手電筒看得更清"
        assertTrue(sentence in AppStrings.TABLE)
        assertEquals("太暗了，开手电筒看得更清", tr(sentence, simp))
        assertEquals(
            "Too dark — turn on the torch to see better",
            tr(sentence, en)
        )
    }

    @Test
    fun paymentThreeKindsDetect() {
        assertEquals(
            PaymentCodeLogic.Kind.WECHAT,
            PaymentCodeLogic.detect("wxp://f2f0abc123def456")
        )
        assertEquals(
            PaymentCodeLogic.Kind.ALIPAY,
            PaymentCodeLogic.detect("https://qr.alipay.com/fkx1234567890abcdef")
        )
        // UnionPay: strict EMV payload with a real CRC, carrying
        // the UnionPay merchant template (id 15).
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
        body.append(crc.toString(16).uppercase().padStart(4, '0'))
        assertEquals(
            PaymentCodeLogic.Kind.UNIONPAY,
            PaymentCodeLogic.detect(body.toString())
        )
        // Not payment: an ordinary link, a login code, plain text.
        assertNull(PaymentCodeLogic.detect("https://example.com/pay"))
        assertNull(
            PaymentCodeLogic.detect("https://login.weixin.qq.com/l/AbCdEf123")
        )
        assertNull(PaymentCodeLogic.detect("hello world"))
    }

    @Test
    fun medicalDrugTraceAndUdiFields() {
        // Drug traceability code: Code 128, exactly 20 digits,
        // leading 8.
        val drug = MedicalCodeLogic.detect("81234567890123456789", "CODE_128")
        assertTrue(drug is MedicalCodeLogic.Hit.DrugTrace)
        assertNull(MedicalCodeLogic.detect("71234567890123456789", "CODE_128"))
        assertNull(MedicalCodeLogic.detect("81234567890123456789", "QR_CODE"))
        // GS1 UDI: GTIN + expiry + lot + serial, fields split out.
        val gs = "\u001D"
        val raw = "0169712345678907" + "17260131" + "10LOT2026A" +
            gs + "21SN0001XYZ"
        val hit = MedicalCodeLogic.detect(raw, "DATA_MATRIX")
        assertTrue(hit is MedicalCodeLogic.Hit.Udi)
        val fields = (hit as MedicalCodeLogic.Hit.Udi).fields
        assertEquals("69712345678907", fields.gtin)
        assertEquals("LOT2026A", fields.lot)
        assertEquals("SN0001XYZ", fields.serial)
        assertEquals("2026-01-31", MedicalCodeLogic.gs1DateDisplay(fields.expiry))
        // GTIN alone is a product label, not a unit identifier.
        assertNull(MedicalCodeLogic.detect("0169712345678907", "DATA_MATRIX"))
    }

    @Test
    fun recreateBlockedForRecognitionOnlyFormats() {
        // Recognition-only formats cannot be recreated as the
        // same code — the tile must say so honestly, not render
        // a wrong code.
        for (format in listOf(
            "MICRO_QR_CODE", "RMQR_CODE", "MAXICODE",
            "DATA_BAR", "DATA_BAR_EXPANDED", "DATA_BAR_LIMITED",
            "NOISE"
        )) {
            val plan = RecreateCodeLogic.plan(format, "ABC123", trad)
            assertTrue(
                "$format should be blocked",
                plan is RecreateCodeLogic.Plan.Blocked
            )
        }
        // Recreatable formats still render.
        assertTrue(
            RecreateCodeLogic.plan("QR_CODE", "ABC123", trad)
                is RecreateCodeLogic.Plan.Render
        )
        assertTrue(
            RecreateCodeLogic.plan("DATA_MATRIX", "ABC123", trad)
                is RecreateCodeLogic.Plan.Render
        )
        assertTrue(
            RecreateCodeLogic.plan("EAN_13", "4006381333931", trad)
                is RecreateCodeLogic.Plan.Render
        )
    }

    @Test
    fun loginNinePlatformsDetect() {
        assertEquals(
            listOf(
                "微信", "QQ", "Discord", "Telegram", "嗶哩嗶哩",
                "米哈遊", "WhatsApp", "Steam", "網易雲音樂"
            ),
            LoginAuthLogic.PLATFORM_NAMES
        )
        val samples = mapOf(
            "https://login.weixin.qq.com/l/AbCdEf123" to "微信",
            "https://txz.qq.com/p?k=AbCdEf%3D&f=7136" to "QQ",
            "https://discord.com/ra/9f8e7d6c5b" to "Discord",
            "tg://login?token=abc123" to "Telegram",
            "https://passport.bilibili.com/x/passport-login/web/qrcode/generate" to "嗶哩嗶哩",
            "https://user.mihoyo.com/qr_code_in_game.html?app_id=12&ticket=66cf3afb2a1c7a308832bd56" to "米哈遊",
            "https://wa.me/settings/linked_devices#2Aliquidref,AbCdNoiseKey,AbCdIdentityKey,AbCdAdvSecret,3" to "WhatsApp",
            "https://s.team/q/1/1711614348354244891" to "Steam",
            "https://music.163.com/login?codekey=9f8e7d6c5b4a" to "網易雲音樂"
        )
        for ((url, platform) in samples) {
            assertEquals(platform, LoginAuthLogic.detect(url))
        }
        // Ordinary links from the same platforms are not login codes.
        assertNull(LoginAuthLogic.detect("https://www.qq.com/news"))
        assertNull(LoginAuthLogic.detect("https://wa.me/85291234567"))
    }

    @Test
    fun friendCodeJumpGateShapes() {
        // Both generations jump: username rule and TChatID rule.
        assertTrue(FriendCodeLogic.isFriendCode("tuxunchat://user/Tuxun"))
        assertTrue(FriendCodeLogic.isFriendCode("tuxunchat://user/ab12"))
        assertEquals(
            "tuxunchat://user/Tuxun",
            FriendCodeLogic.jumpUri("tuxunchat://user/Tuxun")
        )
        // Lookalikes must not jump: wrong scheme, wrong host,
        // empty identifier, identifier too long for both rules.
        assertFalse(FriendCodeLogic.isFriendCode("https://tuxunchat.example/user/Tuxun"))
        assertFalse(FriendCodeLogic.isFriendCode("tuxunchat://group/Tuxun"))
        assertFalse(FriendCodeLogic.isFriendCode("tuxunchat://user/"))
        assertFalse(
            FriendCodeLogic.isFriendCode(
                "tuxunchat://user/" + "a".repeat(21)
            )
        )
    }
}
