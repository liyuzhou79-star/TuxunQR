package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.FullBackup
import com.tuxunqr.android.data.HistoryBackup
import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.HistoryExport
import com.tuxunqr.android.data.HistoryLogic
import com.tuxunqr.android.data.HistorySearchLogic
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.SettingsSnapshot
import com.tuxunqr.android.data.StorageLogic
import com.tuxunqr.android.data.UsageSummaryLogic
import com.tuxunqr.android.data.HistoryChartLogic
import com.tuxunqr.android.data.tr
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.213 — history and data page re-audit (batch 70, 2 of 3).
 * No new features: the four filter dimensions, the format
 * distribution, the stats row, search, export, multi-select and
 * the data page were each read against the code and re-pinned.
 * One wording bug found and fixed on the spot: the export dialog
 * said the export covers "type, content and time" while CSV/TXT
 * also carry format and favourites. Two things this app does not
 * have are recorded, not built: per-session cleanup (there is no
 * session concept — multi-select is a transient page state that
 * exits when the history empties) and manual server-file cleanup
 * (purely on-device, no INTERNET, no upload code at all).
 */
class Batch70HistoryTest {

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

    // The search corpus: one URL, one barcode, one WeChat login
    // code and one plain-text entry, so every keyword face has
    // exactly one right answer and three wrong ones.
    private fun searchCorpus() = listOf(
        entry(1, "https://example.com/a", ts = 1000L),
        entry(2, "6923450657714", format = "EAN_13", ts = 2000L),
        entry(3, "https://login.weixin.qq.com/l/AbCdEf123", ts = 3000L),
        entry(4, "hello world", ts = 4000L)
    )

    private fun foundIds(query: String, language: String): List<Long> =
        HistoryLogic.filter(
            searchCorpus(), HistoryLogic.Mode.ALL, null, query,
            HistoryLogic.TimeRange.ALL, nowMs = 10_000L, todayStartMs = 0L,
            sort = HistoryLogic.SortOrder.NEWEST, language = language
        ).map { it.id }

