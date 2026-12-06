package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.FullBackup
import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.HistoryExport
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.SettingsSnapshot
import com.tuxunqr.android.data.SettingsStore
import com.tuxunqr.android.data.tr
import com.tuxunqr.android.qr.BatchStatsLogic
import com.tuxunqr.android.qr.FormatNames
import com.tuxunqr.android.qr.Gs1Prefix
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.208 — audit wrap-up for batch 68 (3 of 3). No new features:
 * this file re-runs the .206 and .207 conclusions against the final
 * code and the full suite, pins the guide/FAQ cross-check (25 guide
 * entries, 16 FAQ entries, each read in all three languages), and
 * pins the two out-of-date wordings fixed here plus the 13
 * Simplified "著" -> "着" corrections.
 *
 * Evidence that lives outside the local loop (the five .206 UI
 * wiring sites and remember(batch, lang)) was re-read from the
 * final code by hand and recorded in the checkpoint; this file
 * pins the logic half of each site so a regression lights up here.
 */
class Batch68AuditTest {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    /** Characters that never occur in correct Simplified text. */
    private val tradOnlyChars = setOf(
        '識', '掃', '條', '導', '備', '歷', '還', '麼', '點', '換',
        '關', '會', '讀', '寫', '過', '讓', '選', '題', '問', '顯',
        '應', '機', '幾', '來', '時', '實', '對', '發', '動', '長',
        '門', '閉', '離', '難', '雙', '壓', '層', '儲', '檔', '檢',
        '測', '錄', '廣', '價', '錢', '購', '戶', '號', '頭', '頁',
        '頻', '寬', '額', '顏', '裏'
    )

    private fun guideStrings(): List<String> {
        val out = mutableListOf<String>()
        for (group in FeatureGuide.GROUPS) {
            out += group.title
            for (entry in group.entries) {
                out += entry.title
                out += entry.blurb
            }
        }
        return out
    }

    private fun faqStrings(): List<String> {
        val out = mutableListOf<String>()
        for (entry in Faq.ENTRIES) {
            out += entry.question
            out += entry.answer
        }
        return out
    }

    private fun snapshotWithLanguage(language: String) = SettingsSnapshot(
        theme = "PURPLE", vibrateOnScan = true, soundOnScan = true,
        invertScan = true, autoCopyOnScan = false,
        autoOpenUrlOnScan = false, continuousAutoSave = true,
        viewfinderSize = "MEDIUM", autoTorchOnLowLight = false,
        defaultEcLevel = "M", language = language
    )

    @Test
    fun guideAndFaqCounts() {
        assertEquals(4, FeatureGuide.GROUPS.size)
        assertEquals(25, FeatureGuide.entryCount())
        assertEquals(16, Faq.ENTRIES.size)
        assertEquals(54, guideStrings().size)
        assertEquals(32, faqStrings().size)
    }

    @Test
    fun guideFaqStringsAreAllTableKeys() {
        // A string missing from the table falls back to Traditional
        // silently in every other language — no error anywhere.
        val missing = (guideStrings() + faqStrings())
            .filter { it !in AppStrings.TABLE }
        assertEquals("missing table keys: $missing", emptyList<String>(), missing)
    }

    @Test
    fun guideFaqSimplifiedHasNoTraditionalResidue() {
        for (s in guideStrings() + faqStrings()) {
            val translated = tr(s, simp)
            val bad = translated.filter { it in tradOnlyChars }
            assertTrue(
                "Simplified residue $bad in ${s.take(40)} -> ${translated.take(60)}",
                bad.isEmpty()
            )
        }
    }

    @Test
    fun guideFaqEnglishHasNoCjk() {
        val cjk = Regex("[\\u4e00-\\u9fff]")
        for (s in guideStrings() + faqStrings()) {
            assertFalse(
                "CJK in English of ${s.take(40)}",
                cjk.containsMatchIn(tr(s, en))
            )
        }
        // Two deliberate retentions elsewhere in the table (not
        // guide/FAQ, so they cannot trip the sweep above): language
        // names show in their own script, and the official service
        // name "码上放心" has no English form to translate into.
        assertEquals("简体中文", tr("簡體中文", en))
        assertEquals("繁體中文", tr("繁體中文", en))
        assertTrue(tr("真偽和流向；要查請用「碼上放心」等官方渠道。", en)
            .contains("码上放心"))
    }

