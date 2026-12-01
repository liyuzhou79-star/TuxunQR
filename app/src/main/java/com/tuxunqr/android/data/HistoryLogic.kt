package com.tuxunqr.android.data

import com.tuxunqr.android.qr.FormatNames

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

    /** One row of the format distribution: a format and its count. */
    data class FormatCount(
        val format: String,
        val displayName: String,
        val count: Int
    )

    /**
     * Per-format counts over the FULL history (the stats card's
     * scope, same as [stats] and the 7-day chart — never the
     * filtered list view). Every entry belongs to exactly one
     * bucket: a null/blank format (only possible in old imported
     * data) joins the QR bucket — the same reading [FormatNames]
     * gives it everywhere else, so the card never shows two rows
     * with the same name. Sorted by count descending; ties keep
     * first-appearance order (entries arrive newest first).
     * Invariant: the counts sum to entries.size.
     */
    fun formatDistribution(entries: List<HistoryEntry>): List<FormatCount> {
        val counts = LinkedHashMap<String, Int>()
        for (entry in entries) {
            val key = entry.format?.takeIf { it.isNotBlank() } ?: "QR_CODE"
            counts[key] = (counts[key] ?: 0) + 1
        }
        // sortedByDescending is stable, so equal counts stay in
        // first-appearance order.
        return counts.entries
            .map { (format, count) ->
                FormatCount(format, FormatNames.displayName(format), count)
            }
            .sortedByDescending { it.count }
    }

    /** Distribution bar fraction: 0 when there is nothing to scale against. */
    fun distributionFraction(count: Int, max: Int): Float =
        if (max <= 0 || count <= 0) 0f
        else (count.toFloat() / max.toFloat()).coerceIn(0f, 1f)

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
            // Login-authorisation entries also match by platform
            // or type name (v1.0.128): their content is a raw
            // link, so 「微信」 found nothing before this.
            val queryOk = query.isBlank() ||
                entry.content.contains(query, ignoreCase = true) ||
                entry.note.contains(query, ignoreCase = true) ||
                com.tuxunqr.android.qr.LoginAuthLogic
                    .matchesQuery(entry.content, query)
            val timeOk = when (timeRange) {
                TimeRange.ALL -> true
                TimeRange.TODAY -> entry.timestamp >= todayStartMs
                TimeRange.LAST_7_DAYS -> entry.timestamp >= nowMs - WEEK_MS
            }
            modeOk && formatOk && queryOk && timeOk
        }
        val sorted = when (sort) {
            SortOrder.NEWEST -> filtered.sortedByDescending { it.timestamp }
            SortOrder.OLDEST -> filtered.sortedBy { it.timestamp }
            SortOrder.FAVORITES_FIRST -> filtered.sortedWith(
                compareByDescending<HistoryEntry> { it.favorite }
                    .thenByDescending { it.timestamp }
            )
        }
        // Pinned entries always lead the visible list (v1.0.81):
        // the sort above decides the order inside each group and
        // partition keeps that order, so a pinned group reads
        // exactly like the same sort applied to pinned entries
        // alone. With nothing pinned this is the old output,
        // entry for entry.
        val (pinned, rest) = sorted.partition { it.pinned }
        return pinned + rest
    }

    /**
     * Batch pin/unpin result (v1.0.97): entries whose id is in
     * [ids] get the [pinned] flag — the copy is exactly the one
     * HistoryStore.setPinned applies to a single entry — and
     * every other entry comes back untouched, in the same order.
     * Each of the two batch buttons only moves its own subset:
     * pinning skips entries already pinned (they keep the flag),
     * unpinning skips entries never pinned. An empty [ids] set
     * returns the list as-is. The store's batch write is this
     * function plus one load/save round-trip.
     */
    fun withPinned(
        entries: List<HistoryEntry>,
        ids: Set<Long>,
        pinned: Boolean
    ): List<HistoryEntry> {
        if (ids.isEmpty()) return entries
        return entries.map {
            if (it.id in ids) it.copy(pinned = pinned) else it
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
