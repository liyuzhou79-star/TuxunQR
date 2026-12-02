package com.tuxunqr.android

import com.tuxunqr.android.qr.FriendCodeLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.171: the friend-code gate mirrors TuxunChat's own
 * QrContent.parseIdentifier (username rule OR TChatID rule).
 * Both generations of code must jump; every lookalike must not.
 */
class FriendCodeLogicTest {

    @Test
    fun usernameGenerationCodesParse() {
        assertEquals(
            "Tuxun",
            FriendCodeLogic.parseIdentifier("tuxunchat://user/Tuxun")
        )
        assertEquals(
            "user_name9",
            FriendCodeLogic.parseIdentifier("tuxunchat://user/user_name9")
        )
        // 17–20 alphanumerics pass through the username rule.
        assertEquals(
            "a".repeat(20),
            FriendCodeLogic.parseIdentifier(
                "tuxunchat://user/" + "a".repeat(20)
            )
        )
    }

    @Test
    fun tchatIdGenerationCodesParse() {
        // TChatIDs run 1–16 alphanumerics; even a 1-char ID is a
        // real code (TuxunChat's parser accepts it too).
        assertEquals(
            "Z", FriendCodeLogic.parseIdentifier("tuxunchat://user/Z")
        )
        assertEquals(
            "ab12",
            FriendCodeLogic.parseIdentifier("tuxunchat://user/ab12")
        )
        assertEquals(
            "_0001-like ids are usernames, not TChatIDs",
            "_0001",
            FriendCodeLogic.parseIdentifier("tuxunchat://user/_0001")
        )
    }

    @Test
    fun surroundingWhitespaceIsTrimmedLikeTheirs() {
        assertTrue(
            FriendCodeLogic.isFriendCode("  tuxunchat://user/Tuxun \n")
        )
        assertEquals(
            "tuxunchat://user/Tuxun",
            FriendCodeLogic.jumpUri("  tuxunchat://user/Tuxun \n")
        )
    }

    @Test
    fun lookalikesNeverParse() {
        val negatives = listOf(
            "tuxunchat://user/",
            "tuxunchat://user/   ",
            "tuxunchat://user/a b",
            "tuxunchat://user/ab/cd",
            "tuxunchat://user/ab-cd",
            "tuxunchat://user/a_",
            "tuxunchat://user/" + "a".repeat(21),
            "tuxunchat://group/Tuxun",
            "tuxunchat://user",
            "TUXUNCHAT://user/Tuxun",
            "https://tuxunchat.example/user/Tuxun",
            "http://user/Tuxun",
            "tuxunchat://user/Tuxun!",
            "tuxunchat://user/Tuxun#frag",
            "mailto:tuxunchat://user/Tuxun",
            "Tuxun",
            ""
        )
        for (n in negatives) {
            assertNull("should not parse: <$n>", FriendCodeLogic.parseIdentifier(n))
            assertFalse(FriendCodeLogic.isFriendCode(n))
        }
    }
}
