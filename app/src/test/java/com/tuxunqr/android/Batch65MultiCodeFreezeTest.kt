package com.tuxunqr.android

import com.tuxunqr.android.qr.FormatNames
import com.tuxunqr.android.qr.FreezeGeometry
import com.tuxunqr.android.qr.FriendCodeLogic
import com.tuxunqr.android.qr.MedicalCodeLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.198: multi-code picking and freeze confirmation re-audit
 * after the format set grew to 19 (plus the noise code) and the
 * medical card and the friend-code jump landed. The review was
 * code-reading first, tests second — and it found nothing to
 * change. What is pinned here is the logic-level half; the UI
 * wiring half is recorded with exact line references because
 * the local harness does not compile the Compose layer:
 *
 * - Format names: one source, [FormatNames.displayName], used
 *   at every marker surface — freeze markers and the freeze
 *   bottom label (ScanScreen ~1554/~1604), the pick-layer
 *   markers (MultiCodePickLayer ~124), the gallery-summary
 *   cards (~1344), the continuous-mode batch bar (~1776),
 *   the result badge (ResultScreen ~148) and history rows
 *   (HistoryScreen ~1461). All 19 formats plus NOISE are
 *   pinned below; the v1.0.170 test only covered six.
 * - Friend-code jump: the dispatch sits at the Screen.Result
 *   layer (TuxunQRApp ~484) and fires on
 *   `freshDecode && isFriendCode(content)`. Every entry that
 *   reaches a fresh Result goes through it — camera single
 *   (after the freeze confirm tap), gallery single (zero
 *   wait), clipboard/share single imports (via the shared
 *   pick layer), and taps on the continuous-import summary —
 *   while continuous camera batches never reach Result and
 *   history reopens carry freshDecode=false. The freeze is
 *   the universal scan confirmation (v1.0.102), not a
 *   friend-code gate: a camera-scanned friend code still
 *   asks for one confirm tap before jumping. That matches
 *   the v1.0.171 card as written, so whether friend codes
 *   should bypass the freeze is a product decision for the
 *   user, not a unilateral change — nothing is changed here.
 * - Medical card: result page only. ResultScreen detects it
 *   (MedicalCodeLogic.detect, ~180) and shows the card
 *   (~337); the freeze layer and the pick layer never call
 *   MedicalCodeLogic at all — the freeze model (FrozenScan)
 *   carries only bitmap + dimensions + codes (text/format)
 *   + selected index, so the freeze page can show nothing
 *   but the raw text (first 60 chars) and the format name,
 *   the same "seen it" treatment login codes got in v1.0.121.
 * - The three single-picture entries (gallery, clipboard
 *   image, shared-in image) share one MultiCodePickLayer
 *   component (ScanScreen ~1275, HomeScreen ~418,
 *   TuxunQRApp ~918) and one routing rule
 *   (MultiPickLogic.route, pinned in MultiPickLogicTest):
 *   two or more codes means pick on the picture, at most
 *   one follows the single chain.
 */
class Batch65MultiCodeFreezeTest {

    @Test
    fun displayNamesCoverAllNineteenFormatsPlusNoise() {
        val expected = mapOf(
            "QR_CODE" to "QR 碼",
            "MICRO_QR_CODE" to "Micro QR 碼",
            "RMQR_CODE" to "rMQR 碼",
            "MAXICODE" to "MaxiCode",
            "DATA_MATRIX" to "Data Matrix",
            "PDF_417" to "PDF417",
            "AZTEC" to "Aztec",
            "EAN_13" to "EAN-13",
            "EAN_8" to "EAN-8",
            "UPC_A" to "UPC-A",
            "UPC_E" to "UPC-E",
            "CODE_128" to "Code 128",
            "CODE_39" to "Code 39",
            "CODE_93" to "Code 93",
            "ITF" to "ITF",
            "CODABAR" to "Codabar",
            "DATA_BAR" to "GS1 DataBar",
            "DATA_BAR_EXPANDED" to "GS1 DataBar 擴展",
            "DATA_BAR_LIMITED" to "GS1 DataBar 有限",
            "NOISE" to "噪點碼"
        )
        assertEquals(20, expected.size)
        for ((format, name) in expected) {
            assertEquals("display name for $format", name, FormatNames.displayName(format))
        }
        // Unknown and missing formats fall back honestly.
        assertEquals("QR 碼", FormatNames.displayName(null))
        assertEquals("QR 碼", FormatNames.displayName(""))
        assertEquals("SOME_FUTURE", FormatNames.displayName("SOME_FUTURE"))
    }

