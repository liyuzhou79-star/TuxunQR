package com.tuxunqr.android

import com.tuxunqr.android.data.FullBackup
import com.tuxunqr.android.data.HistoryBackup
import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.HistoryExport
import com.tuxunqr.android.data.SettingsSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.83: the pinning chain audit. The flag lives on the entry
 * itself (no side table), so most of the chain follows from the
 * entry's serialization — these tests pin the parts that could
 * still drift: exports must not carry the flag (recorded
 * decision: an export is content data; pinning is this device's
 * list layout), the restore merge must neither lose nor spread
 * pins, and the store's batch shapes (simulated here exactly as
 * HistoryStore implements them) treat pinned entries like any
 * other. Wiring facts (single setPinned write point, creation
 * sites never set the flag) are verified by code inspection and
 * recorded in the checkpoint.
 */
class PinChainAuditTest {

    private fun entry(
        id: Long,
        timestamp: Long,
        pinned: Boolean = false,
        favorite: Boolean = false,
        note: String = "",
        content: String = "content-$id"
    ) = HistoryEntry(
        id = id,
        kind = HistoryEntry.KIND_SCAN,
        content = content,
        format = "QR_CODE",
        timestamp = timestamp,
        favorite = favorite,
        note = note,
        pinned = pinned
    )

    // ---------- export: content only, no pin marker ----------

    @Test
    fun exportBytesIdenticalWithAndWithoutPins() {
        val plain = listOf(
            entry(3L, 3000L, favorite = true, note = "門口"),
            entry(2L, 2000L),
            entry(1L, 1000L, favorite = true)
        )
        val pinned = plain.map { it.copy(pinned = true) }
        assertEquals(
            HistoryExport.formatCsv(plain),
            HistoryExport.formatCsv(pinned)
        )
        assertEquals(
            HistoryExport.formatTxt(plain),
            HistoryExport.formatTxt(pinned)
        )
        // And the row model the batch export shares has no pin
        // field to leak: rows of a pinned entry equal rows of
        // the same entry unpinned.
        assertEquals(
            HistoryExport.rowsOf(plain),
            HistoryExport.rowsOf(pinned)
        )
    }

    // ---------- restore merge: no loss, no spread ----------

    @Test
    fun mergeDedupeHitKeepsTheExistingEntryWhicheverWayPinsDiffer() {
        // Same kind+timestamp+content = the same entry to the
        // merge. The existing copy wins, with its own pin state.
        val existingUnpinned = listOf(
            entry(1L, 1000L, pinned = false, content = "same")
        )
        val importedPinned = listOf(
            entry(9L, 1000L, pinned = true, content = "same")
        )
        val mergedA = HistoryBackup.merge(existingUnpinned, importedPinned)
        assertEquals(1, mergedA.size)
        assertFalse(mergedA[0].pinned)
        assertEquals(1L, mergedA[0].id)

        val existingPinned = listOf(
            entry(1L, 1000L, pinned = true, content = "same")
        )
        val importedUnpinned = listOf(
            entry(9L, 1000L, pinned = false, content = "same")
        )
        val mergedB = HistoryBackup.merge(existingPinned, importedUnpinned)
        assertEquals(1, mergedB.size)
        assertTrue(mergedB[0].pinned)
    }

    @Test
    fun mergeIdCollisionReassignsIdAndKeepsThePin() {
        val existing = listOf(entry(5L, 5000L, content = "other"))
        // Different entry (other content/time) reusing id 5.
        val imported = listOf(entry(5L, 4000L, pinned = true, content = "new"))
        val merged = HistoryBackup.merge(existing, imported)
        assertEquals(2, merged.size)
        val arrived = merged.first { it.content == "new" }
        assertTrue(arrived.id != 5L)
        assertTrue(arrived.pinned)
    }

    @Test
    fun fullBackupRestoreChainKeepsPinsEndToEnd() {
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
        val backupEntries = listOf(
            entry(2L, 2000L, pinned = true),
            entry(1L, 1000L)
        )
        val parsed = FullBackup.parseBackup(
            FullBackup.toBackupJson(backupEntries, settings, emptyList(), 7000L)
        ) as FullBackup.ParseResult.Ok
        // Restoring into an empty history (the importMerged path).
        val merged = HistoryBackup.merge(emptyList(), parsed.entries)
        assertEquals(backupEntries, merged)
        assertTrue(merged.first { it.id == 2L }.pinned)
        assertFalse(merged.first { it.id == 1L }.pinned)
    }

    // ---------- serialization at the cap ----------

    @Test
    fun fiveHundredMixedEntriesRoundTripWithPinsIntact() {
        val entries = (500 downTo 1).map { i ->
            entry(
                id = i.toLong(),
                timestamp = i * 1000L,
                pinned = i % 7 == 0,
                favorite = i % 5 == 0,
                note = if (i % 11 == 0) "note-$i" else ""
            )
        }
        val restored = HistoryEntry.listFromJson(
            HistoryEntry.listToJson(entries)
        )
        assertEquals(entries, restored)
        assertEquals(
            entries.count { it.pinned },
            restored.count { it.pinned }
        )
    }

    // ---------- batch-op shapes (as HistoryStore implements them) ----------

    @Test
    fun batchFavoriteShapeNeverTouchesPins() {
        // HistoryStore.setFavoriteMany's exact map shape.
        val entries = listOf(
            entry(3L, 3000L, pinned = true),
            entry(2L, 2000L),
            entry(1L, 1000L, pinned = true)
        )
        val ids = setOf(3L, 2L)
        val updated = entries.map {
            if (it.id in ids) it.copy(favorite = true) else it
        }
        assertEquals(entries.map { it.pinned }, updated.map { it.pinned })
        assertTrue(updated[0].favorite && updated[0].pinned)
    }

    @Test
    fun batchDeleteShapeRemovesPinnedEntriesToo() {
        // HistoryStore.removeMany's exact filter shape: pinning
        // is ordering, not delete protection.
        val entries = listOf(
            entry(3L, 3000L, pinned = true),
            entry(2L, 2000L),
            entry(1L, 1000L, pinned = true)
        )
        val remaining = entries.filterNot { it.id in setOf(3L, 1L) }
        assertEquals(listOf(2L), remaining.map { it.id })
    }
}
