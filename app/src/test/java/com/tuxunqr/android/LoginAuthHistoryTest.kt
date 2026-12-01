package com.tuxunqr.android

import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.HistoryLogic
import com.tuxunqr.android.qr.LoginAuthLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.128: login-authorisation entries in history. Pre-check
 * findings pinned here: the stats side already counted them
 * (totals and the format distribution, QR bucket — same as
 * every other QR payload), but the row carried no marker and
 * search by platform name found nothing, because the stored
 * content is the raw link. The row suffix and the search match
 * follow the payment-code precedent (v1.0.104) exactly.
 */
class LoginAuthHistoryTest {

    private val samples: List<Pair<String, String>> = listOf(
        "https://login.weixin.qq.com/l/AbCdEf123" to "微信",
        "https://txz.qq.com/p?k=AbCdEf%3D&f=7136" to "QQ",
        "https://discord.com/ra/9f8e7d6c5b" to "Discord",
        "tg://login?token=<redacted>" to "Telegram",
        "https://passport.bilibili.com/x/passport-login/web/qrcode/generate" to
            "嗶哩嗶哩",
        "https://user.mihoyo.com/qr_code_in_game.html?app_id=12&ticket=xyz" to
            "米哈遊",
        "https://wa.me/settings/linked_devices#aaaa,bbbb,cccc,dddd" to "WhatsApp"
    )

    private fun entry(id: Long, content: String, ts: Long = id * 1000) =
        HistoryEntry(
            id = id,
            kind = HistoryEntry.KIND_SCAN,
            content = content,
            format = "QR_CODE",
            timestamp = ts
        )

    @Test
    fun rowSuffixNamesEveryPlatform() {
        for ((raw, platform) in samples) {
            assertEquals(
                "登錄授權碼 · $platform",
                LoginAuthLogic.historySuffix(raw)
            )
        }
    }

    @Test
    fun rowSuffixStaysOffOrdinaryContent() {
        assertNull(LoginAuthLogic.historySuffix("https://example.com/page"))
        assertNull(LoginAuthLogic.historySuffix("https://www.qq.com/"))
        assertNull(LoginAuthLogic.historySuffix("https://wa.me/85291234567"))
        assertNull(LoginAuthLogic.historySuffix("就是一段普通文字"))
        // A payment code is not a login code: the two suffixes
        // stay exclusive (chain audit, v1.0.126).
        assertNull(
            LoginAuthLogic.historySuffix("https://qr.alipay.com/fkx12345")
        )
    }

    @Test
    fun searchFindsLoginEntriesByPlatformAndTypeName() {
        val entries = samples.mapIndexed { i, (raw, _) ->
            entry(i.toLong() + 1, raw)
        } + entry(100, "https://example.com/plain")
        fun found(query: String) = HistoryLogic.filter(
            entries, HistoryLogic.Mode.ALL, null, query
        ).map { it.content }
        // By platform name — the gap this version closes.
        assertEquals(
            listOf(samples[0].first), found("微信")
        )
        // "QQ" also hits the WeChat sample through the plain
        // content match — its link contains weixin.qq.com, and
        // content search has always been a plain substring rule.
        // That is pre-existing behaviour, not the platform match
        // misfiring, so both hits are expected here.
        assertEquals(
            setOf(samples[0].first, samples[1].first),
            found("QQ").toSet()
        )
        assertEquals(listOf(samples[6].first), found("WhatsApp"))
        // By the type name itself: all seven, nothing else
        // (order is the filter's newest-first, so compare sets).
        assertEquals(samples.map { it.first }.toSet(), found("登錄授權").toSet())
        assertEquals(samples.map { it.first }.toSet(), found("授權碼").toSet())
        // An unrelated query still finds nothing extra.
        assertTrue(found("支付").isEmpty())
        // Raw-content search keeps working as before.
        assertEquals(listOf(samples[0].first), found("weixin"))
    }

    @Test
    fun statsAlreadyCountLoginEntries() {
        val entries = samples.mapIndexed { i, (raw, _) ->
            entry(i.toLong() + 1, raw, ts = 5_000L)
        } + entry(100, "WIFI:T:WPA;S:home;P:pw;;", ts = 5_000L)
        val stats = HistoryLogic.stats(entries, todayStartMs = 0L)
        assertEquals(entries.size, stats.total)
        assertEquals(entries.size, stats.today)
        // Format distribution: every entry in exactly one
        // bucket, login entries in the QR bucket like any
        // other QR payload, and the counts sum to the total.
        val dist = HistoryLogic.formatDistribution(entries)
        assertEquals(entries.size, dist.sumOf { it.count })
        assertEquals(
            entries.size,
            dist.single { it.format == "QR_CODE" }.count
        )
    }
}
