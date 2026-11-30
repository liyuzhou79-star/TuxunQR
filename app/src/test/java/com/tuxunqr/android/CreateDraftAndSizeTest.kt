package com.tuxunqr.android

import com.tuxunqr.android.data.CreateDraft
import com.tuxunqr.android.qr.ImageSizeLogic
import com.tuxunqr.android.util.FileNames
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CreateDraftAndSizeTest {

    @Test
    fun sizeChoicesAndNormalize() {
        assertEquals(listOf(512, 1024, 2048), ImageSizeLogic.CHOICES)
        assertEquals(1024, ImageSizeLogic.normalize(1024))
        assertEquals(512, ImageSizeLogic.normalize(512))
        assertEquals(1024, ImageSizeLogic.normalize(999))
        assertEquals(1024, ImageSizeLogic.normalize(0))
    }

    @Test
    fun targetDimensionsQrSquareBarcodeKeepsAspect() {
        assertEquals(512 to 512, ImageSizeLogic.targetDimensions("QR_CODE", 512))
        assertEquals(2048 to 2048, ImageSizeLogic.targetDimensions("QR_CODE", 2048))
        // 1024 wide barcode: 1024 * 360 / 960 = 384 high.
        assertEquals(1024 to 384, ImageSizeLogic.targetDimensions("CODE_128", 1024))
        assertEquals(512 to 192, ImageSizeLogic.targetDimensions("EAN_13", 512))
    }

    @Test
    fun draftRoundTripKeepsEveryField() {
        val draft = CreateDraft(
            type = "WIFI",
            text = "hello",
            url = "https://example.com",
            ssid = "HomeWiFi",
            wifiPassword = "secret",
            wifiSecurity = "WEP",
            name = "Zhang San",
            phone = "123",
            email = "a@b.c",
            org = "Org",
            telNumber = "456",
            mailAddress = "x@y.z",
            mailSubject = "Hi",
            smsNumber = "789",
            smsBody = "body",
            latitude = "31.2",
            longitude = "121.4",
            barcodeFormat = "EAN_13",
            barcodeInput = "4006381333931",
            batchMode = true,
            fgChoice = "BLUE",
            ecChoice = "H",
            centerIcon = true,
            saveSize = 2048
        )
        assertEquals(draft, CreateDraft.fromJson(draft.toJson()))
    }

    @Test
    fun draftDefaultsAndBadJson() {
        val empty = CreateDraft.fromJson("{}")
        assertEquals(CreateDraft(), empty)
        assertNull(CreateDraft.fromJson(null))
        assertNull(CreateDraft.fromJson(""))
        assertNull(CreateDraft.fromJson("not json"))
        assertNull(CreateDraft.fromJson("[1,2]"))
    }

    @Test
    fun batchFileNamesGetSuffixes() {
        val first = FileNames.codeImageFileName(1_700_000_000_000L)
        val second = FileNames.codeImageFileName(1_700_000_000_000L, 1)
        val third = FileNames.codeImageFileName(1_700_000_000_000L, 2)
        assertTrue(first.endsWith(".png"))
        assertEquals(first.removeSuffix(".png") + "-2.png", second)
        assertEquals(first.removeSuffix(".png") + "-3.png", third)
    }
}