    @Test
    fun markerDescriptionsCarryTheDisplayName() {
        val formats = listOf(
            "QR_CODE", "MICRO_QR_CODE", "RMQR_CODE", "MAXICODE",
            "DATA_MATRIX", "PDF_417", "AZTEC",
            "EAN_13", "EAN_8", "UPC_A", "UPC_E",
            "CODE_128", "CODE_39", "CODE_93", "ITF", "CODABAR",
            "DATA_BAR", "DATA_BAR_EXPANDED", "DATA_BAR_LIMITED",
            "NOISE"
        )
        for (format in formats) {
            val name = FormatNames.displayName(format)
            val multi = FreezeGeometry.markerContentDescription(1, 3, name, false)
            assertTrue("marker for $format must name the format", multi.contains(name))
            assertTrue("marker for $format must say which one", multi.contains("第 2 個碼"))
            val single = FreezeGeometry.markerContentDescription(0, 1, name, true)
            assertTrue("single marker for $format must name the format", single.contains(name))
            assertTrue("selected marker for $format must say so", single.contains("已選"))
        }
    }

    @Test
    fun friendCodeBothGenerationsStillParse() {
        // The gate itself (freshDecode && isFriendCode) lives in
        // the Compose dispatch; what the logic layer owns is the
        // predicate, pinned here for both generations. The full
        // 17-case spoof list lives in FriendCodeLogicTest.
        assertTrue(FriendCodeLogic.isFriendCode("tuxunchat://user/Tuxun"))
        assertTrue(FriendCodeLogic.isFriendCode("tuxunchat://user/ab12"))
        assertTrue(FriendCodeLogic.isFriendCode("tuxunchat://user/Z"))
        assertFalse(FriendCodeLogic.isFriendCode("tuxunchat://group/Tuxun"))
        assertFalse(FriendCodeLogic.isFriendCode("https://tuxunchat.example/user/Tuxun"))
        assertFalse(FriendCodeLogic.isFriendCode("tuxunchat://user/ab-cd"))
        assertEquals("tuxunchat://user/Tuxun", FriendCodeLogic.jumpUri("tuxunchat://user/Tuxun"))
    }

    @Test
    fun medicalDetectionFeedsTheResultCardOnly() {
        // Drug traceability: Code 128, exactly 20 digits, leading 8.
        assertTrue(
            MedicalCodeLogic.detect("81234567890123456789", "CODE_128")
                is MedicalCodeLogic.Hit.DrugTrace
        )
        // Same digits in a QR code are not a drug code.
        assertNull(MedicalCodeLogic.detect("81234567890123456789", "QR_CODE"))
        // A plain URL is not medical at all.
        assertNull(MedicalCodeLogic.detect("https://example.org/", "QR_CODE"))
        // GS1 UDI element string (bare AIs, verified GTIN check
        // digit — the same string MedicalCodeLogicTest pins).
        val udi = "01" + "69712345678907" + "17260131" + "10LOT2026A" +
            "\u001D" + "21SN0001XYZ"
        val hit = MedicalCodeLogic.detect(udi, "DATA_MATRIX")
        assertTrue("UDI element string must detect", hit is MedicalCodeLogic.Hit.Udi)
        // The freeze/pick surfaces never ask: their model is
        // text + format only (DecodedCode), and neither surface
        // references MedicalCodeLogic — verified by code
        // reading, recorded here so a future wiring change has
        // to come back and say so.
        val decoded = com.tuxunqr.android.qr.DecodedCode("81234567890123456789", "CODE_128")
        assertEquals("81234567890123456789", decoded.text)
        assertEquals("CODE_128", decoded.format)
    }
}
