package com.tuxunqr.android

import com.tuxunqr.android.data.HistoryBackup
import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.qr.BatchGenerateLogic
import com.tuxunqr.android.util.FileNames
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** v1.0.3: batch generation planning + history backup / restore. */
class BatchAndBackupTest {

    // ---------- Batch planning ----------

    @Test
    fun splitLinesTrimsAndDropsBlanks() {
        assertEquals(
            listOf("a", "b c", "d"),
            BatchGenerateLogic.splitLines("  a \n\n b c\n   \nd ")
        )
        assertEquals(emptyList<String>(), BatchGenerateLogic.splitLines(" \n\n "))
    }

    @Test
    fun planQrPassesLinesThrough() {
        val planned = BatchGenerateLogic.plan(listOf("https://a.com", "你好"), "QR_CODE")
        assertEquals(2, planned.size)
        assertTrue(planned.all { it is BatchGenerateLogic.Planned.Ok })
        assertEquals(
            "https://a.com",
            (planned[0] as BatchGenerateLogic.Planned.Ok).payload
        )
    }

    @Test
    fun planBarcodeValidatesPerLine() {
        val planned = BatchGenerateLogic.plan(
            listOf("400638133393", "4006381333932", "abc"),
            "EAN_13"
        )
        assertTrue(planned[0] is BatchGenerateLogic.Planned.Ok)
        assertEquals(
            "4006381333931",
            (planned[0] as BatchGenerateLogic.Planned.Ok).payload
        )
        assertTrue(planned[1] is BatchGenerateLogic.Planned.Failed)
        assertTrue(planned[2] is BatchGenerateLogic.Planned.Failed)
    }

    @Test
    fun batchKeyChangesWithContent() {
        val a = BatchGenerateLogic.batchKey(listOf("x"), "QR_CODE")
        val b = BatchGenerateLogic.batchKey(listOf("y"), "QR_CODE")
        val c = BatchGenerateLogic.batchKey(listOf("x"), "CODE_128")
        assertTrue(a != b)
        assertTrue(a != c)
        assertEquals(a, BatchGenerateLogic.batchKey(listOf("x"), "QR_CODE"))
    }

    // ---------- Backup format ----------

    private fun sampleEntries() = listOf(
        HistoryEntry(3L, HistoryEntry.KIND_SCAN, "https://a.com", "QR_CODE", 3000L, favorite = true),
        HistoryEntry(2L, HistoryEntry.KIND_CREATE, "WIFI:T:nopass;S:Cafe;;", "DATA_MATRIX", 2000L),
        HistoryEntry(1L, HistoryEntry.KIND_SCAN, "6901234567892", "EAN_13", 1000L)
    )

    @Test
    fun backupRoundTrips() {
        val entries = sampleEntries()
        val json = HistoryBackup.toBackupJson(entries, 9999L)
        val parsed = HistoryBackup.parseBackup(json)
        assertTrue(parsed is HistoryBackup.ParseResult.Ok)
        parsed as HistoryBackup.ParseResult.Ok
        assertEquals(entries, parsed.entries)
        assertEquals(0, parsed.skipped)
    }

    @Test
    fun parseRejectsForeignFiles() {
        assertTrue(HistoryBackup.parseBackup("not json") is HistoryBackup.ParseResult.Error)
        assertTrue(HistoryBackup.parseBackup("[]") is HistoryBackup.ParseResult.Error)
        assertTrue(
            HistoryBackup.parseBackup("""{"app":"other","kind":"history-backup","entries":[]}""")
                is HistoryBackup.ParseResult.Error
        )
        assertTrue(
            HistoryBackup.parseBackup("""{"app":"tuxunqr","kind":"history-backup","version":99,"entries":[]}""")
                is HistoryBackup.ParseResult.Error
        )
    }

    @Test
    fun parseSkipsBrokenAndBlankEntries() {
        val json = """
            {"app":"tuxunqr","kind":"history-backup","version":1,"entries":[
              {"id":1,"kind":"scan","content":"ok","format":"QR_CODE","timestamp":100},
              {"id":2,"kind":"scan","content":"","format":"QR_CODE","timestamp":200},
              {"id":1,"kind":"scan","content":"ok","format":"QR_CODE","timestamp":100},
              "garbage"
            ]}
        """.trimIndent()
        val parsed = HistoryBackup.parseBackup(json)
        assertTrue(parsed is HistoryBackup.ParseResult.Ok)
        parsed as HistoryBackup.ParseResult.Ok
        assertEquals(1, parsed.entries.size)
        assertEquals(3, parsed.skipped)
    }

    // ---------- Merge ----------

    @Test
    fun mergeDedupesAndSortsNewestFirst() {
        val existing = sampleEntries()
        val imported = listOf(
            // exact duplicate of an existing entry
            HistoryEntry(3L, HistoryEntry.KIND_SCAN, "https://a.com", "QR_CODE", 3000L, favorite = true),
            // genuinely new, and newer than everything
            HistoryEntry(9L, HistoryEntry.KIND_SCAN, "new-thing", "AZTEC", 5000L)
        )
        val merged = HistoryBackup.merge(existing, imported)
        assertEquals(4, merged.size)
        assertEquals("new-thing", merged[0].content)
        assertEquals(3000L, merged[1].timestamp)
    }

    @Test
    fun mergeReassignsCollidingIds() {
        val existing = listOf(
            HistoryEntry(5L, HistoryEntry.KIND_SCAN, "mine", "QR_CODE", 1000L)
        )
        val imported = listOf(
            // same id 5, different content: must not clash
            HistoryEntry(5L, HistoryEntry.KIND_SCAN, "theirs", "QR_CODE", 2000L)
        )
        val merged = HistoryBackup.merge(existing, imported)
        assertEquals(2, merged.size)
        assertEquals(2, merged.map { it.id }.toSet().size)
        assertTrue(merged.first { it.content == "theirs" }.id != 5L)
    }

    @Test
    fun mergeCapsAtMaxEntries() {
        val existing = (1..500).map {
            HistoryEntry(it.toLong(), HistoryEntry.KIND_SCAN, "e$it", "QR_CODE", it.toLong())
        }
        val imported = listOf(
            HistoryEntry(9999L, HistoryEntry.KIND_SCAN, "newest", "QR_CODE", 99999L)
        )
        val merged = HistoryBackup.merge(existing, imported)
        assertEquals(HistoryEntry.MAX_ENTRIES, merged.size)
        assertEquals("newest", merged[0].content)
    }

    @Test
    fun backupFileNameShape() {
        val name = FileNames.backupFileName(0L)
        assertTrue(name.startsWith("tuxunqr-backup-"))
        assertTrue(name.endsWith(".json"))
    }
}
