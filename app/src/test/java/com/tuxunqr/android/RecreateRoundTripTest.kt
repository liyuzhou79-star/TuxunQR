package com.tuxunqr.android

import com.tuxunqr.android.data.CreateDraft
import com.tuxunqr.android.qr.EventTimeLogic
import com.tuxunqr.android.qr.QrBuilders
import com.tuxunqr.android.qr.RecreateLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * "Edit / make another" refill round trip (v1.0.159): for every
 * create type, build a payload exactly the way the create form's
 * generate() builds it, refill a draft with
 * [RecreateLogic.draftFromPayload], rebuild from the draft's
 * fields with the same builders — the payload must come back
 * byte-identical, or the refill silently loses user content.
 *
 * The five payload fields the form could not express before
 * v1.0.164 (an email body, a hidden WiFi network, a geo query,
 * an all-day event, a second phone number) got form fields and
 * builder parameters in v1.0.164; [fiveFormerGapsNowRoundTripFully]
 * pins them as full byte-identical round trips.
 */
class RecreateRoundTripTest {

    /** Rebuild a payload from a refilled draft, mirroring
     *  CreateScreen.generate() branch by branch. */
    private fun rebuild(draft: CreateDraft): String = when (draft.type) {
        "TEXT" -> draft.text
        "URL" -> QrBuilders.normalizeUrlInput(draft.url)
        "WIFI" -> QrBuilders.buildWifi(
            draft.ssid, draft.wifiPassword.ifBlank { null },
            draft.wifiSecurity, draft.wifiHidden
        )
        "CONTACT" -> QrBuilders.buildVCard(
            draft.name,
            draft.phone.ifBlank { null },
            draft.email.ifBlank { null },
            draft.org.ifBlank { null },
            draft.contactAddress.ifBlank { null },
            draft.contactUrl.ifBlank { null },
            draft.contactNote.ifBlank { null },
            draft.phone2.ifBlank { null }
        )
        "PHONE" -> QrBuilders.buildTel(draft.telNumber)
        "EMAIL" -> QrBuilders.buildMailto(
            draft.mailAddress, draft.mailSubject.ifBlank { null },
            draft.mailBody.ifBlank { null }
        )
        "SMS" -> QrBuilders.buildSms(
            draft.smsNumber, draft.smsBody.ifBlank { null }
        )
        "LOCATION" -> QrBuilders.buildGeo(
            draft.latitude.toDouble(), draft.longitude.toDouble(),
            draft.geoQuery.ifBlank { null }
        )
        "EVENT" -> QrBuilders.buildCalendarEvent(
            draft.eventTitle,
            EventTimeLogic.parse(draft.eventStart)!!,
            draft.eventEnd.takeIf { it.isNotBlank() }
                ?.let { EventTimeLogic.parse(it) },
            draft.eventLocation.ifBlank { null },
            draft.eventDescription.ifBlank { null },
            draft.eventAllDay
        )
        "BARCODE" -> draft.barcodeInput
        else -> error("unexpected draft type ${draft.type}")
    }

    private fun roundTrip(payload: String, format: String?, expectedType: String) {
        val draft = RecreateLogic.draftFromPayload(payload, format)
        assertEquals("draft type for $payload", expectedType, draft.type)
        assertEquals("round trip of $payload", payload, rebuild(draft))
    }

