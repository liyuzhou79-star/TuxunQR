package com.tuxunqr.android

import com.tuxunqr.android.data.HistoryCopyLogic
import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.qr.FormatNames
import com.tuxunqr.android.qr.SecretEnvelope
import com.tuxunqr.android.qr.ShareTextLogic
import com.tuxunqr.android.qr.classifyContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.161 result-action audit, round 2 (the first round was
 * v1.0.56, before payment codes, envelopes, login explainers
 * and noise codes landed). Pins the three gaps that round
 * found:
 *
 * 1. FormatNames had no NOISE row, so noise-code entries
 *    showed the raw string "NOISE" on every display surface.
 * 2. The history menu's Copy item still copied the raw machine
 *    payload while its own Share item (and both other copy
 *    surfaces since v1.0.94) use the human share text —
 *    HistoryCopyLogic is now the one decision.
 * 3. (UI wiring, not covered here) the login explainer now
 *    receives the backing entry's note/pinned like the result
 *    page does.
 */
class ResultActionRound2Test {

    private fun entry(
        content: String,
        format: String?,
        note: String = ""
    ) = HistoryEntry(
        id = 1L,
        kind = HistoryEntry.KIND_SCAN,
        content = content,
        format = format,
        timestamp = 1000L,
        note = note
    )

    @Test
    fun noiseFormatHasAChineseDisplayName() {
        assertEquals("噪點碼", FormatNames.displayName("NOISE"))
        // The 13 engine formats keep their pinned names.
        assertEquals("QR 碼", FormatNames.displayName("QR_CODE"))
        assertEquals("Data Matrix", FormatNames.displayName("DATA_MATRIX"))
        assertEquals("Codabar", FormatNames.displayName("CODABAR"))
    }

    @Test
    fun historyCopyMatchesShareTextForStructuredEntries() {
        val samples = listOf(
            "WIFI:T:WPA;S:Home;P:secret;;" to "WIFI:",
            "BEGIN:VCARD\nVERSION:3.0\nFN:張三\nTEL:13800000000\nEND:VCARD"
                to "BEGIN:VCARD",
            "tel:13800000000" to "tel:",
            "mailto:a@example.com?subject=你好" to "mailto:",
            "smsto:10086:查詢" to "smsto:",
            "geo:31.23,121.47" to "geo:"
        )
        for ((raw, machineMarker) in samples) {
            val e = entry(raw, "QR_CODE", note = "備註一則")
            val copied = HistoryCopyLogic.textFor(e)
            val shared = ShareTextLogic.textFor(
                classifyContent(raw, "QR_CODE"), "QR_CODE", "備註一則"
            )
            assertEquals("copy must equal share for $raw", shared, copied)
            assertFalse(
                "history copy leaks $machineMarker",
                copied.contains(machineMarker)
            )
        }
    }

    @Test
    fun historyCopyPassesRawThroughForUrlTextAndLogin() {
        val url = "https://example.com/path?q=1"
        assertEquals(url, HistoryCopyLogic.textFor(entry(url, "QR_CODE")))
        val plain = "隨便一段文字"
        assertEquals(plain, HistoryCopyLogic.textFor(entry(plain, "QR_CODE")))
        val digits = "6901234567892"
        assertEquals(digits, HistoryCopyLogic.textFor(entry(digits, "EAN_13")))
        // Login tickets copy raw, exactly like the explainer
        // page's own copy button.
        val login = "https://login.weixin.qq.com/l/AbCdEf123"
        assertEquals(login, HistoryCopyLogic.textFor(entry(login, "QR_CODE")))
        // A noise code's plaintext payload is plain text: raw.
        assertEquals(
            "噪點裡的文字",
            HistoryCopyLogic.textFor(entry("噪點裡的文字", "NOISE"))
        )
    }

    @Test
    fun historyCopyOfAnEnvelopeIsTheCiphertextItself() {
        // The envelope is the one entry whose raw form is its
        // shareable form: copying it forwards the locked code
        // unchanged and can never leak the plaintext (the entry
        // only ever stores the envelope).
        val envelope = SecretEnvelope.encrypt("裡面的秘密", "pw1234")
        val copied = HistoryCopyLogic.textFor(entry(envelope, "QR_CODE"))
        assertEquals(envelope, copied)
        assertFalse(copied.contains("裡面的秘密"))
        assertTrue(SecretEnvelope.isEnvelope(copied))
    }
}
