package com.tuxunqr.android

import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.qr.DecodePlan
import com.tuxunqr.android.data.HistorySearchLogic
import com.tuxunqr.android.qr.PowerSaveThrottle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Batch 62, v1.0.190 — audit close-out.
 *
 * Re-checks both specials end to end from the production code:
 * the .188 search gates still open and close on the right
 * queries, the .189 throttle tiers and dark thresholds still
 * hold their constants, and the guide/FAQ still say nothing
 * about power saving or performance that the current behaviour
 * would contradict (there is no such entry; the only
 * power-saving wording in the app is the Settings subtitle,
 * verified verbatim in .189). Changelog continuity (191
 * entries) rides on ChangelogTest as usual.
 */
class Batch62AuditTest {

    @Test
    fun guideAndFaqCountsUnchanged() {
        assertEquals(25, FeatureGuide.GROUPS.sumOf { it.entries.size })
        // 15 through this batch; the v1.0.193 audit added one
        // clipboard entry, so the count is now 16.
        assertEquals(16, Faq.ENTRIES.size)
    }

    @Test
    fun guideAndFaqCarryNoPowerOrPerformancePromises() {
        // Nothing in the guide or FAQ may promise a speed, a
        // frame rate, a battery figure, or a throttle behaviour:
        // the app never states device numbers, and the only
        // power-saving wording lives in Settings (checked in
        // .189). If a future entry adds one, this test forces
        // the audit to look at it instead of silently shipping.
        val forbidden = listOf("省電", "耗電", "電池", "毫秒", "全速", "降頻", "每幀必解")
        val texts = buildList {
            for (group in FeatureGuide.GROUPS) {
                for (entry in group.entries) {
                    add(entry.title)
                    add(entry.blurb)
                }
            }
            for (entry in Faq.ENTRIES) {
                add(entry.question)
                add(entry.answer)
            }
        }
        for (text in texts) {
            for (word in forbidden) {
                assertFalse("guide/FAQ must not promise '$word': $text", text.contains(word))
            }
        }
    }

    @Test
    fun searchGatesStillOpenAndCloseOnTheRightQueries() {
        val wechat = HistorySearchLogic.prepare("微信")
        assertTrue(wechat.mayHitPayment)
        assertTrue(wechat.mayHitLogin)
        assertFalse(wechat.mayHitMedical)
        assertFalse(wechat.mayHitType)

        val miss = HistorySearchLogic.prepare("zzzq")
        assertFalse(miss.mayHitPayment)
        assertFalse(miss.mayHitMedical)
        assertFalse(miss.mayHitLogin)
        assertFalse(miss.mayHitType)

        val barcode = HistorySearchLogic.prepare("條碼")
        assertFalse(barcode.mayHitPayment)
        assertFalse(barcode.mayHitMedical)
        assertFalse(barcode.mayHitLogin)
        assertTrue(barcode.mayHitType)

        val drug = HistorySearchLogic.prepare("藥品追溯碼")
        assertFalse(drug.mayHitPayment)
        assertTrue(drug.mayHitMedical)
        assertFalse(drug.mayHitLogin)
        assertFalse(drug.mayHitType)
    }

    @Test
    fun throttleTiersAndDarkThresholdsStillHold() {
        assertEquals(10_000L, PowerSaveThrottle.TIER1_AFTER_MS)
        assertEquals(30_000L, PowerSaveThrottle.TIER2_AFTER_MS)
        assertEquals(60_000L, PowerSaveThrottle.TIER3_AFTER_MS)
        assertEquals(150L, PowerSaveThrottle.TIER1_INTERVAL_MS)
        assertEquals(400L, PowerSaveThrottle.TIER2_INTERVAL_MS)
        assertEquals(1_000L, PowerSaveThrottle.TIER3_INTERVAL_MS)
        assertEquals(70, DecodePlan.DARK_LOOKS_MAX_MEAN_LUMINANCE)
        assertEquals(4L, DecodePlan.FULL_PLAN_EVERY)
        assertEquals(16L, DecodePlan.MIRRORED_EVERY)
    }
}
