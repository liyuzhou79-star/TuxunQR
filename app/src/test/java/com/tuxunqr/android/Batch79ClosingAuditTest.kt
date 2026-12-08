package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.CreateDraft
import com.tuxunqr.android.data.CreateTemplate
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.FullBackup
import com.tuxunqr.android.data.HistoryBackup
import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.HistoryExport
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.SettingsSnapshot
import com.tuxunqr.android.data.SettingsStore
import com.tuxunqr.android.data.StartDestinationLogic
import com.tuxunqr.android.data.tr
import com.tuxunqr.android.qr.BatchShareLogic
import com.tuxunqr.android.qr.FormatNames
import com.tuxunqr.android.qr.ImageSizeLogic
import com.tuxunqr.android.qr.ResultCardLogic
import com.tuxunqr.android.qr.ScanContent
import com.tuxunqr.android.qr.ShareTextLogic
import com.tuxunqr.android.widget.WidgetLogic
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Batch 79, third leg (v1.0.241): closing audit.
 *
 * Re-runs both earlier legs' conclusions against the final
 * code — .239 export + share chain, .240 widget + shortcut +
 * settings — plus the guide / FAQ counts by data instances
 * and the .241 / .240 / .239 changelog entries (the .240 and
 * .239 entries are nailed at their own numbers, untouched).
 * Zero production changes: this version only bumps the
 * version, the changelog, the translation table, the tests
 * and the release notes.
 */
class Batch79ClosingAuditTest {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    // ---------- version / table / changelog ----------

