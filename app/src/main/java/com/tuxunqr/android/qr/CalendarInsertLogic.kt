package com.tuxunqr.android.qr

/**
 * Pure assembly of the fields a "加入日曆" insert intent should
 * carry for a scanned calendar event. The Android side (Actions)
 * only copies these fields into the Intent — every decision lives
 * here so both shapes can be pinned by unit tests:
 *
 * - Timed events pass their begin/end through untouched.
 * - All-day events (the payload named dates, not moments) are
 *   anchored to UTC day boundaries: CalendarContract stores
 *   all-day events with a UTC-midnight begin and an exclusive end
 *   (the midnight after the last day), which is also the VEVENT
 *   DTEND convention. Without the all-day flag the system calendar
 *   would file the event as a timed one and the date can shift a
 *   day with the timezone.
 */
object CalendarInsertLogic {

    const val DAY_MS = 86_400_000L

    data class InsertFields(
        val title: String?,
        val beginMs: Long?,
        val endMs: Long?,
        val allDay: Boolean,
        val location: String?,
        val description: String?
    )

    /** UTC midnight at or before [ms] (floor, so negatives behave). */
    fun dayStartUtc(ms: Long): Long = ms - Math.floorMod(ms, DAY_MS)

    fun fieldsFor(event: ScanContent.CalendarEvent): InsertFields {
        val title = event.title.takeIf { it.isNotBlank() }
        val location = event.location?.takeIf { it.isNotBlank() }
        val description = event.description?.takeIf { it.isNotBlank() }
        val begin = event.beginMs
        if (!event.allDay || begin == null) {
            // Timed shape — also the fallback when an "all-day"
            // payload carried no start to anchor on: pass whatever
            // times exist through, no all-day flag.
            return InsertFields(
                title = title,
                beginMs = begin,
                endMs = event.endMs,
                allDay = false,
                location = location,
                description = description
            )
        }
        val beginDay = dayStartUtc(begin)
        val endDay = event.endMs?.let { dayStartUtc(it) }
        val endExclusive = if (endDay == null || endDay <= beginDay) {
            beginDay + DAY_MS
        } else {
            endDay
        }
        return InsertFields(
            title = title,
            beginMs = beginDay,
            endMs = endExclusive,
            allDay = true,
            location = location,
            description = description
        )
    }

    /**
     * The last day an event covers, for display: an all-day event's
     * stored end is exclusive (the morning after), so showing it
     * raw would name a day the event does not touch. Timed events
     * just show their end as-is.
     */
    fun lastDayMs(fields: InsertFields): Long? {
        val end = fields.endMs ?: return null
        return if (fields.allDay) end - DAY_MS else end
    }
}
