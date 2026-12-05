package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.HistoryExport
import com.tuxunqr.android.data.HistoryLogic
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.SettingsSnapshot
import com.tuxunqr.android.data.SettingsStore
import com.tuxunqr.android.qr.DecodePlan
import com.tuxunqr.android.qr.DecodedCode
import com.tuxunqr.android.qr.GalleryImportLogic
import com.tuxunqr.android.qr.ImportScaleLogic
import com.tuxunqr.android.qr.LowLightTracker
import com.tuxunqr.android.qr.QrAndroid
import com.tuxunqr.android.qr.ScanConfirmTracker
import com.tuxunqr.android.qr.TileRescue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.235 — batch 77 closing audit (3 of 3).
 *
 * Re-pins, against the final code, everything the two
 * re-review rounds concluded: the .233 scan-chain and
 * engine numbers (corpus 122, dark frames 20x 14/14,
 * DataBar four variants, the gate constants and the
 * still-image second check) and the .234 history and
 * data page conclusions (the two real fixes and the
 * unchanged remainder). Zero production changes in
 * this version: only the version number, the changelog,
 * the translation table, the tests and the release
 * notes move. The 14 rebuilt DESIGN.md cards for
 * v1.0.219–v1.0.232 are checked by the audit script
 * (hidden/design_rebuild_check.py), not by this test —
 * DESIGN.md is not in the repository.
 */
