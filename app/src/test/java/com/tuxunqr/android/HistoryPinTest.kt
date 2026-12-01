package com.tuxunqr.android

import com.tuxunqr.android.data.FullBackup
import com.tuxunqr.android.data.HistoryBackup
import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.HistoryLogic
import com.tuxunqr.android.data.SettingsSnapshot
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.81: history-entry pinning — the storage shape (same
 * contract as the note: unpinned entries serialize byte-for-byte
 * like before, a missing key reads back unpinned), the pinned-
 * first ordering across all three sort orders, and the flag's
 * ride through both backup formats and the restore merge.
 */
class HistoryPinTest {

    private fun entry(
        id: Long,
        timestamp: Long,
        favorite: Boolean = false,
        pinned: Boolean = false,
        kind: String = HistoryEntry.KIND_SCAN,
        content: String = "content-$id"
    ) = HistoryEntry(
        id = id,
        kind = kind,
        content = content,
        format = "QR_CODE",
        timestamp = timestamp,
        favorite = favorite,
        pinned = pinned
    )

    // ---------- storage shape ----------

    @Test
    fun unpinnedEntryJsonHasNoPinnedKeyAndMatchesLegacyBytes() {
        val plain = entry(1L, 1000L)
        val json = plain.toJson()
        assertFalse("unpinned entries keep the old shape", json.has("pinned"))
        // The exact pre-v1.0.81 serialization, built by hand in
        // the old field order: the bytes must not move.
        val legacy = JSONObject().apply {
            put("id", 1L)
            put("kind", "scan")
            put("content", "content-1")
            put("format", "QR_CODE")
            put("timestamp", 1000L)
            put("favorite", false)
        }
        assertEquals(legacy.toString(), json.toString())
    }

    @Test
    fun pinnedEntryJsonCarriesPinnedTrueAndRoundTrips() {
        val pinned = entry(2L, 2000L, pinned = true)
        assertTrue(pinned.toJson().has("pinned"))
        assertTrue(pinned.toJson().getBoolean("pinned"))
        val restored = HistoryEntry.listFromJson(
            HistoryEntry.listToJson(listOf(pinned))
        )
        assertEquals(listOf(pinned), restored)
        assertTrue(restored[0].pinned)
    }

    @Test
    fun legacyJsonWithoutPinnedDefaultsFalse() {
        // The v1.0.80 shape, note included: no pinned key at all.
        val legacy = "[{\"id\":1,\"kind\":\"scan\",\"content\":\"x\"," +
            "\"format\":\"QR_CODE\",\"timestamp\":1000,\"favorite\":true," +
            "\"note\":\"門口\"}]"
        val restored = HistoryEntry.listFromJson(legacy)
        assertEquals(1, restored.size)
        assertFalse(restored[0].pinned)
        assertEquals("門口", restored[0].note)
        assertTrue(restored[0].favorite)
    }

    // ---------- ordering ----------

    private fun ids(list: List<HistoryEntry>): List<Long> = list.map { it.id }

    private fun filterAll(
        entries: List<HistoryEntry>,
        sort: HistoryLogic.SortOrder
    ): List<HistoryEntry> = HistoryLogic.filter(
        entries,
        HistoryLogic.Mode.ALL,
        format = null,
        query = "",
        timeRange = HistoryLogic.TimeRange.ALL,
        nowMs = 0L,
        todayStartMs = 0L,
        sort = sort
    )

    /**
     * Mixed fixture: ids 1..5, timestamps 100..500 (id order =
     * age order). Pinned: 2 (old) and 4. Favourites: 3 and 4.
     */
    private val mixed = listOf(
        entry(5L, 500L),
        entry(4L, 400L, favorite = true, pinned = true),
        entry(3L, 300L, favorite = true),
        entry(2L, 200L, pinned = true),
        entry(1L, 100L)
    )

    @Test
    fun pinnedLeadNewestWithSortInsideGroups() {
        // Pinned group newest-first: 4, 2. Rest newest-first: 5, 3, 1.
        assertEquals(
            listOf(4L, 2L, 5L, 3L, 1L),
            ids(filterAll(mixed, HistoryLogic.SortOrder.NEWEST))
        )
    }

    @Test
    fun pinnedLeadOldestWithSortInsideGroups() {
        // Pinned group oldest-first: 2, 4. Rest oldest-first: 1, 3, 5.
        assertEquals(
            listOf(2L, 4L, 1L, 3L, 5L),
            ids(filterAll(mixed, HistoryLogic.SortOrder.OLDEST))
        )
    }

