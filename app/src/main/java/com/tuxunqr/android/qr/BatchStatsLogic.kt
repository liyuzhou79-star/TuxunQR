package com.tuxunqr.android.qr

/**
 * Per-format counts for a continuous-scan batch, shown as one small
 * line ("QR 碼×3 · EAN-13×2"). Pure logic: input is the batch's raw
 * format names in scan order, output is ordered counts plus the
 * ready-made summary text. Most frequent first; ties keep the order
 * in which the format first appeared in the batch.
 */
object BatchStatsLogic {

    fun counts(
        formats: List<String>,
        language: String = com.tuxunqr.android.data.LanguageLogic.TRADITIONAL
    ): List<Pair<String, Int>> {
        val tally = LinkedHashMap<String, Int>()
        for (format in formats) {
            tally[format] = (tally[format] ?: 0) + 1
        }
        // sortedByDescending is stable, so equal counts keep their
        // first-appearance order from the LinkedHashMap.
        return tally.entries
            .sortedByDescending { it.value }
            .map { FormatNames.displayName(it.key, language) to it.value }
    }

    /** One-line summary, or "" for an empty batch (UI renders nothing). */
    fun summaryText(
        formats: List<String>,
        language: String = com.tuxunqr.android.data.LanguageLogic.TRADITIONAL
    ): String =
        counts(formats, language).joinToString(" · ") { (name, count) -> "$name×$count" }
}
