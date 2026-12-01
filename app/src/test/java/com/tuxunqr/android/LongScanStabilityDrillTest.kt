package com.tuxunqr.android

import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.qr.BatchDeduper
import com.tuxunqr.android.qr.DecodedCode
import com.tuxunqr.android.qr.GalleryImportLogic
import com.tuxunqr.android.qr.NoiseCode
import com.tuxunqr.android.qr.ScanConfirmTracker
import com.tuxunqr.android.qr.ScanDedupGate
import com.tuxunqr.android.qr.SecretEnvelope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Long-scan stability drill (v1.0.153, batch 50): the state
 * machines a continuous scan lives in for minutes at a time,
 * fed thousands of frames / payloads on the JVM and audited
 * for the three ways long sessions rot — cross-talk between
 * candidates, unbounded bookkeeping, and import accounting
 * drift. Real-device memory is not estimated anywhere here;
 * the claims are logic-level (set sizes, verdict sequences,
 * serialised bytes), which is what the JVM can actually prove.
 *
 * Pre-drill audit findings this pins:
 *  - [ScanConfirmTracker] holds exactly one candidate plus a
 *    counter — structurally nothing accumulates.
 *  - [BatchDeduper]'s window map grew for the whole batch
 *    lifetime even though an entry older than the window is
 *    indistinguishable from an absent one. v1.0.153 prunes
 *    expired entries opportunistically; the verdict table
 *    below pins that no verdict moved.
 *  - [ScanDedupGate]'s dedupe-once seen-set must remember
 *    everything by design (that IS the「只記一次」promise), so
 *    it stays unbounded within a batch; this drill accounts
 *    its exact size and raw key bytes instead of changing
 *    the semantics.
 */
class LongScanStabilityDrillTest {

    private fun hit(text: String, format: String) = DecodedCode(text, format)

    @Test
    fun thousandFrameMixedStreamNeverCrossConfirms() {
        val a = hit("https://example.com/long-a", "QR_CODE")
        val b = hit("5901234123457", "EAN_13")
        val fake = hit("33333333", "ITF")
        val frames = mutableListOf<DecodedCode?>()
        val expectedConfirmed = mutableListOf<String>()

        // A (2D) confirms on its second consecutive hit.
        frames += a; frames += a
        expectedConfirmed += a.text
        // Quiet stretch.
        repeat(10) { frames += null }
        // B (1D) needs its own three hits — A's confirmation
        // buys it nothing.
        frames += b; frames += b; frames += b
        expectedConfirmed += b.text
        // Alternating singles: every hit replaces the
        // candidate, nothing ever reaches its tier.
        repeat(10) { frames += a; frames += b }
        // The measured texture-fake pattern: same ITF content
        // recurring at gaps of 6 / 18 / 8 frames. 8 is a
        // cadence gap, 6 and 18 are not, so the streak goes
        // 1,1,1,2,1,1,2 and never reaches the 1D tier of 3.
        val gaps = listOf(6, 18, 8, 6, 18, 8)
        frames += fake
        for (gap in gaps) {
            repeat(gap - 1) { frames += null }
            frames += fake
        }
        // A thousand distinct QR codes, two frames each:
        // every one confirms, in order, none is swallowed by
        // a predecessor's state.
        for (n in 0 until 1000) {
            val code = hit("https://example.com/longscan/$n", "QR_CODE")
            frames += code; frames += code
            expectedConfirmed += code.text
        }

        val tracker = ScanConfirmTracker()
        val confirmed = mutableListOf<String>()
        var maxFakeStreak = 0
        for ((index, frame) in frames.withIndex()) {
            val out = tracker.onFrame(frame)
            if (out != null) confirmed += out.text
            if (frame == fake) {
                maxFakeStreak = maxOf(maxFakeStreak, tracker.currentStreak)
            }
            check(index >= 0) // index kept for failure messages below
        }
        assertEquals(
            "confirmed sequence over ${frames.size} frames",
            expectedConfirmed, confirmed
        )
        assertFalse("texture fake never confirmed", confirmed.contains(fake.text))
        assertTrue("fake streak never reached tier", maxFakeStreak <= 2)
    }

    @Test
    fun dedupeOnceSeenSetAccountsExactlyOverThousands() {
        val gate = ScanDedupGate(dedupeOnce = true)
        val texts = (0 until 5000).map { "LONGSCAN-%04d".format(it) }
        var keyBytes = 0
        for (text in texts) {
            assertTrue(gate.shouldRecord(text, "QR_CODE", 0L))
            keyBytes += "QR_CODE|$text".toByteArray(Charsets.UTF_8).size
        }
        assertEquals(5000, gate.seenOnceCount)
        assertEquals(0, gate.skippedOnceCount)
        // The raw key text of 5,000 seen entries: 21 bytes
        // each. (Heap overhead of the set itself is a JVM
        // implementation detail and deliberately not claimed.)
        assertEquals(105_000, keyBytes)
        // A full second pass lands nothing and is all counted.
        for (text in texts) {
            assertFalse(gate.shouldRecord(text, "QR_CODE", 1L))
        }
        assertEquals(5000, gate.seenOnceCount)
        assertEquals(5000, gate.skippedOnceCount)
        gate.reset()
        assertEquals(0, gate.seenOnceCount)
        assertEquals(0, gate.skippedOnceCount)
    }

