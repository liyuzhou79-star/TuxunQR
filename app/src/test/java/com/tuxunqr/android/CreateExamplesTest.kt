package com.tuxunqr.android

import com.tuxunqr.android.qr.BarcodeLogic
import com.tuxunqr.android.qr.BarcodeValidation
import com.tuxunqr.android.qr.CreateExamples
import com.tuxunqr.android.qr.CreateValidation
import com.tuxunqr.android.qr.EventTimeLogic
import com.tuxunqr.android.qr.QrBuilders
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** v1.0.40: every create type's example must be fillable and valid. */
class CreateExamplesTest {

    private val eventStart = "2026-12-08 10:00"
    private val eventEnd = "2026-12-08 11:00"
    private val types = listOf(
        "TEXT", "URL", "WIFI", "CONTACT", "PHONE",
        "EMAIL", "SMS", "LOCATION", "EVENT", "BARCODE"
    )

    private fun errors(type: String, fields: Map<String, String>): List<String> =
        CreateValidation.hintsFor(type, fields).filter { it.error }.map { it.message }

    @Test
    fun allTenTypesHaveExamplesWithPrimaryFieldFilled() {
        for (type in types) {
            val draft = CreateExamples.forType(type, eventStart, eventEnd)
            assertEquals(type, draft.type)
            val primary = when (type) {
                "URL" -> draft.url
                "WIFI" -> draft.ssid
                "CONTACT" -> draft.name
                "PHONE" -> draft.telNumber
                "EMAIL" -> draft.mailAddress
                "SMS" -> draft.smsNumber
                "LOCATION" -> draft.latitude + draft.longitude
                "EVENT" -> draft.eventTitle
                "BARCODE" -> draft.barcodeInput
                else -> draft.text
            }
            assertTrue("$type example primary field is blank", primary.isNotBlank())
        }
    }

    @Test
    fun unknownTypeFallsBackToTextExample() {
        val draft = CreateExamples.forType("WHATEVER", eventStart, eventEnd)
        assertEquals("TEXT", draft.type)
        assertTrue(draft.text.isNotBlank())
    }

    @Test
    fun wifiExamplePassesValidation() {
        val draft = CreateExamples.forType("WIFI", eventStart, eventEnd)
        assertTrue(
            errors(
                "WIFI",
                mapOf(
                    "wifiPassword" to draft.wifiPassword,
                    "wifiSecurity" to draft.wifiSecurity
                )
            ).isEmpty()
        )
        assertTrue(
            QrBuilders.buildWifi(draft.ssid, draft.wifiPassword, draft.wifiSecurity)
                .contains(draft.ssid)
        )
    }

    @Test
    fun contactPhoneEmailSmsExamplesPassShapeHints() {
        val contact = CreateExamples.forType("CONTACT", eventStart, eventEnd)
        assertTrue(
            errors(
                "CONTACT",
                mapOf("phone" to contact.phone, "email" to contact.email)
            ).isEmpty()
        )
        val phone = CreateExamples.forType("PHONE", eventStart, eventEnd)
        assertTrue(
            errors("PHONE", mapOf("telNumber" to phone.telNumber)).isEmpty()
        )
        val email = CreateExamples.forType("EMAIL", eventStart, eventEnd)
        assertTrue(
            errors("EMAIL", mapOf("mailAddress" to email.mailAddress)).isEmpty()
        )
        val sms = CreateExamples.forType("SMS", eventStart, eventEnd)
        assertTrue(
            errors("SMS", mapOf("smsNumber" to sms.smsNumber)).isEmpty()
        )
    }

    @Test
    fun urlExampleNormalisesToItself() {
        val draft = CreateExamples.forType("URL", eventStart, eventEnd)
        assertEquals(draft.url, QrBuilders.normalizeUrlInput(draft.url))
    }

    @Test
    fun locationExampleIsInRange() {
        val draft = CreateExamples.forType("LOCATION", eventStart, eventEnd)
        val lat = draft.latitude.toDouble()
        val lng = draft.longitude.toDouble()
        assertTrue(lat in -90.0..90.0)
        assertTrue(lng in -180.0..180.0)
    }

    @Test
    fun eventExampleParsesAndEndsAfterStart() {
        val draft = CreateExamples.forType("EVENT", eventStart, eventEnd)
        val start = EventTimeLogic.parse(draft.eventStart)
        val end = EventTimeLogic.parse(draft.eventEnd)
        assertTrue(start != null && end != null && end > start)
    }

    @Test
    fun barcodeExampleIsThePublicTestVectorAndValid() {
        val draft = CreateExamples.forType("BARCODE", eventStart, eventEnd)
        assertEquals("EAN_13", draft.barcodeFormat)
        assertEquals(CreateExamples.EAN13_TEST_VECTOR, draft.barcodeInput)
        val result = BarcodeLogic.validate(draft.barcodeFormat, draft.barcodeInput)
        assertTrue(result is BarcodeValidation.Ok)
        assertEquals(
            CreateExamples.EAN13_TEST_VECTOR,
            (result as BarcodeValidation.Ok).value
        )
    }

    @Test
    fun examplesLeaveAppearanceAtDefaults() {
        // The page keeps the user's current appearance picks; the
        // example draft must not smuggle in its own.
        for (type in types) {
            val draft = CreateExamples.forType(type, eventStart, eventEnd)
            assertEquals("THEME", draft.fgChoice)
            assertEquals("M", draft.ecChoice)
            assertEquals(false, draft.centerIcon)
            assertEquals(1024, draft.saveSize)
            assertEquals(false, draft.batchMode)
        }
    }
}
