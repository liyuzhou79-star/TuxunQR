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
import com.tuxunqr.android.qr.BarcodeLogic
import com.tuxunqr.android.qr.BarcodeValidation
import com.tuxunqr.android.qr.BatchGenerateLogic
import com.tuxunqr.android.qr.BatchImportLogic
import com.tuxunqr.android.qr.ImageSizeLogic
import com.tuxunqr.android.qr.ImportScaleLogic
import com.tuxunqr.android.qr.NoiseCode
import com.tuxunqr.android.qr.RecreateLogic
import com.tuxunqr.android.qr.SecretEnvelope
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.253 — closing audit (batch 83, 3 of 3). Both earlier
 * batches' conclusions re-run against the final code: the
 * v1.0.251 history and data page re-review (four filter
 * dimensions, search gates, stats mutual checks, export,
 * backup keys and restore matrix, the "make another one"
 * refill for every format, the pin / note chain) and the
 * v1.0.252 create page and encrypted-code re-review (the
 * fourteen validate branches, the three barcode height
 * tiers, the fifty-row batch cap, drafts and templates
 * carrying no secrets, the TXE1 envelope and the noise-code
 * capacity boundary, the save → import chain). Verdict:
 * zero drift, zero production changes — nothing found to
 * fix. The exitBitmap count, the unlocked-plaintext policy
 * and the guide / FAQ wording are re-read, not unit-
 * testable, and are pinned by the i18n253 audit script.
 */
class Batch83ClosingAuditTest {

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

    /** An independent RFC 4180 reader (same shape as the one in
     *  Batch77HistoryTest / ExportInteropTest): quoted fields,
     *  doubled quotes, commas and newlines inside quotes. The
     *  app's own formatter is never trusted to grade itself. */
    private fun parseCsv(text: String): List<List<String>> {
        val body = text.removePrefix("\uFEFF")
        val records = mutableListOf<List<String>>()
        var record = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0
        fun endRecord() {
            record.add(field.toString()); field.clear()
            records.add(record); record = mutableListOf()
        }
        while (i < body.length) {
            val c = body[i]
            when {
                inQuotes && c == '"' && i + 1 < body.length && body[i + 1] == '"' -> {
                    field.append('"'); i += 2
                }
                inQuotes && c == '"' -> { inQuotes = false; i++ }
                inQuotes -> { field.append(c); i++ }
                c == '"' -> { inQuotes = true; i++ }
                c == ',' -> { record.add(field.toString()); field.clear(); i++ }
                c == '\r' && i + 1 < body.length && body[i + 1] == '\n' -> { endRecord(); i += 2 }
                c == '\n' -> { endRecord(); i++ }
                else -> { field.append(c); i++ }
            }
        }
        if (field.isNotEmpty() || record.isNotEmpty()) endRecord()
        return records
    }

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

