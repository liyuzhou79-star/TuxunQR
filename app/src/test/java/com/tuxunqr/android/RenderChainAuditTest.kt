package com.tuxunqr.android

import com.google.zxing.BarcodeFormat
import com.tuxunqr.android.qr.ImageSizeLogic
import com.tuxunqr.android.qr.PrintLayoutLogic
import com.tuxunqr.android.qr.QrCodec
import com.tuxunqr.android.widget.WidgetLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.92 audit pins for the two chains the last two versions
 * touched: the barcode height tiers (preview / save / share /
 * print) and the four straight-to-page entries (widgets +
 * shortcuts). Pure-logic level: the Android call sites were
 * checked one by one against this arithmetic — the preview renders
 * at nativeHeight(tier), saves scale to targetDimensions(tier),
 * shares ride one of those two bitmaps, and print fits the saved
 * bitmap by its own aspect.
 */
class RenderChainAuditTest {

    private val oneDFormats = listOf(
        "CODE_128", "CODE_39", "CODE_93", "EAN_13", "EAN_8",
        "UPC_A", "UPC_E", "ITF", "CODABAR"
    )

    @Test
    fun saveScalingPreservesTheTierAspectExactly() {
        // The save/scale step must not drift the tier's aspect by a
        // single pixel: height × 960 == size × nativeHeight(tier)
        // as an exact integer identity, for every tier and size.
        for (tier in ImageSizeLogic.HEIGHT_TIERS) {
            for (format in oneDFormats) {
                for (size in ImageSizeLogic.CHOICES) {
                    val dims = ImageSizeLogic.targetDimensions(format, size, tier)
                    assertEquals("width $format $tier $size", size, dims.first)
                    assertEquals(
                        "aspect $format $tier $size",
                        size * ImageSizeLogic.nativeHeight(tier),
                        dims.second * ImageSizeLogic.BARCODE_NATIVE_WIDTH
                    )
                }
            }
        }
    }

    @Test
    fun qrStaysSquareAtPixelLevelAcrossTiers() {
        // The QR matrix itself is square…
        val matrix = QrCodec.encodeQrMatrix("https://example.com/audit")
        assertEquals(matrix.width, matrix.height)
        // …the save target is square at every tier and size…
        for (tier in ImageSizeLogic.HEIGHT_TIERS) {
            for (size in ImageSizeLogic.CHOICES) {
                val dims = ImageSizeLogic.targetDimensions("QR_CODE", size, tier)
                assertEquals("qr width $tier $size", size, dims.first)
                assertEquals("qr height $tier $size", dims.first, dims.second)
            }
        }
        // …and the other 2D formats render square matrices whose
        // save targets ignore the tier entirely.
        for (format in listOf(BarcodeFormat.DATA_MATRIX, BarcodeFormat.AZTEC)) {
            val m = QrCodec.encodeMatrix("AUDIT-92", format, 480, 480)
            assertEquals("$format square", m.width, m.height)
        }
        for (format in listOf("DATA_MATRIX", "AZTEC", "PDF_417")) {
            val first = ImageSizeLogic.targetDimensions(
                format, 1024, ImageSizeLogic.HEIGHT_TIERS.first()
            )
            for (tier in ImageSizeLogic.HEIGHT_TIERS) {
                assertEquals(
                    "$format tier-free",
                    first,
                    ImageSizeLogic.targetDimensions(format, 1024, tier)
                )
            }
        }
    }

    @Test
    fun printFitKeepsTheTierAspectAndOrdersByTier() {
        // Print口径: the saved bitmap is fitted into the page by its
        // own aspect (uniform margin, centred, upscaling allowed),
        // so the tier reaches paper through the bitmap. A4 at 72dpi.
        val printedHeights = mutableListOf<Int>()
        for (tier in ImageSizeLogic.HEIGHT_TIERS) {
            val dims = ImageSizeLogic.targetDimensions("CODE_128", 1024, tier)
            val rect = PrintLayoutLogic.fit(
                pageWidth = 595, pageHeight = 842, margin = 36,
                bitmapWidth = dims.first, bitmapHeight = dims.second
            )
            assertTrue("fits width $tier", rect.width in 1..(595 - 72))
            assertTrue("fits height $tier", rect.height in 1..(842 - 72))
            // Aspect preserved up to integer rounding.
            val drift = kotlin.math.abs(
                rect.width * dims.second - rect.height * dims.first
            )
            assertTrue("aspect $tier drift $drift", drift <= maxOf(dims.first, dims.second))
            printedHeights += rect.height
        }
        assertTrue(
            "taller tier prints taller",
            printedHeights[0] < printedHeights[1] &&
                printedHeights[1] < printedHeights[2]
        )
    }

    @Test
    fun widgetRoutingTable() {
        // The four straight-to-page entries, and the target each one
        // must land on. The provider → RemoteViews → Zone wiring was
        // read site by site in the v1.0.92 audit; this pins the
        // vocabulary the whole chain converges on (MainActivity's
        // "target" extra → NavTargetBus → the app's scan/create
        // strings, the same literals shortcuts.xml carries).
        data class Entry(val name: String, val zone: WidgetLogic.Zone, val target: String)

        val table = listOf(
            Entry("scan 1x1 widget", WidgetLogic.Zone.SCAN, "scan"),
            Entry("create 1x1 widget", WidgetLogic.Zone.CREATE, "create"),
            Entry("dual 2x1 left", WidgetLogic.Zone.SCAN, "scan"),
            Entry("dual 2x1 right", WidgetLogic.Zone.CREATE, "create")
        )
        for (entry in table) {
            assertEquals(
                entry.name,
                entry.target,
                WidgetLogic.targetFor(entry.zone)
            )
        }
        assertEquals("scan", WidgetLogic.TARGET_SCAN)
        assertEquals("create", WidgetLogic.TARGET_CREATE)
    }
}