    @Test
    fun pinnedLeadFavoritesFirstWithSortInsideGroups() {
        // Pinned group, favourites first then newest: 4 (fav), 2.
        // Rest, favourites first then newest: 3 (fav), 5, 1.
        assertEquals(
            listOf(4L, 2L, 3L, 5L, 1L),
            ids(filterAll(mixed, HistoryLogic.SortOrder.FAVORITES_FIRST))
        )
    }

    @Test
    fun noPinnedOutputMatchesPrePinBehavior() {
        val plain = mixed.map { it.copy(pinned = false) }
        assertEquals(
            listOf(5L, 4L, 3L, 2L, 1L),
            ids(filterAll(plain, HistoryLogic.SortOrder.NEWEST))
        )
        assertEquals(
            listOf(1L, 2L, 3L, 4L, 5L),
            ids(filterAll(plain, HistoryLogic.SortOrder.OLDEST))
        )
        assertEquals(
            listOf(4L, 3L, 5L, 2L, 1L),
            ids(filterAll(plain, HistoryLogic.SortOrder.FAVORITES_FIRST))
        )
    }

    @Test
    fun filtersDecideMembershipPinningOnlyOrdersWithin() {
        // A pinned entry the query hides stays hidden; a pinned
        // entry inside the result set still leads it.
        val entries = listOf(
            entry(9L, 900L, pinned = true, content = "alpha"),
            entry(8L, 800L, content = "beta"),
            entry(7L, 700L, pinned = true, content = "beta too")
        )
        val visible = HistoryLogic.filter(
            entries,
            HistoryLogic.Mode.ALL,
            format = null,
            query = "beta",
            timeRange = HistoryLogic.TimeRange.ALL,
            nowMs = 0L,
            todayStartMs = 0L,
            sort = HistoryLogic.SortOrder.NEWEST
        )
        assertEquals(listOf(7L, 8L), ids(visible))
    }

    // ---------- backups & merge ----------

    private val backupEntries = listOf(
        entry(2L, 2000L, pinned = true),
        entry(1L, 1000L)
    )

    @Test
    fun v1BackupRoundTripKeepsPinned() {
        val parsed = HistoryBackup.parseBackup(
            HistoryBackup.toBackupJson(backupEntries, 5000L)
        ) as HistoryBackup.ParseResult.Ok
        assertEquals(backupEntries, parsed.entries)
        assertTrue(parsed.entries[0].pinned)
        assertFalse(parsed.entries[1].pinned)
    }

    @Test
    fun oldV1BackupTextParsesUnpinned() {
        val old = "{\"app\":\"tuxunqr\",\"kind\":\"history-backup\"," +
            "\"version\":1,\"exportedAt\":1,\"entries\":[" +
            "{\"id\":7,\"kind\":\"scan\",\"content\":\"old\"," +
            "\"format\":\"QR_CODE\",\"timestamp\":700,\"favorite\":false}]}"
        val parsed = HistoryBackup.parseBackup(old)
            as HistoryBackup.ParseResult.Ok
        assertEquals(1, parsed.entries.size)
        assertFalse(parsed.entries[0].pinned)
    }

    @Test
    fun v2FullBackupRoundTripKeepsPinned() {
        val settings = SettingsSnapshot(
            theme = "PURPLE",
            vibrateOnScan = true,
            soundOnScan = false,
            invertScan = false,
            autoCopyOnScan = false,
            autoOpenUrlOnScan = false,
            continuousAutoSave = false,
            viewfinderSize = "MEDIUM",
            autoTorchOnLowLight = false,
            defaultEcLevel = "M"
        )
        val parsed = FullBackup.parseBackup(
            FullBackup.toBackupJson(backupEntries, settings, emptyList(), 6000L)
        ) as FullBackup.ParseResult.Ok
        assertEquals(backupEntries, parsed.entries)
        assertTrue(parsed.entries[0].pinned)
    }

    @Test
    fun mergeKeepsPinnedOnImportedEntries() {
        val existing = listOf(entry(1L, 1000L))
        val imported = listOf(entry(2L, 2000L, pinned = true))
        val merged = HistoryBackup.merge(existing, imported)
        assertEquals(2, merged.size)
        assertTrue(merged.first { it.id == 2L }.pinned)
        assertFalse(merged.first { it.id == 1L }.pinned)
    }
}
