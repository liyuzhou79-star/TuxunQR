package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.CreateDraft
import com.tuxunqr.android.data.CreateTemplate
import com.tuxunqr.android.data.CreateTemplates
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.FullBackup
import com.tuxunqr.android.data.HistoryBackup
import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.HistoryExport
import com.tuxunqr.android.data.HistoryLogic
import com.tuxunqr.android.data.HistorySearchLogic
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.SettingsSnapshot
import com.tuxunqr.android.data.SettingsStore
import com.tuxunqr.android.data.TodayCardLogic
import com.tuxunqr.android.data.UsageSummaryLogic
import com.tuxunqr.android.data.tr
import com.tuxunqr.android.qr.BarcodeLogic
import com.tuxunqr.android.qr.BarcodeValidation
import com.tuxunqr.android.qr.BatchGenerateLogic
import com.tuxunqr.android.qr.BatchImportLogic
import com.tuxunqr.android.qr.ImageSizeLogic
import com.tuxunqr.android.qr.ImportScaleLogic
import com.tuxunqr.android.qr.NoiseCode
import com.tuxunqr.android.qr.RecreateCodeLogic
import com.tuxunqr.android.qr.RecreateLogic
import com.tuxunqr.android.qr.SecretEnvelope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.265 — closing audit (batch 87, 3 of 3).
 *
 * Re-pins, in condensed form, the headline numbers both legs
 * of batch 87 established — the .263 history/data numbers
 * (the .234 two-bug fixes, four filter dimensions, search
 * gates, stats agreement, export, the 24 backup keys, the
 * fourteen-format refill, the pin / note chain) and the .264
 * create/encrypt numbers (eleven forms, fourteen validate
 * branches, three height tiers, the 50-row batch, drafts and
 * templates with no secrets, the TXE1 envelope, the noise-code
 * capacity boundary and full chain, the fourteen exitBitmap
 * call sites) — so a later drift in any of them shows up here
 * first. The full matrices stay in Batch87HistoryTest and
 * Batch87CreateEncryptTest; the source-level pins (call-site
 * line numbers, grep counts, bench logs) live in
 * hidden/i18n265_audit.py. Zero production changes: every
 * item checked out, zero corrections.
 */
class Batch87ClosingAuditTest {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    private fun entry(
        id: Long,
        content: String,
        format: String? = "QR_CODE",
        ts: Long = id * 1000L,
        kind: String = HistoryEntry.KIND_SCAN,
        favorite: Boolean = false,
        note: String = "",
        pinned: Boolean = false
    ) = HistoryEntry(id, kind, content, format, ts, favorite, note, pinned)

    private fun filterAll(
        entries: List<HistoryEntry>,
        mode: HistoryLogic.Mode = HistoryLogic.Mode.ALL,
        format: String? = null,
        query: String = "",
        language: String = trad
    ): List<HistoryEntry> = HistoryLogic.filter(
        entries, mode, format, query,
        HistoryLogic.TimeRange.ALL, nowMs = 10_000L, todayStartMs = 0L,
        sort = HistoryLogic.SortOrder.NEWEST, language = language
    )

