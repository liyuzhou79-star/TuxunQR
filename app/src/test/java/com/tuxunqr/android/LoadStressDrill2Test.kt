package com.tuxunqr.android

import com.tuxunqr.android.data.CreateDraft
import com.tuxunqr.android.data.CreateTemplate
import com.tuxunqr.android.data.CreateTemplates
import com.tuxunqr.android.data.FullBackup
import com.tuxunqr.android.data.HistoryChartLogic
import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.HistoryExport
import com.tuxunqr.android.data.HistoryLogic
import com.tuxunqr.android.data.SettingsSnapshot
import com.tuxunqr.android.data.UsageSummaryLogic
import com.tuxunqr.android.qr.PaymentCodeLogic
import com.tuxunqr.android.qr.SecretEnvelope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.141: full-load drill, round 2. Round 1 (v1.0.47) ran the
 * caps with the data shapes of its day; the history has grown
 * new shapes since — pinned rows, notes, login-authorisation
 * entries (nine platforms), payment entries, noise entries,
 * encrypted envelopes. This round rebuilds the 500-entry cap
 * with all of them mixed in and pins the cross-block
 * reconciliation: the headline stats, the format distribution,
 * the usage summary and the 7-day chart are four computations
 * over the same list and must agree with each other and with
 * independent counts. Filter / search / export counts at the
 * cap are asserted the same way. Timings are printed (local
 * JVM, recorded in the checkpoint); correctness is asserted,
 * timings are not gated.
 */
class LoadStressDrill2Test {

    private val base = 1_700_000_000_000L
    private val dayMs = 24L * 60 * 60 * 1000

    private fun <T> timed(label: String, block: () -> T): T {
        val start = System.nanoTime()
        val result = block()
        val ms = (System.nanoTime() - start) / 1_000_000.0
        println("DRILL2 $label: %.1f ms".format(ms))
        return result
    }

    private fun contentFor(i: Int): String = when (i % 5) {
        0 -> "這是一段比較長的中文內容，用來模擬真實掃描結果。編號 $i"
        1 -> "https://example.com/item/$i"
        2 -> "a,\"b\",c-$i"
        3 -> "line1-$i\nline2-$i"
        else -> "item-$i"
    }

    /** Assemble an EMV payload from fields and append a valid CRC. */
    private fun emv(vararg fields: Pair<String, String>): String {
        val body = StringBuilder()
        for ((id, value) in fields) {
            body.append(id)
            body.append(value.length.toString().padStart(2, '0'))
            body.append(value)
        }
        body.append("6304")
        val crc = PaymentCodeLogic.crc16Ccitt(body.toString())
        body.append(crc.toString(16).uppercase().padStart(4, '0'))
        return body.toString()
    }

    private val loginSamples = listOf(
        "https://login.weixin.qq.com/l/AbCdEf123",
        "https://txz.qq.com/p?k=AbCdEf%3D&f=7136",
        "https://discord.com/ra/9f8e7d6c5b",
        "tg://login?token=<redacted>",
        "https://passport.bilibili.com/x/passport-login/web/qrcode/generate",
        "https://user.mihoyo.com/qr_code_in_game.html?app_id=12&ticket=xyz",
        "https://wa.me/settings/linked_devices#aaaa,bbbb,cccc,dddd",
        "https://s.team/q/1/1711614348354244891",
        "https://music.163.com/login?codekey=abc123xyz"
    )

    private val envelope: String = SecretEnvelope.encrypt("滿載信封內容", "pw-load")

    /**
     * 500 entries, newest first, spread over ~30 days: the
     * round-1 body, with today's shapes mixed in at fixed slots.
     */
    private fun fullHistory(): List<HistoryEntry> {
        val formats = listOf("QR_CODE", "EAN_13", "CODE_128", null)
        val paymentSamples = listOf(
            "wxp://f2f0abc123def456",
            "https://qr.alipay.com/fkx1234567890abcdef",
            emv(
                "00" to "01", "01" to "12", "15" to "1234567890123456",
                "53" to "156", "58" to "CN", "59" to "TESTSHOP",
                "60" to "SHENZHEN"
            )
        )
        return (1..HistoryEntry.MAX_ENTRIES).map { i ->
            var entry = HistoryEntry(
                id = i.toLong(),
                kind = if (i % 2 == 0) {
                    HistoryEntry.KIND_CREATE
                } else {
                    HistoryEntry.KIND_SCAN
                },
                content = contentFor(i),
                format = formats[i % 4],
                timestamp = base - (i - 1) * 5_200_000L,
                favorite = i % 7 == 0,
                note = if (i % 25 == 0) "滿載備註 $i" else "",
                pinned = i % 50 == 0
            )
            when {
                i in 11..19 -> entry = entry.copy(
                    kind = HistoryEntry.KIND_SCAN,
                    content = loginSamples[i - 11],
                    format = "QR_CODE"
                )
                i in 21..23 -> entry = entry.copy(
                    kind = HistoryEntry.KIND_SCAN,
                    content = paymentSamples[i - 21],
                    format = "QR_CODE"
                )
                i in 31..35 -> entry = entry.copy(
                    kind = HistoryEntry.KIND_SCAN,
                    content = "噪點滿載 $i",
                    format = "NOISE"
                )
                i == 41 -> entry = entry.copy(
                    kind = HistoryEntry.KIND_SCAN,
                    content = envelope,
                    format = "QR_CODE"
                )
            }
            entry
        }
    }

