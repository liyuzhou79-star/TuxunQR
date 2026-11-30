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
                wifiSecurity = parsed.security
            )
            is ScanContent.Contact -> CreateDraft(
                type = "CONTACT",
                name = parsed.name,
                phone = parsed.phones.firstOrNull() ?: "",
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
                mailSubject = parsed.subject ?: ""
            )
            is ScanContent.Sms -> CreateDraft(
                type = "SMS",
                smsNumber = parsed.number,
                smsBody = parsed.body ?: ""
            )
            is ScanContent.Geo -> CreateDraft(
                type = "LOCATION",
                latitude = parsed.latitude.toString(),
                longitude = parsed.longitude.toString()
            )
            is ScanContent.CalendarEvent -> CreateDraft(
                type = "EVENT",
                eventTitle = parsed.title,
                eventStart = parsed.beginMs
                    ?.let { EventTimeLogic.format(it) } ?: "",
                eventEnd = parsed.endMs
                    ?.let { EventTimeLogic.format(it) } ?: "",
                eventLocation = parsed.location ?: "",
                eventDescription = parsed.description ?: ""
            )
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
