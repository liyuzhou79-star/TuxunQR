package com.tuxunqr.android

import com.tuxunqr.android.qr.SecretEnvelope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The encrypted-envelope core (v1.0.107): round trips, wrong
 * passwords, tamper evidence, and the length formula the create
 * page's capacity estimate relies on.
 */
class SecretEnvelopeTest {

    @Test
    fun roundTrip() {
        val envelope = SecretEnvelope.encrypt("秘密筆記 hello 123", "p@ss 口令")
        assertTrue(SecretEnvelope.isEnvelope(envelope))
        assertEquals(
            "秘密筆記 hello 123",
            SecretEnvelope.decrypt(envelope, "p@ss 口令")
        )
    }

    @Test
    fun sameTextEncryptsDifferentlyEachTime() {
        val a = SecretEnvelope.encrypt("same", "pw")
        val b = SecretEnvelope.encrypt("same", "pw")
        assertFalse(a == b)
        assertEquals("same", SecretEnvelope.decrypt(a, "pw"))
        assertEquals("same", SecretEnvelope.decrypt(b, "pw"))
    }

    @Test
    fun wrongPasswordAndTamperingBothFail() {
        val envelope = SecretEnvelope.encrypt("payload", "right")
        assertNull(SecretEnvelope.decrypt(envelope, "wrong"))
        assertNull(SecretEnvelope.decrypt(envelope, ""))
        // Flip one character in the middle of the payload.
        val mid = envelope.length / 2
        val flipped = envelope.substring(0, mid) +
            (if (envelope[mid] == 'A') 'B' else 'A') +
            envelope.substring(mid + 1)
        assertNull(SecretEnvelope.decrypt(flipped, "right"))
        // Truncation and garbage are not envelopes at all.
        assertNull(SecretEnvelope.decrypt(envelope.dropLast(3), "right"))
        assertNull(SecretEnvelope.decrypt("TXE1:!!!", "right"))
        assertNull(SecretEnvelope.decrypt("plain text", "right"))
        assertFalse(SecretEnvelope.isEnvelope("plain text"))
    }

    @Test
    fun emptyPlaintextRoundTrips() {
        val envelope = SecretEnvelope.encrypt("", "pw")
        assertEquals("", SecretEnvelope.decrypt(envelope, "pw"))
    }

    @Test
    fun envelopeLengthFormulaMatchesReality() {
        for (text in listOf("", "a", "hello world", "中文測試一二三", "x".repeat(300))) {
            val envelope = SecretEnvelope.encrypt(text, "pw")
            assertEquals(
                "length for <$text>",
                envelope.length,
                SecretEnvelope.envelopeLength(
                    text.toByteArray(Charsets.UTF_8).size
                )
            )
        }
    }
}
