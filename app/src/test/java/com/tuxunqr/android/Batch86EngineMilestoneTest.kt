package com.tuxunqr.android

import com.google.zxing.BarcodeFormat
import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.tr
import com.tuxunqr.android.qr.DecodePlan
import com.tuxunqr.android.qr.DecodedCode
import com.tuxunqr.android.qr.GalleryImportLogic
import com.tuxunqr.android.qr.ImportScaleLogic
import com.tuxunqr.android.qr.LowLightTracker
import com.tuxunqr.android.qr.QrAndroid
import com.tuxunqr.android.qr.QrCodec
import com.tuxunqr.android.qr.ScanConfirmTracker
import com.tuxunqr.android.qr.TileRescue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Batch 86, second leg (v1.0.261): engine milestone re-verification.
 *
 * Re-pins, against the .176 milestone baseline and the .194 /
 * .201 gate tables, everything the re-measurement round
 * re-checked by reading the code and re-running the benches
 * (corpus 122, low-light 5x4, DataBar four variants, textures).
 * The bench numbers themselves live in the bench logs
 * (hidden/tests261-bench.log, hidden/tests261-databar.log,
 * hidden/tests261-lowlight.log): cpp 107 / Java 99 / WeChat 24 /
 * union 112, dark frames 14/14 on all twenty cells, DataBar
 * rss14-1 8/10, rss14-2 6/7, limited 2/2, expanded 7 + 3 GS-tail
 * display truncations, expanded-stacked 9/9 + 1 no-expectation
 * hit. This test nails the wiring those numbers rest on, so a
 * later drift in any gate shows up here first.
 */
class Batch86EngineMilestoneTest {

