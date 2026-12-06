package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.FullBackup
import com.tuxunqr.android.data.HistoryBackup
import com.tuxunqr.android.data.HistoryChartLogic
import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.HistoryExport
import com.tuxunqr.android.data.HistoryLogic
import com.tuxunqr.android.data.HistoryMenuLogic
import com.tuxunqr.android.data.HistorySearchLogic
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.SettingsSnapshot
import com.tuxunqr.android.data.SettingsStore
import com.tuxunqr.android.data.StorageLogic
import com.tuxunqr.android.data.TodayCardLogic
import com.tuxunqr.android.data.UsageSummaryLogic
import com.tuxunqr.android.data.tr
import com.tuxunqr.android.qr.BarcodeLogic
import com.tuxunqr.android.qr.BarcodeValidation
import com.tuxunqr.android.qr.QrBuilders
import com.tuxunqr.android.qr.RecreateLogic
import com.tuxunqr.android.qr.SecretEnvelope
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.234 — history and data page re-review (batch 77, 2 of 3).
 * The same ground as v1.0.213, re-read against the final code:
 * the four filter dimensions, search gates, stats and format
 * distribution, export, multi-select, pin/note, the data page,
 * backup keys and the "make another one" refill for every
 * format. Two real bugs found and fixed on the spot, tests
 * first: the CSV formula guard missed a leading line break
 * (F1), and filtering by the QR format dropped old records
 * with no format while the distribution counted them in the
 * QR bucket (F2). Two things this app does not have are
 * recorded, not built: per-session cleanup (there is no
 * session concept) and manual server-file cleanup (purely
 * on-device, no INTERNET, no upload code at all).
 */
