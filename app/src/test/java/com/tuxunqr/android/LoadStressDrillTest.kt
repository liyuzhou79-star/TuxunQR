package com.tuxunqr.android

import com.tuxunqr.android.data.CreateDraft
import com.tuxunqr.android.data.CreateTemplate
import com.tuxunqr.android.data.CreateTemplates
import com.tuxunqr.android.data.FullBackup
import com.tuxunqr.android.data.HistoryBackup
import com.tuxunqr.android.data.HistoryChartLogic
import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.HistoryExport
import com.tuxunqr.android.data.HistoryLogic
import com.tuxunqr.android.data.SettingsSnapshot
import com.tuxunqr.android.qr.BatchGenerateLogic
import com.tuxunqr.android.qr.BatchImportLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.47: full-load drill. Deterministic max-size data — history
 * at its 500 cap, templates at their 20 cap, a 50-line batch, the
 * largest full backup — run through every read/write/aggregate
 * path, asserting nothing is lost and every count is right.
 * Timings are printed (and recorded in the checkpoint from the
 * local run); correctness is asserted, timings are not gated.
 */
class LoadStressDrillTest {

    private val base = 1_700_000_000_000L
    private val dayMs = 24L * 60 * 60 * 1000

    private fun <T> timed(label: String, block: () -> T): T {
        val start = System.nanoTime()
        val result = block()
        val ms = (System.nanoTime() - start) / 1_000_000.0
        println("DRILL $label: %.1f ms".format(ms))
        return result
    }

    private fun contentFor(i: Int): String = when (i % 5) {
        0 -> "這是一段比較長的中文內容，用來模擬真實掃描結果。編號 $i"
        1 -> "https://example.com/item/$i"
        2 -> "a,\"b\",c-$i"
        3 -> "line1-$i\nline2-$i"
        else -> "item-$i"
    }

    /** 500 entries, newest first, spread over ~30 days. */
    private fun fullHistory(): List<HistoryEntry> {
        val formats = listOf("QR_CODE", "EAN_13", "CODE_128", null)
        return (1..HistoryEntry.MAX_ENTRIES).map { i ->
            HistoryEntry(
                id = i.toLong(),
                kind = if (i % 2 == 0) {
                    HistoryEntry.KIND_CREATE
                } else {
                    HistoryEntry.KIND_SCAN
                },
                content = contentFor(i),
                format = formats[i % 4],
                timestamp = base - (i - 1) * 5_200_000L,
                favorite = i % 7 == 0
            )
        }
    }

    private val settings = SettingsSnapshot(
        theme = "PINK",
        vibrateOnScan = false,
        soundOnScan = true,
        invertScan = false,
        autoCopyOnScan = true,
        autoOpenUrlOnScan = false,
        continuousAutoSave = true,
        viewfinderSize = "LARGE",
        autoTorchOnLowLight = true,
        defaultEcLevel = "Q",
        keepScreenOnScan = false,
        powerSaveScan = true
    )

    private fun fullTemplates(): List<CreateTemplate> =
        (1..CreateTemplates.MAX_TEMPLATES).map { i ->
            CreateTemplate(
                id = i.toLong(),
                name = "模板 $i",
                draft = CreateDraft(type = "TEXT", text = "模板內容 $i")
            )
        }

    // ---------- 1. History JSON at the 500 cap ----------

    @Test
    fun historyJsonRoundTripAtCapLosesNothing() {
        val entries = fullHistory()
        val json = timed("history listToJson x500") {
            HistoryEntry.listToJson(entries)
        }
        println("DRILL history json bytes: ${json.toByteArray(Charsets.UTF_8).size}")
        val back = timed("history listFromJson x500") {
            HistoryEntry.listFromJson(json)
        }
        assertEquals(HistoryEntry.MAX_ENTRIES, back.size)
        assertEquals(entries, back)
    }

    // ---------- 2. Largest full backup ----------

