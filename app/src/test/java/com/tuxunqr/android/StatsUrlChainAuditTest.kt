package com.tuxunqr.android

import com.tuxunqr.android.data.HistoryChartLogic
import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.HistoryLogic
import com.tuxunqr.android.qr.UrlParts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.80 audit: one fixture run through all three stats-card
 * surfaces (headline stats / 7-day chart / format distribution)
 * must agree on every total; one URL sample set run through
 * UrlParts' three surfaces (result-page lines / open gate /
 * history warning) must reach the same verdict.
 */
class StatsUrlChainAuditTest {

    private val dayMs = 24L * 60 * 60 * 1000
    private val firstDay = 1_699_000_000_000L
    private val dayStarts = (0 until HistoryChartLogic.DAYS).map { firstDay + it * dayMs }
    private val todayStart = dayStarts.last()

    private fun entry(
        id: Long,
        kind: String,
        format: String?,
        timestamp: Long,
        favorite: Boolean = false
    ) = HistoryEntry(id, kind, "item-$id", format, timestamp, favorite)

    private val fixture = listOf(
        // Before the 7-day window: counts in totals, not in the chart.
        entry(1, HistoryEntry.KIND_SCAN, "QR_CODE", firstDay - 1_000, favorite = true),
        entry(2, HistoryEntry.KIND_SCAN, "EAN_13", firstDay + 100),
        entry(3, HistoryEntry.KIND_CREATE, "QR_CODE", dayStarts[3] + 5),
        entry(4, HistoryEntry.KIND_SCAN, "DATA_MATRIX", todayStart + 1_000),
        entry(5, HistoryEntry.KIND_CREATE, "EAN_13", todayStart + 2_000, favorite = true),
        // Future timestamp: stats.today and the chart's last
        // bucket both deliberately include it.
        entry(6, HistoryEntry.KIND_SCAN, null, todayStart + dayMs + 5_000),
        entry(7, HistoryEntry.KIND_SCAN, "CODE_128", dayStarts[5] + 10)
    )

    @Test
    fun statsChartAndDistributionAgreeOnTotals() {
        val stats = HistoryLogic.stats(fixture, todayStart)
        val series = HistoryChartLogic.dailySeries(fixture, dayStarts)
        val dist = HistoryLogic.formatDistribution(fixture)

        // The grand total is the same on all three surfaces.
        assertEquals(fixture.size, stats.total)
        assertEquals(fixture.size, dist.sumOf { it.count })

        // "Today" on the headline card equals the chart's last day.
        assertEquals(3, stats.today)
        assertEquals(stats.today, series.last().total)
        assertEquals(
            fixture.count { it.timestamp >= todayStart },
            series.last().total
        )

        // The chart window covers exactly the entries at/after
        // the first boundary — the pre-window entry is out of
        // the chart but still in the totals above.
        assertEquals(6, series.sumOf { it.total })
        assertEquals(
            fixture.count { it.timestamp >= dayStarts.first() },
            series.sumOf { it.total }
        )

        // Favourites recount.
        assertEquals(2, stats.favorites)
        assertEquals(fixture.count { it.favorite }, stats.favorites)

        // Distribution buckets and the filter's format options
        // name the same format set (null joins the QR bucket).
        assertEquals(
            HistoryLogic.distinctFormats(fixture).toSet(),
            dist.map { it.format }.toSet()
        )
        assertEquals(3, dist.first { it.format == "QR_CODE" }.count)
    }

    @Test
    fun urlSurfacesAgreePerSample() {
        val http = "http://shop.example.com:8080/pay?x=1"
        val https = "https://shop.example.com:8080/pay?x=1"

        // http: all three surfaces warn, with the same host.
        val httpLines = UrlParts.cardLines(http)!!
        assertEquals(3, httpLines.size)
        assertTrue(httpLines.any { it.first == "提醒" })
        assertTrue(UrlParts.isUnencryptedHttp(http))
        assertEquals("未加密連接", UrlParts.historyWarning("QR_CODE", http))
        assertEquals(
            httpLines.first { it.first == "域名" }.second,
            UrlParts.parse(http)!!.host
        )

        // https: all three surfaces stay silent.
        val httpsLines = UrlParts.cardLines(https)!!
        assertEquals(2, httpsLines.size)
        assertFalse(httpsLines.any { it.first == "提醒" })
        assertFalse(UrlParts.isUnencryptedHttp(https))
        assertNull(UrlParts.historyWarning("QR_CODE", https))

        // The warning predicate is one and the same on all surfaces.
        for (sample in listOf(http, https)) {
            val warns = UrlParts.isUnencryptedHttp(sample)
            assertEquals(warns, UrlParts.cardLines(sample)!!.size == 3)
            assertEquals(warns, UrlParts.historyWarning("QR_CODE", sample) != null)
        }

        // Non-URLs never warn: product digits and plain text.
        assertNull(UrlParts.historyWarning("EAN_13", "6901234567892"))
        assertNull(UrlParts.historyWarning("QR_CODE", "只是一段文字"))
    }
}
