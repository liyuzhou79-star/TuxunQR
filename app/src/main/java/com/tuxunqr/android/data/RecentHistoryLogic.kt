package com.tuxunqr.android.data

import com.tuxunqr.android.data.tr
import com.tuxunqr.android.qr.FormatNames

/**
 * The scan page's "most recent entry" strip: everything the strip
 * shows is assembled here, in one place, so the wording stays
 * identical wherever the summary is needed. Pure and testable —
 * the UI only formats the timestamp text and renders the result.
 */
object RecentHistoryLogic {

    /** Longest content preview kept before an ellipsis is added. */
    const val MAX_PREVIEW_CHARS = 48

    data class Summary(
        /** [HistoryEntry.KIND_SCAN] or [HistoryEntry.KIND_CREATE]. */
        val kind: String,
        /** Single-line content preview (newlines flattened). */
        val contentPreview: String,
        /** "掃描 · QR 碼 · 12-01 14:32" style meta line. */
        val metaLine: String
    )

    /** Flatten line breaks and cap the preview length. */
    fun contentPreview(content: String): String {
        val flat = content.replace(Regex("\\s+"), " ").trim()
        return if (flat.length > MAX_PREVIEW_CHARS) {
            flat.substring(0, MAX_PREVIEW_CHARS) + "…"
        } else {
            flat
        }
    }

    /**
     * Summary for the newest history entry, or null when there is
     * no history yet (the strip then renders nothing). [timeText]
     * is the already-formatted timestamp for the entry.
     */
    fun summaryFor(
        entry: HistoryEntry?,
        timeText: String,
        language: String = LanguageLogic.TRADITIONAL
    ): Summary? {
        if (entry == null) return null
        val kindLabel =
            if (entry.kind == HistoryEntry.KIND_CREATE) {
                tr("製作", language)
            } else {
                tr("掃描", language)
            }
        val parts = mutableListOf(kindLabel)
        if (!entry.format.isNullOrBlank()) {
            parts.add(FormatNames.displayName(entry.format, language))
        }
        if (timeText.isNotBlank()) parts.add(timeText)
        return Summary(
            kind = entry.kind,
            contentPreview = contentPreview(entry.content),
            metaLine = parts.joinToString(" · ")
        )
    }
}
