package com.tuxunqr.android

import com.tuxunqr.android.qr.NoiseCode
import com.tuxunqr.android.qr.ScanContent
import com.tuxunqr.android.qr.SecretEnvelope
import com.tuxunqr.android.qr.classifyContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Batch-36 closing audit (v1.0.110): the three encrypted forms
 * end to end through the exact decode-side mapping the app uses,
 * plus the doc-vs-code pins — the published format documents
 * state numbers (grid capacities, KDF rounds, envelope overhead)
 * and this test fails if the code ever drifts from them.
 */
class EncryptedFormsAuditTest {

    @Test
    fun publishedNumbersMatchTheCode() {
        // docs/NOISE_CODE_FORMAT.md capacity table.
        assertEquals(
            listOf(46, 89, 143, 210, 289),
            NoiseCode.GRID_SIZES.map { NoiseCode.maxPayload(it) }
        )
        // docs/ENCRYPTED_FORMAT.md: 120k PBKDF2 rounds, and the
        // binary envelope overhead is 1 + 16 + 12 + 16 = 45.
        assertEquals(120_000, SecretEnvelope.ITERATIONS)
        assertEquals(45, SecretEnvelope.binaryLength(0))
        assertEquals(45 + 244, SecretEnvelope.binaryLength(244))
        // The largest grid therefore holds a 244-byte plaintext
        // in encrypted form — the number the create form quotes.
        assertEquals(
            244,
            NoiseCode.maxPayload(57) - SecretEnvelope.binaryLength(0)
        )
    }

    @Test
    fun formOnePlainQrEnvelopeEndToEnd() {
        val envelope = SecretEnvelope.encrypt("銀行卡密碼 1234", "pw-1")
        val classified = classifyContent(envelope, "QR_CODE")
        assertTrue(classified is ScanContent.Encrypted)
        assertEquals(
            "銀行卡密碼 1234",
            SecretEnvelope.decrypt(envelope, "pw-1")
        )
        assertNull(SecretEnvelope.decrypt(envelope, "pw-2"))
    }

    @Test
    fun formTwoEncryptedNoiseEndToEnd() {
        val envelopeBytes =
            SecretEnvelope.encryptToBytes("噪點裡的秘密", "pw-9")
        val grid = NoiseCode.encode(envelopeBytes, encrypted = true)
        assertNotNull(grid)
        val (px, side) = NoiseCode.renderToPixels(grid!!)
        val decoded = NoiseCode.decodeFromPixels(px, side, side)
        assertNotNull(decoded)
        // The decode-side mapping: payload -> envelope text ->
        // Encrypted classification -> password unlock.
        val classified = classifyContent(decoded!!.toText(), "NOISE")
        assertTrue(classified is ScanContent.Encrypted)
        assertEquals(
            "噪點裡的秘密",
            SecretEnvelope.decrypt(decoded.toText(), "pw-9")
        )
        assertNull(SecretEnvelope.decrypt(decoded.toText(), "pw-8"))
    }

    @Test
    fun formThreePlainNoiseEndToEnd() {
        val text = "https://example.com/plain-noise"
        val grid = NoiseCode.encode(
            text.toByteArray(Charsets.UTF_8), encrypted = false
        )
        assertNotNull(grid)
        val (px, side) = NoiseCode.renderToPixels(grid!!)
        val decoded = NoiseCode.decodeFromPixels(px, side, side)
        assertNotNull(decoded)
        assertEquals(false, decoded!!.encrypted)
        // Plain noise opens directly and reclassifies as its
        // content — here, a URL.
        val classified = classifyContent(decoded.toText(), "NOISE")
        assertTrue(classified is ScanContent.Url)
    }

    @Test
    fun reRenderingFromStoredTextIsStable() {
        // History stores the envelope text; CodeRender re-derives
        // the payload from it. The re-encoded code must decode
        // back to the same payload bytes.
        val envelope = SecretEnvelope.encrypt("重渲染", "pw")
        val (bytes, encrypted) =
            NoiseCode.payloadBytesFor(envelope)!!
        assertTrue(encrypted)
        val grid = NoiseCode.encode(bytes, true)!!
        val (px, side) = NoiseCode.renderToPixels(grid)
        val decoded = NoiseCode.decodeFromPixels(px, side, side)
        assertNotNull(decoded)
        assertTrue(bytes.contentEquals(decoded!!.payload))
        // A plain text re-renders as the plain form.
        val (rawBytes, rawEncrypted) =
            NoiseCode.payloadBytesFor("普通文字")!!
        assertEquals(false, rawEncrypted)
        assertEquals("普通文字", String(rawBytes, Charsets.UTF_8))
    }

    @Test
    fun heavyDamageIsRejectedNotMisread() {
        val grid = NoiseCode.encode(
            "damage audit".toByteArray(Charsets.UTF_8),
            encrypted = false
        )!!
        val n = grid.size
        val damaged = Array(n) { r -> grid[r].copyOf() }
        // Flip a quarter of all data modules — far beyond the
        // RS budget; the chain must say no, never guess.
        var seed = 99
        var flips = 0
        val target = n * (n - 1) / 4
        while (flips < target) {
            seed = seed * 1103515245 + 12345
            val r = 1 + ((seed ushr 16) % (n - 1))
            seed = seed * 1103515245 + 12345
            val c = (seed ushr 16) % n
            if (r == 1 && c < 4) continue
            damaged[r][c] = !damaged[r][c]
            flips++
        }
        val (px, side) = NoiseCode.renderToPixels(damaged)
        assertNull(NoiseCode.decodeFromPixels(px, side, side))
    }
}
