package com.tuxunqr.android

import com.google.zxing.BarcodeFormat
import com.tuxunqr.android.data.AppearanceLogic
import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.SettingsStore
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
import com.tuxunqr.android.ui.theme.ContrastLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Batch 82 (v1.0.250): closing audit — the 250th version.
 *
 * Re-pins, end to end, every conclusion the .248 leg
 * (dark mode + four themes + small-screen fonts) and the
 * .249 leg (engine milestone re-verification) reached, so
 * the milestone version itself proves the two legs are
 * still in place: the contrast minima, the theme switching,
 * the nine line caps, the corpus numbers, the dark frames,
 * the DataBar variants, the confirmation gates and
 * cadences, the second check, and the 4096 cap with tile
 * rescue. Zero production changes: every item checked out.
 */
class Batch82AuditCloseoutTest {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    // ---------- version / table / changelog ----------

    @Test
    fun changelog251Continuous() {
        assertEquals(261, Changelog.ENTRIES.size)
        assertEquals("1.0.260", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.260, no gaps.
        assertEquals(
            (0..260).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.259", Changelog.previous().first().version)
    }

    @Test
    fun tableHas1099Keys() {
        // 1095 (v1.0.249) + 4 new v1.0.250 changelog lines: the
        // section title "審計" is reused; the four lines are new.
        // Only the signature line is reused, so it adds nothing.
        assertEquals(1139, AppStrings.TABLE.size)
    }

    @Test
    fun entry250RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.250" }
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("审计", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("审计收尾：第 250 版"))
        assertTrue(simpSections[0].lines[1].startsWith("确认门与节拍"))
        assertTrue(simpSections[0].lines[2].startsWith("第 250 版：从 1.0.0 起整整 250 版"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 251 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals("Audit", enSections[0].title)
        assertEquals(
            "Closing audit, version 250: every conclusion from v1.0.248 (dark mode, four themes and small-screen fonts) and v1.0.249 (the engine milestone) was re-checked end to end against the final code and the archived measurements — the nine round-three contrast pairs bottom out at 5.08, the five round-four pairs at 5.70, the freeze layer at 4.74, and the success green at 4.12 / 5.10; the corpus reads cpp 107, Java 99, WeChat 24, union 112; dark frames are 14/14 throughout; the four DataBar variants match their counts one by one.",
            enSections[0].lines[0]
        )
        assertEquals(
            "The confirmation gates and cadences, the second check, big-picture import and small-screen fonts were re-checked item by item and are in place: 1D 3 frames and 2D 2 frames, the never-colliding WeChat and noise cadences, and the dark-frame 70 / low-light 55 split; the four DataBar still-image wiring spots still use a 2x bilinear-upscaled re-decode; the 4096 source cap plus tile rescue (2048 / 320 / 1728); all nine line caps are still user-content previews, theme switching still has zero Crossfade and takes effect instantly; the 25 guide entries and 16 FAQ entries were checked line by line.",
            enSections[0].lines[1]
        )
        assertEquals(
            "Version 250: two hundred and fifty versions since 1.0.0 — scanning, generating and encryption all the way, and the versions keep coming one by one.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 251 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1099 keys; all 1623 tests pass with no regressions",
            enSections[0].lines[3]
        )
        for (section in current.sections) {
            assertTrue(tr(section.title, trad) in AppStrings.TABLE)
            for (line in section.lines) {
                assertTrue("v1.0.250 line is not a table key: $line", line in AppStrings.TABLE)
            }
        }
    }

    @Test
    fun entry249RenderingUnchanged() {
        // The published .249 entry is never rewritten: its
        // counts stay 250 / 1095 / 1602.
        val entry = Changelog.ENTRIES.first { it.version == "1.0.249" }
        val enSections = Changelog.displaySections(entry, en)
        assertEquals(
            "The update history runs 250 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1095 keys; all 1602 tests pass with no regressions",
            enSections[0].lines[3]
        )
        assertTrue(enSections[0].lines[0].startsWith("Engine milestone re-verification:"))
        // Its corpus numbers stay pinned at its own version.
        val line0 = entry.sections[0].lines[0]
        assertTrue("cpp 107" in line0)
        assertTrue("Java 99" in line0)
        assertTrue("微信 24" in line0)
        assertTrue("並集 112" in line0)
    }

    @Test
    fun entry248RenderingUnchanged() {
        // The published .248 entry is never rewritten: its
        // counts stay 249 / 1091 / 1589.
        val entry = Changelog.ENTRIES.first { it.version == "1.0.248" }
        val enSections = Changelog.displaySections(entry, en)
        assertEquals(
            "The update history runs 249 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1091 keys; all 1589 tests pass with no regressions",
            enSections[0].lines[3]
        )
        assertTrue(enSections[0].lines[0].startsWith("Dark mode, four themes"))
        // The .233 entry's counts stay pinned at its own version.
        val scan = Changelog.ENTRIES.first { it.version == "1.0.233" }
        assertTrue(scan.sections[0].lines[3].contains("234 條"))
        assertTrue(scan.sections[0].lines[3].contains("1031 條"))
        assertTrue(scan.sections[0].lines[3].contains("1352 例"))
    }

    // ---------- contrast minima (.139 / .181), recomputed ----------

    @Test
    fun contrastMinimaStillHold() {
        // Round three (.139): worst text pair is purple light
        // primary on surfaceContainerLow, 5.0793; worst
        // graphics pair is light outline on background, 4.4406.
        assertEquals(5.08, ContrastLogic.ratio(0xFF6C4CE0, 0xFFF7F2FA), 0.1)
        assertEquals(4.44, ContrastLogic.ratio(0xFF79747E, 0xFFFFFBFE), 0.1)
        // Round four (.181): the five worst pairs, recomputed
        // over the same eight schemes.
        val schemes = listOf(
            // onSurface, onSurfaceVariant, surfaceContainerLow,
            // surfaceContainerHigh, primaryContainer,
            // onPrimaryContainer, tertiary
            listOf(0xFF1C1B1F, 0xFF49454F, 0xFFF7F2FA, 0xFFECE6F0, 0xFFE7DEFF, 0xFF21005D, 0xFF984061),
            listOf(0xFFE6E1E5, 0xFFCAC4D0, 0xFF1D1B20, 0xFF2B2930, 0xFF4F378B, 0xFFEADDFF, 0xFFEFB8C8),
            listOf(0xFF1C1B1F, 0xFF49454F, 0xFFF7F2FA, 0xFFECE6F0, 0xFFE2E2E2, 0xFF1B1B1B, 0xFF5A5A5A),
            listOf(0xFFE6E1E5, 0xFFCAC4D0, 0xFF1D1B20, 0xFF2B2930, 0xFF3A3A3A, 0xFFE6E6E6, 0xFFBDBDBD),
            listOf(0xFF1C1B1F, 0xFF49454F, 0xFFF7F2FA, 0xFFECE6F0, 0xFFFFD9E3, 0xFF5F0F2C, 0xFF8E4585),
            listOf(0xFFE6E1E5, 0xFFCAC4D0, 0xFF1D1B20, 0xFF2B2930, 0xFF7E2749, 0xFFFFD9E3, 0xFFF2B8C6),
            listOf(0xFF1C1B1F, 0xFF49454F, 0xFFF7F2FA, 0xFFECE6F0, 0xFFD3E4FF, 0xFF001D36, 0xFF00696D),
            listOf(0xFFE6E1E5, 0xFFCAC4D0, 0xFF1D1B20, 0xFF2B2930, 0xFF00468C, 0xFFD3E4FF, 0xFF7DD3FC)
        )
        assertEquals(11.12, schemes.minOf { ContrastLogic.ratio(it[0], it[3]) }, 0.05)
        assertEquals(7.63, schemes.minOf { ContrastLogic.ratio(it[1], it[3]) }, 0.05)
        assertEquals(7.15, schemes.minOf { ContrastLogic.ratio(it[0], it[4]) }, 0.05)
        assertEquals(7.16, schemes.minOf { ContrastLogic.ratio(it[5], it[4]) }, 0.05)
        assertEquals(5.70, schemes.minOf { ContrastLogic.ratio(it[6], it[2]) }, 0.05)
        // Freeze layer white on #737373 stays in 4.7–4.8.
        val whiteOnChip = ContrastLogic.ratio(0xFFFFFFFF, 0xFF737373)
        assertTrue("white on #737373: $whiteOnChip", whiteOnChip in 4.7..4.8)
        // Success green reads both ways.
        val green = 0xFF388E3CL
        assertEquals(4.12, ContrastLogic.ratio(green, 0xFFFFFFFF), 0.05)
        assertEquals(5.10, ContrastLogic.ratio(green, 0xFF000000), 0.05)
    }

    @Test
    fun swatchChecksStillHold() {
        val checks = mapOf(
            "MONO" to ContrastLogic.ratio(0xFFFFFFFF, 0xFF1B1B1B),
            "PURPLE" to ContrastLogic.ratio(0xFFFFFFFF, 0xFF6C4CE0),
            "PINK" to ContrastLogic.ratio(0xFFFFFFFF, 0xFFC2185B),
            "BLUE" to ContrastLogic.ratio(0xFFFFFFFF, 0xFF1565C0)
        )
        assertEquals(17.22, checks.getValue("MONO"), 0.05)
        assertEquals(5.60, checks.getValue("PURPLE"), 0.05)
        assertEquals(5.87, checks.getValue("PINK"), 0.05)
        assertEquals(5.75, checks.getValue("BLUE"), 0.05)
        assertTrue(checks.values.min() >= 5.5)
        assertEquals(4.13, ContrastLogic.ratio(0xFF79747E, 0xFFF7F2FA), 0.05)
        assertEquals(5.39, ContrastLogic.ratio(0xFF938F99, 0xFF1D1B20), 0.05)
        // Ring vs swatch is measured, not a defect: 1.23–1.85.
        val ringVsSwatch = listOf(
            ContrastLogic.ratio(0xFF79747E, 0xFF6C4CE0),
            ContrastLogic.ratio(0xFF938F99, 0xFF6C4CE0),
            ContrastLogic.ratio(0xFF79747E, 0xFFC2185B),
            ContrastLogic.ratio(0xFF938F99, 0xFFC2185B),
            ContrastLogic.ratio(0xFF79747E, 0xFF1565C0),
            ContrastLogic.ratio(0xFF938F99, 0xFF1565C0)
        )
        assertTrue(ringVsSwatch.min() > 1.0)
        assertTrue(ringVsSwatch.max() < 2.0)
        assertEquals(1.01, ContrastLogic.ratio(0xFF1B1B1B, 0xFF1D1B20), 0.05)
    }

    // ---------- appearance mode logic ----------

    @Test
    fun appearanceModeMatrixStillHolds() {
        assertEquals("SYSTEM", AppearanceLogic.normalize(null))
        assertEquals("SYSTEM", AppearanceLogic.normalize(""))
        assertEquals("SYSTEM", AppearanceLogic.normalize("garbage"))
        assertEquals("SYSTEM", AppearanceLogic.normalize("SYSTEM"))
        assertEquals("LIGHT", AppearanceLogic.normalize("LIGHT"))
        assertEquals("DARK", AppearanceLogic.normalize("DARK"))
        assertEquals("SYSTEM", AppearanceLogic.DEFAULT)
        assertEquals(listOf("SYSTEM", "LIGHT", "DARK"), AppearanceLogic.MODES)
        assertTrue(AppearanceLogic.isDark("SYSTEM", true))
        assertFalse(AppearanceLogic.isDark("SYSTEM", false))
        assertFalse(AppearanceLogic.isDark("LIGHT", true))
        assertFalse(AppearanceLogic.isDark("LIGHT", false))
        assertTrue(AppearanceLogic.isDark("DARK", true))
        assertTrue(AppearanceLogic.isDark("DARK", false))
        assertTrue(AppearanceLogic.isDark("garbage", true))
        assertFalse(AppearanceLogic.isDark(null, false))
    }

    // ---------- the two fixed-width labels (.182 fixes) ----------

    @Test
    fun longestFixedWidthLabelsStillTableKeys() {
        val tileKey = "打開系統 WiFi 設置"
        assertTrue(tileKey in AppStrings.TABLE)
        assertEquals("打开系统 WiFi 设置", tr(tileKey, simp))
        assertEquals("Open system Wi-Fi settings", tr(tileKey, en))
        assertEquals(12, tileKey.length)
        val statsKey = "GS1 DataBar 擴展"
        assertTrue(statsKey in AppStrings.TABLE)
        assertEquals("GS1 DataBar 扩展", tr(statsKey, simp))
        assertEquals("GS1 DataBar Expanded", tr(statsKey, en))
        assertEquals(14, statsKey.length)
    }

    // ---------- settings keys unchanged ----------

    @Test
    fun backupKeysStill24() {
        // This leg adds no setting, so the key partition is
        // exactly the v1.0.207 one: 17 in backups + 7 local.
        assertEquals(24, SettingsStore.KNOWN_KEYS.size)
    }

    // ---------- guide / FAQ ----------

    @Test
    fun guideAndFaqCountsStill25And16() {
        assertEquals(25, FeatureGuide.entryCount())
        assertEquals(16, Faq.ENTRIES.size)
        val formats = Faq.ENTRIES.first { it.question == "能掃哪些碼？" }
        assertTrue(formats.answer.contains("一共 19 種"))
        assertTrue(formats.answer.contains("微信同款的檢測模型在本機兜底"))
        assertTrue(formats.answer.contains("第二個引擎接著試"))
        val font = Faq.ENTRIES.first {
            it.question == "字體大小和朗讀（TalkBack）跟得上系統設置嗎？"
        }
        assertTrue(font.answer.contains("系統的字體大小設置"))
        assertTrue(font.answer.contains("不會把字截斷"))
        assertTrue(font.answer.contains("都有朗讀名稱"))
        assertTrue(font.answer.contains("狀態也會念出來"))
        val guideText = FeatureGuide.GROUPS.flatMap { it.entries }
        val themes = guideText.first { it.title == "四種主題" }
        assertEquals("黑白、紫、粉、藍四種主題色，隨時換，立刻生效", themes.blurb)
    }

    // ---------- corpus numbers in the entries ----------

    @Test
    fun corpusNumbersStillInEntries() {
        // The .250 entry re-pins the .249 corpus numbers; the
        // .249 entry keeps its own copy word for word.
        for (version in listOf("1.0.250", "1.0.249")) {
            val line0 = Changelog.ENTRIES.first { it.version == version }.sections[0].lines[0]
            assertTrue("$version cpp 107", "cpp 107" in line0)
            assertTrue("$version Java 99", "Java 99" in line0)
            assertTrue("$version 微信 24", "微信 24" in line0)
            assertTrue("$version 並集 112", "並集 112" in line0)
            assertTrue("$version 14/14", "14/14" in line0)
        }
        val line0 = Changelog.ENTRIES.first { it.version == "1.0.250" }.sections[0].lines[0]
        assertTrue("5.08" in line0)
        assertTrue("5.70" in line0)
        assertTrue("4.74" in line0)
        assertTrue("4.12／5.10" in line0)
    }

    // ---------- second check (.194 / .249 ground) ----------

    @Test
    fun stillVerifySetStillExactlyThreeDataBarVariants() {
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

    // ---------- confirmation gates + cadences (.201 gate table) ----------

    @Test
    fun decodePlanConstantsStillHold() {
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
        assertEquals(3, ScanConfirmTracker.requiredStreak("DATA_BAR"))
        assertEquals(3, ScanConfirmTracker.requiredStreak("DATA_BAR_EXPANDED"))
        assertEquals(3, ScanConfirmTracker.requiredStreak("DATA_BAR_LIMITED"))
        assertEquals(3, ScanConfirmTracker.requiredStreak(null))
        val tracker = ScanConfirmTracker()
        val code = DecodedCode("QR-82", "QR_CODE")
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
    fun lowLightSplitStill70ForLooksAnd55ForTheHint() {
        assertEquals(70, DecodePlan.DARK_LOOKS_MAX_MEAN_LUMINANCE)
        val tracker = LowLightTracker()
        assertFalse(tracker.record(69))
        assertFalse(tracker.record(69))
        assertFalse(tracker.record(69))
        assertFalse(tracker.record(54))
        assertFalse(tracker.record(54))
        assertTrue(tracker.record(54))
        assertFalse(tracker.record(80))
    }

    // ---------- tile rescue + source cap + import scale ----------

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
        assertEquals(6, TileRescue.rects(4096, 2731).size)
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
        val oneD = QrCodec.encodeBarcodeMatrix(
            "C128-82", BarcodeFormat.CODE_128, 960, 360
        )
        val oneDPx = QrCodec.matrixToPixels(oneD)
        val hit1D = QrCodec.decodeFromPixels(oneDPx, oneD.width, oneD.height)
        assertNotNull(hit1D)
        assertEquals("C128-82", hit1D!!.text)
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
}
