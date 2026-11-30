package com.tuxunqr.android.data

/**
 * "Usage summary" for the data page: what the history says about
 * how the app has been used, computed on-device from the same
 * entries the history page shows — no extra storage, nothing
 * leaves the phone. Day counting is by local natural days: the UI
 * supplies [todayEpochDay] and an [epochDayOf] converter built on
 * the device timezone, so this logic never touches a clock.
 * Returns null for an empty history (the page shows a guidance
 * line instead of a card full of zeroes).
 */
object UsageSummaryLogic {

    data class Summary(
        val scans: Int,
        val creates: Int,
        val favorites: Int,
        /** Days from the earliest entry's local day to today,
         *  inclusive — an entry from today alone means day 1. */
        val daysUsed: Int,
        /** Most-scanned symbology (raw format name), or null when
         *  no scan carries a format. Ties go to the format whose
         *  first occurrence in the list comes first. */
        val topScanFormat: String?,
        val topScanFormatCount: Int
    )

    fun summarize(
        entries: List<HistoryEntry>,
        todayEpochDay: Long,
        epochDayOf: (Long) -> Long
    ): Summary? {
        if (entries.isEmpty()) return null
        var scans = 0
        var creates = 0
        var favorites = 0
        var earliestDay = Long.MAX_VALUE
        // Insertion order = first-occurrence order in the list,
        // which is what breaks ties for the top format.
        val formatCounts = LinkedHashMap<String, Int>()
        for (entry in entries) {
            when (entry.kind) {
                HistoryEntry.KIND_SCAN -> {
                    scans++
                    val format = entry.format?.takeIf { it.isNotBlank() }
                    if (format != null) {
                        formatCounts[format] = (formatCounts[format] ?: 0) + 1
                    }
                }
                HistoryEntry.KIND_CREATE -> creates++
            }
            if (entry.favorite) favorites++
            val day = epochDayOf(entry.timestamp)
            if (day < earliestDay) earliestDay = day
        }
        val daysUsed = maxOf(1L, todayEpochDay - earliestDay + 1).toInt()
        var topFormat: String? = null
        var topCount = 0
        for ((format, count) in formatCounts) {
            if (count > topCount) {
                topFormat = format
                topCount = count
            }
        }
        return Summary(
            scans = scans,
            creates = creates,
            favorites = favorites,
            daysUsed = daysUsed,
            topScanFormat = topFormat,
            topScanFormatCount = topCount
        )
    }
}
