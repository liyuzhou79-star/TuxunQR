package com.tuxunqr.android.qr

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle

/**
 * Pure-JVM time helpers for the calendar-event create type.
 *
 * The form takes one strict text shape — `yyyy-MM-dd HH:mm` in the
 * device's local zone — and [parse]/[format] are exact inverses so
 * a "make another one" refill shows the user the same wall-clock
 * time they typed. The VEVENT payload itself is written in UTC
 * (see QrBuilders.buildCalendarEvent), so the moment survives any
 * timezone unchanged.
 */
object EventTimeLogic {

    const val ONE_HOUR_MS = 3_600_000L

    // STRICT + uuuu: rejects non-existent dates (Feb 30) instead of
    // silently rolling them into March.
    private val formFormatter: DateTimeFormatter = DateTimeFormatter
        .ofPattern("uuuu-MM-dd HH:mm")
        .withResolverStyle(ResolverStyle.STRICT)

    private val veventFormatter: DateTimeFormatter = DateTimeFormatter
        .ofPattern("uuuuMMdd'T'HHmmss'Z'")
        .withZone(ZoneOffset.UTC)

    /** Parse the form's text shape to epoch ms (local zone); null when invalid. */
    fun parse(text: String): Long? {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return null
        return try {
            LocalDateTime.parse(trimmed, formFormatter)
                .atZone(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()
        } catch (e: Exception) {
            null
        }
    }

    /** Format epoch ms back into the form's text shape (local zone). */
    fun format(epochMs: Long): String =
        formFormatter.format(
            LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMs), ZoneId.systemDefault())
        )

    /** Format epoch ms as a VEVENT UTC timestamp, e.g. 20261201T020000Z. */
    fun formatVEventUtc(epochMs: Long): String =
        veventFormatter.format(Instant.ofEpochMilli(epochMs))

    /** The end a payload gets when the form leaves it blank: start + 1 hour. */
    fun effectiveEnd(beginMs: Long, endMs: Long?): Long = endMs ?: (beginMs + ONE_HOUR_MS)

    private val veventDateFormatter: DateTimeFormatter = DateTimeFormatter
        .ofPattern("uuuuMMdd")
        .withResolverStyle(ResolverStyle.STRICT)

    private val utcDateFormatter: DateTimeFormatter = DateTimeFormatter
        .ofPattern("uuuu-MM-dd")
        .withResolverStyle(ResolverStyle.STRICT)
        .withZone(ZoneOffset.UTC)

    /** The local calendar date an instant falls on (device zone). */
    fun localDateOf(epochMs: Long): LocalDate =
        Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()).toLocalDate()

    /** Format epoch ms as a VEVENT all-day DATE (its local calendar date). */
    fun formatVEventDate(epochMs: Long): String =
        localDateOf(epochMs).format(veventDateFormatter)

    /** The VEVENT DATE [days] after the local calendar date of [epochMs]. */
    fun formatVEventDatePlus(epochMs: Long, days: Long): String =
        localDateOf(epochMs).plusDays(days).format(veventDateFormatter)

    /**
     * Form-shaped text ("yyyy-MM-dd 00:00") naming the UTC calendar
     * date of [epochMs]. All-day refill uses this: ZXing reads a
     * VEVENT VALUE=DATE as UTC midnight, so the date the user
     * means is the UTC date; writing it as a form text at 00:00
     * makes the form's local-zone parse land on that same local
     * calendar date again in every timezone.
     */
    fun utcDateFormText(epochMs: Long): String =
        utcDateFormatter.format(Instant.ofEpochMilli(epochMs)) + " 00:00"
}