    private val settings = SettingsSnapshot(
        theme = "PINK",
        vibrateOnScan = false, soundOnScan = true, invertScan = false,
        autoCopyOnScan = true, autoOpenUrlOnScan = false,
        continuousAutoSave = true, viewfinderSize = "LARGE",
        autoTorchOnLowLight = true, defaultEcLevel = "Q",
        keepScreenOnScan = false, powerSaveScan = true,
        startDestination = "SCAN", appearanceMode = "DARK",
        continuousDedupeOnce = true, autoOpenPaymentCode = false
    )

    // ---------- 1. Round trip at the cap, new shapes aboard -----

    @Test
    fun historyAndBackupRoundTripAtCapWithNewShapes() {
        val entries = fullHistory()
        val json = timed("history listToJson x500 mixed") {
            HistoryEntry.listToJson(entries)
        }
        println("DRILL2 history json bytes: ${json.toByteArray(Charsets.UTF_8).size}")
        val back = timed("history listFromJson x500 mixed") {
            HistoryEntry.listFromJson(json)
        }
        assertEquals(entries, back)

        val templates = (1..CreateTemplates.MAX_TEMPLATES).map { i ->
            CreateTemplate(
                id = i.toLong(), name = "模板 $i",
                draft = CreateDraft(type = "TEXT", text = "模板內容 $i")
            )
        }
        val backup = timed("fullBackup toBackupJson 500+20") {
            FullBackup.toBackupJson(entries, settings, templates, base)
        }
        println("DRILL2 backup json bytes: ${backup.toByteArray(Charsets.UTF_8).size}")
        val parsed = timed("fullBackup parseBackup 500+20") {
            FullBackup.parseBackup(backup)
        }
        val ok = parsed as FullBackup.ParseResult.Ok
        assertEquals(0, ok.skipped)
        assertEquals(entries, ok.entries)
        assertEquals(settings, ok.settings)
        assertEquals(templates, ok.templates)
    }

    // ---------- 2. The four statistics blocks reconcile ---------

    @Test
    fun statsDistributionSummaryAndChartAgreeAtCap() {
        val entries = fullHistory()
        val todayStart = base - 12 * 60 * 60 * 1000L

        val stats = timed("stats x500") { HistoryLogic.stats(entries, todayStart) }
        assertEquals(500, stats.total)
        assertEquals(entries.count { it.favorite }, stats.favorites)
        assertEquals(entries.count { it.timestamp >= todayStart }, stats.today)

        val dist = timed("formatDistribution x500") {
            HistoryLogic.formatDistribution(entries)
        }
        // Every entry in exactly one bucket; null/blank formats
        // and every login/payment/envelope QR payload land in
        // the QR bucket, like the page has always read them.
        assertEquals(500, dist.sumOf { it.count })
        for (bucket in dist) {
            assertEquals(
                "bucket ${bucket.format}",
                entries.count {
                    (it.format?.takeIf { f -> f.isNotBlank() } ?: "QR_CODE") == bucket.format
                },
                bucket.count
            )
        }
        assertEquals(
            entries.count { it.format == "NOISE" },
            dist.single { it.format == "NOISE" }.count
        )

        val summary = timed("usageSummary x500") {
            UsageSummaryLogic.summarize(
                entries,
                todayEpochDay = base / dayMs,
                epochDayOf = { it / dayMs }
            )
        }
        assertNotNull(summary)
        summary!!
        // Cross-block: the summary's totals are the stats'
        // totals, split the other way.
        assertEquals(stats.total, summary.scans + summary.creates)
        assertEquals(entries.count { it.kind == HistoryEntry.KIND_SCAN }, summary.scans)
        assertEquals(entries.count { it.kind == HistoryEntry.KIND_CREATE }, summary.creates)
        assertEquals(stats.favorites, summary.favorites)
        // Days used: earliest entry's day through today, inclusive.
        val earliestDay = entries.minOf { it.timestamp } / dayMs
        assertEquals((base / dayMs - earliestDay + 1).toInt(), summary.daysUsed)
        // Top scan format — a DIFFERENT scope from the
        // distribution (scans only, blank formats skipped), so
        // it is asserted against its own independent count, not
        // against a distribution bucket.
        val scanCounts = LinkedHashMap<String, Int>()
        for (entry in entries) {
            if (entry.kind != HistoryEntry.KIND_SCAN) continue
            val format = entry.format?.takeIf { it.isNotBlank() } ?: continue
            scanCounts[format] = (scanCounts[format] ?: 0) + 1
        }
        val top = scanCounts.entries.maxByOrNull { it.value }!!
        assertEquals(top.key, summary.topScanFormat)
        assertEquals(top.value, summary.topScanFormatCount)

        val dayStarts = (6 downTo 0).map { base - it * dayMs }
        val series = timed("chart dailySeries x500") {
            HistoryChartLogic.dailySeries(entries, dayStarts)
        }
        val inWindow = entries.filter { it.timestamp >= dayStarts.first() }
        assertEquals(inWindow.size, series.sumOf { it.scans + it.creates })
        assertEquals(
            inWindow.count { it.kind == HistoryEntry.KIND_SCAN },
            series.sumOf { it.scans }
        )
        assertEquals(
            inWindow.count { it.kind == HistoryEntry.KIND_CREATE },
            series.sumOf { it.creates }
        )
    }