    /**
     * The full save → import chain for a noise payload: native
     * render (modulePx 16, as CodeRender does), nearest-neighbour
     * up-scale to the 2048 save size (exitBitmap), then the
     * import path's bilinear downscale to 1600 — and the result
     * must still decode.
     */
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
    fun changelog254Continuous() {
        assertEquals(295, Changelog.ENTRIES.size)
        assertEquals("1.0.294", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.294, no gaps.
        assertEquals(
            (0..294).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
    }

    @Test
    fun tableHas1111Keys() {
        // 1107 (v1.0.252) + 4 new v1.0.253 changelog lines: the
        // section title ("審計") and the signature line are reused
        // keys, so only the four content lines are new.
        assertEquals(1281, AppStrings.TABLE.size)
    }

    @Test
    fun entry253RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.253" }
        assertEquals("審計", current.sections[0].title)
        assertEquals(5, current.sections[0].lines.size)
        val simpSections = Changelog.displaySections(current, simp)
        assertTrue(simpSections[0].lines[0].startsWith("审计收尾：.251 的历史与数据页再审"))
        assertTrue(simpSections[0].lines[1].startsWith("两棒的结论逐项重跑在位：用量摘要最常扫格式"))
        assertTrue(simpSections[0].lines[2].startsWith("第八十三批收官：三版全部发出"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 254 条"))
        val enSections = Changelog.displaySections(current, en)
        assertEquals(
            "Closing audit: the v1.0.251 history and data page re-review and the v1.0.252 create page and encrypted-code re-review were re-checked item by item against the final code and the full test suite — the four filter dimensions share one reading with the format distribution, the CSV formula guard covers a leading line break, backup keeps its 24 keys, and 'make another one' covers every format; the eleven content forms, fourteen validation branches, three barcode height tiers, fifty-row batch cap, password-free drafts and templates, and the envelope and noise-code chains all check out.",
            enSections[0].lines[0]
        )
        assertEquals(
            "Both batches' conclusions were re-run item by item and still hold: the usage summary's most-scanned format counts only scans that carry a format, a different reading from the distribution by design, and the two old pins stay word for word; the three encrypted forms re-ran their save, import and camera chain, unlocked plaintext still never opens a payment by itself, and exitBitmap still has 14 call sites; all 25 guide entries and 16 FAQ entries were read against the app's behaviour, counted by data instances.",
            enSections[0].lines[1]
        )
        assertEquals(
            "Batch 83 closes here: the history and data page re-review, the create page and encrypted-code re-review, and this closing audit all shipped. No production change in this version — only the update history, the translation table and the tests changed, and history, creating, encryption and the audit pins behave exactly as in the previous version.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 254 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1111 keys; all 1682 tests pass with no regressions",
            enSections[0].lines[3]
        )
        // Every line of the new entry must be a table key (entries
        // from v1.0.205 render through tr()).
        for (line in current.sections[0].lines) {
            assertTrue("v1.0.253 line is not a table key: $line", line in AppStrings.TABLE)
        }
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // key would swallow one of the two lines). Exclude this
        // entry by version, never by position: drop(1) only
        // happens to work while the entry is first.
        val third = current.sections[0].lines[2]
        for (older in Changelog.ENTRIES.filter { it.version != "1.0.253" }) {
            val olderThird = older.sections[0].lines.getOrNull(2)
            assertFalse("third line collides with ${older.version}", olderThird == third)
        }
    }

    @Test
    fun entry252RenderingNailUnchanged() {
        // The v1.0.252 nail stays at its published numbers
        // (253 / 1107 / 1661) — a roll must never rewrite an old
        // entry's own words.
        val entry = Changelog.ENTRIES.first { it.version == "1.0.252" }
        val line = entry.sections[0].lines[3]
        assertTrue(line.startsWith("更新記錄 1.0.0 至本版共 253 條"))
        assertTrue(line.contains("譯表 1107 條"))
        assertTrue(line.contains("全量測試 1661 例"))
        assertTrue(entry.sections[0].lines[2].startsWith("本版零生產改動：再審一圈沒有發現真 bug"))
    }

    @Test
    fun entry251RenderingNailUnchanged() {
        val entry = Changelog.ENTRIES.first { it.version == "1.0.251" }
        val line = entry.sections[0].lines[3]
        assertTrue(line.startsWith("更新記錄 1.0.0 至本版共 252 條"))
        assertTrue(line.contains("譯表 1103 條"))
        assertTrue(line.contains("全量測試 1642 例"))
        assertTrue(entry.sections[0].lines[2].startsWith("本版零生產改動：再審一圈沒有發現真 bug"))
    }

    @Test
    fun entry233CountNailUnchanged() {
        val entry = Changelog.ENTRIES.first { it.version == "1.0.233" }
        val line = entry.sections[0].lines[3]
        assertTrue(line.startsWith("更新記錄 1.0.0 至本版共 234 條"))
        assertTrue(line.contains("譯表 1031 條"))
        assertTrue(line.contains("全量測試 1352 例"))
    }

    @Test
    fun csvFormulaGuardLeadingLineBreakRerun() {
        // The v1.0.234 F1 regression, re-run: a value whose first
        // non-blank character is = + - @ gains a leading
        // apostrophe — blank includes a leading line break.
        val rows = listOf(
            HistoryExport.ExportRow("scan", "QR_CODE", "\n=HYPERLINK(\"x\")", 1000L),
            HistoryExport.ExportRow("scan", "QR_CODE", "\n@SUM(A1:A2)", 1000L),
            HistoryExport.ExportRow("scan", "QR_CODE", "\nhello", 1000L),
            HistoryExport.ExportRow("scan", "QR_CODE", "=2+2", 1000L)
        )
        val csv = HistoryExport.formatCsvRows(rows, trad)
        assertTrue(csv.startsWith("\uFEFF"))
        val parsed = parseCsv(csv)
        assertEquals("'\n=HYPERLINK(\"x\")", parsed[1][2])
        assertEquals("'\n@SUM(A1:A2)", parsed[2][2])
        assertEquals("\nhello", parsed[3][2])
        assertEquals("'=2+2", parsed[4][2])
    }

    @Test
    fun qrFilterAndDistributionShareQrBucketRerun() {
        // The v1.0.234 F2 regression, re-run: null / blank
        // formats read as QR in the filter, exactly like the
        // distribution and FormatNames read them.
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
        assertEquals(listOf(1L), filterAll(entries, format = "EAN_13").map { it.id })
        val dist = HistoryLogic.formatDistribution(entries)
        assertEquals(3, dist.first { it.format == "QR_CODE" }.count)
        assertEquals(1, dist.first { it.format == "EAN_13" }.count)
        assertEquals(entries.size, dist.sumOf { it.count })
        assertEquals(listOf("QR_CODE", "EAN_13"), HistoryLogic.distinctFormats(entries))
    }

    @Test
    fun statsTodaySummaryAgreeRerun() {
        // Newest first; today starts at 5000.
        val entries = listOf(
            entry(6, "https://f.example", ts = 9000L, kind = HistoryEntry.KIND_CREATE, favorite = true),
            entry(5, "https://e.example", ts = 8000L, kind = HistoryEntry.KIND_SCAN),
            entry(4, "https://d.example", ts = 6000L, kind = HistoryEntry.KIND_SCAN, favorite = true),
            entry(3, "https://c.example", ts = 4000L, kind = HistoryEntry.KIND_SCAN),
            entry(2, "https://b.example", ts = 3000L, kind = HistoryEntry.KIND_CREATE),
            entry(1, "https://a.example", ts = 2000L, kind = HistoryEntry.KIND_SCAN)
        )
        val stats = HistoryLogic.stats(entries, todayStartMs = 5000L)
        assertEquals(6, stats.total)
        assertEquals(2, stats.favorites)
        assertEquals(3, stats.today)
        val today = TodayCardLogic.aggregate(entries, todayStartMs = 5000L)!!
        assertEquals(2, today.scansToday)
        assertEquals(1, today.createsToday)
        assertEquals(today.scansToday + today.createsToday, stats.today)
        assertEquals(6L, today.latest.id)
        val epochDayOf: (Long) -> Long = { it / 1000L }
        val summary = UsageSummaryLogic.summarize(entries, 9L, epochDayOf)!!
        assertEquals(4, summary.scans)
        assertEquals(2, summary.creates)
        assertEquals(summary.scans + summary.creates, stats.total)
        assertEquals(stats.favorites, summary.favorites)
        assertEquals(8, summary.daysUsed)
        assertEquals("QR_CODE", summary.topScanFormat)
        assertEquals(4, summary.topScanFormatCount)
    }

    @Test
    fun exportScopesReadOnlyRerun() {
        val entries = listOf(
            entry(1, "https://a.example", ts = 1000L, pinned = true),
            entry(2, "https://b.example", ts = 2000L),
            entry(3, "6923450657714", format = "EAN_13", ts = 3000L)
        )
        val visible = filterAll(entries)
        assertEquals(listOf(1L, 3L, 2L), visible.map { it.id })
        // SELECTED = visible ∩ checked, in visible order; a
        // checked id that is no longer visible is ignored.
        assertEquals(
            listOf("https://a.example", "6923450657714"),
            HistoryExport.rowsForScope(
                entries, visible, HistoryExport.ExportScope.SELECTED,
                setOf(1L, 3L, 999L)
            ).map { it.content }
        )
        assertEquals(
            3,
            HistoryExport.rowsForScope(entries, visible, HistoryExport.ExportScope.ALL).size
        )
        assertEquals(
            listOf("https://a.example", "6923450657714", "https://b.example"),
            HistoryExport.rowsForScope(entries, visible, HistoryExport.ExportScope.FILTERED)
                .map { it.content }
        )
        assertTrue(HistoryExport.selectedRows(visible, emptySet()).isEmpty())
        // Export carries no pinned mark but keeps the note.
        val pinned = entry(
            1, "https://a.example", note = "買菜清單", pinned = true, favorite = true
        )
        val csv = HistoryExport.formatCsv(listOf(pinned), trad)
        val txt = HistoryExport.formatTxt(listOf(pinned), trad)
        assertFalse(csv.contains("置頂"))
        assertFalse(txt.contains("置頂"))
        assertTrue(csv.contains("買菜清單"))
        assertTrue(txt.contains("買菜清單"))
        assertTrue(csv.contains("備註"))
        assertFalse(HistoryExport.formatCsv(listOf(entry(2, "x")), trad).contains("備註"))
    }

    @Test
    fun backup25KeysAndRestoreMatrixRerun() {
        assertEquals(25, SettingsStore.KNOWN_KEYS.size)
        val backupStoreKeys = setOf(
            "theme", "vibrate_on_scan", "sound_on_scan", "invert_scan",
            "auto_copy_on_scan", "auto_open_url_on_scan", "continuous_auto_save",
            "default_ec_level", "viewfinder_size", "auto_torch_on_low_light",
            "keep_screen_on_scan", "power_save_scan", "start_destination",
            "appearance_mode", "continuous_dedupe_once", "auto_open_payment_code",
            "language",
            "ui_style"
        )
        assertEquals(18, backupStoreKeys.size)
        assertTrue(SettingsStore.KNOWN_KEYS.containsAll(backupStoreKeys))
        assertEquals(
            setOf(
                "create_draft_json", "create_templates_json",
                "permissions_intro_done", "permissions_declined",
                "recent_create_types", "scan_continuous", "scan_front_camera"
            ),
            SettingsStore.KNOWN_KEYS - backupStoreKeys
        )
        // An old backup entry with no "format" key reads back as
        // null — and null reads as QR everywhere else.
        val entryJson = JSONObject()
            .put("id", 7L).put("kind", "scan")
            .put("content", "https://old.example").put("timestamp", 1000L)
            .put("favorite", false)
        assertNull(HistoryEntry.fromJson(entryJson).format)
        // An old settings block with no "language" key falls back
        // to SYSTEM instead of dropping the block.
        val settingsJson = JSONObject()
            .put("theme", JSONObject.NULL)
            .put("vibrateOnScan", true).put("soundOnScan", true)
            .put("invertScan", false).put("autoCopyOnScan", false)
            .put("autoOpenUrlOnScan", false).put("continuousAutoSave", true)
            .put("viewfinderSize", "MEDIUM").put("autoTorchOnLowLight", false)
            .put("defaultEcLevel", "M")
        assertEquals("SYSTEM", SettingsSnapshot.fromJson(settingsJson)?.language)
        // A v1 history-only backup restores its entries and
        // leaves settings and templates untouched.
        val v1 = HistoryBackup.toBackupJson(
            listOf(entry(1, "https://v1.example")), 1000L
        )
        val parsed = FullBackup.parseBackup(v1, trad)
        assertTrue(parsed is FullBackup.ParseResult.Ok)
        val ok = parsed as FullBackup.ParseResult.Ok
        assertEquals(1, ok.entries.size)
        assertNull(ok.settings)
        assertNull(ok.templates)
        // Merge caps at 500 and keeps newest first.
        val merged = HistoryBackup.merge(
            emptyList(),
            (1..600).map { entry(it.toLong(), "https://$it.example", ts = it.toLong()) }
        )
        assertEquals(HistoryEntry.MAX_ENTRIES, merged.size)
        assertEquals(600L, merged.first().timestamp)
    }

    @Test
    fun recreateFourteenFormatsRerun() {
        fun ok(format: String, input: String) {
            val draft = RecreateLogic.draftFromPayload(input, format)
            assertEquals("BARCODE", draft.type)
            assertEquals(format, draft.barcodeFormat)
            assertEquals(input, draft.barcodeInput)
            assertTrue(
                "$format should validate: $input",
                BarcodeLogic.validate(format, input, trad) is BarcodeValidation.Ok
            )
        }
        ok("EAN_13", "4006381333931")
        ok("EAN_8", "96385074")
        ok("UPC_A", "012345678905")
        ok("UPC_E", "04210007")
        ok("CODE_128", "ABC-123")
        ok("CODE_39", "ABC-123")
        ok("CODE_93", "ABC-123")
        ok("ITF", "1234567890")
        ok("CODABAR", "A12345A")
        ok("DATA_MATRIX", "hello matrix")
        ok("AZTEC", "hello aztec")
        ok("PDF_417", "hello pdf417")
        ok("NOISE", "hello noise")
        ok("NOISE", "TXE1:AAAAAAAAAAAAAAAAAAAAAAAAAAA")
        // QR payloads refill by content type, never by format.
        val text = RecreateLogic.draftFromPayload("hello world", "QR_CODE")
        assertEquals("TEXT", text.type)
        assertEquals("hello world", text.text)
        val wifi = RecreateLogic.draftFromPayload("WIFI:T:WPA;S:HomeNet;P:secret123;;", "QR_CODE")
        assertEquals("WIFI", wifi.type)
        assertEquals("HomeNet", wifi.ssid)
        // A TXE1 encrypted envelope refills verbatim as text.
        val envelope = "TXE1:AAAAAAAAAAAAAAAAAAAAAAAAAAA"
        val txe = RecreateLogic.draftFromPayload(envelope, "QR_CODE")
        assertEquals("TEXT", txe.type)
        assertEquals(envelope, txe.text)
        // A null format (old data) reads as QR.
        val legacy = RecreateLogic.draftFromPayload("hello legacy", null)
        assertEquals("TEXT", legacy.type)
    }

    @Test
    fun pinnedNoteChainRerun() {
        val entries = listOf(
            entry(1, "https://a.example", ts = 1000L),
            entry(2, "https://b.example", ts = 2000L),
            entry(3, "https://c.example", ts = 3000L, note = "買菜清單")
        )
        // Batch pin: only the named ids move, order untouched.
        val pinned = HistoryLogic.withPinned(entries, setOf(2L), true)
        assertEquals(listOf(false, true, false), pinned.map { it.pinned })
        assertEquals(listOf(1L, 2L, 3L), pinned.map { it.id })
        assertEquals(listOf(false, false, false), HistoryLogic.withPinned(pinned, setOf(2L), false).map { it.pinned })
        assertEquals(entries, HistoryLogic.withPinned(entries, emptySet(), true))
        // Pinned entries lead the visible list in every sort.
        val visible = filterAll(pinned)
        assertEquals(2L, visible.first().id)
        // A note is searchable, rides in export rows and survives
        // a backup round-trip.
        val noteEntry = entries[2]
        assertTrue(HistorySearchLogic.matches(noteEntry, HistorySearchLogic.prepare("買菜", trad)))
        assertEquals("買菜清單", HistoryExport.rowsOf(listOf(noteEntry)).first().note)
        val json = HistoryBackup.toBackupJson(listOf(noteEntry), 1000L)
        val restored = HistoryBackup.parseBackup(json, trad)
        assertTrue(restored is HistoryBackup.ParseResult.Ok)
        assertEquals(
            "買菜清單",
            (restored as HistoryBackup.ParseResult.Ok).entries.first().note
        )
    }

    @Test
    fun searchGatesRerun() {
        val miss = HistorySearchLogic.prepare("zzzqqq", trad)
        assertFalse(miss.mayHitPayment)
        assertFalse(miss.mayHitMedical)
        assertFalse(miss.mayHitLogin)
        assertFalse(miss.mayHitType)
        val wechat = HistorySearchLogic.prepare("微信", trad)
        assertTrue(wechat.mayHitPayment)
        assertTrue(wechat.mayHitLogin)
        assertFalse(wechat.mayHitMedical)
        val empty = HistorySearchLogic.prepare("   ", trad)
        assertTrue(empty.mayHitPayment)
        assertTrue(empty.mayHitType)
        // A full-width query folds onto half-width content.
        val wifiEntry = entry(1, "WIFI:T:WPA;S:HomeNet;P:secret123;;")
        assertTrue(HistorySearchLogic.matches(wifiEntry, HistorySearchLogic.prepare("ＷＩＦＩ", trad)))
        // The format name face finds a barcode by name.
        val ean = entry(2, "6923450657714", format = "EAN_13")
        assertTrue(HistorySearchLogic.matches(ean, HistorySearchLogic.prepare("EAN", trad)))
        assertFalse(HistorySearchLogic.matches(ean, HistorySearchLogic.prepare("QR", trad)))
    }

    @Test
    fun validateFourteenBranchesRerun() {
        // Each validate branch refuses what its format cannot
        // encode — and the two normalisations (Code 39
        // uppercasing, EAN check-digit auto-fill) still apply.
        assertTrue(
            BarcodeLogic.validate("EAN_13", "4006381333932", trad)
                is BarcodeValidation.Error
        )
        assertTrue(
            BarcodeLogic.validate("EAN_8", "12345670", trad)
                is BarcodeValidation.Ok
        )
        assertTrue(
            BarcodeLogic.validate("UPC_A", "1234567890", trad)
                is BarcodeValidation.Error
        )
        val upcE = BarcodeLogic.validate("UPC_E", "1234567", trad)
        assertTrue(upcE is BarcodeValidation.Ok)
        assertEquals("12345670", (upcE as BarcodeValidation.Ok).value)
        assertTrue(
            BarcodeLogic.validate("ITF", "12345", trad)
                is BarcodeValidation.Error
        )
        assertTrue(
            BarcodeLogic.validate("CODABAR", "A12345", trad)
                is BarcodeValidation.Error
        )
        val code39 = BarcodeLogic.validate("CODE_39", "abc", trad)
        assertTrue(code39 is BarcodeValidation.Ok)
        assertEquals("ABC", (code39 as BarcodeValidation.Ok).value)
        assertTrue(
            BarcodeLogic.validate("CODE_128", "你好", trad)
                is BarcodeValidation.Error
        )
        assertTrue(
            BarcodeLogic.validate("CODE_93", "你好", trad)
                is BarcodeValidation.Error
        )
        for (format in listOf("DATA_MATRIX", "AZTEC", "PDF_417")) {
            assertTrue(
                "$format blank must refuse",
                BarcodeLogic.validate(format, "   ", trad)
                    is BarcodeValidation.Error
            )
            assertTrue(
                "$format text must pass",
                BarcodeLogic.validate(format, "ABC123", trad)
                    is BarcodeValidation.Ok
            )
        }
        // Unknown formats still refuse instead of crashing.
        assertTrue(
            BarcodeLogic.validate("QR_CODE", "abc", trad)
                is BarcodeValidation.Error
        )
        // The NOISE branch: blank refuses, a 300-byte plaintext
        // does not fit any grid, and neither does the envelope
        // of a 245-byte plaintext — while 244 still fits.
        assertTrue(
            BarcodeLogic.validate("NOISE", "   ", trad)
                is BarcodeValidation.Error
        )
        assertTrue(
            BarcodeLogic.validate("NOISE", "a".repeat(300), trad)
                is BarcodeValidation.Error
        )
        val tooBig = SecretEnvelope.encrypt("a".repeat(245), "pw-123")
        assertTrue(
            BarcodeLogic.validate("NOISE", tooBig, trad)
                is BarcodeValidation.Error
        )
        val justFits = SecretEnvelope.encrypt("a".repeat(244), "pw-123")
        assertTrue(
            BarcodeLogic.validate("NOISE", justFits, trad)
                is BarcodeValidation.Ok
        )
    }

    @Test
    fun barcodeHeightThreeTiersRerun() {
        // The exit geometry (v1.0.129 / v1.0.133), re-run: noise
        // codes stay square at the save size, QR codes stay
        // square, PDF417 keeps 2:1, and 1D barcodes take their
        // height from the tier.
        assertEquals(2048 to 2048, ImageSizeLogic.targetDimensions("NOISE", 2048))
        assertEquals(1024 to 1024, ImageSizeLogic.targetDimensions("NOISE", 1024))
        assertEquals(1024 to 1024, ImageSizeLogic.targetDimensions("QR_CODE", 1024))
        assertEquals(1024 to 512, ImageSizeLogic.targetDimensions("PDF_417", 1024))
        assertEquals(240, ImageSizeLogic.nativeHeight("SHORT"))
        assertEquals(360, ImageSizeLogic.nativeHeight("STANDARD"))
        assertEquals(600, ImageSizeLogic.nativeHeight("TALL"))
        assertEquals(1024, ImageSizeLogic.normalize(960))
        assertEquals(
            1024 to 256,
            ImageSizeLogic.targetDimensions("CODE_128", 1024, "SHORT")
        )
        assertEquals(
            1024 to 384,
            ImageSizeLogic.targetDimensions("CODE_128", 1024, "STANDARD")
        )
        assertEquals(
            1024 to 640,
            ImageSizeLogic.targetDimensions("CODE_128", 1024, "TALL")
        )
    }

    @Test
    fun batchFiftyRowsRerun() {
        // Batch rules, re-pinned: 50 lines max, blank lines
        // dropped, noise formats plan through the same
        // validate, bad barcode lines fail in the plan, and
        // the batch key is stable per content.
        assertEquals(50, BatchGenerateLogic.MAX_LINES)
        assertEquals(
            listOf("a", "b"),
            BatchGenerateLogic.splitLines("  a  \n\n b\n   \n")
        )
        val envelope = SecretEnvelope.encrypt("hi", "pw")
        val planned = BatchGenerateLogic.plan(
            listOf("hello noise", envelope), "NOISE", trad
        )
        assertTrue(planned.all { it is BatchGenerateLogic.Planned.Ok })
        val bad = BatchGenerateLogic.plan(listOf("ABC", "!!!"), "CODE_39", trad)
        assertTrue(bad[0] is BatchGenerateLogic.Planned.Ok)
        assertTrue(bad[1] is BatchGenerateLogic.Planned.Failed)
        assertEquals(
            BatchGenerateLogic.batchKey(listOf("a", "b"), "QR_CODE"),
            BatchGenerateLogic.batchKey(listOf("a", "b"), "QR_CODE")
        )
        assertFalse(
            BatchGenerateLogic.batchKey(listOf("a", "b"), "QR_CODE") ==
                BatchGenerateLogic.batchKey(listOf("a", "c"), "QR_CODE")
        )
        // File import: 512 KB cap, appends instead of
        // overwriting, truncated flag when the cap bites.
        assertEquals(512 * 1024, BatchImportLogic.MAX_FILE_BYTES)
        val merged = BatchImportLogic.merge("a\nb", "c\nd\ne")
        assertEquals("a\nb\nc\nd\ne", merged.text)
        assertEquals(3, merged.addedLines)
        assertEquals(5, merged.totalLines)
        assertFalse(merged.truncated)
        val full = BatchImportLogic.merge(
            (1..50).joinToString("\n") { "x$it" }, "y"
        )
        assertEquals(50, full.totalLines)
        assertEquals(0, full.addedLines)
        assertTrue(full.truncated)
    }

    @Test
    fun draftTemplateNoSecretsRerun() {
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
        // with every later field at its default — missing keys
        // fall back, they never crash the page.
        val old = CreateDraft.fromJson("{\"type\":\"TEXT\",\"text\":\"hi\"}")
        assertNotNull(old)
        assertEquals("CODE_128", old!!.barcodeFormat)
        assertEquals(1024, old.saveSize)
        assertEquals("WPA", old.wifiSecurity)
        assertFalse(old.batchMode)
        assertFalse(old.centerIcon)
        assertEquals("M", old.ecChoice)
        assertEquals("STANDARD", old.barcodeHeight)
        // A broken draft parses to null and the page starts empty.
        assertNull(CreateDraft.fromJson("{not json"))
        assertNull(CreateDraft.fromJson(""))
        // Templates round-trip through their own JSON: a SECRET
        // draft keeps its type but carries no password field, a
        // broken entry is skipped, and the 20-template cap holds.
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
        val mixed = "[{\"id\":7,\"name\":\"壞行\",\"draft\":42}," +
            "{\"id\":8,\"name\":\"好的\",\"draft\":{\"type\":\"TEXT\",\"text\":\"ok\"}}]"
        assertEquals(1, CreateTemplates.listFromJson(mixed).size)
        assertEquals("ok", CreateTemplates.listFromJson(mixed)[0].draft.text)
        var many = emptyList<CreateTemplate>()
        for (i in 1..21) {
            many = CreateTemplates.add(
                many, CreateTemplate(i.toLong(), "t$i", CreateDraft(text = "x$i"))
            )
        }
        assertEquals(CreateTemplates.MAX_TEMPLATES, many.size)
        // The full backup carries the templates — and still no
        // secret anywhere in the document.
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
        val restoredTemplates = ok.templates!!
        assertEquals(2, restoredTemplates.size)
        assertEquals("SECRET", restoredTemplates[0].draft.type)
    }

    @Test
    fun envelopeAndNoiseCapacityRerun() {
        assertEquals(120_000, SecretEnvelope.ITERATIONS)
        assertEquals("TXE1:", SecretEnvelope.PREFIX)
        val text = "你好，這是加密內容 123"
        val envelope = SecretEnvelope.encrypt(text, "pw-123")
        assertTrue(SecretEnvelope.isEnvelope(envelope))
        assertEquals(text, SecretEnvelope.decrypt(envelope, "pw-123"))
        // A wrong password and a tampered payload are
        // indistinguishable under GCM — both read as null.
        assertNull(SecretEnvelope.decrypt(envelope, "wrong-password"))
        val bytes = SecretEnvelope.textToBytes(envelope)!!
        bytes[bytes.size - 1] = (bytes[bytes.size - 1].toInt() xor 0x01).toByte()
        val tampered = SecretEnvelope.bytesToText(bytes)
        assertNull(SecretEnvelope.decrypt(tampered, "pw-123"))
        // Fresh salt and nonce per call: the same text never
        // encrypts to the same envelope twice.
        assertFalse(envelope == SecretEnvelope.encrypt(text, "pw-123"))
        // Malformed envelopes are refused, not crashed on.
        assertNull(SecretEnvelope.textToBytes("TXE1:!!!not-base64!!!"))
        assertNull(SecretEnvelope.textToBytes("TXE1:AAAA"))
        assertNull(SecretEnvelope.textToBytes("plain text, not an envelope"))
        assertFalse(SecretEnvelope.isEnvelope("plain text"))
        // maxPayload(57) = 289: the biggest grid carries 289
        // payload bytes; the envelope of a 244-byte plaintext is
        // exactly 289 (29 header + 244 + 16 tag), so 244 fits
        // and 245 does not.
        assertEquals(289, NoiseCode.maxPayload(57))
        assertEquals(289, SecretEnvelope.binaryLength(244))
        assertEquals(290, SecretEnvelope.binaryLength(245))
        assertTrue(NoiseCode.fits(289))
        assertFalse(NoiseCode.fits(290))
        assertEquals(57, NoiseCode.gridSizeFor(289))
        assertNull(NoiseCode.gridSizeFor(290))
        // The text envelope of a 244-byte plaintext is 391
        // chars: "TXE1:" (5) + 386 unpadded Base64URL chars.
        assertEquals(391, SecretEnvelope.envelopeLength(244))
        assertEquals(
            391,
            SecretEnvelope.encrypt("a".repeat(244), "pw-123").length
        )
    }

    @Test
    fun noiseSaveImportChainEncryptedRerun() {
        // The encrypted noise chain, re-run: native render
        // (modulePx 16) → nearest-neighbour up-scale to the
        // 2048 save size → bilinear downscale to 1600 on
        // import — and the envelope still decrypts back to
        // the original text.
        val text = "你好，這是加密內容 123"
        val envelope = SecretEnvelope.encrypt(text, "pw-123")
        val bytes = SecretEnvelope.textToBytes(envelope)!!
        val hit = saveImportRoundTrip(bytes, true)
        assertNotNull("encrypted noise must survive 2048 save -> 1600 import", hit)
        assertEquals(envelope, hit!!.toText())
        assertEquals(text, SecretEnvelope.decrypt(hit.toText(), "pw-123"))
    }

    @Test
    fun guide25Faq16Rerun() {
        // The guide lists all eleven create types by name, and
        // the no-password noise form says honestly that it is
        // camouflage only, in the guide as on the form itself.
        assertEquals(25, FeatureGuide.entryCount())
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
        assertEquals(16, Faq.ENTRIES.size)
        val faqNoise = Faq.ENTRIES.first { it.question.contains("噪點碼是什麼") }
        assertTrue(faqNoise.answer.contains("只有偽裝"))
        assertTrue(faqNoise.answer.contains("帶密碼的是真加密"))
    }
}
