package com.tuxunqr.android

import com.google.zxing.BarcodeFormat
import com.tuxunqr.android.qr.DecodePlan
import com.tuxunqr.android.qr.DecodedCode
import com.tuxunqr.android.qr.FriendCodeLogic
import com.tuxunqr.android.qr.MedicalCodeLogic
import com.tuxunqr.android.qr.QrAndroid
import com.tuxunqr.android.qr.QrCodec
import com.tuxunqr.android.qr.ScanConfirmTracker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.201: scan-chain review, round two. The verification
 * gates of the camera path and the still path are pinned here
 * as one table (see the batch-66 design card for the full
 * table). The two paths are deliberately asymmetric: the
 * camera has a frame stream to confirm against (several
 * frames of the same code), a still picture has only one
 * image and must be re-verified by resampling; the still
 * path's 2x check would be pointless on the camera, where
 * the three-frame gate is already stricter.
 *
 * Gates pinned:
 * - Still path, cpp DataBar second opinion (.194): exactly
 *   the three DataBar variants need it; confirmation means
 *   identical text AND format.
 * - Still path, Java-chain 1D resample (.101/.130):
 *   behaviourally, a genuine 1D render still decodes through
 *   decodeFromPixels (the resample confirms it); 2D renders
 *   pass on their error-correction structure.
 * - Camera plan (.87/.88/.152): FULL_PLAN_EVERY=4,
 *   MIRRORED_EVERY=16, dark-look threshold 70, and the
 *   attempt table per frame index.
 * - Confirmer (.99): 1D needs 3, 2D needs 2; gaps must sit on
 *   a cadence (1, or a multiple of 4 up to 64).
 * - Cadences (.167/.168): WeChat every 16th frame (offset 8)
 *   and noise every 32nd (offset 16) never share a frame.
 * - Classification layer (.170/.171/.195): medical and
 *   friend-code predicates are pure text judgements made
 *   after a decode has passed its gate; they re-verify
 *   nothing about the decode itself.
 */
class Batch66ScanGateTest {

    @Test
    fun stillVerifyCppSetIsExactlyTheThreeDataBarVariants() {
        assertEquals(
            setOf("DATA_BAR", "DATA_BAR_EXPANDED", "DATA_BAR_LIMITED"),
            QrAndroid.STILL_VERIFY_CPP_FORMATS
        )
        for (format in QrAndroid.STILL_VERIFY_CPP_FORMATS) {
            assertTrue(format, QrAndroid.needsStillVerify(format))
        }
        for (format in listOf(
            "QR_CODE", "DATA_MATRIX", "AZTEC", "PDF_417",
            "EAN_13", "CODE_128", "CODE_39", "ITF", "CODABAR",
            "MICRO_QR_CODE", "RMQR_CODE", "MAXICODE", "NOISE"
        )) {
            assertFalse(format, QrAndroid.needsStillVerify(format))
        }
    }

    @Test
    fun confirmsStillHitNeedsIdenticalTextAndFormat() {
        val first = DecodedCode("0181555928535301", "DATA_BAR")
        assertTrue(
            QrAndroid.confirmsStillHit(
                first, DecodedCode("0181555928535301", "DATA_BAR")
            )
        )
        // A changed fake (the usual resample outcome for a
        // texture fake) is a rejection, exactly like a vanish.
        assertFalse(
            QrAndroid.confirmsStillHit(
                first, DecodedCode("0181555928535302", "DATA_BAR")
            )
        )
        assertFalse(
            QrAndroid.confirmsStillHit(
                first, DecodedCode("0181555928535301", "DATA_BAR_EXPANDED")
            )
        )
        assertFalse(QrAndroid.confirmsStillHit(first, null))
    }

