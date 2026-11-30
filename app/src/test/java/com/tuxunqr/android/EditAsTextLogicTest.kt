package com.tuxunqr.android

import com.tuxunqr.android.qr.EditAsTextLogic
import com.tuxunqr.android.qr.ScanContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * v1.0.48: which scan results get the result page's
 * "edit it and make a new one" action — plain text and URLs
 * only, carrying their raw payload verbatim into the create
 * page's text form.
 */
class EditAsTextLogicTest {

    @Test
    fun plainTextIsEditableWithRawVerbatim() {
        val content = ScanContent.PlainText("hello world", "QR_CODE")
        assertEquals("hello world", EditAsTextLogic.editableText(content))
    }

    @Test
    fun multiLinePlainTextKeepsEveryLine() {
        val raw = "第一行\n第二行\n\n第四行"
        val content = ScanContent.PlainText(raw, "QR_CODE")
        assertEquals(raw, EditAsTextLogic.editableText(content))
    }

    @Test
    fun barcodeDigitsClassifyAsPlainTextAndAreEditable() {
        // A 1D product barcode's payload is its digits, classified
        // as plain text — editing them into a QR is legitimate.
        val content = ScanContent.PlainText("6901234567892", "EAN_13")
        assertEquals("6901234567892", EditAsTextLogic.editableText(content))
    }

    @Test
    fun urlIsEditableWithTheFullPayload() {
        val content = ScanContent.Url(
            "https://example.com/a?b=1", "https://example.com/a?b=1"
        )
        assertEquals(
            "https://example.com/a?b=1",
            EditAsTextLogic.editableText(content)
        )
    }

    @Test
    fun structuredTypesHaveNoEditAsText() {
        assertNull(
            EditAsTextLogic.editableText(
                ScanContent.Wifi("WIFI:S:x;;", "x", null, "nopass", false)
            )
        )
        assertNull(
            EditAsTextLogic.editableText(
                ScanContent.Contact(
                    "BEGIN:VCARD", "張三", listOf("123"), emptyList(), null
                )
            )
        )
        assertNull(
            EditAsTextLogic.editableText(
                ScanContent.Phone("tel:123", "123")
            )
        )
        assertNull(
            EditAsTextLogic.editableText(
                ScanContent.Email("mailto:a@b.c", "a@b.c", null, null)
            )
        )
        assertNull(
            EditAsTextLogic.editableText(
                ScanContent.Sms("SMSTO:123", "123", null)
            )
        )
        assertNull(
            EditAsTextLogic.editableText(
                ScanContent.Geo("geo:1,2", 1.0, 2.0, null)
            )
        )
        assertNull(
            EditAsTextLogic.editableText(
                ScanContent.CalendarEvent(
                    "BEGIN:VEVENT", "會", null, null, null, null
                )
            )
        )
    }
}
