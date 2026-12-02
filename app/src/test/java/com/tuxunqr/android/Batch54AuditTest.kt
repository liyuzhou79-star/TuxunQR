package com.tuxunqr.android

import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.qr.EventTimeLogic
import com.tuxunqr.android.qr.QrBuilders
import com.tuxunqr.android.qr.ScanContent
import com.tuxunqr.android.qr.classifyContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Batch-54 closing audit (v1.0.166): the decode side of the
 * five fields the create form gained in v1.0.164, read back
 * through the production classifier — the round-trip tests
 * prove build→refill→rebuild is byte-identical, this pins
 * that classifyContent actually surfaces each field's VALUE
 * (the result page, the share text and the refill all read
 * these), plus the geo query normalization that the round
 * trip exposed, plus the guide's create entry staying true.
 */
class Batch54AuditTest {

    @Test
    fun classifierSurfacesAllFiveFieldValues() {
        val mail = classifyContent(
            QrBuilders.buildMailto("a@b.com", "你好", "正文第一行"), "QR_CODE"
        ) as ScanContent.Email
        assertEquals("a@b.com", mail.address)
        assertEquals("你好", mail.subject)
        assertEquals("正文第一行", mail.body)

        val wifi = classifyContent(
            QrBuilders.buildWifi("隱藏網", "pw123", "WPA", hidden = true),
            "QR_CODE"
        ) as ScanContent.Wifi
        assertTrue(wifi.hidden)
        assertEquals("隱藏網", wifi.ssid)

        val geo = classifyContent(
            QrBuilders.buildGeo(31.2304, 121.4737, "外灘"), "QR_CODE"
        ) as ScanContent.Geo
        assertEquals("外灘", geo.query)

        val contact = classifyContent(
            QrBuilders.buildVCard(
                "李四", "111", null, null, null, null, null, "222"
            ),
            "QR_CODE"
        ) as ScanContent.Contact
        assertEquals(listOf("111", "222"), contact.phones)

        val begin = EventTimeLogic.parse("2026-12-05 00:00")!!
        val lastDay = EventTimeLogic.parse("2026-12-07 00:00")!!
        val event = classifyContent(
            QrBuilders.buildCalendarEvent(
                "出差", begin, lastDay, "上海", null, allDay = true
            ),
            "QR_CODE"
        ) as ScanContent.CalendarEvent
        assertTrue(event.allDay)
        // VALUE=DATE reads back as UTC midnights: begin is the
        // start date, end is the EXCLUSIVE morning after the
        // last day (2026-12-08), whatever the local zone is.
        val utcMidnightDec5 = 1_796_428_800_000L // 2026-12-05T00:00:00Z
        assertEquals(utcMidnightDec5, event.beginMs)
        assertEquals(utcMidnightDec5 + 3 * 86_400_000L, event.endMs)
    }

    @Test
    fun geoQueryNormalizationIsPinned() {
        // Our own builder's percent-encoded shape.
        val encoded = classifyContent(
            "geo:31.2304,121.4737?q=%E5%A4%96%E7%81%98", "QR_CODE"
        ) as ScanContent.Geo
        assertEquals("外灘", encoded.query)
        // The raw shape other apps write.
        val raw = classifyContent(
            "geo:31.2304,121.4737?q=外灘", "QR_CODE"
        ) as ScanContent.Geo
        assertEquals("外灘", raw.query)
        // No query at all stays null (not an empty string).
        val plain = classifyContent(
            "geo:31.2304,121.4737", "QR_CODE"
        ) as ScanContent.Geo
        assertNull(plain.query)
    }

    @Test
    fun guideCreateEntryStillTellsTheTruth() {
        // The guide's create entry names the eleven types and
        // does not enumerate form fields (it never has — the
        // v1.0.28 vCard fields set that precedent), so the
        // v1.0.164 fields need no guide line; what must hold
        // is that the type list itself is still accurate.
        val entry = FeatureGuide.GROUPS.flatMap { it.entries }
            .single { it.title == "十一種內容製作" }
        for (name in listOf(
            "文字", "網址", "WiFi", "名片", "電話", "郵箱",
            "短信", "位置", "日曆事件", "條碼", "加密文字"
        )) {
            assertTrue("guide create entry lost $name", entry.blurb.contains(name))
        }
    }
}
