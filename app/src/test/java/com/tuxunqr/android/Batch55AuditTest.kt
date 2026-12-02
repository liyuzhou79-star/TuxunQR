package com.tuxunqr.android

import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Batch-55 closing audit pins (v1.0.169): the in-app words
 * about recognition must match the measured three-engine
 * reality — three engines exist, the third is QR-only and
 * local, and nothing anywhere claims a recognition boost the
 * corpus did not measure (the synthetic-corpus union gain of
 * the WeChat fallback was 0; its case rests on real-device
 * hard codes, so the copy states structure, not strength).
 */
class Batch55AuditTest {

    private val formatAnswer: String =
        Faq.ENTRIES.first { it.question == "能掃哪些碼？" }.answer

    @Test
    fun faqNamesAllThreeEnginesInOrder() {
        val cpp = formatAnswer.indexOf("zxing-cpp")
        val second = formatAnswer.indexOf("第二個引擎")
        val wechat = formatAnswer.indexOf("微信同款")
        assertTrue("cpp named", cpp >= 0)
        assertTrue("second engine named", second > cpp)
        assertTrue("wechat fallback named", wechat > second)
        assertTrue(
            "fallback stated as local",
            formatAnswer.contains("在本機兜底")
        )
    }

    @Test
    fun faqKeepsTheFormatFacts() {
        // 19 since v1.0.173 (the GS1 DataBar trio joined; it
        // was 16 in v1.0.170 with Micro QR / rMQR / MaxiCode);
        // the count itself stays pinned so the list and the
        // number can never drift apart unnoticed.
        assertTrue(formatAnswer.contains("19 種"))
        assertTrue(formatAnswer.contains("Micro QR"))
        assertTrue(formatAnswer.contains("rMQR"))
        assertTrue(formatAnswer.contains("MaxiCode"))
        // GS1 DataBar is named in the supported enumeration
        // now, and must NOT appear in the unsupported sentence.
        assertTrue(formatAnswer.contains("GS1 DataBar"))
        assertFalse(formatAnswer.contains("GS1 DataBar 不在"))
        // The two remaining unsupported symbologies stay named
        // as unsupported.
        assertTrue(formatAnswer.contains("漢信碼"))
        assertTrue(formatAnswer.contains("微信小程序碼"))
        assertTrue(formatAnswer.contains("掃不出來"))
    }

    @Test
    fun guideScanEntryDoesNotCreditTheWeChatModel() {
        val scan = FeatureGuide.GROUPS.first { it.title == "掃描" }
        val live = scan.entries.first { it.title == "相機實時掃描" }
        assertFalse(live.blurb.contains("微信"))
        assertFalse(live.blurb.contains("模型"))
    }

    @Test
    fun noFaqAnswerBoastsAnUnmeasuredBoost() {
        // The measured synthetic-corpus union gain was zero,
        // so no answer may claim the new model recognises
        // codes the others cannot as a matter of fact.
        for (entry in Faq.ENTRIES) {
            assertFalse(
                "boost claim in ${entry.question}",
                entry.answer.contains("微信同款的檢測模型更能認") ||
                    entry.answer.contains("模型兜底，認得出更多")
            )
        }
    }
}
