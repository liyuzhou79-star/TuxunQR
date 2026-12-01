package com.tuxunqr.android

import com.tuxunqr.android.qr.NoiseCode
import com.tuxunqr.android.qr.SecretEnvelope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/**
 * v1.0.123 security audit: the numbers published in
 * docs/ENCRYPTED_FORMAT.md and docs/NOISE_CODE_FORMAT.md are
 * pinned against the code, so the public format description can
 * never silently drift from what the app actually produces —
 * the format is public on purpose and its security rests on the
 * password alone, which only works if the description is exact.
 */
class CryptoFormatAuditTest {

    @Test
    fun envelopeNumbersMatchThePublishedDoc() {
        // PBKDF2-HMAC-SHA256, 120,000 rounds (doc: 迭代 120000 次).
        assertEquals(120_000, SecretEnvelope.ITERATIONS)
        // Fixed overhead 45 bytes = version 1 + salt 16 + nonce 12
        // + GCM tag 16 (doc: 信封固定佔 45 字節).
        assertEquals(45, SecretEnvelope.binaryLength(0))
        assertEquals(45 + 7, SecretEnvelope.binaryLength(7))
        // The text-length formula agrees with a real envelope, and
        // the binary layout starts with version byte 0x01.
        val envelope = SecretEnvelope.encrypt("abc", "pw-123456")
        assertEquals(SecretEnvelope.envelopeLength(3), envelope.length)
        val bytes = SecretEnvelope.textToBytes(envelope)!!
        assertEquals(45 + 3, bytes.size)
        assertEquals(0x01, bytes[0].toInt())
    }

    @Test
    fun noiseCapacitiesMatchThePublishedDoc() {
        assertEquals(
            listOf(25, 33, 41, 49, 57), NoiseCode.GRID_SIZES
        )
        assertEquals(
            listOf(46, 89, 143, 210, 289),
            NoiseCode.GRID_SIZES.map { NoiseCode.maxPayload(it) }
        )
    }

    @Test
    fun sameInputEncryptsDifferentlyEveryTime() {
        // Salt and nonce come from SecureRandom per encryption:
        // two envelopes for the same plaintext and password must
        // differ (no deterministic ciphertext), and both must
        // still decrypt.
        val a = SecretEnvelope.encrypt("same", "pw-123456")
        val b = SecretEnvelope.encrypt("same", "pw-123456")
        assertNotEquals(a, b)
        assertEquals("same", SecretEnvelope.decrypt(a, "pw-123456"))
        assertEquals("same", SecretEnvelope.decrypt(b, "pw-123456"))
    }
}
