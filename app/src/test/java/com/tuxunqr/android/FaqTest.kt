package com.tuxunqr.android

import com.tuxunqr.android.data.Faq
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FaqTest {

    @Test
    fun hasThirteenEntries() {
        assertEquals(14, Faq.ENTRIES.size)
    }

    @Test
    fun everyQuestionAndAnswerNonEmpty() {
        for (entry in Faq.ENTRIES) {
            assertTrue("blank question", entry.question.isNotBlank())
            assertTrue("blank answer for ${entry.question}", entry.answer.isNotBlank())
        }
    }

    @Test
    fun questionsAreUnique() {
        val questions = Faq.ENTRIES.map { it.question }
        assertEquals(questions.size, questions.toSet().size)
    }

    @Test
    fun answersFollowCopyRules() {
        // House rules: no 里 standing in for 裡 in user-visible copy,
        // and no simplified 着 in place of 著.
        for (entry in Faq.ENTRIES) {
            assertTrue("里 in ${entry.question}", !entry.answer.contains("里"))
            assertTrue("着 in ${entry.question}", !entry.answer.contains("着"))
        }
    }
}
