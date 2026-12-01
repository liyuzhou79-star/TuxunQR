package com.tuxunqr.android

import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.HistoryLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** v1.0.97: batch pin/unpin — the pure transform behind
 *  HistoryStore.setPinnedMany. */
class HistoryBatchPinTest {

    private fun entry(
        id: Long,
        timestamp: Long,
        pinned: Boolean = false,
        favorite: Boolean = false
    ) = HistoryEntry(
        id = id,
        kind = HistoryEntry.KIND_SCAN,
        content = "content-$id",
        format = "QR_CODE",
        timestamp = timestamp,
        favorite = favorite,
        pinned = pinned
    )

    // Store order, newest first; ids 5 and 2 already pinned.
    private fun entries() = listOf(
        entry(5L, 5000L, pinned = true),
        entry(4L, 4000L),
        entry(3L, 3000L, favorite = true),
        entry(2L, 2000L, pinned = true),
        entry(1L, 1000L)
    )

    @Test
    fun pinAllMovesEveryCheckedEntryAndNothingElse() {
        val all = entries()
        val updated = HistoryLogic.withPinned(all, setOf(4L, 3L, 1L), true)
        assertEquals(
            listOf(true, true, true, true, true),
            updated.map { it.pinned }
        )
        // Order and every other field untouched.
        assertEquals(all.map { it.id }, updated.map { it.id })
        assertEquals(all.map { it.favorite }, updated.map { it.favorite })
        assertEquals(all.map { it.content }, updated.map { it.content })
    }

    @Test
    fun unpinOnlyTouchesThePinnedSubset() {
        val all = entries()
        val updated = HistoryLogic.withPinned(all, setOf(5L, 4L, 2L), false)
        // 5 and 2 cleared; 4 was never pinned and stays unpinned.
        assertEquals(
            listOf(false, false, false, false, false),
            updated.map { it.pinned }
        )
    }

    @Test
    fun mixedSetEachButtonMovesOnlyItsOwnSubset() {
        val all = entries()
        // Pin {4,5}: 4 gains the flag, 5 keeps it, others untouched.
        val pinned = HistoryLogic.withPinned(all, setOf(4L, 5L), true)
        assertEquals(
            listOf(true, true, false, true, false),
            pinned.map { it.pinned }
        )
        // Unpin {4,5} on the original: only 5 loses the flag.
        val unpinned = HistoryLogic.withPinned(all, setOf(4L, 5L), false)
        assertEquals(
            listOf(false, false, false, true, false),
            unpinned.map { it.pinned }
        )
    }

    @Test
    fun emptyIdsAndUnknownIdsChangeNothing() {
        val all = entries()
        assertEquals(all, HistoryLogic.withPinned(all, emptySet(), true))
        assertEquals(all, HistoryLogic.withPinned(all, setOf(99L), true))
    }

    @Test
    fun applyingTwiceIsIdempotent() {
        val all = entries()
        val once = HistoryLogic.withPinned(all, setOf(4L, 2L), true)
        val twice = HistoryLogic.withPinned(once, setOf(4L, 2L), true)
        assertEquals(once, twice)
    }

    @Test
    fun batchPinnedResultLeadsTheFilteredList() {
        val all = entries()
        val updated = HistoryLogic.withPinned(all, setOf(1L, 3L), true)
        val visible = HistoryLogic.filter(
            updated,
            HistoryLogic.Mode.ALL,
            format = null,
            query = "",
            timeRange = HistoryLogic.TimeRange.ALL,
            nowMs = 6000L,
            todayStartMs = 0L,
            sort = HistoryLogic.SortOrder.NEWEST
        )
        // Pinned group first (newest-first inside), then the rest.
        assertEquals(
            listOf(5L, 3L, 2L, 1L, 4L),
            visible.map { it.id }
        )
        assertTrue(visible.take(4).all { it.pinned })
        assertFalse(visible.last().pinned)
    }
}