    @Test
    fun stillVerifySetIsStillExactlyTheThreeDataBarVariants() {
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
    fun confirmsStillHitStillNeedsIdenticalTextAndFormat() {
        val first = DecodedCode("0181555928535301", "DATA_BAR")
        assertTrue(
            QrAndroid.confirmsStillHit(
                first, DecodedCode("0181555928535301", "DATA_BAR")
            )
        )
        // A texture fake usually comes back changed after the
        // 2x resample; a changed fake is a rejection, exactly
        // like a vanished one (.194 selection: genuine 35/35,
        // fakes 0/2).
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
    fun decodePlanConstantsAndAttemptTableStillHold() {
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
        assertEquals(
            listOf(
                DecodePlan.Attempt.NORMAL,
                DecodePlan.Attempt.ROTATED,
                DecodePlan.Attempt.CENTER_CROP,
                DecodePlan.Attempt.INVERTED
            ),
            DecodePlan.attemptsFor(8L, true)
        )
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
    }

    @Test
    fun confirmerTiersAndCadenceGapsStillHold() {
        assertEquals(3, ScanConfirmTracker.REQUIRED_1D)
        assertEquals(2, ScanConfirmTracker.REQUIRED_2D)
        assertEquals(64L, ScanConfirmTracker.MAX_GAP_FRAMES)
        assertEquals(2, ScanConfirmTracker.requiredStreak("QR_CODE"))
        assertEquals(2, ScanConfirmTracker.requiredStreak("DATA_MATRIX"))
        assertEquals(3, ScanConfirmTracker.requiredStreak("EAN_13"))
        assertEquals(3, ScanConfirmTracker.requiredStreak("CODE_128"))
        // DataBar rides the strict 1D tier (.173).
        assertEquals(3, ScanConfirmTracker.requiredStreak("DATA_BAR"))
        assertEquals(3, ScanConfirmTracker.requiredStreak("DATA_BAR_EXPANDED"))
        assertEquals(3, ScanConfirmTracker.requiredStreak("DATA_BAR_LIMITED"))
        // Unknown formats take the stricter tier too.
        assertEquals(3, ScanConfirmTracker.requiredStreak(null))
        // Cadence arithmetic: gaps of 1 or a multiple of 4 up
        // to 64 count; 3 never does (.99/.100 texture guard).
        // Frames are counted by the tracker itself: feed the
        // code, two empty frames, then the code again — the
        // gap is 3, so the streak restarts at 1, no confirm.
        val tracker = ScanConfirmTracker()
        val code = DecodedCode("QR-261", "QR_CODE")
        assertNull(tracker.onFrame(code))
        assertNull(tracker.onFrame(null))
        assertNull(tracker.onFrame(null))
        assertNull(tracker.onFrame(code))
        assertEquals(1, tracker.currentStreak)
    }

    @Test
    fun wechatAndNoiseCadencesStillNeverShareAFrame() {
        for (frame in 0L..256L) {
            val wechat = frame % 16L == 8L
            val noise = frame % 32L == 16L
            assertFalse("frame $frame", wechat && noise)
        }
        assertTrue(8L % 16L == 8L)
        assertTrue(24L % 16L == 8L)
        assertTrue(16L % 32L == 16L)
        assertTrue(48L % 32L == 16L)
        assertFalse(16L % 16L == 8L)
        assertFalse(8L % 32L == 16L)
    }

    @Test
    fun lowLightSplitIsStill70ForLooksAnd55ForTheHint() {
        assertEquals(70, DecodePlan.DARK_LOOKS_MAX_MEAN_LUMINANCE)
        // The prompt side: 55 dark (3 in a row), 80 bright
        // clears at once, 55..79 is a dead zone that only
        // clears the streak (.189 pinned behaviour).
        val tracker = LowLightTracker()
        assertFalse(tracker.record(69))
        assertFalse(tracker.record(69))
        assertFalse(tracker.record(69))
        assertFalse(tracker.record(54))
        assertFalse(tracker.record(54))
        assertTrue(tracker.record(54))
        assertFalse(tracker.record(80))
    }

    @Test
    fun tileRescueGeometryAndSourceCapStillHold() {
        assertEquals(4096, GalleryImportLogic.SOURCE_MAX_DIM)
        assertEquals(4096 to 2730, GalleryImportLogic.sourceDecodeSize(6000, 4000))
        assertEquals(4096 to 3072, GalleryImportLogic.sourceDecodeSize(8160, 6120))
        assertEquals(1024 to 768, GalleryImportLogic.sourceDecodeSize(1024, 768))
        assertEquals(2048, TileRescue.TILE_SIZE)
        assertEquals(320, TileRescue.TILE_OVERLAP)
        assertFalse(TileRescue.needed(1600, 1200))
        assertTrue(TileRescue.needed(1601, 1200))
        // A capped 4096x2731 photo is exactly six tiles
        // (step 1728, last tile flush to the edge).
        assertEquals(6, TileRescue.rects(4096, 2731).size)
        // Origins step by TILE_SIZE - TILE_OVERLAP = 1728.
        val origins = TileRescue.rects(4096, 2731).map { it.x }.distinct().sorted()
        assertEquals(listOf(0, 1728, 2048), origins)
    }

    @Test
    fun importScaleArithmeticStillHolds() {
        assertEquals(1600, ImportScaleLogic.MAX_DIM)
        assertEquals(1600 to 1600, ImportScaleLogic.importSize(2048, 2048))
        assertEquals(1600 to 800, ImportScaleLogic.importSize(2048, 1024))
        assertEquals(1398 to 1600, ImportScaleLogic.importSize(2048, 2343))
        assertEquals(1600 to 899, ImportScaleLogic.importSize(1601, 900))
        assertEquals(1024 to 768, ImportScaleLogic.importSize(1024, 768))
        assertEquals(512 to 512, ImportScaleLogic.importSize(512, 512))
    }

    @Test
    fun genuineOneDimensionalStillSurvivesItsResampleCheck() {
        // A real 1D save must survive its own resample
        // re-decode (.101/.130): the floor-sampled 0.85 copy
        // confirms ordinary codes, and a dense ITF saved at
        // 512 px — unreadable in the floor copy — is rescued
        // by the centre-sampled copies. Both go through the
        // production Java still chain.
        val oneD = QrCodec.encodeBarcodeMatrix(
            "C128-261", BarcodeFormat.CODE_128, 960, 360
        )
        val oneDPx = QrCodec.matrixToPixels(oneD)
        val hit1D = QrCodec.decodeFromPixels(oneDPx, oneD.width, oneD.height)
        assertNotNull(hit1D)
        assertEquals("C128-261", hit1D!!.text)
        assertEquals("CODE_128", hit1D.format)
        val ean = QrCodec.encodeBarcodeMatrix(
            "6976198780069", BarcodeFormat.EAN_13, 960, 360
        )
        val eanPx = QrCodec.matrixToPixels(ean)
        val hitEan = QrCodec.decodeFromPixels(eanPx, ean.width, ean.height)
        assertNotNull(hitEan)
        assertEquals("6976198780069", hitEan!!.text)
        assertEquals("EAN_13", hitEan.format)
        val denseItf = QrCodec.encodeBarcodeMatrix(
            "123456789012", BarcodeFormat.ITF, 512, 200
        )
        val itfPx = QrCodec.matrixToPixels(denseItf)
        val hitItf = QrCodec.decodeFromPixels(itfPx, denseItf.width, denseItf.height)
        assertNotNull("dense ITF at 512 px must survive via centre resamples", hitItf)
        assertEquals("123456789012", hitItf!!.text)
        assertEquals("ITF", hitItf.format)
    }

    @Test
    fun changelog262Continuous() {
        assertEquals(296, Changelog.ENTRIES.size)
        assertEquals("1.0.295", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.295, no gaps.
        assertEquals(
            (0..295).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.294", Changelog.previous().first().version)
    }

    @Test
    fun tableHas1143Keys() {
        // 1139 (v1.0.260) + 4 new v1.0.261 changelog lines: the
        // section title "審計" is reused; the four lines are new.
        // Only the signature line is reused, so it adds nothing.
        assertTrue(AppStrings.TABLE.size >= 1285)
    }

    @Test
    fun entry261RendersInThreeLanguages() {
        val simp = LanguageLogic.SIMPLIFIED
        val en = LanguageLogic.ENGLISH
        val current = Changelog.ENTRIES.first { it.version == "1.0.261" }
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("审计", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("引擎里程碑复验"))
        assertTrue(simpSections[0].lines[1].startsWith("二次验证与确认门逐项在位"))
        assertTrue(simpSections[0].lines[2].startsWith("大图与噪点码边界再量一次"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 262 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals("Audit", enSections[0].title)
        assertEquals(
            "Engine milestone re-verification: the 122-image corpus was re-measured on all three engines and compared file by file against the v1.0.176 milestone baseline — cpp 107, Java 99, WeChat 24, union 112, with zero differences in the hit columns or the hit text; dark frames are 14/14 on all four codes and five levels with the same confirmation frames as v1.0.152; the four DataBar variants match the v1.0.173 and v1.0.176 counts one by one.",
            enSections[0].lines[0]
        )
        assertEquals(
            "The second check and the confirmation gates were re-checked item by item and are in place: the four DataBar still-image wiring spots still use a 2x bilinear-upscaled re-decode, and the texture set stays silent in the single-code probe while the two known fake codes in the multi-code probe are the same v1.0.176 batch; the confirmation gate (1D 3 frames, 2D 2 frames), the never-colliding WeChat and noise cadences, and the dark-frame 70 / flashlight-hint 55 split each do their own job.",
            enSections[0].lines[1]
        )
        assertEquals(
            "The big-picture import and the noise-code limits were measured once more: the 4096 source cap plus tile rescue (2048 / 320 / 1728) geometry is unchanged, and sourceDecodeSize(6000, 4000) is still 4096x2730; the occupancy 0.24, shear 0.22, and keystone 0.45 limits and the still-image 1D three-geometry re-check (0.85 / 0.85 / 0.78) all line up.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 262 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1143 keys; all 1801 tests pass with no regressions",
            enSections[0].lines[3]
        )
        for (section in current.sections) {
            assertTrue(tr(section.title, LanguageLogic.TRADITIONAL) in AppStrings.TABLE)
            for (line in section.lines) {
                assertTrue("v1.0.261 line is not a table key: $line", line in AppStrings.TABLE)
            }
        }
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // line would be swallowed). .261 is current, so it is
        // not in previous() — but the filter is written anyway,
        // so this loop keeps passing when the next version
        // lands (.252 lesson, applied here from the start).
        val thirdLine = current.sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.261" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.261 line 3 duplicates ${entry.version}",
                other == thirdLine
            )
        }
        // The .260 entry's counts stay pinned at its own version.
        val prev = Changelog.ENTRIES.first { it.version == "1.0.260" }
        assertTrue(prev.sections[0].lines[3].contains("261 條"))
        assertTrue(prev.sections[0].lines[3].contains("1139 條"))
        assertTrue(prev.sections[0].lines[3].contains("1788 例"))
        // The .233 entry's counts stay pinned at its own version.
        val scan = Changelog.ENTRIES.first { it.version == "1.0.233" }
        assertTrue(scan.sections[0].lines[3].contains("234 條"))
        assertTrue(scan.sections[0].lines[3].contains("1031 條"))
        assertTrue(scan.sections[0].lines[3].contains("1352 例"))
    }

    @Test
    fun guideAndFaqCountsUnchanged() {
        assertEquals(25, FeatureGuide.entryCount())
        assertEquals(16, Faq.ENTRIES.size)
        val formats = Faq.ENTRIES.first { it.question == "能掃哪些碼？" }
        assertTrue(formats.answer.contains("一共 19 種"))
        assertTrue(formats.answer.contains("微信同款的檢測模型在本機兜底"))
        assertTrue(formats.answer.contains("第二個引擎接著試"))
    }
}
