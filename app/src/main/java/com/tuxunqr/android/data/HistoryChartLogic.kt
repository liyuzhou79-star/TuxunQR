package com.tuxunqr.android.data

/**
 * The 7-day chart behind the history stats card: daily scan/create
 * counts and bar normalization. Pure JVM; the screen supplies the
 * seven local-midnight boundaries (computed with Calendar so month
 * ends and DST stay true natural days) and only renders the result.
 */
object HistoryChartLogic {

    const val DAYS = 7

    data class DayCounts(val dayStartMs: Long, val scans: Int, val creates: Int) {
        val total: Int get() = scans + creates
    }

    /**
     * Buckets [entries] into the days starting at [dayStartsMs]
     * (ascending local midnights, last one = today). A bucket covers
     * [start, next start); the last bucket also catches anything
     * after today's midnight (clock skew / future timestamps).
     * Entries before the first boundary are outside the window and
     * not counted; kinds other than scan/create are ignored.
     */
    fun dailySeries(
        entries: List<HistoryEntry>,
        dayStartsMs: List<Long>
    ): List<DayCounts> {
        require(dayStartsMs.size == DAYS) { "need exactly $DAYS day starts" }
        val scans = IntArray(DAYS)
        val creates = IntArray(DAYS)
        for (entry in entries) {
            val bucket = bucketOf(entry.timestamp, dayStartsMs) ?: continue
            when (entry.kind) {
                HistoryEntry.KIND_SCAN -> scans[bucket]++
                HistoryEntry.KIND_CREATE -> creates[bucket]++
            }
        }
        return List(DAYS) { i -> DayCounts(dayStartsMs[i], scans[i], creates[i]) }
    }

    private fun bucketOf(timestamp: Long, dayStartsMs: List<Long>): Int? {
        if (timestamp < dayStartsMs.first()) return null
        for (i in DAYS - 1 downTo 0) {
            if (timestamp >= dayStartsMs[i]) return i
        }
        return null
    }

    /** Largest single bar value across the whole series (0 if empty). */
    fun maxValue(series: List<DayCounts>): Int =
        series.maxOfOrNull { maxOf(it.scans, it.creates) } ?: 0

    /** Bar height fraction: 0 when there is nothing to scale against. */
    fun barFraction(value: Int, max: Int): Float =
        if (max <= 0 || value <= 0) 0f else (value.toFloat() / max.toFloat()).coerceIn(0f, 1f)
}
