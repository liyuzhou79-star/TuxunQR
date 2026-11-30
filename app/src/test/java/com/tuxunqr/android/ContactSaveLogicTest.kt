package com.tuxunqr.android

import com.tuxunqr.android.qr.ContactSaveLogic
import com.tuxunqr.android.qr.ScanContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * v1.0.55: only a bare phone number or email address offers
 * "存為聯繫人" — each prefilled with exactly the field it
 * carries. Everything else (including SMS and the business card,
 * which has its own primary save action) gets nothing.
 */
class ContactSaveLogicTest {

    @Test
    fun phonePrefillsPhoneOnly() {
        val prefill = ContactSaveLogic.prefillFor(
            ScanContent.Phone("tel:13800138000", "13800138000")
        )
        assertEquals(
            ContactSaveLogic.Prefill(null, "13800138000", null), prefill
        )
    }

    @Test
    fun emailPrefillsAddressOnlyNotMessageParts() {
        val prefill = ContactSaveLogic.prefillFor(
            ScanContent.Email(
                "mailto:a@b.com?subject=你好", "a@b.com", "你好", "正文"
            )
        )
        assertEquals(ContactSaveLogic.Prefill(null, null, "a@b.com"), prefill)
    }

    @Test
    fun blankNumberOrAddressOffersNothing() {
        assertNull(ContactSaveLogic.prefillFor(ScanContent.Phone("tel:", "")))
        assertNull(ContactSaveLogic.prefillFor(ScanContent.Phone("tel:", "  ")))
        assertNull(
            ContactSaveLogic.prefillFor(ScanContent.Email("mailto:", "", null, null))
        )
    }

    @Test
    fun otherTypesOfferNothing() {
        assertNull(
            ContactSaveLogic.prefillFor(ScanContent.Sms("smsto:1", "1", "hi"))
        )
        assertNull(
            ContactSaveLogic.prefillFor(
                ScanContent.Contact("MECARD", "某人", listOf("1"), listOf("a@b.c"), null)
            )
        )
        assertNull(
            ContactSaveLogic.prefillFor(ScanContent.Url("https://a.com", "https://a.com"))
        )
        assertNull(
            ContactSaveLogic.prefillFor(
                ScanContent.Wifi("WIFI:", "ssid", "pw", "WPA", false)
            )
        )
        assertNull(
            ContactSaveLogic.prefillFor(ScanContent.Geo("geo:1,2", 1.0, 2.0, null))
        )
        assertNull(
            ContactSaveLogic.prefillFor(
                ScanContent.CalendarEvent("BEGIN:VEVENT", "會", null, null, null, null)
            )
        )
        assertNull(
            ContactSaveLogic.prefillFor(ScanContent.PlainText("你好", "QR_CODE"))
        )
    }
}
