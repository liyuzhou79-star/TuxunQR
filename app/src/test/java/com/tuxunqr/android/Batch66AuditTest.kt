package com.tuxunqr.android

import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.qr.CaptionLogic
import com.tuxunqr.android.qr.DecodePlan
import com.tuxunqr.android.qr.ImageSizeLogic
import com.tuxunqr.android.qr.ImportScaleLogic
import com.tuxunqr.android.qr.QrAndroid
import com.tuxunqr.android.qr.ScanConfirmTracker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.202: batch-66 audit close. Re-reads both专项 conclusions
 * against the code and re-pins the numbers, so a drift in any
 * of them fails here first:
 *
 * 1. .200 (exit chain): the import-downscale arithmetic, the
 *    save-size geometry, and the caption band — the three pure
 *    tables the generate→save→import chain depends on. The
 *    import bench itself was re-run for this audit (33/33 on
 *    the Java chain, 0 misses) and its log is in
 *    hidden/local_tests/bench/out-import66-bench/.
 * 2. .201 (scan gates): the headline constants of the
 *    verification-gate table — plan cadences, dark threshold,
 *    confirmer tiers, still-path DataBar set.
 * 3. Guide / FAQ against behaviour: 25 guide entries, 16 FAQ
 *    entries, and the format-count claim (19) still true.
 * 4. Changelog continuity: 1.0.0 through 1.0.202 = 203
 *    entries, no gaps (v1.0.200 is entry #201).
 *
 * Zero production changes in this version: the audit found
 * nothing to fix (the one suspect — a FAQ question that
 * rendered as 「換���機」 in tool output — reads as clean
 * 「換手機」 in the file's raw bytes).
 */
class Batch66AuditTest {

    @Test
    fun exitChainConclusionsStillHold() {
        // Import downscale: the .200 bench's 2048 saves land here.
        assertEquals(1600 to 1600, ImportScaleLogic.importSize(2048, 2048))
        assertEquals(1600 to 800, ImportScaleLogic.importSize(2048, 1024))
        assertEquals(1398 to 1600, ImportScaleLogic.importSize(2048, 2343))
        assertEquals(1024 to 1024, ImportScaleLogic.importSize(1024, 1024))
        // Save-size geometry: square formats fill the size,
        // PDF417 is half height, 1D tiers scale with the size.
        assertEquals(2048 to 2048, ImageSizeLogic.targetDimensions("QR_CODE", 2048))
        assertEquals(2048 to 1024, ImageSizeLogic.targetDimensions("PDF_417", 2048))
        assertEquals(2048 to 2048, ImageSizeLogic.targetDimensions("DATA_MATRIX", 2048))
        // Caption band at 2048: 295 px, downward extension only.
        assertEquals(295, CaptionLogic.bandHeightPx(2048, 96f))
        assertEquals(2048 + 295, CaptionLogic.outputHeightPx(2048, 2048, "測試標題"))
        assertEquals(2048, CaptionLogic.outputHeightPx(2048, 2048, "   "))
    }

    @Test
    fun scanGateConclusionsStillHold() {
        assertEquals(4L, DecodePlan.FULL_PLAN_EVERY)
        assertEquals(16L, DecodePlan.MIRRORED_EVERY)
        assertEquals(70, DecodePlan.DARK_LOOKS_MAX_MEAN_LUMINANCE)
        assertEquals(3, ScanConfirmTracker.REQUIRED_1D)
        assertEquals(2, ScanConfirmTracker.REQUIRED_2D)
        assertEquals(64L, ScanConfirmTracker.MAX_GAP_FRAMES)
        assertEquals(
            setOf("DATA_BAR", "DATA_BAR_EXPANDED", "DATA_BAR_LIMITED"),
            QrAndroid.STILL_VERIFY_CPP_FORMATS
        )
    }

    @Test
    fun guideAndFaqMatchBehaviour() {
        assertEquals(25, FeatureGuide.entryCount())
        assertEquals(16, Faq.ENTRIES.size)
        val formatAnswer = Faq.ENTRIES.first { it.question == "能掃哪些碼？" }.answer
        assertTrue(formatAnswer, formatAnswer.contains("19 種"))
        assertTrue(formatAnswer, formatAnswer.contains("漢信碼"))
        // The guide still lists the three 1D height tiers and the
        // save-size picker, both re-checked in the .200 review.
        val appearance = FeatureGuide.GROUPS.flatMap { it.entries }
            .first { it.title == "碼圖外觀" }.blurb
        assertTrue(appearance, appearance.contains("三檔"))
        assertTrue(appearance, appearance.contains("保存尺寸"))
    }

    @Test
    fun changelogContinuity() {
        assertEquals(247, Changelog.ENTRIES.size)
        assertEquals("1.0.246", Changelog.ENTRIES.first().version)
        assertEquals(
            (0..246).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
    }
}
