package com.tuxunqr.android.data

import com.tuxunqr.android.qr.ScanContent
import com.tuxunqr.android.qr.ShareTextLogic
import com.tuxunqr.android.qr.classifyContent

/**
 * What a history row's 「複製內容」 actually copies (v1.0.161).
 *
 * The result page's Copy-all and the QrView Copy-all switched to
 * the human-readable share text in v1.0.94 (ShareTextLogic), and
 * the history menu's own Share item uses it too — but the menu's
 * Copy item kept copying the raw machine payload, so the same
 * entry copied as a `WIFI:…;;` string from history and as
 * readable lines from the result page. One pure decision here,
 * used by every history list section:
 *
 * - Structured entries copy exactly what Share sends
 *   ([ShareTextLogic.textFor] over the classified entry) — never
 *   the machine payload.
 * - URL / plain text / login-authorisation entries pass their
 *   raw payload through, as ShareTextLogic already does.
 * - Encrypted envelopes are the one deliberate exception: the
 *   ciphertext IS this kind of code's public form (any scanner
 *   sees it, the result card image carries it too), and the
 *   history menu is the only place a received envelope can be
 *   passed on unchanged — the result page gates it behind the
 *   password. Copying the ciphertext never leaks plaintext: an
 *   entry's stored content is the envelope itself, never an
 *   unlocked result.
 */
object HistoryCopyLogic {

    fun textFor(
        entry: HistoryEntry,
        language: String = LanguageLogic.TRADITIONAL
    ): String {
        val content = classifyContent(entry.content, entry.format)
        return if (content is ScanContent.Encrypted) {
            entry.content
        } else {
            ShareTextLogic.textFor(content, entry.format, entry.note, language)
        }
    }

    /** Same sensitivity call as [ClipboardLogic.isSensitive], over a stored row. */
    fun isSensitive(entry: HistoryEntry): Boolean =
        com.tuxunqr.android.qr.ClipboardLogic
            .isSensitive(classifyContent(entry.content, entry.format))
}
