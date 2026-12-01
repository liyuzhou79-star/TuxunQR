package com.tuxunqr.android

import com.google.zxing.BarcodeFormat
import com.tuxunqr.android.data.CreateDraft
import com.tuxunqr.android.data.CreateTemplate
import com.tuxunqr.android.data.CreateTemplates
import com.tuxunqr.android.qr.ImageSizeLogic
import com.tuxunqr.android.qr.QrCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.90: the 1D barcode height tier. The tier table, the pixel
 * math for every tier × save size, the draft field's old-data
 * compatibility, and encode→decode round trips at each tier's
 * native height.
 */
class BarcodeHeightTest {

    @Test
    fun tierTableAndNormalize() {
        assertEquals(
            listOf("SHORT", "STANDARD", "TALL"),
            ImageSizeLogic.HEIGHT_TIERS
        )
        assertEquals("STANDARD", ImageSizeLogic.DEFAULT_HEIGHT_TIER)
        assertEquals("SHORT", ImageSizeLogic.normalizeHeightTier("SHORT"))
        assertEquals("TALL", ImageSizeLogic.normalizeHeightTier("TALL"))
        assertEquals("STANDARD", ImageSizeLogic.normalizeHeightTier("HUGE"))
        assertEquals("STANDARD", ImageSizeLogic.normalizeHeightTier(""))
        assertEquals("STANDARD", ImageSizeLogic.normalizeHeightTier(null))
    }

    @Test
    fun oneDimensionalSetMatchesTheCreatableBarcodes() {
        for (format in listOf(
            "CODE_128", "CODE_39", "CODE_93", "EAN_13", "EAN_8",
            "UPC_A", "UPC_E", "ITF", "CODABAR"
        )) {
            assertTrue(format, ImageSizeLogic.isOneDimensional(format))
        }
        for (format in listOf("QR_CODE", "DATA_MATRIX", "AZTEC", "PDF_417")) {
            assertFalse(format, ImageSizeLogic.isOneDimensional(format))
        }
        assertFalse(ImageSizeLogic.isOneDimensional(null))
        assertFalse(ImageSizeLogic.isOneDimensional("RSS_14"))
    }

    @Test
    fun nativeHeightsPerTier() {
        assertEquals(240, ImageSizeLogic.nativeHeight("SHORT"))
        assertEquals(360, ImageSizeLogic.nativeHeight("STANDARD"))
        assertEquals(600, ImageSizeLogic.nativeHeight("TALL"))
        assertEquals(360, ImageSizeLogic.nativeHeight("bogus"))
        assertEquals(360, ImageSizeLogic.nativeHeight(null))
    }

    @Test
    fun targetDimensionsEveryTierEverySize() {
        // SHORT: height = size * 240 / 960.
        assertEquals(512 to 128, ImageSizeLogic.targetDimensions("CODE_128", 512, "SHORT"))
        assertEquals(1024 to 256, ImageSizeLogic.targetDimensions("CODE_128", 1024, "SHORT"))
        assertEquals(2048 to 512, ImageSizeLogic.targetDimensions("CODE_128", 2048, "SHORT"))
        // STANDARD: the historical ratio, size * 360 / 960.
        assertEquals(512 to 192, ImageSizeLogic.targetDimensions("CODE_128", 512, "STANDARD"))
        assertEquals(1024 to 384, ImageSizeLogic.targetDimensions("CODE_128", 1024, "STANDARD"))
        assertEquals(2048 to 768, ImageSizeLogic.targetDimensions("CODE_128", 2048, "STANDARD"))
        // TALL: height = size * 600 / 960.
        assertEquals(512 to 320, ImageSizeLogic.targetDimensions("EAN_13", 512, "TALL"))
        assertEquals(1024 to 640, ImageSizeLogic.targetDimensions("EAN_13", 1024, "TALL"))
        assertEquals(2048 to 1280, ImageSizeLogic.targetDimensions("EAN_13", 2048, "TALL"))
    }