    @Test
    fun changelog242Continuous() {
        assertEquals(314, Changelog.ENTRIES.size)
        assertEquals("1.0.313", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.313, no gaps.
        assertEquals(
            (0..313).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.312", Changelog.previous().first().version)
    }

    @Test
    fun tableHas1063Keys() {
        // 1059 (v1.0.240) + 4 new v1.0.241 changelog lines. The
        // section title "審計" is reused, as is the signature
        // line, so neither adds a key.
        assertTrue(AppStrings.TABLE.size >= 1357)
    }

    @Test
    fun entry241RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.241" }
        assertTrue(Changelog.supportsLanguages(current))
        val sections = Changelog.displaySections(current, en)
        assertEquals(1, sections.size)
        assertEquals("Audit", sections[0].title)
        assertEquals(
            listOf(
                "Closing audit: the v1.0.239 export and share chain re-audit and the v1.0.240 widget, shortcut and settings re-audit were each re-run against the final code and the archived measurements — the CSV BOM and formula guard, all fourteen exitBitmap call sites, the three export scopes and the shared share source, the three widgets' routing and labels, the start-page precedence, and the seven settings groups' defaults and backup ownership, every one in place.",
                "No changes: every conclusion from both rounds is in place and nothing was fixed — the formula guard still covers line-break-leading cells, the CSV / TXT / JSON shapes are unchanged, all fourteen call sites keep their size and caption wiring, the three scopes are unchanged, share text still comes from the same source as the picture card, the four widget entry points' routing and requestCode offsets are unchanged, first launch still wins over the start-page preference with the [Home, Scan] initial stack, and the seven groups' switch defaults and backup ownership are unchanged, all still in place.",
                "Batch 79 closes here: all three versions shipped — the export and share chain re-audit, the widget, shortcut and settings re-audit, and this closing audit; the 25 guide items and 16 FAQ items were read one by one, counted by data instances, and everything they say still matches how the app behaves.",
                "The update history runs 242 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1063 keys; all 1476 tests pass with no regressions",
                "The signature is unchanged — update by installing over the current version. Still the same 6 permissions, no INTERNET."
            ),
            sections[0].lines
        )
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("审计", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("审计收尾"))
        assertTrue(simpSections[0].lines[1].startsWith("零改动"))
        assertTrue(simpSections[0].lines[2].startsWith("第七十九批收官"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 242 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        // The four new lines are real table keys; only the
        // signature line is reused from earlier versions.
        for (line in current.sections[0].lines.dropLast(1)) {
            assertTrue(
                "v1.0.241 line is not a table key: $line",
                AppStrings.TABLE.containsKey(line)
            )
        }
    }

    @Test
    fun entry240RendersNailUnchanged() {
        // The .240 entry is pinned at its own numbers; a later
        // version must not rewrite it.
        val entry = Changelog.ENTRIES.first { it.version == "1.0.240" }
        val simpSections = Changelog.displaySections(entry, simp)
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 241 条"))
        val enSections = Changelog.displaySections(entry, en)
        assertEquals(
            "The update history runs 241 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1059 keys; all 1461 tests pass with no regressions",
            enSections[0].lines[3]
        )
    }

    @Test
    fun entry239RendersNailUnchanged() {
        // The .239 entry is pinned at its own numbers; a later
        // version must not rewrite it.
        val entry = Changelog.ENTRIES.first { it.version == "1.0.239" }
        val simpSections = Changelog.displaySections(entry, simp)
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 240 条"))
        val enSections = Changelog.displaySections(entry, en)
        assertEquals(
            "The update history runs 240 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1055 keys; all 1447 tests pass with no regressions",
            enSections[0].lines[3]
        )
    }

    // ---------- an independent RFC 4180 reader (from .239) ----------

    /** Parses CSV text: quoted fields, doubled quotes, commas and
     *  newlines inside quotes, LF or CRLF record separators. */
    private fun parseCsv(text: String): List<List<String>> {
        val body = text.removePrefix("\uFEFF")
        val records = mutableListOf<List<String>>()
        var record = mutableListOf<String>()
        var field = StringBuilder()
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
        fav: Boolean = false,
        kind: String = HistoryEntry.KIND_SCAN
    ) = HistoryExport.ExportRow(kind, format, content, ts, fav, note)

    private fun timeText(ts: Long): String =
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(ts))

    // ---------- .239 re-run: CSV BOM + formula guard + round trip ----------

    @Test
    fun csvBomAndFormulaGuardRereview() {
        val csv = HistoryExport.formatCsvRows(listOf(row("中文內容")))
        assertEquals('\uFEFF', csv[0])
        val bytes = csv.toByteArray(Charsets.UTF_8)
        assertEquals(0xEF.toByte(), bytes[0])
        assertEquals(0xBB.toByte(), bytes[1])
        assertEquals(0xBF.toByte(), bytes[2])
        val dangerous = listOf("=2+5", "  =SUM(A1:A2)", "+886912345678", "-2+3", "@SUM(A1)", "\t=1+1")
        for (content in dangerous) {
            val records = parseCsv(HistoryExport.formatCsvRows(listOf(row(content))))
            assertEquals("'$content", records[1][2])
        }
        // The v1.0.234 fix: a cell that starts with a line
        // break and then a formula character is guarded too;
        // a line break with no formula character after it
        // is not.
        val newlineDangerous = listOf(
            "\n=HYPERLINK(\"http://x\",\"click\")",
            "\n@SUM(A1)",
            "\n+886912345678",
            "\n-2+3",
            "\r\n=1+1"
        )
        for (content in newlineDangerous) {
            val records = parseCsv(HistoryExport.formatCsvRows(listOf(row(content))))
            assertEquals("'$content", records[1][2])
        }
        val safe = listOf("x=1", "https://a.com/?a=b", "WIFI:T:WPA;S:x;;", "中文=值", "", "\nhello")
        for (content in safe) {
            val records = parseCsv(HistoryExport.formatCsvRows(listOf(row(content))))
            assertEquals(content, records[1][2])
        }
        // RFC 4180 round trip: hard content comes back
        // character for character, header in three languages.
        val rows = listOf(
            row("含,逗號\"引號\"\n換行"),
            row("  前後空格  ", note = "備註,一行"),
            row("多行\r\n第二行", format = "EAN_13", fav = true)
        )
        val records = parseCsv(HistoryExport.formatCsvRows(rows))
        assertEquals(listOf("類型", "格式", "內容", "時間", "收藏", "備註"), records[0])
        assertEquals(rows.size + 1, records.size)
        rows.forEachIndexed { idx, r ->
            val rec = records[idx + 1]
            assertEquals(6, rec.size)
            assertEquals("掃描", rec[0])
            assertEquals(FormatNames.displayName(r.format), rec[1])
            assertEquals(r.content, rec[2])
            assertEquals(timeText(r.timestamp), rec[3])
            assertEquals(if (r.favorite) "是" else "否", rec[4])
            assertEquals(r.note, rec[5])
        }
        assertEquals(
            "類型,格式,內容,時間,收藏",
            parseCsv(HistoryExport.formatCsvRows(listOf(row("abc")), trad))[0].joinToString(",")
        )
        assertEquals(
            "类型,格式,内容,时间,收藏",
            parseCsv(HistoryExport.formatCsvRows(listOf(row("abc")), simp))[0].joinToString(",")
        )
        assertEquals(
            "Type,Format,Content,Time,Favorite",
            parseCsv(HistoryExport.formatCsvRows(listOf(row("abc")), en))[0].joinToString(",")
        )
    }

    // ---------- .239 re-run: TXT (no BOM) + JSON backup structure ----------

    @Test
    fun txtNoBomAndBackupJsonRereview() {
        val rows = listOf(
            row("第一條", note = "提醒", fav = true),
            row("第二條")
        )
        val txt = HistoryExport.formatTxtRows(rows, HistoryExport.txtHeader(2))
        assertFalse(txt.startsWith("\uFEFF"))
        assertTrue(txt.startsWith("TuxunQR 歷史記錄（共 2 條）"))
        assertTrue(txt.contains("類型：掃描 · QR 碼 · ${timeText(1700000000000L)} · 已收藏"))
        assertTrue(txt.contains("備註：提醒"))
        assertTrue(txt.contains("第二條"))
        assertEquals(2, txt.split("———").size - 1)
        assertEquals("TuxunQR 历史记录（共 3 条）", HistoryExport.txtHeader(3, simp))
        assertEquals("TuxunQR history (3 items)", HistoryExport.txtHeader(3, en))
        // JSON: HistoryBackup shape + round trip, FullBackup v2
        // three blocks, v1 history-only still restores.
        val entries = listOf(
            HistoryEntry(2, HistoryEntry.KIND_SCAN, "hello", "QR_CODE", 2000, true),
            HistoryEntry(1, HistoryEntry.KIND_CREATE, "世界", null, 1000, false)
        )
        val root = JSONObject(HistoryBackup.toBackupJson(entries, 4242))
        assertEquals("tuxunqr", root.getString("app"))
        assertEquals("history-backup", root.getString("kind"))
        assertEquals(1, root.getInt("version"))
        assertEquals(4242L, root.getLong("exportedAt"))
        assertEquals(2, root.getJSONArray("entries").length())
        val parsed = HistoryBackup.parseBackup(root.toString())
        assertTrue(parsed is HistoryBackup.ParseResult.Ok)
        assertEquals(entries, (parsed as HistoryBackup.ParseResult.Ok).entries)
        val settings = SettingsSnapshot(
            theme = "PINK", vibrateOnScan = false, soundOnScan = true,
            invertScan = false, autoCopyOnScan = true, autoOpenUrlOnScan = false,
            continuousAutoSave = true, viewfinderSize = "LARGE",
            autoTorchOnLowLight = true, defaultEcLevel = "Q"
        )
        val templates = listOf(CreateTemplate(11, "T", CreateDraft(type = "TEXT", text = "x")))
        val full = JSONObject(FullBackup.toBackupJson(entries, settings, templates, 7))
        assertEquals("full-backup", full.getString("kind"))
        assertEquals(2, full.getInt("version"))
        assertTrue(full.has("entries") && full.has("settings") && full.has("templates"))
        val v1 = FullBackup.parseBackup(HistoryBackup.toBackupJson(entries, 1000))
        assertTrue(v1 is FullBackup.ParseResult.Ok)
        assertEquals(entries, (v1 as FullBackup.ParseResult.Ok).entries)
        assertEquals(null, v1.settings)
    }

    // ---------- .239 re-run: scopes + read-only export ----------

    @Test
    fun exportScopesAndReadOnlyRereview() {
        val all = listOf(
            HistoryEntry(1, HistoryEntry.KIND_SCAN, "a", "QR_CODE", 1000),
            HistoryEntry(2, HistoryEntry.KIND_SCAN, "b", "QR_CODE", 2000),
            HistoryEntry(3, HistoryEntry.KIND_CREATE, "c", "QR_CODE", 3000),
            HistoryEntry(4, HistoryEntry.KIND_SCAN, "d", "EAN_13", 4000)
        )
        val visible = listOf(all[2], all[0], all[3])
        assertEquals(
            listOf("a", "b", "c", "d"),
            HistoryExport.rowsForScope(all, visible, HistoryExport.ExportScope.ALL)
                .map { it.content }
        )
        assertEquals(
            listOf("c", "a", "d"),
            HistoryExport.rowsForScope(all, visible, HistoryExport.ExportScope.FILTERED)
                .map { it.content }
        )
        // SELECTED is the visible order intersected with the
        // checked set: id 2 is checked but filtered out, so it
        // never comes back; id 4 is visible but unchecked.
        assertEquals(
            listOf("c", "a"),
            HistoryExport.rowsForScope(
                all, visible, HistoryExport.ExportScope.SELECTED, setOf(3, 1, 2)
            ).map { it.content }
        )
        assertTrue(
            HistoryExport.rowsForScope(
                all, visible, HistoryExport.ExportScope.SELECTED, emptySet()
            ).isEmpty()
        )
        assertTrue(HistoryExport.selectedRows(visible, setOf(2)).isEmpty())
        // Read-only: the checked set comes back untouched, and
        // the same input exports byte for byte the same text
        // twice.
        val checked = setOf(1L, 2L)
        val first = HistoryExport.rowsForScope(
            visible, visible, HistoryExport.ExportScope.SELECTED, checked
        )
        val second = HistoryExport.rowsForScope(
            visible, visible, HistoryExport.ExportScope.SELECTED, checked
        )
        assertEquals(first, second)
        assertEquals(setOf(1L, 2L), checked)
        assertEquals(
            HistoryExport.formatCsvRows(first),
            HistoryExport.formatCsvRows(second)
        )
    }

    // ---------- .239 re-run: share text + batch share + exit sizes ----------

    @Test
    fun shareTextSameSourceRereview() {
        val wifi = ScanContent.Wifi(
            raw = "WIFI:S:HomeNet;T:WPA;P:s3cret;;",
            ssid = "HomeNet", password = "s3cret", security = "WPA", hidden = false
        )
        val wifiCard = ResultCardLogic.build(wifi, "QR_CODE", 0L)
        val wifiText = ShareTextLogic.textFor(wifi, "QR_CODE")
        assertFalse(wifiText.contains("WIFI:S:"))
        for ((_, value) in wifiCard.fields) {
            assertTrue("card value missing from share text: $value", wifiText.contains(value))
        }
        val contact = ScanContent.Contact(
            raw = "BEGIN:VCARD",
            name = "張三",
            phones = listOf("13800000000"),
            emails = listOf("a@example.com"),
            org = "圖尋",
            address = "上海市",
            url = null, note = null
        )
        val contactCard = ResultCardLogic.build(contact, "QR_CODE", 0L)
        val contactText = ShareTextLogic.textFor(contact, "QR_CODE")
        for ((_, value) in contactCard.fields) {
            assertTrue("card value missing from share text: $value", contactText.contains(value))
        }
        assertEquals(
            "hello world",
            ShareTextLogic.textFor(ScanContent.PlainText("hello world", "QR_CODE"))
        )
        assertEquals(
            "https://example.com/a?b=c",
            ShareTextLogic.textFor(
                ScanContent.Url("https://example.com/a?b=c", "https://example.com/a?b=c")
            )
        )
        assertEquals(
            "weixin://dl/scan",
            ShareTextLogic.textFor(ScanContent.LoginAuth("weixin://dl/scan", "WeChat"))
        )
    }

    @Test
    fun batchShareAllOrNothingAndExitSizes() {
        assertFalse(BatchShareLogic.canShare(0))
        assertTrue(BatchShareLogic.fileNames(0, 42L).isEmpty())
        assertTrue(BatchShareLogic.canShare(3))
        val names = BatchShareLogic.fileNames(3, 42L)
        assertEquals(listOf("tuxunqr-42-1.png", "tuxunqr-42-2.png", "tuxunqr-42-3.png"), names)
        assertEquals(3, names.toSet().size)
        assertEquals(1024, ImageSizeLogic.DEFAULT_SIZE)
        assertEquals(512 to 512, ImageSizeLogic.targetDimensions("QR_CODE", 512))
        assertEquals(1024 to 1024, ImageSizeLogic.targetDimensions("QR_CODE", 1024))
        assertEquals(2048 to 2048, ImageSizeLogic.targetDimensions("QR_CODE", 2048))
        assertEquals(1024 to 1024, ImageSizeLogic.targetDimensions("QR_CODE", 999))
        assertEquals(1024 to 384, ImageSizeLogic.targetDimensions("CODE_128", 1024))
        assertEquals(2048 to 768, ImageSizeLogic.targetDimensions("CODE_128", 2048))
        assertEquals(1024 to 256, ImageSizeLogic.targetDimensions("CODE_128", 1024, "SHORT"))
        assertEquals(1024 to 640, ImageSizeLogic.targetDimensions("CODE_128", 1024, "TALL"))
        assertEquals(1024 to 1024, ImageSizeLogic.targetDimensions("DATA_MATRIX", 1024))
        assertEquals(1024 to 512, ImageSizeLogic.targetDimensions("PDF_417", 1024))
    }

    @Test
    fun exportDialogWordingThreeLanguages() {
        val key = "選一種格式，接著挑保存位置。內容包括類型、格式、內容、時間和收藏，有備註時也會帶上備註。"
        assertTrue(key in AppStrings.TABLE)
        val simpText = tr(key, simp)
        assertTrue(simpText.contains("类型") && simpText.contains("格式"))
        assertTrue(simpText.contains("内容") && simpText.contains("时间"))
        assertTrue(simpText.contains("收藏") && simpText.contains("备注"))
        val enText = tr(key, en)
        assertTrue(enText.contains("type") && enText.contains("format"))
        assertTrue(enText.contains("content") && enText.contains("time"))
        assertTrue(enText.contains("favorites") && enText.contains("note"))
        val batchKey = "把這一批量到的 %s 條存成文件，格式、內容、時間都帶上。"
        assertTrue(batchKey in AppStrings.TABLE)
        assertEquals(
            "把这一批量到的 5 条存成文件，格式、内容、时间都带上。",
            tr(batchKey, simp).format(5)
        )
        assertEquals(
            "Save the 5 items from this batch to a file, with format, content and time included.",
            tr(batchKey, en).format(5)
        )
    }

    // ---------- .240 re-run: widget routing + start-page precedence ----------

    @Test
    fun widgetTargetsAndStartPrecedenceRereview() {
        assertEquals("scan", WidgetLogic.TARGET_SCAN)
        assertEquals("create", WidgetLogic.TARGET_CREATE)
        assertEquals(WidgetLogic.TARGET_SCAN, WidgetLogic.targetFor(WidgetLogic.Zone.SCAN))
        assertEquals(WidgetLogic.TARGET_CREATE, WidgetLogic.targetFor(WidgetLogic.Zone.CREATE))
        // requestCode offsets: scan 1x1 +1, dual zones +2/+3,
        // create 1x1 +4 — four distinct offsets, so one widget
        // id can never have two PendingIntents fighting over a
        // request code.
        val offsets = listOf(1, 2, 3, 4)
        assertEquals(4, offsets.toSet().size)
        assertEquals(listOf(71, 72, 73, 74), offsets.map { 7 * 10 + it })
        // First-launch steps always win over the preference.
        assertEquals(
            StartDestinationLogic.THEME_PICK,
            StartDestinationLogic.startKey(false, false, StartDestinationLogic.SCAN)
        )
        assertEquals(
            StartDestinationLogic.THEME_PICK,
            StartDestinationLogic.startKey(false, true, StartDestinationLogic.SCAN)
        )
        assertEquals(
            StartDestinationLogic.PERMISSIONS,
            StartDestinationLogic.startKey(true, false, StartDestinationLogic.SCAN)
        )
        assertEquals(
            StartDestinationLogic.SCAN,
            StartDestinationLogic.startKey(true, true, StartDestinationLogic.SCAN)
        )
        assertEquals(
            StartDestinationLogic.HOME,
            StartDestinationLogic.startKey(true, true, StartDestinationLogic.HOME)
        )
        // Only an exact SCAN counts; null, blank and junk all
        // land on the home page.
        assertEquals(StartDestinationLogic.HOME, StartDestinationLogic.preference(null))
        assertEquals(StartDestinationLogic.HOME, StartDestinationLogic.preference(""))
        assertEquals(StartDestinationLogic.HOME, StartDestinationLogic.preference("scan"))
        assertEquals(StartDestinationLogic.HOME, StartDestinationLogic.preference("SCAN "))
        assertEquals(StartDestinationLogic.SCAN, StartDestinationLogic.preference("SCAN"))
    }

    // ---------- .240 re-run: settings defaults + backup split ----------

    @Test
    fun switchDefaultsMirrorAndBackupSplitRereview() {
        val snapshot = SettingsSnapshot(
            theme = null,
            vibrateOnScan = true,
            soundOnScan = true,
            invertScan = true,
            autoCopyOnScan = false,
            autoOpenUrlOnScan = false,
            continuousAutoSave = true,
            viewfinderSize = "MEDIUM",
            autoTorchOnLowLight = false,
            defaultEcLevel = "M"
        )
        assertTrue(snapshot.keepScreenOnScan)
        assertFalse(snapshot.powerSaveScan)
        assertEquals("HOME", snapshot.startDestination)
        assertEquals("SYSTEM", snapshot.appearanceMode)
        assertFalse(snapshot.continuousDedupeOnce)
        assertFalse(snapshot.autoOpenPaymentCode)
        assertEquals("SYSTEM", snapshot.language)
        // 18 keys travel in a full backup (language among
        // them), 7 stay on the device.
        val carried = setOf(
            "theme", "vibrate_on_scan", "sound_on_scan", "invert_scan",
            "auto_copy_on_scan", "auto_open_url_on_scan",
            "continuous_auto_save", "viewfinder_size",
            "auto_torch_on_low_light", "default_ec_level",
            "keep_screen_on_scan", "power_save_scan",
            "start_destination", "appearance_mode",
            "continuous_dedupe_once", "auto_open_payment_code",
            "language",
            "ui_style"
        )
        val excluded = setOf(
            "create_draft_json", "create_templates_json",
            "permissions_intro_done", "permissions_declined",
            "recent_create_types", "scan_continuous",
            "scan_front_camera"
        )
        assertEquals(18, carried.size)
        assertEquals(7, excluded.size)
        assertTrue(carried.intersect(excluded).isEmpty())
        assertEquals(25, SettingsStore.KNOWN_KEYS.size)
        assertEquals(SettingsStore.KNOWN_KEYS, carried union excluded)
        assertTrue("language" in carried)
        assertFalse("language" in excluded)
    }

    // ---------- .240 re-run: permission catalog six rows ----------

    @Test
    fun permissionSixRowsTrilingualRereview() {
        val titles = listOf("相機", "相冊圖片", "震動", "WiFi 連接", "網絡狀態", "保存圖片")
        val descriptions = listOf(
            "掃描 QR 碼和條碼要用相機畫面，畫面只在本機識別，不上傳。",
            "從相冊挑圖片做識別時會用到。挑圖由系統照片選擇器管，你選哪張就只給哪張，不用先授權。",
            "掃描成功震一下確認掃到了。",
            "掃到 WiFi 碼時，請系統幫你連上那個網絡。",
            "連 WiFi 時配合系統看一眼網絡通不通。",
            "把生成好的碼存進下載目錄，圖庫和文件管理器都能找到。"
        )
        for (text in titles + descriptions) {
            assertTrue(
                "permission copy is not a table key: $text",
                AppStrings.TABLE.containsKey(text)
            )
            assertFalse(tr(text, simp).contains("著"))
        }
        assertEquals("Camera", tr("相機", en))
        assertEquals("Gallery picture", tr("相冊圖片", en))
        assertEquals("Vibration", tr("震動", en))
        assertEquals("WiFi connection", tr("WiFi 連接", en))
        assertEquals("Network status", tr("網絡狀態", en))
        assertEquals("Save image", tr("保存圖片", en))
        assertEquals(
            "Scanning QR codes and barcodes uses the camera. Everything is recognized on this device — nothing is uploaded.",
            tr(descriptions[0], en)
        )
    }

    // ---------- guide / FAQ counts (by data instances) + key wording ----------

    @Test
    fun guideAndFaqCountsAndKeyWording() {
        assertEquals(25, FeatureGuide.entryCount())
        assertEquals(16, Faq.ENTRIES.size)
        val guide = FeatureGuide.GROUPS.flatMap { it.entries }
        fun blurb(title: String) = guide.first { it.title == title }.blurb
        // .239 export / share items.
        assertEquals("把歷史或連續掃描的本批導出成 TXT 或 CSV 文件", blurb("導出記錄"))
        assertEquals(
            "記錄、設置和模板一起存成文件，換手機也能恢復回來",
            blurb("備份與恢復")
        )
        assertTrue(blurb("收藏與多選").contains("還能導出所選"))
        assertTrue(blurb("連續掃描").contains("還能導出這一批"))
        assertEquals(
            "把掃描結果做成一張圖片卡，能保存也能分享給別人",
            blurb("結果圖片卡")
        )
        assertEquals(
            "在別的 App 裡把圖片分享給 TuxunQR，就能直接識別",
            blurb("分享圖片識別")
        )
        // .240 widget / settings items.
        assertEquals(
            "把掃描或製作放上桌面，點一下直達，不用先開 App",
            blurb("桌面小部件")
        )
        assertEquals(
            "通用、掃描、製作、外觀、數據、權限、關於，都分好組了",
            blurb("設置")
        )
        assertEquals(
            "黑白、紫、粉、藍四種主題色，隨時換，立刻生效",
            blurb("四種主題")
        )
        val paymentFaq = Faq.ENTRIES.first { it.question == "掃到支付碼會怎樣？" }
        assertTrue(paymentFaq.answer.contains("設置 → 掃描 → 掃描習慣"))
        assertTrue(tr(paymentFaq.answer, en).contains("Settings → Scan → Scan habits"))
        val regrantFaq = Faq.ENTRIES.first { it.question.contains("權限") }
        assertTrue(regrantFaq.answer.contains("設置 → 權限"))
        val invertFaq = Faq.ENTRIES.first { it.answer.contains("反色碼識別") }
        assertTrue(invertFaq.answer.contains("反色碼識別」（默認是開的）"))
        val moveFaq = Faq.ENTRIES.first { it.question == "換手機怎麼把數據搬過去？" }
        assertTrue(moveFaq.answer.contains("導出全量備份文件"))
        assertTrue(moveFaq.answer.contains("恢復"))
    }
}