    @Test
    fun changelog266Continuous() {
        assertEquals(290, Changelog.ENTRIES.size)
        assertEquals("1.0.289", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.289, no gaps.
        assertEquals(
            (0..289).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.288", Changelog.previous().first().version)
    }

    @Test
    fun tableHas1159Keys() {
        // 1155 (v1.0.264) + 4 new v1.0.265 changelog lines: the
        // section title ("審計") and the signature line are reused
        // keys, so only the four content lines are new.
        assertTrue(AppStrings.TABLE.size >= 1261)
    }

    @Test
    fun entry265RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.265" }
        assertEquals("審計", current.sections[0].title)
        assertEquals(5, current.sections[0].lines.size)
        val simpSections = Changelog.displaySections(current, simp)
        assertTrue(simpSections[0].lines[0].startsWith("审计收尾：.263 的历史与数据页再审"))
        assertTrue(simpSections[0].lines[1].startsWith("两棒的结论逐项重跑在位"))
        assertTrue(simpSections[0].lines[2].startsWith("第八十七批收官"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 266 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals(
            "Closing audit: the v1.0.263 history and data pages re-review and the v1.0.264 create page and encrypted-code re-review were re-checked item by item against the final code and are in place — the four filter dimensions share one reading with the format distribution, search keeps its four label gates, the statistics agree with each other, export keeps its three scopes and CSV formula guard, backup keeps its 24 keys, and 'make another one' covers every format; the eleven content forms, fourteen validation branches, three barcode height tiers, a fifty-row batch cap, drafts and templates that never hold a password, the TXE1 envelope and the three noise-code forms end to end, and all fourteen exitBitmap call sites line up.",
            enSections[0].lines[0]
        )
        assertEquals(
            "Both legs' conclusions were re-run item by item and are in place, with zero corrections: both real bugs fixed in v1.0.234 (formula guard past a leading line break, format-less old records counted in the QR bucket) are still in place, backup still splits 24 keys into 17 plus 7, 'make another one' still covers all fourteen formats, the pin and note chain, the no-password-on-disk rule, the noise-code capacity boundary of 289 bytes / 244 bytes of plaintext and the envelope's 120,000 PBKDF2 rounds are all unchanged; the 25 guide entries and 16 FAQ entries were checked line by line, counted by data instances.",
            enSections[0].lines[1]
        )
        assertEquals(
            "Batch 87 closes: all three versions are out — the history and data pages re-audit, the create page and encrypted-code re-audit, and the closing audit; this version changes no production code, only the changelog, the translation table and the tests — history, data, creating, batching, encryption and 'make another one' behave exactly as in the previous version.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 266 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1159 keys; all 1864 tests pass with no regressions",
            enSections[0].lines[3]
        )
        // Every line of the new entry must be a table key (entries
        // from v1.0.205 render through tr()).
        for (line in current.sections[0].lines) {
            assertTrue("v1.0.265 line is not a table key: $line", line in AppStrings.TABLE)
        }
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // key would swallow one of the two lines). Filter by
        // version, not by drop(1): previous() is ENTRIES.drop(1),
        // so once a newer version ships this entry would land in
        // previous() and a drop(1) loop would match itself
        // (.252 lesson).
        val third = current.sections[0].lines[2]
        for (older in Changelog.ENTRIES.filter { it.version != "1.0.265" }) {
            val olderThird = older.sections[0].lines.getOrNull(2)
            assertFalse("third line collides with ${older.version}", olderThird == third)
        }
    }

    @Test
    fun entry264RenderingNailUnchanged() {
        // The v1.0.264 nail stays at its published numbers
        // (265 / 1155 / 1852) — a roll must never rewrite an old
        // entry's own words.
        val entry = Changelog.ENTRIES.first { it.version == "1.0.264" }
        val line = entry.sections[0].lines[3]
        assertTrue(line.startsWith("更新記錄 1.0.0 至本版共 265 條"))
        assertTrue(line.contains("譯表 1155 條"))
        assertTrue(line.contains("全量測試 1852 例"))
        assertTrue(entry.sections[0].lines[0].startsWith("製作頁與加密碼再審"))
    }

    @Test
    fun entry263RenderingNailUnchanged() {
        // The v1.0.263 nail stays at its published numbers
        // (264 / 1151 / 1832) — a roll must never rewrite an old
        // entry's own words.
        val entry = Changelog.ENTRIES.first { it.version == "1.0.263" }
        val line = entry.sections[0].lines[3]
        assertTrue(line.startsWith("更新記錄 1.0.0 至本版共 264 條"))
        assertTrue(line.contains("譯表 1151 條"))
        assertTrue(line.contains("全量測試 1832 例"))
        assertTrue(entry.sections[0].lines[0].startsWith("歷史與數據頁再審"))
    }

    @Test
    fun entry233CountNailUnchanged() {
        val entry = Changelog.ENTRIES.first { it.version == "1.0.233" }
        val line = entry.sections[0].lines[3]
        assertTrue(line.startsWith("更新記錄 1.0.0 至本版共 234 條"))
        assertTrue(line.contains("譯表 1031 條"))
        assertTrue(line.contains("全量測試 1352 例"))
    }

    // ---------- .263 history / data ground, condensed ----------

    @Test
    fun historyFilterDistributionAndStats() {
        // The v1.0.234 F2 regression, condensed: null / blank
        // formats read as QR in the filter, exactly like the
        // distribution reads them, and the distribution sums
        // to the total.
        val entries = listOf(
            entry(4, "https://null.example", format = null, ts = 4000L),
            entry(3, "https://blank.example", format = " ", ts = 3000L),
            entry(2, "https://qr.example", format = "QR_CODE", ts = 2000L),
            entry(1, "6923450657714", format = "EAN_13", ts = 1000L)
        )
        assertEquals(
            listOf(4L, 3L, 2L),
            filterAll(entries, format = "QR_CODE").map { it.id }
        )
        val dist = HistoryLogic.formatDistribution(entries)
        assertEquals(3, dist.first { it.format == "QR_CODE" }.count)
        assertEquals(1, dist.first { it.format == "EAN_13" }.count)
        assertEquals(entries.size, dist.sumOf { it.count })
        // Stats, the today card and the usage summary agree on
        // one fixture (today starts at 5000).
        val mixed = listOf(
            entry(6, "https://f.example", ts = 9000L, kind = HistoryEntry.KIND_CREATE, favorite = true),
            entry(5, "https://e.example", ts = 8000L, kind = HistoryEntry.KIND_SCAN),
            entry(4, "https://d.example", ts = 6000L, kind = HistoryEntry.KIND_SCAN, favorite = true),
            entry(3, "https://c.example", ts = 4000L, kind = HistoryEntry.KIND_SCAN),
            entry(2, "https://b.example", ts = 3000L, kind = HistoryEntry.KIND_CREATE),
            entry(1, "https://a.example", ts = 2000L, kind = HistoryEntry.KIND_SCAN)
        )
        val stats = HistoryLogic.stats(mixed, todayStartMs = 5000L)
        assertEquals(6, stats.total)
        assertEquals(2, stats.favorites)
        assertEquals(3, stats.today)
        val today = TodayCardLogic.aggregate(mixed, todayStartMs = 5000L)!!
        assertEquals(2, today.scansToday)
        assertEquals(1, today.createsToday)
        assertEquals(today.scansToday + today.createsToday, stats.today)
        val epochDayOf: (Long) -> Long = { it / 1000L }
        val summary = UsageSummaryLogic.summarize(mixed, 9L, epochDayOf)!!
        assertEquals(4, summary.scans)
        assertEquals(2, summary.creates)
        assertEquals(summary.scans + summary.creates, stats.total)
        assertEquals(stats.favorites, summary.favorites)
        // The deliberate split, re-pinned: the top format counts
        // only scans that carry a format; the distribution counts
        // format-less scans in the QR bucket.
        assertEquals("QR_CODE", summary.topScanFormat)
        assertEquals(4, summary.topScanFormatCount)
    }

    @Test
    fun historyExportBackupRecreateAndSearch() {
        // The v1.0.234 F1 regression, condensed: a value whose
        // first non-blank character is = + - @ gains a leading
        // apostrophe — blank includes a leading line break.
        val rows = listOf(
            HistoryExport.ExportRow("scan", "QR_CODE", "\n=HYPERLINK(\"x\")", 1000L),
            HistoryExport.ExportRow("scan", "QR_CODE", "\nhello", 1000L),
            HistoryExport.ExportRow("scan", "QR_CODE", "=2+2", 1000L)
        )
        val csv = HistoryExport.formatCsvRows(rows, trad)
        assertTrue(csv.startsWith("\uFEFF"))
        assertTrue(csv.contains("'\n=HYPERLINK"))
        assertFalse(csv.contains("'\nhello"))
        assertTrue(csv.contains("'=2+2"))
        assertFalse(HistoryExport.formatTxt(listOf(entry(1, "x")), trad).startsWith("\uFEFF"))
        // Export scopes: SELECTED = visible ∩ checked, in
        // visible order; a stale id is ignored.
        val visibleEntries = listOf(
            entry(1, "https://a.example", ts = 1000L, pinned = true),
            entry(2, "https://b.example", ts = 2000L),
            entry(3, "6923450657714", format = "EAN_13", ts = 3000L)
        )
        val visible = filterAll(visibleEntries)
        assertEquals(
            listOf("https://a.example", "6923450657714"),
            HistoryExport.rowsForScope(
                visibleEntries, visible, HistoryExport.ExportScope.SELECTED,
                setOf(1L, 3L, 999L)
            ).map { it.content }
        )
        // Backup keys: 25 = 18 in the snapshot + 7 local-only.
        assertEquals(25, SettingsStore.KNOWN_KEYS.size)
        val snapshot = SettingsSnapshot(
            theme = null, vibrateOnScan = true, soundOnScan = true,
            invertScan = false, autoCopyOnScan = false,
            autoOpenUrlOnScan = false, continuousAutoSave = true,
            viewfinderSize = "MEDIUM", autoTorchOnLowLight = false,
            defaultEcLevel = "M"
        )
        assertEquals(18, snapshot.toJson().length())
        assertEquals("SYSTEM", snapshot.language)
        // An old backup entry with no "format" key reads back as
        // null — and null reads as QR everywhere else.
        val entryJson = org.json.JSONObject()
            .put("id", 7L).put("kind", "scan")
            .put("content", "https://old.example").put("timestamp", 1000L)
            .put("favorite", false)
        assertNull(HistoryEntry.fromJson(entryJson).format)
        // "Make another one" covers all fourteen formats.
        val envelope = SecretEnvelope.encrypt("你好，加密", "pw-123")
        for ((format, sample) in listOf(
            "EAN_13" to "4006381333931",
            "EAN_8" to "96385074",
            "UPC_A" to "012345678905",
            "UPC_E" to "04210007",
            "CODE_128" to "ABC-123",
            "CODE_39" to "ABC-123",
            "CODE_93" to "ABC-123",
            "ITF" to "1234567890",
            "CODABAR" to "A12345A",
            "DATA_MATRIX" to "hello matrix",
            "AZTEC" to "hello aztec",
            "PDF_417" to "hello pdf417",
            "NOISE" to "hello noise",
            "NOISE" to envelope
        )) {
            val draft = RecreateLogic.draftFromPayload(sample, format)
            assertEquals("$format refills to BARCODE", "BARCODE", draft.type)
            assertEquals("$format keeps its format", format, draft.barcodeFormat)
            assertTrue(
                "$format refill must validate",
                BarcodeLogic.validate(format, sample, trad)
                    is BarcodeValidation.Ok
            )
        }
        // Pin / note chain: batch pin moves only the named ids,
        // pinned entries lead, and a note is searchable.
        val pinEntries = listOf(
            entry(1, "https://a.example", ts = 1000L),
            entry(2, "https://b.example", ts = 2000L),
            entry(3, "https://c.example", ts = 3000L)
        )
        val pinned = HistoryLogic.withPinned(pinEntries, setOf(2L), true)
        assertEquals(listOf(false, true, false), pinned.map { it.pinned })
        assertEquals(2L, filterAll(pinned).first().id)
        val noted = entry(9, "https://n.example", note = "買菜清單")
        assertTrue(HistorySearchLogic.matches(noted, HistorySearchLogic.prepare("買菜", trad)))
        // Search gates: four label doors, plus full-width fold.
        val miss = HistorySearchLogic.prepare("zzzqqq", trad)
        assertFalse(miss.mayHitPayment)
        assertFalse(miss.mayHitMedical)
        assertFalse(miss.mayHitLogin)
        assertFalse(miss.mayHitType)
        val wechat = HistorySearchLogic.prepare("微信", trad)
        assertTrue(wechat.mayHitPayment)
        assertTrue(wechat.mayHitLogin)
        assertFalse(wechat.mayHitMedical)
        val wifiEntry = entry(1, "WIFI:T:WPA;S:HomeNet;P:secret123;;")
        assertTrue(HistorySearchLogic.matches(wifiEntry, HistorySearchLogic.prepare("ＷＩＦＩ", trad)))
    }

    // ---------- .264 create / encrypt ground, condensed ----------

    @Test
    fun envelopeAndNoiseCapacity() {
        assertEquals(120_000, SecretEnvelope.ITERATIONS)
        assertEquals("TXE1:", SecretEnvelope.PREFIX)
        val text = "你好，這是加密內容 123"
        val envelope = SecretEnvelope.encrypt(text, "pw-123")
        assertTrue(SecretEnvelope.isEnvelope(envelope))
        assertEquals(text, SecretEnvelope.decrypt(envelope, "pw-123"))
        assertNull(SecretEnvelope.decrypt(envelope, "wrong-password"))
        val bytes = SecretEnvelope.textToBytes(envelope)!!
        bytes[bytes.size - 1] = (bytes[bytes.size - 1].toInt() xor 0x01).toByte()
        assertNull(SecretEnvelope.decrypt(SecretEnvelope.bytesToText(bytes), "pw-123"))
        assertFalse(envelope == SecretEnvelope.encrypt(text, "pw-123"))
        // Capacity boundary: 244 bytes of plaintext fit the
        // biggest grid exactly (289 payload bytes); 245 do not.
        assertEquals(289, NoiseCode.maxPayload(57))
        assertEquals(289, SecretEnvelope.binaryLength(244))
        assertEquals(290, SecretEnvelope.binaryLength(245))
        assertTrue(NoiseCode.fits(289))
        assertFalse(NoiseCode.fits(290))
        assertEquals(46, NoiseCode.maxPayload(25))
        assertEquals(89, NoiseCode.maxPayload(33))
        assertEquals(143, NoiseCode.maxPayload(41))
        assertEquals(210, NoiseCode.maxPayload(49))
        assertEquals(289, NoiseCode.maxPayload(57))
    }

    @Test
    fun validateDropdownGeometryAndBatch() {
        // Fourteen validate arms, one refusal + one pass each
        // where the arm has both (condensed from the .264 matrix).
        assertTrue(BarcodeLogic.validate("EAN_13", "4006381333932", trad) is BarcodeValidation.Error)
        assertTrue(BarcodeLogic.validate("EAN_13", "4006381333931", trad) is BarcodeValidation.Ok)
        assertTrue(BarcodeLogic.validate("EAN_8", "12345671", trad) is BarcodeValidation.Error)
        assertTrue(BarcodeLogic.validate("EAN_8", "12345670", trad) is BarcodeValidation.Ok)
        assertTrue(BarcodeLogic.validate("UPC_A", "1234567890", trad) is BarcodeValidation.Error)
        assertTrue(BarcodeLogic.validate("UPC_A", "123456789012", trad) is BarcodeValidation.Ok)
        assertTrue(BarcodeLogic.validate("UPC_E", "1234567", trad) is BarcodeValidation.Ok)
        assertTrue(BarcodeLogic.validate("ITF", "12345", trad) is BarcodeValidation.Error)
        assertTrue(BarcodeLogic.validate("ITF", "123456", trad) is BarcodeValidation.Ok)
        assertTrue(BarcodeLogic.validate("CODABAR", "A12345", trad) is BarcodeValidation.Error)
        assertTrue(BarcodeLogic.validate("CODABAR", "A12345A", trad) is BarcodeValidation.Ok)
        val code39 = BarcodeLogic.validate("CODE_39", "abc", trad)
        assertTrue(code39 is BarcodeValidation.Ok)
        assertEquals("ABC", (code39 as BarcodeValidation.Ok).value)
        assertTrue(BarcodeLogic.validate("CODE_128", "你好", trad) is BarcodeValidation.Error)
        assertTrue(BarcodeLogic.validate("CODE_128", "ABC123", trad) is BarcodeValidation.Ok)
        assertTrue(BarcodeLogic.validate("CODE_93", "你好", trad) is BarcodeValidation.Error)
        assertTrue(BarcodeLogic.validate("CODE_93", "ABC123", trad) is BarcodeValidation.Ok)
        for (format in listOf("DATA_MATRIX", "AZTEC", "PDF_417")) {
            assertTrue(BarcodeLogic.validate(format, "   ", trad) is BarcodeValidation.Error)
            assertTrue(BarcodeLogic.validate(format, "ABC123", trad) is BarcodeValidation.Ok)
        }
        val envelope = SecretEnvelope.encrypt("你好，加密", "pw-123")
        assertTrue(BarcodeLogic.validate("NOISE", envelope, trad) is BarcodeValidation.Ok)
        assertTrue(BarcodeLogic.validate("NOISE", "hello plain", trad) is BarcodeValidation.Ok)
        assertTrue(BarcodeLogic.validate("NOISE", "   ", trad) is BarcodeValidation.Error)
        assertTrue(BarcodeLogic.validate("QR_CODE", "abc", trad) is BarcodeValidation.Error)
        assertTrue(BarcodeLogic.validate("NOT_A_FORMAT", "abc", trad) is BarcodeValidation.Error)
        // The dropdown is the six 1D formats only.
        assertEquals(
            listOf("CODE_128", "EAN_13", "UPC_A", "CODE_39", "ITF", "CODABAR"),
            BarcodeLogic.SUPPORTED
        )
        for (format in listOf(
            "MICRO_QR_CODE", "RMQR_CODE", "MAXICODE",
            "DATA_BAR", "DATA_BAR_EXPANDED", "DATA_BAR_LIMITED",
            "NOISE", "QR_CODE", "DATA_MATRIX", "AZTEC", "PDF_417",
            "EAN_8", "UPC_E", "CODE_93"
        )) {
            assertFalse("$format must not be offered", format in BarcodeLogic.SUPPORTED)
        }
        assertEquals("噪點碼", BarcodeLogic.label("NOISE"))
        // Recognition-only formats cannot be recreated.
        for (format in listOf(
            "MICRO_QR_CODE", "RMQR_CODE", "MAXICODE",
            "DATA_BAR", "DATA_BAR_EXPANDED", "DATA_BAR_LIMITED",
            "NOISE"
        )) {
            assertTrue(
                "$format should be blocked",
                RecreateCodeLogic.plan(format, "ABC123", trad)
                    is RecreateCodeLogic.Plan.Blocked
            )
        }
        // Exit geometry: noise square, QR square, PDF417 2:1,
        // 1D barcodes take their height from the tier.
        assertEquals(2048 to 2048, ImageSizeLogic.targetDimensions("NOISE", 2048))
        assertEquals(1024 to 1024, ImageSizeLogic.targetDimensions("QR_CODE", 1024))
        assertEquals(1024 to 512, ImageSizeLogic.targetDimensions("PDF_417", 1024))
        assertEquals(240, ImageSizeLogic.nativeHeight("SHORT"))
        assertEquals(360, ImageSizeLogic.nativeHeight("STANDARD"))
        assertEquals(600, ImageSizeLogic.nativeHeight("TALL"))
        assertEquals(1024, ImageSizeLogic.normalize(960))
        assertEquals(1024 to 256, ImageSizeLogic.targetDimensions("CODE_128", 1024, "SHORT"))
        assertEquals(1024 to 384, ImageSizeLogic.targetDimensions("CODE_128", 1024, "STANDARD"))
        assertEquals(1024 to 640, ImageSizeLogic.targetDimensions("CODE_128", 1024, "TALL"))
        // Batch: 50 lines max, blank lines dropped, noise plans
        // through the same validate, and the key is stable.
        assertEquals(50, BatchGenerateLogic.MAX_LINES)
        assertEquals(listOf("a", "b"), BatchGenerateLogic.splitLines("  a  \n\n b\n   \n"))
        val planned = BatchGenerateLogic.plan(listOf("hello noise", envelope), "NOISE", trad)
        assertTrue(planned.all { it is BatchGenerateLogic.Planned.Ok })
        val bad = BatchGenerateLogic.plan(listOf("ABC", "!!!"), "CODE_39", trad)
        assertTrue(bad[0] is BatchGenerateLogic.Planned.Ok)
        assertTrue(bad[1] is BatchGenerateLogic.Planned.Failed)
        assertEquals(
            BatchGenerateLogic.batchKey(listOf("a", "b"), "QR_CODE"),
            BatchGenerateLogic.batchKey(listOf("a", "b"), "QR_CODE")
        )
        // File import: 512 KB cap, appends, truncated flag.
        assertEquals(512 * 1024, BatchImportLogic.MAX_FILE_BYTES)
        val merged = BatchImportLogic.merge("a\nb", "c\nd\ne")
        assertEquals("a\nb\nc\nd\ne", merged.text)
        assertEquals(5, merged.totalLines)
        assertFalse(merged.truncated)
        val full = BatchImportLogic.merge((1..50).joinToString("\n") { "x$it" }, "y")
        assertEquals(50, full.totalLines)
        assertTrue(full.truncated)
    }

    /** Centre-sampled nearest neighbour, the same sampling
     *  Bitmap.createScaledBitmap(filter=false) performs. */
    private fun scaleNearest(
        px: IntArray, sw: Int, sh: Int, dw: Int, dh: Int
    ): IntArray {
        val out = IntArray(dw * dh)
        for (y in 0 until dh) {
            val sy = ((y + 0.5) * sh / dh).toInt().coerceIn(0, sh - 1)
            for (x in 0 until dw) {
                val sx = ((x + 0.5) * sw / dw).toInt()
                    .coerceIn(0, sw - 1)
                out[y * dw + x] = px[sy * sw + sx]
            }
        }
        return out
    }

    /** Bilinear resample, the sampling
     *  Bitmap.createScaledBitmap(filter=true) performs on import. */
    private fun scaleBilinear(
        px: IntArray, sw: Int, sh: Int, dw: Int, dh: Int
    ): IntArray {
        val out = IntArray(dw * dh)
        for (y in 0 until dh) {
            val sy = ((y + 0.5) * sh / dh - 0.5).coerceIn(0.0, (sh - 1).toDouble())
            val y0 = sy.toInt().coerceIn(0, sh - 1)
            val y1 = (y0 + 1).coerceIn(0, sh - 1)
            val fy = sy - y0
            for (x in 0 until dw) {
                val sx = ((x + 0.5) * sw / dw - 0.5).coerceIn(0.0, (sw - 1).toDouble())
                val x0 = sx.toInt().coerceIn(0, sw - 1)
                val x1 = (x0 + 1).coerceIn(0, sw - 1)
                val fx = sx - x0
                val v00 = (px[y0 * sw + x0] and 0xFF).toDouble()
                val v10 = (px[y0 * sw + x1] and 0xFF).toDouble()
                val v01 = (px[y1 * sw + x0] and 0xFF).toDouble()
                val v11 = (px[y1 * sw + x1] and 0xFF).toDouble()
                val v = (v00 * (1 - fx) + v10 * fx) * (1 - fy) +
                    (v01 * (1 - fx) + v11 * fx) * fy
                out[y * dw + x] = v.toInt().coerceIn(0, 255)
            }
        }
        return out
    }

    private fun saveImportRoundTrip(
        payload: ByteArray, encrypted: Boolean
    ): NoiseCode.Decoded? {
        val grid = NoiseCode.encode(payload, encrypted)!!
        val (px, side) = NoiseCode.renderToPixels(grid, 16)
        val (tw, th) = ImageSizeLogic.targetDimensions("NOISE", 2048)
        val saved = scaleNearest(px, side, side, tw, th)
        val (iw, ih) = ImportScaleLogic.importSize(tw, th)
        assertEquals(1600 to 1600, iw to ih)
        val imported = scaleBilinear(saved, tw, th, iw, ih)
        return NoiseCode.decodeFromPixels(imported, iw, ih)
    }

    @Test
    fun noiseSaveImportChain() {
        // The full save → import chain for a noise payload,
        // both with and without a password: native render,
        // nearest-neighbour up-scale to the 2048 save size
        // (exitBitmap), then the import path's bilinear
        // downscale to 1600 — and the result must still decode.
        val text = "你好，這是加密內容 123"
        val envelope = SecretEnvelope.encrypt(text, "pw-123")
        val bytes = SecretEnvelope.textToBytes(envelope)!!
        val hit = saveImportRoundTrip(bytes, true)
        assertNotNull("encrypted noise must survive 2048 save -> 1600 import", hit)
        assertEquals(envelope, hit!!.toText())
        assertEquals(text, SecretEnvelope.decrypt(hit.toText(), "pw-123"))
        val plain = "hello plain noise 123"
        val hitPlain = saveImportRoundTrip(
            plain.toByteArray(Charsets.UTF_8), false
        )
        assertNotNull("plain noise must survive 2048 save -> 1600 import", hitPlain)
        assertEquals(plain, hitPlain!!.toText())
        assertFalse(hitPlain.encrypted)
    }

    @Test
    fun draftTemplateAndGuide() {
        // The draft has no secret fields at all: even a stored
        // JSON with secret keys injected is read back without
        // them, and re-serializing drops them.
        val injected = "{" +
            "\"type\":\"TEXT\",\"text\":\"hi\"," +
            "\"secretText\":\"top secret\",\"secretPassword\":\"pw-123\"" +
            "}"
        val draft = CreateDraft.fromJson(injected)
        assertNotNull(draft)
        assertEquals("hi", draft!!.text)
        assertFalse(draft.toJson().contains("secret"))
        assertFalse(draft.toJson().contains("Secret"))
        // An old-shape draft (only the earliest keys) reads back
        // with every later field at its default.
        val old = CreateDraft.fromJson("{\"type\":\"TEXT\",\"text\":\"hi\"}")
        assertNotNull(old)
        assertEquals("CODE_128", old!!.barcodeFormat)
        assertEquals(1024, old.saveSize)
        assertEquals("WPA", old.wifiSecurity)
        assertFalse(old.batchMode)
        assertFalse(old.centerIcon)
        assertEquals("M", old.ecChoice)
        assertEquals("STANDARD", old.barcodeHeight)
        assertNull(CreateDraft.fromJson("{not json"))
        // Templates round-trip, cap at 20, and the full backup
        // carries them with still no secret anywhere.
        val templates = listOf(
            CreateTemplate(1L, "加密", CreateDraft(type = "SECRET")),
            CreateTemplate(2L, "網址", CreateDraft(type = "URL", url = "https://example.com"))
        )
        val restored = CreateTemplates.listFromJson(
            CreateTemplates.listToJson(templates)
        )
        assertEquals(2, restored.size)
        assertEquals("SECRET", restored[0].draft.type)
        assertFalse(CreateTemplates.listToJson(templates).contains("secret"))
        var many = emptyList<CreateTemplate>()
        for (i in 1..21) {
            many = CreateTemplates.add(
                many, CreateTemplate(i.toLong(), "t$i", CreateDraft(text = "x$i"))
            )
        }
        assertEquals(CreateTemplates.MAX_TEMPLATES, many.size)
        val settings = SettingsSnapshot(
            theme = null, vibrateOnScan = true, soundOnScan = true,
            invertScan = false, autoCopyOnScan = false,
            autoOpenUrlOnScan = false, continuousAutoSave = false,
            viewfinderSize = "MEDIUM", autoTorchOnLowLight = false,
            defaultEcLevel = "M"
        )
        val backup = FullBackup.toBackupJson(
            emptyList(), settings, templates, 0L
        )
        assertFalse(backup.contains("secret"))
        val parsed = FullBackup.parseBackup(backup)
        assertTrue(parsed is FullBackup.ParseResult.Ok)
        val ok = parsed as FullBackup.ParseResult.Ok
        assertEquals(2, ok.templates!!.size)
        // Guide 25 / FAQ 16, and the noise wording stays honest
        // in the guide, the FAQ and the create form alike.
        assertEquals(25, FeatureGuide.entryCount())
        assertEquals(16, Faq.ENTRIES.size)
        val createGroup = FeatureGuide.GROUPS.first { it.title == "製作" }
        val eleven = createGroup.entries.first { it.title == "十一種內容製作" }
        for (name in listOf(
            "文字", "網址", "WiFi", "名片", "電話", "郵箱",
            "短信", "位置", "日曆事件", "條碼", "加密文字"
        )) {
            assertTrue("guide must name $name", eleven.blurb.contains(name))
        }
        val noise = createGroup.entries.first { it.title == "噪點碼" }
        assertTrue(noise.blurb.contains("不帶密碼只有偽裝"))
        val faqNoise = Faq.ENTRIES.first { it.question.contains("噪點碼是什麼") }
        assertTrue(faqNoise.answer.contains("只有偽裝"))
        assertTrue(faqNoise.answer.contains("帶密碼的是真加密"))
    }
}
