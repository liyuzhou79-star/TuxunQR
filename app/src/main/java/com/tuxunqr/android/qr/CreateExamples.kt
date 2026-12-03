package com.tuxunqr.android.qr

import com.tuxunqr.android.data.tr
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.CreateDraft

/**
 * One ready-to-generate example per create type, behind the create
 * page's 「填入範例」 button. Every example is real-shaped and
 * passes the type's own validation, so a first-time user can tap
 * generate immediately and then edit the fields into their own
 * content. Kept in one place so the wording stays consistent.
 *
 * Examples never touch the appearance fields (colours, error
 * correction, centre icon, save size): the returned draft carries
 * the defaults there and the page keeps the user's current picks.
 */
object CreateExamples {

    /** Public GS1 test vector for EAN-13 (check digit included). */
    const val EAN13_TEST_VECTOR = "4006381333931"

    /**
     * The example draft for [typeName] (a CreateType name).
     * [eventStart]/[eventEnd] are the pre-formatted local time
     * texts for the calendar-event example — the page computes
     * them from today's date so the example is never in the past.
     * Unknown type names fall back to the text example.
     */
    fun forType(
        typeName: String,
        eventStart: String,
        eventEnd: String,
        language: String = LanguageLogic.TRADITIONAL
    ): CreateDraft =
        when (typeName) {
            "URL" -> CreateDraft(
                type = "URL",
                url = "https://github.com/liyuzhou79-star/TuxunQR"
            )
            "WIFI" -> CreateDraft(
                type = "WIFI",
                ssid = "ExampleHome",
                wifiPassword = "example123",
                wifiSecurity = "WPA"
            )
            "CONTACT" -> CreateDraft(
                type = "CONTACT",
                name = tr("範例 · 小明", language),
                phone = "0912-345-678",
                email = "ming@example.com",
                org = tr("範例公司", language)
            )
            "PHONE" -> CreateDraft(
                type = "PHONE",
                telNumber = "0912-345-678"
            )
            "EMAIL" -> CreateDraft(
                type = "EMAIL",
                mailAddress = "hello@example.com",
                mailSubject = tr("範例主題", language)
            )
            "SMS" -> CreateDraft(
                type = "SMS",
                smsNumber = "0912-345-678",
                smsBody = tr("這是一條範例短信內容。", language)
            )
            "LOCATION" -> CreateDraft(
                type = "LOCATION",
                latitude = "31.2304",
                longitude = "121.4737"
            )
            "EVENT" -> CreateDraft(
                type = "EVENT",
                eventTitle = tr("範例活動", language),
                eventStart = eventStart,
                eventEnd = eventEnd,
                eventLocation = tr("範例地點", language),
                eventDescription = tr("這是一個範例事件，改成你自己的安排。", language)
            )
            "BARCODE" -> CreateDraft(
                type = "BARCODE",
                barcodeFormat = "EAN_13",
                barcodeInput = EAN13_TEST_VECTOR
            )
            else -> CreateDraft(
                type = "TEXT",
                text = tr("你好，這是 TuxunQR 的範例文字，改成你自己的內容就能生成。", language)
            )
        }
}
