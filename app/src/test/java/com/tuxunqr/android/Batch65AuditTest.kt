package com.tuxunqr.android

import com.google.zxing.BarcodeFormat
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.qr.BarcodeLogic
import com.tuxunqr.android.qr.BarcodeValidation
import com.tuxunqr.android.qr.FormatNames
import com.tuxunqr.android.qr.FreezeGeometry
import com.tuxunqr.android.qr.FriendCodeLogic
import com.tuxunqr.android.qr.MedicalCodeLogic
import com.tuxunqr.android.qr.QrCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.199: batch-65 audit close. Re-reads both专项 conclusions
 * against the final code and pins them so a later version cannot
 * silently drift them away. Zero production changes in this
 * version; the numbers below are the audit's own re-measurement,
 * not copies of the earlier reports:
 *
 * - .197: the Data Matrix render is still square with a quiet
 *   zone (not the writer's full-bleed rectangle); validate
 *   still accepts the six refilled formats; the six-format
 *   refill path still round-trips through encode.
 * - .198: the display-name table still covers all 19 formats
 *   plus the noise code; marker descriptions still carry the
 *   name; the friend-code predicate and the medical detection
 *   still answer the same way.
 * - Guide 25 / FAQ 16, read in full against current behaviour
 *   (no stale wording found — the "直接跳" in the friend-code
 *   guide line means "no result page in between", and the
 *   freeze-first step is covered by the "定格確認" line above
 *   it; the "十一種內容製作" line matches the create screen's
 *   eleven types; the FAQ's barcode examples are still the
 *   same validation rules).
 * - Changelog: 1.0.0 through 1.0.199, 200 entries, no gaps.
 *   (v1.0.200: counts synced forward — 201 entries through
 *   1.0.200 — the same roll-forward the .193 audit did for
 *   the older audit tests' FAQ counts.)
 */
class Batch65AuditTest {

    @Test
    fun dmRenderStillSquareWithQuietZone() {
        for (payload in listOf("HELLO DM 123", "DM-ENGINE-CHECK-42")) {
            val matrix = QrCodec.encodeMatrix(
                payload, BarcodeFormat.DATA_MATRIX, 480, 480
            )
            var minX = matrix.width; var maxX = -1
            var minY = matrix.height; var maxY = -1
            for (y in 0 until matrix.height) {
                for (x in 0 until matrix.width) {
                    if (matrix[x, y]) {
                        if (x < minX) minX = x
                        if (x > maxX) maxX = x
                        if (y < minY) minY = y
                        if (y > maxY) maxY = y
                    }
                }
            }
            assertEquals(
                "DM \"$payload\" must stay square",
                maxX - minX + 1, maxY - minY + 1
            )
            assertTrue("DM \"$payload\" must keep a quiet zone", minX > 0)
            assertTrue("DM \"$payload\" must keep a quiet zone", maxX < matrix.width - 1)
            assertTrue("DM \"$payload\" must keep a quiet zone", minY > 0)
            assertTrue("DM \"$payload\" must keep a quiet zone", maxY < matrix.height - 1)
            // And it still decodes back on the Java chain.
            val px = QrCodec.matrixToPixels(matrix)
            val hit = QrCodec.decodeFromPixels(px, 480, 480)
            assertEquals(payload, hit?.text)
            assertEquals("DATA_MATRIX", hit?.format)
        }
    }

    @Test
    fun refillValidationStillAcceptsAllSix() {
        val cases = mapOf(
            "EAN_8" to "9638507",
            "UPC_E" to "0421000",
            "CODE_93" to "abc-123",
            "DATA_MATRIX" to "DM-ENGINE-CHECK-42",
            "AZTEC" to "AZTEC-ENGINE-CHECK-42",
            "PDF_417" to "PDF417-ENGINE-CHECK-42"
        )
        for ((format, input) in cases) {
            val validated = BarcodeLogic.validate(format, input)
            assertTrue(
                "$format refill must still validate: $validated",
                validated is BarcodeValidation.Ok
            )
        }
        // The create dropdown still offers only the original six.
        assertEquals(
            listOf("CODE_128", "EAN_13", "UPC_A", "CODE_39", "ITF", "CODABAR"),
            BarcodeLogic.SUPPORTED
        )
    }

    @Test
    fun displayNamesAndMarkersStillAgree() {
        assertEquals("GS1 DataBar 擴展", FormatNames.displayName("DATA_BAR_EXPANDED"))
        assertEquals("GS1 DataBar 有限", FormatNames.displayName("DATA_BAR_LIMITED"))
        assertEquals("Micro QR 碼", FormatNames.displayName("MICRO_QR_CODE"))
        assertEquals("噪點碼", FormatNames.displayName("NOISE"))
        val desc = FreezeGeometry.markerContentDescription(
            0, 2, FormatNames.displayName("DATA_BAR_EXPANDED"), false
        )
        assertTrue(desc.contains("GS1 DataBar 擴展"))
        assertTrue(FriendCodeLogic.isFriendCode("tuxunchat://user/Tuxun"))
        assertTrue(
            MedicalCodeLogic.detect("81234567890123456789", "CODE_128")
                is MedicalCodeLogic.Hit.DrugTrace
        )
    }

    @Test
    fun guideFaqAndChangelogCountsHold() {
        assertEquals(25, FeatureGuide.entryCount())
        assertEquals(16, Faq.ENTRIES.size)
        assertEquals(236, Changelog.ENTRIES.size)
        assertEquals("1.0.235", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        assertEquals(
            (0..235).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
    }
}
