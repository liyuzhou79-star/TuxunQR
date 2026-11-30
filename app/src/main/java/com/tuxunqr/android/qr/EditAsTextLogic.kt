package com.tuxunqr.android.qr

/**
 * "Edit it and make a new one" for scan results: which result
 * types can be carried into the create page's plain-text form for
 * editing. Only the types whose raw payload IS the whole content
 * (plain text and URLs — a 1D barcode's digits classify as plain
 * text too) qualify. The structured types (WiFi, contact, phone,
 * email, SMS, geo, calendar event) already have their own
 * field-by-field refill path through the history "make another
 * one" flow, so the result page does not offer a second, lossy
 * route for them. Pure JVM and unit-testable.
 */
object EditAsTextLogic {

    /** The text to prefill the create form with, or null when this
     *  result type has no edit-as-text action. */
    fun editableText(content: ScanContent): String? = when (content) {
        is ScanContent.PlainText -> content.raw
        is ScanContent.Url -> content.raw
        else -> null
    }
}
