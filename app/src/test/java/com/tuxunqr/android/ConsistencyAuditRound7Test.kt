package com.tuxunqr.android

import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.qr.LoginAuthLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.142 consistency audit, round 7: the guide and FAQ faces
 * checked against the feature set they describe, and the house
 * copy rules pinned over both data faces.
 *
 * The sweep behind this test (script over every user-visible
 * string literal in the main source, published Changelog
 * entries excluded per the v1.0.73 rule) found: no 里 standing
 * in for 裡 (the only 里 in the tree are 斯里蘭卡 / 毛里求斯
 * place names in the GS1 table and the 公里 unit), no
 * half-width punctuation touching Chinese text except the CSV
 * header internals (a file format, half-width by design), and
 * no change-narrative in settings descriptions — the seven
 * narrative-shaped hits are all ordinary functional wording
 * (the plaintext warning, the decode error-correction counts,
 * and the two deliberate old-file guidance lines for squashed
 * noise images). What this test pins is the cross-face part:
 * names and numbers that must stay in step as the tables grow.
 */
class ConsistencyAuditRound7Test {

    private val loginSamples = listOf(
        "https://login.weixin.qq.com/l/AbCdEf123",
        "https://txz.qq.com/p?k=AbCdEf%3D&f=7136",
        "https://discord.com/ra/9f8e7d6c5b",
        "tg://login?token=<redacted>",
        "https://passport.bilibili.com/x/passport-login/web/qrcode/generate",
        "https://user.mihoyo.com/qr_code_in_game.html?app_id=12&ticket=xyz",
        "https://wa.me/settings/linked_devices#aaaa,bbbb,cccc,dddd",
        "https://s.team/q/1/1711614348354244891",
        "https://music.163.com/login?codekey=abc123xyz"
    )

    private fun guideEntry(title: String) =
        FeatureGuide.GROUPS.flatMap { it.entries }.single { it.title == title }

    private fun faqAnswer(questionPart: String) =
        Faq.ENTRIES.single { it.question.contains(questionPart) }.answer

    // ---- Guide platform list vs the detection table -----------

    @Test
    fun guideLoginListNamesEveryDetectedPlatform() {
        val platforms = loginSamples.map { LoginAuthLogic.detect(it) }
        assertTrue(platforms.all { it != null })
        assertEquals(9, platforms.toSet().size)
        val blurb = guideEntry("登錄授權碼說明").blurb
        for (platform in platforms) {
            assertTrue(
                "guide login entry must name $platform",
                blurb.contains(platform!!)
            )
        }
    }

    // ---- Payment wording: guide and FAQ tell the same story ---

    @Test
    fun paymentWordingAgreesAcrossGuideAndFaq() {
        val guide = guideEntry("支付碼識別").blurb
        for (name in listOf("微信", "支付寶", "雲閃付")) {
            assertTrue("guide payment entry must name $name", guide.contains(name))
        }
        val faq = faqAnswer("支付碼")
        // Alipay rides along to the payment page; WeChat and
        // UnionPay only get their app opened. Both faces must
        // keep saying exactly that (v1.0.104口径).
        assertTrue(faq.contains("支付寶的碼能帶著直接進付款頁"))
        assertTrue(faq.contains("微信和雲閃付沒有開放這種直達"))
        // The auto-open switch is off by default, in both faces.
        assertTrue(faq.contains("默認是關的"))
        assertTrue(guide.contains("想掃到自動打開，去設置裡開"))
    }

    // ---- Noise rescue boundaries: FAQ vs the format doc -------

    @Test
    fun faqNoiseBoundariesMatchTheMeasuredOnes() {
        val faq = faqAnswer("噪點碼是什麼")
        // Camera rescue boundary (v1.0.137, format doc: 4:1
        // passes, 4.5:1 does not) — the FAQ states it as
        // 「四倍以內」 and must not promise more.
        assertTrue(faq.contains("壓到四倍以內"))
        assertFalse(faq.contains("五倍"))
        // Import rescue exists and is automatic (v1.0.129); the
        // measured 16:1 figure lives in the format doc, the FAQ
        // promises the behaviour, not a bigger number.
        assertTrue(faq.contains("導入時會自動拉正救回"))
        // The standing honesty lines stay: no-password is
        // camouflage only, inverted noise codes do not read.
        assertTrue(faq.contains("不帶密碼的只有偽裝"))
        assertTrue(faq.contains("反色碼讀不了"))
    }

    // ---- Copy rules over both data faces -----------------------

    @Test
    fun guideAndFaqFollowCopyRules() {
        val texts = mutableListOf<String>()
        for (entry in Faq.ENTRIES) {
            texts += entry.question
            texts += entry.answer
        }
        for (group in FeatureGuide.GROUPS) {
            texts += group.title
            for (entry in group.entries) {
                texts += entry.title
                texts += entry.blurb
            }
        }
        assertTrue(texts.size > 50)
        val halfWidthTouchingCjk = Regex("[\\u4e00-\\u9fff][,.;:!?]|[,;:!?][\\u4e00-\\u9fff]")
        for (text in texts) {
            assertFalse("里 in: $text", text.contains("里"))
            assertFalse("着 in: $text", text.contains("着"))
            assertFalse(
                "half-width punctuation in: $text",
                halfWidthTouchingCjk.containsMatchIn(text)
            )
        }
    }
}
