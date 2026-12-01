package com.tuxunqr.android

import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.HistoryExport
import com.tuxunqr.android.data.HistoryLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.98: the multi-select chain audit. Every batch action is
 * pinned against the same fixture: the set an action actually
 * touches is exactly the checked set ∩ existing entries, entries
 * outside the set come back field-for-field identical, and the
 * two read/write shapes that HistoryStore implements (its exact
 * map/filter shapes, simulated here like PinChainAuditTest does)
 * agree with the pure functions the UI ultimately drives.
 * Wiring facts (each data-changing button clears the selection
 * and leaves multi-select, export-selected does neither, flag
 * copies live only in the store and its one shared transform)
 * are verified by code inspection / grep and recorded in the
 * checkpoint.
 */
class MultiSelectChainAuditTest {

    private val day = 24L * 60 * 60 * 1000
    private val now = 1_700_000_000_000L

    private fun entry(
        id: Long,
        timestamp: Long,
        pinned: Boolean = false,
        favorite: Boolean = false,
        note: String = ""
    ) = HistoryEntry(
        id = id,
        kind = if (id % 2L == 0L) HistoryEntry.KIND_CREATE else HistoryEntry.KIND_SCAN,
        content = "content-$id",
        format = "QR_CODE",
        timestamp = timestamp,
        favorite = favorite,
        note = note,
        pinned = pinned
    )

    // Store order, newest first; 5 and 2 pinned, 3 favourited.
    private fun entries() = listOf(
        entry(5L, now, pinned = true),
        entry(4L, now - day, note = "門口"),
        entry(3L, now - 2 * day, favorite = true),
        entry(2L, now - 3 * day, pinned = true),
        entry(1L, now - 4 * day)
    )

    private val checked = setOf(4L, 2L, 1L)

    // ---------- action set == checked set, for every action ----------

    @Test
    fun batchDeleteShapeRemovesExactlyTheCheckedSet() {
        // HistoryStore.removeMany's exact filter shape.
        val all = entries()
        val remaining = all.filterNot { it.id in checked }
        assertEquals(listOf(5L, 3L), remaining.map { it.id })
        // Survivors are the original objects, untouched.
        assertEquals(all.filter { it.id !in checked }, remaining)
        // Unknown ids in the set remove nothing extra.
        assertEquals(
            remaining,
            all.filterNot { it.id in checked + 99L }
        )
    }

    @Test
    fun batchFavoriteShapeTouchesExactlyTheCheckedSet() {
        // HistoryStore.setFavoriteMany's exact map shape.
        val all = entries()
        val updated = all.map {
            if (it.id in checked) it.copy(favorite = true) else it
        }
        for ((before, after) in all.zip(updated)) {
            if (before.id in checked) {
                assertTrue(after.favorite)
                // Only the flag changed.
                assertEquals(before.copy(favorite = true), after)
            } else {
                assertEquals(before, after)
            }
        }
        // Unfavouriting is the same shape with false.
        val cleared = all.map {
            if (it.id in checked) it.copy(favorite = false) else it
        }
        assertEquals(all.map { it.pinned }, cleared.map { it.pinned })
    }

    @Test
    fun batchPinShapeTouchesExactlyTheCheckedSet() {
        val all = entries()
        val updated = HistoryLogic.withPinned(all, checked, true)
        for ((before, after) in all.zip(updated)) {
            if (before.id in checked) {
                assertEquals(before.copy(pinned = true), after)
            } else {
                assertEquals(before, after)
            }
        }
        // Notes and favourites ride through a pin batch unchanged.
        assertEquals(all.map { it.note }, updated.map { it.note })
        assertEquals(all.map { it.favorite }, updated.map { it.favorite })
    }

    @Test
    fun exportSelectedSetIsCheckedIntersectVisible() {
        val all = entries()
        val rows = HistoryExport.selectedRows(all, checked)
        assertEquals(
            listOf("content-4", "content-2", "content-1"),
            rows.map { it.content }
        )
        // Nothing outside the checked set leaks into the file.
        assertTrue(rows.none { it.content == "content-5" })
        assertTrue(rows.none { it.content == "content-3" })
    }

    // ---------- batch pin → grouping, all three sorts ----------

    @Test
    fun batchPinnedGroupLeadsUnderEverySortOrder() {
        val updated = HistoryLogic.withPinned(entries(), setOf(1L, 4L), true)
        for (sort in HistoryLogic.SortOrder.values()) {
            val visible = HistoryLogic.filter(
                updated,
                HistoryLogic.Mode.ALL,
                format = null,
                query = "",
                timeRange = HistoryLogic.TimeRange.ALL,
                nowMs = now,
                todayStartMs = now,
                sort = sort
            )
            val pinnedIds = visible.filter { it.pinned }.map { it.id }
            val leadIds = visible.take(pinnedIds.size).map { it.id }
            // The pinned entries form an unbroken lead group —
            // exactly what the page's pinnedEntries slice renders.
            assertEquals("sort=$sort", pinnedIds, leadIds)
            assertEquals(
                "sort=$sort",
                setOf(5L, 4L, 2L, 1L),
                pinnedIds.toSet()
            )
        }
    }

    // ---------- export: same set, same bytes, whichever scope ----------

    @Test
    fun selectedAndFilteredExportsAreByteIdenticalForTheSameSet() {
        val all = entries()
        val visible = HistoryLogic.filter(
            all,
            HistoryLogic.Mode.ALL,
            format = null,
            query = "content-",
            timeRange = HistoryLogic.TimeRange.ALL,
            nowMs = now,
            todayStartMs = now,
            sort = HistoryLogic.SortOrder.NEWEST
        )
        // Everything visible is checked: the two scopes name the
        // same slice and must write the same document.
        val allChecked = visible.map { it.id }.toSet()
        val viaFiltered = HistoryExport.rowsForScope(
            all, visible, HistoryExport.ExportScope.FILTERED
        )
        val viaSelected = HistoryExport.rowsForScope(
            all, visible, HistoryExport.ExportScope.SELECTED, allChecked
        )
        assertEquals(viaFiltered, viaSelected)
        assertEquals(
            HistoryExport.textFor("csv", viaFiltered),
            HistoryExport.textFor("csv", viaSelected)
        )
        assertEquals(
            HistoryExport.textFor("txt", viaFiltered),
            HistoryExport.textFor("txt", viaSelected)
        )
    }

    @Test
    fun selectedExportEqualsRowsOfTheCheckedSubsetInVisibleOrder() {
        val all = entries()
        val visible = HistoryLogic.filter(
            all,
            HistoryLogic.Mode.ALL,
            format = null,
            query = "",
            timeRange = HistoryLogic.TimeRange.ALL,
            nowMs = now,
            todayStartMs = now,
            sort = HistoryLogic.SortOrder.OLDEST
        )
        val rows = HistoryExport.rowsForScope(
            all, visible, HistoryExport.ExportScope.SELECTED, checked
        )
        val subset = visible.filter { it.id in checked }
        assertEquals(HistoryExport.rowsOf(subset), rows)
        // OLDEST display order, pinned partition first: 2 (pinned,
        // oldest of the pinned checked), then 1, then 4.
        assertEquals(
            listOf("content-2", "content-1", "content-4"),
            rows.map { it.content }
        )
    }
}