    @Test
    fun allTenTypesRoundTripLosslessly() {
        roundTrip("隨手的一段文字 hello 123", "QR_CODE", "TEXT")
        roundTrip(
            QrBuilders.normalizeUrlInput("example.org/path?q=1"),
            "QR_CODE", "URL"
        )
        roundTrip(
            QrBuilders.buildWifi("我家書房", "homepw123", "WPA"),
            "QR_CODE", "WIFI"
        )
        // An SSID that needs escaping must survive the
        // escape -> parse -> escape loop unchanged.
        roundTrip(
            QrBuilders.buildWifi("A;B:C", "p;w", "WPA"),
            "QR_CODE", "WIFI"
        )
        roundTrip(
            QrBuilders.buildVCard(
                "張三", "13800138000", "zhang@example.com", "圖尋公司",
                "上海市某路 1 號", "https://example.com/zhang", "老同學"
            ),
            "QR_CODE", "CONTACT"
        )
        roundTrip(QrBuilders.buildTel("13912345678"), "QR_CODE", "PHONE")
        roundTrip(
            QrBuilders.buildMailto("someone@sample.net", "你好世界"),
            "QR_CODE", "EMAIL"
        )
        roundTrip(
            QrBuilders.buildSms("10086", "查詢餘額"),
            "QR_CODE", "SMS"
        )
        roundTrip(QrBuilders.buildGeo(31.2304, 121.4737), "QR_CODE", "LOCATION")
        val begin = EventTimeLogic.parse("2026-12-05 10:00")!!
        val end = EventTimeLogic.parse("2026-12-05 11:30")!!
        roundTrip(
            QrBuilders.buildCalendarEvent("牙醫覆診", begin, end, "診所", "帶醫保卡"),
            "QR_CODE", "EVENT"
        )
        // Event with the end left blank: the builder writes
        // begin+1h, the refill reads that end back, and the
        // rebuild writes the same explicit end.
        roundTrip(
            QrBuilders.buildCalendarEvent("開會", begin, null, null, null),
            "QR_CODE", "EVENT"
        )
        val barcodeDraft = RecreateLogic.draftFromPayload("6923450657714", "EAN_13")
        assertEquals("BARCODE", barcodeDraft.type)
        assertEquals("EAN_13", barcodeDraft.barcodeFormat)
        assertEquals("6923450657714", rebuild(barcodeDraft))
    }

    @Test
    fun fiveFormerGapsNowRoundTripFully() {
        // Email with subject AND body (v1.0.164: buildMailto
        // gained the body parameter, the form gained the field).
        roundTrip(
            QrBuilders.buildMailto("a@b.com", "你好", "正文第一行"),
            "QR_CODE", "EMAIL"
        )
        // Body only, no subject: the query is just ?body=.
        roundTrip(
            QrBuilders.buildMailto("a@b.com", null, "只有正文"),
            "QR_CODE", "EMAIL"
        )
        // Hidden WiFi network (the builder always had the flag;
        // the form now has the switch and refill keeps it).
        roundTrip(
            QrBuilders.buildWifi("隱藏網", "pw123", "WPA", hidden = true),
            "QR_CODE", "WIFI"
        )
        // Geo with a place-name query.
        roundTrip(
            QrBuilders.buildGeo(31.2304, 121.4737, "外灘"),
            "QR_CODE", "LOCATION"
        )
        // A contact with two phone numbers.
        roundTrip(
            QrBuilders.buildVCard(
                "李四", "111", null, null, null, null, null, "222"
            ),
            "QR_CODE", "CONTACT"
        )
        // All-day events: single day (no end) and multi-day.
        val day = EventTimeLogic.parse("2026-12-05 00:00")!!
        roundTrip(
            QrBuilders.buildCalendarEvent(
                "假期", day, null, null, null, allDay = true
            ),
            "QR_CODE", "EVENT"
        )
        val lastDay = EventTimeLogic.parse("2026-12-07 00:00")!!
        roundTrip(
            QrBuilders.buildCalendarEvent(
                "出差", day, lastDay, "上海", null, allDay = true
            ),
            "QR_CODE", "EVENT"
        )
    }

    @Test
    fun builderDefaultsKeepTheOldByteShape() {
        // No new argument anywhere: outputs are the pre-v1.0.164
        // strings byte for byte, so codes made by old versions
        // and codes made with the new fields left blank agree.
        assertEquals(
            "mailto:a@b.com?subject=%E4%BD%A0%E5%A5%BD",
            QrBuilders.buildMailto("a@b.com", "你好")
        )
        assertEquals(
            "mailto:a@b.com",
            QrBuilders.buildMailto("a@b.com", null, null)
        )
        assertEquals("geo:31.2304,121.4737", QrBuilders.buildGeo(31.2304, 121.4737))
        assertEquals(
            "WIFI:T:WPA;S:網;P:pw;;",
            QrBuilders.buildWifi("網", "pw", "WPA")
        )
        val card = QrBuilders.buildVCard("李四", "111", null, null)
        assertEquals(1, card.split("TEL").size - 1)
        val begin = EventTimeLogic.parse("2026-12-05 10:00")!!
        val timed = QrBuilders.buildCalendarEvent("會", begin, null, null, null)
        assertTrue(timed.contains("DTSTART:2026"))
        assertTrue(!timed.contains("VALUE=DATE"))
    }
}
