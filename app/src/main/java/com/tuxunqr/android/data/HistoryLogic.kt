package com.tuxunqr.android.data

/**
 * History list logic: headline stats, the format dimension and the
 * combined filter. Pure JVM so the numbers the page shows are
 * unit-testable; the screen only renders what this returns.
 */
object HistoryLogic {

    /** First-dimension filter, mirroring the history filter chips. */
    enum class Mode { ALL, FAVORITES, SCANS, CREATES }

    data class Stats(val total: Int, val favorites: Int, val today: Int)

    /** Real counts over the full history (never over a filtered view). */
    fun stats(entries: List<HistoryEntry>, todayStartMs: Long): Stats = Stats(
        total = entries.size,
        favorites = entries.count { it.favorite },
        today = entries.count { it.timestamp >= todayStartMs }
    )

    /**
     * Formats actually present in the history, newest entry first,
     * de-duplicated. The format filter only ever offers these.
     */
    fun distinctFormats(entries: List<HistoryEntry>): List<String> {
        val seen = LinkedHashSet<String>()
        for (entry in entries) {
            val format = entry.format
            if (!format.isNullOrBlank()) seen.add(format)
        }
        return seen.toList()
    }

    /**
     * Combined filter: [mode] dimension + [format] dimension
     * (null = all formats) + free-text [query] over the content.
     * All three stack.
     */
    fun filter(
        entries: List<HistoryEntry>,
        mode: Mode,
        format: String?,
        query: String
    ): List<HistoryEntry> = entries.filter { entry ->
        val modeOk = when (mode) {
            Mode.ALL -> true
            Mode.FAVORITES -> entry.favorite
            Mode.SCANS -> entry.kind == HistoryEntry.KIND_SCAN
            Mode.CREATES -> entry.kind == HistoryEntry.KIND_CREATE
        }
        val formatOk = format == null || entry.format == format
        val queryOk = query.isBlank() ||
            entry.content.contains(query, ignoreCase = true)
        modeOk && formatOk && queryOk
    }
}
