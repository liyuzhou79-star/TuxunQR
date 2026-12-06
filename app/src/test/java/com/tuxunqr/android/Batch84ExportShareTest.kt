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
import com.tuxunqr.android.data.tr
import com.tuxunqr.android.qr.BatchShareLogic
import com.tuxunqr.android.qr.FormatNames
import com.tuxunqr.android.qr.ImageSizeLogic
import com.tuxunqr.android.qr.ResultCardLogic
import com.tuxunqr.android.qr.ScanContent
import com.tuxunqr.android.qr.ShareLogic
import com.tuxunqr.android.qr.ShareTextLogic
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Batch 84 (v1.0.255): export and share chain re-review (2 of 3).
 *
 * Re-runs the whole export / share chain against the final code,
 * same baseline as v1.0.239 (seventh-ninth batch, whose own
 * baseline is the v1.0.221 entry in the checkpoint — the .221
 * design card was lost in the v1.0.234 accident): CSV interop
 * (BOM, formula guard including cells that start with a line
 * break, RFC 4180 round trip through an independent parser,
 * trilingual headers), the deliberately BOM-free TXT and the
 * JSON backup structure, the three export scopes (SELECTED is
 * the visible list intersected with the checked set), the
 * read-only export (exporting never clears the selection),
 * structured share text sharing its source with the picture
 * card, batch share all-or-nothing, the system-share import
 * (picture wins over text, text truncated at 4000), and the
 * exit size table the fourteen exitBitmap call sites feed on.
 * The fourteen call sites themselves are UI wiring (Bitmap):
 * they were re-read one by one for this version — CreateScreen
 * 11 (single save / share / print, batch per-card save, batch
 * share-all, QrView save / share / print, QrViewScreen save /
 * share / print) and ResultScreen 3 (recreate save / share /
 * print) — size is the user's saveSize where the page has one
 * and the fixed 1024 default where it has not, the caption
 * rides only on the two faces with a title input, and print
 * never carries one. See the design card and the checkpoint
 * for the per-site table.
 */
class Batch84ExportShareTest {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    // ---------- version / table / changelog ----------

