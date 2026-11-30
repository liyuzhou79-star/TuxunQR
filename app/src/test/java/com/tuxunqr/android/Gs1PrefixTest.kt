package com.tuxunqr.android

import com.tuxunqr.android.qr.Gs1Prefix
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * v1.0.36: GS1 prefix → registration place. Expected values are
 * read off GS1's published Company Prefix list, not guessed:
 * 680–681 & 690–699 GS1 China, 471 GS1 Chinese Taipei, 489 GS1
 * Hong Kong China, 450–459 & 490–499 GS1 Japan, 400–440 GS1
 * Germany, 001–019 / 030–039 / 060–139 GS1 US, 978–979 Bookland
 * (ISBN), 9790 ISMN, 977 ISSN.
 */
class Gs1PrefixTest {

    @Test
    fun chinaRanges() {
        assertEquals("中國", Gs1Prefix.registrationPlace("EAN_13", "6901234567892"))
        assertEquals("中國", Gs1Prefix.registrationPlace("EAN_13", "6991234567890"))
        assertEquals("中國", Gs1Prefix.registrationPlace("EAN_13", "6801234567895"))
        assertEquals("中國", Gs1Prefix.registrationPlace("EAN_13", "6811234567892"))
    }

    @Test
    fun typicalPlaces() {
        assertEquals("台灣", Gs1Prefix.registrationPlace("EAN_13", "4711234567896"))
        assertEquals("香港", Gs1Prefix.registrationPlace("EAN_13", "4891234567893"))
        assertEquals("日本", Gs1Prefix.registrationPlace("EAN_13", "4901234567894"))
        assertEquals("日本", Gs1Prefix.registrationPlace("EAN_13", "4501234567899"))
        assertEquals("德國", Gs1Prefix.registrationPlace("EAN_13", "4006381333931"))
        assertEquals("法國", Gs1Prefix.registrationPlace("EAN_13", "3012345678902"))
        assertEquals("英國", Gs1Prefix.registrationPlace("EAN_13", "5012345678900"))
        assertEquals("韓國", Gs1Prefix.registrationPlace("EAN_13", "8801234567899"))
    }

    @Test
    fun upcACarriesAnImpliedLeadingZero() {
        // The known GS1 example code: prefix is 003, not 036.
        assertEquals("美國", Gs1Prefix.registrationPlace("UPC_A", "036000291452"))
        assertEquals("美國", Gs1Prefix.registrationPlace("UPC_A", "614141234561"))
        // A leading 2 lands in 020–029: restricted circulation,
        // in-store numbers — no place is shown.
        assertNull(Gs1Prefix.registrationPlace("UPC_A", "212345678905"))
    }

    @Test
    fun ean8UsesTheSamePrefixTable() {
        assertEquals("日本", Gs1Prefix.registrationPlace("EAN_8", "49012345"))
        assertEquals("中國", Gs1Prefix.registrationPlace("EAN_8", "69012347"))
        // 960–969 is the GTIN-8 global-office range: no place.
        assertNull(Gs1Prefix.registrationPlace("EAN_8", "96385074"))
    }

    @Test
    fun booksAndSerialsAreSpecialKindsNotPlaces() {
        assertNull(Gs1Prefix.registrationPlace("EAN_13", "9780306406157"))
        assertEquals("圖書（ISBN）", Gs1Prefix.specialKind("EAN_13", "9780306406157"))
        assertEquals("圖書（ISBN）", Gs1Prefix.specialKind("EAN_13", "9791090636071"))
        assertEquals("樂譜（ISMN）", Gs1Prefix.specialKind("EAN_13", "9790012345678"))
        assertEquals("期刊（ISSN）", Gs1Prefix.specialKind("EAN_13", "9771234567898"))
        assertNull(Gs1Prefix.specialKind("EAN_13", "6901234567892"))
    }

    @Test
    fun reservedCouponAndDemoRangesShowNothing() {
        // 140–199 reserved by the Global Office.
        assertNull(Gs1Prefix.registrationPlace("EAN_13", "1501234567899"))
        // Coupons and refund receipts are not product registrations.
        assertNull(Gs1Prefix.registrationPlace("EAN_13", "9901234567896"))
        assertNull(Gs1Prefix.registrationPlace("EAN_13", "9801234567893"))
        // Demonstration range.
        assertNull(Gs1Prefix.registrationPlace("EAN_13", "9521234567897"))
    }

    @Test
    fun nonProductFormatsAndBadContentShowNothing() {
        assertNull(Gs1Prefix.registrationPlace("QR_CODE", "6901234567892"))
        assertNull(Gs1Prefix.registrationPlace("CODE_128", "6901234567892"))
        assertNull(Gs1Prefix.registrationPlace(null, "6901234567892"))
        assertNull(Gs1Prefix.registrationPlace("EAN_13", "690123"))
        assertNull(Gs1Prefix.registrationPlace("EAN_13", "69012345678a2"))
        assertNull(Gs1Prefix.registrationPlace("EAN_13", ""))
        assertNull(Gs1Prefix.specialKind("QR_CODE", "9780306406157"))
    }

    @Test
    fun historySuffixCombinesPlaceAndSpecial() {
        assertEquals("註冊地 中國", Gs1Prefix.historySuffix("EAN_13", "6901234567892"))
        assertEquals("圖書（ISBN）", Gs1Prefix.historySuffix("EAN_13", "9780306406157"))
        assertEquals("註冊地 美國", Gs1Prefix.historySuffix("UPC_A", "036000291452"))
        assertNull(Gs1Prefix.historySuffix("QR_CODE", "https://example.com"))
        assertNull(Gs1Prefix.historySuffix("EAN_13", "1501234567899"))
    }
}
