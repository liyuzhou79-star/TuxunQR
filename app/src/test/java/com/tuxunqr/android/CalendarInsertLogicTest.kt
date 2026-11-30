package com.tuxunqr.android

import com.tuxunqr.android.qr.CalendarInsertLogic
import com.tuxunqr.android.qr.ScanContent
import com.tuxunqr.android.qr.classifyContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.54: the add-to-calendar field assembly. Timed events pass
 * through untouched; all-day events (dates, not moments) are
 * anchored to UTC day boundaries with an exclusive end, matching
 * both the VEVENT DTEND convention and CalendarContract's all-day
 * storage. ZXing parses VALUE=DATE in UTC (verified against the
 * real parser: 20261225 -> 2026-12-25T00:00:00Z).
 */
class CalendarInsertLogicTest {

    private val dec25 = 1_798_156_800_000L // 2026-12-25T00:00:00Z
    private val day = CalendarInsertLogic.DAY_MS

    private fun event(
        begin: Long?,
        end: Long?,
        allDay: Boolean,
        title: String = "活動",
        location: String? = "禮堂",
        description: String? = "帶禮物"
    ) = ScanContent.CalendarEvent(
        raw = "BEGIN:VEVENT", title = title, beginMs = begin, endMs = end,
        location = location, description = description, allDay = allDay
    )

    @Test
    fun timedEventPassesThroughUntouched() {
        val begin = dec25 + 10 * 3_600_000L
        val end = begin + 3_600_000L
        val fields = CalendarInsertLogic.fieldsFor(event(begin, end, allDay = false))
        assertFalse(fields.allDay)
        assertEquals(begin, fields.beginMs)
        assertEquals(end, fields.endMs)
        assertEquals("活動", fields.title)
        assertEquals("禮堂", fields.location)
        assertEquals("帶禮物", fields.description)
        assertEquals(end, CalendarInsertLogic.lastDayMs(fields))
    }

    @Test
    fun blankFieldsBecomeNull() {
        val fields = CalendarInsertLogic.fieldsFor(
            event(dec25, dec25 + 3_600_000L, allDay = false, title = "  ", location = "", description = null)
        )
        assertNull(fields.title)
        assertNull(fields.location)
        assertNull(fields.description)
    }

    @Test
    fun allDayBeginFloorsToUtcDayStart() {
        val begin = dec25 + 15 * 3_600_000L + 123_000L // same UTC day, mid-afternoon
        val fields = CalendarInsertLogic.fieldsFor(event(begin, null, allDay = true))
        assertTrue(fields.allDay)
        assertEquals(dec25, fields.beginMs)
        assertEquals(dec25 + day, fields.endMs)
    }

    @Test
    fun allDayEndShapes() {
        // No end at all: a single day.
        val noEnd = CalendarInsertLogic.fieldsFor(event(dec25, null, allDay = true))
        assertEquals(dec25 + day, noEnd.endMs)
        assertEquals(dec25, CalendarInsertLogic.lastDayMs(noEnd))
        // End on the same day as the start: still a single day.
        val sameDay = CalendarInsertLogic.fieldsFor(
            event(dec25, dec25 + 3_600_000L, allDay = true)
        )
        assertEquals(dec25 + day, sameDay.endMs)
        // Exclusive end two days later (the VEVENT shape): kept,
        // and the last covered day is the one before it.
        val twoDays = CalendarInsertLogic.fieldsFor(
            event(dec25, dec25 + 2 * day, allDay = true)
        )
        assertEquals(dec25 + 2 * day, twoDays.endMs)
        assertEquals(dec25 + day, CalendarInsertLogic.lastDayMs(twoDays))
    }

    @Test
    fun allDayWithoutBeginFallsBackToTimedShape() {
        val fields = CalendarInsertLogic.fieldsFor(event(null, null, allDay = true))
        assertFalse(fields.allDay)
        assertNull(fields.beginMs)
        assertNull(fields.endMs)
        assertNull(CalendarInsertLogic.lastDayMs(fields))
    }

    @Test
    fun dayStartUtcFloorsAndHandlesNegatives() {
        assertEquals(0L, CalendarInsertLogic.dayStartUtc(0L))
        assertEquals(0L, CalendarInsertLogic.dayStartUtc(day - 1))
        assertEquals(day, CalendarInsertLogic.dayStartUtc(day))
        assertEquals(-day, CalendarInsertLogic.dayStartUtc(-1L))
    }

    @Test
    fun dateOnlyVEventClassifiesAsAllDay() {
        val payload = "BEGIN:VEVENT\n" +
            "SUMMARY:聖誕節\n" +
            "DTSTART;VALUE=DATE:20261225\n" +
            "DTEND;VALUE=DATE:20261227\n" +
            "END:VEVENT"
        val content = classifyContent(payload, "QR_CODE")
        assertTrue(content is ScanContent.CalendarEvent)
        content as ScanContent.CalendarEvent
        assertTrue(content.allDay)
        assertEquals(dec25, content.beginMs)
        assertEquals(dec25 + 2 * day, content.endMs)
        val fields = CalendarInsertLogic.fieldsFor(content)
        assertTrue(fields.allDay)
        assertEquals(dec25, fields.beginMs)
        assertEquals(dec25 + 2 * day, fields.endMs)
    }

    @Test
    fun timedVEventStaysTimed() {
        val payload = "BEGIN:VEVENT\n" +
            "SUMMARY:開會\n" +
            "DTSTART:20261201T100000Z\n" +
            "DTEND:20261201T110000Z\n" +
            "END:VEVENT"
        val content = classifyContent(payload, "QR_CODE")
        assertTrue(content is ScanContent.CalendarEvent)
        content as ScanContent.CalendarEvent
        assertFalse(content.allDay)
        assertFalse(CalendarInsertLogic.fieldsFor(content).allDay)
    }
}
