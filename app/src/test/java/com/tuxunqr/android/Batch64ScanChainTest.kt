package com.tuxunqr.android

import com.tuxunqr.android.qr.DecodePlan
import com.tuxunqr.android.qr.DecodedCode
import com.tuxunqr.android.qr.FormatNames
import com.tuxunqr.android.qr.QrAndroid
import com.tuxunqr.android.qr.ScanConfirmTracker
import com.tuxunqr.android.qr.TileRescue
import com.tuxunqr.android.qr.ZxingCppEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.194: scan-chain re-audit after the engine wrapper
 * moved in-house (.173) and DataBar joined the request set
 * (.170/.173). The desktop-reader yardsticks (122-image
 * three-engine corpus, DataBar sample sets, texture
 * false-positive sets) live in the checkpoint — this JVM
 * suite pins the load-bearing invariants the chain stands
 * on, so a future edit cannot silently move a cadence, drop
 * a format out of its tier, or re-open the still-path
 * DataBar hole this version closes:
 *
 *  - the nineteen-format request set, the display-name table
 *    and the confirmation tiers agree with each other
 *    (the .170-era "Exactly the app's 16" comment drift is
 *    what this guard exists for — the numbers live in three
 *    places and must move together);
 *  - the noise cadence (% 32 == 16) and the WeChat cadence
 *    (% 16 == 8) never share a frame, and both gaps sit on
 *    the confirmation tracker's cadence rule, so two hits
 *    from either pass confirm exactly like two ZXing hits;
 *  - the tile-rescue geometry constants are the drilled
 *    values (2048 px tiles, 320 overlap, 1600 px still
 *    downscale cap);
 *  - a still-image cpp hit needs a second opinion exactly
 *    for the DataBar family — and the same-text rule that
 *    decides it.
 */
class Batch64ScanChainTest {

    /** The app's nineteen, in app vocabulary. */
    private val nineteen = setOf(
        "QR_CODE", "MICRO_QR_CODE", "RMQR_CODE", "MAXICODE",
        "DATA_MATRIX", "AZTEC", "PDF_417",
        "EAN_13", "EAN_8", "UPC_A", "UPC_E",
        "CODE_128", "CODE_39", "CODE_93", "ITF", "CODABAR",
        "DATA_BAR", "DATA_BAR_EXPANDED", "DATA_BAR_LIMITED"
    )

    @Test
    fun requestSetDisplayNamesAndConfirmTiersAgree() {
        assertEquals(nineteen, ZxingCppEngine.requestedFormatNames)
        assertEquals(19, ZxingCppEngine.requestedFormatNames.size)
        for (format in nineteen) {
            // Every requested format has a real display name
            // from the single FormatNames source.
            // Every requested format has a real display name
            // from the single FormatNames source. (The exact
            // spellings are pinned in Batch58MilestoneTest;
            // this guard only needs non-blank — a display
            // name may legitimately equal its enum spelling,
            // e.g. ITF, and that is a proper name, not a leak.)
            val name = FormatNames.displayName(format)
            assertTrue("display name for $format", name.isNotBlank())
            // Every requested format sits in an explicit
            // confirmation tier — none may fall through to the
            // unknown-format default unnoticed.
            val streak = ScanConfirmTracker.requiredStreak(format)
            assertTrue(
                "confirm tier for $format",
                streak == ScanConfirmTracker.REQUIRED_1D ||
                    streak == ScanConfirmTracker.REQUIRED_2D
            )
        }
    }

    @Test
    fun noiseAndWechatCadencesNeverShareAFrame() {
        // ScanScreen analyzer offsets, as pure arithmetic:
        // noise on frameIndex % 32 == 16, WeChat on
        // frameIndex % 16 == 8. The two passes must never
        // land on the same frame (they read the same retained
        // plane), and both spacings must sit on the
        // confirmation tracker's cadence rule so two hits
        // from either pass confirm like two ZXing hits.
        for (frame in 0L..4096L) {
            val noise = frame % 32L == 16L
            val wechat = frame % 16L == 8L
            assertFalse("frame $frame runs both passes", noise && wechat)
        }
        assertTrue(ScanConfirmTracker.isCadenceGap(16L))
        assertTrue(ScanConfirmTracker.isCadenceGap(32L))
        assertEquals(0L, 16L % DecodePlan.FULL_PLAN_EVERY)
        assertEquals(0L, 32L % DecodePlan.FULL_PLAN_EVERY)
        assertEquals(0L, 16L % DecodePlan.MIRRORED_EVERY)
    }

    @Test
    fun decodePlanAndTileConstantsAreTheDrilledValues() {
        assertEquals(4L, DecodePlan.FULL_PLAN_EVERY)
        assertEquals(16L, DecodePlan.MIRRORED_EVERY)
        assertEquals(70, DecodePlan.DARK_LOOKS_MAX_MEAN_LUMINANCE)
        assertEquals(2048, TileRescue.TILE_SIZE)
        assertEquals(320, TileRescue.TILE_OVERLAP)
        assertEquals(1600, TileRescue.DECODE_MAX_DIM)
    }

    @Test
    fun stillVerifyAppliesExactlyToTheDataBarFamily() {
        assertEquals(
            setOf(
                "DATA_BAR", "DATA_BAR_EXPANDED", "DATA_BAR_LIMITED"
            ),
            QrAndroid.STILL_VERIFY_CPP_FORMATS
        )
        for (format in QrAndroid.STILL_VERIFY_CPP_FORMATS) {
            assertTrue(QrAndroid.needsStillVerify(format))
        }
        // Every other requested format — and the noise code,
        // and anything unknown — goes through unverified,
        // exactly as before this version.
        val others = nineteen - QrAndroid.STILL_VERIFY_CPP_FORMATS
        assertEquals(16, others.size)
        for (format in others) {
            assertFalse(QrAndroid.needsStillVerify(format))
        }
        assertFalse(QrAndroid.needsStillVerify("NOISE"))
        assertFalse(QrAndroid.needsStillVerify("DX_FILM_EDGE"))
        assertFalse(QrAndroid.needsStillVerify("BOGUS_FORMAT"))
    }

    @Test
    fun confirmsStillHitNeedsIdenticalTextAndFormat() {
        val first = DecodedCode("0102001234567893", "DATA_BAR")
        // Identical re-decode confirms.
        assertTrue(
            QrAndroid.confirmsStillHit(
                first, DecodedCode("0102001234567893", "DATA_BAR")
            )
        )
        // A changed fake text — the resample usually turns a
        // texture fake into a *different* fake — rejects.
        assertFalse(
            QrAndroid.confirmsStillHit(
                first, DecodedCode("0181555928535301", "DATA_BAR")
            )
        )
        // Same text under another format rejects.
        assertFalse(
            QrAndroid.confirmsStillHit(
                first, DecodedCode("0102001234567893", "CODE_128")
            )
        )
        // No re-decode at all rejects.
        assertFalse(QrAndroid.confirmsStillHit(first, null))
    }
}