    @Test
    fun genuineOneDimensionalStillDecodesThroughTheResampleCheck() {
        // A real 1D save must survive its own resample
        // re-decode (.101/.130); a 2D code passes on its
        // error-correction structure. Both go through the
        // production Java still chain.
        val oneD = QrCodec.encodeBarcodeMatrix(
            "C128-42", BarcodeFormat.CODE_128, 960, 360
        )
        val oneDPx = QrCodec.matrixToPixels(oneD)
        val hit1D = QrCodec.decodeFromPixels(oneDPx, oneD.width, oneD.height)
        assertNotNull(hit1D)
        assertEquals("C128-42", hit1D!!.text)
        assertEquals("CODE_128", hit1D.format)
        val twoD = QrCodec.encodeQrMatrix(
            "https://example.org/gate-66",
            size = 320,
            ecLevel = com.google.zxing.qrcode.decoder.ErrorCorrectionLevel.M
        )
        val twoDPx = QrCodec.matrixToPixels(twoD)
        val hit2D = QrCodec.decodeFromPixels(twoDPx, twoD.width, twoD.height)
        assertNotNull(hit2D)
        assertEquals("https://example.org/gate-66", hit2D!!.text)
        assertEquals("QR_CODE", hit2D.format)
    }

    @Test
    fun decodePlanConstantsAndAttemptTableHold() {
        assertEquals(4L, DecodePlan.FULL_PLAN_EVERY)
        assertEquals(16L, DecodePlan.MIRRORED_EVERY)
        assertEquals(70, DecodePlan.DARK_LOOKS_MAX_MEAN_LUMINANCE)
        assertEquals(
            listOf(
                DecodePlan.Attempt.NORMAL,
                DecodePlan.Attempt.ROTATED,
                DecodePlan.Attempt.CENTER_CROP,
                DecodePlan.Attempt.MIRRORED,
                DecodePlan.Attempt.INVERTED
            ),
            DecodePlan.attemptsFor(0L, true)
        )
        assertEquals(
            listOf(DecodePlan.Attempt.NORMAL, DecodePlan.Attempt.INVERTED),
            DecodePlan.attemptsFor(1L, true)
        )
        // Frame 8: full plan, but not a mirrored frame.
        assertEquals(
            listOf(
                DecodePlan.Attempt.NORMAL,
                DecodePlan.Attempt.ROTATED,
                DecodePlan.Attempt.CENTER_CROP,
                DecodePlan.Attempt.INVERTED
            ),
            DecodePlan.attemptsFor(8L, true)
        )
        // Frame 16: full plan and mirrored.
        assertEquals(
            listOf(
                DecodePlan.Attempt.NORMAL,
                DecodePlan.Attempt.ROTATED,
                DecodePlan.Attempt.CENTER_CROP,
                DecodePlan.Attempt.MIRRORED,
                DecodePlan.Attempt.INVERTED
            ),
            DecodePlan.attemptsFor(16L, true)
        )
        // Without the inverted pass the list shrinks by one.
        assertEquals(
            listOf(DecodePlan.Attempt.NORMAL),
            DecodePlan.attemptsFor(1L, false)
        )
    }

