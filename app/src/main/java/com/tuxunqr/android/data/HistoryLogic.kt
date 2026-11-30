package com.tuxunqr.android.data

/**
 * History list logic: headline stats, the format dimension and the
 * combined filter. Pure JVM so the numbers the page shows are
 * unit-testable; the screen only renders what this returns.
 */
object HistoryLogic {

    /** First-dimension filter, mirroring the history filter chips. */
    enum class Mode { ALL, FAVORITES, SCANS, CREATES }

    /** Time-dimension filter: everything, today only, or a rolling
     *  7-day window ending now (today included). */
    enum class TimeRange { ALL, TODAY, LAST_7_DAYS }

    /** Result ordering applied after filtering. */
    enum class SortOrder { NEWEST, OLDEST, FAVORITES_FIRST }

    /** Which empty state the history page should show. */
    enum class EmptyKind { NONE, NO_HISTORY, FILTERED }

    const val WEEK_MS = 7L * 24 * 60 * 60 * 1000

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
    ): List<HistoryEntry> = filter(
        entries, mode, format, query,
        TimeRange.ALL, nowMs = 0L, todayStartMs = 0L, sort = SortOrder.NEWEST
    )

    /**
     * Full filter: the three dimensions above plus the [timeRange]
     * dimension, with [sort] applied to the result. [todayStartMs]
     * is the local start of today (the page computes it from the
     * calendar); the 7-day window rolls back from [nowMs].
     */
    fun filter(
        entries: List<HistoryEntry>,
        mode: Mode,
        format: String?,
        query: String,
        timeRange: TimeRange,
        nowMs: Long,
        todayStartMs: Long,
        sort: SortOrder
    ): List<HistoryEntry> {
        val filtered = entries.filter { entry ->
            val modeOk = when (mode) {
                Mode.ALL -> true
                Mode.FAVORITES -> entry.favorite
                Mode.SCANS -> entry.kind == HistoryEntry.KIND_SCAN
                Mode.CREATES -> entry.kind == HistoryEntry.KIND_CREATE
            }
            val formatOk = format == null || entry.format == format
            // The query matches the entry's own note as well as
            // its content (v1.0.52), same case-insensitive rule;
            // note-less entries have "" here and never match.
            val queryOk = query.isBlank() ||
                entry.content.contains(query, ignoreCase = true) ||
                entry.note.contains(query, ignoreCase = true)
            val timeOk = when (timeRange) {
                TimeRange.ALL -> true
                TimeRange.TODAY -> entry.timestamp >= todayStartMs
                TimeRange.LAST_7_DAYS -> entry.timestamp >= nowMs - WEEK_MS
            }
            modeOk && formatOk && queryOk && timeOk
        }
        return when (sort) {
            SortOrder.NEWEST -> filtered.sortedByDescending { it.timestamp }
            SortOrder.OLDEST -> filtered.sortedBy { it.timestamp }
            SortOrder.FAVORITES_FIRST -> filtered.sortedWith(
                compareByDescending<HistoryEntry> { it.favorite }
                    .thenByDescending { it.timestamp }
            )
        }
    }

    /**
     * Empty-state decision: no history at all is a different page
     * from "history exists but the filters hid all of it".
     */
    fun emptyKind(totalCount: Int, visibleCount: Int): EmptyKind = when {
        visibleCount > 0 -> EmptyKind.NONE
        totalCount == 0 -> EmptyKind.NO_HISTORY
        else -> EmptyKind.FILTERED
    }
}