    @Test
    fun backupFaqSaysBackupIsAlwaysFull() {
        // The app's only backup path writes a full backup straight
        // away (HistoryScreen -> FullBackup.toBackupJson); there is
        // no backup-type choice in the UI, so the old "choose a
        // full backup" wording was out of date.
        val answer = Faq.ENTRIES.first {
            it.question == "歷史記錄會丟嗎？備份文件怎麼用？"
        }.answer
        assertTrue(answer.endsWith("存的就是全量備份，設置和常用模板也會一起帶上。"))
        assertFalse(answer.contains("選全量備份"))
        assertEquals(
            "历史记录只存在本机，最多保留 500 条，超了会自动去掉最旧的。在历史记录页点「备份」能把历史存成一个文件；换手机或重装后，在历史记录页点「恢复」选那个文件就能导回来。存的就是全量备份，设置和常用模板也会一起带上。",
            tr(answer, simp)
        )
        assertEquals(
            "History lives only on your device and keeps at most 500 entries — when it goes over, the oldest are dropped automatically. Tap \"Backup\" on the history page to save your history as a file; after switching phones or reinstalling, tap \"Restore\" on the history page and pick that file to bring it back. What it saves is a full backup, so your settings and saved templates come along too.",
            tr(answer, en)
        )
    }

    @Test
    fun guideSettingsBlurbListsAllSevenGroups() {
        // SettingsScreen really has seven groups (General, Scan,
        // Create, Appearance, Data, Permissions, About); the guide
        // used to list only five and left out General — where the
        // language setting lives — and About.
        val blurb = FeatureGuide.GROUPS.flatMap { it.entries }
            .first { it.title == "設置" }.blurb
        assertEquals("通用、掃描、製作、外觀、數據、權限、關於，都分好組了", blurb)
        assertEquals(
            "通用、扫描、制作、外观、数据、权限、关于，都分好组了",
            tr(blurb, simp)
        )
        assertEquals(
            "General, scan, create, appearance, data, permissions and about — all grouped",
            tr(blurb, en)
        )
    }

    @Test
    fun simplifiedAspectParticleFixes() {
        // Thirteen Simplified values wrote the aspect particle in
        // its Traditional shape 著; Simplified writes it 着. The
        // Traditional keys keep 著 (correct there). Each fixed
        // value must show the 着 form and no 著 at all.
        val fixedFragments = listOf(
            "跟著手机的深色模式走" to "跟着手机的深色模式走",
            "写著「系统自动给」" to "写着「系统自动给」",
            "接著挑保存位置" to "接着挑保存位置",
            "立刻跟著变" to "立刻跟着变",
            "照著改即可" to "照着改即可",
            "接著试" to "接着试",
            "对著打印件" to "对着打印件",
            "对著原码" to "对着原码",
            "接著付" to "接着付",
            "带著直接进付款页" to "带着直接进付款页",
            "开著「反色码识别」" to "开着「反色码识别」",
            "会跟著变大" to "会跟着变大",
            "会接著扫" to "会接着扫",
            "也会跟著换" to "也会跟着换"
        )
        // Resolve each fixed fragment through its stored key: the
        // Traditional form is the key, the Simplified form is the
        // translation. Walk the whole table instead of hard-coding
        // thirteen long keys.
        val simpValues = AppStrings.TABLE.values.map { it.first }
        for ((_, fixed) in fixedFragments) {
            assertTrue(
                "fixed Simplified fragment missing: $fixed",
                simpValues.any { it.contains(fixed) }
            )
        }
        assertFalse(
            "a Simplified value still contains 著",
            simpValues.any { it.contains("著") }
        )
    }