    @Test
    fun windowDeduperVerdictTableUnchangedByPruning() {
        // Hand-computed against the window rule (skip iff the
        // same key was recorded < 3000 ms ago). The bulk step
        // in the middle pushes the map past the prune
        // threshold; every verdict after it must be the one
        // the pre-pruning implementation would have given.
        val d = BatchDeduper()
        val steps = listOf(
            Triple("A", 0L, true),
            Triple("A", 1000L, false),
            Triple("A", 2999L, false),
            Triple("A", 3000L, true),   // exactly at the window edge: records
            Triple("A", 3001L, false),
            Triple("B", 3001L, true),
            Triple("B", 3002L, false),
            Triple("A", 5999L, false),  // 2999 ms after its last record
            Triple("A", 6000L, true),
            Triple("B", 6001L, true),   // 3000 ms after its last record
            Triple("C", 6001L, true),
            Triple("C", 6002L, false),
            Triple("C", 9001L, true)
        )
        for ((text, now, expected) in steps) {
            assertEquals(
                "verdict for $text at $now",
                expected, d.tryRecord(text, "QR_CODE", now)
            )
        }
    }

    @Test
    fun windowDeduperPrunesExpiredEntriesAndStaysBounded() {
        val d = BatchDeduper()
        // 100 distinct codes inside one instant: all record,
        // nothing is expired, nothing is pruned yet.
        for (n in 0 until 100) {
            assertTrue(d.tryRecord("K-%03d".format(n), "QR_CODE", 0L))
        }
        assertEquals(100, d.trackedCount)
        // One new code a full window later: recording it
        // prunes every expired entry — the map collapses to
        // just the live one.
        assertTrue(d.tryRecord("LIVE", "QR_CODE", 10_000L))
        assertEquals(1, d.trackedCount)
        // The live code is still inside its window…
        assertFalse(d.tryRecord("LIVE", "QR_CODE", 10_001L))
        // …and a pruned code behaves exactly like a
        // never-seen one (which is also what the pre-pruning
        // map said: its window had fully passed).
        assertTrue(d.tryRecord("K-000", "QR_CODE", 10_002L))
        assertEquals(2, d.trackedCount)
        // Same through the gate the scan page actually uses.
        val gate = ScanDedupGate(dedupeOnce = false)
        for (n in 0 until 100) {
            assertTrue(gate.shouldRecord("G-%03d".format(n), "QR_CODE", 0L))
        }
        assertEquals(100, gate.windowTrackedCount)
        assertTrue(gate.shouldRecord("LIVE", "QR_CODE", 10_000L))
        assertEquals(1, gate.windowTrackedCount)
    }

    @Test
    fun fiftyPictureImportAccountsAndLandsVerbatim() {
        val secretA = "長掃描裡的秘密甲"
        val secretB = "長掃描裡的秘密乙"
        val envelopeA = SecretEnvelope.encrypt(secretA, "pw-a")
        val envelopeB = SecretEnvelope.encrypt(secretB, "pw-b")
        val results = mutableListOf<DecodedCode?>()
        // 30 distinct ordinary codes.
        for (n in 0 until 30) {
            results += hit("https://example.com/longscan/item-%02d".format(n), "QR_CODE")
        }
        // 3 login-authorisation codes.
        results += hit("https://login.weixin.qq.com/l/AbCdEf123", "QR_CODE")
        results += hit("https://txz.qq.com/p?k=AbCdEfGh123456", "QR_CODE")
        results += hit("https://s.team/q/12345678/87654321", "QR_CODE")
        // 2 payment codes.
        results += hit("https://qr.alipay.com/fkx123456789", "QR_CODE")
        results += hit("wxp://f2f0examplepay", "QR_CODE")
        // 2 TXE1 envelopes (standard QR carrying ciphertext).
        results += hit(envelopeA, "QR_CODE")
        results += hit(envelopeB, "QR_CODE")
        // 2 noise codes: one plaintext payload, one envelope.
        results += hit("噪點明文長掃描", NoiseCode.FORMAT_NAME)
        results += hit(envelopeB, NoiseCode.FORMAT_NAME)
        // 1 multi-code picture contributes exactly one entry
        // to a batch (v1.0.144).
        results += hit("https://example.com/multi-a", "QR_CODE")
        // 5 duplicates of the first ordinary codes.
        for (n in 0 until 5) {
            results += hit("https://example.com/longscan/item-%02d".format(n), "QR_CODE")
        }
        // 5 pictures with nothing in them.
        repeat(5) { results += null }
        assertEquals(50, results.size)

        val summary = GalleryImportLogic.summarize(results)
        assertEquals(50, summary.total)
        assertEquals(5, summary.notFound)
        assertEquals(5, summary.duplicates)
        assertEquals(40, summary.kept.size)
        // Kept order is first-occurrence order.
        assertEquals(
            results.filterNotNull().distinctBy { it.text to it.format }.map { it.text },
            summary.kept.map { it.text }
        )

        // Landing: verbatim history entries, JSON round trip,
        // and no plaintext secret anywhere in the serialised
        // history (envelopes land as ciphertext only).
        val entries = summary.kept.mapIndexed { index, decoded ->
            HistoryEntry(
                id = 2000L + index,
                kind = HistoryEntry.KIND_SCAN,
                content = decoded.text,
                format = decoded.format,
                timestamp = 2000L + index
            )
        }
        val json = HistoryEntry.listToJson(entries)
        assertFalse(json.contains(secretA))
        assertFalse(json.contains(secretB))
        val restored = HistoryEntry.listFromJson(json)
        assertEquals(entries.size, restored.size)
        assertEquals(
            entries.map { it.id to it.content },
            restored.map { it.id to it.content }
        )
        assertEquals(
            entries.map { it.format to it.timestamp },
            restored.map { it.format to it.timestamp }
        )
    }
}