    @Test
    fun fullBackupRoundTripAtMaxSize() {
        val entries = fullHistory()
        val templates = fullTemplates()
        val json = timed("fullBackup toBackupJson 500+20") {
            FullBackup.toBackupJson(entries, settings, templates, base)
        }
        println("DRILL backup json bytes: ${json.toByteArray(Charsets.UTF_8).size}")
        val parsed = timed("fullBackup parseBackup 500+20") {
            FullBackup.parseBackup(json)
        }
        val ok = parsed as FullBackup.ParseResult.Ok
        assertEquals(0, ok.skipped)
        assertEquals(entries, ok.entries)
        assertEquals(settings, ok.settings)
        assertEquals(templates, ok.templates)
    }

    // ---------- 3. Backup merge at the cap boundaries ----------

    @Test
    fun mergeIntoFullHistoryKeepsCapAndDropsOldest() {
        val full = fullHistory()
        val older = (1..100).map { i ->
            HistoryEntry(
                id = 1000L + i,
                kind = HistoryEntry.KIND_SCAN,
                content = "old-import-$i",
                format = "QR_CODE",
                timestamp = base - 40 * dayMs - i * 1000L
            )
        }
        val merged = HistoryBackup.merge(full, older)
        assertEquals(HistoryEntry.MAX_ENTRIES, merged.size)
        // The imported rows are the oldest of all: the cap drops
        // exactly them, the stored 500 survive untouched.
        assertEquals(full.map { it.id }.toSet(), merged.map { it.id }.toSet())
    }

    @Test
    fun mergeDedupesAndCapsWithNewerImports() {
        val existing = fullHistory().take(400)
        val dupes = existing.take(50).map { it.copy(id = 9000L + it.id) }
        val fresh = (1..150).map { i ->
            HistoryEntry(
                id = 2000L + i,
                kind = HistoryEntry.KIND_SCAN,
                content = "fresh-$i",
                format = "QR_CODE",
                timestamp = base + i * 1000L
            )
        }
        val merged = HistoryBackup.merge(existing, dupes + fresh)
        assertEquals(HistoryEntry.MAX_ENTRIES, merged.size)
        // All 150 fresh rows are in; no (kind, timestamp, content)
        // key appears twice; order is newest first throughout.
        val freshContents = merged.map { it.content }.filter { it.startsWith("fresh-") }
        assertEquals(150, freshContents.size)
        val keys = merged.map { "${it.kind}|${it.timestamp}|${it.content}" }
        assertEquals(keys.size, keys.toSet().size)
        assertEquals(
            merged.map { it.timestamp },
            merged.map { it.timestamp }.sortedDescending()
        )
    }

    // ---------- 4. Filter / sort over 500 ----------

    @Test
    fun filterOver500MatchesIndependentCounts() {
        val entries = fullHistory()
        val byQuery = timed("filter query over 500") {
            HistoryLogic.filter(
                entries, HistoryLogic.Mode.ALL, null, "item-",
                HistoryLogic.TimeRange.ALL, base, 0L, HistoryLogic.SortOrder.NEWEST
            )
        }
        assertEquals(
            entries.count { it.content.contains("item-", ignoreCase = true) },
            byQuery.size
        )
        val scansQrWeek = HistoryLogic.filter(
            entries, HistoryLogic.Mode.SCANS, "QR_CODE", "",
            HistoryLogic.TimeRange.LAST_7_DAYS, base, 0L,
            HistoryLogic.SortOrder.NEWEST
        )
        assertEquals(
            entries.count {
                it.kind == HistoryEntry.KIND_SCAN &&
                    // v1.0.234: a null/blank format reads as QR in
                    // the filter too, like the distribution and the
                    // row display read it — the independent count
                    // must use the same reading, not a raw compare.
                    (it.format?.takeIf { f -> f.isNotBlank() } ?: "QR_CODE") == "QR_CODE" &&
                    it.timestamp >= base - HistoryLogic.WEEK_MS
            },
            scansQrWeek.size
        )
        val oldest = HistoryLogic.filter(
            entries, HistoryLogic.Mode.ALL, null, "",
            HistoryLogic.TimeRange.ALL, base, 0L, HistoryLogic.SortOrder.OLDEST
        )
        assertEquals(entries.minOf { it.timestamp }, oldest.first().timestamp)
        assertEquals(entries.maxOf { it.timestamp }, oldest.last().timestamp)
        val favFirst = HistoryLogic.filter(
            entries, HistoryLogic.Mode.ALL, null, "",
            HistoryLogic.TimeRange.ALL, base, 0L,
            HistoryLogic.SortOrder.FAVORITES_FIRST
        )
        val favCount = entries.count { it.favorite }
        assertTrue(favFirst.take(favCount).all { it.favorite })
        assertTrue(favFirst.drop(favCount).none { it.favorite })
    }

