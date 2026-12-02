package com.tuxunqr.android.data

import com.tuxunqr.android.qr.ImageSizeLogic
import org.json.JSONObject

/**
 * The create page's form draft: every input field, kept locally so
 * leaving the page and coming back does not lose typed content.
 * JSON round-trip is pure JVM and unit-testable; a broken stored
 * draft parses to null and the page simply starts empty.
 */
data class CreateDraft(
    val type: String = "TEXT",
    val text: String = "",
    val url: String = "",
    val ssid: String = "",
    val wifiPassword: String = "",
    val wifiSecurity: String = "WPA",
    val name: String = "",
    val phone: String = "",
    val email: String = "",
    val org: String = "",
    val contactAddress: String = "",
    val contactUrl: String = "",
    val contactNote: String = "",
    val telNumber: String = "",
    val mailAddress: String = "",
    val mailSubject: String = "",
    val smsNumber: String = "",
    val smsBody: String = "",
    val latitude: String = "",
    val longitude: String = "",
    val eventTitle: String = "",
    val eventStart: String = "",
    val eventEnd: String = "",
    val eventLocation: String = "",
    val eventDescription: String = "",
    val barcodeFormat: String = "CODE_128",
    val barcodeInput: String = "",
    /** Form fields added in v1.0.164 (the five the form could
     *  not express before); all default to the pre-v1.0.164
     *  behaviour, and serialize only when non-default. */
    val mailBody: String = "",
    val phone2: String = "",
    val geoQuery: String = "",
    val wifiHidden: Boolean = false,
    val eventAllDay: Boolean = false,
    val batchMode: Boolean = false,
    val fgChoice: String = "THEME",
    val ecChoice: String = "M",
    val centerIcon: Boolean = false,
    val saveSize: Int = 1024,
    /** 1D barcode image height tier (v1.0.90); see ImageSizeLogic. */
    val barcodeHeight: String = ImageSizeLogic.DEFAULT_HEIGHT_TIER
) {
    fun toJson(): String = JSONObject().apply {
        put("type", type)
        put("text", text)
        put("url", url)
        put("ssid", ssid)
        put("wifiPassword", wifiPassword)
        put("wifiSecurity", wifiSecurity)
        put("name", name)
        put("phone", phone)
        put("email", email)
        put("org", org)
        put("contactAddress", contactAddress)
        put("contactUrl", contactUrl)
        put("contactNote", contactNote)
        put("telNumber", telNumber)
        put("mailAddress", mailAddress)
        put("mailSubject", mailSubject)
        put("smsNumber", smsNumber)
        put("smsBody", smsBody)
        put("latitude", latitude)
        put("longitude", longitude)
        put("eventTitle", eventTitle)
        put("eventStart", eventStart)
        put("eventEnd", eventEnd)
        put("eventLocation", eventLocation)
        put("eventDescription", eventDescription)
        put("barcodeFormat", barcodeFormat)
        put("barcodeInput", barcodeInput)
        put("batchMode", batchMode)
        put("fgChoice", fgChoice)
        put("ecChoice", ecChoice)
        put("centerIcon", centerIcon)
        put("saveSize", saveSize)
        // Written only when non-default, so a default draft keeps
        // the exact pre-v1.0.90 serialized shape (same convention
        // as the history note/pinned fields).
        if (barcodeHeight != ImageSizeLogic.DEFAULT_HEIGHT_TIER) {
            put("barcodeHeight", barcodeHeight)
        }
        // Same convention for the v1.0.164 fields: written only
        // when non-default, so a default draft keeps the exact
        // pre-v1.0.164 serialized shape and old drafts (which
        // lack the keys) read back with these defaults.
        if (mailBody.isNotEmpty()) put("mailBody", mailBody)
        if (phone2.isNotEmpty()) put("phone2", phone2)
        if (geoQuery.isNotEmpty()) put("geoQuery", geoQuery)
        if (wifiHidden) put("wifiHidden", true)
        if (eventAllDay) put("eventAllDay", true)
    }.toString()

    companion object {
        fun fromJson(text: String?): CreateDraft? {
            if (text.isNullOrBlank()) return null
            return try {
                val obj = JSONObject(text)
                CreateDraft(
                    type = obj.optString("type", "TEXT"),
                    text = obj.optString("text", ""),
                    url = obj.optString("url", ""),
                    ssid = obj.optString("ssid", ""),
                    wifiPassword = obj.optString("wifiPassword", ""),
                    wifiSecurity = obj.optString("wifiSecurity", "WPA"),
                    name = obj.optString("name", ""),
                    phone = obj.optString("phone", ""),
                    email = obj.optString("email", ""),
                    org = obj.optString("org", ""),
                    contactAddress = obj.optString("contactAddress", ""),
                    contactUrl = obj.optString("contactUrl", ""),
                    contactNote = obj.optString("contactNote", ""),
                    telNumber = obj.optString("telNumber", ""),
                    mailAddress = obj.optString("mailAddress", ""),
                    mailSubject = obj.optString("mailSubject", ""),
                    smsNumber = obj.optString("smsNumber", ""),
                    smsBody = obj.optString("smsBody", ""),
                    latitude = obj.optString("latitude", ""),
                    longitude = obj.optString("longitude", ""),
                    eventTitle = obj.optString("eventTitle", ""),
                    eventStart = obj.optString("eventStart", ""),
                    eventEnd = obj.optString("eventEnd", ""),
                    eventLocation = obj.optString("eventLocation", ""),
                    eventDescription = obj.optString("eventDescription", ""),
                    barcodeFormat = obj.optString("barcodeFormat", "CODE_128"),
                    barcodeInput = obj.optString("barcodeInput", ""),
                    mailBody = obj.optString("mailBody", ""),
                    phone2 = obj.optString("phone2", ""),
                    geoQuery = obj.optString("geoQuery", ""),
                    wifiHidden = obj.optBoolean("wifiHidden", false),
                    eventAllDay = obj.optBoolean("eventAllDay", false),
                    batchMode = obj.optBoolean("batchMode", false),
                    fgChoice = obj.optString("fgChoice", "THEME"),
                    ecChoice = obj.optString("ecChoice", "M"),
                    centerIcon = obj.optBoolean("centerIcon", false),
                    saveSize = obj.optInt("saveSize", 1024),
                    barcodeHeight = ImageSizeLogic.normalizeHeightTier(
                        obj.optString("barcodeHeight", "")
                    )
                )
            } catch (e: Exception) {
                null
            }
        }
    }
}