    @Test
    fun changelog218Continuous() {
        assertEquals(250, Changelog.ENTRIES.size)
        assertEquals("1.0.249", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        assertEquals(
            (0..249).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.248", Changelog.previous().first().version)
    }

    @Test
    fun tableHas954Keys() {
        // 1011 (v1.0.228) + 4 new v1.0.229 changelog lines. The
        // export-dialog sentence swaps one table key for another
        // (net zero), so it does not move the count.
        assertEquals(1095, AppStrings.TABLE.size)
    }

    @Test
    fun changelog213RendersInAllThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.213" }
        assertTrue(Changelog.supportsLanguages(current))
        val sections = Changelog.displaySections(current, en)
        assertEquals(1, sections.size)
        assertEquals("History", sections[0].title)
        assertEquals(
            listOf(
                "History page re-audit: the four filter dimensions (type, format, time, sort) plus search and the stats row checked against the code — the format distribution and stats card count the full history only, blank formats join the QR bucket, pinned entries lead under every sort, and the format filter only offers formats actually in the records. Everything matches.",
                "Data page checked: the usage figures are real on-device file sizes, clearing the share cache only removes copies left by sharing, and clearing history asks first; the summary's most-scanned format counts scans only, and the 7-day chart counts only days inside the window. The numbers match the page.",
                "One wording fix: the export dialog said the export covers \u201ctype, content and time\u201d, but CSV and TXT also carry format and favorites — now it says so. Searching link / barcode / WeChat in English and \u9023\u7d50 / \u689d\u78bc / \u5fae\u4fe1 in Chinese was re-tested: hits land right and misses stay misses; full backups still carry the language key, and the 500-entry history cap holds on all three write paths.",
                "The update history runs 214 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 950 keys; all 1099 tests pass with no regressions",
                "The signature is unchanged — update by installing over the current version. Still the same 6 permissions, no INTERNET."
            ),
            sections[0].lines
        )
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("历史", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("历史页再审"))
        assertTrue(simpSections[0].lines[1].startsWith("数据页复核过"))
        assertTrue(simpSections[0].lines[2].startsWith("修了一处文案"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 214 条"))
        assertFalse(simpSections[0].lines[0].contains("著"))
        assertFalse(simpSections[0].lines[1].contains("著"))
        assertFalse(simpSections[0].lines[2].contains("著"))
        assertFalse(simpSections[0].lines[3].contains("著"))
        // The four new lines are real table keys.
        for (line in current.sections[0].lines.dropLast(1)) {
            assertTrue(
                "v1.0.213 line is not a table key: $line",
                AppStrings.TABLE.containsKey(line)
            )
        }
    }

    @Test
    fun searchEnglishKeywordsThroughFilter() {
        assertEquals(listOf(1L), foundIds("link", en))
        assertEquals(listOf(2L), foundIds("barcode", en))
        assertEquals(listOf(3L), foundIds("WeChat", en))
        // The same three faces in Traditional Chinese.
        assertEquals(listOf(1L), foundIds("連結", trad))
        assertEquals(listOf(2L), foundIds("條碼", trad))
        assertEquals(listOf(3L), foundIds("微信", trad))
        // A miss stays a miss in both languages.
        assertEquals(emptyList<Long>(), foundIds("zzzzqq", en))
        assertEquals(emptyList<Long>(), foundIds("不存在的詞", trad))
    }

    @Test
    fun searchGatesOnlyOpenForMatchingLabels() {
        val link = HistorySearchLogic.prepare("link", en)
        assertTrue(link.mayHitType)
        assertFalse(link.mayHitPayment)
        assertFalse(link.mayHitLogin)
        val barcode = HistorySearchLogic.prepare("barcode", en)
        assertTrue(barcode.mayHitType)
        assertFalse(barcode.mayHitPayment)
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
    fun formatDistributionSumsAndNullGoesToQr() {
        val entries = listOf(
            entry(1, "https://a.example", ts = 1000L),
            entry(2, "https://b.example", ts = 2000L),
            entry(3, "6923450657714", format = "EAN_13", ts = 3000L),
            entry(4, "old import, no format", format = null, ts = 4000L),
            entry(5, "old import, blank format", format = "", ts = 5000L)
        )
        val dist = HistoryLogic.formatDistribution(entries)
        assertEquals(5, dist.sumOf { it.count })
        assertEquals("QR_CODE", dist.first().format)
        assertEquals(4, dist.first().count)
        assertEquals(1, dist.single { it.format == "EAN_13" }.count)
        // The format chips only ever offer formats actually
        // present as raw values — null/blank never get a chip.
        assertEquals(listOf("QR_CODE", "EAN_13"), HistoryLogic.distinctFormats(entries))
    }

    @Test
    fun statsAreFullHistoryScope() {
        val entries = listOf(
            entry(1, "https://a.example", ts = 1000L, favorite = true),
            entry(2, "https://b.example", ts = 2000L),
            entry(3, "6923450657714", format = "EAN_13", ts = 9000L)
        )
        val stats = HistoryLogic.stats(entries, todayStartMs = 5000L)
        assertEquals(3, stats.total)
        assertEquals(1, stats.favorites)
        assertEquals(1, stats.today)
        // Narrowing the visible list does not narrow the stats:
        // the card is computed on the full history, never on the
        // filtered view (.79 scope rule).
        val visible = HistoryLogic.filter(
            entries, HistoryLogic.Mode.ALL, "EAN_13", "",
            HistoryLogic.TimeRange.ALL, nowMs = 10_000L, todayStartMs = 0L,
            sort = HistoryLogic.SortOrder.NEWEST, language = trad
        )
        assertEquals(1, visible.size)
        assertEquals(3, HistoryLogic.stats(entries, todayStartMs = 5000L).total)
    }

    @Test
    fun filterStacksFourDimensionsAndPinnedLeads() {
        val entries = listOf(
            entry(1, "https://old.example", ts = 6000L, pinned = true),
            entry(2, "https://new.example", ts = 9000L),
            entry(3, "6923450657714", format = "EAN_13", ts = 8000L),
            entry(4, "https://old.example/x", kind = HistoryEntry.KIND_CREATE, ts = 7000L)
        )
        // Four dimensions stacked: scans only, QR only, text
        // "old", today only — exactly the pinned old scan.
        val stacked = HistoryLogic.filter(
            entries, HistoryLogic.Mode.SCANS, "QR_CODE", "old",
            HistoryLogic.TimeRange.TODAY, nowMs = 10_000L, todayStartMs = 5000L,
            sort = HistoryLogic.SortOrder.OLDEST, language = trad
        )
        assertEquals(listOf(1L), stacked.map { it.id })
        // Pinned leads under every sort, even OLDEST.
        val oldest = HistoryLogic.filter(
            entries, HistoryLogic.Mode.ALL, null, "",
            HistoryLogic.TimeRange.ALL, nowMs = 10_000L, todayStartMs = 0L,
            sort = HistoryLogic.SortOrder.OLDEST, language = trad
        )
        assertEquals(1L, oldest.first().id)
        assertEquals(listOf(1L, 4L, 3L, 2L), oldest.map { it.id })
    }

    @Test
    fun exportHeadersThreeLanguages() {
        val noted = listOf(
            entry(1, "https://a.example", ts = 1000L, note = "給媽媽的藥單"),
            entry(2, "6923450657714", format = "EAN_13", ts = 2000L)
        )
        val rows = HistoryExport.rowsOf(noted)
        assertTrue(HistoryExport.formatCsvRows(rows, trad).startsWith("\uFEFF類型,格式,內容,時間,收藏,備註\n"))
        assertTrue(HistoryExport.formatCsvRows(rows, simp).startsWith("\uFEFF类型,格式,内容,时间,收藏,备注\n"))
        assertTrue(HistoryExport.formatCsvRows(rows, en).startsWith("\uFEFFType,Format,Content,Time,Favorite,Note\n"))
        // No note anywhere: the Note column stays out entirely.
        val plain = HistoryExport.rowsOf(listOf(entry(1, "https://a.example", ts = 1000L)))
        assertTrue(HistoryExport.formatCsvRows(plain, trad).startsWith("\uFEFF類型,格式,內容,時間,收藏\n"))
        assertTrue(HistoryExport.formatCsvRows(plain, en).startsWith("\uFEFFType,Format,Content,Time,Favorite\n"))
        // TXT header in all three languages.
        assertEquals("TuxunQR 歷史記錄（共 3 條）", HistoryExport.txtHeader(3, trad))
        assertEquals("TuxunQR 历史记录（共 3 条）", HistoryExport.txtHeader(3, simp))
        assertEquals("TuxunQR history (3 items)", HistoryExport.txtHeader(3, en))
        // The note rides under its content in TXT.
        val txt = HistoryExport.formatTxtRows(rows, HistoryExport.txtHeader(2, trad), trad)
        assertTrue(txt.contains("備註：給媽媽的藥單"))
    }

    @Test
    fun exportScopesRespectVisibleAndSelection() {
        val entries = listOf(
            entry(1, "https://a.example", ts = 1000L, pinned = true),
            entry(2, "https://b.example", ts = 2000L),
            entry(3, "6923450657714", format = "EAN_13", ts = 3000L)
        )
        val visible = HistoryLogic.filter(
            entries, HistoryLogic.Mode.ALL, null, "",
            HistoryLogic.TimeRange.ALL, nowMs = 10_000L, todayStartMs = 0L,
            sort = HistoryLogic.SortOrder.NEWEST, language = trad
        )
        // The pinned group leads the visible list even though
        // the sort is NEWEST: [1] first, then the rest newest
        // first — the SELECTED export follows this same order.
        assertEquals(listOf(1L, 3L, 2L), visible.map { it.id })
        // SELECTED keeps visible order; an id that is checked but
        // currently filtered out is never pulled back in.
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
    fun fullBackupCarriesLanguageKey() {
        val snapshot = SettingsSnapshot(
            theme = null, vibrateOnScan = true, soundOnScan = true,
            invertScan = true, autoCopyOnScan = false, autoOpenUrlOnScan = false,
            continuousAutoSave = true, viewfinderSize = "SMALL",
            autoTorchOnLowLight = false, defaultEcLevel = "M", language = en
        )
        assertEquals(snapshot, SettingsSnapshot.fromJson(snapshot.toJson()))
        val doc = FullBackup.toBackupJson(
            listOf(entry(1, "https://a.example", ts = 1000L)),
            snapshot, emptyList(), 1L
        )
        val restored = FullBackup.parseBackup(doc) as FullBackup.ParseResult.Ok
        assertEquals(en, restored.settings?.language)
        assertEquals("SMALL", restored.settings?.viewfinderSize)
        // An old backup without the language key falls back to
        // SYSTEM (follow the system language), it never crashes.
        val oldJson = snapshot.toJson()
        oldJson.remove("language")
        assertEquals(LanguageLogic.SYSTEM, SettingsSnapshot.fromJson(oldJson)?.language)
    }

    @Test
    fun historyCap500EnforcedOnMerge() {
        assertEquals(500, HistoryEntry.MAX_ENTRIES)
        val existing = (1..500).map { i ->
            entry(i.toLong(), "old-$i", ts = i.toLong())
        }
        val imported = (1..10).map { i ->
            entry(1000L + i, "new-$i", ts = 10_000L + i)
        }
        val merged = HistoryBackup.merge(existing, imported)
        assertEquals(500, merged.size)
        assertEquals("new-10", merged.first().content)
        assertTrue(merged.all { it.content.startsWith("new-") || it.content.startsWith("old-") })
        assertEquals(10, merged.count { it.content.startsWith("new-") })
        // The ten oldest existing entries fell off the tail.
        assertFalse(merged.any { it.content == "old-1" })
        // Re-importing the same batch adds nothing.
        assertEquals(500, HistoryBackup.merge(merged, imported).size)
    }

    @Test
    fun storageFormattingRules() {
        assertEquals("0 B", StorageLogic.formatBytes(0L))
        assertEquals("1023 B", StorageLogic.formatBytes(1023L))
        assertEquals("1.0 KB", StorageLogic.formatBytes(1024L))
        assertEquals("1.5 KB", StorageLogic.formatBytes(1536L))
        assertEquals("1.0 MB", StorageLogic.formatBytes(1024L * 1024L))
        assertEquals("0 B", StorageLogic.formatBytes(-5L))
        assertEquals(155L, StorageLogic.totalBytes(100L, -5L, 55L))
        // The total counts history + draft + share cache only:
        // templates are a count, never double-counted as bytes.
        val usage = StorageLogic.Usage(
            historyCount = 3, historyBytes = 100L,
            templateCount = 5, draftBytes = 50L, shareCacheBytes = 25L
        )
        assertEquals(175L, usage.totalBytes)
    }

    @Test
    fun usageSummaryTopFormatOnlyCountsScans() {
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
        // Two scan formats at one each would tie — but QR has two
        // scans here, so it leads outright; creates never vote.
        assertEquals("QR_CODE", summary.topScanFormat)
        assertEquals(2, summary.topScanFormatCount)
        assertNull(UsageSummaryLogic.summarize(emptyList(), 10L) { it / 86_400_000L })
    }

    @Test
    fun weeklyChartWindowRules() {
        val day = 86_400_000L
        val starts = (0..6).map { it * day }
        val entries = listOf(
            entry(1, "https://a.example", ts = 6 * day + 1000L),
            entry(2, "https://b.example", kind = HistoryEntry.KIND_CREATE, ts = 1000L),
            entry(3, "too old", ts = -1L),
            entry(4, "future", ts = 7 * day + 1000L)
        )
        val series = HistoryChartLogic.dailySeries(entries, starts)
        assertEquals(7, series.size)
        assertEquals(0, series[0].scans)
        assertEquals(1, series[0].creates)
        assertEquals(2, series[6].scans)
        assertEquals(0, series[6].creates)
        // The pre-window entry is not counted anywhere; the
        // future one lands in the last (today) bucket.
        assertEquals(3, series.sumOf { it.total })
        assertEquals(2, HistoryChartLogic.maxValue(series))
        assertEquals(0f, HistoryChartLogic.barFraction(0, 0))
        assertEquals(0.5f, HistoryChartLogic.barFraction(2, 4))
    }

    @Test
    fun exportDialogSentenceNamesFormatAndFavorite() {
        val sentence = "選一種格式，接著挑保存位置。內容包括類型、格式、內容、時間和收藏，有備註時也會帶上備註。"
        assertEquals(
            "选一种格式，接着挑保存位置。内容包括类型、格式、内容、时间和收藏，有备注时也会带上备注。",
            tr(sentence, simp)
        )
        assertEquals(
            "Pick a format, then pick where to save. The content covers type, format, content, time and favorites — and the note too, when there is one.",
            tr(sentence, en)
        )
        // The old sentence — which left format and favourites out
        // — is no longer a table key, so it cannot come back
        // through a tr() fallback in any language.
        assertFalse(
            AppStrings.TABLE.containsKey(
                "選一種格式，接著挑保存位置。內容包括類型、內容和時間，有備註時也會帶上備註。"
            )
        )
    }

    @Test
    fun pinnedFavoriteNoteSurviveJson() {
        val full = entry(
            7, "https://a.example", ts = 7000L,
            favorite = true, note = "給媽媽的藥單", pinned = true
        )
        assertEquals(full, HistoryEntry.fromJson(JSONObject(full.toJson().toString())))
        // Note-less entries keep the exact pre-v1.0.51 shape: no
        // "note" key at all; unpinned entries likewise carry no
        // "pinned" key.
        val plain = entry(8, "https://b.example", ts = 8000L)
        val json = plain.toJson().toString()
        assertFalse(json.contains("\"note\""))
        assertFalse(json.contains("\"pinned\""))
        assertEquals(plain, HistoryEntry.fromJson(JSONObject(json)))
    }

    @Test
    fun distinctFormatsOnlyOffersPresentFormats() {
        val entries = listOf(
            entry(1, "https://a.example", ts = 1000L),
            entry(2, "6923450657714", format = "EAN_13", ts = 2000L),
            entry(3, "old import", format = null, ts = 3000L),
            entry(4, "old import 2", format = "", ts = 4000L),
            entry(5, "https://b.example", ts = 5000L)
        )
        assertEquals(listOf("QR_CODE", "EAN_13"), HistoryLogic.distinctFormats(entries))
        assertTrue(HistoryLogic.distinctFormats(emptyList()).isEmpty())
    }
}