    // ---------- 5. Chart aggregation over 500 ----------

    @Test
    fun chartSeriesOver500SumsToWindowCount() {
        val entries = fullHistory()
        val dayStarts = (6 downTo 0).map { base - it * dayMs }
        val series = timed("chart dailySeries over 500") {
            HistoryChartLogic.dailySeries(entries, dayStarts)
        }
        assertEquals(HistoryChartLogic.DAYS, series.size)
        val inWindow = entries.filter { it.timestamp >= dayStarts.first() }
        assertEquals(
            inWindow.size,
            series.sumOf { it.scans + it.creates }
        )
        assertEquals(
            inWindow.count { it.kind == HistoryEntry.KIND_SCAN },
            series.sumOf { it.scans }
        )
        assertEquals(
            inWindow.count { it.kind == HistoryEntry.KIND_CREATE },
            series.sumOf { it.creates }
        )
    }

    // ---------- 6. Export over 500 ----------

    @Test
    fun exportOver500HasEveryRow() {
        val entries = fullHistory()
        val csv = timed("export formatCsv x500") {
            HistoryExport.formatCsv(entries)
        }
        // Every row ends with the quoted favourite cell; multi-line
        // contents stay inside their quoted cell, so counting row
        // terminators counts rows, not raw newlines.
        assertEquals(
            HistoryEntry.MAX_ENTRIES,
            csv.split("\"是\"\n").size - 1 + csv.split("\"否\"\n").size - 1
        )
        val txt = HistoryExport.formatTxt(entries)
        assertTrue(txt.startsWith("TuxunQR 歷史記錄（共 500 條）"))
        assertEquals(
            HistoryEntry.MAX_ENTRIES,
            txt.split("\n———\n").size - 1
        )
    }

    // ---------- 7. Templates at the 20 cap ----------

    @Test
    fun templatesRoundTripAndCapAtTwenty() {
        val templates = fullTemplates()
        val json = CreateTemplates.listToJson(templates)
        val back = CreateTemplates.listFromJson(json)
        assertEquals(CreateTemplates.MAX_TEMPLATES, back.size)
        assertEquals(templates.map { it.name }, back.map { it.name })
        assertEquals(templates, back)
        val added = CreateTemplates.add(
            back,
            CreateTemplate(99L, "新模板", CreateDraft(type = "TEXT", text = "新"))
        )
        assertEquals(CreateTemplates.MAX_TEMPLATES, added.size)
        assertEquals("新模板", added.first().name)
    }

    // ---------- 8. Batch at the 50 cap ----------

    @Test
    fun batchPlanAndImportAtFiftyLines() {
        val fifty = (1..BatchGenerateLogic.MAX_LINES).joinToString("\n") { "行 $it" }
        val lines = BatchGenerateLogic.splitLines(fifty)
        assertEquals(BatchGenerateLogic.MAX_LINES, lines.size)
        val plan = timed("batch plan x50") {
            BatchGenerateLogic.plan(lines, "QR_CODE")
        }
        assertEquals(BatchGenerateLogic.MAX_LINES, plan.size)
        assertTrue(plan.all { it is BatchGenerateLogic.Planned.Ok })

        val current = (1..30).joinToString("\n") { "已有 $it" }
        val file = (1..40).joinToString("\n") { "文件 $it" }
        val outcome = BatchImportLogic.merge(current, file)
        assertEquals(BatchGenerateLogic.MAX_LINES, outcome.totalLines)
        assertEquals(20, outcome.addedLines)
        assertTrue(outcome.truncated)
    }
}