    @Test
    fun standardTierEqualsTheLegacyTwoArgCall() {
        for (format in listOf("CODE_128", "ITF", "CODABAR")) {
            for (size in ImageSizeLogic.CHOICES) {
                assertEquals(
                    ImageSizeLogic.targetDimensions(format, size),
                    ImageSizeLogic.targetDimensions(format, size, "STANDARD")
                )
            }
        }
    }

    @Test
    fun tierNeverTouchesQrOrOther2dFormats() {
        for (tier in ImageSizeLogic.HEIGHT_TIERS) {
            assertEquals(1024 to 1024, ImageSizeLogic.targetDimensions("QR_CODE", 1024, tier))
            assertEquals(512 to 512, ImageSizeLogic.targetDimensions("QR_CODE", 512, tier))
            // Non-1D 2D formats ignore the tier too. Their sizes
            // follow the native aspect since v1.0.129 (square
            // formats square, PDF417 2:1); before that they were
            // squeezed to the 1D ratio — the save bug that made
            // saved noise/Data Matrix/Aztec images unreadable.
            assertEquals(1024 to 1024, ImageSizeLogic.targetDimensions("DATA_MATRIX", 1024, tier))
            assertEquals(1024 to 512, ImageSizeLogic.targetDimensions("PDF_417", 1024, tier))
            assertEquals(512 to 512, ImageSizeLogic.targetDimensions("AZTEC", 512, tier))
        }
    }

    @Test
    fun draftFieldCompatibility() {
        // Default tier: the key is not written at all, so a default
        // draft serializes exactly like a pre-v1.0.90 one.
        val defaultJson = CreateDraft().toJson()
        assertFalse(defaultJson.contains("barcodeHeight"))
        assertEquals(
            CreateDraft(),
            CreateDraft.fromJson(defaultJson)
        )
        // Non-default tiers round-trip.
        for (tier in listOf("SHORT", "TALL")) {
            val draft = CreateDraft(barcodeHeight = tier)
            assertTrue(draft.toJson().contains("\"barcodeHeight\":\"$tier\""))
            assertEquals(draft, CreateDraft.fromJson(draft.toJson()))
        }
        // Old JSON without the key, and a bad value, both land on
        // the standard tier without losing anything else.
        val old = CreateDraft.fromJson("""{"type":"BARCODE","barcodeInput":"123"}""")
        assertEquals("STANDARD", old?.barcodeHeight)
        assertEquals("123", old?.barcodeInput)
        val bad = CreateDraft.fromJson("""{"barcodeHeight":"HUGE"}""")
        assertEquals("STANDARD", bad?.barcodeHeight)
    }

    @Test
    fun templateCarriesTheTier() {
        val template = CreateTemplate(
            id = 7L,
            name = "條碼 · 123",
            draft = CreateDraft(
                type = "BARCODE",
                barcodeInput = "123456",
                barcodeHeight = "TALL"
            )
        )
        val restored = CreateTemplates.listFromJson(
            CreateTemplates.listToJson(listOf(template))
        )
        assertEquals(1, restored.size)
        assertEquals("TALL", restored[0].draft.barcodeHeight)
    }

    @Test
    fun roundTripAtEveryTierHeight() {
        for (tier in ImageSizeLogic.HEIGHT_TIERS) {
            val height = ImageSizeLogic.nativeHeight(tier)
            val code128 = QrCodec.encodeBarcodeMatrix(
                "TuxunQR-123", BarcodeFormat.CODE_128, 960, height
            )
            assertEquals(960, code128.width)
            assertEquals(height, code128.height)
            val decoded128 = QrCodec.decodeFromPixels(
                QrCodec.matrixToPixels(code128), code128.width, code128.height
            )
            assertEquals("TuxunQR-123", decoded128?.text)
            assertEquals("CODE_128", decoded128?.format)

            val ean = QrCodec.encodeBarcodeMatrix(
                "6901234567892", BarcodeFormat.EAN_13, 960, height
            )
            assertEquals(height, ean.height)
            val decodedEan = QrCodec.decodeFromPixels(
                QrCodec.matrixToPixels(ean), ean.width, ean.height
            )
            assertEquals("6901234567892", decodedEan?.text)
            assertEquals("EAN_13", decodedEan?.format)
        }
    }
}
