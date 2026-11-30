package com.tuxunqr.android

import com.tuxunqr.android.qr.CreateValidation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CreateValidationTest {

    private fun hints(type: String, vararg fields: Pair<String, String>) =
        CreateValidation.hintsFor(type, mapOf(*fields))

    @Test
    fun urlBlankGetsAutoHttpsInfo() {
        val result = hints("URL", "url" to "")
        assertEquals(1, result.size)
        assertEquals(false, result[0].error)
    }

    @Test
    fun urlWithSpacesIsAnError() {
        val result = hints("URL", "url" to "exa mple.com")
        assertEquals(1, result.size)
        assertTrue(result[0].error)
    }

    @Test
    fun plainDomainUrlHasNoHint() {
        assertTrue(hints("URL", "url" to "example.com").isEmpty())
        assertTrue(hints("URL", "url" to "https://example.com").isEmpty())
    }

    @Test
    fun wpaShortPasswordBlocks() {
        val result = hints(
            "WIFI", "wifiSecurity" to "WPA", "wifiPassword" to "1234567"
        )
        assertEquals(1, result.size)
        assertTrue(result[0].error)
        assertTrue(
            hints(
                "WIFI", "wifiSecurity" to "WPA", "wifiPassword" to "12345678"
            ).isEmpty()
        )
        // No password at all is fine (open network under WPA label
        // is the user's call; nothing misleading is generated).
        assertTrue(
            hints(
                "WIFI", "wifiSecurity" to "WPA", "wifiPassword" to ""
            ).isEmpty()
        )
    }

    @Test
    fun nopassWithPasswordBlocks() {
        val result = hints(
            "WIFI", "wifiSecurity" to "nopass", "wifiPassword" to "secret"
        )
        assertEquals(1, result.size)
        assertTrue(result[0].error)
    }

    @Test
    fun wepOddLengthIsInfoOnly() {
        val result = hints(
            "WIFI", "wifiSecurity" to "WEP", "wifiPassword" to "abcd"
        )
        assertEquals(1, result.size)
        assertEquals(false, result[0].error)
        assertTrue(
            hints(
                "WIFI", "wifiSecurity" to "WEP", "wifiPassword" to "abcde"
            ).isEmpty()
        )
    }

    @Test
    fun phoneShapes() {
        assertTrue(hints("PHONE", "telNumber" to "+86 138-0000-0000").isEmpty())
        assertTrue(hints("PHONE", "telNumber" to "").isEmpty())
        val bad = hints("PHONE", "telNumber" to "call-me")
        assertEquals(1, bad.size)
        assertTrue(bad[0].error)
        val short = hints("SMS", "smsNumber" to "12")
        assertEquals(1, short.size)
        assertTrue(short[0].error)
    }

    @Test
    fun emailShapes() {
        assertTrue(hints("EMAIL", "mailAddress" to "a@b.com").isEmpty())
        val bad = hints("EMAIL", "mailAddress" to "a@b")
        assertEquals(1, bad.size)
        assertTrue(bad[0].error)
        // Contact email is optional: blank is fine, malformed is not.
        assertTrue(hints("CONTACT", "email" to "", "phone" to "").isEmpty())
        val contactBad = hints("CONTACT", "email" to "nope", "phone" to "")
        assertEquals(1, contactBad.size)
        assertEquals("email", contactBad[0].field)
    }

    @Test
    fun otherTypesHaveNoHints() {
        assertTrue(hints("TEXT", "text" to "anything").isEmpty())
        assertTrue(hints("BARCODE", "barcodeInput" to "x").isEmpty())
        assertTrue(hints("EVENT", "eventTitle" to "x").isEmpty())
    }
}