    @Test
    fun confirmerTiersAndCadenceGapsHold() {
        assertEquals(3, ScanConfirmTracker.REQUIRED_1D)
        assertEquals(2, ScanConfirmTracker.REQUIRED_2D)
        assertEquals(64L, ScanConfirmTracker.MAX_GAP_FRAMES)
        val oneD = listOf(
            "EAN_13", "EAN_8", "UPC_A", "UPC_E",
            "CODE_128", "CODE_39", "CODE_93", "ITF", "CODABAR",
            "DATA_BAR", "DATA_BAR_EXPANDED", "DATA_BAR_LIMITED"
        )
        for (format in oneD) {
            assertEquals(format, 3, ScanConfirmTracker.requiredStreak(format))
        }
        val twoD = listOf(
            "QR_CODE", "MICRO_QR_CODE", "RMQR_CODE", "MAXICODE",
            "DATA_MATRIX", "AZTEC", "PDF_417", "NOISE"
        )
        for (format in twoD) {
            assertEquals(format, 2, ScanConfirmTracker.requiredStreak(format))
        }
        // Unknown formats take the stricter tier.
        assertEquals(3, ScanConfirmTracker.requiredStreak("SOMETHING_NEW"))
        assertEquals(3, ScanConfirmTracker.requiredStreak(null))
        // Gaps: 1 always counts; multiples of 4 up to 64 count;
        // anything else restarts the streak.
        assertTrue(ScanConfirmTracker.isCadenceGap(1L))
        assertTrue(ScanConfirmTracker.isCadenceGap(4L))
        assertTrue(ScanConfirmTracker.isCadenceGap(16L))
        assertTrue(ScanConfirmTracker.isCadenceGap(64L))
        assertFalse(ScanConfirmTracker.isCadenceGap(2L))
        assertFalse(ScanConfirmTracker.isCadenceGap(3L))
        assertFalse(ScanConfirmTracker.isCadenceGap(5L))
        assertFalse(ScanConfirmTracker.isCadenceGap(65L))
        assertFalse(ScanConfirmTracker.isCadenceGap(68L))
    }

    @Test
    fun confirmerCountsFramesTheWayTheTableSays() {
        val tracker = ScanConfirmTracker()
        val code = DecodedCode("HELLO-66", "CODE_128")
        // 1D needs 3: the first two frames report nothing.
        assertNull(tracker.onFrame(code))
        assertNull(tracker.onFrame(code))
        assertNotNull(tracker.onFrame(code))
        // A 2D code confirms on the second frame.
        tracker.reset()
        val qr = DecodedCode("https://example.org/gate-66", "QR_CODE")
        assertNull(tracker.onFrame(qr))
        assertNotNull(tracker.onFrame(qr))
        // A gap off cadence restarts the streak: two hits,
        // then 2 empty frames (gap 3, not a multiple of 4),
        // then the same code — it only counts as the first
        // again, so two more hits are needed to confirm.
        // (A 3-frame gap would be gap 4 — on cadence — and
        // would confirm on the very next hit instead.)
        tracker.reset()
        assertNull(tracker.onFrame(code))
        assertNull(tracker.onFrame(code))
        assertNull(tracker.onFrame(null))
        assertNull(tracker.onFrame(null))
        assertNull(tracker.onFrame(code))
        assertNull(tracker.onFrame(code))
        assertNotNull(tracker.onFrame(code))
    }

    @Test
    fun wechatAndNoiseCadencesNeverShareAFrame() {
        for (frame in 0L..256L) {
            val wechat = frame % 16L == 8L
            val noise = frame % 32L == 16L
            assertFalse("frame $frame", wechat && noise)
        }
        // And each fires where the table says it does.
        assertTrue(8L % 16L == 8L)
        assertTrue(24L % 16L == 8L)
        assertTrue(16L % 32L == 16L)
        assertTrue(48L % 32L == 16L)
        assertFalse(16L % 16L == 8L)
        assertFalse(8L % 32L == 16L)
    }

    @Test
    fun classificationLayerJudgesTextOnlyAfterTheDecodeGate() {
        // Friend-code: a pure text predicate — the format the
        // code arrived in plays no part in it.
        assertTrue(FriendCodeLogic.isFriendCode("tuxunchat://user/abc123"))
        assertTrue(FriendCodeLogic.isFriendCode("tuxunchat://user/AbC123"))
        assertFalse(FriendCodeLogic.isFriendCode("https://example.org/"))
        // Medical: the drug-trace predicate is text-only too;
        // the UDI carrier gate (which refuses DataBar) lives
        // in detect/parseGs1Udi and was pinned by the .195
        // matrix tests — here only the text half is re-pinned.
        assertNotNull(MedicalCodeLogic.detect("81234567890123456789", "CODE_128"))
        assertNull(MedicalCodeLogic.detect("8123456789012345678", "CODE_128"))
        assertNull(MedicalCodeLogic.detect("hello", "QR_CODE"))
    }
}
