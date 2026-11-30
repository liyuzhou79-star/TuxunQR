package com.tuxunqr.android.data

/**
 * The home page's "today" card: today's scan/create counts plus
 * the newest history entry, aggregated in one place so the card
 * can never disagree with the history page. The today boundary is
 * the same one [HistoryLogic.stats] uses — an entry counts when
 * its timestamp is at or after the local start of today, which
 * the UI computes from the calendar and passes in; this logic
 * never touches a clock. Returns null for an empty history (the
 * card then renders nothing at all).
 */
object TodayCardLogic {

    data class TodaySummary(
        val scansToday: Int,
        val createsToday: Int,
        /** Newest entry overall (the history list is newest-first),
         *  whatever day it belongs to. */
        val latest: HistoryEntry
    )

    fun aggregate(
        entries: List<HistoryEntry>,
        todayStartMs: Long
    ): TodaySummary? {
        val latest = entries.firstOrNull() ?: return null
        var scans = 0
        var creates = 0
        for (entry in entries) {
            if (entry.timestamp < todayStartMs) continue
            when (entry.kind) {
                HistoryEntry.KIND_SCAN -> scans++
                HistoryEntry.KIND_CREATE -> creates++
            }
        }
        return TodaySummary(
            scansToday = scans,
            createsToday = creates,
            latest = latest
        )
    }
}
