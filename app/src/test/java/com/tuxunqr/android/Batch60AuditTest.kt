package com.tuxunqr.android

import com.tuxunqr.android.data.Faq
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.184: batch-60 closing audit — the display-adaptation
 * claims, checked against what the app actually does. The
 * font-scale fixes (v1.0.182) and the accessibility fixes
 * (v1.0.183) live in the UI layer, which this JVM loop does
 * not compile; what can be pinned here is the one place the
 * batch changed user-visible wording: the FAQ gained an
 * entry saying the app follows the system font size and
 * that TalkBack gets names and states. That entry must
 * exist, must be the newest, and must carry both claims —
 * if a future edit drops or waters it down, this fails
 * instead of the FAQ silently drifting from the behaviour
 * the batch verified by code reading (sp-based typography
 * with no fontScale override anywhere in the tree).
 */
class Batch60AuditTest {

    @Test
    fun faqCarriesTheDisplayAdaptationEntry() {
        val entry = Faq.ENTRIES.last()
        assertEquals(
            "字體大小和朗讀（TalkBack）跟得上系統設置嗎？",
            entry.question
        )
        // Claim one: the font size follows the system setting
        // and nothing is truncated or squeezed out.
        assertTrue(entry.answer.contains("系統的字體大小設置"))
        assertTrue(entry.answer.contains("不會把字截斷"))
        // Claim two: controls announce names and states.
        assertTrue(entry.answer.contains("都有朗讀名稱"))
        assertTrue(entry.answer.contains("狀態也會念出來"))
    }

    @Test
    fun faqCountMatchesTheBatchTotal() {
        // 14 entries through v1.0.181, plus the display entry
        // added by this batch's closing audit.
        assertEquals(15, Faq.ENTRIES.size)
    }
}
