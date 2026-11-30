package com.tuxunqr.android

import com.tuxunqr.android.data.CreateDraft
import com.tuxunqr.android.data.CreateTemplate
import com.tuxunqr.android.data.CreateTemplates
import com.tuxunqr.android.qr.QrBuilders
import com.tuxunqr.android.qr.RecreateLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TemplatesAndRecreateTest {

    @Test
    fun templateNamesQuoteThePrimaryField() {
        assertEquals(
            "WiFi · HomeNet",
            CreateTemplates.defaultName(CreateDraft(type = "WIFI", ssid = "HomeNet"))
        )
        assertEquals(
            "文字 · hello",
            CreateTemplates.defaultName(CreateDraft(type = "TEXT", text = "hello"))
        )
        assertEquals(
            "網址",
            CreateTemplates.defaultName(CreateDraft(type = "URL", url = ""))
        )
        val longName = CreateTemplates.defaultName(
            CreateDraft(type = "TEXT", text = "x".repeat(60))
        )
        assertTrue(longName.endsWith("…"))
    }

    @Test
    fun templateListRoundTripAndCap() {
        val items = (1..25).map { i ->
            CreateTemplate(
                id = i.toLong(),
                name = "t$i",
                draft = CreateDraft(type = "TEXT", text = "v$i")
            )
        }
        var list = emptyList<CreateTemplate>()
        for (item in items) list = CreateTemplates.add(list, item)
        assertEquals(CreateTemplates.MAX_TEMPLATES, list.size)
        assertEquals(25L, list.first().id)
        val restored = CreateTemplates.listFromJson(CreateTemplates.listToJson(list))
        assertEquals(list, restored)
        val removed = CreateTemplates.remove(list, 25L)
        assertEquals(CreateTemplates.MAX_TEMPLATES - 1, removed.size)
    }

    @Test
    fun templateBadJsonIsEmptyNotCrash() {
        assertEquals(emptyList<CreateTemplate>(), CreateTemplates.listFromJson(null))
        assertEquals(emptyList<CreateTemplate>(), CreateTemplates.listFromJson("junk"))
        assertEquals(emptyList<CreateTemplate>(), CreateTemplates.listFromJson("{}"))
    }

    @Test
    fun recreateWifiRoundTrip() {
        val payload = QrBuilders.buildWifi("HomeNet", "pw12345", "WPA")
        val draft = RecreateLogic.draftFromPayload(payload, "QR_CODE")
        assertEquals("WIFI", draft.type)
        assertEquals("HomeNet", draft.ssid)
        assertEquals("pw12345", draft.wifiPassword)
        assertEquals("WPA", draft.wifiSecurity)
        // Rebuilding from the refilled form reproduces the payload.
        assertEquals(
            payload,
            QrBuilders.buildWifi(draft.ssid, draft.wifiPassword, draft.wifiSecurity)
        )
    }

    @Test
    fun recreateContactPhoneEmailSmsGeoUrl() {
        val card = RecreateLogic.draftFromPayload(
            QrBuilders.buildVCard("Zhang San", "13800000000", "a@b.c", "Org"),
            "QR_CODE"
        )
        assertEquals("CONTACT", card.type)
        assertEquals("Zhang San", card.name)
        assertEquals("13800000000", card.phone)
        assertEquals("a@b.c", card.email)
        assertEquals("Org", card.org)

        val tel = RecreateLogic.draftFromPayload(QrBuilders.buildTel("10086"), "QR_CODE")
        assertEquals("PHONE", tel.type)
        assertEquals("10086", tel.telNumber)

        val mail = RecreateLogic.draftFromPayload(
            QrBuilders.buildMailto("x@y.z", "Hello"), "QR_CODE"
        )
        assertEquals("EMAIL", mail.type)
        assertEquals("x@y.z", mail.mailAddress)
        assertEquals("Hello", mail.mailSubject)

        val sms = RecreateLogic.draftFromPayload(
            QrBuilders.buildSms("10086", "hi"), "QR_CODE"
        )
        assertEquals("SMS", sms.type)
        assertEquals("10086", sms.smsNumber)
        assertEquals("hi", sms.smsBody)

        val geo = RecreateLogic.draftFromPayload(
            QrBuilders.buildGeo(31.2304, 121.4737), "QR_CODE"
        )
        assertEquals("LOCATION", geo.type)
        assertEquals("31.2304", geo.latitude)
        assertEquals("121.4737", geo.longitude)

        val url = RecreateLogic.draftFromPayload("https://example.com/page", "QR_CODE")
        assertEquals("URL", url.type)
        assertEquals("https://example.com/page", url.url)
    }

    @Test
    fun recreateBarcodeAndPlainText() {
        val barcode = RecreateLogic.draftFromPayload("4006381333931", "EAN_13")
        assertEquals("BARCODE", barcode.type)
        assertEquals("EAN_13", barcode.barcodeFormat)
        assertEquals("4006381333931", barcode.barcodeInput)

        val plain = RecreateLogic.draftFromPayload("just some words", "QR_CODE")
        assertEquals("TEXT", plain.type)
        assertEquals("just some words", plain.text)
    }
}
