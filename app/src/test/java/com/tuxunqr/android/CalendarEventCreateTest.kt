package com.tuxunqr.android

import com.tuxunqr.android.data.CreateDraft
import com.tuxunqr.android.qr.EventTimeLogic
import com.tuxunqr.android.qr.QrBuilders
import com.tuxunqr.android.qr.QrCodec
import com.tuxunqr.android.qr.RecreateLogic
import com.tuxunqr.android.qr.ScanContent
import com.tuxunqr.android.qr.classifyContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CalendarEventCreateTest {

    private val begin = EventTimeLogic.parse("2026-12-01 10:00")!!
    private val end = EventTimeLogic.parse("2026-12-01 11:30")!!

    @Test
    fun eventTimeParseFormatAreInverses() {
        assertEquals("2026-12-01 10:00", EventTimeLogic.format(begin))
        assertEquals(begin, EventTimeLogic.parse(EventTimeLogic.format(begin)))
        // UTC payload shape is fixed and timezone-independent.
        assertEquals(
            "20261201T020000Z",
            EventTimeLogic.formatVEventUtc(1_796_090_400_000L)
        )
    }

    @Test
    fun eventTimeParseRejectsBadInput() {
        assertNull(EventTimeLogic.parse(""))
        assertNull(EventTimeLogic.parse("2026-12-01"))
        assertNull(EventTimeLogic.parse("2026/12/01 10:00"))
        assertNull(EventTimeLogic.parse("2026-02-30 10:00"))
        assertNull(EventTimeLogic.parse("2026-13-01 10:00"))
        assertNull(EventTimeLogic.parse("明天十點"))
    }

    @Test
    fun buildThenClassifyRoundTripsEveryField() {
        val payload = QrBuilders.buildCalendarEvent(
            "團隊會議", begin, end, "三樓會議室", "帶上筆記本"
        )
        val content = classifyContent(payload, "QR_CODE")
        assertTrue(content is ScanContent.CalendarEvent)
        content as ScanContent.CalendarEvent
        assertEquals("團隊會議", content.title)
        assertEquals(begin, content.beginMs)
        assertEquals(end, content.endMs)
        assertEquals("三樓會議室", content.location)
        assertEquals("帶上筆記本", content.description)
    }

    @Test
    fun builtPayloadSurvivesQrEncodeDecode() {
        val payload = QrBuilders.buildCalendarEvent(
            "團隊會議", begin, end, "三樓會議室", "帶上筆記本"
        )
        val matrix = QrCodec.encodeQrMatrix(payload)
        val pixels = QrCodec.matrixToPixels(matrix)
        val decoded = QrCodec.decodeFromPixels(pixels, matrix.width, matrix.height)
        assertEquals(payload, decoded?.text)
        assertEquals("QR_CODE", decoded?.format)
    }

    @Test
    fun blankEndDefaultsToOneHour() {
        val payload = QrBuilders.buildCalendarEvent("吃飯", begin, null, null, null)
        val content = classifyContent(payload, "QR_CODE")
        assertTrue(content is ScanContent.CalendarEvent)
        content as ScanContent.CalendarEvent
        assertEquals(begin, content.beginMs)
        assertEquals(begin + EventTimeLogic.ONE_HOUR_MS, content.endMs)
        assertNull(content.location)
        assertNull(content.description)
    }

    @Test
    fun recreateRefillsTheEventForm() {
        val payload = QrBuilders.buildCalendarEvent(
            "團隊會議", begin, end, "三樓會議室", "帶上筆記本"
        )
        val draft = RecreateLogic.draftFromPayload(payload, "QR_CODE")
        assertEquals("EVENT", draft.type)
        assertEquals("團隊會議", draft.eventTitle)
        assertEquals("2026-12-01 10:00", draft.eventStart)
        assertEquals("2026-12-01 11:30", draft.eventEnd)
        assertEquals("三樓會議室", draft.eventLocation)
        assertEquals("帶上筆記本", draft.eventDescription)
        // Rebuilding from the refilled form reproduces the payload.
        val rebuilt = QrBuilders.buildCalendarEvent(
            draft.eventTitle,
            EventTimeLogic.parse(draft.eventStart)!!,
            EventTimeLogic.parse(draft.eventEnd),
            draft.eventLocation,
            draft.eventDescription
        )
        assertEquals(payload, rebuilt)
    }

    @Test
    fun draftJsonKeepsEventFields() {
        val draft = CreateDraft(
            type = "EVENT",
            eventTitle = "團隊會議",
            eventStart = "2026-12-01 10:00",
            eventEnd = "2026-12-01 11:30",
            eventLocation = "三樓會議室",
            eventDescription = "帶上筆記本"
        )
        assertEquals(draft, CreateDraft.fromJson(draft.toJson()))
        // Drafts written before the event fields existed still load.
        val old = CreateDraft.fromJson("""{"type":"TEXT","text":"hi"}""")
        assertEquals("", old?.eventTitle)
        assertEquals("", old?.eventStart)
    }
}
