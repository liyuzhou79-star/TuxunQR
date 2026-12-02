package com.tuxunqr.android

import com.tuxunqr.android.data.CreateDraft
import com.tuxunqr.android.qr.EventTimeLogic
import com.tuxunqr.android.qr.QrBuilders
import com.tuxunqr.android.qr.RecreateLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

/**
 * "Edit / make another" refill round trip (v1.0.159): for every
 * create type, build a payload exactly the way the create form's
 * generate() builds it, refill a draft with
 * [RecreateLogic.draftFromPayload], rebuild from the draft's
 * fields with the same builders — the payload must come back
 * byte-identical, or the refill silently loses user content.
 *
 * Payloads carrying fields the form itself cannot express
 * (an email body, a hidden WiFi network, a geo query, an
 * all-day event, a second phone number) are pinned separately
 * in [beyondFormPayloadsKeepTheirStructuredFields]: the draft
 * keeps every field the form HAS; the rest is a form limit,
 * recorded in the batch-52 checkpoint — not a refill bug.
 */
class RecreateRoundTripTest {

    /** Rebuild a payload from a refilled draft, mirroring
     *  CreateScreen.generate() branch by branch. */
    private fun rebuild(draft: CreateDraft): String = when (draft.type) {
        "TEXT" -> draft.text
        "URL" -> QrBuilders.normalizeUrlInput(draft.url)
        "WIFI" -> QrBuilders.buildWifi(
            draft.ssid, draft.wifiPassword.ifBlank { null }, draft.wifiSecurity
        )
        "CONTACT" -> QrBuilders.buildVCard(
            draft.name,
            draft.phone.ifBlank { null },
            draft.email.ifBlank { null },
            draft.org.ifBlank { null },
            draft.contactAddress.ifBlank { null },
            draft.contactUrl.ifBlank { null },
            draft.contactNote.ifBlank { null }
        )
        "PHONE" -> QrBuilders.buildTel(draft.telNumber)
        "EMAIL" -> QrBuilders.buildMailto(
            draft.mailAddress, draft.mailSubject.ifBlank { null }
        )
        "SMS" -> QrBuilders.buildSms(
            draft.smsNumber, draft.smsBody.ifBlank { null }
        )
        "LOCATION" -> QrBuilders.buildGeo(
            draft.latitude.toDouble(), draft.longitude.toDouble()
        )
        "EVENT" -> QrBuilders.buildCalendarEvent(
            draft.eventTitle,
            EventTimeLogic.parse(draft.eventStart)!!,
            draft.eventEnd.takeIf { it.isNotBlank() }
                ?.let { EventTimeLogic.parse(it) },
            draft.eventLocation.ifBlank { null },
            draft.eventDescription.ifBlank { null }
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
    fun beyondFormPayloadsKeepTheirStructuredFields() {
        // Email with a body: the form has address + subject
        // only — both refill; the body has no field anywhere
        // in the form (buildMailto cannot write one either).
        val mail = RecreateLogic.draftFromPayload(
            "mailto:a@b.com?subject=%E4%BD%A0%E5%A5%BD&body=%E6%AD%A3%E6%96%87",
            "QR_CODE"
        )
        assertEquals("EMAIL", mail.type)
        assertEquals("a@b.com", mail.mailAddress)
        assertEquals("你好", mail.mailSubject)
        // Hidden WiFi: ssid/password/security refill; the form
        // has no hidden-network toggle.
        val wifi = RecreateLogic.draftFromPayload(
            "WIFI:T:WPA;S:隱藏網;P:pw123;H:true;;", "QR_CODE"
        )
        assertEquals("WIFI", wifi.type)
        assertEquals("隱藏網", wifi.ssid)
        assertEquals("pw123", wifi.wifiPassword)
        // Geo with a query: coordinates refill; buildGeo has
        // no query parameter.
        val geo = RecreateLogic.draftFromPayload(
            "geo:31.2304,121.4737?q=外灘", "QR_CODE"
        )
        assertEquals("LOCATION", geo.type)
        assertEquals("31.2304", geo.latitude)
        assertEquals("121.4737", geo.longitude)
        // A contact with two phones: the form's single phone
        // field takes the first.
        val contact = RecreateLogic.draftFromPayload(
            "BEGIN:VCARD\nVERSION:3.0\nFN:李四\n" +
                "TEL;TYPE=CELL:111\nTEL;TYPE=WORK:222\nEND:VCARD",
            "QR_CODE"
        )
        assertEquals("CONTACT", contact.type)
        assertEquals("李四", contact.name)
        assertEquals("111", contact.phone)
        assertNotNull(contact)
    }
}
