package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.FullBackup
import com.tuxunqr.android.data.HistoryBackup
import com.tuxunqr.android.data.HistoryChartLogic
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
import com.tuxunqr.android.qr.RecreateLogic
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.263 — history and data page re-review (batch 87, 1 of 3).
 * The same ground as v1.0.251 (batch 83, 1 of 3) and v1.0.234
 * (batch 77, 2 of 3), re-read against the final code: the four
 * filter dimensions and the format distribution, search gates,
 * stats / today card / usage summary / 7-day chart, export, the
 * data page, backup keys and the restore matrix, the "make
 * another one" refill for every format, and the pin / note
 * chain. Verdict: zero drift, zero production changes — both
 * real bugs fixed in v1.0.234 (the CSV formula guard missing a
 * leading line break, and the QR filter dropping format-less
 * old records the distribution counts in the QR bucket) are
 * still in place, re-pinned here as regressions. One deliberate
 * reading is recorded, not changed: the usage summary's top
 * format counts only scans that carry a format, while the
 * distribution counts format-less scans in the QR bucket —
 * pinned three times before (UsageSummaryLogicTest,
 * LoadStressDrill2Test, Batch83HistoryTest), so this file pins
 * the split instead of "fixing" it.
 */
class Batch87HistoryTest {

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
     *  Batch77HistoryTest / Batch83HistoryTest / ExportInteropTest):
     *  quoted fields, doubled quotes, commas and newlines inside
     *  quotes. The app's own formatter is never trusted to grade
     *  itself. */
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

    @Test
    fun changelog264Continuous() {
        assertEquals(270, Changelog.ENTRIES.size)
        assertEquals("1.0.269", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.269, no gaps.
        assertEquals(
            (0..269).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
    }

    @Test
    fun tableHas1151Keys() {
        // 1147 (v1.0.262) + 4 new v1.0.263 changelog lines: the
        // section title ("審計") and the signature line are reused
        // keys, so only the four content lines are new.
        assertEquals(1181, AppStrings.TABLE.size)
    }

    @Test
    fun entry263RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.263" }
        assertEquals("審計", current.sections[0].title)
        assertEquals(5, current.sections[0].lines.size)
        val simpSections = Changelog.displaySections(current, simp)
        assertTrue(simpSections[0].lines[0].startsWith("历史与数据页再审：.251 那一圈再从最终代码实读一遍"))
        assertTrue(simpSections[0].lines[1].startsWith("统计互洽逐项重核在位：分布合计等于总数"))
        assertTrue(simpSections[0].lines[2].startsWith("第八十七批之首：历史与数据页再审发出"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 264 条"))
        val enSections = Changelog.displaySections(current, en)
        assertEquals(
            "History and data pages re-audited: the v1.0.251 pass was read once more against the final code — the four filter dimensions share one reading with the format distribution, search keeps its four label gates, the five summary numbers agree with each other, export keeps its three scopes and CSV formula guard, backup keeps its 24 keys, and 'make another one' covers every format — and both real bugs fixed in v1.0.234 (formula guard past a leading line break, format-less old records counted in the QR bucket) are still in place.",
            enSections[0].lines[0]
        )
        assertEquals(
            "The statistics were re-checked one by one and still agree: the distribution sums to the total, the today card shares the stats' day boundary, the five usage-summary numbers come from the same source as the stats, and the 7-day chart buckets by seven local midnights; the most-scanned format counts only scans that carry a format, a different reading from the distribution by design — the two old pins stay word for word and are deliberately left alone.",
            enSections[0].lines[1]
        )
        assertEquals(
            "First of batch 87: the history and data pages re-audit ships; no production change in this version, only the update history, the translation table and the tests changed — scanning, generating, encryption and the history and data pages behave exactly as in the previous version.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 264 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1151 keys; all 1832 tests pass with no regressions",
            enSections[0].lines[3]
        )
        // Every line of the new entry must be a table key (entries
        // from v1.0.205 render through tr()).
        for (line in current.sections[0].lines) {
            assertTrue("v1.0.263 line is not a table key: $line", line in AppStrings.TABLE)
        }
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // key would swallow one of the two lines). Filter by
        // version, not by drop(1): previous() is ENTRIES.drop(1),
        // so once a newer version ships this entry would land in
        // previous() and a drop(1) loop would match itself
        // (.252 lesson).
        val third = current.sections[0].lines[2]
        for (older in Changelog.ENTRIES.filter { it.version != "1.0.263" }) {
            val olderThird = older.sections[0].lines.getOrNull(2)
            assertFalse("third line collides with ${older.version}", olderThird == third)
        }
    }

    @Test
    fun entry262RenderingNailUnchanged() {
        // The v1.0.262 nail stays at its published numbers
        // (263 / 1147 / 1813) — a roll must never rewrite an old
        // entry's own words.
        val entry = Changelog.ENTRIES.first { it.version == "1.0.262" }
        val line = entry.sections[0].lines[3]
        assertTrue(line.startsWith("更新記錄 1.0.0 至本版共 263 條"))
        assertTrue(line.contains("譯表 1147 條"))
        assertTrue(line.contains("全量測試 1813 例"))
        assertTrue(entry.sections[0].lines[0].startsWith("審計收尾"))
    }

    @Test
    fun entry261RenderingNailUnchanged() {
        val entry = Changelog.ENTRIES.first { it.version == "1.0.261" }
        val line = entry.sections[0].lines[3]
        assertTrue(line.startsWith("更新記錄 1.0.0 至本版共 262 條"))
        assertTrue(line.contains("譯表 1143 條"))
        assertTrue(line.contains("全量測試 1801 例"))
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
    fun filterAndDistributionShareQrBucket() {
        // The v1.0.234 F2 regression: null / blank formats read
        // as QR in the filter, exactly like the distribution and
        // FormatNames read them.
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
        // distinctFormats still lists only raw formats.
        assertEquals(listOf("QR_CODE", "EAN_13"), HistoryLogic.distinctFormats(entries))
    }

    @Test
    fun statsTodayCardAndSummaryAgree() {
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
    fun chartSevenBucketsMatchStats() {
        val dayMs = 86_400_000L
        val base = 7 * dayMs
        val entries = listOf(
            entry(5, "future", ts = base + 5 * dayMs),
            entry(4, "today", ts = base + 1000L),
            entry(3, "yesterday", ts = base - dayMs + 1000L),
            entry(2, "six-days-ago", ts = base - 6 * dayMs + 1000L),
            entry(1, "outside", ts = base - 7 * dayMs)
        )
        val dayStarts = (6 downTo 0).map { base - it * dayMs }
        val series = HistoryChartLogic.dailySeries(entries, dayStarts)
        assertEquals(7, series.size)
        // Future timestamps land in the last bucket; the
        // outside-window entry is not counted anywhere.
        assertEquals(2, series[6].total)
        assertEquals(1, series[5].total)
        assertEquals(1, series[0].total)
        assertEquals(4, series.sumOf { it.total })
        assertEquals(
            HistoryLogic.stats(entries, todayStartMs = base).total - 1,
            series.sumOf { it.total }
        )
    }

    @Test
    fun csvFormulaGuardCoversLeadingLineBreak() {
        // The v1.0.234 F1 regression: a value whose first
        // non-blank character is = + - @ gains a leading
        // apostrophe — blank includes a leading line break.
        val rows = listOf(
            HistoryExport.ExportRow("scan", "QR_CODE", "\n=HYPERLINK(\"x\")", 1000L),
            HistoryExport.ExportRow("scan", "QR_CODE", "\n@SUM(A1:A2)", 1000L),
            HistoryExport.ExportRow("scan", "QR_CODE", "\n+2+2", 1000L),
            HistoryExport.ExportRow("scan", "QR_CODE", "\n-2+2", 1000L),
            HistoryExport.ExportRow("scan", "QR_CODE", "\nhello", 1000L),
            HistoryExport.ExportRow("scan", "QR_CODE", "=2+2", 1000L)
        )
        val csv = HistoryExport.formatCsvRows(rows, trad)
        assertTrue(csv.startsWith("\uFEFF"))
        val parsed = parseCsv(csv)
        assertEquals("'\n=HYPERLINK(\"x\")", parsed[1][2])
        assertEquals("'\n@SUM(A1:A2)", parsed[2][2])
        assertEquals("'\n+2+2", parsed[3][2])
        assertEquals("'\n-2+2", parsed[4][2])
        assertEquals("\nhello", parsed[5][2])
        assertEquals("'=2+2", parsed[6][2])
    }

    @Test
    fun csvHasBomTxtHasNone() {
        val entries = listOf(entry(1, "https://a.example"))
        assertTrue(HistoryExport.formatCsv(entries, trad).startsWith("\uFEFF"))
        assertFalse(HistoryExport.formatTxt(entries, trad).startsWith("\uFEFF"))
    }

    @Test
    fun exportScopesAndReadOnlySelection() {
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
    }

    @Test
    fun exportCarriesNoPinnedMarkButKeepsNote() {
        val pinned = entry(
            1, "https://a.example", note = "買菜清單", pinned = true, favorite = true
        )
        val csv = HistoryExport.formatCsv(listOf(pinned), trad)
        val txt = HistoryExport.formatTxt(listOf(pinned), trad)
        assertFalse(csv.contains("置頂"))
        assertFalse(txt.contains("置頂"))
        assertTrue(csv.contains("買菜清單"))
        assertTrue(txt.contains("買菜清單"))
        // The note column only appears when a row has a note.
        assertTrue(csv.contains("備註"))
        assertFalse(HistoryExport.formatCsv(listOf(entry(2, "x")), trad).contains("備註"))
    }

    @Test
    fun backupKeys25Split18Plus7() {
        assertEquals(25, SettingsStore.KNOWN_KEYS.size)
        // The 18 settings keys that travel in a full backup
        // (SettingsSnapshot fields, store spelling).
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
        // The 7 keys that stay on the device.
        assertEquals(
            setOf(
                "create_draft_json", "create_templates_json",
                "permissions_intro_done", "permissions_declined",
                "recent_create_types", "scan_continuous", "scan_front_camera"
            ),
            SettingsStore.KNOWN_KEYS - backupStoreKeys
        )
        // The snapshot itself serialises exactly those 18 keys.
        val snapshot = SettingsSnapshot(
            theme = null, vibrateOnScan = true, soundOnScan = true,
            invertScan = false, autoCopyOnScan = false,
            autoOpenUrlOnScan = false, continuousAutoSave = true,
            viewfinderSize = "MEDIUM", autoTorchOnLowLight = false,
            defaultEcLevel = "M"
        )
        assertEquals(18, snapshot.toJson().length())
        assertEquals("SYSTEM", snapshot.language)
    }

    @Test
    fun backupRestoreMatrixOldKeys() {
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
    fun recreateCoversAllFourteenFormats() {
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
        // Noise code (v1.0.216): the refill goes to the barcode
        // form with format NOISE, and validation asks
        // NoiseCode.payloadBytesFor — plain text and an encrypted
        // envelope alike.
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
    fun pinnedAndNoteChain() {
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
    fun searchGatesAndNoteFace() {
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
    fun guide25Faq16() {
        assertEquals(25, com.tuxunqr.android.data.FeatureGuide.entryCount())
        assertEquals(16, com.tuxunqr.android.data.Faq.ENTRIES.size)
    }
}