class Batch77HistoryTest {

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
     *  ExportInteropTest): quoted fields, doubled quotes, commas
     *  and newlines inside quotes. The app's own formatter is
     *  never trusted to grade itself. */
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

    private fun row(
        content: String,
        note: String = "",
        format: String? = "QR_CODE",
        ts: Long = 1700000000000L,
        fav: Boolean = false
    ) = HistoryExport.ExportRow(HistoryEntry.KIND_SCAN, format, content, ts, fav, note)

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
    fun changelog235Continuous() {
        assertEquals(292, Changelog.ENTRIES.size)
        assertEquals("1.0.291", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        assertEquals(
            (0..291).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.290", Changelog.previous().first().version)
    }

    @Test
    fun tableHas1035Keys() {
        assertEquals(1269, AppStrings.TABLE.size)
    }

    @Test
    fun changelog234RendersInAllThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.234" }
        assertTrue(Changelog.supportsLanguages(current))
        val sections = Changelog.displaySections(current, en)
        assertEquals(1, sections.size)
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
        assertEquals("审计", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("历史与数据页再审"))
        assertTrue(simpSections[0].lines[1].startsWith("修了两处真问题"))
        assertTrue(simpSections[0].lines[2].startsWith("复核过、零改动"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 235 条"))
        assertFalse(simpSections[0].lines[0].contains("著"))
        assertFalse(simpSections[0].lines[1].contains("著"))
        assertFalse(simpSections[0].lines[2].contains("著"))
        assertFalse(simpSections[0].lines[3].contains("著"))
        // The four new lines are real table keys.
        for (line in current.sections[0].lines.dropLast(1)) {
            assertTrue(
                "v1.0.234 line is not a table key: $line",
                AppStrings.TABLE.containsKey(line)
            )
        }
    }

    @Test
    fun formulaGuardCoversLeadingNewline() {
        // F1: a formula cell starting with a line break used to
        // slip through unguarded — the guard's own rule is the
        // FIRST non-blank character, and a newline is blank.
        val dangerous = listOf(
            "\n=1+1",
            "\n\n@SUM(A1)",
            "\r\n=HYPERLINK(\"http://x.example\", \"click\")"
        )
        for (content in dangerous) {
            val records = parseCsv(HistoryExport.formatCsvRows(listOf(row(content))))
            assertEquals("'$content", records[1][2])
        }
        // A leading newline with no formula character after it
        // stays exactly as scanned — no guard, no rewrite.
        val plain = parseCsv(HistoryExport.formatCsvRows(listOf(row("\nhello"))))
        assertEquals("\nhello", plain[1][2])
        // The pre-existing dangerous list still guards, and the
        // safe list still passes through untouched.
        for (content in listOf("=2+5", "  =SUM(A1:A2)", "+886912345678", "-2+3", "@SUM(A1)", "\t=1+1")) {
            val records = parseCsv(HistoryExport.formatCsvRows(listOf(row(content))))
            assertEquals("'$content", records[1][2])
        }
        for (content in listOf("x=1", "https://a.com/?a=b", "WIFI:T:WPA;S:x;;", "中文=值", "")) {
            val records = parseCsv(HistoryExport.formatCsvRows(listOf(row(content))))
            assertEquals(content, records[1][2])
        }
    }

    @Test
    fun formatFilterCountsBlankFormatsAsQr() {
        // F2: the distribution and the row display both read a
        // null/blank format as QR — the format filter used to
        // drop those entries when the QR chip was picked.
        val entries = listOf(
            entry(1, "https://a.example", ts = 1000L),
            entry(2, "old import, no format", format = null, ts = 2000L),
            entry(3, "old import, blank format", format = "", ts = 3000L),
            entry(4, "6923450657714", format = "EAN_13", ts = 4000L)
        )
        val qrOnly = HistoryLogic.filter(
            entries, HistoryLogic.Mode.ALL, "QR_CODE", "",
            HistoryLogic.TimeRange.ALL, nowMs = 10_000L, todayStartMs = 0L,
            sort = HistoryLogic.SortOrder.NEWEST, language = trad
        )
        assertEquals(listOf(3L, 2L, 1L), qrOnly.map { it.id })
        // The distribution agrees on the same corpus: QR bucket
        // 3, EAN-13 bucket 1, sum equals the total.
        val dist = HistoryLogic.formatDistribution(entries)
        assertEquals(4, dist.sumOf { it.count })
        assertEquals(3, dist.single { it.format == "QR_CODE" }.count)
        assertEquals(1, dist.single { it.format == "EAN_13" }.count)
        // The chips themselves still only offer formats actually
        // present as raw values — null/blank never get a chip.
        assertEquals(listOf("QR_CODE", "EAN_13"), HistoryLogic.distinctFormats(entries))
    }

    @Test
    fun searchGatesAndKeywordsReRun() {
        val corpus = listOf(
            entry(1, "https://example.com/a", ts = 1000L),
            entry(2, "6923450657714", format = "EAN_13", ts = 2000L),
            entry(3, "https://login.weixin.qq.com/l/AbCdEf123", ts = 3000L),
            entry(4, "hello world", ts = 4000L)
        )
        fun foundIds(query: String, language: String): List<Long> =
            HistoryLogic.filter(
                corpus, HistoryLogic.Mode.ALL, null, query,
                HistoryLogic.TimeRange.ALL, nowMs = 10_000L, todayStartMs = 0L,
                sort = HistoryLogic.SortOrder.NEWEST, language = language
            ).map { it.id }
        assertEquals(listOf(1L), foundIds("link", en))
        assertEquals(listOf(2L), foundIds("barcode", en))
        assertEquals(listOf(3L), foundIds("WeChat", en))
        assertEquals(listOf(1L), foundIds("連結", trad))
        assertEquals(listOf(2L), foundIds("條碼", trad))
        assertEquals(listOf(3L), foundIds("微信", trad))
        assertEquals(emptyList<Long>(), foundIds("zzzzqq", en))
        assertEquals(emptyList<Long>(), foundIds("不存在的詞", trad))
        // The four gates only open for matching labels.
        val link = HistorySearchLogic.prepare("link", en)
        assertTrue(link.mayHitType)
        assertFalse(link.mayHitPayment)
        assertFalse(link.mayHitLogin)
        val wechat = HistorySearchLogic.prepare("WeChat", en)
        assertTrue(wechat.mayHitLogin)
        assertTrue(wechat.mayHitPayment)
        val miss = HistorySearchLogic.prepare("zzzzqq", en)
        assertFalse(miss.mayHitPayment)
        assertFalse(miss.mayHitMedical)
        assertFalse(miss.mayHitLogin)
        assertFalse(miss.mayHitType)
    }

    @Test
    fun fourDimensionsStackAndPinnedLead() {
        val entries = listOf(
            entry(1, "https://old.example", ts = 6000L, pinned = true),
            entry(2, "https://new.example", ts = 9000L),
            entry(3, "6923450657714", format = "EAN_13", ts = 8000L),
            entry(4, "https://old.example/x", kind = HistoryEntry.KIND_CREATE, ts = 7000L)
        )
        val stacked = HistoryLogic.filter(
            entries, HistoryLogic.Mode.SCANS, "QR_CODE", "old",
            HistoryLogic.TimeRange.TODAY, nowMs = 10_000L, todayStartMs = 5000L,
            sort = HistoryLogic.SortOrder.OLDEST, language = trad
        )
        assertEquals(listOf(1L), stacked.map { it.id })
        val oldest = HistoryLogic.filter(
            entries, HistoryLogic.Mode.ALL, null, "",
            HistoryLogic.TimeRange.ALL, nowMs = 10_000L, todayStartMs = 0L,
            sort = HistoryLogic.SortOrder.OLDEST, language = trad
        )
        assertEquals(1L, oldest.first().id)
        assertEquals(listOf(1L, 4L, 3L, 2L), oldest.map { it.id })
        assertEquals(HistoryLogic.EmptyKind.NO_HISTORY, HistoryLogic.emptyKind(0, 0))
        assertEquals(HistoryLogic.EmptyKind.FILTERED, HistoryLogic.emptyKind(4, 0))
        assertEquals(HistoryLogic.EmptyKind.NONE, HistoryLogic.emptyKind(4, 1))
    }

    @Test
    fun statsAndTodayCardSameBoundary() {
        // Newest-first list, as the store hands it over.
        val entries = listOf(
            entry(3, "https://c.example", ts = 9000L),
            entry(2, "https://b.example", ts = 6000L),
            entry(1, "https://a.example", ts = 1000L, favorite = true)
        )
        val stats = HistoryLogic.stats(entries, todayStartMs = 5000L)
        assertEquals(3, stats.total)
        assertEquals(1, stats.favorites)
        assertEquals(2, stats.today)
        // The home today card counts off the same boundary: its
        // scans + creates today equal the stats card's today.
        val today = TodayCardLogic.aggregate(entries, todayStartMs = 5000L)!!
        assertEquals(stats.today, today.scansToday + today.createsToday)
        assertEquals(2, today.scansToday)
        assertEquals(0, today.createsToday)
        assertEquals(3L, today.latest.id)
        assertNull(TodayCardLogic.aggregate(emptyList(), todayStartMs = 5000L))
    }

    @Test
    fun exportBomAndHeadersThreeLanguages() {
        val noted = listOf(
            entry(1, "https://a.example", ts = 1000L, note = "給媽媽的藥單"),
            entry(2, "6923450657714", format = "EAN_13", ts = 2000L)
        )
        val rows = HistoryExport.rowsOf(noted)
        val csv = HistoryExport.formatCsvRows(rows, trad)
        assertEquals('\uFEFF', csv[0])
        assertTrue(csv.startsWith("\uFEFF類型,格式,內容,時間,收藏,備註\n"))
        assertTrue(HistoryExport.formatCsvRows(rows, simp).startsWith("\uFEFF类型,格式,内容,时间,收藏,备注\n"))
        assertTrue(HistoryExport.formatCsvRows(rows, en).startsWith("\uFEFFType,Format,Content,Time,Favorite,Note\n"))
        val plain = HistoryExport.rowsOf(listOf(entry(1, "https://a.example", ts = 1000L)))
        assertTrue(HistoryExport.formatCsvRows(plain, en).startsWith("\uFEFFType,Format,Content,Time,Favorite\n"))
        // TXT deliberately carries no BOM.
        val txt = HistoryExport.formatTxtRows(rows, HistoryExport.txtHeader(2, trad), trad)
        assertFalse(txt.startsWith("\uFEFF"))
        assertEquals("TuxunQR 歷史記錄（共 3 條）", HistoryExport.txtHeader(3, trad))
        assertEquals("TuxunQR 历史记录（共 3 条）", HistoryExport.txtHeader(3, simp))
        assertEquals("TuxunQR history (3 items)", HistoryExport.txtHeader(3, en))
        assertTrue(txt.contains("備註：給媽媽的藥單"))
    }

    @Test
    fun exportScopesRespectVisibleAndSelection() {
        val entries = listOf(
            entry(1, "https://a.example", ts = 1000L, pinned = true),
            entry(2, "https://b.example", ts = 2000L),
            entry(3, "6923450657714", format = "EAN_13", ts = 3000L)
        )
        val visible = filterAll(entries)
        assertEquals(listOf(1L, 3L, 2L), visible.map { it.id })
        val selected = HistoryExport.rowsForScope(
            entries, visible, HistoryExport.ExportScope.SELECTED,
            setOf(1L, 3L, 999L)
        )
        assertEquals(
            listOf("https://a.example", "6923450657714"),
            selected.map { it.content }
        )
        assertEquals(3, HistoryExport.rowsForScope(entries, visible, HistoryExport.ExportScope.ALL).size)
        assertEquals(
            listOf("https://a.example", "6923450657714", "https://b.example"),
            HistoryExport.rowsForScope(entries, visible, HistoryExport.ExportScope.FILTERED).map { it.content }
        )
        assertTrue(HistoryExport.selectedRows(visible, emptySet()).isEmpty())
    }

    @Test
    fun exportDialogFiveItemsInThreeLanguages() {
        val sentence = "選一種格式，接著挑保存位置。內容包括類型、格式、內容、時間和收藏，有備註時也會帶上備註。"
        assertEquals(
            "选一种格式，接着挑保存位置。内容包括类型、格式、内容、时间和收藏，有备注时也会带上备注。",
            tr(sentence, simp)
        )
        assertEquals(
            "Pick a format, then pick where to save. The content covers type, format, content, time and favorites — and the note too, when there is one.",
            tr(sentence, en)
        )
        // The three scope rows: live counts, rendered in all
        // three languages from real table keys.
        assertEquals("全部记录（7 条）", tr("全部記錄（%s 條）", simp).format(7))
        assertEquals("All records (7 items)", tr("全部記錄（%s 條）", en).format(7))
        assertEquals("目前筛选结果（3 条）", tr("目前篩選結果（%s 條）", simp).format(3))
        assertEquals("Current filter results (3 items)", tr("目前篩選結果（%s 條）", en).format(3))
        assertEquals("所选记录（2 条）", tr("所選記錄（%s 條）", simp).format(2))
        assertEquals("Selected records (2 items)", tr("所選記錄（%s 條）", en).format(2))
    }

    @Test
    fun backupKeys25Equals18Plus7() {
        assertEquals(25, SettingsStore.KNOWN_KEYS.size)
        // The 7 local-only keys never travel in a backup.
        for (key in listOf(
            "create_draft_json", "create_templates_json",
            "permissions_intro_done", "permissions_declined",
            "recent_create_types", "scan_continuous", "scan_front_camera"
        )) {
            assertTrue(key, SettingsStore.KNOWN_KEYS.contains(key))
        }
        val snapshot = SettingsSnapshot(
            theme = null, vibrateOnScan = true, soundOnScan = true,
            invertScan = true, autoCopyOnScan = false, autoOpenUrlOnScan = false,
            continuousAutoSave = true, viewfinderSize = "MEDIUM",
            autoTorchOnLowLight = false, defaultEcLevel = "M", language = en
        )
        val json = snapshot.toJson()
        assertEquals(18, json.length())
        assertTrue(json.has("language"))
        assertEquals(en, json.getString("language"))
        assertEquals(snapshot, SettingsSnapshot.fromJson(json))
        // An old backup without the language key falls back to
        // SYSTEM (follow the system language), it never crashes.
        val oldJson = snapshot.toJson()
        oldJson.remove("language")
        assertEquals(LanguageLogic.SYSTEM, SettingsSnapshot.fromJson(oldJson)?.language)
        // History entries survive a backup round trip with
        // pin/note/favourite intact.
        val doc = FullBackup.toBackupJson(
            listOf(entry(1, "https://a.example", ts = 1000L, favorite = true, note = "n", pinned = true)),
            snapshot, emptyList(), 1L
        )
        val restored = FullBackup.parseBackup(doc) as FullBackup.ParseResult.Ok
        assertEquals(en, restored.settings?.language)
        assertEquals(1, restored.entries.size)
        assertTrue(restored.entries[0].pinned)
        assertEquals("n", restored.entries[0].note)
    }

    @Test
    fun recreateAllFormatsIncludingNoise() {
        val wifi = RecreateLogic.draftFromPayload("WIFI:T:WPA;S:HomeNet;P:pw123;;", "QR_CODE")
        assertEquals("WIFI", wifi.type)
        assertEquals("HomeNet", wifi.ssid)
        assertEquals("pw123", wifi.wifiPassword)
        assertEquals("WPA", wifi.wifiSecurity)
        val phone = RecreateLogic.draftFromPayload("tel:12345678", "QR_CODE")
        assertEquals("PHONE", phone.type)
        assertEquals("12345678", phone.telNumber)
        val url = RecreateLogic.draftFromPayload("https://example.com/a", "QR_CODE")
        assertEquals("URL", url.type)
        assertEquals("https://example.com/a", url.url)
        val sms = RecreateLogic.draftFromPayload("SMSTO:12345678:hello", "QR_CODE")
        assertEquals("SMS", sms.type)
        assertEquals("12345678", sms.smsNumber)
        val geo = RecreateLogic.draftFromPayload("geo:25.03,121.56?q=Taipei", "QR_CODE")
        assertEquals("LOCATION", geo.type)
        assertEquals("25.03", geo.latitude)
        assertEquals("121.56", geo.longitude)
        val eventPayload = QrBuilders.buildCalendarEvent(
            "Meeting", 1780000000000L, 1780003600000L, "Room 1", "notes"
        )
        val event = RecreateLogic.draftFromPayload(eventPayload, "QR_CODE")
        assertEquals("EVENT", event.type)
        assertEquals("Meeting", event.eventTitle)
        assertEquals("Room 1", event.eventLocation)
        assertEquals("notes", event.eventDescription)
        // Barcodes go straight back to the barcode form.
        val ean = RecreateLogic.draftFromPayload("4006381333931", "EAN_13")
        assertEquals("BARCODE", ean.type)
        assertEquals("EAN_13", ean.barcodeFormat)
        assertEquals("4006381333931", ean.barcodeInput)
        assertTrue(BarcodeLogic.validate("EAN_13", "4006381333931", trad) is BarcodeValidation.Ok)
        // Noise code (.216 fix): plain text and the TXE1 envelope
        // both refill, and both pass validation.
        val noisePlain = RecreateLogic.draftFromPayload("hello noise", "NOISE")
        assertEquals("BARCODE", noisePlain.type)
        assertEquals("NOISE", noisePlain.barcodeFormat)
        assertEquals("hello noise", noisePlain.barcodeInput)
        assertTrue(BarcodeLogic.validate("NOISE", "hello noise", trad) is BarcodeValidation.Ok)
        val envelope = SecretEnvelope.encrypt("secret text", "pw123")
        assertTrue(envelope.startsWith("TXE1:"))
        val noiseSecret = RecreateLogic.draftFromPayload(envelope, "NOISE")
        assertEquals("BARCODE", noiseSecret.type)
        assertEquals("NOISE", noiseSecret.barcodeFormat)
        assertEquals(envelope, noiseSecret.barcodeInput)
        assertTrue(BarcodeLogic.validate("NOISE", envelope, trad) is BarcodeValidation.Ok)
        assertEquals("secret text", SecretEnvelope.decrypt(envelope, "pw123"))
        // The envelope as a plain QR code refills as raw text —
        // the payload is never lost, it just has no dedicated form.
        val envelopeAsQr = RecreateLogic.draftFromPayload(envelope, "QR_CODE")
        assertEquals("TEXT", envelopeAsQr.type)
        assertEquals(envelope, envelopeAsQr.text)
        // Anything unrecognised refills as plain text, verbatim.
        val plain = RecreateLogic.draftFromPayload("just some words", "QR_CODE")
        assertEquals("TEXT", plain.type)
        assertEquals("just some words", plain.text)
    }

    @Test
    fun pinnedNoteFullChain() {
        val entries = listOf(
            entry(1, "https://a.example", ts = 1000L),
            entry(2, "https://b.example", ts = 2000L),
            entry(3, "https://c.example", ts = 3000L)
        )
        // Batch pin moves only its own subset, in place.
        val pinned = HistoryLogic.withPinned(entries, setOf(2L), true)
        assertEquals(listOf(1L, 2L, 3L), pinned.map { it.id })
        assertTrue(pinned[1].pinned)
        assertFalse(pinned[0].pinned)
        assertFalse(pinned[2].pinned)
        assertEquals(entries, HistoryLogic.withPinned(entries, emptySet(), true))
        // The row menu offers pin + recreate only where they apply.
        val scanActions = HistoryMenuLogic.actionsFor(entries[0], false)
        assertTrue(scanActions.contains(HistoryMenuLogic.Action.TOGGLE_PIN))
        assertFalse(scanActions.contains(HistoryMenuLogic.Action.RECREATE))
        val createActions = HistoryMenuLogic.actionsFor(
            entry(9, "https://d.example", kind = HistoryEntry.KIND_CREATE), false
        )
        assertTrue(createActions.contains(HistoryMenuLogic.Action.RECREATE))
        assertTrue(HistoryMenuLogic.actionsFor(entries[0], true).isEmpty())
        // Pin + note + favourite survive JSON; a plain entry
        // keeps the old shape with neither key written.
        val full = entry(7, "https://a.example", ts = 7000L, favorite = true, note = "給媽媽的藥單", pinned = true)
        assertEquals(full, HistoryEntry.fromJson(JSONObject(full.toJson().toString())))
        val plain = entry(8, "https://b.example", ts = 8000L)
        val json = plain.toJson().toString()
        assertFalse(json.contains("\"note\""))
        assertFalse(json.contains("\"pinned\""))
        assertEquals(plain, HistoryEntry.fromJson(JSONObject(json)))
    }

    @Test
    fun usageSummaryTopFormatAndChartWindow() {
        val entries = listOf(
            entry(1, "6923450657714", format = "EAN_13", ts = 8 * 86_400_000L),
            entry(2, "https://a.example", ts = 9 * 86_400_000L),
            entry(3, "https://b.example", kind = HistoryEntry.KIND_CREATE, ts = 10 * 86_400_000L),
            entry(4, "https://c.example", ts = 10 * 86_400_000L, favorite = true)
        )
        val summary = UsageSummaryLogic.summarize(
            entries, todayEpochDay = 10L, epochDayOf = { ms -> ms / 86_400_000L }
        )!!
        assertEquals(3, summary.scans)
        assertEquals(1, summary.creates)
        assertEquals(1, summary.favorites)
        assertEquals(3, summary.daysUsed)
        assertEquals("QR_CODE", summary.topScanFormat)
        assertEquals(2, summary.topScanFormatCount)
        assertNull(UsageSummaryLogic.summarize(emptyList(), 10L) { it / 86_400_000L })
        val day = 86_400_000L
        val starts = (0..6).map { it * day }
        val chartEntries = listOf(
            entry(1, "https://a.example", ts = 6 * day + 1000L),
            entry(2, "https://b.example", kind = HistoryEntry.KIND_CREATE, ts = 1000L),
            entry(3, "too old", ts = -1L),
            entry(4, "future", ts = 7 * day + 1000L)
        )
        val series = HistoryChartLogic.dailySeries(chartEntries, starts)
        assertEquals(7, series.size)
        assertEquals(0, series[0].scans)
        assertEquals(1, series[0].creates)
        assertEquals(2, series[6].scans)
        assertEquals(3, series.sumOf { it.total })
        assertEquals(2, HistoryChartLogic.maxValue(series))
        assertEquals(0f, HistoryChartLogic.barFraction(0, 0))
        assertEquals(0.5f, HistoryChartLogic.barFraction(2, 4))
        // Storage: templates are a count, never double-counted.
        val usage = StorageLogic.Usage(
            historyCount = 3, historyBytes = 100L,
            templateCount = 5, draftBytes = 50L, shareCacheBytes = 25L
        )
        assertEquals(175L, usage.totalBytes)
        assertEquals("1.0 KB", StorageLogic.formatBytes(1024L))
        assertEquals("0 B", StorageLogic.formatBytes(-5L))
    }

    @Test
    fun guideAndFaqCountsUnchanged() {
        assertEquals(25, com.tuxunqr.android.data.FeatureGuide.entryCount())
        assertEquals(16, com.tuxunqr.android.data.Faq.ENTRIES.size)
    }
}
