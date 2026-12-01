package com.tuxunqr.android

import com.tuxunqr.android.qr.ResultCardLogic
import com.tuxunqr.android.qr.ScanContent
import com.tuxunqr.android.qr.SecretEnvelope
import com.tuxunqr.android.qr.ShareTextLogic
import com.tuxunqr.android.qr.classifyContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.122 plaintext-exit audit, pinned: while a payload is still
 * an envelope, every pure-logic exit (result card, share text,
 * type label, the auto-copy gate predicate) only ever sees the
 * ciphertext — the plaintext exists solely after an explicit
 * unlock on the result page, and history/backup store the
 * envelope text they were handed at decode time.
 */
class PlaintextExitAuditTest {

    private val secret = "絕密內容-plain-12345"
    private val envelope = SecretEnvelope.encrypt(secret, "pw-123456")

    @Test
    fun envelopeClassifiesAsEncryptedNeverAsItsPlaintext() {
        val content = classifyContent(envelope, "QR_CODE")
        assertTrue(content is ScanContent.Encrypted)
        assertEquals("加密內容", ResultCardLogic.typeLabel(content))
    }

    @Test
    fun resultCardShowsLockStateAndEnvelopeOnly() {
        val model = ResultCardLogic.build(
            ScanContent.Encrypted(envelope), "QR_CODE", 0L
        )
        assertTrue(
            model.fields.any {
                it.first == "狀態" && it.second.contains("已加密")
            }
        )
        val everything = model.badge + model.fields.toString() +
            (model.body ?: "") + (model.rawText ?: "")
        assertFalse("card must not contain plaintext", everything.contains(secret))
        assertTrue("card raw is the envelope", (model.rawText ?: "").startsWith("TXE1:"))
    }

    @Test
    fun shareTextCarriesNoPlaintext() {
        val text = ShareTextLogic.textFor(ScanContent.Encrypted(envelope))
        assertFalse(text.contains(secret))
        assertTrue(text.contains("加密內容"))
    }

    @Test
    fun autoCopyGatePredicateClaimsEnvelopes() {
        // The ScanScreen auto-copy gate skips exactly what this
        // predicate claims (v1.0.107); the unlock happens later,
        // on the result page, and never re-enters that gate — so
        // decrypted plaintext can never be auto-copied.
        assertTrue(SecretEnvelope.isEnvelope(envelope))
        assertFalse(SecretEnvelope.isEnvelope(secret))
    }
}