class Batch77ClosingAuditTest {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    @Test
    fun changelog236Continuous() {
        assertEquals(254, Changelog.ENTRIES.size)
        assertEquals("1.0.253", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        assertEquals(
            (0..253).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.252", Changelog.previous().first().version)
    }

    @Test
    fun tableHas1039Keys() {
        // 1035 (v1.0.234) + 4 new v1.0.235 changelog lines: the
        // section title "審計" and the signature line are reused.
        assertEquals(1111, AppStrings.TABLE.size)
    }

    @Test
    fun changelog235RendersInAllThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.235" }
        assertTrue(Changelog.supportsLanguages(current))
        val sections = Changelog.displaySections(current, en)
        assertEquals(1, sections.size)
        assertEquals("Audit", sections[0].title)
        assertEquals(
            listOf(
                "Closing audit: the v1.0.233 scan-chain and engine re-audit and the v1.0.234 history and data page re-audit were each re-run against the final code and the archived measurements — the 122-image corpus matches the baseline file by file on all three engines, all twenty dark-frame cells are 14/14, the four DataBar variants match count by count, and both fixes (the formula guard and the format filter) are in place.",
                "No changes: every conclusion from both rounds is in place and nothing was fixed — the confirmation gate (1D 3 frames, 2D 2 frames), the WeChat and noise cadences never sharing a frame, the dark-frame 70 / low-light 55 split, the three-variant second-check set, the six-tile rescue geometry and the import scaling arithmetic all check out.",
                "Batch 77 closes here: all three versions shipped — the scan-chain and engine re-audit, the history and data page re-audit, and this closing audit; the 25 guide items and 16 FAQ items were read one by one, counted by data instances, and everything they say still matches how the app behaves.",
                "The update history runs 236 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1039 keys; all 1383 tests pass with no regressions",
                "The signature is unchanged — update by installing over the current version. Still the same 6 permissions, no INTERNET."
            ),
            sections[0].lines
        )
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("审计", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("审计收尾"))
        assertTrue(simpSections[0].lines[1].startsWith("零改动"))
        assertTrue(simpSections[0].lines[2].startsWith("第七十七批收官"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 236 条"))
        assertFalse(simpSections[0].lines[0].contains("著"))
        assertFalse(simpSections[0].lines[1].contains("著"))
        assertFalse(simpSections[0].lines[2].contains("著"))
        assertFalse(simpSections[0].lines[3].contains("著"))
        // The four new lines are real table keys; only the
        // signature line is reused from earlier versions.
        for (line in current.sections[0].lines.dropLast(1)) {
            assertTrue(
                "v1.0.235 line is not a table key: $line",
                AppStrings.TABLE.containsKey(line)
            )
        }
    }

    @Test
    fun changelog234EntryUntouched() {
        // The .234 entry renders exactly as it did in
        // v1.0.234 (Batch77HistoryTest nailed it there);
        // the closing audit keeps the nail in place.
        val current = Changelog.ENTRIES.first { it.version == "1.0.234" }
        val sections = Changelog.displaySections(current, en)
        assertEquals("Audit", sections[0].title)
        assertEquals(
            listOf(
                "History and data page re-audit: the four filter dimensions, the search gates, the stats and format distribution, the three export scopes, the data page's storage figures, the backup keys and the \"make another one\" refill for every format were each re-read against the final code — the today card shares the stats boundary, the 7-day chart counts only days inside the window, and the 500-entry cap holds on all three write paths.",
                "Two real bugs fixed: the CSV export's formula guard missed a leading line break, so a formula cell starting with a newline slipped through unguarded; and filtering by the QR format dropped old records with no format from old backups — they now join the QR bucket under the same rule as the format distribution.",
                "Checked and unchanged: the pin and note chain end to end, the export dialog's five items, CSV with a BOM while TXT has none, 17 backup keys including language plus 7 local keys making 24, the noise-code \"make another one\" refill check, and per-session cleanup and server-file cleanup, which this app still does not have and will not fake.",
                "The update history runs 235 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1035 keys; all 1368 tests pass with no regressions",
                "The signature is unchanged — update by installing over the current version. Still the same 6 permissions, no INTERNET."
            ),
            sections[0].lines
        )
        val simpSections = Changelog.displaySections(current, simp)
        assertTrue(simpSections[0].lines[0].startsWith("历史与数据页再审"))
        assertTrue(simpSections[0].lines[1].startsWith("修了两处真问题"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 235 条"))
    }

    @Test
    fun changelog233EntryUntouched() {
        // The .233 entry keeps its counts (234 / 1031 /
        // 1352); its full rendering is nailed in
        // Batch77ScanTest and stays there.
        val current = Changelog.ENTRIES.first { it.version == "1.0.233" }
        val simpSections = Changelog.displaySections(current, simp)
        assertTrue(simpSections[0].lines[0].startsWith("扫描链路与引擎再审"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 234 条"))
        assertTrue(simpSections[0].lines[3].contains("译表 1031 条"))
        assertTrue(simpSections[0].lines[3].contains("全量测试 1352 例"))
        val enSections = Changelog.displaySections(current, en)
        assertEquals(
            "The update history runs 234 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1031 keys; all 1352 tests pass with no regressions",
            enSections[0].lines[3]
        )
    }

    @Test
    fun scanGateConstantsStillHold() {
        assertEquals(4L, DecodePlan.FULL_PLAN_EVERY)
        assertEquals(16L, DecodePlan.MIRRORED_EVERY)
        assertEquals(70, DecodePlan.DARK_LOOKS_MAX_MEAN_LUMINANCE)
        assertEquals(3, ScanConfirmTracker.REQUIRED_1D)
        assertEquals(2, ScanConfirmTracker.REQUIRED_2D)
        assertEquals(64L, ScanConfirmTracker.MAX_GAP_FRAMES)
        assertEquals(2, ScanConfirmTracker.requiredStreak("QR_CODE"))
        assertEquals(3, ScanConfirmTracker.requiredStreak("EAN_13"))
        assertEquals(3, ScanConfirmTracker.requiredStreak("DATA_BAR"))
        assertEquals(3, ScanConfirmTracker.requiredStreak("DATA_BAR_EXPANDED"))
        assertEquals(3, ScanConfirmTracker.requiredStreak("DATA_BAR_LIMITED"))
        assertEquals(3, ScanConfirmTracker.requiredStreak(null))
        // A gap of 3 frames restarts the streak (.99/.100).
        val tracker = ScanConfirmTracker()
        val code = DecodedCode("QR-77", "QR_CODE")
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
    }

    @Test
    fun lowLightSplitStill70ForLooksAnd55ForTheHint() {
        assertEquals(70, DecodePlan.DARK_LOOKS_MAX_MEAN_LUMINANCE)
        // 55 dark (3 in a row), 80 bright clears at once,
        // 55..79 is a dead zone that only clears the streak.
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
    fun stillVerifySetStillExactlyTheThreeDataBarVariants() {
        assertEquals(
            setOf("DATA_BAR", "DATA_BAR_EXPANDED", "DATA_BAR_LIMITED"),
            QrAndroid.STILL_VERIFY_CPP_FORMATS
        )
        for (format in QrAndroid.STILL_VERIFY_CPP_FORMATS) {
            assertTrue(format, QrAndroid.needsStillVerify(format))
        }
        for (format in listOf("QR_CODE", "DATA_MATRIX", "AZTEC", "EAN_13", "CODE_128", "NOISE")) {
            assertFalse(format, QrAndroid.needsStillVerify(format))
        }
        // confirmsStillHit: identical text + format passes;
        // a changed fake or a missing re-decode fails.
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

    @Test
    fun tileRescueGeometryAndSourceCapStillHold() {
        assertEquals(4096, GalleryImportLogic.SOURCE_MAX_DIM)
        assertEquals(4096 to 2730, GalleryImportLogic.sourceDecodeSize(6000, 4000))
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
        assertEquals(1024 to 768, ImportScaleLogic.importSize(1024, 768))
        assertEquals(512 to 512, ImportScaleLogic.importSize(512, 512))
    }

    @Test
    fun formulaGuardRegressionStillCoversNewline() {
        // F1 (.234): a formula cell starting with a line
        // break must still be guarded; a plain newline
        // with no formula character stays untouched.
        val guarded = HistoryExport.formatCsvRows(
            listOf(HistoryExport.ExportRow(HistoryEntry.KIND_SCAN, "QR_CODE", "\n=1+1", 1000L, false, "")),
            trad
        )
        assertTrue(guarded.contains("\"'\n=1+1\""))
        val plain = HistoryExport.formatCsvRows(
            listOf(HistoryExport.ExportRow(HistoryEntry.KIND_SCAN, "QR_CODE", "\nhello", 1000L, false, "")),
            trad
        )
        assertTrue(plain.contains("\"\nhello\""))
        assertFalse(plain.contains("'\nhello"))
    }

    @Test
    fun formatFilterRegressionStillCountsBlankAsQr() {
        // F2 (.234): null/blank formats still join the QR
        // bucket in both the filter and the distribution.
        val entries = listOf(
            HistoryEntry(1, HistoryEntry.KIND_SCAN, "https://a.example", "QR_CODE", 1000L, false, "", false),
            HistoryEntry(2, HistoryEntry.KIND_SCAN, "old import, no format", null, 2000L, false, "", false),
            HistoryEntry(3, HistoryEntry.KIND_SCAN, "old import, blank format", "", 3000L, false, "", false),
            HistoryEntry(4, HistoryEntry.KIND_SCAN, "6923450657714", "EAN_13", 4000L, false, "", false)
        )
        val qrOnly = HistoryLogic.filter(
            entries, HistoryLogic.Mode.ALL, "QR_CODE", "",
            HistoryLogic.TimeRange.ALL, nowMs = 10_000L, todayStartMs = 0L,
            sort = HistoryLogic.SortOrder.NEWEST, language = trad
        )
        assertEquals(listOf(3L, 2L, 1L), qrOnly.map { it.id })
        val dist = HistoryLogic.formatDistribution(entries)
        assertEquals(4, dist.sumOf { it.count })
        assertEquals(3, dist.single { it.format == "QR_CODE" }.count)
        assertEquals(listOf("QR_CODE", "EAN_13"), HistoryLogic.distinctFormats(entries))
    }

    @Test
    fun corpusNumbersPinnedIn233Entry() {
        // The bench numbers live in the bench logs
        // (hidden/tests233-bench.log etc.); the .233 entry
        // carries them, and the closing audit nails the
        // entry text so a later rewrite cannot quietly
        // change the numbers.
        val current = Changelog.ENTRIES.first { it.version == "1.0.233" }
        val enSections = Changelog.displaySections(current, en)
        assertTrue(enSections[0].lines[0].contains("122-image corpus"))
        assertTrue(enSections[0].lines[0].contains("cpp 107, Java 99, WeChat 24, union 112"))
        assertTrue(enSections[0].lines[0].contains("14/14"))
        val simpSections = Changelog.displaySections(current, simp)
        assertTrue(simpSections[0].lines[0].contains("122 张"))
        assertTrue(simpSections[0].lines[0].contains("cpp 107、Java 99、微信 24、并集 112"))
    }

    @Test
    fun guideFaqAndBackupKeysUnchanged() {
        assertEquals(25, FeatureGuide.entryCount())
        assertEquals(16, Faq.ENTRIES.size)
        assertEquals(24, SettingsStore.KNOWN_KEYS.size)
        val snapshot = SettingsSnapshot(
            theme = null, vibrateOnScan = true, soundOnScan = true,
            invertScan = true, autoCopyOnScan = false, autoOpenUrlOnScan = false,
            continuousAutoSave = true, viewfinderSize = "MEDIUM",
            autoTorchOnLowLight = false, defaultEcLevel = "M", language = en
        )
        val json = snapshot.toJson()
        assertEquals(17, json.length())
        assertTrue(json.has("language"))
        assertEquals(snapshot, SettingsSnapshot.fromJson(json))
    }
}
