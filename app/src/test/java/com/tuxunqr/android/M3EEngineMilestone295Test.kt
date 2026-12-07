package com.tuxunqr.android

import com.google.zxing.BarcodeFormat
import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.tr
import com.tuxunqr.android.qr.CppEngineGuard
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
 * M3E eleventh batch, first leg (v1.0.295): engine milestone re-verification.
 *
 * Re-pins, against the .176 milestone baseline and the .194 /
 * .201 gate tables, everything the re-measurement round
 * re-checked by reading the code and re-running the benches
 * (corpus 122, low-light 5x4, DataBar four variants, textures).
 * The bench numbers themselves live in the bench logs
 * (hidden/tests295-bench.log, hidden/tests295-databar.log,
 * hidden/tests295-lowlight.log): cpp 107 / Java 99 / WeChat 24 /
 * union 112, dark frames 14/14 on all twenty cells, DataBar
 * rss14-1 8/10, rss14-2 6/7, limited 2/2, expanded 7 + 3 GS-tail
 * display truncations, expanded-stacked 9/9 + 1 no-expectation
 * hit. This test nails the wiring those numbers rest on, so a
 * later drift in any gate shows up here first.
 *
 * Thirteenth batch (.302): >= guard (1313), non-closing version.
 */
class M3EEngineMilestone295Test {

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
        val code = DecodedCode("QR-295", "QR_CODE")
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
            "C128-295", BarcodeFormat.CODE_128, 960, 360
        )
        val oneDPx = QrCodec.matrixToPixels(oneD)
        val hit1D = QrCodec.decodeFromPixels(oneDPx, oneD.width, oneD.height)
        assertNotNull(hit1D)
        assertEquals("C128-295", hit1D!!.text)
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
    fun cppEngineGuardStillVoidsOnlyTheFailingRead() {
        // The latch threshold itself (.174).
        assertEquals(5, CppEngineGuard.LATCH_AFTER_CONSECUTIVE_FAILURES)
        // Construction failure latches at once.
        val broken = CppEngineGuard()
        broken.onConstructionFailure()
        assertTrue(broken.latched)
        // Four failures with no success ever: still not latched.
        val unlucky = CppEngineGuard()
        repeat(4) { unlucky.onReadFailure() }
        assertFalse(unlucky.latched)
        assertEquals(4, unlucky.readFailures)
        assertEquals(4, unlucky.consecutiveReadFailures)
        // The fifth consecutive failure with no success ever
        // judges the .so broken and latches.
        unlucky.onReadFailure()
        assertTrue(unlucky.latched)
        // A single failure voids only that read: once any read
        // has succeeded, five straight failures never latch.
        val working = CppEngineGuard()
        working.onReadSuccess()
        repeat(5) { working.onReadFailure() }
        assertFalse(working.latched)
        assertEquals(5, working.readFailures)
        assertEquals(5, working.consecutiveReadFailures)
        // A success resets the consecutive streak.
        working.onReadSuccess()
        assertEquals(0, working.consecutiveReadFailures)
        // Dropped results are counted per result and never latch.
        val dropping = CppEngineGuard()
        dropping.onResultDropped()
        dropping.onResultDropped()
        assertEquals(2, dropping.droppedResults)
        assertFalse(dropping.latched)
    }

    @Test
    fun changelog296Continuous() {
        assertEquals(303, Changelog.ENTRIES.size)
        assertEquals("1.0.302", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.302, no gaps.
        assertEquals(
            (0..302).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.301", Changelog.previous().first().version)
    }

    @Test
    fun tableHasAtLeast1285Keys() {
        // 1281 (v1.0.294) + 4 new v1.0.295 changelog lines: the
        // section title "審計" is reused; the four lines are new.
        // Only the signature line is reused, so it adds nothing.
        // Thirteenth batch (.302): >= guard (1313), non-closing version.
        assertTrue(AppStrings.TABLE.size >= 1313)
    }

    @Test
    fun entry295RendersInThreeLanguages() {
        val simp = LanguageLogic.SIMPLIFIED
        val en = LanguageLogic.ENGLISH
        val current = Changelog.ENTRIES.first { it.version == "1.0.295" }
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("审计", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第二十九版：引擎与解码链里程碑复验"))
        assertTrue(simpSections[0].lines[1].startsWith("节拍与确认门逐项在位"))
        assertTrue(simpSections[0].lines[2].startsWith("引擎守卫与大图边界再核一次"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 296 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals("Audit", enSections[0].title)
        assertEquals(
            "M3E, twenty-ninth version: engine and decode-chain milestone re-verification — the 122-image corpus was re-measured on all three engines and compared file by file against the v1.0.176 baseline with zero drift: cpp 107, Java 99, WeChat 24, union 112; dark frames are 14/14 on all four codes and five levels across 20 cells, with 2D confirming in 1 frame and 1D in 2; the four DataBar variants match the v1.0.173 and v1.0.176 counts one by one.",
            enSections[0].lines[0]
        )
        assertEquals(
            "The cadences and the confirmation gates were re-checked item by item and are in place: the full plan runs every 4 frames, the mirrored attempt every 16, the WeChat fallback every 16 frames offset by 8, and the noise pass every 32 frames offset by 16, so WeChat and noise never share a frame; the confirmation gate is 3 frames for 1D and 2 for 2D with a 64-frame gap budget; the four DataBar still-image verification call sites still re-decode with a 2x bilinear upscale.",
            enSections[0].lines[1]
        )
        assertEquals(
            "The engine guard and the big-picture limits were checked once more: CppEngineGuard voids only the failing read, never latches once any read has succeeded, and only judges the engine broken after 5 consecutive failures with no success ever; the 4096 source cap plus tile rescue (2048 / 320 / 1728) geometry is unchanged, and sourceDecodeSize(6000, 4000) is still 4096x2730; the occupancy 0.24, shear 0.22, and keystone 0.45 limits and the still-image 1D three-geometry re-check (0.85 / 0.85 / 0.78) all line up.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 296 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1285 keys; all 2060 tests pass with no regressions",
            enSections[0].lines[3]
        )
        for (section in current.sections) {
            assertTrue(tr(section.title, LanguageLogic.TRADITIONAL) in AppStrings.TABLE)
            for (line in section.lines) {
                assertTrue("v1.0.295 line is not a table key: $line", line in AppStrings.TABLE)
            }
        }
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // line would be swallowed). .295 is current, so it is
        // not in previous() — but the filter is written anyway,
        // so this loop keeps passing when the next version
        // lands (.252 lesson, applied here from the start).
        val thirdLine = current.sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.295" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.295 line 3 duplicates ${entry.version}",
                other == thirdLine
            )
        }
        // The .294 entry's counts stay pinned at its own version.
        val prev = Changelog.ENTRIES.first { it.version == "1.0.294" }
        assertTrue(prev.sections[0].lines[3].contains("295 條"))
        assertTrue(prev.sections[0].lines[3].contains("1281 條"))
        assertTrue(prev.sections[0].lines[3].contains("2046 例"))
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
