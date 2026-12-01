package com.tuxunqr.android

import com.tuxunqr.android.qr.ContactSaveLogic
import com.tuxunqr.android.qr.ResultCardLogic
import com.tuxunqr.android.qr.ScanContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.56 result-action audit pins: the fixes the audit found
 * (contact rows beyond the first phone/email, GS1 rows on the
 * image card) plus the page/card field parity for every
 * structured type, so the two surfaces cannot drift apart again
 * without a red test.
 */
class ResultActionAuditTest {

    // ---------- additional contact rows ----------

    @Test
    fun extraPhonesEmailsAndWebsiteBecomeRows() {
        val contact = ScanContent.Contact(
            raw = "MECARD", name = "某人",
            phones = listOf("111", "222"), emails = listOf("a@b.c", "d@e.f"),
            org = null, address = null, url = "https://a.com", note = null
        )
        assertEquals(
            listOf(
                ContactSaveLogic.ExtraRow(ContactSaveLogic.RowKind.PHONE, "222"),
                ContactSaveLogic.ExtraRow(ContactSaveLogic.RowKind.EMAIL, "d@e.f"),
                ContactSaveLogic.ExtraRow(ContactSaveLogic.RowKind.WEBSITE, "https://a.com")
            ),
            ContactSaveLogic.additionalRows(contact)
        )
    }

    @Test
    fun singlePhoneEmailCardRowsMatchOldBehaviour() {
        val withUrl = ScanContent.Contact(
            "MECARD", "某人", listOf("111"), listOf("a@b.c"), null,
            url = "https://a.com"
        )
        assertEquals(
            listOf(
                ContactSaveLogic.ExtraRow(
                    ContactSaveLogic.RowKind.WEBSITE, "https://a.com"
                )
            ),
            ContactSaveLogic.additionalRows(withUrl)
        )
        val bare = ScanContent.Contact(
            "MECARD", "某人", listOf("111"), listOf("a@b.c"), null
        )
        assertTrue(ContactSaveLogic.additionalRows(bare).isEmpty())
        val blanks = ScanContent.Contact(
            "MECARD", "某人", listOf("111", " "), listOf("a@b.c", ""), null,
            url = " "
        )
        assertTrue(ContactSaveLogic.additionalRows(blanks).isEmpty())
    }

    // ---------- GS1 rows on the image card ----------

    @Test
    fun productBarcodeCardCarriesRegistrationPlace() {
        val model = ResultCardLogic.build(
            ScanContent.PlainText("6901234567890", "EAN_13"), "EAN_13", 0L
        )
        // v1.0.76: the check-digit row rides after the GS1 rows.
        // This fixture's last digit is not the GS1 check digit
        // (should be 2), so the row truthfully says so.
        assertEquals(
            listOf(
                "條碼註冊地" to "中國",
                "校驗位" to "對不上，可能是誤讀（正確應為 2）"
            ),
            model.fields
        )
        // The body stays the raw digits and is not duplicated.
        assertEquals("6901234567890", model.body)
        assertNull(model.rawText)
    }

    @Test
    fun bookBarcodeCardCarriesSpecialKind() {
        val model = ResultCardLogic.build(
            ScanContent.PlainText("9787111111111", "EAN_13"), "EAN_13", 0L
        )
        // v1.0.76: check-digit row appended (this fixture's
        // check digit should be 5, not 1).
        assertEquals(
            listOf(
                "條碼種類" to "圖書（ISBN）",
                "校驗位" to "對不上，可能是誤讀（正確應為 5）"
            ),
            model.fields
        )
    }

    @Test
    fun plainTextCardHasNoGs1RowsAndNoteComesAfterGs1() {
        val plain = ResultCardLogic.build(
            ScanContent.PlainText("你好世界", "QR_CODE"), "QR_CODE", 0L
        )
        assertTrue(plain.fields.isEmpty())
        val noted = ResultCardLogic.build(
            ScanContent.PlainText("6901234567890", "EAN_13"), "EAN_13", 0L,
            entryNote = "超市的"
        )
        // The note stays last; the v1.0.76 check-digit row sits
        // with the other GS1 rows, before it.
        assertEquals(
            listOf(
                "條碼註冊地" to "中國",
                "校驗位" to "對不上，可能是誤讀（正確應為 2）",
                "備註" to "超市的"
            ),
            noted.fields
        )
    }

    // ---------- page/card field parity ----------

    private fun labels(content: ScanContent, format: String? = null) =
        ResultCardLogic.build(content, format, 0L).fields.map { it.first }

    @Test
    fun cardFieldLabelsMatchResultPage() {
        assertEquals(
            listOf("名稱", "密碼", "加密"),
            labels(ScanContent.Wifi("WIFI:", "ssid", "pw", "WPA", false))
        )
        assertEquals(
            listOf("姓名", "電話", "電話", "郵箱", "公司", "地址", "網址", "備註"),
            labels(
                ScanContent.Contact(
                    "MECARD", "某人", listOf("1", "2"), listOf("a@b.c"), "公司",
                    address = "地址", url = "https://a.com", note = "記事"
                )
            )
        )
        assertEquals(
            listOf("號碼"),
            labels(ScanContent.Phone("tel:1", "1"))
        )
        assertEquals(
            listOf("郵箱", "主題", "正文"),
            labels(ScanContent.Email("mailto:", "a@b.c", "題", "文"))
        )
        assertEquals(
            listOf("號碼", "內容"),
            labels(ScanContent.Sms("smsto:1", "1", "文"))
        )
        assertEquals(
            listOf("緯度", "經度", "地點"),
            labels(ScanContent.Geo("geo:1,2?q=x", 1.0, 2.0, "x"))
        )
        assertEquals(
            listOf("標題", "開始", "結束", "地點", "備註"),
            labels(
                ScanContent.CalendarEvent(
                    "BEGIN:VEVENT", "會", 1000L, 2000L, "室", "述"
                )
            )
        )
        assertEquals(
            listOf("標題", "時間", "開始日期", "結束日期", "地點", "備註"),
            labels(
                ScanContent.CalendarEvent(
                    "BEGIN:VEVENT", "節", 1_798_156_800_000L,
                    1_798_156_800_000L + 172_800_000L, "家", "述", allDay = true
                )
            )
        )
    }
}