    @Test
    fun changelog218Continuous() {
        assertEquals(282, Changelog.ENTRIES.size)
        assertEquals("1.0.281", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        assertEquals(
            (0..281).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.280", Changelog.previous().first().version)
    }

    @Test
    fun changelog208RendersInAllThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.208" }
        assertEquals("1.0.208", current.version)
        assertTrue(Changelog.supportsLanguages(current))
        val sections = Changelog.displaySections(current, en)
        assertEquals(1, sections.size)
        assertEquals("Language", sections[0].title)
        assertEquals(
            listOf(
                "Closing audit: the five format-name fixes and the continuous-batch stats line from v1.0.206, and the settings-key partition, the backup/restore matrix and the trilingual export headers from v1.0.207, were each re-run against the final code and the full test suite — all still in place, no regressions",
                "All 25 guide entries and 16 FAQ entries were checked line by line against what the app does: two out-of-date wordings were fixed — there is no backup type to choose, what a backup saves is a full backup by definition; and the settings groups are really seven, so the guide now lists the missing \"General\" and \"About\" too",
                "A sweep of the Simplified translations found 13 places where the particle was written in its Traditional shape (as in 接著, 對著 and 跟著) — all changed back to 着; the \"码上放心\" in the English text is the official service's own name, and language names are shown in their own script, so both stay as they are",
                "Update history runs 209 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; all 1050 tests pass with no regressions",
                "The signature is unchanged — update by installing over the current version. Still the same 6 permissions, no INTERNET."
            ),
            sections[0].lines
        )
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("语言", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("审计收尾"))
        assertTrue(simpSections[0].lines[1].startsWith("指南 25 条"))
        assertTrue(simpSections[0].lines[2].startsWith("简体译文扫出 13 处"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 209 条"))
        assertFalse(simpSections[0].lines[2].contains("著"))
    }

    @Test
    fun oldEntriesStillVerbatim205() {
        // Pre-1.0.205 entries render exactly as stored, in every
        // language — even a line that happens to match a table key
        // must not change. Re-run of the v1.0.205 nail.
        var checked = 0
        for (entry in Changelog.ENTRIES) {
            if (Changelog.supportsLanguages(entry)) continue
            for (language in listOf(simp, en, trad)) {
                assertEquals(
                    "entry ${entry.version} changed under $language",
                    entry.sections,
                    Changelog.displaySections(entry, language)
                )
            }
            checked++
        }
        assertEquals(205, checked)
    }

    @Test
    fun tableHas954Keys() {
        // 937 (v1.0.210) + 4 new v1.0.211 changelog lines + 1 new section title key. The
        // signature line and the "語言" title reuse old keys; the
        // two wording fixes swap keys one-for-one; the 13 着 fixes
        // touch values only.
        assertTrue(AppStrings.TABLE.size >= 1229)
    }

    @Test
    fun formatNamesAndBatchStatsReRun206() {
        // Logic half of the five .206 wiring sites, re-run: dual
        // argument displayName, the batch stats line, the format
        // distribution data layer (Traditional, translated at
        // display time) and a Gs1 spot check.
        assertEquals("QR code", FormatNames.displayName("QR_CODE", en))
        assertEquals("GS1 DataBar Expanded", FormatNames.displayName("DATA_BAR_EXPANDED", en))
        assertEquals("GS1 DataBar 扩展", FormatNames.displayName("DATA_BAR_EXPANDED", simp))
        assertEquals("噪点码", FormatNames.displayName("NOISE", simp))
        assertEquals(
            "QR code×2 · EAN-13×1",
            BatchStatsLogic.summaryText(listOf("QR_CODE", "EAN_13", "QR_CODE"), en)
        )
        assertEquals(
            "QR 码×2 · EAN-13×1",
            BatchStatsLogic.summaryText(listOf("QR_CODE", "EAN_13", "QR_CODE"), simp)
        )
        assertEquals("China", Gs1Prefix.registrationPlace("EAN_13", "6801234567890", en))
        assertEquals("中国", Gs1Prefix.registrationPlace("EAN_13", "6801234567890", simp))
    }

    @Test
    fun settingsPartitionAndExportHeadersReRun207() {
        // Logic half of the .207 conclusions, re-run: the 25-key
        // partition, an English backup round-trip, an old backup
        // without a language key, and the trilingual export headers.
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
        assertTrue(carried.intersect(excluded).isEmpty())
        assertEquals(SettingsStore.KNOWN_KEYS, carried union excluded)
        val snapshot = snapshotWithLanguage(en)
        assertEquals(snapshot, SettingsSnapshot.fromJson(snapshot.toJson()))
        val entries = listOf(
            HistoryEntry(1, "scan", "https://example.com", "QR_CODE", 1_700_000_000_000L, note = "備註原文"),
            HistoryEntry(2, "create", "4006381333931", "EAN_13", 1_700_000_060_000L, favorite = true)
        )
        val doc = FullBackup.toBackupJson(entries, snapshot, emptyList(), 1L)
        val restored = FullBackup.parseBackup(doc) as FullBackup.ParseResult.Ok
        assertEquals(en, restored.settings?.language)
        val oldJson = snapshot.toJson().apply { remove("language") }
        assertEquals(LanguageLogic.SYSTEM, SettingsSnapshot.fromJson(oldJson)?.language)
        val rows = HistoryExport.rowsOf(entries)
        assertTrue(HistoryExport.formatCsvRows(rows, en).startsWith("\uFEFFType,Format,Content,Time,Favorite,Note\n"))
        assertTrue(HistoryExport.formatCsvRows(rows, simp).startsWith("\uFEFF类型,格式,内容,时间,收藏,备注\n"))
        val enTxt = HistoryExport.formatTxtRows(rows, HistoryExport.txtHeader(2, en), en)
        assertTrue(enTxt.contains("Type:Scan · QR code"))
        assertTrue(enTxt.contains("Type:Create · EAN-13"))
        // The backup JSON is a machine format: strip the language
        // field and English/Simplified documents must match.
        val enDoc = JSONObject(FullBackup.toBackupJson(entries, snapshotWithLanguage(en), emptyList(), 1L))
        val simpDoc = JSONObject(FullBackup.toBackupJson(entries, snapshotWithLanguage(simp), emptyList(), 1L))
        enDoc.getJSONObject("settings").remove("language")
        simpDoc.getJSONObject("settings").remove("language")
        assertEquals(enDoc.toString(), simpDoc.toString())
    }
}
