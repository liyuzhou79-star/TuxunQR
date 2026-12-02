package com.tuxunqr.android.qr

import com.tuxunqr.android.data.CreateDraft

/**
 * "Make another one" for history creations: a history entry only
 * stores the finished payload, so this parses the payload back
 * into create-page form fields. The classification is the same
 * [classifyContent] the result page uses, so whatever a payload
 * meant when it was scanned is what the form is refilled with.
 * Pure JVM and unit-testable.
 */
object RecreateLogic {

    fun draftFromPayload(content: String, format: String?): CreateDraft {
        // A 1D barcode creation goes straight back to the barcode
        // form with its format and digits.
        if (format != null && format != "QR_CODE") {
            return CreateDraft(
                type = "BARCODE",
                barcodeFormat = format,
                barcodeInput = content
            )
        }
        return when (val parsed = classifyContent(content, format)) {
            is ScanContent.Wifi -> CreateDraft(
                type = "WIFI",
                ssid = parsed.ssid,
                wifiPassword = parsed.password ?: "",
                wifiSecurity = parsed.security,
                wifiHidden = parsed.hidden
            )
            is ScanContent.Contact -> CreateDraft(
                type = "CONTACT",
                name = parsed.name,
                phone = parsed.phones.firstOrNull() ?: "",
                phone2 = parsed.phones.getOrNull(1) ?: "",
                email = parsed.emails.firstOrNull() ?: "",
                org = parsed.org ?: "",
                contactAddress = parsed.address ?: "",
                contactUrl = parsed.url ?: "",
                contactNote = parsed.note ?: ""
            )
            is ScanContent.Phone -> CreateDraft(
                type = "PHONE",
                telNumber = parsed.number
            )
            is ScanContent.Email -> CreateDraft(
                type = "EMAIL",
                mailAddress = parsed.address,
                mailSubject = parsed.subject ?: "",
                mailBody = parsed.body ?: ""
            )
            is ScanContent.Sms -> CreateDraft(
                type = "SMS",
                smsNumber = parsed.number,
                smsBody = parsed.body ?: ""
            )
            is ScanContent.Geo -> CreateDraft(
                type = "LOCATION",
                latitude = parsed.latitude.toString(),
                longitude = parsed.longitude.toString(),
                geoQuery = parsed.query ?: ""
            )
            is ScanContent.CalendarEvent -> if (parsed.allDay) {
                // All-day refill: ZXing read the payload's dates
                // as UTC midnights, so the form texts name the
                // UTC dates (see EventTimeLogic.utcDateFormText)
                // and the end text names the LAST covered day —
                // the payload's end is exclusive, one day later.
                // A same-day or missing end stays blank, which
                // the form reads as a single-day event.
                CreateDraft(
                    type = "EVENT",
                    eventTitle = parsed.title,
                    eventAllDay = true,
                    eventStart = parsed.beginMs
                        ?.let { EventTimeLogic.utcDateFormText(it) } ?: "",
                    eventEnd = if (
                        parsed.beginMs != null && parsed.endMs != null &&
                        parsed.endMs > parsed.beginMs
                    ) {
                        EventTimeLogic.utcDateFormText(
                            parsed.endMs - CalendarInsertLogic.DAY_MS
                        )
                    } else {
                        ""
                    },
                    eventLocation = parsed.location ?: "",
                    eventDescription = parsed.description ?: ""
                )
            } else {
                CreateDraft(
                    type = "EVENT",
                    eventTitle = parsed.title,
                    eventStart = parsed.beginMs
                        ?.let { EventTimeLogic.format(it) } ?: "",
                    eventEnd = parsed.endMs
                        ?.let { EventTimeLogic.format(it) } ?: "",
                    eventLocation = parsed.location ?: "",
                    eventDescription = parsed.description ?: ""
                )
            }
            is ScanContent.Url -> CreateDraft(
                type = "URL",
                url = parsed.url
            )
            // Anything unrecognised has no dedicated form; the
            // raw text form reproduces the payload exactly, so
            // nothing is ever lost.
            else -> CreateDraft(type = "TEXT", text = content)
        }
    }
}
