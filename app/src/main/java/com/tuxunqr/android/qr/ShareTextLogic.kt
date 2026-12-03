package com.tuxunqr.android.qr

import com.tuxunqr.android.data.LanguageLogic

/**
 * What the result page's Share button actually sends. Pure JVM.
 *
 * Plain text and URLs share their raw payload verbatim — the
 * receiver can open or use it directly. Structured results (WiFi,
 * contact, event, geo, …) used to share the raw machine payload
 * too (a `WIFI:S:…;;` string, a vCard, a VEVENT), which means
 * nothing to a person receiving it; they now share human-readable
 * lines assembled from the exact field rows the result card image
 * uses ([ResultCardLogic.build]), so the two can never drift
 * apart. Field values keep the card's length clamp.
 */
object ShareTextLogic {

    fun textFor(
        content: ScanContent,
        format: String? = null,
        entryNote: String = "",
        /** Render language (v1.0.203); Traditional when omitted. */
        language: String = com.tuxunqr.android.data.LanguageLogic.TRADITIONAL
    ): String = when (content) {
        is ScanContent.Url, is ScanContent.PlainText,
        is ScanContent.LoginAuth -> content.raw
        else -> humanText(content, format, entryNote, language)
    }

    private fun humanText(
        content: ScanContent,
        format: String?,
        entryNote: String,
        language: String
    ): String {
        val model = ResultCardLogic.build(content, format, 0L, entryNote, language)
        val lines = mutableListOf(ResultCardLogic.typeLabel(content, language))
        model.fields.forEach { (label, value) -> lines += "$label：$value" }
        model.body?.takeIf { it.isNotBlank() }?.let { lines += it }
        return lines.joinToString("\n")
    }
}