    // ---------- 3. Filter / search counts at the cap ------------

    @Test
    fun filterAndSearchCountsAtCap() {
        val entries = fullHistory()
        fun visible(
            mode: HistoryLogic.Mode = HistoryLogic.Mode.ALL,
            format: String? = null,
            query: String = "",
            timeRange: HistoryLogic.TimeRange = HistoryLogic.TimeRange.ALL
        ) = HistoryLogic.filter(
            entries, mode, format, query, timeRange,
            nowMs = base, todayStartMs = 0L, sort = HistoryLogic.SortOrder.NEWEST
        )

        // Pinned rows lead the full list, in sort order, and the
        // rest follows unpinned — the v1.0.81 grouping at scale.
        val all = timed("filter ALL x500") { visible() }
        assertEquals(500, all.size)
        val pinnedCount = entries.count { it.pinned }
        assertEquals(10, pinnedCount)
        assertTrue(all.take(pinnedCount).all { it.pinned })
        assertTrue(all.drop(pinnedCount).none { it.pinned })
        assertEquals(
            entries.filter { it.pinned }.map { it.id }.toSet(),
            all.take(pinnedCount).map { it.id }.toSet()
        )

        assertEquals(
            entries.count { it.favorite },
            visible(mode = HistoryLogic.Mode.FAVORITES).size
        )
        assertEquals(5, visible(format = "NOISE").size)
        assertEquals(
            entries.count { it.timestamp >= base - HistoryLogic.WEEK_MS },
            visible(timeRange = HistoryLogic.TimeRange.LAST_7_DAYS).size
        )
        // Search by platform name finds exactly the login rows
        // the derived classification claims — at cap scale too.
        val steam = timed("filter query Steam x500") { visible(query = "Steam") }
        assertEquals(1, steam.size)
        assertTrue(steam[0].content.startsWith("https://s.team/"))
        assertEquals(9, visible(query = "登錄授權").size)
        // Search by note text finds exactly the noted rows.
        assertEquals(
            entries.count { it.note.isNotBlank() },
            visible(query = "滿載備註").size
        )
        // The envelope row is findable by its raw prefix and is
        // the only hit.
        val env = visible(query = "TXE1:")
        assertEquals(1, env.size)
        assertEquals(envelope, env[0].content)
    }

    // ---------- 4. Export counts at the cap ---------------------

    @Test
    fun exportCountsAtCapWithNotes() {
        val entries = fullHistory()
        val csv = timed("export formatCsv x500 mixed") {
            HistoryExport.formatCsv(entries)
        }
        // Notes exist in this set, so the 備註 column exists
        // (v1.0.52 shape) and every row still terminates once:
        // count rows by their leading kind cell, which content
        // lines cannot imitate in this fixture.
        assertEquals(
            "\uFEFF類型,格式,內容,時間,收藏,備註",
            csv.lineSequence().first()
        )
        assertEquals(
            500,
            csv.split('\n').count {
                it.startsWith("\"掃描\"") || it.startsWith("\"製作\"")
            }
        )
        val txt = HistoryExport.formatTxt(entries)
        assertTrue(txt.startsWith("TuxunQR 歷史記錄（共 500 條）"))
        assertEquals(500, txt.split("\n———\n").size - 1)
        // Noted rows carry their note line in TXT exactly as
        // many times as there are notes.
        assertEquals(
            entries.count { it.note.isNotBlank() },
            txt.split("備註：").size - 1
        )

        // Multi-select export at the cap: an every-13th-row
        // selection out of the visible (pinned-first) list
        // exports exactly the selected rows, in visible order.
        val visibleList = HistoryLogic.filter(
            entries, HistoryLogic.Mode.ALL, null, "",
            HistoryLogic.TimeRange.ALL, base, 0L, HistoryLogic.SortOrder.NEWEST
        )
        val selectedIds = visibleList.filterIndexed { idx, _ -> idx % 13 == 0 }
            .map { it.id }.toSet()
        val rows = HistoryExport.rowsForScope(
            entries, visibleList, HistoryExport.ExportScope.SELECTED, selectedIds
        )
        assertEquals(selectedIds.size, rows.size)
        assertEquals(
            visibleList.filter { it.id in selectedIds }.map { it.content },
            rows.map { it.content }
        )
        val selectedCsv = HistoryExport.formatCsvRows(rows)
        assertEquals(
            selectedIds.size,
            selectedCsv.split('\n').count {
                it.startsWith("\"掃描\"") || it.startsWith("\"製作\"")
            }
        )
    }
}