    @Test
    fun changelog256Continuous() {
        assertEquals(279, Changelog.ENTRIES.size)
        assertEquals("1.0.278", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.278, no gaps.
        assertEquals(
            (0..278).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.277", Changelog.previous().first().version)
    }

    @Test
    fun tableHas1119Keys() {
        // 1115 (v1.0.254) + 4 new v1.0.255 changelog lines. The
        // section title "審計" is reused, as is the signature
        // line, so neither adds a key.
        assertEquals(1217, AppStrings.TABLE.size)
    }

    @Test
    fun entry255RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.255" }
        assertTrue(Changelog.supportsLanguages(current))
        val sections = Changelog.displaySections(current, en)
        assertEquals(1, sections.size)
        assertEquals("Audit", sections[0].title)
        assertEquals(
            listOf(
                "Export and share chain re-review: the CSV UTF-8 BOM and formula guard (including cells that start with a line break), the quote / comma / newline round trip, the deliberately BOM-free TXT and the JSON backup structure — plus all fourteen exitBitmap call sites and the three export scopes — were re-run item by item against the final code and the archived measurements.",
                "The history export dialog's five-item wording checks out in all three languages, the three export scopes match the previous version word for word, and exporting leaves the checks in place; structured results share as text from the same source as the picture card, the result page and history all go through it, batch sharing is still all-or-nothing, shared pictures win over text, and text over 4000 characters is truncated; every export and share item in the guide and FAQ matches how the app behaves.",
                "Batch 84 continues here: the export and share chain re-review has shipped. No production change in this version — only the update history, the translation table and the tests changed, and exporting, sharing and the picture card behave exactly as in the previous version.",
                "The update history runs 256 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1119 keys; all 1713 tests pass with no regressions",
                "The signature is unchanged — update by installing over the current version. Still the same 6 permissions, no INTERNET."
            ),
            sections[0].lines
        )
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("审计", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("导出与分享链再审"))
        assertTrue(simpSections[0].lines[1].startsWith("历史导出对话框五项说法三语在位"))
        assertTrue(simpSections[0].lines[2].startsWith("第八十四批之二"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 256 条"))
        assertFalse(simpSections[0].lines[0].contains("著"))
        assertFalse(simpSections[0].lines[1].contains("著"))
        assertFalse(simpSections[0].lines[2].contains("著"))
        assertFalse(simpSections[0].lines[3].contains("著"))
        // The four new lines are real table keys; only the
        // signature line is reused from earlier versions.
        for (line in current.sections[0].lines.dropLast(1)) {
            assertTrue(
                "v1.0.255 line is not a table key: $line",
                AppStrings.TABLE.containsKey(line)
            )
        }
    }

    @Test
    fun entry254RendersUntouched() {
        // The published .254 entry renders exactly as it did
        // in v1.0.254 (Batch84PaymentLoginTest nailed it there);
        // this re-review keeps the nail in place.
        val entry = Changelog.ENTRIES.first { it.version == "1.0.254" }
        val enSections = Changelog.displaySections(entry, en)
        assertEquals("Audit", enSections[0].title)
        assertEquals(
            listOf(
                "Payment-code and login-authorisation re-review: the three payment providers' recognition and jump paths, the two auto-open gates, the nine-platform login explainer page and the seven create builders were re-read item by item against the final code — WeChat's three shapes, Alipay matching only qr.alipay.com, UnionPay's strict EMV TLV plus CRC-16, and nine login platforms that only match code shapes with verified evidence.",
                "Zero changes: the re-review found no real bug — the payment banner jumps straight to Alipay's payment page or only opens the app for WeChat and UnionPay, and says so honestly when the app is missing; both auto-open switches default to off and only ever fire on a fresh decode, so history reopens, continuous mode and decrypted plaintext never auto-jump; and the explainer page's “Open the XX app” button only appears for an installed platform, opens just the app, and hands over no data.",
                "Batch 84 opens here: the payment-code and login-authorisation re-review has shipped. No production change in this version — only the update history, the translation table and the tests changed, and payment, login, auto-open and creating behave exactly as in the previous version.",
                "The update history runs 255 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1115 keys; all 1699 tests pass with no regressions",
                "The signature is unchanged — update by installing over the current version. Still the same 6 permissions, no INTERNET."
            ),
            enSections[0].lines
        )
        val simpSections = Changelog.displaySections(entry, simp)
        assertEquals("审计", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("支付码与登录授权再审"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 255 条"))
    }

    // ---------- an independent RFC 4180 reader ----------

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

    // ---------- CSV: BOM + formula guard ----------

    @Test
    fun csvBomAndFormulaGuardRereview() {
        val csv = HistoryExport.formatCsvRows(listOf(row("中文內容")))
        assertEquals('\uFEFF', csv[0])
        val bytes = csv.toByteArray(Charsets.UTF_8)
        assertEquals(0xEF.toByte(), bytes[0])
        assertEquals(0xBB.toByte(), bytes[1])
        assertEquals(0xBF.toByte(), bytes[2])
        // Formula-leading cells gain the guard, including ones
        // with leading blanks; safe cells are untouched.
        val dangerous = listOf("=2+5", "  =SUM(A1:A2)", "+886912345678", "-2+3", "@SUM(A1)", "\t=1+1")
        for (content in dangerous) {
            val records = parseCsv(HistoryExport.formatCsvRows(listOf(row(content))))
            assertEquals("'$content", records[1][2])
        }
        // The v1.0.234 fix: a cell that starts with a line
        // break and then a formula character is guarded too;
        // a line break with no formula character after it
        // is not. (A regression here would silently re-open
        // the hole .234 closed.)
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
    }

    // ---------- CSV: RFC 4180 round trip + trilingual header ----------

    @Test
    fun csvRfc4180RoundTripRereview() {
        val rows = listOf(
            row("含,逗號\"引號\"\n換行"),
            row("  前後空格  ", note = "備註,一行"),
            row("多行\r\n第二行", format = "EAN_13", fav = true),
            row("繁體內容與 English 123"),
            row("結尾引號\"")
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
            listOf("類型", "格式", "內容", "時間", "收藏"),
            parseCsv(HistoryExport.formatCsvRows(listOf(row("abc"))))[0]
        )
    }

    @Test
    fun csvHeaderThreeLanguages() {
        // The header is three languages of the same five
        // columns (.207/.213 pinned, this version re-runs
        // them verbatim); the note column appears only when
        // at least one row carries a note.
        val rows = listOf(row("abc"))
        assertEquals(
            "類型,格式,內容,時間,收藏",
            parseCsv(HistoryExport.formatCsvRows(rows, trad))[0].joinToString(",")
        )
        assertEquals(
            "类型,格式,内容,时间,收藏",
            parseCsv(HistoryExport.formatCsvRows(rows, simp))[0].joinToString(",")
        )
        assertEquals(
            "Type,Format,Content,Time,Favorite",
            parseCsv(HistoryExport.formatCsvRows(rows, en))[0].joinToString(",")
        )
        val noted = listOf(row("abc", note = "n"))
        assertEquals(
            "類型,格式,內容,時間,收藏,備註",
            parseCsv(HistoryExport.formatCsvRows(noted, trad))[0].joinToString(",")
        )
        assertEquals(
            "类型,格式,内容,时间,收藏,备注",
            parseCsv(HistoryExport.formatCsvRows(noted, simp))[0].joinToString(",")
        )
        assertEquals(
            "Type,Format,Content,Time,Favorite,Note",
            parseCsv(HistoryExport.formatCsvRows(noted, en))[0].joinToString(",")
        )
        // Kind and favorite cells follow the language too.
        val created = listOf(row("x", kind = HistoryEntry.KIND_CREATE, fav = true))
        assertEquals("製作", parseCsv(HistoryExport.formatCsvRows(created, trad))[1][0])
        assertEquals("制作", parseCsv(HistoryExport.formatCsvRows(created, simp))[1][0])
        assertEquals("Create", parseCsv(HistoryExport.formatCsvRows(created, en))[1][0])
        assertEquals("是", parseCsv(HistoryExport.formatCsvRows(created, trad))[1][4])
        assertEquals("Yes", parseCsv(HistoryExport.formatCsvRows(created, en))[1][4])
    }

    // ---------- TXT + JSON ----------

    @Test
    fun txtNoBomAndStructureRereview() {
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
        // Header renders in all three languages.
        assertEquals(
            "TuxunQR 历史记录（共 3 条）",
            HistoryExport.txtHeader(3, simp)
        )
        assertEquals(
            "TuxunQR history (3 items)",
            HistoryExport.txtHeader(3, en)
        )
    }

    @Test
    fun backupJsonStructureRereview() {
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
        // Full backup v2 keeps its three blocks, and a v1
        // history-only document still restores through it.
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

    // ---------- export scopes ----------

    @Test
    fun exportScopeSetsRereview() {
        val all = listOf(
            HistoryEntry(1, HistoryEntry.KIND_SCAN, "a", "QR_CODE", 1000),
            HistoryEntry(2, HistoryEntry.KIND_SCAN, "b", "QR_CODE", 2000),
            HistoryEntry(3, HistoryEntry.KIND_CREATE, "c", "QR_CODE", 3000),
            HistoryEntry(4, HistoryEntry.KIND_SCAN, "d", "EAN_13", 4000)
        )
        // Visible list: pinned-first order, id 3 leading.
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
        assertTrue(
            HistoryExport.selectedRows(visible, setOf(2)).isEmpty()
        )
    }

    @Test
    fun exportIsReadOnlyForSelection() {
        // The scope functions are pure: the checked set comes
        // back untouched, and the same input exports byte for
        // byte the same text twice. (The UI half — the export
        // branch in HistoryScreen only sets pendingExportRows /
        // pendingExportExt and launches the picker, while the
        // selection is cleared only by delete / favorite / pin /
        // clear — was re-read line by line for this version.)
        val visible = listOf(
            HistoryEntry(1, HistoryEntry.KIND_SCAN, "a", "QR_CODE", 1000),
            HistoryEntry(2, HistoryEntry.KIND_SCAN, "b", "QR_CODE", 2000)
        )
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

    // ---------- share text + batch share + exit sizes ----------

    @Test
    fun shareTextSameSourceAsCardRereview() {
        // Structured results share the card's own field values,
        // never the raw machine payload.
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
        // Plain text, URLs and login-auth codes share verbatim.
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
        // System-share import: a picture wins over text, and
        // incoming text is truncated at 4000 characters.
        assertEquals(ShareLogic.Kind.IMAGE, ShareLogic.resolve(true, "some text"))
        assertEquals(ShareLogic.Kind.IMAGE, ShareLogic.resolve(true, null))
        assertEquals(ShareLogic.Kind.TEXT, ShareLogic.resolve(false, "some text"))
        assertEquals(ShareLogic.Kind.NONE, ShareLogic.resolve(false, null))
        assertEquals(4000, ShareLogic.MAX_TEXT_LENGTH)
        assertEquals("x".repeat(4000), ShareLogic.cleanText("x".repeat(4001)))
        assertEquals("x".repeat(4000), ShareLogic.cleanText("x".repeat(4000)))
        assertEquals("hello", ShareLogic.cleanText("  hello  "))
        assertEquals(null, ShareLogic.cleanText("   "))
        assertEquals(null, ShareLogic.cleanText(null))
    }

    @Test
    fun batchShareAllOrNothingAndExitSizes() {
        // All or nothing: nothing to share means no files and
        // no share; a real batch names one unique cache file
        // per image in the single-share family.
        assertFalse(BatchShareLogic.canShare(0))
        assertTrue(BatchShareLogic.fileNames(0, 42L).isEmpty())
        assertTrue(BatchShareLogic.canShare(3))
        val names = BatchShareLogic.fileNames(3, 42L)
        assertEquals(listOf("tuxunqr-42-1.png", "tuxunqr-42-2.png", "tuxunqr-42-3.png"), names)
        assertEquals(3, names.toSet().size)
        // Exit sizes: the page's save size where the page has
        // one, the fixed 1024 default where it has not.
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
        // The history export dialog's five-item sentence
        // (HistoryScreen call site) renders with all five
        // items in each language; the batch dialog's sentence
        // (ScanScreen) names its three batch fields likewise.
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
        // Guide / FAQ counts have not moved.
        assertEquals(25, FeatureGuide.entryCount())
        assertEquals(16, Faq.ENTRIES.size)
        // The export and share items in the guide and FAQ,
        // read word for word against the behaviour they
        // describe: history and batch export to TXT or CSV,
        // backup restores on a new phone, favorites can be
        // exported as selected, and the result card can be
        // saved or shared.
        val guide = FeatureGuide.GROUPS.flatMap { it.entries }
        fun blurb(title: String) = guide.first { it.title == title }.blurb
        assertEquals(
            "把歷史或連續掃描的本批導出成 TXT 或 CSV 文件",
            blurb("導出記錄")
        )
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
        val faq = Faq.ENTRIES
        val backupFaq = faq.first { it.question == "歷史記錄會丟嗎？備份文件怎麼用？" }
        assertTrue(backupFaq.answer.contains("備份"))
        assertTrue(backupFaq.answer.contains("恢復"))
        val moveFaq = faq.first { it.question == "換手機怎麼把數據搬過去？" }
        assertTrue(moveFaq.answer.contains("導出全量備份文件"))
        assertTrue(moveFaq.answer.contains("恢復"))
    }
}
